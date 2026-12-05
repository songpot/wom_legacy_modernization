# 01 — Legacy module inventory

หลักฐานหลัก: [module specification](../02-reverse-engineering/01-module-specification.md), [source inventory](../01-discovery/01-source-code-inventory.md), `legacy/java/cat_wom/WEB-INF/web.xml`, `legacy/java/cat_wom/WEB-INF/server-config.wsdd`, `legacy/php/cat_rtc_om/`.

## Java `cat_wom`

| Module | หน้าที่/หลักฐาน | Legacy state |
|---|---|---|
| Event ingestion | `com/png/InsertEvent.java`, `NORMALISED_EVENT` insert/select | `LEGACY_CONFIRMED` |
| Flow/order engine | `com/png/FlowUtil.java`, `com/png/WoUtil.java` | `LEGACY_CONFIRMED`; รายละเอียด business branches ต้องตรวจตาม flow |
| HLR/HSS/UDM provisioning | `com/png/service/hlr/HSS9860.java`, `com/png/service/hlr/HLRServer.java`, `HLR.properties` | `LEGACY_CONFIRMED`; Telnet command semantics ต้องยืนยัน |
| CBS/OCS/SCG/SDP/UVC/Wo SOAP | `com/huawei/**`, `com/png/WoUtil.java`, `server-config.wsdd` | `LEGACY_CONFIRMED`; generated stubs ≠ approved live contract |
| Notifications | `com/png/NotifyUtil.java`, `NotifyFlow.java`, `SendSMS.java` | `LEGACY_CONFIRMED` |
| WOM callback | `com/cat/ws/entity/womcallback/CallBackWebServiceServiceSoapBindingImpl.java` | endpoint confirmed; state update semantics partly `NEED_CLARIFICATION` |
| Async workers | `AsynchronousFlow`, `AsynchronousResponseFlow`, `NotifyFlow`, `WorkerChild` | `LEGACY_CONFIRMED`; polling/claim concurrency unclear |

Current recursive tree count reports 6,149 files under `legacy/java` (all file types; the older source inventory records 6,152, so reconcile snapshots/method before treating either as canonical). It identifies 17 hand-written Java runtime files, ~2,200 generated SOAP classes, 764 dated Java backups, 2,396 class files and 131 Axis samples. Current recursive tree count reports 1,071 files under `legacy/php` (all file types); the older source inventory analyzed 243 PHP files at the application root. Count differences reflect inventory method/snapshot and must not be represented as PHP-source counts.

## PHP `cat_rtc_om`

| Module group | Evidence / examples | Legacy state |
|---|---|---|
| Login/operator/profile/menu | `login.php`, `logout.php`, `user*.php`, `profile*.php`, `menu*.php`, `profile_menu*` | `LEGACY_CONFIRMED` |
| Customer, credit, product, payment | `customer*`, `credit*`, `product*`, `payment*`, `process_credit.php`, `process_payment.php` | `LEGACY_CONFIRMED`; algorithms and some fields unclear |
| Event monitoring | `normalised_event*.php`, `normalised_event_dashboard*`, `event_dummy.php` | `LEGACY_CONFIRMED` |
| Reference/master data | `bf_reference_type*`, `bf_reference_code*`, `setting.php`, `operatorinformation_get.php` | `LEGACY_CONFIRMED` |
| Bulk/map upload | `map_upload*`, `map_attach_*`, `load_customer.php`, `load_payment.php`, `load_product.php` | `LEGACY_CONFIRMED`; exact files/validation need confirmation |
| Attachments | `attached_upload.php`, `attachhistory_{add,get,delete}.php` | `LEGACY_CONFIRMED` |
| SOAP/integration clients | `query_*`, `reorder_*`, `simota_ws.php`, `Service*XMLClient.php`, `Subscriber*NuSoapXMLClient.php` | `LEGACY_CONFIRMED`; live target/version uncertain |
| Generic SQL bridge | `getdata.php`, `execData.php`, `showDropdown.php`, `getsequence.php` | `LEGACY_CONFIRMED`; security-critical dynamic SQL |

The prior inventory identifies 120 distinct PHP module names, 243 root PHP files in the earlier snapshot, of which 191 were decoded statically and 52 plaintext. Current recursive tree count reports 1,071 files below `legacy/php`, including third-party code and dated copies; do not conflate the scopes. No PHP was executed for this assessment.

## Classification caveats

The taxonomy is 14 documented functional modules (M-01…M-14), not 14 deployable services. Axis sample code, generated stubs, dated backups and binary `.class` files are not assumed to be active business modules. See [module specification](../02-reverse-engineering/01-module-specification.md) for purpose, core symbols, tables and known uncertainties.
