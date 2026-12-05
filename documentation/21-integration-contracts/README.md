# Integration Contract and Ownership

> Last reviewed: 2026-12-05. Real integration readiness: `BLOCKED`.

## WOM-specific inventory

The legacy training analysis documents 26 SOAP candidates; the separate static bundle contains 37 WSDL files and 301 operations. Sprint 18 marked 0/301 ready for contract testing. These counts are not an active integration count and do not identify approved versions or owners. The only current implemented path is internal synthetic Mock SOAP behind a refusing client for unverified contracts.

Use the [readiness matrix](11-integration-readiness-matrix.md) and [ownership matrix](02-integration-ownership-matrix.md); do not configure provider endpoints from legacy WSDLs until owners approve the contract and environment.

> Package status: `PROPOSED`. Document creation does not approve requirements or prove capability.

## Documents

- [01-integration-inventory](01-integration-inventory.md)
- [02-integration-ownership-matrix](02-integration-ownership-matrix.md)
- [03-contract-approval-matrix](03-contract-approval-matrix.md)
- [04-request-response-specification](04-request-response-specification.md)
- [05-authentication-and-transport](05-authentication-and-transport.md)
- [06-error-and-fault-mapping](06-error-and-fault-mapping.md)
- [07-timeout-retry-idempotency](07-timeout-retry-idempotency.md)
- [08-transaction-and-compensation](08-transaction-and-compensation.md)
- [09-integration-test-specification](09-integration-test-specification.md)
- [10-integration-clarification-register](10-integration-clarification-register.md)
- [11-integration-readiness-matrix](11-integration-readiness-matrix.md)

## Evidence boundaries

- See the [modernization blueprint](../08-modernization-blueprint/README.md) and current implementation records, including [backend status](../10-wom-backend/08-implementation-status.md), [Sprint 17](../17-event-compatibility/README.md), and [Sprint 18](../18-wsdl-contract-analysis/README.md).
- Existing POC behavior does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- Missing evidence remains `NOT_VERIFIED`; unresolved owner input remains `NEED_CLARIFICATION`.
- Use owner roles, never personal names. Do not add secrets, subscriber data, production endpoints or raw exports.
