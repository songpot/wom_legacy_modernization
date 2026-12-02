# Legacy Module Migration Matrix

| | |
|---|---|
| **Status** | `EVIDENCE_BASED_DRAFT` — ต้องผ่าน human review |
| **Scope** | Legacy ทั้งหมด: Java (Axis/cat_wom), PHP (cat_rtc_om), UI, REST, SOAP, Worker, Batch |
| **Method** | Static inspection ของ `legacy/` (read-only) + เอกสาร 02-reverse-engineering |
| **Legacy source modified** | **ไม่มีการแก้ไขแม้แต่ไฟล์เดียว** (ยืนยันด้วย `git status`) |
| **วันที่** | 2026-12-02 (Phase 3) |

> เอกสารนี้ตอบคำถาม: **Legacy ทุกส่วนมีแผน Modernization หรือไม่ และส่วนใดตกหล่น**
> ทุกแถวมี `Evidence` เป็น path จริงใน repository หรือระบุ `UNKNOWN` อย่างชัดเจน

---

## 0. วิธีนับ (Denominator ที่ตรวจสอบได้)

| ชุด | จำนวน | วิธีนับ |
|---|---|---|
| ไฟล์ Java ทั้งหมด | **3,160** | `find legacy/java -name '*.java' \| wc -l` |
| Java = versioned snapshot (`*.YYYY-MM-DD.java`) | 766 | ชื่อไฟล์มีวันที่ |
| Java = Axis sample code (`WEB-INF/classes/samples/**`) | 131 | path |
| **Java = live candidate** | **2,263** | 3,160 − 897 (snapshot + samples) |
| ไฟล์ PHP ทั้งหมด | **657** | `find legacy/php -name '*.php' \| wc -l` |
| PHP = versioned snapshot | 126 | ชื่อไฟล์มีวันที่ |
| **PHP = live candidate** | **531** | 657 − 126 |
| PHP ระดับ root ที่ยังใช้งาน | **120** | ไม่รวม `class/`, `css/`, `js/`, `image/`, `fonts/`, `attached/` |
| Axis `<service>` declarations | **44** (43 `java:RPC` + 1 `java:MSG`) | `WEB-INF/server-config.wsdd` |
| JWS endpoints | 4 | `*.jws` |
| PHP SOAP endpoint ไฟล์ | 7 | ดู `api/01-legacy-api-contract-inventory.md` |
| JSP ที่ web root | 7 | `*.jsp` (`util.jsp`, `ThreadList.jsp`, `fingerprint.jsp`, `happyaxis.jsp`, `SAM.jsp`, `i18nLib.jsp`, `index.jsp`) |
| **Module ที่ระบุในเอกสารนี้** | **34** | 22 PHP + 10 Java + 2 dead-code |

### 0.1 การแก้ความเข้าใจจาก Discovery

| ข้อความเดิม | หลักฐานใหม่ | ข้อสรุป |
|---|---|---|
| "PHP UI endpoints ~120 modules" (`api/01` §4) | 120 คือ **จำนวนไฟล์** root-level ไม่ใช่จำนวน module | Module จริงตาม functional grouping = **22** |
| "44 SOAP services" | 44 declaration จริง แต่ **1 คือ `AdminService` (java:MSG)** และมี service ที่ชื่อซ้ำ/legacy (`command_wrapped`, `command_document`, `command_rpc`, `MyService`, `Version`, `urn:xmltoday-delayed-quotes`) | service เชิงธุรกิจจริง = **37**; ที่เหลือเป็น Axis demo/admin |
| "Java มี 3,160 ไฟล์" | 897 เป็น snapshot/sample | โค้ดที่ต้องพิจารณาย้ายจริง = 2,263 ไฟล์ แต่ส่วนใหญ่เป็น binding type ของ Huawei |

