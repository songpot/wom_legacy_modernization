# 03.1 — Requirement Traceability Matrix

> สถานะ: **DRAFT** · ทุก requirement ต้องผ่าน review ของ Business Owner
> `NC` = NEED_CLARIFICATION (ห้าม implement จนได้คำตอบ)

## คอลัมน์

| คอลัมน์ | ความหมาย |
|---|---|
| REQ | รหัส requirement |
| Legacy File / Function | หลักฐานต้นทาง |
| DB | ตาราง/object ที่เกี่ยวข้อง |
| Process | business process |
| New API | endpoint ที่เสนอ (ดู `08-modernization-blueprint`/OpenAPI) |
| New UI | หน้าจอ Next.js |
| Test | test case ที่จะพิสูจน์ |
| Status | CONFIRMED / NC |

---

## A. Identity & Access

| REQ | Legacy File / Function | DB | Process | New API | New UI | Test | Status |
|---|---|---|---|---|---|---|---|
| REQ-IAM-001 ผู้ใช้เข้าสู่ระบบด้วย username/password และได้ profile | `login.php` (`loginfail`, MD5 compare) | `ATLANTA_OPERATOR`, `ATLANTA_PROFILE` | PF-01 | `POST /api/v1/auth/login` | `/login` | `IAM-LOGIN-001` (happy), `-002` (bad pw), `-003` (status≠1) | CONFIRMED |
| REQ-IAM-002 บันทึกเวลาที่ผู้ใช้เข้าระบบล่าสุด | `login.php` (`UPDATE GENERAL_2`) | `ATLANTA_OPERATOR.GENERAL_2` | PF-01 | `POST /api/v1/auth/login` (side effect) | — | `IAM-LOGIN-004` | CONFIRMED |
| REQ-IAM-003 ผู้ใช้เห็นเมนูตาม profile | `menu.php`, `profile_menu.php` | `MENU`, `PROFILE_MENU` | — | `GET /api/v1/me/menus` | sidebar | `IAM-MENU-001` | CONFIRMED |
| REQ-IAM-004 สิทธิ์ถูกบังคับใช้ที่ API (ไม่ใช่แค่ซ่อนเมนู) | **ไม่มีใน legacy** (SEC-002) | — | — | ทุก endpoint + `@PreAuthorize` | — | `IAM-AUTHZ-001..010` (403 matrix) | **NEW (security)** |
| REQ-IAM-005 รองรับ superuser | `ATLANTA_OPERATOR.SUPERUSER_IND_CODE` | — | — | role `SUPERUSER` | — | `IAM-AUTHZ-011` | **NC (CLR-013)** — นิยามสิทธิ์ superuser ไม่ปรากฏ |

## B. Credit Management

| REQ | Legacy File / Function | DB | Process | New API | New UI | Test | Status |
|---|---|---|---|---|---|---|---|
| REQ-CR-001 ค้นหาลูกค้าตาม customer type + product + service type | `credit_search.php`, `credit_search_list.php` | `CREDIT_SEARCH`, `CUSTOMER` | PF-05 | `GET /api/v1/customers?customerTypeId&productId&serviceTypeId` | `/credit/search` | `CR-SEARCH-001..005` | CONFIRMED |
| REQ-CR-002 แสดงวงเงิน auto/fix/temp + ช่วงมีผล | `credit.php`, `customer.php`, `CUSTOMER` | `CUSTOMER` | PF-05 | `GET /api/v1/customers/{id}/credit-limits` | `/credit/{id}` | `CR-GET-001` | CONFIRMED |
| REQ-CR-003 บันทึกการแก้ไขวงเงิน | `credit.php::updateRecord` → `execData.php` | `CUSTOMER`, `CREDIT_HISTORY` | PF-05 | `PUT /api/v1/customers/{id}/credit-limits` | `/credit/{id}/edit` | `CR-UPD-001..006` | **NC (CLR-001..005)** — สูตร/ลำดับความสำคัญ/หน่วยยังไม่ยืนยัน |
| REQ-CR-004 เก็บประวัติการเปลี่ยนวงเงิน | `CREDIT_HISTORY` (schema) แต่ไม่พบ writer ที่ยืนยันได้ | `CREDIT_HISTORY` | PF-05 | (side effect ของ CR-003) | history tab | `CR-HIST-001` | **NC** — การเขียน history ไม่ยืนยันใน source |
| REQ-CR-005 validation ฝั่ง server | **ไม่มีใน legacy** (client-side only) | — | — | Bean Validation + domain rules | inline error | `CR-VAL-001..012` | **NEW (security)** |

## C. Customer & Reference

| REQ | Legacy File / Function | DB | Process | New API | New UI | Test | Status |
|---|---|---|---|---|---|---|---|
| REQ-CU-001 ดูรายการ/รายละเอียดลูกค้า | `customer*.php` | `CUSTOMER` | — | `GET /api/v1/customers/{id}` | `/customers` | `CU-GET-001` | CONFIRMED |
| REQ-CU-002 จัดการ reference code/type | `bf_reference_*` | `REFERENCE_CODE/TYPE` | — | `/api/v1/reference-codes` | `/settings/reference` | `CU-REF-001` | CONFIRMED |
| REQ-CU-003 ความหมายของ GENERAL_*/COL_* | ไม่ปรากฏ | หลายตาราง | — | — | — | — | **NC (CLR-010)** |

## D. Payment

