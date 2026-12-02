# API Consumer Inventory Template

| | |
|---|---|
| **Purpose** | Template + register สำหรับเก็บข้อมูล consumer จริงของทุก legacy endpoint |
| **Scope** | External REST, PHP SOAP (NuSOAP), Java Axis SOAP, JWS, bridge endpoints, outbound targets |
| **Evidence / Source** | `api/01-legacy-api-contract-inventory.md`, `api/api-deployment-routing-inventory.md`, `legacy/java/cat_wom/WEB-INF/server-config.wsdd`, `legacy/java/cat_wom/*.properties` |
| **Decision / Recommendation** | ให้ใช้ template นี้เก็บข้อมูล consumer **ก่อน** เริ่ม compat layer หรือ retire endpoint ใด ๆ |
| **Status** | `TEMPLATE_ACTIVE — register ยังว่างเป็นส่วนใหญ่ (รอ access log / API Owner)` |
| **วันที่** | 2026-12-02 |
| **Related** | `api/01-legacy-api-contract-inventory.md`, `api/api-deployment-routing-inventory.md`, `api/api-consumer-impact-and-change-governance.md`, `api/api-contract-regression-plan.md`, `security/external-api-security-boundary.md`, `need-clarification.md` (CLR-036/045) |

> ❗ **กติกาเหล็ก:** "ไม่พบ consumer ใน source" **ไม่ใช่** หลักฐานว่าไม่มี consumer (ดู CLR-036)
> การ retire/เปลี่ยน behavior ใด ๆ ต้องมีหลักฐานจาก §4 (access log) หรือลายเซ็นจาก API Owner — **ห้ามอนุมานจากชื่อไฟล์**

---

## 1. ทำไมต้องมีเอกสารนี้

| ปัญหาที่พบใน Phase 3 | ผลถ้าไม่มี consumer register |
|---|---|
| 65 endpoint แต่ยืนยัน consumer ได้เพียง 3 ราย | compat layer ออกแบบผิดลำดับความสำคัญ |
| Bridge endpoint (`execData`, `getdata`) ไม่มี auth และ legacy UI พึ่งพา | ปิดเร็ว → UI 110+ ไฟล์หยุดทำงาน |
| 8 integration เป็น financial/irreversible | retry policy ผิด → เสียเงิน/SMS ซ้ำ |
| Consumer อาจ POST เข้า `.php` โดยตรง (ไม่ผ่าน UI) | เปลี่ยน field name = breaking ที่มองไม่เห็น |

---

## 2. Consumer Record Template (คัดลอกต่อ 1 consumer)

```markdown
### CON-<ID> — <ชื่อระบบ/ทีม>

| Field | Value | Evidence | Status |
|---|---|---|---|
| Consumer ID | CON-001 | — | — |
| ชื่อระบบ / ทีม | | | |
| ประเภท | internal / partner / vendor / unknown | | VERIFIED / UNVERIFIED |
| ทิศทาง | inbound (เรียก WOM) / outbound (WOM เรียก) / both | | |
| Endpoint ที่ใช้ | API-xx-xxx (อ้าง ID จาก api/01) | | |
| Protocol | REST / SOAP 1.1 / SOAP 1.2 / JWS / HTTP form | | |
| Source IP / CIDR | | firewall rule / log | |
| Destination (VIP/host:port) | | network diagram | |
| TLS | version, client cert (mTLS?) | | |
| Authentication ที่ใช้ | none / API key / mTLS / Basic / อื่น | | |
| Authorization scope | operation ที่อนุญาต | | |
| Traffic (req/วัน, peak/s) | | access log | |
| Payload size (avg/p95) | | log | |
| Timeout ที่ consumer ตั้งไว้ | | consumer confirmation | |
| Retry ที่ consumer ทำ | จำนวน, ช่วงเวลา | consumer confirmation | |
| Idempotency ที่ consumer ส่ง | header/field ใด | payload sample | |
| พึ่งพา quirk อะไร | HTTP 200 เสมอ / debug prefix / timestamp / field order | fixture | **สำคัญที่สุด** |
| Error handling ที่ consumer ทำ | อ่าน `StatusCode` ใน body? HTTP status? | consumer code review | |
| Batch window | เวลาที่เรียก | log | |
| Owner (ชื่อ+ช่องทาง) | | | |
| Escalation contact | | | |
| สัญญา/SLA ที่มี | | | |
| หมายเหตุความเสี่ยง | | | |
```

---

## 3. Register (สถานะปัจจุบัน — ประชากรที่ต้องกรอก)

### 3.1 Consumer ที่ **ยืนยันได้จาก source/config** (มีหลักฐานใน repo)

| CON | ระบบ | Endpoint / Integration | หลักฐาน | สถานะ |
|---|---|---|---|---|
| CON-001 | Huawei CBS (OCS) | 32 × `BcServices*Port` (inbound SOAP) | `server-config.wsdd` + `OCS.properties` (`BcDataSource`) | `PARTIAL` — รู้ว่ามี แต่ไม่มี traffic/IP |
| CON-002 | CRM | `CallBackWebServicePort` (outbound จาก WOM) | `WOM.properties`: `AsynchronousResponseURL=http://10.36.1.48:8080/CallBackWebService/...` | `PARTIAL` |
| CON-003 | CRM / WO-RTC | `WoServicesPort`, `woChangeOffering`, `rwo_firstactivate`, `reliability_ngm` | `WOM.properties`, `WOM.server.properties` | `PARTIAL` |
| CON-004 | Java `cat_wom` (internal) | `adjustment_sms.php` (HTTP GET) | URL ฝังใน Java source (`10.100.74.21`, `127.0.0.1`) | `VERIFIED` (internal) |
| CON-005 | Java `cat_wom` (internal) | `event_dummy.php` | `WOM.properties`: `WO-RTCchangeSubOfferingNotifyURL` | `PARTIAL` (อาจเป็น dev-only) |
| CON-006 | iSAg | `iSAgNotifyURL` (`/ocs/event.php`) | `WOM*.properties` | `PARTIAL` |
| CON-007 | PHP UI (internal) | `getdata.php`, `execData.php`, `showDropdown.php`, `getsequence.php` | decoded `credit.php`/`customer.php` | `VERIFIED` (internal) |

