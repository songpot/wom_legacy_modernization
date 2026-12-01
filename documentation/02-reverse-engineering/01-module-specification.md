# 02.1 — Module Specification

รูปแบบต่อ module: **Module Name · Purpose · Source Files · Main Functions · Business Logic · Input/Output · Validation · DB Tables · SQL/SP · API Dependencies · User Roles · Error Handling · Related Modules**

---

## M-01 — Event Ingestion (Normalised Event)

| Field | รายละเอียด |
|---|---|
| **Purpose** | รับ event จากภายนอก (CBS/OCS/SCG/CRM) แล้วเขียนลงคิว `NORMALISED_EVENT` เพื่อประมวลผลแบบ async |
| **Source Files** | `com/png/InsertEvent.java` (1,982 LOC), `com/png/MyHashMap.java`, `com/png/GzipUtil.java` |
| **Main Functions** | `InsertEvent` (constructor + insert), `SelectEvent(Connection, NORMALISED_EVENT_ID)`, `FilterAndNotifyEvent(...)`, `FindConsumptionLimitType(...)` |
| **Business Logic** | 1) รับ payload (object/XML) → 2) normalize เป็นคอลัมน์ `A_PARTY_*` / `B_PARTY_*` → 3) insert พร้อม `NORMALISED_EVENT_TYPE_ID`, `PARENT_NORMALISED_EVENT_ID`, `FILE_RECORD_NR` → 4) คัดกรองและส่ง notify |
| **Input** | SOAP request (CBS/WO), หรือ event object ภายใน |
| **Output** | row ใน `NORMALISED_EVENT`; `MyHashMap` ของ event |
| **Validation** | ตรวจ BLOB vs string ตาม `ResultSetMetaData`; ไม่พบ business validation ที่ชัดเจน (**UNKNOWN**) |
| **DB Tables** | `NORMALISED_EVENT` (76 cols), `NORMALISED_EVENT_TEMP`, `NORMALISED_EVENT_1479/1481/1481_2` |
| **SQL/SP** | `select * from normalised_event where normalised_event_id = ?` (prepared — ดี) |
| **API Deps** | INT-02/03 (CBS), M-05 |
| **User Roles** | ไม่มี user โดยตรง (system-to-system) |
| **Error Handling** | `catch(Exception e){ e.printStackTrace(); }` — **กลืน exception** (ไม่ log structured, ไม่ rollback) |
| **Related** | M-02, M-11 |
| **สถานะ** | **CONFIRMED** (schema + code) / การ normalize field mapping = **INFERRED** |

---

## M-02 — Flow / Order Processing Engine

| Field | รายละเอียด |
|---|---|
| **Purpose** | ประมวลผล event ตามชนิด (order type) โดยเรียก logic ย่อย/ระบบปลายทาง |
| **Source Files** | `com/png/FlowUtil.java` (**18,796 LOC**), `AsynchronousFlow.java`, `AsynchronousWorkerChild.java`, `WorkerChild.java`, `SynchronousWorkerChild.java` |
| **Main Functions** | `FlowUtil.request(HashMap)` (line 148), `FlowUtil.process(Connection, MyHashMap, Object, InsertEvent, normalised_event_id, original_file_record_nr, file_record_nr, external_file_record_nr, HashMap RequestOutput)` (line 12,498) |
| **Business Logic** | dispatch ตาม `className` / event type ไปยัง handler; `RequestOutput.put("ERROR_MESSAGE","WOM Error no class to process " + className)` เมื่อไม่พบ handler |
| **Input** | `HashMap RequestInput` (event row + payload) |
| **Output** | `HashMap RequestOutput` + side effects (DB, HLR, CBS) |
| **Validation** | กระจายใน handler; ไม่มี central validation layer (**CONFIRMED**) |
| **DB Tables** | อ่าน/เขียนผ่าน `InsertEvent` + `WoUtil` (ดู `06-database/01`) |
| **SQL/SP** | prepared statements เป็นส่วนใหญ่ แต่มี string concat ปน (ดู SEC-004) |
| **API Deps** | INT-01..09 |
| **User Roles** | system |
| **Error Handling** | ใส่ `ERROR_MESSAGE` ใน output map; หลายจุด `printStackTrace()` |
| **Related** | ทุก module |
| **สถานะ** | **CONFIRMED** โครงสร้าง / **INFERRED** กฎธุรกิจย่อย (18.8k LOC, nested if จำนวนมาก) |

