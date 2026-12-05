"""Profile the Oracle SIT dump without loading it into memory.

Writes a JSON evidence file with per-column statistics plus cross-table checks
(primary keys, parent references).  Read-only: the source dump is never modified.
"""

from __future__ import annotations

import argparse
import json
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

from dump_parser import DATE_FORMAT, Column, iter_inserts, parse_tables

DISTINCT_CAP = 50_000
TOP_CAP = 5_000


def new_stats() -> dict[str, object]:
    return {
        "rows": 0,
        "nulls": 0,
        "empties": 0,
        "whitespace_only": 0,
        "max_text_length": 0,
        "length_overflow": 0,
        "min_numeric": None,
        "max_numeric": None,
        "max_scale": 0,
        "precision_overflow": 0,
        "min_date": None,
        "max_date": None,
        "distinct": set(),
        "distinct_capped": False,
        "top": Counter(),
        "top_capped": False,
        "non_numeric_text": 0,
    }


def update(stats: dict[str, object], column: Column, kind: str, value: object) -> None:
    stats["rows"] += 1  # type: ignore[operator]
    if kind == "NULL":
        stats["nulls"] += 1  # type: ignore[operator]
        return
    raw = str(value)
    if kind == "HEX":
        stats["max_text_length"] = max(stats["max_text_length"], len(raw) // 2)  # type: ignore[type-var]
        return
    _track(stats, kind + ":" + raw)
    if kind == "DATE":
        if stats["min_date"] is None or raw < stats["min_date"]:  # type: ignore[operator]
            stats["min_date"] = raw
        if stats["max_date"] is None or raw > stats["max_date"]:  # type: ignore[operator]
            stats["max_date"] = raw
        return
    if kind == "STR":
        if raw == "":
            stats["empties"] += 1  # type: ignore[operator]
        elif raw.strip() == "":
            stats["whitespace_only"] += 1  # type: ignore[operator]
        if len(raw) > stats["max_text_length"]:  # type: ignore[operator]
            stats["max_text_length"] = len(raw)
        if column.length is not None and column.data_type in ("VARCHAR2", "CHAR") and len(raw) > column.length:
            stats["length_overflow"] += 1  # type: ignore[operator]
        if column.data_type != "NUMBER":
            return
    # numeric (the Navicat dump quotes every number, so STR on a NUMBER column
    # is still numeric data) -------------------------------------------------
    try:
        number = float(raw)
    except ValueError:
        stats["non_numeric_text"] += 1  # type: ignore[operator]
        return
    if stats["min_numeric"] is None or number < stats["min_numeric"]:  # type: ignore[operator]
        stats["min_numeric"] = number
    if stats["max_numeric"] is None or number > stats["max_numeric"]:  # type: ignore[operator]
        stats["max_numeric"] = number
    if "." in raw:
        stats["max_scale"] = max(stats["max_scale"], len(raw.split(".")[1]))  # type: ignore[type-var]
    if column.length is not None:
        integer_digits = len(raw.lstrip("-").split(".")[0])
        allowed = column.length - (column.scale or 0)
        if integer_digits > allowed:
            stats["precision_overflow"] += 1  # type: ignore[operator]


def _track(stats: dict[str, object], key: str) -> None:
    _track_distinct(stats, key)
    if stats["top_capped"]:
        return
    stats["top"][key] += 1  # type: ignore[index]
    if len(stats["top"]) > TOP_CAP:  # type: ignore[arg-type]
        stats["top"] = Counter()
        stats["top_capped"] = True


def _track_distinct(stats: dict[str, object], key: str) -> None:
    distinct: set[str] = stats["distinct"]  # type: ignore[assignment]
    if stats["distinct_capped"]:
        return
    distinct.add(key)
    if len(distinct) > DISTINCT_CAP:
        stats["distinct"] = set()
        stats["distinct_capped"] = True


def profile(source: Path, tables_of_interest: set[str]) -> dict[str, object]:
    ddl = parse_tables(str(source))
    stats: dict[str, dict[str, dict[str, object]]] = {}
    ids: dict[str, set[str]] = {}
    parents: list[str] = []
    dates: dict[str, list[str]] = {}
    for table in tables_of_interest:
        columns = ddl.get(table)
        if not columns:
            raise SystemExit(f"table {table} not found in CREATE TABLE statements")
        stats[table] = {column.name: new_stats() for column in columns}
        ids[table] = set()

    counts: Counter[str] = Counter()
    row_counts: Counter[str] = Counter()
    for table, values in iter_inserts(str(source)):
        row_counts[table] += 1
        if table not in stats:
            continue
        columns = ddl[table]
        if len(values) != len(columns):
            raise SystemExit(f"{table}: expected {len(columns)} values, found {len(values)}")
        per_table = stats[table]
        for column, (kind, value) in zip(columns, values):
            update(per_table[column.name], column, kind, value)
        counts[table] += 1
        if table == "NORMALISED_EVENT":
            record = dict(zip([c.name for c in columns], values))
            ids[table].add(str(record["NORMALISED_EVENT_ID"][1]))
            parent = record["PARENT_NORMALISED_EVENT_ID"][1]
            if parent is not None:
                parents.append(str(parent))
            for key in ("LAST_MODIFIED", "SWITCH_START_DATE", "PERIOD_END_DATE"):
                value = record[key][1]
                if value is not None:
                    dates.setdefault(key, []).append(str(value))

    evidence: dict[str, object] = {
        "source": source.as_posix(),
        "profile_utc": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "ddl": {
            table: [
                {
                    "name": column.name,
                    "type": column.data_type,
                    "length": column.length,
                    "scale": column.scale,
                }
                for column in ddl[table]
            ]
            for table in tables_of_interest
            if table in ddl
        },
        "rows_in_file": dict(row_counts),
        "tables": {},
    }
    for table, columns in stats.items():
        evidence["tables"][table] = {  # type: ignore[index]
            name: summarise(column_stats)
            for name, column_stats in columns.items()
        }
    if "NORMALISED_EVENT" in ids:
        id_set = ids["NORMALISED_EVENT"]
        orphan = [parent for parent in parents if parent not in id_set]
        evidence["integrity"] = {
            "normalised_event_id_unique": len(id_set) == counts["NORMALISED_EVENT"],
            "normalised_event_id_distinct": len(id_set),
            "parent_references": len(parents),
            "parent_references_missing_target": len(orphan),
            "parent_reference_missing_samples": sorted(set(orphan))[:20],
            "date_range_by_column": {
                key: {"min": min(values), "max": max(values)} for key, values in dates.items()
            },
        }
    return evidence


def summarise(stats: dict[str, object]) -> dict[str, object]:
    top = stats["top"]  # type: ignore[assignment]
    return {
        "rows": stats["rows"],
        "nulls": stats["nulls"],
        "empties": stats["empties"],
        "whitespace_only": stats["whitespace_only"],
        "max_text_length": stats["max_text_length"],
        "length_overflow": stats["length_overflow"],
        "min_numeric": stats["min_numeric"],
        "max_numeric": stats["max_numeric"],
        "max_scale": stats["max_scale"],
        "precision_overflow": stats["precision_overflow"],
        "non_numeric_text": stats["non_numeric_text"],
        "min_date": stats["min_date"],
        "max_date": stats["max_date"],
        "distinct_count": len(stats["distinct"]),  # type: ignore[arg-type]
        "distinct_capped": stats["distinct_capped"],
        "top_values": [] if stats["top_capped"] else [list(item) for item in top.most_common(10)],  # type: ignore[attr-defined]
    }


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", default="legacy/sql/NORMALISED_EVENT.sql")
    parser.add_argument("--output", default="documentation/10-wom-backend/data-migration/evidence/source-profile.json")
    parser.add_argument("--tables", default="NORMALISED_EVENT,REFERENCE_CODE,SUB_CREDIT_LIMIT")
    args = parser.parse_args()

    tables = {name.strip() for name in args.tables.split(",")}
    evidence = profile(Path(args.source), tables)
    output = Path(args.output)
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(evidence, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"wrote {output}")
    for table, rows in evidence["rows_in_file"].items():
        print(f"{table}: {rows} rows")


if __name__ == "__main__":
    main()
