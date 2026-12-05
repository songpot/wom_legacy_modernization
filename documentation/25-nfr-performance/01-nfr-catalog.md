# NFR catalogue

> Last reviewed: 2026-12-05. Numeric targets remain `NEED_CLARIFICATION`.

| NFR ID | Metric | Why it matters | Measurement method | Owner / target status |
|---|---|---|---|---|
| NFR-AVL-01 | Service availability | Operator access and order/event continuity | Successful requests over an approved window with agreed maintenance rule | Business/Operations; target `NEED_CLARIFICATION` |
| NFR-LAT-01 | API latency by route/percentile | Interactive Event/admin workflows | Histogram at ingress/API, split by route/dependency | Product/Operations; percentile/threshold `NEED_CLARIFICATION` |
| NFR-THR-01 | Order processing throughput | Bound queue/backlog and recovery time | Completed/failed attempts over agreed workload window | Business/Operations; target `NEED_CLARIFICATION` |
| NFR-CON-01 | Concurrent users/requests | Size Web/API/DB pools | Representative approved load profile | Business Owner; target `NEED_CLARIFICATION` |
| NFR-DB-01 | Connection use/query performance | Protect Oracle and bound response time | Pool metrics, query timings and approved plans | DBA; limits `NEED_CLARIFICATION` |
| NFR-REC-01 | RTO/RPO | Restore service and data after incident | Approved failover/restore exercise | Operations/DBA; targets `NEED_CLARIFICATION` |
| NFR-OBS-01 | Error, queue age, retry and saturation visibility | Detect faults without exposing sensitive data | Metrics/log review and alert exercise | Operations/Security; acceptance `NEED_CLARIFICATION` |

Local build/test durations are not service-level targets.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **NFR catalogue** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

## Current evidence baseline

- `DOCUMENTED`: architecture direction is a modular monolith with API and Worker deployments; PostgreSQL is isolated POC only; Oracle is the eventual target. See the [blueprint](../08-modernization-blueprint/README.md).
- `IMPLEMENTED` applies only where source evidence is linked. A technical POC does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- `NOT_VERIFIED`: this document adds no runtime evidence. External and production environments were not contacted.

## WOM-specific review

- No approved numeric availability, latency, throughput, concurrency, backlog, RTO or RPO target was found in the reviewed baseline. Values remain `NEED_CLARIFICATION`; do not infer them from local test timing.

- The POC order worker has bounded technical retries and lease/recovery behavior; this does not establish production throughput or end-to-end service reliability (`documentation/14-reliable-order-processing/README.md`).

- Each target needs a workload source, measurement window, percentile/threshold definition, instrumentation, test environment and Business/Operations owner acceptance before it can become an SLO.

### Evidence references

Sources: `documentation/08-modernization-blueprint/performance/performance-strategy.md`; `documentation/14-reliable-order-processing/README.md`.

## Required specification record

| Field | Current value | Evidence / decision needed |
|---|---|---|
| Scope | NFR catalogue | Confirm boundary with accountable owner role |
| Business Owner | `NEED_CLARIFICATION` | Assign accountable role; no individual inferred |
| Technical Owner | `NEED_CLARIFICATION` | Assign accountable role |
| Source evidence | `DOCUMENTED` | Record file, section, version and exact span |
| Approval status | `NOT_VERIFIED` | Link approval decision, role and date |
| Readiness | `NOT_VERIFIED` | Attach repeatable evidence for acceptance criteria |

## Decisions and assumptions

No new business rule, owner, numeric target, external endpoint or production decision is inferred here. Blueprint architecture is treated as a documented target; approval provenance and implementation evidence are tracked separately.

## Required decisions and evidence

1. Identify authoritative legacy behavior and distinguish observed behavior from desired behavior.
2. Record inputs, outputs, validations, state effects, errors and data sensitivity where applicable.
3. Specify environments only from approved configuration; never copy production values.
4. Define tests, expected outcomes, evidence retention and accountable owner roles.
5. Record dependencies, recovery implications and approvals.
6. Keep unresolved items `NEED_CLARIFICATION`; keep unavailable execution evidence `NOT_VERIFIED`.

## Verification method

Agree metric definitions and workload with Business/Operations, then run controlled load/soak/failover tests and record percentiles, errors, environment and approved target. Do not infer thresholds.

## Acceptance checklist

- [ ] Scope and affected modules/consumers confirmed.
- [ ] Source-to-requirement traceability includes exact evidence location.
- [ ] Owner roles and approval authority confirmed.
- [ ] Boundary, failure and recovery cases specified.
- [ ] Data handling and security reviewed where applicable.
- [ ] Verification is repeatable and its evidence is linked.
- [ ] No readiness claim exceeds its evidence.

## Open items

| ID | Question / evidence gap | Priority | Owner role | Status | Exit evidence |
|---|---|---|---|---|---|
| 25-01-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
25-01
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