> **หมายเหตุวิศวกรรม:** `FlowUtil.java` เป็น **God Class** (18.8k LOC, method เดียว 6,300+ บรรทัด) — เป็นหนี้ทางเทคนิคอันดับ 1

---

## M-03 — Provisioning (HLR / HSS / UDM)

| Field | รายละเอียด |
|---|---|
| **Purpose** | สั่ง provisioning ผู้ใช้บริการบน HLR/HSS/UDM (เปิด/ปิด service, APN, RSZI, 5G) |
| **Source Files** | `com/png/service/hlr/HSS9860.java` (5,315), `HLRServer.java` (405), `command.java` (47), `com/png/www/service/hlr/*` (stubs), `HLR*.properties` |
| **Main Functions** | `HSS9860.SRV("WOM")` (init), `SHD("WOM")` (shutdown), `LoadProperties()`, `OCS_TO_HLR_CMDS(String[] CODES, String[] VALUES, String ISDN, String IMSI)`, `GetCMDParameter(CMD, parameter)`, `MOD_APN_V2(MOD_RSZI, MOD_PLMNRSZI, …)` |
| **Business Logic** | แปลง "CODES/VALUES" เป็นชุดคำสั่ง HLR (เช่น `H_SUB_MOD_APN_V2`) แล้วส่งผ่าน Telnet socket; ตรวจ response ด้วยการ parse parameter (`parameter=value`) |
| **Input** | MSISDN (ISDN), IMSI, code/value pairs |
| **Output** | HLR response string[]; log; `HLR_VALIDITY` (ตารางอ้างอิง) |
| **Validation** | parse แบบ substring (`CMD.indexOf(parameter + "=")`) — เปราะบางต่อ response format เปลี่ยน |
| **DB Tables** | `HLR_VALIDITY` (MSISDN, CODE, VALUE) |
| **SQL/SP** | ไม่มี SP; ใช้ JDBC ตรง |
| **API Deps** | INT-01 (Telnet), INT-13 |
| **User Roles** | system (ผ่าน M-02) |
| **Error Handling** | retry จาก `retry` ใน properties; timeout; **ไม่มี transaction/rollback** |
| **Related** | M-02, M-04 |
| **สถานะ** | **CONFIRMED** protocol เป็น Telnet socket; command catalog = **INFERRED** (มี 100+ command ใน code) |

---

## M-04 — CBS / OCS / SCG Integration (Ar & Bc & Wo & Sdp & Uvc)

| Field | รายละเอียด |
|---|---|
| **Purpose** | เรียก/ให้บริการ SOAP กับ Huawei CBS (AR/BC/UVC/WO) และ SDP/iSAg |
| **Source Files** | `com/huawei/www/bme/cbsinterface/{arservices,bcservices,cbscommon,bccommon,uvcservices,uvcheader,woservices}/*` (~2,200 ไฟล์), `com/huawei/cbs/ar/wsservice/arcommon/*`, `com/huawei/sdp/ib/*`, `com/png/WoUtil.java` (5,102) |
| **Main Functions** | `WoUtil.request(HashMap)`, `WoUtil.Call_IMS_ENS_PCF(Properties, MyHashMap)`, `WoUtil.FindMinPriorityFromProducts(MyHashMap, MyHashMap)`, `FormatMSISDN(input, to_format)`, `GenMessageSequence()` |
| **Business Logic** | mapping คำขอภายใน → SOAP message ของ CBS; เลือก endpoint ตาม properties (OCS/SCG/PROV); จัดการ priority ของ product (`SCG_TO_PRIORITY.tab`) |
| **Input** | `HashMap` คำขอ (MSISDN, amount, offering, …) |
| **Output** | `HashMap` ผลลัพธ์ + SOAP response |
| **Validation** | `FindOrderItemType(orderItem[], type)`; `DateDiff`; validation อื่นกระจาย |
| **DB Tables** | `NORMALISED_EVENT`, `SUBSCRIBER` (อ้างใน code), อื่น ๆ ผ่าน SQL string |
| **SQL/SP** | mixed (prepared + concat) |
| **API Deps** | INT-02..07, 12, 13 |
| **User Roles** | system |
| **Error Handling** | `AxisFault` handling บางจุด; timeout จาก `ConnectionTimeOut` |
| **Related** | M-02, M-03, M-05 |
| **สถานะ** | **CONFIRMED** (service list + wsdd) / field-level contract = third-party (Huawei XSD) |

