# Legacy API Contract Inventory

> **วิธีการ:** static inspection ของ source (ไม่อ่าน production, ไม่เรียก API จริง)
> **สถานะทุกตัวเริ่มที่ `NOT_TESTED`** — ยกเว้นที่ระบุ `NEED_CLARIFICATION`
> **Consumer:** source ไม่บันทึกผู้เรียก → **NEED_CLARIFICATION ทุกตัว** จนกว่าจะได้ access log/owner confirmation

## 0. ขอบเขตที่ตรวจพบ (สรุปจำนวน)

| กลุ่ม | จำนวน | หลักฐาน |
|---|---|---|
| REST/JSON-HTTP (PHP) | 11 path (ใน 6 ไฟล์) | `query_validity_rs.php`, `simota_ws.php`, `getdata.php`, `execData.php`, `showDropdown.php`, `getsequence.php` |
| SOAP (NuSOAP, PHP) | 7 endpoint | `query_custinfo_ws.php`, `query_msim_ws.php`, `pcf_ws.php`, `reorder_ws.php`, `reorder_rtc.php`, `check_change_sim_ws.php`, `query_custinfo_gws.php` |
| SOAP (Axis, Java) | 44 `<service>` declarations (37 เปิดใช้งาน) | `WEB-INF/server-config.wsdd` |
| JWS (Axis) | 4 (`My`, `EchoHeaders`, `SAM`, `StockQuoteService`) | `*.jws` |
| PHP UI endpoints (internal AJAX) | ~120 modules | ไฟล์ `.php` ระดับ root (obfuscated) |

> ⚠️ **ข้อจำกัด:** รายการนี้อ้างจาก source ที่มีใน repository เท่านั้น — ถ้ามี reverse proxy/gateway ที่ map path อื่น (เช่น `/api/...` → PHP) ต้องยืนยัน (CLR-036)

---

## 1. REST / JSON-HTTP endpoints

### API-RS-001 — Query Validity (JSON)

| ด้าน | ค่า |
|---|---|
| File | `cat_rtc_om/query_validity_rs.php` |
| Method | `GET` (mode=list) / `POST` (mode=add) / `PUT` (mode=update) / `DELETE` (mode=delete) |
| URI | `/cat_rtc_om/query_validity_rs.php?msisdn=<msisdn>&mode=<list\|add\|update\|delete>` |
| Purpose | ตรวจสถานะ/validity ของ MSISDN ผ่าน HLR (Telnet command set: `LST LCK`, `LST CBAR`, `LST ODBDAT`, `LST RSZI`) |
| Consumer | **UNKNOWN — NEED_CLARIFICATION (CLR-036)** |
| Auth | **ไม่มีในระดับ application** (ไม่มี header/key check) |
| Headers ที่ใช้ | ไม่มี (ไม่ตรวจ `Content-Type`, ไม่ตรวจ `Accept`) |
| Request params | `msisdn` (GET **และ** POST — ค่าถูกต่อกัน), `mode` (GET) |
| Request body | JSON (POST/PUT) — `json_decode` แล้วสะท้อนกลับใน `data` |
| Response | JSON: `{ "Msisdn", "IMSI", ..., "StatusCode": "0"\|"999", "StatusMessage": "Success on <ts>" }` |
| HTTP status | **200 เสมอ** (ตัวแปร `$statusCode` ถูกคำนวณแต่ไม่ถูกใช้) |
| Error behavior | `StatusCode="999"`, `StatusMessage` มีข้อความ + timestamp |
| Content-Type | `application/json` (ตั้งผ่าน `header()`) |
| Encoding | `Json_Encode()` ของ legacy |
| Timeout | ขึ้นกับ HLR Telnet (ไม่มี explicit timeout ในไฟล์) |
| Module (new) | `credit`/`provisioning` (อ่าน HLR) — ต้องยืนยัน |
| DB deps | ไม่พบ SQL ในไฟล์ (พึ่ง `hlr.php` + `util.php`) |
| Compatibility risk | **สูง** — body มี timestamp, สถานะใน body, HLR dependency |
| Test scenarios | `T-RS-001-01..07` (ดู `03-api-contract-test-strategy.md`) |
| Status | `NEED_CLARIFICATION` |

### API-RS-002…007 — OCSI/MOTA SIM Profile (path-based JSON)

