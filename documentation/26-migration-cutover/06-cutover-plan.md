# Cutover plan

> Last reviewed: 2026-12-05. No cutover date or module is approved.

## Mandatory controls before cutover planning

1. Prove the complete CAT_RTC_OM caller/writer set from DBA grants, links, jobs, service accounts and application inventory.
2. Select a business capability and obtain signed requirements and ownership matrix.
3. Choose one source of truth and one write owner; do not dual-write without designed consistency/recovery and owner approval.
4. Approve backfill/synchronization, idempotency, conflict/rejection handling and reconciliation tolerances.
5. Rehearse shadow read/diff, cutover, rollback trigger and support handoff in approved non-production.
6. Obtain DBA, Security, Business, Operations and affected consumer approvals.

No candidate meets these prerequisites on current evidence; cutover is `NOT_IN_SCOPE` for the present POC.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **Cutover plan** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

## Current evidence baseline

- `DOCUMENTED`: architecture direction is a modular monolith with API and Worker deployments; PostgreSQL is isolated POC only; Oracle is the eventual target. See the [blueprint](../08-modernization-blueprint/README.md).
- `IMPLEMENTED` applies only where source evidence is linked. A technical POC does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- `NOT_VERIFIED`: this document adds no runtime evidence. External and production environments were not contacted.

## WOM-specific review

- The architecture baseline proposes coexistence and a single write owner per business entity; no approved entity-by-entity writer map or cutover decision exists (`documentation/08-modernization-blueprint/adr/ADR-009-legacy-coexistence.md`).

- The source documents do not prove that no other application, service account, DB link, job or consumer accesses CAT_RTC_OM. DBA metadata and consumer inventory are required before assigning write ownership.

- No dual-write, backfill, synchronization, cutover or decommission run has been verified. Define idempotency, conflict resolution, reconciliation tolerance, rollback trigger and operational authority before proposing a cutover.

### Evidence references

Sources: `documentation/08-modernization-blueprint/adr/ADR-009-legacy-coexistence.md`; `documentation/08-modernization-blueprint/migration/cutover-and-reconciliation.md`; `documentation/15-legacy-capability-matrix/04-legacy-database-inventory.md`.

## Required specification record

| Field | Current value | Evidence / decision needed |
|---|---|---|
| Scope | Cutover plan | Confirm boundary with accountable owner role |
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

Prove source/target writers and readers from DBA/application evidence; rehearse synchronization, reconciliation, rollback and single-writer control in isolated non-production before any cutover request.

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
| 26-06-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
26-06
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