---

## M-05 — Notification (CRM / iSAg / SMS)

| Field | รายละเอียด |
|---|---|
| **Purpose** | แจ้งผล/สถานะไปยัง CRM, iSAg, และ SMS |
| **Source Files** | `com/png/NotifyUtil.java` (1,809), `NotifyFlow.java`, `NotifyWorkerChild.java`, `SendSMS.java` (224), `ObjectToXml.java` |
| **Main Functions** | `NotifyFlow.ProcessEvent()`, `NotifyUtil.*` (outbound HTTP per `*NotifyURL`), `SendSMS` (HTTP + custom TLS) |
| **Business Logic** | อ่าน event ที่ต้องแจ้ง → เลือก URL ตามชนิด (`CrmNotifyURL`, `iSAgNotifyURL`, `WO-RTC*NotifyURL` ×5, `SmsURL`) → POST → บันทึกผล |
| **Input** | event row / message |
| **Output** | HTTP call + status |
| **Validation** | ไม่พบ retry policy กลาง (**UNKNOWN**) |
| **DB Tables** | `NORMALISED_EVENT` (flag/สถานะ) |
| **API Deps** | INT-09, INT-10 |
| **User Roles** | system |
| **Error Handling** | try/catch + log; **TLS trust ถูกปิด** (SEC-013) |
| **Related** | M-01, M-02, M-11 |
| **สถานะ** | **CONFIRMED** |

---

## M-06 — WOM ⇄ CRM Callback

| Field | รายละเอียด |
|---|---|
| **Purpose** | รับ callback สถานะ order จาก WOM/CRM |
| **Source Files** | `com/cat/ws/entity/womcallback/*` (12 ไฟล์), `com/hpe/ov/sa/ws/womcallback/*` (backup) |
| **Main Functions** | `CallBackWebServiceServiceSoapBindingImpl` (endpoint), `OrderItem`, `OrderItems`, `Request`, `ReturnTypeOrderStatusCallback` |
| **Business Logic** | รับ `OrderItem[]` + `Properties` → อัปเดตสถานะ order |
| **Input** | SOAP `Request{ OrderItem[], Properties }` |
| **Output** | `ReturnTypeOrderStatusCallback` |
| **Validation** | ไม่พบ (**UNKNOWN**) |
| **DB Tables** | INFERRED: ตาราง order/event |
| **API Deps** | INT-09, INT-03 (`WoServicesPort`) |
| **User Roles** | system |
| **Error Handling** | AxisFault |
| **Related** | M-02, M-05 |
| **สถานะ** | **CONFIRMED** endpoint; business effect = **INFERRED** |

---

## M-07 — Authentication & Operator Management (PHP)

| Field | รายละเอียด |
|---|---|
| **Purpose** | login/logout, จัดการ operator, profile, menu permission |
| **Source Files** | `login.php`, `logout.php`, `user.php`, `user_get.php`, `user_get_password.php`, `profile*.php`, `menu*.php`, `profile_menu*.php`, `operatorinformation_get.php` |
| **Main Functions** | `loginfail()`, `ConnectDb()` (util.php), session bootstrap |
| **Business Logic** | `SELECT … FROM ATLANTA_OPERATOR O, ATLANTA_PROFILE P WHERE O.ATLANTA_PROFILE_ID=P.ATLANTA_PROFILE_ID AND OPERATOR_LOGIN_NAME=? AND PASS_WORD=? AND STATUS_CODE=1` (prepared) → ตั้ง `$_SESSION['OPERATOR_ID'|'USER_LOGIN'|'USER_NAME'|'PROFILE_ID'|'PROFILE_NAME']` → `UPDATE ATLANTA_OPERATOR SET GENERAL_2=CURRENT_TIMESTAMP` (last sign-in) |
| **Input** | `$_POST['user']`, `$_POST['password']` (หรือ GET — รับทั้งคู่!) |
| **Output** | session + redirect `index.php` |
| **Validation** | เช็คค่าว่างเท่านั้น; ไม่มี rate limit/lockout (SEC-001x) |
| **DB Tables** | `ATLANTA_OPERATOR` (26 cols), `ATLANTA_PROFILE`, `PROFILE_MENU`, `MENU` |
| **API Deps** | ไม่มี |
| **User Roles** | operator ตาม `ATLANTA_PROFILE` + `SUPERUSER_IND_CODE` |
| **Error Handling** | `loginfail()` → message ภาษาไทย + redirect |
| **Related** | M-08..M-13 (ทุกหน้าจอ) |
| **สถานะ** | **CONFIRMED** |

