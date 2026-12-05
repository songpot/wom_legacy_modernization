# 05 — Modernized capability inventory

Evidence is the current implementation, not a statement of legacy compatibility.

| Area | Current implementation | Evidence | Status |
|---|---|---|---|
| Event search/list/detail/history | Read-only REST API and Next UI over imported PostgreSQL POC data | `apps/web/src/app/event-info/**`; `apps/backend/wom-api/src/main/java/com/cat/wom/api/event/**`; `wom-application/.../event/**`; integration/E2E tests | `IMPLEMENTED`, some `INTEGRATION_TESTED`; legacy behavior parity unverified |
| Summary/dashboard/by-system/SY | Query endpoints and pages, with some actions intentionally placeholders | `apps/web/src/app/event-info/{event-summary,event-dashboard,event-dashboard-by-system,sy}/**`; event API/application | `IMPLEMENTED`; exact aggregate parity unverified |
| Reference type/code | CRUD/list API and UI; delete/disable semantics in POC | `apps/web/src/app/base-info/**`; backend `basedata/**`; Flyway V3 | `IMPLEMENTED`, tested; source legacy constraints need field parity review |
| Profile/menu/user/permissions | POC security tables, CRUD, password hashing and permission APIs | `apps/web/src/app/security/**`; backend `security/**`; Flyway V4 | `IMPLEMENTED`, tested; no OIDC production sign-in or proven legacy authorization parity |
| Audit | New audit entry design for modern mutations | `apps/backend/wom-infrastructure/src/main/resources/db/migration/poc/V5__audit.sql`; audit module | `IMPLEMENTED`; legacy audit equivalence not established |
| Order technical domain | Order/items/steps/status history/idempotency/outbox; V6–V7 | backend `wom-domain/**/order`, application `order/**`, V6/V7 migration, API order routes | `IMPLEMENTED`; technical model is new, not verified legacy order state |
| Worker/retry/lease | Outbox claim lease/fencing, bounded retries and worker lifecycle | `apps/backend/wom-worker/**`, `apps/backend/wom-infrastructure/**`; unit tests | `IMPLEMENTED`, `UNIT_TESTED`/local integration evidence |
| SOAP boundary | XML adapter/parser and local Mock SOAP; real mode refuses/unverified contract | `apps/backend/wom-infrastructure/.../integration/soap/**`; `apps/backend/wom-mock-soap/**` | `IMPLEMENTED` technically; external compatibility `NEED_CLARIFICATION` |
| API contract exposed to new UI | REST `/api/ui/v1/**`, Next BFF `/api/wom/*` | `documentation/10-wom-backend/openapi.yaml`; `apps/web/src/app/api/wom/[...path]/route.ts` | `IMPLEMENTED`; unrelated to legacy SOAP contract |
| Database | PostgreSQL schemas `event`, `basedata`, `security`, `audit`, `integration`, `legacy_import` | Flyway `apps/backend/wom-infrastructure/src/main/resources/db/migration/poc/**`; importer `tools/wom-data-profiler/**` | `IMPLEMENTED` for POC; Oracle mapping not verified |
| Build/runtime | Root Compose db/api/web/worker/mock-soap with local-only binds and health checks | `docker-compose.yml`, `apps/**/Dockerfile*`, `.env.example` | `IMPLEMENTED`; deploy/runtime hardening not assessed |

Latest recorded verification: Maven 116 tests, Web typecheck/build, Compose image builds and order Playwright 1/1 passed using an isolated synthetic stack; no live legacy calls, no CI workflow run, and old 32 SIT-data E2E not rerun. Evidence in [sprint verification](../14-reliable-order-processing/README.md) and [E2E report](../13-e2e-stabilization/04-e2e-test-report.md).
