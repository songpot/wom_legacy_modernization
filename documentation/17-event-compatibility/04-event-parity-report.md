# 04 — Event parity report

## Result

**No Legacy-vs-modern runtime comparison was possible in this sprint.** No approved Legacy execution environment, Oracle connection, complete `normalised_event_v` definition or owner-approved synthetic expected-output set was available. Therefore:

- `COMPATIBILITY_VERIFIED`: **0 Event capabilities**.
- `SIT_VERIFIED`: **0 Event capabilities in this sprint evidence**.
- Legacy source/document observations below remain `LEGACY_CONFIRMED` or `DOCUMENTED_EXPECTATION` only where cited.
- Modern API behavior is locally testable, but a local PostgreSQL result alone does not prove compatibility.

## Required parity capture

| Capability | Modern observable to capture | Legacy expected result | Status |
|---|---|---|---|
| Search | IDs, projected values, total, order, page/size, nulls, boundary timestamps | Exact PHP/Oracle query and result for same synthetic fixture | `DOCUMENTED_EXPECTATION` / pending owner |
| Detail | Every displayed field, editability, attachment marker | Legacy query projection and action behavior | `NEED_CLARIFICATION` |
| History | Related records, sort, count, labels, nulls | Actual history join/traversal | `NEED_CLARIFICATION` |
| Summary | Group key, counts, null bucket, ordering | Legacy aggregation SQL/view | `NEED_CLARIFICATION` |
| Dashboard | Queue/Process/Success/Error totals and date window | Legacy query/status mapping | `NEED_CLARIFICATION` |
| By System | System names, status totals, unknown source behavior | Legacy system derivation/grouping | `NEED_CLARIFICATION` |
| Authorization | Allowed/denied user operation and audit record | Server-side legacy role check for endpoint | `NEED_CLARIFICATION` |

## Regression status

Sprint 16 code changes: OIDC issuer binding fix; local API key defaults removed; dev-key filter excludes production profiles; Playwright artifacts disabled. Regression test/build results will be recorded here after the isolated Compose run. The earlier Sprint 13 report has 32/32 Event UI E2E on its prior environment; this is historical test evidence and is not a new Sprint 16 parity result.

## Closure criteria

1. Approve `EV-SYNTH-01` and expected outputs; no workbook/real subscriber values.
2. Obtain Legacy runtime and required SQL view definitions in controlled non-production environment.
3. Run identical criteria and fixture against Legacy and modern implementation.
4. Compare IDs, fields, nulls, counts, sort, paging, timestamps, errors and permission outcomes using a machine-readable diff.
5. Have Business Owner, API Owner and Security Owner accept discrepancies or approve compatibility labels.

