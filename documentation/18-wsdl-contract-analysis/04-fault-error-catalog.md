# 04 — SOAP fault and error catalog

Only WSDL-declared faults are treated as contract evidence here. Runtime HTTP errors, SOAP protocol faults not declared in WSDL, and business return codes are separate concerns. No code values or behaviors are inferred.

| WSDL | Operation | Fault name | Fault message | Source XPath |
|---|---|---|---|---|
| `SDPBasicServices.wsdl` | `subscribeProduct` | `IBException` | `impl:IBException` | `SDPBasicServices.wsdl#/definitions/portType/operation[@name='subscribeProduct']/fault[@name='IBException']` |
| `SDPBasicServices.wsdl` | `unsubscribeProduct` | `IBException` | `impl:IBException` | `SDPBasicServices.wsdl#/definitions/portType/operation[@name='unsubscribeProduct']/fault[@name='IBException']` |
| `SDPBasicServices.wsdl` | `syncuserdataProduct` | `IBException` | `impl:IBException` | `SDPBasicServices.wsdl#/definitions/portType/operation[@name='syncuserdataProduct']/fault[@name='IBException']` |
| `SDPBasicServices.wsdl` | `querysubscriptionProduct` | `IBException` | `impl:IBException` | `SDPBasicServices.wsdl#/definitions/portType/operation[@name='querysubscriptionProduct']/fault[@name='IBException']` |

## Findings

- Four operations in ``SDPBasicServices.wsdl`` reference the declared WSDL fault ``IBException``.
- WSDL files with explicit operation faults: ``SDPBasicServices.wsdl`` only. Other WSDLs declare no operation-level fault message.
- ``IBException`` schema details are included in [request/response schema mapping](03-request-response-schema.md) when referenced by its message.
- A WSDL fault definition does not establish its retryability, business meaning, transaction outcome, or mapping to WOM order status.
- Training-spec ``ReturnCode`` / ``ReturnMessage`` examples are documented separately; they are not promoted to a complete error catalog. Those details remain ``NEED_CLARIFICATION`` until the API Owner supplies approved semantics.
