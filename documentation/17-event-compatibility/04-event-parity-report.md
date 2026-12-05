# 04 — Event parity report

## Result

**No Legacy-vs-Modern runtime comparison was possible in Sprint 17.** No approved Legacy execution environment, Oracle connection, complete `normalised_event_v` definition or owner-approved synthetic expected-output set was available. Test/build tools and the configured isolated PostgreSQL service were also unavailable in this host. Therefore:

- `COMPATIBILITY_VERIFIED`: **0 Event capabilities**.
- `SIT_VERIFIED`: **0 Event capabilities in this sprint evidence**.
- Only cleartext SY Info SQL and supplied DDL facts are `LEGACY_CONFIRMED`; other Legacy behavior remains `NEED_CLARIFICATION` because its query wrappers are opaque or evidence lacks owner approval.
- Modern behavior is implemented and has existing test source, but no Sprint 17 test was run. Earlier test results are historical, not new evidence.
- Status: `ANALYSIS_COMPLETE_RUNTIME_COMPATIBILITY_PENDING`; no capability is `COMPATIBILITY_VERIFIED` or `SIT_VERIFIED`.

## Required parity capture

| Capability | Modern observable to capture | Legacy expected result | Status |
|---|---|---|---|
| Search | IDs, projected values, total, order, page/size, nulls, boundary timestamps | Opaque PHP wrapper prevents exact query recovery; runtime input/output still required | `NEED_CLARIFICATION` |
| Detail | Every displayed field, editability, attachment marker | Legacy query projection and action behavior | `NEED_CLARIFICATION` |
| History | Related records, sort, count, labels, nulls | Actual history join/traversal | `NEED_CLARIFICATION` |
| Summary | Group key, counts, null bucket, ordering | Legacy aggregation SQL/view | `NEED_CLARIFICATION` |
| Dashboard | Queue/Process/Success/Error totals and date window | Legacy query/status mapping | `NEED_CLARIFICATION` |
| By System | System names, status totals, unknown source behavior | Legacy system derivation/grouping | `NEED_CLARIFICATION` |
| SY Info | Matched event fields, no-match and error outcome | Cleartext static query is known; controlled response comparison still required | `LEGACY_CONFIRMED` for query only; runtime pending |
| Paging/sorting | Row IDs, total, page/size and stable tie order | Legacy limit/page model and order unknown | `NEED_CLARIFICATION` |
| Date filtering | Boundary rows, precision and invalid range behavior | Search date column and date-window semantics unknown | `NEED_CLARIFICATION` |
| Field mapping | Types, values, null/empty and precision | Supplied table DDL only; view/runtime mapping unknown | Partial, `NEED_CLARIFICATION` |
| Authorization | Allowed/denied user operation and audit record | Server-side legacy role check for endpoint | `NEED_CLARIFICATION` |
| Export | Modern client-side CSV exports exist; Legacy export support/contract is not verified | Approved Legacy endpoint, fields/order/encoding, all-rows versus lot behavior and authorization | Modern `MODERN_IMPLEMENTED`; Legacy parity `NOT_IN_SCOPE` until support is evidenced (`NEED_CLARIFICATION`) |

## Regression status

Sprint 16 reports recorded 118 passing Maven tests and web build/typecheck, alongside a 1/33 E2E run against an empty isolated DB; those remain historical. In Sprint 17, Maven, Node and Docker were unavailable and the test DB port was closed, so no regression/build result is claimed. No Event E2E was run because prior evidence warns that Event specs may read SIT-backed data and artifacts are disabled for that reason.

## Closure criteria

1. Approve `EV-SYNTH-01` and expected outputs; no workbook/real subscriber values.
2. Obtain Legacy runtime and required SQL view definitions in controlled non-production environment.
3. Run identical criteria and fixture against Legacy and modern implementation.
4. Compare IDs, fields, nulls, counts, sort, paging, timestamps, errors and permission outcomes using a machine-readable diff.
5. Have Business Owner, API Owner and Security Owner accept discrepancies or approve compatibility labels.