> ⚠️ ตัวเลข 2,263 **ไม่ใช่**จำนวน module — เป็นไฟล์ ส่วนใหญ่คือ JAX-RPC generated types จาก WSDL ของ Huawei CBS (`com/huawei/**`) ซึ่งไม่ใช่ business logic

---

## 1. สรุป Module ทั้งหมด (34 modules)

**สถานะหลักฐาน:** `S` = Source-confirmed · `I` = Inferred · `U` = Unknown · `D` = Dead/Unused candidate

### 1.1 PHP runtime (`legacy/php/cat_rtc_om/`)

| Module ID | Component | Source Path (ตัวแทน) | Business Capability | Target Module | Strategy | Priority | หลักฐาน |
|---|---|---|---|---|---|---|---|
| MOD-PHP-IAM-01 | PHP UI/session | `login.php`, `logout.php`, `run.php`, `util.php` | Authentication (MD5), session, permission bootstrap | `iam` | Replace | **P0** | `S` |
| MOD-PHP-IAM-02 | PHP UI | `user*.php`, `profile*.php`, `menu*.php`, `sy.php`, `sy_fix.php`, `operatorinformation_get.php` | Operator/profile/menu admin, permission matrix | `iam` | Replace | P1 | `S` |
| MOD-PHP-SQL-01 | PHP bridge | `getdata.php`, `execData.php`, `showDropdown.php`, `getsequence.php` | Generic SQL passthrough (SELECT/DML/sequence) ให้ UI | ❌ **ไม่มี target** (ต้อง retire) | **Retire / Wrap-เฉพาะที่ยังมี consumer** | **P0** | `S` |
| MOD-PHP-CUS-01 | PHP UI | `customer.php`, `customer_get.php`, `customer_list.php`, `load_customer.php` | Customer master + credit columns บน `CUSTOMER` | `customer` (+ `credit` columns) | Replace | **P0** | `S` |
| MOD-PHP-CRE-01 | PHP UI + service | `credit.php`, `credit_get.php`, `credit_list.php`, `credit_search*.php`, `process_credit.php` | Credit limit management (CRUD) + เรียก Comverse `SubscriberService` | `credit` | Replace | **P0** | `S` |
| MOD-PHP-PAY-01 | PHP UI | `payment*.php`, `hotbill*.php`, `process_payment.php`, `load_payment.php` | Payment record + hotbill | `payment` | Replace | P1 | `S` |
| MOD-PHP-PRD-01 | PHP UI | `product*.php`, `load_product.php` | Product/package master | `customer` (reference) | Replace | P2 | `S` |
| MOD-PHP-REF-01 | PHP UI | `bf_reference_code*.php`, `bf_reference_type*.php`, `setting.php` | Reference/lookup data | `customer` (reference) | Replace | P2 | `S` |
| MOD-PHP-EVT-01 | PHP UI | `normalised_event*.php` (16 live: list/get/grep/zgrep/summary/dashboard/by_system) | Event inquiry, dashboard, log search | `event` (read model) | Replace | P1 | `S` |
| MOD-PHP-ATT-01 | PHP UI | `attached_upload.php`, `attachhistory_*.php`, `map_attach_*.php`, `map_upload*.php` | Attachment + map/bulk upload | `attachment` | Replace | P1 | `S` |
| MOD-PHP-INT-01 | REST | `query_validity_rs.php`, `query_msim_rs.php`, `simota_ws.php` | MSISDN validity (HLR), MSIM query, OCSI/MOTA SIM profile | `provisioning` / `integration` | **Wrap → Replace** (contract frozen) | **P0** | `S` |
| MOD-PHP-INT-02 | SOAP (NuSOAP) | `query_custinfo_ws.php`, `query_custinfo_gws.php`, `query_msim_ws.php`, `check_change_sim_ws.php` | Customer/MSIM inquiry สำหรับ consumer ภายนอก | `customer` + `integration` | Wrap (FROZEN) | **P0** | `S` |
| MOD-PHP-INT-03 | SOAP (NuSOAP) | `pcf_ws.php`, `reorder_ws.php`, `reorder_rtc.php`, `pcfgw_by_rtc.php`, `pcfgw2site_by_rtc.php` | PCF/reorder operations (order flow) | `order` + `integration` | Wrap (FROZEN) | P1 | `S` |
| MOD-PHP-INT-04 | HTTP/SOAP bridge | `ims_ws.php`, `ocs_ws.php`, `ocs_converter.php`, `query_validity_ws.php`, `ServiceNuSoapXMLClient.php`, `SubscriberUpdateBalanceInstanceNuSoapXMLClient.php` | Proxy/transform ไป IMS, OCS/Comverse, SCG | `integration` | Wrap (FROZEN) | P1 | `S` |
| MOD-PHP-INT-05 | Service | `sendsms_process.php` | ส่ง SMS ผ่าน Huawei `SendSmsService` | `integration` | Replace (adapter) | P2 | `S` |
| MOD-PHP-BAT-01 | Batch (HTTP-triggered) | `adjustment_sms.php` | ปรับปรุง event/แจ้ง SMS ตาม URL param (ถูกเรียกโดย Java + external) | `event` + `integration` | Replace | P1 | `S` |
| MOD-PHP-OPS-01 | **Batch/DDL** | `maintain_partition.php` | `ALTER TABLE normalised_event DROP PARTITION` (DDL ที่รันจาก web) | `event` (retention job) | **Retire** (ห้าม port ตรง) | **P0** | `S` |
| MOD-PHP-OPS-02 | Batch | `process_send_error_event.php` | Reprocess error event | `event` | Replace | P2 | `I` |
| MOD-PHP-PLT-01 | Library | `nusoap.php`, `header.php`, `main.php`, `index.php`, `check_env.php`, `event_dummy.php` | NuSOAP runtime, layout, env check, dummy endpoint | — | Retire (แทนด้วย library ใหม่) | P2 | `S` |

