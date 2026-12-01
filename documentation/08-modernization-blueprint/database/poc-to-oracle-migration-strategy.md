# POC-to-Oracle Migration Strategy

> เอกสารนี้ตอบคำถาม: **"จะพิสูจน์ได้อย่างไรว่าระบบที่รันบน POC DB จะรันบน Oracle ได้"**
> 🔴 **สถานะ (Phase 2 review):** เอกสารนี้เป็น **แผน** — **ไม่มีการสร้าง production migration script ในงานนี้**
> POC engine = **CANDIDATE** (PostgreSQL) · Oracle sandbox = **ยังไม่มี** (`oracle-dba-request-package.md`)
> Credit POC ใช้ **synthetic data** และตาราง `poc_*` ของตัวเอง — ไม่ใช่ migration ของ production
>
> หลักการหลัก: **POC ที่ผ่าน ≠ Oracle compatible** (ADR-004 §2.3)

## 1. ภาพรวม 4 ระยะ

```mermaid
flowchart LR
    A["ระยะ 1<br/>POC (PostgreSQL)<br/>clean-room schema"] --> B["ระยะ 2<br/>Portability hardening<br/>compat lint + dual-profile CI"]
    B --> C["ระยะ 3<br/>Oracle Compatibility Sandbox<br/>(Oracle non-prod)"]
    C --> D["ระยะ 4<br/>Production Oracle<br/>baseline + approval + cutover"]
```

| ระยะ | สภาพแวดล้อม | กิจกรรม | Exit criteria |
|---|---|---|---|
| 1. POC | PostgreSQL (container) | สร้าง schema ใหม่ด้วย Flyway `poc`; implement use case; seed synthetic data | requirement slice ผ่าน test; ไม่มี Oracle dependency |
| 2. Portability | PostgreSQL + CI lint | บังคับ repository abstraction; SQL lint; เทียบ dialect | 0 vendor-specific syntax ใน shared modules |
| 3. Oracle sandbox | Oracle **non-production** (XE/Free หรือ dev instance ที่ได้รับอนุมัติ) | รัน schema `oracle` + compatibility suite + performance baseline | compatibility suite ผ่าน 100%; perf อยู่ในเกณฑ์ |
| 4. Production | Oracle prod (schema เดิม) | Flyway baseline, approval, canary, cutover ต่อ module | cutover criteria + rollback พร้อม |

> ⚠️ **ระยะ 3 ต้องได้อนุมัติและ environment แยกจาก production** (ห้ามใช้ production แม้อ่านอย่างเดียว)

## 2. สิ่งที่ต้องแปลง/ตรวจ (Migration Checklist)

| # | ประเด็น | POC (PG) | Oracle | การจัดการ |
|---|---|---|---|---|
| 1 | Identifier case | lowercase (unquoted → lower) | UPPERCASE | ใช้ lowercase ในโค้ด, mapping ชัดเจน; ห้าม quoted identifier ที่มี case ผสม |
| 2 | Datatype | `int/bigint/text/boolean/timestamptz` | `NUMBER/VARCHAR2/DATE/TIMESTAMP` | data-type-mapping.md |
| 3 | String length semantics | characters | `BYTE` (default ใน legacy!) | ตรวจ `NLS_LENGTH_SEMANTICS`; ใช้ `VARCHAR2(n CHAR)` สำหรับ object ใหม่ |
| 4 | Empty string vs NULL | `''` ≠ NULL | `''` **= NULL** | ❗ห้ามใช้ `''` เป็นค่าธุรกิจ; validation บังคับ |
| 5 | Pagination | `LIMIT/OFFSET` | `OFFSET … FETCH` | dialect adapter |
| 6 | Upsert | `ON CONFLICT` | `MERGE` | repository method `saveOrUpdate` |
| 7 | Sequence | `SEQUENCE`/`IDENTITY` | `SEQUENCE` (+ `NEXTVAL`) | `IdGenerator` port (ADR-009 §5) |
| 8 | Locking | `FOR UPDATE SKIP LOCKED` | `FOR UPDATE SKIP LOCKED` (12c+) | ต้องทดสอบจริง; fallback = `FOR UPDATE NOWAIT` + retry |
| 9 | Isolation | READ COMMITTED (default), serializable | READ COMMITTED (default) | ระบุ isolation ที่ use case; ห้ามพึ่ง default โดยไม่รู้ |
| 10 | Boolean | native `boolean` | `NUMBER(1)` (ก่อน 23c) | converter |
| 11 | JSON | `jsonb` | `CLOB`/`VARCHAR2` (+ JSON functions 12c+) | หลีกเลี่ยงใน MVP |
| 12 | Date/time | `timestamptz` | `TIMESTAMP WITH TIME ZONE` / `DATE` | ทุกเวลาต้องระบุ timezone policy (เช่นเก็บ UTC) |
| 13 | Numeric precision | `numeric` | `NUMBER(p,s)` | map ให้ตรง (เงิน = `NUMBER(17,2)` ตาม legacy) |
| 14 | Batch insert | `COPY` | JDBC batch / `INSERT ALL` | ใช้ JDBC batch ทั้งสอง |
| 15 | Error codes | SQLSTATE | `ORA-xxxxx` | exception translation layer (ไม่ผูก business logic กับ error code) |
| 16 | Transaction DDL | transactional DDL | **DDL auto-commit** | migration ต้อง idempotent + rollback script |
| 17 | Case-insensitive search | `ILIKE` | `UPPER()`/`NLS_COMP` | ใช้ `LOWER(col) LIKE LOWER(?)` + function-based index |
| 18 | Null ordering | `NULLS LAST` (default ASC) | `NULLS LAST` (default ASC) | ระบุชัดทุก query ที่มี order |
| 19 | Index on function | รองรับ | รองรับ (function-based index) | ต้องอนุมัติ index ใหม่ |
| 20 | Reserved words | ต่างกัน | `SIZE`, `LEVEL`, `DATE` ฯลฯ | naming convention หลีกเลี่ยง |

