# Database & SQL Compatibility Matrix (POC engine ↔ Oracle)

> **นี่คือ Database Compatibility Matrix ที่ ADR-013 อ้างถึง** (ไม่ใช่เอกสารแยก)
> ใช้เป็น **review checklist**, **lint rule source** และ **ฐานของ compatibility suite**
> สถานะ: ✅ portable · ⚠️ ต้อง adapter · ❌ ห้ามใช้ใน shared code · 🟡 NOT_TESTED

## 0. สถานะความเข้ากันได้ (ADR-013 ruling)

| ระดับ | ความหมาย | หลักฐานที่ต้องมี | สถานะวันนี้ |
|---|---|---|---|
| C0 | syntax ใช้ได้ทั้งสอง engine | lint + unit test | 🟡 บางส่วน |
| C1 | semantics เท่ากัน (null/ordering/rounding) | test บน POC + specification | 🟡 NOT_TESTED |
| C2 | performance ยอมรับได้บน Oracle | EXPLAIN PLAN บน sandbox | ⛔ BLOCKED (ไม่มี sandbox) |
| C3 | concurrency/locking เท่ากัน | concurrency test บน sandbox | ⛔ BLOCKED |
| C4 | E2E บน Oracle sandbox | compatibility suite | ⛔ BLOCKED |

> **ห้ามระบุว่า “ผ่าน” ในคอลัมน์ใดของเอกสารนี้โดยไม่มีหลักฐานทดสอบ** — ค่าเริ่มต้นคือ 🟡 NOT_TESTED

## 0.1 Oracle target ที่อ้างอิง

| รายการ | ค่า | สถานะ |
|---|---|---|
| Oracle version (จาก dump) | **12.2.0.1** Enterprise Edition | ✅ จาก header ของ dump |
| Oracle version (production จริง) | ? | ⛔ CLR-014 |
| NLS / length semantics | ? | ⛔ DBA-Q-06 |
| JDBC driver | ? | ⛔ DBA-Q/JDBC-1 |

> feature ที่ขึ้นกับ 12.2: identity column (12.1+), `OFFSET/FETCH` (12.1+), `FETCH FIRST` — **ใช้ได้เฉพาะ object ใหม่ที่ได้รับอนุมัติ**

## 1. DDL

| Feature | PostgreSQL | Oracle | สถานะ | หมายเหตุ |
|---|---|---|---|---|
| Create table พื้นฐาน | `CREATE TABLE` | `CREATE TABLE` | ✅ | ใช้ ANSI |
| Auto increment | `GENERATED … AS IDENTITY` / `SERIAL` | `GENERATED … AS IDENTITY` (12c+) / SEQUENCE | ⚠️ | ใช้ `IdGenerator` port + SEQUENCE |
| Boolean column | `BOOLEAN` | `NUMBER(1)` | ⚠️ | converter |
| Text | `TEXT` / `VARCHAR(n)` | `VARCHAR2(n BYTE/CHAR)` | ⚠️ | ระบุ `CHAR` semantics |
| Timestamp | `TIMESTAMP` / `TIMESTAMPTZ` | `TIMESTAMP` / `TIMESTAMP WITH TIME ZONE` | ⚠️ | เก็บ UTC |
| Numeric | `NUMERIC(p,s)` | `NUMBER(p,s)` | ✅ | เงินใช้ (17,2) |
| Binary | `BYTEA` | `BLOB` / `RAW` | ⚠️ | หลีกเลี่ยง; ไฟล์ → object storage |
| JSON | `JSONB` | `CLOB` + JSON functions | ❌ (POC only) | ห้ามใช้ใน shared |
| Enum type | `CREATE TYPE … AS ENUM` | ไม่มี | ❌ | ใช้ lookup table |
| Array | `int[]` | ไม่มี (ใช้ nested table) | ❌ | ใช้ตารางลูก |
| Constraint naming | free | 30-char limit (12.2 ก่อน 12.2 extended) | ⚠️ | naming convention |
| Quoted identifiers | case-sensitive | case-sensitive (UPPER) | ❌ | ห้าม quoted/case ผสม |
| Table comment | `COMMENT ON` | `COMMENT ON` | ✅ | ใช้สร้าง data dictionary |
| Partition | declarative | interval/range partition | ⚠️ | ต่างมาก — แยก migration ต่อ profile |
| Temp table | `CREATE TEMP TABLE` | `GLOBAL TEMPORARY` | ⚠️ | หลีกเลี่ยงใน business flow |

## 2. DML / Query

