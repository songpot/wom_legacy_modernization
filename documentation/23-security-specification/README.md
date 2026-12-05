# Security and Identity Specification

> Last reviewed: 2026-12-05. Production security readiness: `BLOCKED`.

## Current implementation boundary

The backend supports configured OIDC resource-server validation and a local-only dev API key. The Web login is still mock; no production BFF session, IdP selection, full role mapping, object-level policy or security acceptance is evidenced. New Web OIDC/BFF requirements do not change authentication for existing external REST/SOAP consumers. See [identity status](01-identity-and-authentication.md) and [acceptance gaps](11-security-acceptance-checklist.md).

> Package status: `PROPOSED`. Document creation does not approve requirements or prove capability.

## Documents

- [01-identity-and-authentication](01-identity-and-authentication.md)
- [02-authorization-model](02-authorization-model.md)
- [03-role-permission-matrix](03-role-permission-matrix.md)
- [04-oidc-and-bff-session-design](04-oidc-and-bff-session-design.md)
- [05-csrf-cors-and-browser-security](05-csrf-cors-and-browser-security.md)
- [06-service-to-service-security](06-service-to-service-security.md)
- [07-secrets-and-configuration-management](07-secrets-and-configuration-management.md)
- [08-audit-and-sensitive-data-policy](08-audit-and-sensitive-data-policy.md)
- [09-threat-model](09-threat-model.md)
- [10-security-test-plan](10-security-test-plan.md)
- [11-security-acceptance-checklist](11-security-acceptance-checklist.md)

## Evidence boundaries

- See the [modernization blueprint](../08-modernization-blueprint/README.md) and current implementation records, including [backend status](../10-wom-backend/08-implementation-status.md), [Sprint 17](../17-event-compatibility/README.md), and [Sprint 18](../18-wsdl-contract-analysis/README.md).
- Existing POC behavior does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- Missing evidence remains `NOT_VERIFIED`; unresolved owner input remains `NEED_CLARIFICATION`.
- Use owner roles, never personal names. Do not add secrets, subscriber data, production endpoints or raw exports.
