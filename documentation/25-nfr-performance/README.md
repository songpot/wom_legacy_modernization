# Non-Functional Requirements and Performance

> Last reviewed: 2026-12-05. Performance acceptance: `BLOCKED` by missing owner-approved numeric targets.

This package defines measurable metric slots and test methods without inventing availability, latency, concurrency, throughput, backlog, RTO or RPO values. Local test/build timing is not an NFR result. See [NFR catalog](01-nfr-catalog.md), [API workload dimensions](03-api-performance-targets.md), and [acceptance evidence](08-performance-acceptance-criteria.md).

> Package status: `PROPOSED`. Document creation does not approve requirements or prove capability.

## Documents

- [01-nfr-catalog](01-nfr-catalog.md)
- [02-availability-and-resilience](02-availability-and-resilience.md)
- [03-api-performance-targets](03-api-performance-targets.md)
- [04-database-performance](04-database-performance.md)
- [05-worker-throughput-and-backlog](05-worker-throughput-and-backlog.md)
- [06-load-stress-and-soak-test-plan](06-load-stress-and-soak-test-plan.md)
- [07-monitoring-and-slo](07-monitoring-and-slo.md)
- [08-performance-acceptance-criteria](08-performance-acceptance-criteria.md)

## Evidence boundaries

- See the [modernization blueprint](../08-modernization-blueprint/README.md) and current implementation records, including [backend status](../10-wom-backend/08-implementation-status.md), [Sprint 17](../17-event-compatibility/README.md), and [Sprint 18](../18-wsdl-contract-analysis/README.md).
- Existing POC behavior does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- Missing evidence remains `NOT_VERIFIED`; unresolved owner input remains `NEED_CLARIFICATION`.
- Use owner roles, never personal names. Do not add secrets, subscriber data, production endpoints or raw exports.