---

## M-08 — Credit Limit Management (PHP)

| Field | รายละเอียด |
|---|---|
| **Purpose** | ค้นหา/กำหนดวงเงินเครดิตของลูกค้า (auto/fix/temp) |
| **Source Files** | `credit.php`, `credit_get.php`, `credit_list.php`, `credit_search.php`, `credit_search_get.php`, `credit_search_list.php`, `process_credit.php`, `customer.php`, `customer_get.php`, `customer_list.php` |
| **Main Functions** | `validateInputMain()` (JS), `updateRecord()` (JS→`execData.php`), `setDataToString/setDataToNumeric` (JS) |
| **Business Logic** | 3 ประเภทวงเงิน: **auto / fix / temp** (`AUTO_CREDIT_LIMIT`, `FIX_CREDIT_LIMIT`, `TEMP_CREDIT_LIMIT`, `CREDIT_LIMIT_TYPE`), มีช่วงเวลา (`CREDIT_START_DATE`, `CREDIT_END_DATE`); ค้นหาด้วย **customer type + product + service type** (`CREDIT_SEARCH`) แล้วได้วงเงินจาก `CREDIT_HISTORY` |
| **Input** | ฟอร์ม (billing amount, credit limits, type, dates, product/service/type) |
| **Output** | ตาราง customer + บันทึกประวัติ |
| **Validation** | client-side เท่านั้น (`validate(el,'number',…,2)`) — **ไม่มี server-side validation** (CONFIRMED) |
| **DB Tables** | `CUSTOMER` (16), `CREDIT_SEARCH` (4), `CREDIT_HISTORY` (9), `SUB_CREDIT_LIMIT` (3), `CUSTOMER_NODE_TYPE`, `PRODUCT_HISTORY`, `SERVICE_TYPE` |
| **API Deps** | INT (CBS change credit limit — INFERRED ผ่าน `process_credit.php`) |
| **User Roles** | operator (ไม่มี field-level restriction) |
| **Error Handling** | `catch` แล้ว `echo "$query <br> Error:" . $e` → **error/query leak** (SEC-020) |
| **Related** | M-07, M-14, M-10 |
| **สถานะ** | **CONFIRMED** (schema + UI + JS); กฎการคำนวณวงเงิน = **UNKNOWN** (ไม่มี algorithm ใน source) |

---

## M-09 — Customer & Product Reference

| Field | รายละเอียด |
|---|---|
| **Purpose** | ข้อมูลลูกค้า/ผลิตภัณฑ์/ประเภทบริการ และ reference code |
| **Source Files** | `customer*`, `product*`, `bf_reference_code*`, `bf_reference_type*`, `setting.php`, `normalised_event_summary*` |
| **Main Functions** | list/get/CRUD ผ่าน `getdata.php` + `execData.php` |
| **Business Logic** | master data maintenance; `REFERENCE_CODE`/`REFERENCE_TYPE` เป็น lookup ทั่วไป |
| **DB Tables** | `CUSTOMER`, `CUSTOMER_NODE_TYPE`, `PRODUCT_HISTORY` (20), `SERVICE_TYPE`, `REFERENCE_CODE`, `REFERENCE_TYPE`, `EMP` |
| **สถานะ** | **CONFIRMED** โครงสร้าง / business meaning ของ `GENERAL_1..10`, `COL_01..70` = **UNKNOWN** |

---

## M-10 — Payment & Billing Reference

| Field | รายละเอียด |
|---|---|
| **Purpose** | บันทึก/ค้นหา payment, batch, payment type |
| **Source Files** | `payment*`, `process_payment.php`, `load_payment.php`, `hotbill*`, `report_customer.php` |
| **Main Functions** | CRUD + batch + report |
| **DB Tables** | `PAYMENT` (23), `PAYMENT_BATCH`, `PAYMENT_TYPE` |
| **API Deps** | INT-02 (AR payment) — INFERRED |
| **สถานะ** | **CONFIRMED** schema; การเชื่อมกับ CBS payment = **INFERRED** |

