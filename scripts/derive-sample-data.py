#!/usr/bin/env python3
"""
Derive a POC sample file from legacy/sql/NORMALISED_EVENT.sql.

This source is an event/HLR work-order table. It has party identities and charges, but it has NO
credit-limit, credit-type or effective-date columns. The extractor therefore emits ONLY values that
are actually present (primary_identity, customer_name) plus an aggregate summary. It never invents
credit fields and never writes the raw event payload.

Usage (from the repository root):
  python scripts/derive-sample-data.py \
      --source legacy/sql/NORMALISED_EVENT.sql \
      --out-sql-samples data/sample/normalised_event_identities.csv \
      --out-report data/sample/normalised_event_sample_report.json \
      --max-identities 2000

Output rows are written outside git (data/sample is ignored) because identities are operator data.
"""
from __future__ import annotations

import argparse
import csv
import json
import os
import re
import sys
from pathlib import Path

MARKER = 'VALUES ('
TABLE_RE = re.compile(r'CREATE TABLE\s+"[^"]+"\."NORMALISED_EVENT"\s*\(', re.IGNORECASE)
COLUMN_RE = re.compile(r'^\s*"([A-Z0-9_]+)"\s+([A-Z]+)', re.IGNORECASE)
DATE_ARG_RE = re.compile(r"TO_DATE\('([^']*)'")


def read_columns(path: Path) -> list[str]:
    columns: list[str] = []
    inside = False
    with path.open('r', encoding='utf-8', errors='replace', newline='') as handle:
        for line in handle:
            if not inside:
                if TABLE_RE.search(line):
                    inside = True
                continue
            if line.strip().startswith(');'):
                break
            match = COLUMN_RE.match(line)
            if match:
                columns.append(match.group(1).upper())
    if not columns:
        raise SystemExit('Could not read NORMALISED_EVENT column list')
    return columns


def parse_values(row: str) -> list[str]:
    values: list[str] = []
    current: list[str] = []
    depth = 1
    quoted = False
    i = 0
    while i < len(row):
        ch = row[i]
        if quoted:
            if ch == "'":
                if i + 1 < len(row) and row[i + 1] == "'":
                    current.append("'")
                    i += 2
                    continue
                quoted = False
            else:
                current.append(ch)
        else:
            if ch == "'":
                quoted = True
            elif ch == '(':
                depth += 1
                current.append(ch)
            elif ch == ')':
                depth -= 1
                if depth == 0:
                    values.append(''.join(current).strip())
                    return values
                current.append(ch)
            elif ch == ',' and depth == 1:
                values.append(''.join(current).strip())
                current = []
            else:
                current.append(ch)
        i += 1
    raise ValueError('unterminated row')


def normalize(raw: str) -> str | None:
    text = raw.strip()
    if not text or text.upper() == 'NULL':
        return None
    if text.startswith("'"):
        return text[1:-1].replace("''", "'")
    if text.upper().startswith('TO_DATE('):
        match = DATE_ARG_RE.search(text)
        return match.group(1) if match else text
    if text.upper().startswith('HEXTORAW('):
        return '<blob>'
    return text


