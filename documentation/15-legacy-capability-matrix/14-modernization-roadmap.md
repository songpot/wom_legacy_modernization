# 14 — Evidence-based modernization roadmap

Priorities below follow the risk register. No phase assumes production access or business approval that has not been recorded.

| Phase | Priority | Work | Exit evidence |
|---|---|---|---|
| 0. Evidence and safety baseline | P0 | Confirm owners; protect/redact SIT workbook; classify live vs backup Java/PHP modules; obtain approved API revision and metadata-only DB export | Signed inventory scope, secret/data handling decision, owner map, current contract bundle |
| 1. Contract and security gate | P0 | Resolve SOAP/WSDL/auth/error/retry/idempotency questions; map consumers; decide IdP and per-operation authorization | Approved contract baseline, threat/security review, test endpoint and synthetic credentials |
| 2. Event behavior compatibility | P1 | Build golden cases for search filters, pagination/lot, detail/history, summary/dashboard/by-system; compare old and new observable outputs | Reviewed field/query mappings; automated parity report against approved data |
| 3. Order orchestration compatibility | P1 | Map legacy order sequence/states/revisions/partial outcomes; compare current order/outbox model to approved operation flows | Explicit state/step mapping, replay/compensation rules, contract-tested SOAP adapter in controlled SIT |
| 4. Core business domain decisions | P1 | Decide customer/credit/payment/product/group scope; define requirements and dependencies before building | Approved requirements, data mappings, risk sign-off; no Credit POC reuse |
| 5. Data migration and Oracle strategy | P1 | Map constraints/types/views/sequences/jobs, define reconciliation and rollback; assess supported Oracle target | Metadata-backed mapping, non-production migration rehearsal, signed reconciliation |
| 6. Batch, files and notifications | P2 | Inventory scheduler/file routes, bulk/map/attachment/SMS/CRM flows; design observability, dedupe and recovery | Owner-approved file/API contracts and repeatable failure/recovery tests |
| 7. Operational readiness | P2 | Production identity/secrets, telemetry, alerting, backup/restore, worker drain/replay, runbooks and load/failover | Operational acceptance, security review, SLO evidence and deployment approval |

## Recommended next phase

Start with **Phase 0: Evidence and safety baseline**, then Phase 1. The current hard blocker is contract/behavior uncertainty, not implementation volume. Do not connect the POC worker to external OCS/CBS/HLR/SCG until contract, security and side-effect controls are approved. Keep existing local mock verification as a technical regression signal only.
