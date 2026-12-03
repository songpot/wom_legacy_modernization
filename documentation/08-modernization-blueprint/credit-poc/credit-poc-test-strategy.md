# Credit POC — Test Strategy and Results

> Only executed results are reported. Oracle compatibility is **not tested** and not claimed.

## 1. Levels

| Level | Location | Tooling | Scope |
|---|---|---|---|
| Unit | `apps/api/src/test/.../CreditApplicationServiceTest` | JUnit 6 + AssertJ | Permissive rules, version conflicts, lifecycle, audit snapshots |
| Integration | `CreditApiIntegrationTest`, `AuditAtomicityIntegrationTest` | Spring Boot test + Testcontainers PostgreSQL 17 + real HTTP | Auth, RBAC, CRUD, search, audit, immutability, rollback |
| Frontend static | `apps/web` | ESLint 9, `tsc --noEmit`, `next build` | Strict typing, lint, production build |
| E2E | `apps/web/e2e/credit-workflow.spec.ts` | Playwright 1.65.2 against Docker Compose | Full operator workflow + viewer restrictions |

## 2. Backend test cases

Unit (5):

1. Create marks `ACTIVE`/`USER`, preserves unknown type, negative amount and reversed period, writes
   CREATE audit with actor and correlation id.
2. Stale version is rejected without saving.
3. Update keeps creation metadata and records before/after.
4. Deactivation is soft, keeps the row, and cannot repeat.
5. Unknown record raises not-found.

Integration (8):

1. Anonymous and invalid tokens → 401 with `problem+json`.
2. VIEWER can read, cannot create → 403.
3. Operator CRUD: create → audit CREATE → update → audit before/after → stale update 409 →
   deactivate → second deactivate 409 → audit DEACTIVATE.
4. Unconfirmed values (unknown type, `-1.25`, end before start, no name) preserved verbatim.
5. Overlong identity → 400 `validation_failed`.
6. Pagination, sorting, status filter and name filter.
7. Audit cannot be mutated: PUT/DELETE `/audit` → 405; direct SQL UPDATE/DELETE rejected by trigger.
8. Audit failure rolls the credit insert back (mocked audit port → 500, zero rows).

## 3. Executed results

```text
$ cd apps/api && mvn -B test
Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

```text
$ cd apps/web && npm run lint && npx tsc --noEmit && npm run build
LINT_EXIT=0
TSC_EXIT=0
BUILD_EXIT=0
```

E2E: run against the Compose stack with `E2E_BASE_URL` (default `http://127.0.0.1:3000`). The result
of the executed run is recorded in `credit-poc-implementation-report.md`; if the stack was unavailable,
the report states that instead of claiming a pass.

## 4. E2E workflow mapping

| Step | Assertion |
|---|---|
| 1–2 Login as OPERATOR | redirected to `/credits`, create button visible |
| 3 Search | identity filter returns the table |
| 4 Open detail | detail panel visible |
| 5 Create | created record URL + values |
| 6 Appears in list | filtered list contains the new name |
| 7–8 Edit | updated amount rendered as `2,500.00` |
| 9–10 Audit | CREATE/UPDATE rows, actor `POC Operator`, before 1500 / after 2500 |
| 11–12 Deactivate | status tag becomes `INACTIVE` |
| 13 Logout | redirected to `/login` |
| 14–15 VIEWER read | list/detail readable, write buttons absent |
| 16 VIEWER write denied | direct `POST /api/credits` → 403 |

## 5. Not covered

- Oracle compatibility suite (no sandbox; all `OC-*` cases blocked).
- Performance/load and accessibility audits.
- Idempotency-key replay (not implemented).
- Multi-user concurrent update through two browsers (covered at API level by version conflict).
- Production IdP flows (POC uses mock sessions).
