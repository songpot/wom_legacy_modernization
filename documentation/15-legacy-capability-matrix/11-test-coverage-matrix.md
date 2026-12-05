# 11 — Test coverage matrix

Evidence paths are repository-relative. A test passing against PostgreSQL/mock proves the asserted POC behavior only. SIT workbook presence is not a SIT execution report.

| Legacy capability | Modern tests/evidence | Coverage level | Gap to compatibility |
|---|---|---|---|
| Event search/grid/detail/history | `apps/web/e2e/event-info.spec.ts`; backend `UiApiIntegrationTest` / event tests; prior report `documentation/13-e2e-stabilization/04-e2e-test-report.md` | Automated local/integration; 32 legacy UI-oriented cases previously reported, not rerun in latest isolated check | No approved query-level golden comparison against live/approved legacy |
| Summary/dashboard/by-system | same E2E spec and event API integration tests | Automated local | Need compare bucket/count/date/null behavior to legacy result |
| Reference type/code | `UiApiIntegrationTest`, basedata service tests, `apps/web/e2e/event-info.spec.ts` | Unit/integration/UI | Need legacy CRUD validation and transaction parity |
| Profile/menu/user/password | `UiApiIntegrationTest`, security service tests, E2E | Unit/integration/UI | No OIDC/SIT login; mutation authorization matrix and password compatibility not verified |
| Audit | audit service/integration tests (backend test tree) | Automated POC | No legacy audit event comparison |
| Order idempotency/outbox/state | `OrderFoundationIntegrationTest`, application order tests | Unit/integration | Technical state machine does not assert legacy order state compatibility |
| SOAP parsing/transport/config | `SoapHttpTransportTest`, `SoapIntegrationConfigurationTest`, `SoapMessageTest` and worker tests | Unit + local mock | Mock response cannot certify OCS/CBS wire contract |
| Worker lease/retry/recovery | `apps/backend/wom-worker/src/test/**`, retry policy tests | Unit/integration synthetic | No crash/partition/failover equivalence against legacy worker |
| Synthetic order end-to-end | `apps/web/e2e/order-processing.spec.ts` | Chromium local mock; latest result 1/1 | Not SIT; no real legacy endpoint or business result comparison |
| Production Oracle behavior | none | None | No Oracle connection/execution; do not claim compatibility |
| Legacy SOAP API catalog (26) | no adapter/compatibility suite | None | WSDL/XSD/current endpoint and goldens missing |
| HLR/SCG/notification/bulk/attachments | none in modern feature scope | None | Need safe fixtures and integration contracts |

Latest recorded checks: `mvn -B clean verify` 116 passed, Web typecheck/build passed, Compose images and services healthy, order E2E 1/1. Isolated test DB/Mock SOAP only. The earlier 32 SIT-backed UI E2E cases were not rerun in that run; see [sprint verification](../14-reliable-order-processing/README.md). No CI workflow run. `SIT_VERIFIED = 0`, `COMPATIBILITY_VERIFIED = 0` based on evidence available here.