| ID | Method | URI | Response (hardcoded) |
|---|---|---|---|
| API-RS-002 | GET | `/cat_rtc_om/simota_ws.php/api/ocsimota/showByIMSI/{imsi}` | `{"iccid","imsi","msisdn","counter","channel","vendor"}` |
| API-RS-003 | GET | `/cat_rtc_om/simota_ws.php/api/ocsimota/showByICCID/{iccid}` | เหมือนกัน |
| API-RS-004 | POST | `/cat_rtc_om/simota_ws.php/api/ocsimota/simProfiles` | `{iccid,imsi,msisdn,kic,kid,kik,psk,counter,channel,vendor}` |
| API-RS-005 | PUT | `/cat_rtc_om/simota_ws.php/api/ocsimota/simProfiles/{iccid}` | `{"updated":1}` |
| API-RS-006 | DELETE | `/cat_rtc_om/simota_ws.php/api/ocsimota/simProfiles/{iccid}` | `{"deleted":1}` (**สาขานี้ไม่ถูกเข้า — ดู Q-6**) |
| API-RS-007 | POST | `/cat_rtc_om/simota_ws.php/services/ocsimota/simProfileActions/{setSimVariables\|simSwap\|changeMSISDN\|activateByICCID\|activateByIMSI}` | `{"done":1}` / `{"spn_display":"00","spn_name":"opencode"}` |

| ด้าน | ค่า |
|---|---|
| File | `simota_ws.php` (ทั้งไฟล์เป็น dispatcher เดียว) |
| Auth | ไม่มี (มีแค่ comment `//Authorization: Bearer {{token}}`) |
| Headers | ไม่ตรวจ |
| Body | `json_decode(php://input)` — แต่ **ไม่ถูกใช้** ใน response |
| Response prefix | `request_uri <uri><br>` + `param <param><br>` + `"<ชื่อ branch><br>"` **ก่อน** JSON |
| Content-Type | **ไม่ตั้ง** → PHP default `text/html` |
| Business logic | **ไม่มี** — เป็น stub ค่าคงที่ |
| Status | `NEED_CLARIFICATION` (CLR-037: เป็น mock ที่ใช้งานจริงหรือไม่) |
| Compatibility risk | **สูงมาก** — ถ้า consumer parse JSON ตรง ๆ จะล้มเหลวอยู่แล้ว; การ "แก้ให้ valid" = เปลี่ยน contract |

### API-RS-008 — `getdata.php` (generic SELECT bridge → JavaScript)

| ด้าน | ค่า |
|---|---|
| Method | GET/POST (ทั้งคู่) |
| URI | `/cat_rtc_om/getdata.php` |
| Params | `column, table, criteria, group_by, order, object_type, num_column` (**POST + GET ต่อกัน**) |
| SQL | `SELECT TOP 100 <column> FROM <table> <criteria> <group_by> <order>` |
| Response | JavaScript source: `var table = new Array(); var row = new Array('a','b'); table.push(row);` |
| object_type | `"Table"` → `var table`; อื่น ๆ → `DataArray['value']/['text']` |
| Content-Type | ไม่ตั้ง (text/html) |
| Errors | `echo 'SQL:' . $query . ' Error:' . $e;` |
| Auth | ไม่มี |
| Consumer | PHP UI (Ajax) — **และอาจมีภายนอก (UNKNOWN)** |
| Note | `TOP 100` ไม่ใช่ syntax Oracle (Q-9) |
| Status | `NEED_CLARIFICATION` |

### API-RS-009 — `execData.php` (generic DML bridge)

| ด้าน | ค่า |
|---|---|
| Params | `table, column, criteria, values, execType (INSERT\|UPDATE\|DELETE), last_id` |
| Response | INSERT + `last_id` → echo ค่า id (plain text); อื่น ๆ → ไม่มี body (หรือ error string) |
| DML | `INSERT INTO <table> ( <column> ) VALUES ( <values> )` / `UPDATE … SET … WHERE <criteria>` / `DELETE … WHERE <criteria>` |
| Note | `SELECT @@IDENTITY` (Q-10) |
| Status | `NEED_CLARIFICATION` |

### API-RS-010 — `showDropdown.php`

| ด้าน | ค่า |
|---|---|
| Params | `column, table, criteria, order, option, data_type` |
| Response | JavaScript: `DataArray['value'] = new Array(…); DataArray['text'] = new Array(…)` |
| Special | ถ้า `option != 1` และ `data_type` ไม่ใช่ `hidden`/`text` → เติม `'-- เลือก --'` เป็นตัวเลือกแรก (ข้อความไทย) |
| Status | `NEED_CLARIFICATION` |

### API-RS-011 — `getsequence.php`

| ด้าน | ค่า |
|---|---|
| Params | `sequence_name` |
| SQL | stored procedure `GET_NEW_SEQ_VAL_P ?,?` (bind 2 params) |
| Response | JavaScript: `DataArray['value']=[...]` หรือ `var table…` |
| Note | เรียก procedure ของ DB — ต้องยืนยันว่ามีใน Oracle จริง (UNK-016) |
| Status | `NEED_CLARIFICATION` |

---

## 2. SOAP endpoints (NuSOAP, PHP)

