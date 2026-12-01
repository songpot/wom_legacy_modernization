# 05.1 — System Overview

## 1. ระบบนี้ทำอะไร (CONFIRMED)

เป็นระบบ **Order Management + Provisioning** ของผู้ให้บริการโทรศัพท์เคลื่อนที่ ประกอบด้วยสองแอปที่ใช้ DB เดียวกัน:

| แอป | ชื่อ | ผู้ใช้ | หน้าที่ |
|---|---|---|---|
| Java | `cat_wom` — **Work Order Management (WOM)** | system-to-system | รับ/ประมวลผล work order และ event, provisioning ไป HLR, เรียก CBS/OCS/SCG, แจ้ง CRM/SMS |
| PHP | `cat_rtc_om` — **RTC Order Management (OM)** | operator/call center | UI สำหรับค้นหาลูกค้า กำหนดวงเงินเครดิต บันทึกการชำระ ดู event, bulk upload, จัดการไฟล์แนบ |

## 2. Capability map

| Capability | มีในระบบเดิม | Module |
|---|---|---|
| รับคำสั่งงานจากภายนอก (SOAP) | ✅ | M-01, M-04, M-06 |
| ประมวลผล/จัดลำดับงาน | ✅ (thread + DB queue) | M-02 |
| Provisioning เครือข่าย (HLR/HSS/UDM) | ✅ (Telnet) | M-03 |
| เชื่อม billing/charging (CBS/OCS/SCG) | ✅ (SOAP) | M-04 |
| แจ้งเตือน (CRM/iSAg/SMS) | ✅ | M-05 |
| บริหารวงเงินเครดิต | ✅ | M-08 |
| บริหารลูกค้า/ผลิตภัณฑ์ (master data) | ✅ | M-09 |
| บันทึก/ค้นหาการชำระเงิน | ✅ | M-10 |
| Monitoring event/dashboard | ✅ | M-11 |
| นำเข้าไฟล์จำนวนมาก | ✅ | M-12 |
| จัดการไฟล์แนบ | ✅ | M-13 |
| Authentication/RBAC | ⚠️ มีเฉพาะ login + menu (ไม่บังคับที่ API) | M-07 |
| Audit log | ⚠️ มีเพียง `LAST_MODIFIED` (ไม่มีผู้แก้) | — |
| API สำหรับ client ภายนอก (REST) | ❌ | — |
| Automated test | ❌ | — |

## 3. ผู้มีส่วนได้ส่วนเสีย & บทบาท

| บทบาท | การใช้งาน (CONFIRMED/INFERRED) |
|---|---|
| Operator / Call Center | ใช้ PHP UI: ค้นลูกค้า, ปรับวงเงิน, ดู event |
| Supervisor / Admin | จัดการ user/profile/menu (`SUPERUSER_IND_CODE`) |
| BSS/CBS | เรียก SOAP เข้ามาสร้าง/แก้ subscriber |
| CRM | รับ notify + ส่ง callback |
| Network Ops | ได้รับผล provisioning ผ่าน HLR |
| DBA / Ops | ดูแล `SEQ`, partition (`maintain_partition.php`), switch env (`*_switch.sh`) |

## 4. คุณภาพของระบบปัจจุบัน (Quality attributes)

| Attribute | สถานะ | หลักฐาน |
|---|---|---|
| Maintainability | 🔴 ต่ำมาก | God class 18.8k LOC, obfuscated PHP, 764 backup files, ไม่มี test |
| Security | 🔴 ต่ำ | 26 findings (4 Critical) |
| Scalability | 🟡 จำกัด | worker ใน JVM เดียว, ไม่มี distributed lock |
| Availability | 🟡 ไม่ทราบ | ไม่พบ HA design; single DB |
| Observability | 🔴 ต่ำ | log4j ไฟล์ + `printStackTrace`; ไม่มี metrics/tracing |
| Testability | 🔴 ต่ำมาก | ไม่มี seam (static, hardcoded config, SQL ในโค้ด) |
| Documentation | 🔴 ไม่มี | เอกสารชุดนี้คือชุดแรก |
| Performance | ⚠️ UNKNOWN | ต้องวัด (ไม่มี baseline) |

## 5. Tech stack สรุป (as-is)

```
Browser (jQuery 1.x, Bootstrap 3.1.1, DataTables, jsDatePick, md5.js)
   │ HTTP (form POST/GET, ไม่มี CSRF)
   ▼
PHP 5.x-era procedural  ──(eval loader)──▶ 191 obfuscated modules
   │ PDO/oci
   ▼
Oracle 12.2 schema CAT_RTC_OM (29 tables ใน dump, ไม่มี FK)
   ▲
   │ JDBC thin (custom pool, autocommit)
Java (Servlet 2.3 + Apache Axis 1.x + Log4j 1.2.8) — 3 worker thread pools
   │ SOAP ──▶ Huawei CBS / SDP / UVC / WO      │ Telnet ──▶ HLR / HSS / UDM
   │ HTTP ──▶ CRM / iSAg / SMS
```
