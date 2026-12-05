# Process catalogue

> Last reviewed: 2026-12-05. Business approval: `NOT_VERIFIED`.

## WOM capability records

| Process ID | Capability / actor | Current observed flow | Evidence | Business-rule / approval status |
|---|---|---|---|---|
| PROC-EVENT-01 | Search and inspect Event Info / authorized operator | Web search → BFF → `/api/ui/v1/events` read API → PostgreSQL POC; detail/history/summary/dashboard/SY Info are read paths | `EventController` routes and `EventQueryService` source cards; [Sprint 17 traceability](../17-event-compatibility/05-event-legacy-source-traceability.md) | Technical behavior `IMPLEMENTED`; Legacy parity `NEED_CLARIFICATION` |
| PROC-REF-01 | Maintain Reference Type/Code / administrator | UI form → BFF → API CRUD; code delete is soft-disable and type deletion is rejected when codes remain | [Backend status](../10-wom-backend/08-implementation-status.md) | Legacy rules and business acceptance `NEED_CLARIFICATION` |
| PROC-SEC-01 | Maintain Profile/Menu/User / security administrator | UI CRUD and password change call modern APIs; access is protected by menu permissions | [Backend status](../10-wom-backend/08-implementation-status.md) | Role semantics, SoD and access approval `NEED_CLARIFICATION` |
| PROC-ORDER-01 | Submit/observe technical order / service caller + worker | POC order → outbox → lease worker → internal Mock SOAP → status/history | [Sprint 14](../14-reliable-order-processing/README.md) | Provider outcome and customer/business lifecycle `NEED_CLARIFICATION` |

These are implemented POC process slices, not claims that the same business processes are approved for replacement. Credit Limit is not a verified process slice in this review.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **Process catalogue** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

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
| Scope | Process catalogue | Confirm boundary with accountable owner role |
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
| 20-01-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
20-01
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