| ID | File | Operation(s) | Transport | Auth | Upstream |
|---|---|---|---|---|---|
| API-WS-001 | `query_custinfo_ws.php` | `QueryCustomerInfo` | SOAP 1.1/1.2 (NuSOAP) | ไม่มี | เรียก `query_custinfo_ws.php` เอง / CBS |
| API-WS-002 | `query_msim_ws.php` | MSIM query | SOAP | ไม่มี | OCS/MSIM |
| API-WS-003 | `pcf_ws.php` | `AddSub`, `DelSub`, … (PCF) | SOAP | ไม่มี | PCF gateway |
| API-WS-004 | `reorder_ws.php` | reorder operations | SOAP | ไม่มี | CRM/order |
| API-WS-005 | `reorder_rtc.php` | reorder (RTC variant) | SOAP | ไม่มี | CRM/order |
| API-WS-006 | `check_change_sim_ws.php` | `CheckChangSim(PrimaryIdentity)` → `tns:DataArray` | SOAP (RPC/literal) | ไม่มี | SIM change flow |
| API-WS-007 | `query_custinfo_gws.php` | gateway (XML in via `php://input`) | SOAP/XML | ไม่มี | OCS gateway |

**Contract ที่ต้อง freeze:** WSDL (`?wsdl`), operation name, parameter name/type, namespace (`tns`), response element structure, SOAPAction, fault behavior

**ความเสี่ยง:** NuSOAP เป็น library เก่า (ไม่รองรับ SOAP 1.2 ครบ, XML entity handling) — ต้องบันทึก behavior จริงก่อน port

**Status:** ทุกตัว `NOT_TESTED` / `NEED_CLARIFICATION` (consumer)

---

## 3. SOAP endpoints (Java Axis)

| ID | Service group | จำนวน | หมายเหตุ |
|---|---|---|---|
| API-AX-001 | `BcServices*Port` (Huawei CBS BC) | 32 | `allowedMethods="*"`, ไม่มี WS-Security |
| API-AX-002 | `CallBackWebServicePort` | 1 | WOM → CRM callback |
| API-AX-003 | `HSS9860` | 1 | HLR/HSS provisioning |
| API-AX-004 | `OrderItemService` | 1 | order item handling |
| API-AX-005 | `SDPBasicServices` | 1 | SDP |
| API-AX-006 | `UvcServicesModifyVoucherLockPort` | 1 | UVC |
| API-AX-007 | `WoServicesPort` | 1 | WO services |

**Contract freeze:** WSDL (`/services/<name>?wsdl`), namespace, operation, element names (จาก Huawei XSD), SOAPAction, header handling, fault

**Auth ปัจจุบัน:** ไม่มี (SEC-015) — `SimpleAuthenticationHandler` ประกาศแต่ไม่ผูก

**Status:** `NOT_TESTED` — และ **ผูกกับ ADR-003 U-1** (จะรัน SOAP stack ไหนบน Jakarta)

---

## 4. PHP UI endpoints (internal AJAX, ~120 modules)

| ลักษณะ | ตัวอย่าง | หมายเหตุ |
|---|---|---|
| CRUD ต่อตาราง | `customer.php`, `credit.php`, `credit_search.php`, `payment.php` | ใช้ `$_POST`/`$_GET`, ไม่มี authz |
| List/Get | `*_list.php`, `*_get.php` | ส่งกลับ HTML table |
| Auth | `login.php`, `logout.php` | MD5, session |
| Report/Export | `report_*`, `process_*` | Excel/PDF |

**สถานะ:** ถือเป็น **internal UI surface** ไม่ใช่ external contract — แต่ **ห้าม assume** ว่าไม่มีภายนอกเรียก ต้องตรวจ access log (CLR-036)

---

## 5. สรุปช่องว่างที่ต้องปิด (ก่อนประกาศ COMPATIBLE)

| # | ช่องว่าง | ต้องได้จาก |
|---|---|---|
| G-1 | ผู้เรียกจริงของแต่ละ endpoint (internal/external/ทั้งคู่) | access log / API owner |
| G-2 | ใครป้องกัน endpoint ที่ไม่มี auth (firewall/WAF/IP allowlist) | Network/Security team |
| G-3 | `simota_ws.php` เป็น mock หรือ production จริง | API owner (CLR-037) |
| G-4 | bridge endpoints (`getdata`/`execData`/`showDropdown`/`getsequence`) ยังใช้งานจริงหรือเป็น dead code | access log (CLR-036) |
| G-5 | `TOP 100`/`@@IDENTITY` ทำงานบน Oracle ได้หรือ path นี้ถูกปิดไปแล้ว | DBA + access log |
| G-6 | stored procedure `GET_NEW_SEQ_VAL_P` มีอยู่จริงหรือไม่ | DBA (UNK-016) |
| G-7 | timeout ที่ consumer พึ่งพา | consumer confirmation |
| G-8 | ตัวอย่าง request/response จริง (sanitize แล้ว) | API owner / log capture |
