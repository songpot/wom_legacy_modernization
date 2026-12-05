# Production Architecture and Deployment

> Package status: `PROPOSED`. Document creation does not approve requirements or prove capability.

## Documents

- [01-production-logical-architecture](01-production-logical-architecture.md)
- [02-kubernetes-deployment-architecture](02-kubernetes-deployment-architecture.md)
- [03-network-ingress-and-tls](03-network-ingress-and-tls.md)
- [04-api-worker-scaling](04-api-worker-scaling.md)
- [05-database-ha-backup-recovery](05-database-ha-backup-recovery.md)
- [06-configuration-and-secret-management](06-configuration-and-secret-management.md)
- [07-ci-cd-and-release-strategy](07-ci-cd-and-release-strategy.md)
- [08-monitoring-logging-and-alerting](08-monitoring-logging-and-alerting.md)
- [09-disaster-recovery](09-disaster-recovery.md)
- [10-environment-promotion](10-environment-promotion.md)
- [11-deployment-acceptance-checklist](11-deployment-acceptance-checklist.md)

## Evidence boundaries

- See the [modernization blueprint](../08-modernization-blueprint/README.md) and current implementation records, including [backend status](../10-wom-backend/08-implementation-status.md), [Sprint 17](../17-event-compatibility/README.md), and [Sprint 18](../18-wsdl-contract-analysis/README.md).
- Existing POC behavior does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- Missing evidence remains `NOT_VERIFIED`; unresolved owner input remains `NEED_CLARIFICATION`.
- Use owner roles, never personal names. Do not add secrets, subscriber data, production endpoints or raw exports.

