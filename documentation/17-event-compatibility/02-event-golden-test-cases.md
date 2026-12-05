# 02 — Event golden test case design

## Dataset proposal

`EV-SYNTH-01` is a **proposed**, owner-unapproved fixture. It contains only synthetic identifiers and should be loaded only into a disposable test DB or unit-test database. It is not sourced from `NORMALISED_EVENT.sql` or the SIT workbook.

| Synthetic ID | Parent | A-party | External file record | Start timestamp | Class | Type | Source | Optional edge |
|---:|---:|---|---|---|---:|---:|---|---|
| 910001 | null | `SYNTH-PARTY-A` | `SYNTH-BATCH-A-01` | 2026-05-10 00:00:00 | -2 | 7001 | `SYNTH-HLR` | Lower date boundary; charge 0 |
| 910002 | 910001 | `SYNTH-PARTY-A` | `SYNTH-BATCH-A-01` | 2026-05-10 12:00:00 | -1 | 7002 | `SYNTH-WOM` | Child row; null B-party/charge |
| 910003 | 910001 | `SYNTH-PARTY-A` | `SYNTH-BATCH-A-02` | 2026-05-11 23:59:59 | 0 | 7001 | `SYNTH-HLR` | Upper date boundary |
| 910004 | null | `SYNTH-PARTY-B` | `SYNTH-BATCH-B-01` | 2026-05-12 00:00:00 | 1 | 7003 | `SYNTH-SCG` | Error class and non-null message |
| 910005 | null | null | null | null | 1 | null | null | Null search fields and timestamps |

Add generated rows through 910012 for page/sort coverage; use distinct `SYNTH-PARTY-*`, batch IDs, dates and class codes. Fixture generator must define the order explicitly and not use data from legacy exports. The Business Owner must approve the expected Legacy outputs before these become a golden acceptance suite.

## Cases

Legend: `DOCUMENTED_EXPECTATION` = source/document points to expected behavior but not approved runtime output; `NEED_CLARIFICATION` = expected legacy result cannot be inferred safely. Expected outputs below are for synthetic inputs only.

| Test ID | Input / assertion | Expected result | Legacy evidence / status |
|---|---|---|---|
| EV-G01 | No search criteria; first page | All fixture rows match; count equals fixture rows; stable default sort must be owner-confirmed | Default legacy filter/order/lot `NEED_CLARIFICATION` |
| EV-G02 | Search one exact Normalised Event ID `910001` | Row 910001 if exact and substring semantics confirmed | Field inventory documents partial match; `DOCUMENTED_EXPECTATION` |
| EV-G03 | Search ID substring `1001` | Rows whose string form contains substring; case irrelevant for digits | `DOCUMENTED_EXPECTATION`; Oracle numeric conversion needs confirmation |
| EV-G04 | Search one A-party `SYNTH-PARTY-A` | Rows 910001–910003 | Partial case-insensitive behavior in existing inventory; `DOCUMENTED_EXPECTATION` |
| EV-G05 | Combine A-party + class=1 | Only matching synthetic error rows for party | Multi-predicate AND/OR behavior needs exact legacy SQL; `NEED_CLARIFICATION` |
| EV-G06 | Date `from=to=2026-05-10T00:00:00` | Row at exact boundary included if bounds inclusive | Existing field inventory says inclusive; `DOCUMENTED_EXPECTATION` |
| EV-G07 | Date range `2026-05-10T00:00:00` through `2026-05-11T23:59:59` | Boundary rows included; row 910004 excluded | Date precision/timezone needs owner confirmation; `DOCUMENTED_EXPECTATION` |
| EV-G08 | Reversed date range | Define whether validation error or empty set | UI validates; server behavior not established; `NEED_CLARIFICATION` |
| EV-G09 | Nonexistent synthetic A-party | Empty page, total 0, export/error behavior captured | Empty-state screenshot/documented UI; backend parity `DOCUMENTED_EXPECTATION` |
| EV-G10 | Page 0, then page 1 with fixed size and explicit sort | No overlap; total stable; ordering deterministic | Legacy page/lot model unknown; `NEED_CLARIFICATION` |
| EV-G11 | Sort ID/date ascending and descending | Values monotonic; ties require documented secondary key | Legacy server sort and null placement unknown; `NEED_CLARIFICATION` |
| EV-G12 | Null party/date/charge fields | Nulls remain null/empty per field mapping; no invented zero | Null conversion rules not approved; `NEED_CLARIFICATION` |
| EV-G13 | Parent=910001 | Direct child candidates 910002/910003 only if direct-child semantics approved | Legacy history relation unknown; `NEED_CLARIFICATION` |
| EV-G14 | Event History for 910001 | Record child IDs, order, type labels, nulls and count | Exact legacy join/traversal/order unknown; `NEED_CLARIFICATION` |
| EV-G15 | Class/type filter | Exact codes select expected synthetic rows; unknown code behavior recorded | UI documents exact code; null/unknown behavior `DOCUMENTED_EXPECTATION` |
| EV-G16 | Summary by class/type with date/source filters | Counts reconcile to matching synthetic rows | Legacy aggregate SQL and null grouping unknown; `NEED_CLARIFICATION` |
| EV-G17 | Dashboard by event type and class buckets | Each status count sums to selected synthetic event population | Class codes documented; grouping query/default date `NEED_CLARIFICATION` |
| EV-G18 | Dashboard by system/source | Synthetic system buckets reconcile to event_source values | Legacy system mapping unknown; `NEED_CLARIFICATION` |
| EV-G19 | User without Event Info VIEW permission | Denied by backend; no event row returned | Modern policy, tested in API integration tests; not Legacy compatibility |
| EV-G20 | User with VIEW but no UPDATE submits action | Denied; no business side effect; attempted action audit behavior captured | Modern placeholder action permission; legacy action policy `NEED_CLARIFICATION` |

## Reproducibility requirements

Fixture seed/reset belongs in isolated test resources only. Record DB schema/migration version, timezone, filters, API version, page/sort, expected row IDs/count and error code. Do not include subscriber identifiers, real order IDs or request bodies in logs, traces or screenshots. Mark a case `COMPATIBILITY_VERIFIED` only after owner-approved identical inputs run against an approved Legacy non-production environment and the observable diff is reviewed.

