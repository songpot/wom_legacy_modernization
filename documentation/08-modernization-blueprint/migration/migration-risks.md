# Migration Risks (Database + Application + Coexistence)

> เสริม `risk-register.md` — เน้นความเสี่ยงที่ **เกิดเฉพาะตอน migrate**
> Scale: L×I (1–5) ≥15 Critical, 10–14 High, 5–9 Medium

## 1. Database Migration Risks

| ID | Risk | L | I | Score | มาตรการ | หลักฐาน/ที่มา |
|---|---|---|---|---|---|---|
| M-DB-01 | POC (PG) ผ่าน แต่ Oracle fail | 4 | 5 | **20** | compatibility suite + Oracle sandbox gate | ADR-004, R-DB-01 |
| M-DB-02 | `''` = NULL ทำให้ข้อมูลธุรกิจเปลี่ยนความหมาย | 4 | 5 | **20** | validation ห้าม `''`; test OC-S3 | SQL matrix §2 |
| M-DB-03 | `VARCHAR2(n BYTE)` ตัดข้อความไทย | 5 | 4 | **20** | object ใหม่ใช้ `CHAR`; ตรวจ legacy columns ที่ต้องเขียน | data-type-mapping |
| M-DB-04 | DDL auto-commit → migration ค้างกลางทาง | 3 | 4 | 12 | idempotent script + rollback + sandbox test | migration-strategy M-3 |
| M-DB-05 | Index ใหม่บน legacy กระทบ plan ของ legacy | 3 | 4 | 12 | วัด plan ก่อน/หลัง + อนุมัติ C2 | index strategy |
| M-DB-06 | Sequence/id ชนกับ legacy (`SEQ` table) | 4 | 4 | 16 | ใช้ Oracle SEQUENCE แยก + idempotency | ADR-009 §5 |
| M-DB-07 | `SKIP LOCKED` ไม่รองรับ/ต่าง → duplicate | 3 | 5 | 15 | ทดสอบจริง + fallback NOWAIT | sql matrix |
| M-DB-08 | Datatype mismatch (NUMBER→int, DATE มีเวลา) | 4 | 3 | 12 | mapping + round-trip test | data-type-mapping |
| M-DB-09 | Schema จริงกว้างกว่าที่รู้ (view/trigger/SP) | 5 | 4 | **20** | ขอ metadata ก่อน Sprint 1 | UNK-016/018 |
| M-DB-10 | NLS/character set (TH8TISASCII vs UTF8) | 3 | 4 | 12 | กำหนด NLS policy + test ภาษาไทย | `util.php` NLS comments |

## 2. Application Migration Risks

| ID | Risk | L | I | Score | มาตรการ |
|---|---|---|---|---|---|
| M-AP-01 | ตีความ business logic ผิด (FlowUtil/credit) | 5 | 5 | **25** | SME + characterization test + shadow compare |
| M-AP-02 | `GENERAL_*`/`COL_*` mapping ผิด | 4 | 5 | **20** | CLR-010 ก่อน implement |
| M-AP-03 | Behavior ของ legacy ที่ไม่รู้ (edge case) | 5 | 3 | 15 | record/replay + survey ผู้ใช้ |
| M-AP-04 | Performance ถอยหลัง | 4 | 3 | 12 | perf gate |
| M-AP-05 | Auth migration ทำให้ผู้ใช้เข้าไม่ได้ | 3 | 4 | 12 | dual-lookup + pilot group |

## 3. Coexistence Risks

| ID | Risk | L | I | Score | มาตรการ |
|---|---|---|---|---|---|
| M-CO-01 | Dual write / สองเจ้าของเขียนตารางเดียว | 4 | 5 | **20** | ownership matrix + DB privilege + review |
| M-CO-02 | Legacy poller ยังทำงานหลัง cutover → ซ้ำ | 4 | 4 | 16 | ปิด legacy path + monitor |
| M-CO-03 | Inbound SOAP fan-out ไปสองระบบ | 3 | 5 | 15 | routing เดียว + mTLS |
| M-CO-04 | Reconciliation ไม่ครอบคลุมตารางสำคัญ | 4 | 4 | 16 | ระบุรายการตาราง + job |
| M-CO-05 | Rollback ทำไม่ได้เพราะข้อมูลถูกเขียนไปแล้ว | 3 | 5 | 15 | compensating action + ไม่ลบข้อมูล |

## 4. Data Integrity Risks

| ID | Risk | L | I | Score | มาตรการ |
|---|---|---|---|---|---|
| M-DI-01 | Transaction ไม่ atomic (legacy autocommit) | 5 | 4 | **20** | transaction boundary ต่อ use case + outbox |
| M-DI-02 | Orphan attachment (ไม่มี FK) | 4 | 2 | 8 | reconciliation + validation ตอนเขียน |
| M-DI-03 | Event ประมวลผลซ้ำ | 4 | 4 | 16 | idempotency key + dedup |
| M-DI-04 | `SEQ` race → เลขซ้ำ | 3 | 4 | 12 | sequence ใหม่ + unique constraint |
| M-DI-05 | Lost update (ไม่มี version column ใน legacy) | 4 | 4 | 16 | optimistic lock เฉพาะตารางใหม่; legacy ใช้ row lock อย่างระวัง |

## 5. Top 5 ที่ต้องแก้ก่อน cutover module แรก

1. **M-AP-01** (25) — business logic misinterpretation
2. **M-DB-01/02/03/09, M-AP-02, M-CO-01, M-DI-01** (20)
3. **M-DB-06, M-CO-02/04, M-DI-03/05** (16)
4. **M-DB-07, M-AP-03, M-CO-03/05** (15)
5. ที่เหลือ — ติดตามใน Sprint review

## 6. ข้อห้ามที่เกี่ยวข้อง

| ❌ | ที่มา |
|---|---|
| รัน migration กับ legacy schema ในงานนี้ | Safety restriction |
| Dual write ที่ไม่ควบคุม | ADR-009 |
| แก้ object legacy โดยไม่อนุมัติ | ADR-004 §4 |
| ใช้ข้อมูล production ใน POC | ADR-004 §2.1 |