### 3.2 Consumer ที่ **ยังไม่รู้** (ต้องได้จาก access log / API Owner)

| Endpoint group | จำนวน endpoint | สถานะ |
|---|---|---|
| REST: `query_validity_rs.php` | 1 | `UNKNOWN` |
| REST: `simota_ws.php` (6 paths) | 6 | `UNKNOWN` (CLR-037) |
| REST: `query_msim_rs.php` | 1 | `UNKNOWN` |
| SOAP PHP: `query_custinfo_ws`, `query_msim_ws`, `pcf_ws`, `reorder_ws`, `reorder_rtc`, `check_change_sim_ws`, `query_custinfo_gws`, `query_validity_ws`, `ims_ws`, `ocs_ws`, `ocs_converter` | 11 | `UNKNOWN` |
| Java Axis: 37 business services | 37 | `PARTIAL` (รู้แค่ CBS/CRM) |
| JWS: 4 | 4 | `UNKNOWN` (คาดว่า dead) |
| Outbound targets (HLR, SCG, IMS, PCF, SMS, Comverse, UVC) | 7 | `PARTIAL` (WOM เป็น consumer) |

**สรุป:** 65 endpoint → ยืนยัน consumer ได้ **7 ราย (บางส่วน)** / ยังไม่รู้ **~58**

---

## 4. วิธีเก็บข้อมูล (ทำได้โดยไม่แตะ production)

| ลำดับ | แหล่งข้อมูล | ได้อะไร | ต้องการอนุมัติ |
|---|---|---|---|
| 1 | **Access log / proxy log** (30–90 วัน, sanitized) | source IP, path, method, status, payload size, user-agent | Ops |
| 2 | Firewall rule export | source CIDR → destination VIP:port | Network |
| 3 | Reverse proxy config | path rewrite, timeout, header ที่เติม | Infra |
| 4 | SOAP server log (Axis) | operation ที่ถูกเรียกจริง | Ops |
| 5 | DB audit (`execData` caller) | ใครเขียนผ่าน bridge | DBA |
| 6 | สอบถาม API Owner / account manager | consumer ที่รู้จัก, สัญญา | PMO |
| 7 | Consumer ยืนยันเอง (workshop) | timeout/retry/quirk ที่พึ่งพา | API Owner |

> ❗ **ห้าม:** เปิด production endpoint เพื่อทดสอบ, ขอ production credential, หรือ sniff traffic ที่มี PII โดยไม่มีการอนุมัติและ masking

---

## 5. Acceptance Criteria ของ Register

| # | เกณฑ์ | ใช้ทำอะไร |
|---|---|---|
| AC-1 | ทุก endpoint ที่จะแตะ มี consumer อย่างน้อย 1 รายที่ระบุชื่อได้ **หรือ** มีหลักฐาน traffic = 0 | เริ่ม compat layer / retire |
| AC-2 | ทุก consumer มี owner + ช่องทางติดต่อ | change notice |
| AC-3 | ทุก consumer ที่พึ่งพา quirk ถูกบันทึกในช่อง "พึ่งพา quirk อะไร" | ออกแบบ mapper |
| AC-4 | Traffic profile (req/วัน, peak/s, payload p95) ครบ | sizing + rate limit |
| AC-5 | Timeout/retry ของ consumer ครบ | ห้ามตั้ง timeout สั้นกว่า |
| AC-6 | Register ถูก review โดย API Owner | governance |

---

## 6. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| CLR-036 | รายชื่อ consumer จริง + traffic profile | API Owner + Ops | **OPEN (BLOCKING)** |
| CLR-037 | `simota_ws.php` เป็น mock ที่ใช้งานจริงหรือไม่ | API Owner | OPEN |
| CLR-045 | approval workflow + named approver + notice period | API Owner + Consumer | PARTIALLY ANSWERED |
| CLR-052 | ช่องทางสื่อสาร/ระบบ ticket | PMO | OPEN |
| CLR-060 | มี consumer ที่ POST เข้า `.php` UI โดยตรงหรือไม่ (ไม่ผ่าน browser) | Ops + API Owner | OPEN (ใหม่) |

---

## 7. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| มี consumer ที่ไม่มีใครรู้ (shadow integration) | **High** | access log + firewall rule + DB audit |
| Consumer พึ่ง quirk ที่ไม่ได้บันทึก | **High** | golden master + ถามตรง |
| Register ไม่Updated หลัง migrate | Medium | review ทุก sprint |
| ใช้ register เป็นเหตุผลปิด endpoint โดยไม่มีหลักฐาน | High | AC-1 บังคับหลักฐาน |

---

## 8. Related Documents

- `api/01-legacy-api-contract-inventory.md` — contract ต่อ endpoint
- `api/api-deployment-routing-inventory.md` — path/context/port
- `api/api-contract-regression-plan.md` — แผนทดสอบต่อ consumer
- `api/api-consumer-impact-and-change-governance.md` — change class + approval
- `security/network-flow-and-security-requirements.md` — network flow ที่ต้องเก็บคู่กัน
