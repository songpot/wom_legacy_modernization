# 09 — Evidence traceability

Use repository-relative paths and XPath to resolve every statement to the read-only source. Line numbers are not stable across generated WSDL files, so XPath is used as the primary locator. The endpoint text and absolute SOAPAction values are deliberately omitted/redacted.

| Source file | Operations | Service / binding / portType XPath | Embedded schema XPath | Scan result |
|---|---:|---|---|---|
| `BcServicesAddGroupMemberPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesAdjustmentPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesBalancetoValidPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeCreditLimitPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeCustInfoPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeGroupMemberOfferingPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeGroupOfferingPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeGroupStatusPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeOfferingPropertyPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangePayRelationPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeRscRelationPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeSubIdentityPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeSubInfoPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeSubOfferingPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeSubOwnershipPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeSubPaymentModePort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeSubStatusPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesChangeSubValidityPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesCreateAccountPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesCreateCustomerPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesCreateGroupPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesCreateSubscriberPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesDelGroupMemberPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesFeeDeductionPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesGroupDeactivationPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesPort.wsdl` | 176 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesRechargePort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesRechargeRollBackPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesSubActivationPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesSubDeactivationPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `BcServicesTransferBalancePort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `CallBackWebServicePort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `HSS9860.wsdl` | 85 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `OrderItemService.wsdl` | 3 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `SDPBasicServices.wsdl` | 4 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `UvcServicesModifyVoucherLockPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |
| `WoServicesPort.wsdl` | 1 | `/definitions/service`; `/definitions/binding`; `/definitions/portType/operation` | `/definitions/types/schema` | Success; no external import/include |

## Claim-to-evidence map

| Claim | Evidence | Derived in |
|---|---|---|
| Service/port/operation names | ``legacy/document/wsdl/*.wsdl#/definitions/service`` and ``/definitions/portType/operation`` | [01](01-wsdl-inventory.md), [02](02-service-operation-catalog.md) |
| SOAP binding, style, action and body use | ``/definitions/binding`` and child SOAP binding/operation/body elements | [02](02-service-operation-catalog.md) |
| Message and field structure | ``/definitions/message/part`` plus ``/definitions/types/schema`` QName declarations | [03](03-request-response-schema.md) |
| Fault declarations | ``/definitions/portType/operation/fault`` and referenced message/schema | [04](04-fault-error-catalog.md) |
| Training comparison | ``documentation/11-api-documentation-analysis/api-catalog.md`` and WSDL operation QNames | [05](05-contract-comparison.md) |
| Architecture candidates | Existing ``documentation/12-integration-foundation/`` and ``documentation/15-legacy-capability-matrix/09-integration-dependency-map.md``; mapping explicitly marked as hypothesis | [06](06-integration-architecture-mapping.md) |
| Unknowns and readiness | Missing owner/security/environment evidence in evidence register and SOAP readiness baseline | [07](07-clarification-register.md), [08](08-soap-adapter-readiness.md) |

## Validation provenance

The scan used local XML parsing and QName checks only. It did not fetch imports, call service addresses, load external credentials, or modify any file under ``legacy/``. Absolute endpoint and SOAPAction URIs are not reproduced.
