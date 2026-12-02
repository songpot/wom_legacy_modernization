# API Deployment & Routing Inventory

| | |
|---|---|
| **Status** | `EVIDENCE_BASED — RUNTIME GAPS OPEN` |
| **Scope** | REST, SOAP (NuSOAP + Axis), JWS, bridge endpoints, context paths |
| **Method** | static inspection (`legacy/`) + config files; **ไม่มีการเรียก endpoint จริง** |
| **วันที่** | 2026-12-02 |

> เอกสารนี้แยก **Source Endpoint** (มีในโค้ด) ออกจาก **Runtime Endpoint** (ถูก expose จริงหลัง web server/reverse proxy)
> ❗ ความต่างระหว่างสองชุดนี้คือช่องว่างที่ต้องปิดด้วย access log / network team — **ห้ามถือว่าเท่ากัน**

---

## 1. Runtime topology ที่ยืนยันได้จาก source

| องค์ประกอบ | หลักฐาน | ค่า |
|---|---|---|
| PHP web root | path ของไฟล์ | `/cat_rtc_om/` (อ้างในตัว code: `http://10.100.74.21/cat_rtc_om/adjustment_sms.php`) |
| Java context path | `web.xml` + `PROV.properties` (`http://127.0.0.1:8000/cat_wom/services/...`) | `/cat_wom` |
| Java SOAP servlet | `web.xml`: `<url-pattern>/services/*</url-pattern>` | `/cat_wom/services/*` |
| Java JWS | `web.xml`: `<url-pattern>*.jws</url-pattern>` | `/cat_wom/*.jws` |
| Axis admin | `/servlet/AdminServlet` (load-on-startup 100) | ⚠️ ต้องปิดในระบบใหม่ |
| SOAPMonitor | `/SOAPMonitor` + port **5001** | ⚠️ เปิด debug port — security finding |
| Session timeout (Java) | `web.xml`: `<session-timeout>10</session-timeout>` | 10 นาที |
| DB endpoint | `DB.properties`: `jdbc:oracle:thin:@10.100.74.71:1521/rtcdev.cattelecom.com` | dev host — **production ต้องยืนยัน** |
| Reverse proxy / VIP | **ไม่มีหลักฐานใน repo** | ❓ CLR-044 |

---

## 2. Source Endpoint Inventory — REST / HTTP (PHP)

| ID | Path (source) | Method | Content-Type (response) | Auth | Routing dependency | Consumer |
|---|---|---|---|---|---|---|
| API-RS-001 | `/cat_rtc_om/query_validity_rs.php?msisdn=&mode=` | GET, POST, PUT, DELETE (ตาม `mode`) | `application/json` | none | PHP handler | UNKNOWN (CLR-036) |
| API-RS-002 | `/cat_rtc_om/simota_ws.php/api/ocsimota/showByIMSI/{imsi}` | GET | **ไม่ตั้ง** (`text/html`) | none (comment เท่านั้น) | path dispatch ในไฟล์เดียว | UNKNOWN |
| API-RS-003 | `.../showByICCID/{iccid}` | GET | ไม่ตั้ง | none | path dispatch | UNKNOWN |
| API-RS-004 | `.../simProfiles` | POST | ไม่ตั้ง | none | path dispatch | UNKNOWN |
| API-RS-005 | `.../simProfiles/{iccid}` | PUT | ไม่ตั้ง | none | path dispatch | UNKNOWN |
| API-RS-006 | `.../simProfiles/{iccid}` | DELETE | ไม่ตั้ง | none | path dispatch (⚠️ branch ไม่ถูกเข้า) | UNKNOWN |
| API-RS-007 | `.../services/ocsimota/simProfileActions/{action}` | POST | ไม่ตั้ง | none | path dispatch | UNKNOWN |
| API-RS-008 | `/cat_rtc_om/getdata.php` | GET+POST | ไม่ตั้ง (JS source) | none | PHP handler | PHP UI + UNKNOWN |
| API-RS-009 | `/cat_rtc_om/execData.php` | POST (+GET) | ไม่ตั้ง (plain text) | none | PHP handler | PHP UI + UNKNOWN |
| API-RS-010 | `/cat_rtc_om/showDropdown.php` | GET+POST | ไม่ตั้ง (JS source) | none | PHP handler | PHP UI |
| API-RS-011 | `/cat_rtc_om/getsequence.php` | GET+POST | ไม่ตั้ง (JS source) | none | PHP handler | PHP UI |
| API-RS-012 | `/cat_rtc_om/query_msim_rs.php` | GET/POST | UNKNOWN | none | PHP handler | UNKNOWN |
| API-RS-013 | `/cat_rtc_om/adjustment_sms.php?msisdn=&type=&…` | GET | `text/html` (มี echo) | **none** | PHP handler | **Java (จาก config)** + UNKNOWN |