> **หมายเหตุ `event_dummy.php`**: ถูกอ้างเป็น notify target ใน `WOM.properties` (`WO-RTCchangeSubOfferingNotifyURL=http://localhost:80/cat_rtc_om/event_dummy.php`) → **ยังไม่ยืนยันว่า dead** (ดู CLR-046)

### 1.2 Java runtime (`legacy/java/cat_wom/`)

| Module ID | Component | Source Path (ตัวแทน) | Business Capability | Target Module | Strategy | Priority | หลักฐาน |
|---|---|---|---|---|---|---|---|
| MOD-JAVA-CBS-01 | SOAP inbound (Axis) | `WEB-INF/server-config.wsdd` → 32 × `BcServices*Port` | รับคำสั่ง CBS: create subscriber, change status/offering/identity/credit limit, recharge, adjustment, group ops | `integration` (inbound) + `order`/`credit` | **Wrap** (contract frozen) → Replace internals | **P0** | `S` |
| MOD-JAVA-PRV-01 | SOAP inbound (Axis) | `HSS9860`, `SDPBasicServices`, `WoServicesPort`, `OrderItemService`, `UvcServicesModifyVoucherLockPort` | Provisioning HLR/HSS, SDP, work order, UVC | `provisioning` + `integration` | Wrap (FROZEN) | **P0** | `S` |
| MOD-JAVA-CB-01 | SOAP inbound + client | `CallBackWebServicePort`, `com/cat/ws/entity/womcallback/**` | Callback order status กลับ CRM | `integration` | Wrap (FROZEN) | P1 | `S` |
| MOD-JAVA-ASY-01 | Worker (in-process) | `AsynchronousFlow.java`, `AsynchronousResponseFlow.java`, `AsynchronousWorkerChild.java`, `WorkerChild.java`, `SynchronousWorkerChild.java`, `ContextManager.java` | Async execution engine + worker pool (`NoOfWorker`) | `apps/worker` | Replace | **P0** | `S` |
| MOD-JAVA-NTF-01 | Worker | `NotifyFlow.java`, `NotifyWorkerChild.java`, `NotifyUtil.java`, `SendSMS.java` | แจ้งเตือน CRM/iSAg/SMS/WO-RTC (event type 500) | `integration` + `event` | Replace | **P0** | `S` |
| MOD-JAVA-EVT-01 | Persistence | `InsertEvent.java` | INSERT `NORMALISED_EVENT`, event lock/claim, credit-limit tap → `SUB_CREDIT_LIMIT` | `event` + `credit` | Replace | **P0** | `S` |
| MOD-JAVA-HLR-01 | Adapter (Telnet) | `com/png/service/hlr/**` (145 ไฟล์), `HLRServer.java`, `HSS9860.java`, `command.java` | HLR/UDM command set (`LST`/`MOD`/`ADD`/`ACT`/`DEA`), provisioning เครือข่าย | `provisioning` | Replace (adapter ใหม่ + safety gate) | **P0** | `S` |
| MOD-JAVA-WO-01 | Worker/queue | `WoUtil.java` | Work-order queue บนตาราง `SCG` / `PCF` (DELETE 121 + 62 ครั้ง) | `order` | Replace | P1 | `S` |
| MOD-JAVA-PLT-01 | Library | `DBUtil.java`, `ConnectionPool.java`, `FlowUtil.java`, `WOMUtil.java`, `ObjectToXml.java`, `GzipUtil.java`, `HttpServletUtil.java`, `TLSSocketFactory.java`, `MyHashMap.java` | Utility พื้นฐาน (JDBC pool, XML, TLS, hash map) | `infrastructure` | Replace | P1 | `S` |
| **MOD-JAVA-JSP-01** | **JSP ที่ web root** | `util.jsp` (DML + pool), `ThreadList.jsp`, `fingerprint.jsp`, `happyaxis.jsp`, `SAM.jsp`, `i18nLib.jsp`, `index.jsp` | ❗ **ไม่มี business capability** — `util.jsp` มี INSERT/UPDATE `tm_document_numbers`, `account_history`; `ThreadList.jsp`/`fingerprint.jsp`/`happyaxis.jsp` เปิดเผย internals | ❌ **ไม่มี target** | **Retire** (ห้ามพอร์ต) | **P0** | `S` |

