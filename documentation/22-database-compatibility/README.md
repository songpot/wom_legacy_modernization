# Database and Oracle Compatibility

> Last reviewed: 2026-12-05. Oracle readiness: `BLOCKED`; PostgreSQL is isolated POC only.

## WOM-specific evidence

The supplied Oracle SQL inventory is incomplete for views, sequences, triggers, stored objects, grants, jobs and consumers. `normalised_event_v` is referenced but its definition was not found in the supplied dump. The 1.79 GB `NORMALISED_EVENT.sql` was streamed for keyword/statement counts only; no row values were extracted. The user approval for isolated evaluation does not remove the requirement to classify the detected sensitive-domain fields safely. See [reconciliation/data safety](07-data-quality-and-reconciliation.md) and the [database issue register](09-database-clarification-register.md).

> Package status: `PROPOSED`. Document creation does not approve requirements or prove capability.

## Documents

- [01-legacy-oracle-schema-inventory](01-legacy-oracle-schema-inventory.md)
- [02-database-object-dependency-map](02-database-object-dependency-map.md)
- [03-oracle-postgresql-type-mapping](03-oracle-postgresql-type-mapping.md)
- [04-sql-compatibility-matrix](04-sql-compatibility-matrix.md)
- [05-transaction-and-locking-strategy](05-transaction-and-locking-strategy.md)
- [06-data-migration-mapping](06-data-migration-mapping.md)
- [07-data-quality-and-reconciliation](07-data-quality-and-reconciliation.md)
- [08-oracle-non-production-test-plan](08-oracle-non-production-test-plan.md)
- [09-database-clarification-register](09-database-clarification-register.md)

## Evidence boundaries

- See the [modernization blueprint](../08-modernization-blueprint/README.md) and current implementation records, including [backend status](../10-wom-backend/08-implementation-status.md), [Sprint 17](../17-event-compatibility/README.md), and [Sprint 18](../18-wsdl-contract-analysis/README.md).
- Existing POC behavior does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- Missing evidence remains `NOT_VERIFIED`; unresolved owner input remains `NEED_CLARIFICATION`.
- Use owner roles, never personal names. Do not add secrets, subscriber data, production endpoints or raw exports.