> 🔎 **API-RS-013 มีหลักฐานผู้เรียกจริง**: Java อ้าง URL นี้ในโค้ด (`http://10.100.74.21/cat_rtc_om/adjustment_sms.php`, `http://127.0.0.1/cat_rtc_om/adjustment_sms.php`) — เป็น **internal consumer ที่ยืนยันได้** (ไม่ใช่ UNKNOWN)

---

## 3. Source Endpoint Inventory — SOAP (PHP / NuSOAP)

| ID | Path | Operation(s) | SOAP style | Auth | Upstream dependency |
|---|---|---|---|---|---|
| API-WS-001 | `/cat_rtc_om/query_custinfo_ws.php` | `QueryCustomerInfo` | RPC/literal (`tns`) | none | DB (`CUSTOMER`) |
| API-WS-002 | `/cat_rtc_om/query_msim_ws.php` | MSIM query | SOAP | none | DB / OCS |
| API-WS-003 | `/cat_rtc_om/pcf_ws.php` | `AddSub`, `DelSub`, … | SOAP | none | PCF (`10.99.11.68:8080`) |
| API-WS-004 | `/cat_rtc_om/reorder_ws.php` | reorder ops | SOAP | none | order flow |
| API-WS-005 | `/cat_rtc_om/reorder_rtc.php` | reorder (RTC) | SOAP | none | order flow |
| API-WS-006 | `/cat_rtc_om/check_change_sim_ws.php` | `CheckChangSim(PrimaryIdentity)` → `tns:DataArray` | RPC/literal | none | DB |
| API-WS-007 | `/cat_rtc_om/query_custinfo_gws.php` | gateway (XML via `php://input`) | SOAP/XML | none | OCS gateway |
| API-WS-008 | `/cat_rtc_om/query_validity_ws.php` | validity (SOAP variant) | SOAP | none | HLR Telnet |
| API-WS-009 | `/cat_rtc_om/ims_ws.php` | IMS proxy | SOAP | none | `IMS_DataSource` |
| API-WS-010 | `/cat_rtc_om/ocs_ws.php` | OCS | SOAP | none | Comverse/OCS |
| API-WS-011 | `/cat_rtc_om/ocs_converter.php` | **transparent SOAP proxy** (รับ XML → curl ต่อ → คืน raw) | pass-through | none | `BcServices` (10.100.72.37:8080 / 10.100.67.80:8080) |

**Contract freeze ต่อ SOAP:** WSDL (`?wsdl`), operation name, parameter name/type, `tns` namespace, element order, SOAPAction, fault structure, encoding

---

## 4. Source Endpoint Inventory — SOAP (Java / Axis)

จาก `WEB-INF/server-config.wsdd` — **44 `<service>`** (43 `java:RPC` + 1 `java:MSG`) และ `allowedMethods="*"` ในทุก service