### 1.3 Dead / Unused candidates

| Module ID | Component | Source Path | เหตุผลที่จัดเป็น candidate | หลักฐาน |
|---|---|---|---|---|
| MOD-DEAD-01 | Axis samples | `WEB-INF/classes/samples/**` (131 ไฟล์) | เป็นตัวอย่าง bundled มากับ Axis distribution | `S` (path) |
| MOD-DEAD-02 | Versioned snapshots | `*.\YYYY-MM-DD*.java` (766), `*.YYYY-MM-DD*.php` (126) | ชื่อไฟล์ลงวันที่ = สำเนาเก็บย้อนหลัง ไม่ถูก compile/include | `S` (ชื่อไฟล์) |

> ⚠️ **MOD-DEAD-02 ยังไม่ยืนยัน 100%** — PHP ที่ `require` ไฟล์ที่มีวันที่ (เช่น `sy.php` → `sy_fix.php`) ต้องตรวจทีละไฟล์ ก่อนลบ (CLR-047)

---

## 2. รายละเอียดต่อ Module (ตาราง / API / Integration / Dependency)

### 2.1 MOD-PHP-CRE-01 — Credit Management (หัวใจของ Phase 1)

| ด้าน | หลักฐาน |
|---|---|
| Source | `credit.php` (obfuscated → decode ได้), `credit_get.php`, `credit_list.php`, `credit_search.php`, `process_credit.php` |
| DB อ่าน | `credit_history`, `credit_search`, `customer`, `product_history`, `reference_code`, `service_type`, `customer_node_type` |
| DB เขียน | `credit_history` (INSERT/UPDATE/DELETE ผ่าน `execData.php`), `credit_search` (INSERT/UPDATE/DELETE), **`customer`** (`update customer set auto_credit_limit = … where id = …`) |
| External API | Comverse `SubscriberUpdateBalanceInstance` → `http://10.100.130.150:8001/services/SubscriberService` |
| Integrations | Comverse OCS (balance instance), CBS (ทางอ้อมผ่าน event) |
| Depends on | `MOD-PHP-SQL-01` (execData/getdata), `MOD-PHP-IAM-01` (session), `util.php` |
| Target | `credit` domain + `credit` REST (`/api/v1/credit-records`) |
| Strategy | Replace |
| Acceptance | legacy `credit.php` flows ทั้งหมดมี equivalent ใน UI ใหม่; `CUSTOMER`/`SUB_CREDIT_LIMIT` write path ได้ owner เดียว (CLR-032/040 ปิด) |
| Evidence | decoded `credit.php` (`table = 'credit_history'`, `Url = "execData.php"`), `process_credit.php` (`update customer set auto_credit_limit = …`) |

