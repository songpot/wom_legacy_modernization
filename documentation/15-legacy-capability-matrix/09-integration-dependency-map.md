# 09 — Integration dependency map

Legacy evidence: [integration inventory](../01-discovery/05-integrations.md), `legacy/java/cat_wom/WEB-INF/server-config.wsdd`, Java properties and PHP client modules. Modern evidence: worker/Mock SOAP Compose config in `docker-compose.yml` and backend SOAP infrastructure. Direction means observed/configured direction, not verified current deployment.

| System/dependency | Legacy protocol/direction | Legacy evidence | Modernized dependency | Compatibility |
|---|---|---|---|---|
| Huawei HLR/HSS/UDM | raw TCP/Telnet outbound | `com/png/service/hlr/HSS9860.java`, `HLRServer.java`, `HLR.properties` | None; no live HLR connector | `NOT_IN_SCOPE` |
| Huawei CBS BC | SOAP inbound/outbound/service stubs | `bcservices/**`, `server-config.wsdd` | Local Mock SOAP only; no approved CBS adapter | `NEED_CLARIFICATION` |
| Huawei CBS AR | SOAP/client | `arservices/**`, `WoUtil.java` | None | `NOT_IN_SCOPE` |
| Huawei UVC | SOAP/client+service | `uvcservices/**`, WSDD | None | `NOT_IN_SCOPE` |
| Huawei WoServices | SOAP | `woservices/**`, `WoServicsBindingImpl` | Technical order API is REST and not wire-compatible | `NEED_CLARIFICATION` |
| Huawei SDP/iSAg | SOAP outbound | `sdp/ib/**`, `WOM.properties::iSAgNotifyURL` | None | `NOT_IN_SCOPE` |
| SCG | SOAP/HTTP and `.tab` file exchange | `SCG*.properties`, `*_TO_SCG.tab`, `scg_switch.sh` | None | `NEED_CLARIFICATION` |
| OCS | SOAP/HTTP outbound | OCS properties, `WoUtil` branches, training PDF | Mock SOAP is synthetic and internal | `NEED_CLARIFICATION` |
| CRM/WOM callback | inbound SOAP callback + outbound HTTP | `CallBackWebServiceServiceSoapBindingImpl`, `NotifyUtil` | None | `NEED_CLARIFICATION` |
| SMS gateway | HTTP GET/POST outbound | `SendSMS.java`, PHP `sendsms_process.php`, properties | None | `NOT_IN_SCOPE` |
| PCF/PCF-GW | SOAP/HTTP PHP clients | `pcf_ws.php`, `pcfgw*` | None | `NEED_CLARIFICATION` |
| IMS/ENS | integration client | `ims_ws.php`, `WoUtil.Call_IMS_ENS_PCF()` | None | `NEED_CLARIFICATION` |
| SIM activation/SimOTA | SOAP/HTTP PHP | `simota_ws.php`, `check_change_sim_ws.php` | None | `NEED_CLARIFICATION` |
| Re-order/MSISDN reservation | PHP integration | `reorder_ws.php`, `reorder_rtc.php`, `query_msim_ws.php` | None | `NEED_CLARIFICATION` |
| LINE Messaging API | HTTPS outbound | decoded PHP URL references (2 hits, prior inventory) | None | `NEED_CLARIFICATION` |
| File exchange/partners | file/SFTP/manual inferred | 200+ `.tab`; upload mechanism not found | POC importer only | `NEED_CLARIFICATION` |
| PostgreSQL POC | not a legacy target | — | Compose `db` used by API/worker | Local POC tested; no Oracle compatibility |
| Mock SOAP | new synthetic local dependency | — | Compose `mock-soap` only on app network; worker URL `http://mock-soap:8090/mock-soap` | `MOCK_TESTED`, never external compatibility |

No credentials, endpoint secrets or personal subscriber values are copied here. All production/SIT endpoint ownership and current endpoint availability remain unverified.
