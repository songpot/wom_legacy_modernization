# Migration and Cutover

> Last reviewed: 2026-12-05. Cutover readiness: `BLOCKED`; no module/date is approved.

Before assigning write ownership, obtain a full CAT_RTC_OM consumer/writer inventory from DBA evidence (grants, database links, jobs and service accounts) plus application/consumer confirmation. The current single-writer direction is an architecture constraint, not an observed complete owner map. No dual-write or production cutover was executed. See [write ownership](03-write-ownership-matrix.md) and [cutover prerequisites](06-cutover-plan.md).

> Package status: `PROPOSED`. Document creation does not approve requirements or prove capability.

## Documents

- [01-migration-principles](01-migration-principles.md)
- [02-legacy-modern-coexistence](02-legacy-modern-coexistence.md)
- [03-write-ownership-matrix](03-write-ownership-matrix.md)
- [04-data-synchronization-strategy](04-data-synchronization-strategy.md)
- [05-module-migration-sequence](05-module-migration-sequence.md)
- [06-cutover-plan](06-cutover-plan.md)
- [07-rollback-and-recovery](07-rollback-and-recovery.md)
- [08-data-reconciliation](08-data-reconciliation.md)
- [09-legacy-decommission-criteria](09-legacy-decommission-criteria.md)
- [10-migration-acceptance-checklist](10-migration-acceptance-checklist.md)

## Evidence boundaries

- See the [modernization blueprint](../08-modernization-blueprint/README.md) and current implementation records, including [backend status](../10-wom-backend/08-implementation-status.md), [Sprint 17](../17-event-compatibility/README.md), and [Sprint 18](../18-wsdl-contract-analysis/README.md).
- Existing POC behavior does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- Missing evidence remains `NOT_VERIFIED`; unresolved owner input remains `NEED_CLARIFICATION`.
- Use owner roles, never personal names. Do not add secrets, subscriber data, production endpoints or raw exports.