> 🔎 **หลักฐานสำคัญ:** `process_credit.php` เขียน `CUSTOMER.AUTO_CREDIT_LIMIT` โดยตรง ขณะที่ `customer.php` ก็เขียนคอลัมน์เดียวกันผ่านฟอร์ม customer → **legacy มี 2 UI เขียนคอลัมน์เดียวกันอยู่แล้ว** (ดู `database/credit-data-lineage-and-source-of-truth.md`)

### 2.2 MOD-JAVA-EVT-01 — Event persistence + credit tap

| ด้าน | หลักฐาน |
|---|---|
| Source | `com/png/InsertEvent.java` (1,983 บรรทัด) |
| DB เขียน | `NORMALISED_EVENT` (INSERT 76 คอลัมน์), `SUB_CREDIT_LIMIT` (UPDATE → ถ้า 0 row แล้ว INSERT), `HLR_VALIDITY` (UPDATE → INSERT) |
| Sequence | `{? = call MY_NEXTVAL('NORMALISED_EVENT')}` |
| Event claiming | `LockAsynEvent` = `UPDATE … SET EVENT_CLASS_CODE=-1 WHERE NORMALISED_EVENT_ID=? AND LAST_MODIFIED=? AND NORMALISED_EVENT_TYPE_ID IN (1,2) AND EVENT_CLASS_CODE=-2` (optimistic claim บน `LAST_MODIFIED`) |
| Response claiming | `LockAsynResponseEvent` ใช้ `CASCADE_CARRIER_CODE` -2→-1 |
| Credit tap filter | `EVENT_CLASS_CODE=0` AND `RATE_BAND ∈ {C_DEMO_ALL_FEE_LIMIT, C_BILLCYCLE_CUTOFF_LIMIT, C_BILL_CYCLE_LIMIT, W_DYNAMIC_LIMIT, W_NON_FIX_LIMIT, C_BILL_CYCLE_LIMIT_Hybrid, W_DYNAMIC_LIMIT_Hybrid, W_NON_FIX_LIMIT_Hybrid}` AND (`EVENT_TYPE_CODE=200` หรือ (`222` และ `DURATION≠2`)) → UPDATE `SUB_CREDIT_LIMIT` |
| Target | `event` + `credit` |
| Strategy | Replace (⚠️ ต้อง preserve semantics ของ claim/lock — ดู `integration/event-processing-state-machine.md`) |
| Acceptance | state machine ใหม่รองรับ claim/lease เทียบเท่า + credit tap parity test (synthetic event 200/222) |
| Evidence | `InsertEvent.java` methods `InsertEvent`, `FilterAndLogCreditLimtEvent`, `LogCreditLimitEvent`, `LogHlrValidity`, `LockAsynEvent`, `LockAsynResponseEvent`, `LockNotifyEvent`, `FilterAndNotifyEvent`, `UpdateEvent` |

