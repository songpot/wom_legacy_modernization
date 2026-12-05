# Sprint 18 — Legacy WSDL Contract Analysis

## Executive summary

A recursive, local-only scan found **37 WSDL files**, **0 standalone XSD files**, **138 embedded XSD schemas**, **37 services/ports**, and **301 WSDL operations**. All WSDL files parsed. All internal service/binding/portType/message and embedded XSD QName references resolved in the static audit. There are no file-location import/include edges or cycles; 452 namespace-only ``xsd:import`` declarations have no ``schemaLocation``. The 301 operations have request and response message references; 603 unique message-part roots (including the shared declared fault) resolve to embedded declarations, producing 18,168 field rows. Four SDP operations reference the ``IBException`` WSDL fault.

These files are source evidence, not proof that the corresponding services are deployed, current, supported, or safe to call. No real SOAP request was sent. Endpoints and absolute SOAPAction URIs are omitted or redacted.

## Scope

- Read-only source: ``legacy/document/wsdl/``; no files under ``legacy/`` were edited.
- Cross-reference: API catalog/training V0.1, capability matrix, Sprint 16 SOAP readiness/evidence register, and current integration foundation.
- No WSDL/XSD was copied or added to Git; deliverables contain extracted contract metadata and XPath references only.

## Evidence sources

- [WSDL/XSD inventory](01-wsdl-inventory.md)
- [Service and operation catalog](02-service-operation-catalog.md)
- [Request/response schema mapping](03-request-response-schema.md)
- [SOAP fault/error catalog](04-fault-error-catalog.md)
- [Training specification comparison](05-contract-comparison.md)
- [Integration architecture mapping](06-integration-architecture-mapping.md)
- [Clarification register](07-clarification-register.md)
- [Adapter readiness](08-soap-adapter-readiness.md)
- [Evidence traceability](09-evidence-traceability.md)

## Overall readiness

**0 / 301 operations are ready for contract test** under the Sprint 18 criteria. All 301 need owner confirmation of active version, approved environment, authentication, error/retry/idempotency and expected behavior. The training V0.1 list has 22 same-name WSDL operation matches, 2 training-only PHP candidates, and 2 naming conflicts that require owner reconciliation.

## Important limitations

- Endpoint addresses are present in all 37 source WSDLs and are treated as environment-specific deployment locators; values are intentionally redacted and current ownership is unknown. No URI user-info or literal credential values were detected. Schema field names such as ``Password`` remain because they describe payload structure, not credential values.
- Current SOAPAction values that are absolute URIs are redacted. Literal action tokens are cataloged as source metadata, not owner approval.
- A WSDL-declared fault does not define retryability, business outcome, or compensation. No business error code was invented.
- Binding style and XSD structure do not prove deployment behavior or compatibility with the 2020 training document.
- No credentials, production systems, SOAP endpoints, CBS, OCS, HLR, SCG or other external service were accessed.
- No implementation code or live contract test was added. Tests are static parsing/reference checks, not service tests.

## Validation

| Check | Result |
|---|---|
| Recursive WSDL parse | 37 / 37 successful |
| Standalone XSD | 0; schemas embedded in WSDL |
| Internal WSDL references | No missing binding, portType or message references |
| Embedded XSD QName references | No unresolved local declarations |
| File dependency graph | 0 file-location edges; 452 namespace-only XSD imports; no missing local references or cycles |
| Real SOAP calls | 0 |
| Changes under ``legacy/`` | 0 |
