# Logical architecture

> Last reviewed: 2026-12-05. Target architecture is `PROPOSED`; only POC components below are implemented.

| Component | Target role | Current evidence | Production decision needed |
|---|---|---|---|
| Next.js Web/BFF | Browser UI and server-side API mediation | POC Web/BFF in Compose | Session/IdP, ingress, scaling and browser security |
| API | Modular monolith API deployment | Spring Boot API modules and `/api/ui/v1` | Production identity, limits, HA and Oracle adapter |
| Worker | Independent deployment for outbox/order work | POC worker and lease/retry code | Concurrency, provider adapter, scaling, drain and support |
| Database | Oracle target with schema ownership | PostgreSQL POC only | Oracle design, HA/backup, access, capacity and owner approvals |
| Integration adapter | Contract-controlled provider boundary | Refusing real SOAP client and internal Mock SOAP | Active contract/version, auth, transport and non-prod access |
| Broker | Optional architecture decision | No broker verified in current POC | Retain outbox polling or select only after benchmark/owner decision |

Do not draw environment-specific network or redundancy topology as fact until platform inventory is approved.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **Logical architecture** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

## Current evidence baseline

- `DOCUMENTED`: architecture direction is a modular monolith with API and Worker deployments; PostgreSQL is isolated POC only; Oracle is the eventual target. See the [blueprint](../08-modernization-blueprint/README.md).
- `IMPLEMENTED` applies only where source evidence is linked. A technical POC does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- `NOT_VERIFIED`: this document adds no runtime evidence. External and production environments were not contacted.

## WOM-specific review

- The verifiable runtime topology is the local Docker Compose POC: PostgreSQL, API, Web/BFF, Worker and internal Mock SOAP. Compose verification is local evidence, not Kubernetes evidence (`documentation/14-reliable-order-processing/README.md`).

- Kubernetes, Harbor, ingress/TLS, network policies, resource sizing, HA, backup/restore, DR, production secrets, environment promotion and operational ownership are target design topics; actual production environment details are `NOT_VERIFIED`.

- Do not publish endpoints, credentials or topology inferred from old WSDL addresses; endpoints are environment-specific and require owner confirmation (Sprint 18).

### Evidence references

Sources: `documentation/14-reliable-order-processing/README.md`; `documentation/08-modernization-blueprint/deployment/README.md`; `documentation/18-wsdl-contract-analysis/README.md`.

## Required specification record

| Field | Current value | Evidence / decision needed |
|---|---|---|
| Scope | Logical architecture | Confirm boundary with accountable owner role |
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

Review target topology against an approved platform inventory; rehearse deploy/health/rollback/restore only in an authorized non-production cluster. Compose is not evidence for Kubernetes.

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
| 24-01-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
24-01
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
