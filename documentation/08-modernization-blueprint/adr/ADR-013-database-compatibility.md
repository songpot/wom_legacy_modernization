# ADR-013 — Database Compatibility (POC engine ↔ Oracle)

| | |
|---|---|
| **Status** | APPROVED (หลักการ) — รายการ compatibility ยืนยันได้เฉพาะที่มีหลักฐาน |
| **Date** | 2026-12-01 |
| **Related** | ADR-004, ADR-011 · `database/database-compatibility-matrix` (ดู `sql-compatibility-matrix.md`), `data-type-mapping.md`, `oracle-compatibility-test-plan.md` |

---

## 1. Decision

1. **Compatibility เป็นคุณสมบัติที่ต้องพิสูจน์** ไม่ใช่คุณสมบัติที่สืบทอดมาจาก POC
2. ทุกเอนทิตี/SQL ที่ระบบใหม่ใช้ ต้องมีสถานะ: `COMPATIBLE` / `INCOMPATIBLE` / `NOT_TESTED` / `NEED_CLARIFICATION`
3. **ห้ามประกาศ `COMPATIBLE` โดยไม่มีหลักฐานการรันบน Oracle** (หรืออย่างน้อย dialect test ที่ผูกกับ Oracle ล่วงหน้า)
4. Business logic ห้ามพึ่ง behavior เฉพาะ engine (empty-string=NULL, implicit cast, collation, sequence gap ฯลฯ)
5. ความต่างที่รู้อยู่แล้วต้องถูก **ห่อด้วย abstraction** ไม่ใช่ "จำไว้"

## 2. Compatibility levels

| Level | ความหมาย | หลักฐานที่ต้องมี |
|---|---|---|
| C0 | SQL syntax ใช้ได้ทั้งสอง engine | lint rule + unit test |
| C1 | ผลลัพธ์เชิงความหมายเหมือนกัน (nullable, ordering, rounding) | test บน POC + specification ของ Oracle |
| C2 | performance ยอมรับได้บน Oracle | EXPLAIN PLAN บน sandbox |
| C3 | concurrency/locking เหมือนกัน | concurrency test บน sandbox |
| C4 | ผ่าน end-to-end บน Oracle sandbox | compatibility suite |

## 3. ความต่างที่ต้องจัดการ (สรุป — รายละเอียดใน `sql-compatibility-matrix.md`)

| ประเด็น | POC (PostgreSQL) | Oracle | ผลกระทบ |
|---|---|---|---|
| Empty string | `''` เป็นค่าปกติ | **`''` = NULL** | ข้อมูลเปลี่ยนความหมาย — **ห้ามใช้ `''` แทน "ไม่มีค่า"** |
| Boolean | `boolean` | ไม่มี → `NUMBER(1)`/`CHAR(1)` | mapping ใน adapter |
| Auto increment | `GENERATED … IDENTITY` / `serial` | `SEQUENCE` + trigger/identity (12c+) | id generation port |
| Pagination | `LIMIT/OFFSET` | `OFFSET FETCH` (12c+) / ROWNUM | ต้องมี dialect |
| Upsert | `ON CONFLICT` | `MERGE` | repository method แยก |
| String length | นับตัวอักษร | `VARCHAR2(n BYTE)` ค่าเริ่มต้น | ภาษาไทยถูกตัด — object ใหม่ต้อง `CHAR` |
| Case sensitivity | ตาม literal | ขึ้นกับ NLS/`ANSI` param | query ต้อง normalize |
| Date/time | `timestamp` | `DATE` มีเวลา, `TIMESTAMP` แยก | mapping + test |
| Locking | `FOR UPDATE SKIP LOCKED` | รองรับ (11g+ บางกรณี) | ต้องทดสอบ |
| Isolation | Read Committed (default) | Read Committed (default, snapshot ต่าง) | ต้องทดสอบ |
| JSON | `jsonb` | `JSON`/`VARCHAR2`+`IS JSON` | audit payload ต้องไม่พึ่ง `jsonb` operator |
| Identifier case | lower | upper (unquoted) | ระวัง quoted identifier |

## 4. Enforcement

| กลไก | ที่ไหน |
|---|---|
| SQL lint (`SQL-001…010`) | CI ทุก PR |
| Repository dialect test | nightly |
| Compatibility suite (Oracle sandbox) | nightly + gate ก่อน cutover |
| ArchUnit rule: ห้าม SQL นอก `infrastructure` | CI |
| `poc-isolation-check` | CI (กัน Oracle dep หลุดเข้า POC) |

## 5. Consequences

- เขียน query ให้เป็นมาตรฐานกลาง (ANSI) และใช้ `LIMIT`-free repository methods ที่ dialect แปลง
- ต้องมี test ที่รัน **ทั้งสอง engine** ตั้งแต่ Phase 1 (ไม่ใช่ phase ท้าย)
- ถ้า Oracle sandbox ไม่พร้อม → สถานะของทุกอย่างเป็น `NOT_TESTED` และ **ห้ามอ้างความเข้ากันได้**
