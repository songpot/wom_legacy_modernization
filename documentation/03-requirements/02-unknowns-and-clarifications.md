# 03.2 — Unknowns & Clarification Register

> ทะเบียนนี้เป็น **source of truth** ของ UNK/CLR ที่อ้างในเอกสาร 01–07
> ทะเบียน Phase 2 (CLR-013…CLR-030 + ISM) อยู่ที่ [`../08-modernization-blueprint/need-clarification.md`](../08-modernization-blueprint/need-clarification.md)

## สถานะ

| สถานะ | ความหมาย |
|---|---|
| `OPEN` | ยังไม่มีคำตอบ |
| `ANSWERED` | ได้คำตอบแล้ว (ต้องอัปเดตเอกสารที่เกี่ยวข้อง) |
| `BLOCKING` | บล็อกการออกแบบ/implementation |

> ทั้งหมดปัจจุบัน = **OPEN** (ไม่มีการติดต่อ SME/Business Owner ในงานนี้)

---

## 1. UNK — Unknowns เชิงเทคนิค

| ID | Unknown | ผลกระทบ | ต้องถามใคร | สถานะ |
|---|---|---|---|---|
| UNK-001 | ไม่มี System Documentation / runtime baseline (ผู้ใช้จริง, SLA, traffic) | ไม่มี baseline สำหรับ modernization | Ops + Business | OPEN |
| UNK-002 | ไฟล์ `*.YYYY-MM-DD.java` (764) ไฟล์ใด active จริง | อาจวิเคราะห์ผิดเวอร์ชัน | Dev เดิม | OPEN |
| UNK-003 | `samples/` (131 ไฟล์) ใช้งานหรือไม่ | ถ้าไม่ใช้ ควรตัดออกจาก build | Dev เดิม | OPEN |
| UNK-004 | ไม่มี build descriptor (ant/maven/composer) — build ทำอย่างไร | ไม่สามารถ reproduce build | Dev/Ops | OPEN |
| UNK-005 | Servlet container / app server ที่ใช้จริง (Tomcat/JBoss เวอร์ชัน) | planning migration | Ops | OPEN |
| UNK-006 | Web server block การเข้าถึง `*.properties` หรือไม่ | ตัดสินว่า SEC-006/007 เป็น Critical หรือ High | Ops | OPEN |
| UNK-007 | PHP runtime + web server (Apache mod_php? PHP เวอร์ชัน?) | compatibility | Ops | OPEN |
| UNK-008 | CBS (AR/BC) เวอร์ชัน/UAT endpoint/SLA | contract test | Integration team | OPEN |
| UNK-009 | กลไกส่งไฟล์ `*_TO_SCG.tab` (cron/SFTP/manual) | ต้องสร้าง replacement job | Ops | OPEN |
| UNK-010 | CRM callback authentication | security design | CRM team | OPEN |
| UNK-011 | OCS/PCF contract ล่าสุด | adapter | BSS team | OPEN |
| UNK-012 | HLR BRK/NTB topology (active-active?) | HA design | Network Ops | OPEN |
| UNK-013 | กลไก lock/claim ของ `NORMALISED_EVENT` | duplicate processing | Dev เดิม | OPEN (BLOCKING สำหรับ worker design) |
| UNK-014 | OS cron/scheduler ที่เรียก PHP batch | migration of jobs | Ops | OPEN |
| UNK-015 | ใครสร้าง/ส่งไฟล์ `.tab` | data flow | Ops | OPEN |
| UNK-016 | DDL ของ view `normalised_event_v` | read model | DBA | OPEN (BLOCKING) |
| UNK-017 | ตาราง `ATLANTA_GROUP` (อ้างแต่ไม่มีใน dump) | schema completeness | DBA | OPEN |
| UNK-018 | Trigger/sequence/view/procedure ใน production | migration risk | DBA | OPEN |
| UNK-019 | `SUBSCRIBER` table อยู่ schema ใด | cross-schema dependency | DBA | OPEN |

---

## 2. CLR — Clarifications เชิงธุรกิจ (ห้ามเดา)