### 2.3 MOD-JAVA-HLR-01 — HLR/UDM adapter

| ด้าน | หลักฐาน |
|---|---|
| Source | `com/png/service/hlr/*.java` (145 ไฟล์), `com/png/www/service/hlr` (6) |
| Protocol | **Telnet (raw TCP)** port 7776 (`HLR*.properties`) |
| Command set (พบใน source) | `LST LCK`, `LST CBAR`, `LST ODBDAT`, `LST RSZI`, `LST PLMNRSZI`, `LST MSIM`, `LST SUB`, `LST KI`, `LST SMDATA`, `LST SNSSAI`, `LST AMDATA`, `MOD AMDATA`, `MOD ARD`, `MOD CAMEL`, `MOD COMISDN`, `MOD DIAMRRS`, `MOD EPS`, `MOD HHSSIMSI`, `MOD HHSSISDN`, `MOD HHSSSUB`, `MOD HHSSTN`, `MOD HSUBID`, `ADD HHSSSUB`, `ADD KI`, `ADD SMDATA`, `ADD SNSSAI`, `ADD TPLSUB`, `ACT BAIC`, `ACT BAOC`, `ACT CWAIT`, `DEA BAIC`, `DEA BAOC`, `DEA CWAIT`, `HLR SUSPEND L1/L2`, `HLR RESUME`, `HLR SHD`, `HLR SRV`, `HLR LST MSIM`, `IOT PO` |
| Retry ที่มีอยู่ | `retry=3` ใน properties; `ConnectionTimeOut` 3/10/50 วินาที |
| Idempotency | **ไม่มีหลักฐาน** — `MOD`/`ADD`/`ACT`/`DEA` เป็น non-idempotent network mutation |
| Target | `provisioning` |
| Strategy | Replace — **ต้องมี manual-approval gate สำหรับ mutation** (CLR-026) |
| Acceptance | ไม่มี auto-retry บน mutation; dry-run mode; audit ต่อ command; parity test กับ sandbox HLR |
| Evidence | `grep` command literals ใน `com/png/service/hlr/*.java`, `HLR.properties` |

### 2.4 MOD-JAVA-WO-01 / MOD-PHP-PAY-01 — ตารางคิวและ payment

| Module | ตาราง | หลักฐาน |
|---|---|---|
| MOD-JAVA-WO-01 | `SCG` (DELETE 121 ครั้ง), `PCF` (DELETE 62 ครั้ง) | `com/png/WoUtil.java` — ตารางเหล่านี้ทำหน้าที่เป็น **work queue ที่ consume ด้วย DELETE** ไม่ใช่ entity table |
| MOD-PHP-PAY-01 | `PAYMENT` | `process_payment.php`: `update Payment set payment_status_code = 1, general_2 = current_timestamp where payment_id = …` |

> ⚠️ `SCG`/`PCF` **ไม่มี DDL ใน dump** → ต้องยืนยันว่าเป็น table จริงหรือ synonym/view (CLR-048)

### 2.5 Dependency graph (ระดับ module)

```mermaid
flowchart LR
  subgraph PHP
    IAM[MOD-PHP-IAM-01/02] --> BR[MOD-PHP-SQL-01]
    CUS[MOD-PHP-CUS-01] --> BR
    CRE[MOD-PHP-CRE-01] --> BR
    CRE --> COMVERSE[Comverse SubscriberService]
    PAY[MOD-PHP-PAY-01] --> BR
    EVTUI[MOD-PHP-EVT-01] --> BR
    ATT[MOD-PHP-ATT-01] --> BR
    INT1[MOD-PHP-INT-01/02/03/04] --> BR
    BAT[MOD-PHP-BAT-01] --> BR
    OPS[MOD-PHP-OPS-01] --> DDL[(DDL on NORMALISED_EVENT)]
  end
  subgraph Java
    CBS[MOD-JAVA-CBS-01] --> ASY[MOD-JAVA-ASY-01]
    PRV[MOD-JAVA-PRV-01] --> ASY
    ASY --> EVTP[MOD-JAVA-EVT-01]
    ASY --> HLR[MOD-JAVA-HLR-01]
    ASY --> NTF[MOD-JAVA-NTF-01]
    EVTP --> WO[MOD-JAVA-WO-01]
    NTF --> SMSgw[SMS Gateway]
    NTF --> CRM[CRM / iSAg / WO-RTC]
  end
  EVTP --> DB[(NORMALISED_EVENT / SUB_CREDIT_LIMIT)]
  BR --> DB
  HLR --> HLRnet[(HLR/UDM :7776)]
  CBS --> CBSnet[(Huawei CBS)]
```

