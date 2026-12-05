"""Streaming parser for the Navicat Oracle dump ``legacy/sql/NORMALISED_EVENT.sql``.

The dump is ~1.8 GB and contains multi-line ``ERROR_MESSAGE`` values, so the file
is parsed statement-by-statement without loading it into memory.  Nothing here
knows about PostgreSQL; it only turns Oracle ``INSERT`` statements into
Python values so the profiler and the importer share exactly one parser.
"""

from __future__ import annotations

import re
from dataclasses import dataclass
from typing import Iterator

TABLE_RE = re.compile(r'^INSERT INTO "CAT_RTC_OM"\."([A-Z0-9_]+)" VALUES \((.*)\)\s*;$', re.S)
DDL_HEADER_RE = re.compile(r'^CREATE TABLE "CAT_RTC_OM"\."([A-Z0-9_]+)" \(')
COLUMN_RE = re.compile(r'"([A-Z0-9_]+)"\s+([A-Z0-9]+)(?:\((\d+)(?:,(\d+))?)?')

DATE_FORMAT = "%Y-%m-%d %H:%M:%S"


class IncompleteStatement(ValueError):
    """Raised while a statement has not been fully read yet."""


@dataclass(frozen=True)
class Column:
    name: str
    data_type: str
    length: int | None
    scale: int | None
    not_null: bool = False


def iter_statements(path: str, encoding: str = "utf-8") -> Iterator[str]:
    """Yield complete SQL statements (terminated by ``;`` outside quotes)."""
    buffer: list[str] = []
    with open(path, "r", encoding=encoding, errors="replace", newline="") as handle:
        for line in handle:
            stripped = line.rstrip("\r\n")
            if not buffer and (not stripped or stripped.startswith("--") or stripped.startswith("/*")):
                continue
            buffer.append(line)
            if not _statement_complete("".join(buffer)):
                continue
            statement = _strip_comments("".join(buffer)).strip()
            buffer.clear()
            if statement:
                yield statement


def _statement_complete(text: str) -> bool:
    """Cheap completeness check: last non-space char is ``;`` outside a literal."""
    in_quote = False
    index = 0
    length = len(text)
    while index < length:
        char = text[index]
        if char == "'":
            if in_quote and index + 1 < length and text[index + 1] == "'":
                index += 1
            else:
                in_quote = not in_quote
        index += 1
    return not in_quote and text.rstrip().endswith(";")


def _strip_comments(text: str) -> str:
    lines = [line for line in text.splitlines() if not line.lstrip().startswith("--")]
    return "\n".join(lines)


def parse_tables(path: str, encoding: str = "utf-8") -> dict[str, list[Column]]:
    """Read ``CREATE TABLE`` blocks and return columns per table, in file order."""
    tables: dict[str, list[Column]] = {}
    for statement in iter_statements(path, encoding):
        if not statement.upper().startswith("CREATE TABLE"):
            continue
        normalised = " ".join(statement.replace("\r", " ").replace("\n", " ").split())
        match = DDL_HEADER_RE.match(normalised)
        if not match:
            continue
        table = match.group(1)
        body = _extract_body(normalised, match.end() - 1)
        columns: list[Column] = []
        for raw in _split_top_level(body):
            col = COLUMN_RE.match(raw.strip())
            if not col:
                continue
            columns.append(
                Column(
                    name=col.group(1),
                    data_type=col.group(2),
                    length=int(col.group(3)) if col.group(3) else None,
                    scale=int(col.group(4)) if col.group(4) else None,
                    not_null="NOT NULL" in raw.upper(),
                )
            )
        tables[table] = columns
    return tables


def _extract_body(text: str, open_index: int) -> str:
    """Return the text between the outermost parentheses starting at ``open_index``."""
    depth = 0
    index = open_index
    start = open_index + 1
    while index < len(text):
        char = text[index]
        if char == "(":
            depth += 1
        elif char == ")":
            depth -= 1
            if depth == 0:
                return text[start:index]
        index += 1
    raise IncompleteStatement("unterminated CREATE TABLE body")


def _split_top_level(body: str) -> list[str]:
    parts: list[str] = []
    depth = 0
    current: list[str] = []
    in_quote = False
    for char in body:
        if char == "'":
            in_quote = not in_quote
        if not in_quote:
            if char == "(":
                depth += 1
            elif char == ")":
                depth -= 1
            elif char == "," and depth == 0:
                parts.append("".join(current))
                current = []
                continue
        current.append(char)
    if current:
        parts.append("".join(current))
    return parts


def parse_insert(statement: str) -> tuple[str, list[tuple[str, object]]]:
    """Parse one ``INSERT`` statement into ``(table, [(kind, value), ...])``.

    ``kind`` is one of ``NULL``, ``STR``, ``NUM``, ``DATE``, ``HEX``.
    """
    match = TABLE_RE.match(statement)
    if not match:
        raise ValueError(f"not an INSERT statement: {statement[:80]!r}")
    table = match.group(1)
    body = match.group(2)
    values: list[tuple[str, object]] = []
    index = 0
    length = len(body)
    while index < length:
        char = body[index]
        if char in " \t\r\n,":
            index += 1
            continue
        token, index = _parse_value(body, index)
        values.append(token)
    return table, values


def _parse_value(body: str, index: int) -> tuple[tuple[str, object], int]:
    length = len(body)
    if body.startswith("NULL", index):
        return ("NULL", None), index + 4
    if body.startswith("TO_DATE(", index):
        end = body.index(")", index)
        literal = body[index + len("TO_DATE(") : end]
        value = _split_literals(literal)[0]
        return ("DATE", value), end + 1
    if body.startswith("HEXTORAW(", index):
        end = body.index(")", index)
        literal = body[index + len("HEXTORAW(") : end].strip().strip("'")
        return ("HEX", literal), end + 1
    if body[index] == "'":
        literal, end = _read_literal(body, index)
        return ("STR", literal), end
    end = index
    while end < length and body[end] not in ",)":
        end += 1
    raw = body[index:end].strip()
    try:
        return ("NUM", raw), end
    except ValueError:  # pragma: no cover - defensive
        raise ValueError(f"unparseable numeric literal {raw!r}") from None


def _read_literal(body: str, index: int) -> tuple[str, int]:
    index += 1
    chars: list[str] = []
    length = len(body)
    while index < length:
        char = body[index]
        if char == "'":
            if index + 1 < length and body[index + 1] == "'":
                chars.append("'")
                index += 2
                continue
            return "".join(chars), index + 1
        chars.append(char)
        index += 1
    raise IncompleteStatement("unterminated string literal")


def _split_literals(text: str) -> list[str]:
    values: list[str] = []
    index = 0
    length = len(text)
    while index < length:
        if text[index] == "'":
            value, index = _read_literal(text, index)
            values.append(value)
        else:
            index += 1
    return values


def iter_inserts(path: str, encoding: str = "utf-8") -> Iterator[tuple[str, list[tuple[str, object]]]]:
    for statement in iter_statements(path, encoding):
        if statement.startswith('INSERT INTO "CAT_RTC_OM"'):
            yield parse_insert(statement)