| กลุ่ม | Service | จำนวน | Auth | หมายเหตุ |
|---|---|---|---|---|
| CBS inbound (`BcServices*Port`) | `CreateSubscriber`, `ChangeSubStatus`, `SubDeactivation`, `ChangeSubOffering`, `ChangeSubIdentity`, `ChangeSubPaymentMode`, `ChangeCreditLimit`, `ChangeSubOwnership`, `Recharge`, `BalancetoValid`, `TransferBalance`, `ChangeSubInfo`, `ChangeCustInfo`, `Adjustment`, `ChangeSubValidity`, `ChangeOfferingProperty`, `CreateGroup`, `GroupDeactivation`, `AddGroupMember`, `DelGroupMember`, `ChangeGroupOffering`, `ChangeRscRelation`, `FeeDeduction`, `RechargeRollBack`, `SubActivation`, `ChangePayRelation`, `ChangeGroupMemberOffering`, `ChangeGroupStatus`, `CreateCustomer`, `CreateAccount`, `BcServicesPort` (generic) | 32 | **none** | `SimpleAuthenticationHandler` ประกาศแต่ไม่ผูก |
| Provisioning | `HSS9860`, `SDPBasicServices`, `WoServicesPort`, `OrderItemService`, `UvcServicesModifyVoucherLockPort` | 5 | none | downstream vendor |
| Callback | `CallBackWebServicePort` | 1 | none | CRM callback |
| **Axis demo/admin** | `AdminService` (java:MSG), `Version`, `MyService`, `command_wrapped`, `command_document`, `command_rpc`, `urn:xmltoday-delayed-quotes` | 7 | none | ⚠️ **ไม่ใช่ business service** — ต้องไม่พอร์ต |

> ❗ "44 service" ในเอกสารเดิมนับรวม 7 ตัวที่เป็น demo/admin → **business service จริง = 37**

---

## 5. JWS endpoints

| ID | Path | Class | สถานะ |
|---|---|---|---|
| API-JWS-001 | `/cat_wom/My.jws` | Axis sample | Dead candidate |
| API-JWS-002 | `/cat_wom/EchoHeaders.jws` | Axis sample | Dead candidate |
| API-JWS-003 | `/cat_wom/SAM.jws` | Axis sample | Dead candidate |
| API-JWS-004 | `/cat_wom/StockQuoteService.jws` | Axis sample | Dead candidate |

> ⚠️ `web.xml` เปิด `*.jws` ไว้ → **runtime อาจยังตอบได้** แม้ไม่มี consumer (ต้องปิดใน ingress ใหม่) — ยืนยันด้วย access log

---

## 6. Runtime vs Source — ช่องว่างที่ต้องปิด

| # | ช่องว่าง | ทำไมสำคัญ | ต้องได้จาก |
|---|---|---|---|
| RT-1 | Context path จริง (prod อาจมี `/wom`/VIP/port ต่างจาก 8000) | ถ้า path ต่าง compat layer จะรับ traffic ไม่ถึง | Network + Ops (CLR-044) |
| RT-2 | Reverse proxy / WAF / API gateway ที่มีอยู่ | อาจมี auth/allowlist ที่ source ไม่เห็น | Network + Security (CLR-034/041) |
| RT-3 | Port ที่ expose จริง (80/443/8080/8000/5001?) | `SOAPMonitorPort=5001` ต้องปิด | Firewall config |
| RT-4 | TLS termination point + certificate owner | กำหนดว่า new ingress ต้องใช้ cert ใด | Security (CLR-041) |
| RT-5 | HTTP method ที่ถูก allow จริง (`PUT`/`DELETE` ถึง PHP หรือไม่) | `simota_ws` PUT/DELETE branch อาจไม่เคยถูกใช้ | access log |
| RT-6 | Path rewrite (`/api/ocsimota/*` → `simota_ws.php`) | consumer อาจใช้ path ที่ source ไม่มี | proxy config |
| RT-7 | Timeout ที่ proxy ตั้ง (idle/read) | consumer อาจพึ่ง timeout เดิม | proxy config |
| RT-8 | Response header ที่ proxy เติม/ตัด | contract อาจรวม header เหล่านี้ | capture จริง |
| RT-9 | HTTP/1.1 vs HTTP/2 | SOAP consumer เก่าอาจไม่รองรับ h2 | proxy config |
| RT-10 | Rate limit / IP allowlist ที่มีอยู่ | ต้อง replicate ก่อน cutover | Network |