---

## 3. สิ่งที่ยังไม่ครบ (Unknown — ห้ามเดา)

| # | ช่องว่าง | Module ที่กระทบ | ต้องได้จาก |
|---|---|---|---|
| U-01 | Consumer จริงของ endpoint แต่ละตัว | MOD-PHP-INT-01…05, MOD-JAVA-CBS-01 | access log / API owner (CLR-036) |
| U-02 | Module ใดถูกเรียกจาก cron ภายนอก | MOD-PHP-BAT-01, MOD-PHP-OPS-01/02 | crontab / scheduler (ISM-04, CLR-046) |
| U-03 | `SCG`/`PCF` เป็น table หรือ synonym | MOD-JAVA-WO-01 | DBA (CLR-048) |
| U-04 | ไฟล์ที่ถูก `require` แบบมีวันที่ | MOD-DEAD-02 | static require graph + runtime check (CLR-047) |
| U-05 | `process_send_error_event.php` ใช้งานจริงหรือไม่ | MOD-PHP-OPS-02 | access log |
| U-06 | จำนวน consumer/traffic ต่อ SOAP service | MOD-JAVA-CBS-01, PRV-01, CB-01 | network log |
| U-07 | Oracle objects ที่ไม่มีใน dump (procedures/triggers/jobs) | ทุก module ที่เขียน DB | DBA (CLR-014, UNK-016) |
| U-08 | UI menu จริงที่ผู้ใช้เห็น (ขึ้นกับ `PROFILE_MENU` ใน DB) | MOD-PHP-IAM-02, ทุก PHP UI | DB snapshot (sanitized) |

---

## 4. Acceptance criteria ระดับโครงการ (Definition of Migration Complete)

| # | เกณฑ์ | ตรวจอย่างไร |
|---|---|---|
| 1 | ทุก module ใน §1 มี disposition (Replace/Wrap/Retire) | เอกสารนี้ + `legacy-module-disposition-report.md` |
| 2 | ไม่มี module สถานะ `U` เหลืออยู่ใน scope ที่จะ cutover | checklist ต่อ module |
| 3 | ทุก external contract ที่ยัง active มี contract test ผ่าน | `api/03-api-contract-test-strategy.md` |
| 4 | ไม่มี legacy writer เหลือบนตารางที่ new module เป็นเจ้าของ | `database/legacy-writer-inventory.md` §verification |
| 5 | Legacy UI ของ module ที่ migrate แล้วถูกปิด (route/block) | `migration/ui-coexistence-architecture.md` |
| 6 | Dead code ถูกยืนยันก่อนลบ (ไม่ใช่ลบตามชื่อไฟล์) | CLR-047 ปิด |

---

## 5. อ้างอิง

- `migration/legacy-module-disposition-report.md` — เหตุผล Replace/Wrap/Retire ต่อ module
- `database/legacy-writer-inventory.md` — ใครเขียนตารางอะไร
- `api/api-deployment-routing-inventory.md` — endpoint inventory
- `integration/integration-reliability-matrix.md` — integration ต่อระบบ
- `api/01-legacy-api-contract-inventory.md` — contract เดิม
