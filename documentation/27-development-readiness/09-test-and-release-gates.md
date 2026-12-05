# Test and release gates

> Last reviewed: 2026-12-05. Real release readiness: `BLOCKED`.

| Gate | Required evidence | Current assessment |
|---|---|---|
| Unit | Current commit's repeatable passing run | Historical counts exist; no new run in this review (`NOT_VERIFIED`) |
| Integration | Isolated DB plus contract/provider evidence | POC integration and mock tests only; no live provider |
| E2E | Synthetic isolated data, redacted artifacts and approved expected results | Historical runs vary by data; Sprint 17 E2E not run |
| Compatibility | Approved identical-input Legacy/Modern results | `0` verified |
| SIT | Approved environment/dataset and run artifact | `0` verified |
| UAT | Business owner scenarios and sign-off | `0` evidenced |
| Security | Threat review, negative tests, security acceptance | `NOT_VERIFIED` |
| Oracle | Non-production compatibility and migration tests | `NOT_VERIFIED` |
| Release | Operations, rollback, monitoring, recovery, go/no-go | `NOT_VERIFIED` |

Historical reports must identify commit, test data, environment and scope. CI workflow definitions are not a CI run.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **Test and release gates** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

## Current evidence baseline

- `DOCUMENTED`: architecture direction is a modular monolith with API and Worker deployments; PostgreSQL is isolated POC only; Oracle is the eventual target. See the [blueprint](../08-modernization-blueprint/README.md).
- `IMPLEMENTED` applies only where source evidence is linked. A technical POC does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- `NOT_VERIFIED`: this document adds no runtime evidence. External and production environments were not contacted.

## WOM-specific review

- Candidate comparison: Event read-only has the strongest current implementation evidence but lacks approved Legacy parity/UAT; Reference Data maintenance is implemented but business validation/ownership is unapproved; Order has a local technical mock flow but 0/301 WSDL operations contract-test-ready; Credit Limit is described as a blueprint candidate without a confirmed approved requirement in this review.

- No candidate has approved business value, complete rules, acceptance criteria and owner sign-off. Therefore the first real business slice is not selected and the development gate is `BLOCKED`, not `READY`.

- If owners request a low-risk technical rehearsal, Event read-only may be assessed as a candidate because its POC read path and test source exist; this is not a recommendation to claim compatibility or to begin real development before its gates pass.

### Evidence references

Sources: `documentation/10-wom-backend/08-implementation-status.md`; `documentation/14-reliable-order-processing/README.md`; `documentation/17-event-compatibility/README.md`; `documentation/18-wsdl-contract-analysis/README.md`.

## Required specification record

| Field | Current value | Evidence / decision needed |
|---|---|---|
| Scope | Test and release gates | Confirm boundary with accountable owner role |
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

Hold a documented gate review for the selected slice and verify each applicable requirement, contract, DB, security, test and operations artifact; record `READY`, `READY_WITH_CONDITIONS`, `BLOCKED` or `NOT_ASSESSED` with owner role.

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
| 27-09-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
27-09
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
