# ADR-004 (REVISED 2) — Database Strategy: POC ≠ Oracle / Production = Oracle (existing schema)

| | |
|---|---|
| **Status** | APPROVED (หลักการ) — **POC engine = CANDIDATE, ยังไม่ finalize** |
| **Date** | 2026-12-01 (revised 2) |
| **Supersedes** | ADR-004 ฉบับ revise 1 (ซึ่งระบุ PostgreSQL เป็นข้อสรุป) |
| **Related** | ADR-011, ADR-013, ADR-015 · `database/*`, `credit-poc-specification.md`, `database/oracle-dba-request-package.md` |

---

## 1. หลักการที่อนุมัติแล้ว (ไม่เปลี่ยน)

| # | หลักการ |
|---|---|
| P-1 | **POC ใช้ database technology อื่นที่ไม่ใช่ Legacy Oracle** |
| P-2 | **POC ห้ามเชื่อมต่อ/แก้ไข Legacy Oracle** — ไม่มี network path, ไม่มี credential, ไม่มี driver dependency ใน POC profile |
| P-3 | POC ใช้ **synthetic / generated data เท่านั้น** (ไม่มีข้อมูล production แม้แต่ masked) |
| P-4 | **Production = Oracle** และ **ใช้ schema เดิม** — ตาราง legacy ต้องคงอยู่ |
| P-5 | ตาราง/index ใหม่ทำได้ **เมื่อจำเป็น + ผ่าน design review & approval** (`database/oracle-schema-change-approval-process.md`) |
| P-6 | ห้ามแก้ table/column/constraint/trigger/sequence/stored procedure ของ legacy **โดยไม่มีการอนุมัติชัดเจนเป็นราย ๆ** |
| P-7 | **ห้าม assume ว่า Oracle test environment พร้อมใช้** — ต้องยื่น `oracle-dba-request-package.md` ก่อน |
| P-8 | **ห้ามสรุปว่า POC ผ่าน = Oracle compatible** — ต้องมีหลักฐานจาก compatibility suite บน Oracle จริง |

## 2. POC Database — Candidate ไม่ใช่ Final

| Candidate | คะแนนถ่วงน้ำหนัก (จาก `poc-database-evaluation.md`) | สถานะ |
|---|---|---|
| **PostgreSQL 16/17** | 4.65 | **CANDIDATE อันดับ 1** — ยังไม่ finalize |
| MySQL 8.x | 4.15 | ทางเลือก |
| SQL Server | 3.15 | ไม่แนะนำ |
| Oracle XE/Free (container) | — | **ไม่อยู่ใน POC** เพราะเสี่ยงตีความผิดว่า "ไม่แตะ Oracle" (ดู CLR-031) |

**เกณฑ์ finalize (ต้องครบก่อนประกาศ):**
1. Credit full CRUD POC ทำงานครบ (search/view/create/update/deactivate) บน engine นั้นจริง
2. Migration path ไป Oracle มีคู่มือ + ดาต้าไทป์ mapping ที่ทดสอบแล้วบางส่วน
3. Testcontainers/CI ทำงานเสถียร
4. ทีมมีทักษะ/ประสบการณ์ ops
5. ไม่มี blocking limitation ของ SQL ที่ Credit ต้องใช้

> จนกว่าจะครบ ⇒ เอกสารทุกฉบับต้องเขียนว่า "PostgreSQL (candidate)"

## 3. POC Scope — Credit Full CRUD (ไม่ใช่ read-only)

| ฟังก์ชัน | POC | Production |
|---|---|---|
| Search credit records | ✅ (synthetic) | หลัง cutover |
| View detail | ✅ | หลัง cutover |
| Create record | ✅ (synthetic) | **ต้องมี ownership + business rule approval** |
| Update record | ✅ | เช่นเดียวกัน |
| Delete / deactivate | ✅ **เฉพาะตาม business rule ที่ยืนยันได้** (ถ้ายังไม่ยืนยัน → ทำได้แค่ `deactivate` แบบ soft + ระบุ NEED_CLARIFICATION) | ตาม rule |
| Audit | ✅ (L1) | ตาม ADR-006 |

**ข้อห้ามใน POC:** ห้ามอนุมาน business rule เอง, ห้ามถือว่า `CUSTOMER` เป็นของ module ใด, ห้ามสร้าง production migration

## 4. Oracle = Final Target

| ด้าน | ข้อกำหนด |
|---|---|
| Schema | เดิม (`CAT_RTC_OM`) — 29 ตารางใน dump (ยังไม่ยืนยันว่าเป็นทั้งหมด — UNK-016) |
| Legacy objects | คงอยู่ทั้งหมด; การแก้ไข = approval ราย object |
| New objects | naming convention + approval + migration procedure |
| Migration tool | Flyway (หรือ Liquibase) **แยก profile `poc` / `oracle`** — ห้าม auto-DDL |
| Production DDL | **ห้าม**ในงานนี้; ห้ามไม่มี migration script สำหรับ production |

## 5. Oracle Test Environment — ยังไม่มี (ยืนยันสถานะ)

| รายการ | สถานะ |
|---|---|
| Oracle version/edition | **UNKNOWN** (CLR-014) |
| Sandbox พร้อมใช้หรือไม่ | **NOT ASSUMED** — ต้องยื่นคำขอ (DBA package) |
| JDBC driver ที่ใช้ได้ | ขึ้นกับ server version (ojdbc17/ojdbc11) — U-3 |
| สิทธิ์ (privilege) ที่ต้องขอ | ระบุใน DBA package |
| ข้อมูลตัวอย่าง | synthetic เท่านั้น (ห้าม production data) |

## 6. Consequences

- POC ต้องมี **portability test** ตั้งแต่ Sprint แรก ไม่ใช่ phase ท้าย
- ทุก query ต้องผ่าน repository adapter + SQL lint (`SQL-001…010`)
- การเปลี่ยน POC engine ภายหลังต้องมี ADR ใหม่ (ไม่ใช่แค่แก้เอกสาร)

## 7. สถานะการอนุมัติ

| รายการ | สถานะ |
|---|---|
| POC ≠ Oracle / Production = Oracle | ✅ APPROVED |
| POC ใช้ synthetic data + isolated | ✅ APPROVED |
| Credit full CRUD ใน POC | ✅ APPROVED (เป็น scope ของ POC) |
| PostgreSQL เป็น POC engine สุดท้าย | 🟡 **CANDIDATE** |
| Oracle sandbox / version | ⛔ **BLOCKED — รอ DBA + CLR-014** |
