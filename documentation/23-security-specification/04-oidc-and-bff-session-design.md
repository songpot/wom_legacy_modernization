# OIDC and BFF session

> Last reviewed: 2026-12-05. Session implementation/readiness is `NOT_VERIFIED`.

| Area | Required control | Current status / decision |
|---|---|---|
| OIDC issuer/audience/signature/expiry | Validate configured issuer, intended audience, signature/key set, expiry and required claims | API resource-server configuration exists; production values and claims `NEED_CLARIFICATION` |
| Browser token custody | Keep provider tokens server-side in BFF; avoid exposing API credentials to browser code | BFF exists; production session architecture not evidenced |
| Session cookie | Secure, HttpOnly, appropriate SameSite, expiry and rotation | Values and policy `NEED_CLARIFICATION` |
| CSRF | Anti-CSRF defense on state-changing browser requests | Not verified for production session |
| Login/logout | Validate state, nonce, callback, logout and session revocation | Web login currently mock |
| Legacy consumers | Keep existing approved REST/SOAP auth behavior | Do not apply Web OIDC requirement to existing consumers |

Do not invent the IdP vendor or claim BFF session security until implementation and negative security tests are reviewed.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **OIDC and BFF session** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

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
| Scope | OIDC and BFF session | Confirm boundary with accountable owner role |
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
| 23-04-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
23-04
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
