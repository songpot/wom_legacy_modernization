# 06 — Event test execution report

## Sprint 17 execution

| Command / check | Result | Evidence and interpretation |
|---|---|---|
| `mvn -B -pl wom-application -am test` from `apps/backend` | Not run: shell reports `mvn` is not recognized | Maven is absent from PATH. No Maven test is newly passed or failed. |
| `npm run typecheck` from `apps/web` | Not run: no active Node.js version configured | `nvm` reports to install and select a version. |
| `npm run build` from `apps/web` | Not run: no active Node.js version configured | Same environment block. |
| Docker Engine preflight | Not available | `docker version` failed to connect to Docker Desktop Linux Engine named pipe. No container was started or changed. |
| Test PostgreSQL preflight | Not available | `Test-NetConnection 127.0.0.1:25432` returned `False`; this matches test profile's configured `wom_poc_test` endpoint, which was not reachable. |
| Event Playwright E2E | Not run | Existing Event E2E may encounter SIT-backed data; no isolated synthetic E2E stack was available. Traces/screenshots remain disabled as documented in Sprint 16. |
| Legacy-vs-Modern parity | Not run | No approved Legacy runtime/Oracle environment or approved expected-output set. |

## Historical results (not Sprint 17 evidence)

`documentation/10-wom-backend/08-implementation-status.md` records a Sprint 16 run of `mvn -B clean verify` with 118 passing tests and a 1 passed / 32 failed Playwright run on an empty isolated DB; the failures were Event tests without event rows. Those values are retained as history only. `documentation/13-e2e-stabilization/04-e2e-test-report.md` contains earlier results on a different environment and is not evidence of Sprint 17 compatibility.

## Existing test source coverage inspected

- `EventQueryServiceTest` contains unit cases for search, history children, summary/dashboard label resolution and permission denial.
- `UiApiIntegrationTest` seeds test rows inside `@Transactional` tests and covers API paging, filter behavior, detail/history, authorization, invalid page/date and action restrictions; test identifiers are not reproduced here.
- `OidcResourceServerTest` includes unauthenticated, invalid token and issuer-related API cases.
- `apps/web/e2e/event-info.spec.ts` was not run due the SIT data/artifact restriction.

These are source-level coverage observations; Sprint 17 did not execute them. SQL injection, sort allowlist and sensitive-field review are represented in code/tests but remain unexecuted this sprint.

## Fixture validation

`EV-SYNTH-01-v1` is generated from explicit in-repository rows. Static validation in the PowerShell generator enforces 12 rows, unique IDs within the 11-digit range, synthetic-only string values, required error fields and SQL target guard. Regeneration twice produced the same SHA-256: `f4d39ef5a0497183dad2e5cf82fe697648e119333639ec9801fe589a9d99a87a`. The SQL contains parent/child and missing-parent cases, null/empty values, duplicate timestamps, lower/upper/outside dates, several classes/types/sources, zero/non-zero charges and an 11-digit boundary ID. It was not run against PostgreSQL; no database mutation occurred.

## Reproduction when isolated tooling is available

1. Provide Maven and the project Java version; provision a fresh PostgreSQL service matching CI (`wom_poc_test`) on port `25432`, with test-only credentials.
2. Run `mvn -B clean verify` from `apps/backend`.
3. Select the repository's documented Node version and run `npm ci`, `npm run typecheck`, and `npm run build` from `apps/web`.
4. Run Event Playwright only against an explicitly synthetic, isolated stack and keep artifact capture disabled unless the dataset is confirmed synthetic.
5. Do not label a local run `SIT_VERIFIED` or `COMPATIBILITY_VERIFIED`.