---

## 7. Routing Rules ที่ต้องคงไว้ (สำหรับ compatibility layer)

| กติกา | รายละเอียด |
|---|---|
| Path เดิมทุกตัวยังตอบได้ | รวม path ที่ดูเหมือน demo (`.jws`) จนกว่าจะยืนยัน |
| Method ไม่ถูกจำกัดเพิ่ม | legacy ไม่ได้ตรวจ method หลายที่ — การเพิ่ม 405 = breaking |
| Content-Type ห้าม "แก้" | `simota_ws.php` ไม่ตั้ง header → ต้องคง `text/html` |
| Status code ห้าม normalize | `query_validity_rs.php` คืน 200 เสมอ |
| Body ห้าม reformat | bridge endpoints คืน JavaScript source ไม่ใช่ JSON |
| Auth ห้ามเพิ่มให้ legacy consumer | OIDC เฉพาะ `/app/*` |
| Redirect ห้ามใช้กับ API | 301/302 บน API = เปลี่ยน contract (ต่างจาก UI) |

---

## 8. สิ่งที่ต้องขอจากทีมอื่น (เป็นทางการ)

| ทีม | ข้อมูล | ใช้ทำอะไร | CLR |
|---|---|---|---|
| Network | flow diagram: consumer → VIP → server, port, protocol, TLS | ออกแบบ ingress + firewall | CLR-044 |
| Network/Security | firewall rule set, IP allowlist, WAF policy | ยืนยัน control ที่มีจริง | CLR-034/041 |
| API Owner | consumer list + owner + contact | change governance | CLR-045 |
| Ops | access log (sanitized) 30–90 วัน | ยืนยัน runtime endpoint + traffic | CLR-036 |
| Infra | reverse proxy config (nginx/apache) | ยืนยัน path rewrite/timeout | CLR-044 |
| DBA | grants/service accounts ที่เรียก DB | ยืนยันว่าใครเข้าถึง | CLR-014 |

> ❗ **ห้ามสรุปว่า "ไม่มี firewall/WAF"** เพราะไม่พบใน source — source ไม่ใช่ที่เก็บ control เหล่านั้น (B1)

---

## 9. อ้างอิง

- `api/01-legacy-api-contract-inventory.md` — contract ต่อ endpoint (request/response)
- `api/02-api-compatibility-strategy.md` — วิธี implement compat layer
- `api/03-api-contract-test-strategy.md` — test
- `security/external-api-security-boundary.md` — security controls รอบ endpoint เหล่านี้
- `api/api-consumer-impact-and-change-governance.md` — change process

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | แยก source endpoint ออกจาก runtime endpoint และกำหนด routing |
| **Scope** | 65 endpoint ที่พบ (PHP REST/bridge/SOAP, Java Axis, JSP) |
| **Evidence / Source** | route tables ใน source + `server-config.wsdd` + context path |
| **Decision / Recommendation** | ยึด runtime path เดิม; ห้ามเปลี่ยน path/context โดยไม่มี approval (C3/C4) |
| **Open Questions** | CLR-036 (traffic จริง), CLR-038 (WAF path) |
| **Risks** | runtime path ต่างจาก source (rewrite) ทำให้ contract test ผิดเป้า |
| **Acceptance Criteria** | ทุก endpoint มี source path, runtime path, owner, สถานะยืนยัน |
| **Related Documents** | `01-legacy-api-contract-inventory.md`, `02-api-compatibility-strategy.md`, ADR-015 |