| REQ | Legacy File / Function | DB | Process | New API | New UI | Test | Status |
|---|---|---|---|---|---|---|---|
| REQ-PY-001 บันทึกการชำระเงิน | `payment.php`, `payment_get.php` | `PAYMENT`, `PAYMENT_BATCH`, `PAYMENT_TYPE` | — | `POST /api/v1/payments` | `/payments/new` | `PY-ADD-001` | **NC (CLR-009)** — status/reject code ไม่ยืนยัน |
| REQ-PY-002 ค้นหาการชำระเงิน | `payment_list.php` | `PAYMENT` | — | `GET /api/v1/payments` | `/payments` | `PY-SEARCH-001` | CONFIRMED |

## E. Event & Monitoring

| REQ | Legacy File / Function | DB | Process | New API | New UI | Test | Status |
|---|---|---|---|---|---|---|---|
| REQ-EV-001 รับ event จากภายนอกและเข้าคิว | `InsertEvent.java`, SOAP services | `NORMALISED_EVENT` | PF-03 | `POST /api/v1/events` (internal) | — | `EV-IN-001..004` | CONFIRMED |
| REQ-EV-002 ประมวลผล event แบบ async | `FlowUtil.process`, `AsynchronousFlow` | `NORMALISED_EVENT` | PF-03 | worker (ไม่ใช่ API) | — | `EV-PROC-001..010` | CONFIRMED (โครง) / NC ความหมาย type |
| REQ-EV-003 dashboard/summary event | `normalised_event_dashboard*` | `NORMALISED_EVENT`, view `normalised_event_v` | — | `GET /api/v1/events/summary` | `/monitoring` | `EV-DASH-001` | **NC (UNK-016)** — view DDL ไม่มี |
| REQ-EV-004 ค้นหา event ด้วยเงื่อนไข | `normalised_event_grep*` | `NORMALISED_EVENT` | — | `GET /api/v1/events?q=` | `/monitoring/events` | `EV-SEARCH-001..006` | CONFIRMED |

## F. Attachment

| REQ | Legacy File / Function | DB | Process | New API | New UI | Test | Status |
|---|---|---|---|---|---|---|---|
| REQ-AT-001 อัปโหลดไฟล์และผูกกับ reference | `attached_upload.php`, `attachhistory_add.php` | `ATTACH_HISTORY` | PF-04 | `POST /api/v1/attachments` | component | `AT-UP-001..008` | CONFIRMED |
| REQ-AT-002 ดาวน์โหลดเฉพาะผู้มีสิทธิ์ | **ไม่มีใน legacy** (SEC-017) | `ATTACH_HISTORY` | — | `GET /api/v1/attachments/{id}` (authz) | link | `AT-DL-001..003` | **NEW (security)** |

## G. Integration

| REQ | Legacy File / Function | DB | Process | New API | New UI | Test | Status |
|---|---|---|---|---|---|---|---|
| REQ-IN-001 เรียก CBS (AR/BC) | `WoUtil`, Huawei stubs | `NORMALISED_EVENT` | PF-03 | adapter | — | `IN-CBS-001..020` (contract test) | CONFIRMED |
| REQ-IN-002 สั่ง HLR ด้วย command sequence | `HSS9860.OCS_TO_HLR_CMDS` | `HLR_VALIDITY` | BL-04 | adapter + saga | — | `IN-HLR-001..015` | **NC (CLR-007)** — success code ไม่ยืนยัน |
| REQ-IN-003 แจ้ง CRM/iSAg/SMS | `NotifyUtil`, `SendSMS` | `NORMALISED_EVENT` | PF-03 | adapter + outbox | — | `IN-NOT-001..008` | CONFIRMED |
| REQ-IN-004 ตั้งค่า integration ผ่าน UI (versioned/approved) | **ไม่มีใน legacy** (ไฟล์ properties) | ตารางใหม่ (08) | — | `/api/v1/integration-configs` | `/settings/integrations` | `IN-CFG-001..012` | **NEW (ADR-008)** |

## H. Non-functional

| REQ | ที่มา | Test | Status |
|---|---|---|---|
| REQ-NF-001 ไม่มี SQL ที่ประกอบจาก input ผู้ใช้ | SEC-001/004 | SAST gate + `SQL-BRIDGE-001` | NEW |
| REQ-NF-002 audit ทุก mutation (ผู้ทำ/ก่อน/หลัง) | TD-11 | `AUDIT-001..005` | NEW |
| REQ-NF-003 ไม่มี secret ใน repo | SEC-005/006/007 | gitleaks gate | NEW |
| REQ-NF-004 POC ทำงานได้โดยไม่เชื่อมต่อ Oracle legacy | ADR-004 | CI job `poc-isolation-check` | NEW |
| REQ-NF-005 Oracle compatibility suite ผ่านก่อน cutover | ADR-004 | `OCI-COMPAT-*` | NEW |
| REQ-NF-006 API และ Worker scale แยกกัน | ADR-002 | load test `PERF-001..006` | NEW |

---

## Coverage summary

| Module | Requirements | CONFIRMED | NC | NEW |
|---|---|---|---|---|
| IAM | 5 | 3 | 1 | 1 |
| Credit | 5 | 2 | 2 | 1 |
| Customer | 3 | 2 | 1 | 0 |
| Payment | 2 | 1 | 1 | 0 |
| Event | 4 | 3 | 1 | 0 |
| Attachment | 2 | 1 | 0 | 1 |
| Integration | 4 | 2 | 1 | 1 |
| NFR | 6 | 0 | 0 | 6 |
| **รวม** | **31** | **14** | **7** | **10** |

> 7 requirements ติด `NEED_CLARIFICATION` → **ห้ามเริ่ม implement** จนได้คำตอบ (ดู `02-unknowns-and-clarifications.md`)