def iter_rows(path: Path, max_rows: int | None):
    state = {'depth': 0, 'quoted': False}
    buffer: list[str] = []
    collecting = False
    seen = 0

    def feed(text: str) -> bool:
        for ch in text:
            if state['quoted']:
                if ch == "'":
                    state['quoted'] = False
                continue
            if ch == "'":
                state['quoted'] = True
            elif ch == '(':
                state['depth'] += 1
            elif ch == ')':
                state['depth'] -= 1
                if state['depth'] == 0:
                    return True
        return False

    with path.open('r', encoding='utf-8', errors='replace', newline='') as handle:
        for line in handle:
            if not collecting:
                index = line.find(MARKER)
                if index == -1 or not line.lstrip().startswith('INSERT INTO'):
                    continue
                seen += 1
                if max_rows is not None and seen > max_rows:
                    return
                segment = line[index + len(MARKER):]
                buffer = [segment]
                state['depth'] = 1
                state['quoted'] = False
                collecting = feed(segment)
            else:
                buffer.append(line)
                collecting = not feed(line)

            if collecting and buffer:
                yield ''.join(buffer)
                buffer = []
                collecting = False


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument('--source', required=True, type=Path)
    parser.add_argument('--out-sql-samples', required=True, type=Path)
    parser.add_argument('--out-report', required=True, type=Path)
    parser.add_argument('--max-identities', type=int, default=2000)
    parser.add_argument('--max-rows', type=int, default=None)
    args = parser.parse_args()

    if not args.source.is_file():
        print(f'source not found: {args.source}', file=sys.stderr)
        return 2

    columns = read_columns(args.source)
    index = {name: position for position, name in enumerate(columns)}
    identity_pos = index['A_PARTY_ID']
    name_pos = index['A_PARTY_NAME']
    charge_pos = index.get('CHARGE')
    date_pos = index.get('LAST_MODIFIED')
    type_pos = index.get('NORMALISED_EVENT_TYPE_ID')

    rows_completed = 0
    rows_with_identity = 0
    rows_with_charge = 0
    identities: dict[str, str | None] = {}
    event_types: dict[str, int] = {}
    min_date: str | None = None
    max_date: str | None = None
    stopped_early = False

    for row in iter_rows(args.source, args.max_rows):
        rows_completed += 1
        try:
            values = parse_values(row)
        except ValueError:
            continue
        if len(values) <= identity_pos:
            continue
        identity = normalize(values[identity_pos])
        if not identity:
            continue
        rows_with_identity += 1
        if len(identities) >= args.max_identities and identity not in identities:
            stopped_early = True
            continue
        name = normalize(values[name_pos]) if len(values) > name_pos else None
        if identity not in identities or (identities[identity] is None and name):
            identities[identity] = name
        if charge_pos is not None and len(values) > charge_pos:
            charge = normalize(values[charge_pos])
            if charge and charge != '0' and charge != '0.00':
                rows_with_charge += 1
        if type_pos is not None and len(values) > type_pos:
            event_type = normalize(values[type_pos]) or 'NULL'
            event_types[event_type] = event_types.get(event_type, 0) + 1
        if date_pos is not None and len(values) > date_pos:
            event_date = normalize(values[date_pos])
            if event_date and event_date != '<blob>':
                min_date = event_date if min_date is None else min(min_date, event_date)
                max_date = event_date if max_date is None else max(max_date, event_date)

    args.out_sql_samples.parent.mkdir(parents=True, exist_ok=True)
    with args.out_sql_samples.open('w', encoding='utf-8', newline='') as handle:
        writer = csv.writer(handle, quoting=csv.QUOTE_MINIMAL)
        writer.writerow(['primary_identity', 'customer_name'])
        for identity, name in identities.items():
            writer.writerow([identity, name or ''])

    report = {
        'source_file': str(args.source),
        'source_size_bytes': args.source.stat().st_size,
        'source_columns': columns,
        'rows_completed': rows_completed,
        'rows_with_party_identity': rows_with_identity,
        'distinct_identities_extracted': len(identities),
        'identities_with_name': sum(1 for value in identities.values() if value),
        'rows_with_non_zero_charge': rows_with_charge,
        'event_type_distribution': dict(sorted(event_types.items(), key=lambda item: -item[1])[:10]),
        'event_date_min': min_date,
        'event_date_max': max_date,
        'max_identities': args.max_identities,
        'max_rows': args.max_rows,
        'stopped_early_due_to_identity_cap': stopped_early,
        'credit_fields_present_in_source': {
            'credit_limit': False,
            'credit_limit_type': False,
            'effective_start': False,
            'effective_end': False,
            'auto_limit': False,
            'fix_limit': False,
            'temp_limit': False,
        },
        'notes': [
            'NORMALISED_EVENT is an event/HLR work-order table; it contains no credit-limit columns.',
            'Only observed A_PARTY_ID / A_PARTY_NAME values are exported.',
            'Credit amount, type and period remain NULL in the POC import and are unresolved dependencies.',
            'Output contains operator identity data and must not be committed to git.',
        ],
    }
    args.out_report.parent.mkdir(parents=True, exist_ok=True)
    args.out_report.write_text(json.dumps(report, indent=2), encoding='utf-8')
    print(json.dumps({key: report[key] for key in (
        'rows_completed', 'rows_with_party_identity', 'distinct_identities_extracted',
        'identities_with_name', 'stopped_early_due_to_identity_cap')}, indent=2))
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