## 3. Oracle Compatibility Gate (บังคับก่อน cutover)

| Gate | รายการ | เกณฑ์ |
|---|---|---|
| G-OC-1 | Schema migration รันบน Oracle sandbox สำเร็จ | 100% |
| G-OC-2 | Integration/contract test บน Oracle ผ่าน | 100% (ไม่นับ skip) |
| G-OC-3 | Query สำคัญทั้งหมด (top 20) มี plan ที่ยอมรับได้ | p95 ภายใน SLO |
| G-OC-4 | Datatype round-trip (ตัวเลข/วันที่/ข้อความไทย) | ตรง 100% |
| G-OC-5 | Concurrency test (locking/idempotency) | ไม่มี duplicate/lost update |
| G-OC-6 | Legacy read-only query ให้ผลตรงกับ legacy | diff = 0 บนข้อมูลชุดทดสอบ |
| G-OC-7 | ไม่มี vendor-specific syntax ใน shared module | lint = 0 |
| G-OC-8 | DBA review + approval record | ครบ |

## 4. ความเสี่ยงที่เหลือ (ยอมรับไม่ได้ → ต้องแก้ก่อน cutover)

| Risk | เหตุผล |
|---|---|
| Empty string = NULL (ข้อ 4) | เปลี่ยน semantics ของธุรกิจ → data corruption เงียบ |
| BYTE vs CHAR length | ข้อความไทยใช้ 3 bytes/char → `VARCHAR2(100 BYTE)` เก็บได้ ~33 ตัวอักษร |
| DDL auto-commit | migration ล้มกลางทาง = schema ค้าง ต้องมี compensating script |
| `SKIP LOCKED` behavior | ถ้าใช้ไม่ได้ → duplicate processing (R-OP-03) |

## 5. ลำดับการทำ (ผูกกับ roadmap)

| Sprint | งาน migration |
|---|---|
| 0 | เลือก/ล็อก POC DB; สร้าง Flyway profiles; isolation CI |
| 1 | **Spike: Oracle compatibility ของ query สำคัญ 10 รายการ** (ทำทันที ไม่รอท้าย) |
| 2–3 | Portability hardening; lint rules; dual-profile CI (nightly) |
| 4 | Oracle sandbox setup (ต้องอนุมัติ) + schema `oracle` + compat suite |
| 5+ | ต่อ module: compat suite → approval → canary → cutover |

## 6. สิ่งที่ **ห้าม** ทำในขั้นนี้

- ❌ เชื่อมต่อ production Oracle
- ❌ รัน migration กับ legacy schema
- ❌ สร้าง/แก้ object ใน production
- ❌ ถือว่า "POC ผ่าน" = พร้อม cutover
