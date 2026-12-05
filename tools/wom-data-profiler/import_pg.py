"""Convert approved Oracle SIT dump rows into PostgreSQL COPY files.

Design rules (see documentation/10-wom-backend/data-migration/import-procedure.md):

* deterministic and repeatable — the dump is read once, in file order;
* no silent repair — every rejected row is written to ``rejects-<table>.jsonl``
  with a machine-readable reason;
* NULL is preserved; Oracle's "empty string is NULL" semantics are applied to
  zero-length strings and counted, never applied silently;
* numeric precision/scale and VARCHAR2 byte lengths declared by the dump's own
  DDL are enforced.

The script does not touch any database.  ``load_poc.py`` performs the load.
"""

from __future__ import annotations

import argparse
import json
import re
from decimal import Decimal, InvalidOperation
from pathlib import Path

from dump_parser import Column, iter_inserts, parse_tables

PRIMARY_KEYS = {
    "NORMALISED_EVENT": ["NORMALISED_EVENT_ID"],
    "REFERENCE_CODE": ["REFERENCE_TYPE_ID", "REFERENCE_CODE"],
    "SUB_CREDIT_LIMIT": ["PRIMARY_IDENTITY"],
}

TSV_ESCAPES = [
    ("\\", "\\\\"),
    ("\t", "\\t"),
    ("\n", "\\n"),
    ("\r", "\\r"),
]


def copy_escape(value: str) -> str:
    for source, target in TSV_ESCAPES:
        value = value.replace(source, target)
    return value


class Rejected(Exception):
    pass


def convert(column: Column, kind: str, value: object, counters: dict[str, int]) -> str | None:
    if kind == "NULL":
        return None
    raw = str(value)
    if column.data_type == "DATE":
        # Dump stores Oracle DATE at second precision with no time zone.
        if not re.fullmatch(r"\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}", raw):
            raise Rejected(f"DATE value has an unexpected format: {raw[:40]!r}")
        return raw
    if column.data_type == "NUMBER":
        try:
            number = Decimal(raw)
        except InvalidOperation as error:
            raise Rejected(f"NUMBER value is not numeric: {raw[:40]!r}") from error
        if column.length is not None:
            scale = column.scale or 0
            exponent = number.as_tuple().exponent
            if exponent < -scale:
                raise Rejected(f"NUMBER scale {abs(exponent)} exceeds declared scale {scale}")
            integer_digits = len(number.as_tuple().digits) + exponent
            allowed = column.length - scale
            if integer_digits > allowed:
                raise Rejected(f"NUMBER precision exceeds NUMBER({column.length},{scale}): {raw}")
        return raw
    if column.data_type in ("VARCHAR2", "CHAR"):
        if raw == "":
            counters["empty_string_to_null"] += 1
            return None
        if column.length is not None and len(raw.encode("utf-8")) > column.length:
            raise Rejected(
                f"value is {len(raw.encode('utf-8'))} bytes, exceeds {column.data_type}({column.length} BYTE)"
            )
        counters["whitespace_only"] += 1 if raw.strip() == "" else 0
        return raw
    if column.data_type == "BLOB":
        if kind != "HEX":
            raise Rejected(f"BLOB column received {kind}, expected HEXTORAW(...)")
        return "\\x" + raw.lower()
    raise Rejected(f"unsupported source type {column.data_type}")


def primary_key(values: dict[str, str | None], columns: list[str]) -> tuple[str, ...]:
    return tuple("" if values.get(column) is None else str(values[column]) for column in columns)


def convert_table(
    source: Path,
    out_dir: Path,
    table: str,
    columns: list[Column],
    counters: dict[str, dict[str, int]],
) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    tsv_path = out_dir / f"{table.lower()}.tsv"
    rejects_path = out_dir / f"rejects-{table.lower()}.jsonl"
    counters[table] = {
        "rows_read": 0,
        "rows_written": 0,
        "rows_rejected": 0,
        "duplicate_primary_key": 0,
        "empty_string_to_null": 0,
        "whitespace_only": 0,
    }
    seen: set[tuple[str, ...]] = set()
    key_columns = PRIMARY_KEYS[table]
    with (
        open(tsv_path, "w", encoding="utf-8", newline="\n") as tsv,
        open(rejects_path, "w", encoding="utf-8", newline="\n") as rejects,
    ):
        for row_number, (current_table, values) in enumerate(iter_inserts(str(source)), start=1):
            if current_table != table:
                continue
            counters[table]["rows_read"] += 1
            if len(values) != len(columns):
                _reject(
                    rejects,
                    counters[table],
                    row_number,
                    f"column count {len(values)} does not match DDL columns {len(columns)}",
                    values,
                )
                continue
            record: dict[str, str | None] = {}
            reason: str | None = None
            try:
                for column, (kind, value) in zip(columns, values):
                    record[column.name] = convert(column, kind, value, counters[table])
            except Rejected as error:
                reason = str(error)
            if reason is None:
                key = primary_key(record, key_columns)
                if key in seen:
                    counters[table]["duplicate_primary_key"] += 1
                    reason = f"duplicate primary key {key_columns}={list(key)}"
                else:
                    seen.add(key)
            if reason is not None:
                _reject(rejects, counters[table], row_number, reason, values)
                continue
            cells = ["\\N" if record[column.name] is None else copy_escape(record[column.name]) for column in columns]
            tsv.write("\t".join(cells) + "\n")
            counters[table]["rows_written"] += 1


def _reject(handle, counter: dict[str, int], row: int, reason: str, values: list[tuple[str, object]]) -> None:
    counter["rows_rejected"] += 1
    first = values[0][1] if values else None
    handle.write(
        json.dumps(
            {
                "source_insert_ordinal": row,
                "reason": reason,
                "first_value": None if first is None else str(first)[:60],
                "values": [None if kind == "NULL" else str(value)[:200] for kind, value in values],
            },
            ensure_ascii=False,
        )
        + "\n"
    )


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", default="legacy/sql/NORMALISED_EVENT.sql")
    parser.add_argument("--out", default="build/wom-import")
    parser.add_argument("--tables", default=",".join(PRIMARY_KEYS))
    args = parser.parse_args()

    source = Path(args.source)
    if not source.exists():
        raise SystemExit(f"source file not found: {source}")

    ddl = parse_tables(str(source))
    wanted = [name.strip() for name in args.tables.split(",")]
    counters: dict[str, dict[str, int]] = {}
    for table in wanted:
        if table not in ddl:
            raise SystemExit(f"table {table} is not defined in the dump")
        convert_table(source, Path(args.out), table, ddl[table], counters)
        print(f"{table}: {counters[table]}")

    summary = {
        "source": source.as_posix(),
        "tables": counters,
        "columns": {
            table: [
                {"name": column.name, "type": column.data_type, "length": column.length, "scale": column.scale}
                for column in ddl[table]
            ]
            for table in wanted
        },
    }
    (Path(args.out) / "import-summary.json").write_text(
        json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8"
    )
    print(f"wrote {Path(args.out) / 'import-summary.json'}")


if __name__ == "__main__":
    main()
