# Business Requirements and Process Specification

> Last reviewed: 2026-12-05. Readiness: `BLOCKED` pending Business Owner approval.

## WOM evidence covered

This package separates four implemented POC capability groups—Event read-only, Reference Type/Code CRUD, Profile/Menu/User CRUD and technical Order/Outbox—from approved business processes. It records draft requirement IDs `REQ-EVENT-01`, `REQ-REF-01`, `REQ-SEC-01`, `REQ-ORDER-01` and the unverified Credit candidate in the requirement traceability matrix. No business behavior or first slice is approved by this package.

The most authoritative behavior limits are [Sprint 17 Event evidence](../17-event-compatibility/README.md), [backend implementation status](../10-wom-backend/08-implementation-status.md), and [API training-document analysis](../11-api-documentation-analysis/README.md). Start with [business clarifications](08-business-clarification-register.md).

> Package status: `PROPOSED`. Document creation does not approve requirements or prove capability.

## Documents

- [01-business-process-catalog](01-business-process-catalog.md)
- [02-business-requirement-specification](02-business-requirement-specification.md)
- [03-business-rule-catalog](03-business-rule-catalog.md)
- [04-state-transition-model](04-state-transition-model.md)
- [05-business-validation-rules](05-business-validation-rules.md)
- [06-exception-and-rejection-scenarios](06-exception-and-rejection-scenarios.md)
- [07-requirement-traceability-matrix](07-requirement-traceability-matrix.md)
- [08-business-clarification-register](08-business-clarification-register.md)

## Evidence boundaries

- See the [modernization blueprint](../08-modernization-blueprint/README.md) and current implementation records, including [backend status](../10-wom-backend/08-implementation-status.md), [Sprint 17](../17-event-compatibility/README.md), and [Sprint 18](../18-wsdl-contract-analysis/README.md).
- Existing POC behavior does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- Missing evidence remains `NOT_VERIFIED`; unresolved owner input remains `NEED_CLARIFICATION`.
- Use owner roles, never personal names. Do not add secrets, subscriber data, production endpoints or raw exports.
