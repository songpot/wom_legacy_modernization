# Integration test specification

> Last reviewed: 2026-12-05. This is a test design, not a live integration result.

| Test layer | Proof needed | Current state |
|---|---|---|
| Contract structure | Parse WSDL/XSD references and compare saved messages to approved version | Static WSDL parse exists; no operation approved for contract test |
| Provider simulation | Exercise synthetic mock success, declared fault, timeout and malformed response | Local Mock SOAP tests historically executed; mock evidence only |
| Consumer/provider contract | Agreed examples and schema validation with both owners | `NOT_VERIFIED` |
| Non-production integration | Approved endpoint/credentials, isolated dataset, traceable run artifact | Not run |
| Failure/recovery | Duplicate, timeout, retry exhaustion, stale lease, compensation | POC source/test design exists; live provider behavior unavailable |

Each test record needs contract version/hash, environment, fixture classification, request/response redaction, expected-result owner and run artifact.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **Integration test specification** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

## Current evidence baseline

- `DOCUMENTED`: architecture direction is a modular monolith with API and Worker deployments; PostgreSQL is isolated POC only; Oracle is the eventual target. See the [blueprint](../08-modernization-blueprint/README.md).
- `IMPLEMENTED` applies only where source evidence is linked. A technical POC does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- `NOT_VERIFIED`: this document adds no runtime evidence. External and production environments were not contacted.

## WOM-specific review

- Legacy API documentation describes 26 SOAP candidates (24 Java SOAP plus 2 PHP SOAP); Sprint 18 separately inventories 37 WSDLs / 301 operations. The sources are not proven to describe the same active service versions (`documentation/11-api-documentation-analysis/README.md`, `documentation/18-wsdl-contract-analysis/README.md`).

- Sprint 18 found 0/301 operations ready for contract testing. Active version, endpoint by environment, authentication, error semantics, retry/idempotency, owner and behavior require confirmation.

- The POC registers a refusal boundary for unverified real SOAP contracts and uses only an internal synthetic Mock SOAP (`documentation/14-reliable-order-processing/README.md`, `apps/backend` source evidence). Do not treat mock responses as provider contracts.

### Evidence references

Sources: `documentation/11-api-documentation-analysis/README.md`; `documentation/18-wsdl-contract-analysis/README.md`; `documentation/14-reliable-order-processing/README.md`.

## Required specification record

| Field | Current value | Evidence / decision needed |
|---|---|---|
| Scope | Integration test specification | Confirm boundary with accountable owner role |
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

Verify approved schemas against saved contract fixtures; use internal Mock SOAP for simulation only. Run provider contract tests only after version, owner, endpoint, auth and non-production approval are recorded.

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
| 21-09-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
21-09
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
