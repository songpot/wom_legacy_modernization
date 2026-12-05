# Security acceptance

> Last reviewed: 2026-12-05. Current production security acceptance: `BLOCKED`.

| Acceptance area | Required evidence | Current status |
|---|---|---|
| Authentication | OIDC validation tests for issuer/audience/signature/expiry and Web session lifecycle | `NOT_VERIFIED` end-to-end; mock login remains |
| Authorization | Full API permission matrix, object-level negative tests, unauthorized/forbidden handling | POC route permission evidence partial; business mapping not approved |
| Browser | CSRF, CORS, secure cookie, XSS and logout/session invalidation tests | `NOT_VERIFIED` for production BFF |
| Service identity | Worker/API/mock network and secret boundaries; production identity/rotation | Local boundary only; production `NOT_VERIFIED` |
| Audit/data | Mutation audit integrity, sensitive field redaction, retention/access controls | POC audit exists; production policy and sensitive-data approval open |
| Supply chain/runtime | Dependency/image scan, signing, vulnerability response and deployment hardening | CI workflow existence is not completed security acceptance |

Security Owner sign-off and retained test artifacts are required before UAT/production gates.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **Security acceptance** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

## Current evidence baseline

- `DOCUMENTED`: architecture direction is a modular monolith with API and Worker deployments; PostgreSQL is isolated POC only; Oracle is the eventual target. See the [blueprint](../08-modernization-blueprint/README.md).
- `IMPLEMENTED` applies only where source evidence is linked. A technical POC does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- `NOT_VERIFIED`: this document adds no runtime evidence. External and production environments were not contacted.

## WOM-specific review

- API resource-server support is configurable for OIDC, and a dev API key is restricted to local development; Web login remains mock and no production BFF session is evidenced (`documentation/10-wom-backend/08-implementation-status.md`).

- Backend menu permission checks exist for the documented menu IDs, but business role mapping, object-level authorization, IdP issuer/audience values, session lifecycle, CSRF/cookie policy and security acceptance are not approved.

- Do not treat CRUD in Profile/Menu/User screens as proof of least privilege. Retain the legacy-consumer authentication boundary; OIDC+BFF is for the new Web UI only (ADR-007 and ADR-015).

### Evidence references

Sources: `documentation/10-wom-backend/08-implementation-status.md`; `documentation/08-modernization-blueprint/adr/ADR-007-authentication.md`; `documentation/08-modernization-blueprint/adr/ADR-015-legacy-rest-api-compatibility.md`.

## Required specification record

| Field | Current value | Evidence / decision needed |
|---|---|---|
| Scope | Security acceptance | Confirm boundary with accountable owner role |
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

Review source security configuration and execute positive/negative auth/session tests on isolated environments; retain sanitized results and Security Owner acceptance. Do not test production identity endpoints without authorization.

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
| 23-11-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
23-11
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
