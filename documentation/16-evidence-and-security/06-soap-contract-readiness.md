# 06 — SOAP contract readiness

This register consolidates the 26 operation candidates in [API compatibility matrix](../15-legacy-capability-matrix/07-api-compatibility-matrix.md). Current baseline remains **training document V0.1, not an approved current contract**. No real SOAP request was sent; the Compose worker remains bound to the internal synthetic Mock SOAP server.

## Shared contract evidence state

| Contract field | Current evidence | Status |
|---|---|---|
| Current contract version | PDF file named V0.1/2020; version date discrepancy documented | `UNVERIFIED` |
| WSDL/XSD | Separate local bundle scanned at `legacy/document/wsdl/`: 37 WSDL with embedded XSD; not proven current or active | `NEED_CLARIFICATION` until owner validates version/scope |
| SOAP version | Local bundle uses SOAP 1.1 binding declarations; one RPC-style binding | Source-confirmed only; deployment compatibility not verified |
| SOAPAction | Local declarations exist; 89 of 301 operation declarations use an empty value | `NEED_CLARIFICATION` for supported/versioned values |
| Namespace | Actual target namespaces extracted from local bundle; compare with training V0.1 in Sprint 18 | Source-confirmed only; no owner approval |
| Request fields | Local embedded schemas extracted; two PHP training candidates have no matching WSDL operation | Partial; business/operation mapping needs owner confirmation |
| Response fields / SOAP Fault | Local request/response schemas available; four SDP operations reference `IBException` | Business meaning and complete error mapping remain `NEED_CLARIFICATION` |
| Business errors | ReturnCode examples only; complete catalog absent | `NEED_CLARIFICATION` |
| Authentication | WOM caller authentication not specified in training doc | `NEED_CLARIFICATION` |
| Timeout/retry | Incomplete retry note; no operation-specific timeout/SLA/backoff | `NEED_CLARIFICATION` |
| Idempotency | MessageSeq/OrderId/Revision semantics not fully defined | `NEED_CLARIFICATION` |
| Side effects/compensation | Flow diagrams describe OCS/HLR/SCG provisioning; rollback rules incomplete | `NEED_CLARIFICATION` |
| Consumer/owner approval/SIT endpoint | No owner roster or approved endpoint in repository | `NEED_CLARIFICATION` |

Sprint 18 extracted the local WSDL bundle into a source-level catalog and schema map; see [`18-wsdl-contract-analysis`](../18-wsdl-contract-analysis/README.md). This does not change the owner-approval or production-readiness status above.

## Operation tracking

For **each** row below, current version, WSDL/XSD, SOAPAction, current namespace, complete request/response, SOAP Fault, authentication, timeout/retry, idempotency, consumer approval and SIT endpoint are all **UNVERIFIED** until EVR-01…EVR-07/EVR-16 are supplied. The page number is the traceable source location; it does not upgrade the evidence to an approved contract.

| PDF operation | PDF page | Candidate transport / contract detail | Owner role | Readiness |
|---|---:|---|---|---|
| CreateSubscriberBinding | 10–15 | BcServices CreateSubscriber | API Owner | `NEED_CLARIFICATION` |
| SubActivation | 18–24 | BcServices SubActivation | API Owner | `NEED_CLARIFICATION` |
| ChangeSubStatus | 30–32 | BcServices ChangeSubStatus | API Owner | `NEED_CLARIFICATION` |
| SubDeactivation | 37–39 | BcServices SubDeactivation | API Owner | `NEED_CLARIFICATION` |
| ChangeSubOffering | 49–53 | BcServices ChangeSubOffering | API Owner | `NEED_CLARIFICATION` |
| ChangeSubIdentity | 57–60 | BcServices ChangeSubIdentity | API Owner | `NEED_CLARIFICATION` |
| QueryMultiSim | 61–62 | PHP SOAP `query_msim_ws.php` | API Owner | `NEED_CLARIFICATION` |
| FeeDeduction | 63–65 | BcServices FeeDeduction | API Owner | `NEED_CLARIFICATION` |
| ChangeSubOwnership | 68–72 | BcServices ChangeSubOwnership | API Owner | `NEED_CLARIFICATION` |
| ChangeSubPaymentMode | 75–80 | BcServices ChangeSubPaymentMode | API Owner | `NEED_CLARIFICATION` |
| ChangeCreditLimit | 82–85 | BcServices ChangeCreditLimit | API Owner | `NEED_CLARIFICATION` |
| Recharge | 87–89 | BcServices Recharge | API Owner | `NEED_CLARIFICATION` |
| BalancetoValid | 91–93 | BcServices BalancetoValid | API Owner | `NEED_CLARIFICATION` |
| TransferBalance | 97–99 | BcServices TransferBalance | API Owner | `NEED_CLARIFICATION` |
| QueryValidity | 101–103 | PHP SOAP `query_validity_ws.php` | API Owner | `NEED_CLARIFICATION` |
| ChangeSubInfo | 105–108 | BcServices ChangeSubInfo | API Owner | `NEED_CLARIFICATION` |
| Adjustment | 111–116 | BcServices Adjustment | API Owner | `NEED_CLARIFICATION` |
| ChangeSubValidity | 118–120 | BcServices ChangeSubValidity | API Owner | `NEED_CLARIFICATION` |
| ChangeOfferingProperty | 122–124 | BcServices ChangeOfferingProperty | API Owner | `NEED_CLARIFICATION` |
| CreateGroup | 126–130 | BcServices CreateGroup | API Owner | `NEED_CLARIFICATION` |
| ChangeGroupOffering | 131–134 | BcServices ChangeGroupOffering | API Owner | `NEED_CLARIFICATION` |
| GroupDeactivation | 135–139 | BcServices GroupDeactivation | API Owner | `NEED_CLARIFICATION` |
| AddGroupMember | 140–144 | BcServices AddGroupMember | API Owner | `NEED_CLARIFICATION` |
| ChangeRscRelation | 145–148 | BcServices ChangeRscRelation | API Owner | `NEED_CLARIFICATION` |
| DelGroupMember | 150–152 | BcServices DelGroupMember | API Owner | `NEED_CLARIFICATION` |
| WoService | 153–154 | WoServicesPort; field table incomplete | API Owner | `NEED_CLARIFICATION` |

Do not add operation XML fixtures based solely on the training document. Continue using fixtures explicitly marked synthetic in `documentation/12-integration-foundation/05-soap-fixture-strategy.md` until the API Owner approves a current schema.

