# 05 — WSDL and training specification comparison

Training source: ``documentation/11-api-documentation-analysis/api-catalog.md`` (V0.1 candidate API list). Presence in the local WSDL bundle confirms only a source-level contract shape. It does not establish production deployment, version currency, consumer, or owner approval.

| Training operation | WSDL evidence | Difference / note | Status |
|---|---|---|---|
| CreateSubscriberBinding | ``CreateSubscriber`` in ``BcServicesCreateSubscriberPort.wsdl``; also present within broad CBS service bundle | Training label differs from WSDL operation name; confirm whether these identify the same callable operation | ``CONFLICT`` |
| SubActivation | ``SubActivation`` in ``BcServicesSubActivationPort.wsdl`` and broad CBS bundle | Name match; full business equivalence and version remain unverified | ``WSDL_CONFIRMED`` |
| ChangeSubStatus | ``ChangeSubStatus`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| SubDeactivation | ``SubDeactivation`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| ChangeSubOffering | ``ChangeSubOffering`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| ChangeSubIdentity | ``ChangeSubIdentity`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| QueryMultiSim | Not found in the WSDL bundle | Training-only PHP SOAP candidate | ``TRAINING_SPEC_ONLY`` |
| FeeDeduction | ``FeeDeduction`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| ChangeSubOwnership | ``ChangeSubOwnership`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| ChangeSubPaymentMode | ``ChangeSubPaymentMode`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| ChangeCreditLimit | ``ChangeCreditLimit`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| Recharge | ``Recharge`` in ``BcServicesRechargePort.wsdl`` and broad CBS bundle | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| BalancetoValid | ``BalancetoValid`` in ``BcServicesBalancetoValidPort.wsdl`` and broad CBS bundle | Name match; preserve source spelling | ``WSDL_CONFIRMED`` |
| TransferBalance | ``TransferBalance`` in ``BcServicesTransferBalancePort.wsdl`` and broad CBS bundle | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| QueryValidity | Not found in the WSDL bundle | Training-only PHP SOAP candidate | ``TRAINING_SPEC_ONLY`` |
| ChangeSubInfo | ``ChangeSubInfo`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| Adjustment | ``Adjustment`` in ``BcServicesAdjustmentPort.wsdl`` and broad CBS bundle | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| ChangeSubValidity | ``ChangeSubValidity`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| ChangeOfferingProperty | ``ChangeOfferingProperty`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| CreateGroup | ``CreateGroup`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| ChangeGroupOffering | ``ChangeGroupOffering`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| GroupDeactivation | ``GroupDeactivation`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| AddGroupMember | ``AddGroupMember`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| ChangeRscRelation | ``ChangeRscRelation`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| DelGroupMember | ``DelGroupMember`` in operation-specific and broad CBS WSDLs | Name match; compatibility not proven | ``WSDL_CONFIRMED`` |
| WoService | ``WorkOrder`` in ``WoServicesPort.wsdl`` | Training name and operation name differ; service-level business operation mapping requires owner confirmation | ``CONFLICT`` |

## Summary

- 22 training operations have matching WSDL operation names (``WSDL_CONFIRMED`` at source-shape level only).
- 2 PHP SOAP candidates have no matching WSDL operation in this directory (``TRAINING_SPEC_ONLY``).
- 2 naming differences need owner reconciliation (``CONFLICT``).
- No row establishes a current production contract.
- The other WSDL operation instances, including repeated definitions in the broad CBS port and operation-specific files, are cataloged in [02](02-service-operation-catalog.md); their business purpose remains ``NEED_CLARIFICATION``.
