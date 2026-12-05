# 07 — API compatibility matrix

Training-document SOAP catalog: [API catalog](../11-api-documentation-analysis/api-catalog.md), details/pages [contract matrix](../11-api-documentation-analysis/api-contract-matrix.md). Every row below is `NEED_CLARIFICATION` for compatibility because the PDF is V0.1 training material, lacks WSDL/XSD and has unresolved contract ambiguities. None has a modern external adapter or compatibility evidence.

Shared candidate protocol: SOAP 1.1/XML HTTP POST; Huawei namespaces and `RequestHeader`/`OrderRequest`; response `OrderResult` with `ReturnCode`/`ReturnMessage` evidenced partly by PDF/XLSX. WOM caller auth, complete error/fault tables, timeout, retry, idempotency and callback behavior are not fully specified. Modern `/api/ui/v1/**` REST endpoints are not substitutes.

| # | Operation / endpoint candidate | Request / response evidence | Consumer / auth | Modern adapter & compatibility |
|---:|---|---|---|---|
| 1 | CreateSubscriberBinding — `BcServicesCreateSubscriberPort` p10–15 | CreateCustomer/Account/Subscriber/Offering; partial field tables | OM→WOM; WOM auth unknown | None; `NEED_CLARIFICATION` |
| 2 | SubActivation — `BcServicesSubActivationPort` p18–24 | Activation / ownership/info/offering options | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 3 | ChangeSubStatus — `BcServicesChangeSubStatusPort` p30–32 | OpType 26 values; response incomplete | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 4 | SubDeactivation — `BcServicesSubDeactivationPort` p37–39 | termination and balance transfer options | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 5 | ChangeSubOffering — `BcServicesChangeSubOfferingPort` p49–53 | primary/supplementary offering, effective mode | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 6 | ChangeSubIdentity — `BcServicesChangeSubIdentityPort` p57–60 | MSISDN/IMSI identity changes; typo variants | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 6.1 | QueryMultiSim — PHP `query_msim_ws.php` p61–62 | Code/Value fields; incomplete detail | Caller/credential unknown | None; `NEED_CLARIFICATION` |
| 6.2 | FeeDeduction — `BcServicesFeeDeductionPort` p63–65 | fee request; response incomplete | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 7 | ChangeSubOwnership — `BcServicesChangeSubOwnershipPort` p68–72 | owner/account changes; enum inconsistency | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 8 | ChangeSubPaymentMode — `BcServicesChangeSubPaymentModePort` p75–80 | prepaid/postpaid/hybrid swap | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 9 | ChangeCreditLimit — `BcServicesChangeCreditLimitPort` p82–85 | credit/consumption limit | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 10 | Recharge — `BcServicesRechargePort` p87–89 | recharge/voucher/payment data | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 11 | BalancetoValid — `BcServicesBalancetoValidPort` p91–93 | convert balance to validity | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 12 | TransferBalance — `BcServicesTransferBalancePort` p97–99 | transferor/transferee/amount | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 13 | QueryValidity — PHP `query_validity_ws.php` p101–103 | HLR variety service query; Code/Value | Caller/credential unknown | None; `NEED_CLARIFICATION` |
| 14 | ChangeSubInfo — `BcServicesChangeSubInfoPort` p105–108 | subscriber/customer attributes | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 15 | Adjustment — `BcServicesAdjustmentPort` p111–116 | balance/free-unit adjustment | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 16 | ChangeSubValidity — `BcServicesChangeSubValidityPort` p118–120 | validity extension | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 17 | ChangeOfferingProperty — `BcServicesChangeOfferingPropertyPort` p122–124 | FN property mutation | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 18 | CreateGroup — `BcServicesCreateGroupPort` p126–130 | group/CUG/pool fields | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 19 | ChangeGroupOffering — `BcServicesChangeGroupOfferingPort` p131–134 | group offering mutation | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 20 | GroupDeactivation — `BcServicesGroupDeactivationPort` p135–139 | group deactivation | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 21 | AddGroupMember — `BcServicesAddGroupMemberPort` p140–144 | group membership addition | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 22 | ChangeRscRelation — `BcServicesChangeRscRelationPort` p145–148 | shared resource relation | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 23 | DelGroupMember — `BcServicesDelGroupMemberPort` p150–152 | group membership removal | OM→WOM; unknown | None; `NEED_CLARIFICATION` |
| 24 | WoService — `WoServicesPort` p153–154 | field table incomplete; `OrderObjCode`, `PrimaryIdentity` only | OM→WOM; unknown | None; `NEED_CLARIFICATION` |

Additional legacy API candidates not in the 26: 44 WSDD service entries (`legacy/java/cat_wom/WEB-INF/server-config.wsdd`), inbound callback, JWS and ~120 distinct PHP module names. They need endpoint-by-endpoint extraction before a complete wire-contract matrix can be claimed. See [legacy API inventory](03-legacy-api-inventory.md).
