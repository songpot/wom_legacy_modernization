# State transition model

> Last reviewed: 2026-12-05. No customer/business lifecycle is approved by this model.

## Evidence-bounded state models

### Event record

Modern Event Info is documented as read-only. UI action buttons call an API that returns HTTP 501 and do not change event state. The business meaning, legal transitions and Legacy action behavior are `NOT_VERIFIED`; no transition graph is inferred from the POC.

### Order POC technical state

The Order POC has state and append-only history tested in source-level integration tests (`OrderFoundationIntegrationTest` covers allowed/disallowed transitions, outbox lease/recovery and review after attempts are exhausted). These are technical POC transitions. The external provider business outcomes, user-visible final states, cancellation and compensation semantics remain `NEED_CLARIFICATION`.

| Model ID | From/to states | Source | Status | Exit evidence |
|---|---|---|---|---|
| STATE-EVENT-01 | No business transition asserted | Event API/controller and status report | `NOT_IN_SCOPE` for current read-only POC | Owner-approved action contract before state mutation |
| STATE-ORDER-POC-01 | POC transition guards/history as coded | Order application source and integration test card | `IMPLEMENTED` (test run evidence is historical) | Approved provider/business lifecycle and current CI run |

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **State transition model** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

## Current evidence baseline

- `DOCUMENTED`: architecture direction is a modular monolith with API and Worker deployments; PostgreSQL is isolated POC only; Oracle is the eventual target. See the [blueprint](../08-modernization-blueprint/README.md).
- `IMPLEMENTED` applies only where source evidence is linked. A technical POC does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- `NOT_VERIFIED`: this document adds no runtime evidence. External and production environments were not contacted.

## WOM-specific review

- The current POC has Event Info read paths; Reference Type/Code CRUD; Profile, Menu and User CRUD; and a technical Order/Outbox flow. These are `IMPLEMENTED` observations from `documentation/10-wom-backend/08-implementation-status.md` and `documentation/14-reliable-order-processing/README.md`, not approved business requirements.

- Sprint 17 confirms static Legacy query facts only for SY Info; other Event wrappers are compressed and runtime expected results are unavailable. Compatibility remains `ANALYSIS_COMPLETE_RUNTIME_COMPATIBILITY_PENDING` (`documentation/17-event-compatibility/README.md`).

- The training API material is a 2020 document and the workbook contains restricted SIT examples; do not turn either into current business rules without owner approval (`documentation/11-api-documentation-analysis/README.md`).

### Evidence references

Sources: `documentation/10-wom-backend/08-implementation-status.md`; `documentation/11-api-documentation-analysis/README.md`; `documentation/17-event-compatibility/README.md`; `documentation/14-reliable-order-processing/README.md`.

## Required specification record

| Field | Current value | Evidence / decision needed |
|---|---|---|
| Scope | State transition model | Confirm boundary with accountable owner role |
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

Validate each statement against source/approved requirements, then have Business Owner review scenarios; execute acceptance tests only in an approved isolated environment and retain the run artifact.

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
| 20-04-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
20-04
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
