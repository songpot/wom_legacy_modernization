# Credit POC — Sample Data Mapping (`NORMALISED_EVENT.sql`)

## 1. Purpose

Record what the user-provided `legacy/sql/NORMALISED_EVENT.sql` actually contains, which credit
fields can be populated from it, which cannot, and how the repeatable import works.

## 2. Source facts (observed)

| Item | Value |
|---|---|
| File | `legacy/sql/NORMALISED_EVENT.sql` (Oracle 12.2 Navicat dump, schema `CAT_RTC_OM`) |
| Size | 1,788,057,247 bytes / 1,974,137 lines |
| Table | `NORMALISED_EVENT` — event / HLR work-order history |
| Columns | 76 (party A/B/C, event type, charge, rate band, 20 general fields, error message) |
| Sensitive content | MSISDN-like party ids, operation commands, embedded credentials in work-order text |
| Credit columns | **none** — no credit limit, credit type, effective start/end or credit status |

Rows are multi-line because error messages contain newlines; a line-based `grep` is not a valid row
parser. `scripts/derive-sample-data.py` streams the dump, tracks quote/parenthesis state, and parses
`TO_DATE`, quoted strings, numbers, `NULL` and `HEXTORAW` tokens.

## 3. Extraction run (evidence)

Command:

```bash
python scripts/derive-sample-data.py \
  --source legacy/sql/NORMALISED_EVENT.sql \
  --out-sql-samples data/sample/normalised_event_identities.csv \
  --out-report data/sample/normalised_event_sample_report.json \
  --max-identities 2000 --max-rows 300000
```

Result:

| Metric | Value |
|---|---|
| Rows parsed | 254,714 |
| Rows with `A_PARTY_ID` | 142,468 |
| Distinct identities exported | 2,000 (cap reached, `stopped_early = true`) |
| Identities with a name | 28 |
| Non-zero charge rows seen | recorded in the JSON report |

The cap is a technical sampling rule, not a business rule. Raise `--max-identities`/`--max-rows` to
extract more; the POC import is capped separately by `POC_SAMPLE_MAX_RECORDS` (default 2,000).

## 4. Field mapping

| POC field | Source column | Status | Notes |
|---|---|---|---|
| `primary_identity` | `A_PARTY_ID` | ✅ OBSERVED | Exported verbatim (trimmed only for CSV quoting) |
| `customer_name` | `A_PARTY_NAME` | ✅ OBSERVED (mostly absent) | 28 of 2,000 identities have a name; absent stays `NULL` |
| `credit_limit_type` | — | ⛔ NOT PRESENT | Left `NULL`; no AUTO/FIX/TEMP inference |
| `auto_limit` / `fix_limit` / `temp_limit` | — | ⛔ NOT PRESENT | Left `NULL`; `CHARGE` is a billed amount, not a credit limit |
| `effective_start` / `effective_end` | — | ⛔ NOT PRESENT | `LAST_MODIFIED` is event time, not credit validity |
| `status` | — | ⚙️ POC default | Imported rows are `ACTIVE` (POC lifecycle, not a business assertion) |
| `data_origin` | — | ⚙️ TECHNICAL | `OBSERVED_SAMPLE` marks provenance |

`B_PARTY_ID`, `C_PARTY_ID`, `RATE_BAND`, `CHARGE`, `CURRENCY_ID` and event codes were reviewed and
**not** mapped: they describe an event, not a credit limit, and mapping them would invent semantics.

## 5. Import process (repeatable)

1. Run the extractor (above). Output is written under `data/sample/`, which is git-ignored.
2. Start the stack: `docker compose up -d --build`. The API mounts `./data/sample` read-only at
   `/sample`.
3. With `POC_SAMPLE_CSV=/sample/normalised_event_identities.csv`, the seeder imports up to
   `POC_SAMPLE_MAX_RECORDS` rows, skipping duplicate identities and rows without an identity.
4. If the CSV is absent or invalid, the seeder inserts a bounded synthetic set
   (`POC_SYNTHETIC_FALLBACK_RECORDS`, default 200) marked `data_origin=SYNTHETIC`. The UI labels both
   origins, so synthetic rows are never presented as the user's sample.
5. Seeding is skipped entirely when `credit_record` already has rows. To re-import:
   `docker compose down -v` then start again.

## 6. Data validation report

- JSON report: `data/sample/normalised_event_sample_report.json` (counts, date range, event-type
  distribution, missing-credit-field flags).
- CSV schema: `primary_identity,customer_name` — no other columns are consumed.
- Duplicate identities are collapsed; the first non-empty name wins.
- Identity length is capped at 50 chars (legacy `VARCHAR2(50)` for `SUB_CREDIT_LIMIT.PRIMARY_IDENTITY`);
  longer ids are truncated and would be reported by the extractor counts if present.
- No currency, amount or date interpretation is performed.

## 7. Privacy and isolation

- The dump contains operator/customer identifiers and embedded command text. It remains under
  `legacy/` (git-ignored) and the derived CSV is also git-ignored (`data/sample/`).
- The derived file is mounted read-only into the isolated POC stack only; it is not uploaded,
  published or sent to any external service.
- If this dataset is not authorized for wider use, delete `data/sample/` and rely on the labelled
  synthetic fallback.

## 8. Remaining dependency

The provided file cannot supply credit amounts, credit types or validity periods. Those fields remain
`NULL` in imported rows and must come from an authoritative credit dataset or business decision —
recorded as **CLR-064** in `../need-clarification.md`. No value was guessed.