---

## M-11 — Event Monitoring / Dashboard

| Field | รายละเอียด |
|---|---|
| **Purpose** | ดู/ค้นหา event, dashboard, summary, grep/zgrep |
| **Source Files** | `normalised_event*.php` (~50), `normalised_event_dashboard*` (19) |
| **Main Functions** | list/get/grep/summary/dashboard-by-system/chart |
| **Business Logic** | อ่านจาก `normalised_event_v` (view!) + `NORMALISED_EVENT`; grep ด้วย SQL `LIKE`/`INSTR` |
| **DB Tables** | `NORMALISED_EVENT`, view `normalised_event_v` (**พบใน code แต่ไม่อยู่ใน dump** → UNK-016), `EC` (event class), `ET` (event type) |
| **API Deps** | ไม่มี |
| **สถานะ** | **CONFIRMED** UI + SQL |

---

## M-12 — Bulk Upload / Map Upload

| Field | รายละเอียด |
|---|---|
| **Purpose** | นำเข้าไฟล์จำนวนมาก (customer/payment/product) และไฟล์ GIS/map |
| **Source Files** | `map_upload*.php` (~15), `map_attach_*.php`, `load_customer/payment/product.php`, `maintain_partition.php`, `map_upload_layer.sh` |
| **Business Logic** | อ่าน config คอลัมน์ (`BULK_LOAD_COLUMN`) → map ลง `BULK_LOAD.COL_01..COL_70` → import |
| **DB Tables** | `BULK_LOAD` (88 cols), `BULK_LOAD_COLUMN`, `BULK_LOAD_FILE` |
| **สถานะ** | **CONFIRMED** schema; รูปแบบไฟล์ต้นทาง = **UNKNOWN** |

---

## M-13 — Attachment Management

| Field | รายละเอียด |
|---|---|
| **Purpose** | อัปโหลด/ผูกไฟล์กับ reference (customer/credit/payment) |
| **Source Files** | `attached_upload.php` (**plaintext**), `attachhistory_add/get/delete.php` (**plaintext**) |
| **Business Logic** | upload → สร้างชื่อ `date_seq.ext` → เก็บที่ `attached/` → บันทึก `ATTACH_HISTORY(REFERENCE_TYPE_ID, REFERENCE_CODE, REFERENCE_ID, ATTACH_FILE, OPERATOR_ID)` |
| **DB Tables** | `ATTACH_HISTORY` (9), `REFERENCE_TYPE`, `REFERENCE_CODE` |
| **Validation** | **หักล้างไม่ได้ผล** (SEC-010) |
| **สถานะ** | **CONFIRMED** |

---

## M-14 — Generic SQL Bridge ⚠️

| Field | รายละเอียด |
|---|---|
| **Purpose** | "API" กลางให้ JavaScript เรียก SQL ได้โดยตรง (ใช้โดยทุกหน้าจอ CRUD) |
| **Source Files** | `getdata.php`, `execData.php`, `showDropdown.php`, `getsequence.php` |
| **Main Functions** | SELECT (getdata), INSERT/UPDATE/DELETE (execData), dropdown (showDropdown), next sequence (getsequence) |
| **Business Logic** | รับ `table`, `column`, `criteria`, `values`, `order`, `group_by` จาก request แล้ว **ต่อสตริงเป็น SQL** |
| **Input** | `$_POST` **หรือ** `$_GET` (รองรับทั้งคู่) |
| **Output** | JavaScript code (`var table = new Array()…`) หรือข้อความ |
| **Validation** | **ไม่มีเลย** — ไม่มี allowlist ตาราง/คอลัมน์ |
| **สถานะ** | **CONFIRMED — Critical (SEC-001)** |

> **ผลกระทบต่อ modernization:** นี่คือ "API layer" ที่แท้จริงของระบบ PHP ทั้งหมด → ไม่สามารถ map เป็น REST ตรง ๆ ได้ ต้องออกแบบ domain API ใหม่ (ดู ADR-011 — persistence/API portability; ADR-004 คือ database strategy)