| Feature | PostgreSQL | Oracle | สถานะ | หมายเหตุ |
|---|---|---|---|---|
| `INSERT`/`UPDATE`/`DELETE` พื้นฐาน | ✅ | ✅ | ✅ | |
| `INSERT … RETURNING` | รองรับ | `RETURNING … INTO` (PL/SQL) | ❌ (shared) | ใช้ `getGeneratedKeys` หรือ select กลับ |
| `ON CONFLICT DO UPDATE` | รองรับ | ไม่มี | ❌ | `MERGE` ผ่าน upsert port |
| `MERGE` | 15+ รองรับ | รองรับ | ⚠️ | syntax ต่าง; adapter |
| `LIMIT n OFFSET m` | รองรับ | ไม่มี (ใช้ `FETCH FIRST`) | ❌ | pagination port |
| `FETCH FIRST n ROWS ONLY` | รองรับ (ANSI) | 12c+ | ✅ (12c+) | ยืนยันเวอร์ชัน production (CLR-014) |
| `ILIKE` | รองรับ | ไม่มี | ❌ | `LOWER() LIKE LOWER()` |
| `~` regex | รองรับ | `REGEXP_LIKE` | ❌ | หลีกเลี่ยง/แยก adapter |
| `::type` cast | รองรับ | ไม่มี (`CAST` / `TO_NUMBER`) | ❌ | ใช้ `CAST(x AS type)` |
| String concat `||` | รองรับ | รองรับ | ✅ | |
| `COALESCE`, `NULLIF` | ✅ | ✅ | ✅ | |
| `CASE` | ✅ | ✅ | ✅ | |
| Window functions | ✅ | ✅ | ✅ | ระวัง `NULLS` default |
| `GROUPING SETS`/`ROLLUP` | ✅ | ✅ | ✅ | |
| `WITH` (CTE) | ✅ | ✅ | ✅ | recursive ต่างบ้าง |
| `LATERAL` join | รองรับ | `CROSS APPLY`/`OUTER APPLY` | ❌ | หลีกเลี่ยง |
| `DISTINCT ON` | รองรับ | ไม่มี | ❌ | ใช้ window function |
| `NULLS FIRST/LAST` | รองรับ | รองรับ | ✅ | ระบุชัดเสมอ |
| Empty string vs NULL | `''` ≠ NULL | `''` **= NULL** | ⚠️ **critical** | บังคับ validation |
| Boolean literal | `true/false` | `1/0` | ⚠️ | converter/`NUMBER(1)` |
| `IN (subquery)` | ✅ | ✅ | ✅ | Oracle จำกัด 1000 items ใน `IN` literal |
| Row limit ใน subquery | ✅ | ต้องใช้ `ROWNUM`/`FETCH` | ⚠️ | adapter |

## 3. Concurrency / Transaction

| Feature | PostgreSQL | Oracle | สถานะ | หมายเหตุ |
|---|---|---|---|---|
| Default isolation | READ COMMITTED | READ COMMITTED | ✅ | ระบุที่ use case |
| Serializable | SSI | serializable | ⚠️ | behavior ต่าง |
| `SELECT … FOR UPDATE` | ✅ | ✅ | ✅ | |
| `FOR UPDATE SKIP LOCKED` | ✅ | 12c? (ต้องทดสอบ) | ⚠️ **critical** | กำหนด fallback |
| `FOR UPDATE NOWAIT` | ✅ | ✅ | ✅ | fallback ที่แนะนำ |
| Read consistency (snapshot) | MVCC | SCN-based | ⚠️ | อย่าเขียน logic พึ่ง |
| DDL ใน transaction | transactional | **auto-commit** | ❌ | migration ต้อง idempotent |
| Savepoint | ✅ | ✅ | ✅ | |
| Deadlock detection | มี | `ORA-00060` | ⚠️ | retry policy |

## 4. Functions / Misc

| Feature | PostgreSQL | Oracle | สถานะ |
|---|---|---|---|
| `CURRENT_TIMESTAMP` | ✅ | ✅ | ✅ |
| `NOW()` | ✅ | `SYSDATE`/`SYSTIMESTAMP` | ⚠️ (adapter) |
| `DATE_TRUNC` | ✅ | `TRUNC` | ⚠️ |
| `EXTRACT` | ✅ | `EXTRACT` | ✅ |
| `TO_CHAR` | `to_char` | `TO_CHAR` | ✅ (format ต่าง) |
| `SUBSTRING` | ✅ | `SUBSTR` | ⚠️ |
| `CHAR_LENGTH` | ✅ | `LENGTH` | ⚠️ |
| `RANDOM()` | ✅ | `DBMS_RANDOM` | ⚠️ (หลีกเลี่ยงใน business) |
| `SEQUENCE.NEXTVAL` | `nextval()` | `seq.NEXTVAL` | ⚠️ (adapter) |
| Hint (`/*+ */`) | ไม่มี | มี | ❌ shared |
| Stored procedure call | `CALL` | `BEGIN … END;` | ⚠️ | legacy ไม่ใช้ SP (INFERRED) |

## 5. Lint rule ที่ต้องบังคับใน CI

| Rule ID | Pattern ที่ต้อง fail | ระดับ |
|---|---|---|
| SQL-001 | `ON CONFLICT` | ❌ error |
| SQL-002 | `RETURNING` (นอก adapter) | ❌ error |
| SQL-003 | `LIMIT ` / `OFFSET ` ใน shared | ❌ error |
| SQL-004 | `ILIKE` | ❌ error |
| SQL-005 | `::` cast | ❌ error |
| SQL-006 | `jsonb` / `::json` | ❌ error |
| SQL-007 | `SERIAL` / `BIGSERIAL` | ❌ error |
| SQL-008 | `""` ตัวพิมพ์ใหญ่/quoted identifier | ⚠️ warn |
| SQL-009 | `''` เปรียบเทียบกับคอลัมน์ | ⚠️ warn |
| SQL-010 | native query ที่ไม่มี `@Portable/@OracleOnly` | ❌ error |

> หมายเหตุ: ตารางนี้เป็น **guideline ที่ต้องยืนยันด้วยการทดลองจริง** ใน Oracle sandbox — บางรายการ (เช่น `SKIP LOCKED`) ขึ้นกับเวอร์ชัน Oracle (CLR-014)
