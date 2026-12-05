# 08 — Event closure checklist

| Acceptance criterion | Status | Evidence / blocker |
|---|---|---|
| All Event capabilities traced or explicit gaps recorded | Partial / complete for analysis | Traceability matrix covers Search, Detail, History, Summary, both dashboards, SY Info, paging/sort, date, fields, auth and export. Opaque source/runtime limits are explicit. |
| Legacy SQL/query analyzed where readable | Partial | SY Info SQL is confirmed. Search/detail/summary/dashboard candidates are compressed wrappers. |
| Database dependencies identified | Partial | Table DDL and missing `normalised_event_v` definition recorded; no catalog metadata supplied. |
| Deterministic synthetic fixture contains no real data | Yes, definition only | Generator defines 12 synthetic records; generated SQL is guarded to `wom_poc_test`. Not executed. |
| Expected results provenance and approval explicit | Yes | Dataset facts are separate from behavioral assumptions; Business Owner approval remains absent. |
| Existing Modern regression tests executed | No | Maven/Node unavailable; Docker Engine and configured test DB unavailable. |
| Failures and environment limits documented | Yes | Test execution report lists each blocked command/preflight; historical results are separately labeled. |
| Differences classified | Yes | Gap register records unknowns as clarification/environment gaps; no unsupported defect claims. |
| Clarification register updated | Yes, Sprint 17 register | See EVG-01 through EVG-08. Existing unrelated sprint registers were left unchanged. |
| Evidence reproducible | Partial | Source lines and generator are reproducible; database execution and runtime comparison await access/approval. |
| Documentation complete and internally consistent | Yes, for this evidence-limited closure | All ten Sprint 17 documents exist; status is pending runtime compatibility. |
| No unapproved Legacy/Oracle/external access | Yes | No runtime calls or database access occurred; no containers were started. |
| `COMPATIBILITY_VERIFIED` / `SIT_VERIFIED` claimed | No | Both remain 0. |

## Closure decision

Sprint 17 is closed as **analysis and evidence preparation only** with status `ANALYSIS_COMPLETE_RUNTIME_COMPATIBILITY_PENDING`. Runtime compatibility closure is blocked by owner-approved expected outputs, Legacy/Oracle non-production access and a runnable isolated Modern test environment. This sprint is not certified as fully passing its execution acceptance criteria.

## Required next actions

1. Business Owner approves or revises synthetic expected results.
2. DBA supplies the `normalised_event_v` definition/object metadata and Oracle precision/timezone details.
3. Legacy Owner supplies approved readable Event query source or supervises a controlled non-production execution.
4. QA/Platform supplies Maven/Java, Node and an isolated PostgreSQL runner; execute the commands in the test report.
5. Run identical inputs on both sides, review field-level machine-readable differences, then seek Business/API/Security Owner sign-off.