| ID | คำถาม | หลักฐานว่าไม่มีใน source | ผู้ตอบ | สถานะ |
|---|---|---|---|---|
| CLR-001 | สูตรคำนวณวงเงินอัตโนมัติ (`AUTO_CREDIT_LIMIT`) จาก `CURENT_BILL_AMOUNT`/`BILLED_AMOUNT` คืออะไร | ไม่พบ algorithm ใน `credit.php`/`process_credit.php` | Business Owner | OPEN (BLOCKING) |
| CLR-002 | ลำดับความสำคัญเมื่อมี auto/fix/temp พร้อมกัน | ไม่พบ logic | Business Owner | OPEN (BLOCKING) |
| CLR-003 | ความหมายของแต่ละค่า `CREDIT_LIMIT_TYPE` | ไม่มี lookup table | Business Owner | OPEN |
| CLR-004 | หน่วยของ `CREDIT_UNIT_TYPE_ID` | ไม่มี lookup | Business Owner | OPEN |
| CLR-005 | ความสัมพันธ์ `SUB_CREDIT_LIMIT.CREDIT_LIMIT_TYPE` (VARCHAR) กับ `CUSTOMER.CREDIT_LIMIT_TYPE` (NUMBER) | ชนิดข้อมูลไม่ตรงกัน | Business Owner + DBA | OPEN |
| CLR-006 | ความหมาย `NORMALISED_EVENT_TYPE_ID` และสถานะ event | ไม่มี lookup ใน dump | Business Owner | OPEN (BLOCKING สำหรับ worker) |
| CLR-007 | HLR response ใดถือว่า success และ mapping `CODES`→command ฉบับสมบูรณ์ | code มี catalog แต่ไม่มี mapping doc | Network Ops | OPEN (BLOCKING) |
| CLR-008 | กฎเลือก product เมื่อ priority เท่ากัน | ไม่พบ logic | Business Owner | OPEN |
| CLR-009 | นิยาม `PAYMENT_STATUS_CODE` / `PAYMENT_REJECTED_CODE` | ไม่มี lookup | Business Owner | OPEN |
| CLR-010 | ความหมาย `GENERAL_1..10` และ `COL_01..70` | ไม่พบเอกสาร/โค้ดที่อธิบาย | Business Owner + Dev เดิม | OPEN (BLOCKING สำหรับ schema mapping) |
| CLR-011 | รูปแบบไฟล์ bulk load และ mapping คอลัมน์ | ไม่พบตัวอย่างไฟล์/validator | Ops + Business | OPEN |
| CLR-012 | รายการ `SEQ_NAME` ทั้งหมด | ไม่มีข้อมูลใน dump | DBA | OPEN |

---

## 3. ผลกระทบต่อแผนงาน

```
BLOCKING items: UNK-013, UNK-016, CLR-001, CLR-002, CLR-006, CLR-007, CLR-010
   │
   ├─ CLR-001/002/005/010 ──▶ บล็อก Credit slice (First Vertical Slice)
   ├─ CLR-006 ──────────────▶ บล็อก Worker design
   ├─ CLR-007 ──────────────▶ บล็อก HLR adapter (saga)
   ├─ UNK-013 ──────────────▶ บล็อก queue claim strategy
   └─ UNK-016 ──────────────▶ บล็อก Monitoring read model
```

**ข้อเสนอ:** จัด workshop 2 ครั้ง (Business rules 1 วัน · DB/Infra 1 วัน) ก่อนปิด Sprint 0

---

## 4. คำถามที่เกิดจากการ implement POC (`BACKEND-CLR-*`)

การทำ POC (ดู [`../10-wom-backend/`](../10-wom-backend/README.md)) ทำให้เจอคำถามใหม่
ที่ไม่มีในทะเบียนเดิม โดยเฉพาะเรื่อง Event History, Reply fields, EVENT_CLASS ที่ขาด
`-2`/`-1`, ความหมายของ CHILD_ATTRIBUTE_TYPE_ID และการ port JPQL sentinel ไป Oracle

| กลุ่ม | ID | ทะเบียน |
|---|---|---|
| Event Info query/field | BACKEND-CLR-01, 03, 04, 05, 10 | [`10-wom-backend/09-need-clarification.md`](../10-wom-backend/09-need-clarification.md) |
| Reference data | BACKEND-CLR-02, 06 | เดียวกัน |
| Portability | BACKEND-CLR-07 | เดียวกัน |
| Audit/Security | BACKEND-CLR-08, 09 | เดียวกัน |
| UI/export | BACKEND-CLR-11, 13 | เดียวกัน |
| Legacy contract | BACKEND-CLR-12 (= CLR-036) | เดียวกัน + [`../08-modernization-blueprint/need-clarification.md`](../08-modernization-blueprint/need-clarification.md) |

> `BACKEND-CLR-*` ทั้งหมดยัง **OPEN** และถูกทำแบบ interim ที่ปลอดภัย (คืน null / ปฏิเสธ)
> — ไม่มีการเดา business rule
