# Spike 2 — POC Database (PostgreSQL Candidate)

| | |
|---|---|
| **Purpose** | ประเมิน PostgreSQL ในฐานะ POC database candidate ด้วยเกณฑ์ที่วัดได้ ก่อน finalize engine |
| **Scope** | POC DB เท่านั้น — **ไม่เชื่อมต่อ Oracle legacy**, synthetic data 100% |
| **Evidence / Source** | `database/poc-database-evaluation.md` (คะแนน 4.65 vs MySQL 4.15, SQL Server 3.15), `database/sql-compatibility-matrix.md`, `database/data-type-mapping.md`, ADR-004/011/013, `credit-poc-specification.md` |
| **Decision / Recommendation** | PostgreSQL ยังเป็น **CANDIDATE** — finalize ได้หลัง spike นี้ผ่าน + Credit CRUD POC รันได้ |
| **Status** | **`NOT_EXECUTED`** |
| **วันที่** | 2026-12-02 |
| **Related** | ADR-004, ADR-011, ADR-013, `database/poc-database-evaluation.md`, `database/portability-design`, `credit-poc-specification.md`, `technical-spikes/spike-poc-isolation.md` |

> ❗ **"PostgreSQL POC ผ่าน" ≠ "Oracle compatible"** (ADR-004 P-8, ADR-013) — ต้องมี Oracle compatibility suite แยก

---

## 1. สมมติฐานที่ต้องทดสอบ

| ID | สมมติฐาน | ถ้าผิด → ผล |
|---|---|---|
| H-1 | PostgreSQL รองรับ data type ที่ map จาก Oracle ทั้งหมดใน POC scope | ต้องปรับ model/POC spec |
| H-2 | Query ที่ business ต้องใช้ เขียนแบบ portable ได้ | ต้องมี dialect-specific path |
| H-3 | Transaction/locking semantics เพียงพอต่อ credit update | ต้องออกแบบ concurrency ใหม่ |
| H-4 | Sequence/identity ทำงานเทียบเท่า `MY_NEXTVAL` | id generation เปลี่ยน |
| H-5 | Flyway + Testcontainers พร้อมใช้ | ต้องเปลี่ยนเครื่องมือ |
| H-6 | Performance เพียงพอต่อการทดสอบ POC (ไม่ใช่ production sizing) | POC จะช้า/หลอก |

---

## 2. Test Matrix

| # | หัวข้อ | สิ่งที่ทดสอบ | เกณฑ์ผ่าน | ผล |
|---|---|---|---|---|
| DT-1 | Data type mapping | `NUMBER(17,2)`→`NUMERIC(17,2)`, `VARCHAR2(n)`→`VARCHAR(n)`, `DATE` (ไม่มีเวลา)→`DATE`, `TIMESTAMP`, `CLOB`/`BLOB` | ค่าตรงกัน รวม rounding | `PENDING` |
| DT-2 | NULL vs empty string | พฤติกรรม `''` ใน Oracle = NULL | POC ต้องไม่ใช้ `''` แทน NULL (ADR-013) | `PENDING` |
| SQL-1 | Pagination | `TOP 100` (legacy bridge) vs `LIMIT` | ระบุ wrapper ที่ให้ผลเท่ากัน | `PENDING` |
| SQL-2 | Date/time functions | `sysdate`, `trunc`, `to_date` | ระบุ mapping ต่อฟังก์ชัน | `PENDING` |
| SQL-3 | String functions | `nvl`, `decode`, `substr`, `instr` | mapping + test | `PENDING` |
| SQL-4 | Analytic/window | query ของ event dashboard | รันได้ + ผลตรง | `PENDING` |
| SEQ-1 | Sequence | `MY_NEXTVAL('NORMALISED_EVENT')` เทียบเท่า | monotonic + concurrency-safe | `PENDING` |
| TX-1 | Isolation | credit update 2 users พร้อมกัน | optimistic lock (version) ทำงาน | `PENDING` |
| TX-2 | Rollback | audit ล้มเหลว → rollback ทั้งหมด | ไม่มี partial write | `PENDING` |
| LK-1 | Locking | row lock vs legacy behavior | ไม่เกิด deadlock ใน flow ปกติ | `PENDING` |
| PF-1 | Performance baseline | CRUD + search บน 10k synthetic rows | latency ยอมรับได้สำหรับ POC | `PENDING` |
| MG-1 | Flyway | migrate POC schema ตั้งแต่ศูนย์ | clean migrate + validate | `PENDING` |
| MG-2 | Testcontainers | start/stop ใน CI | test suite เขียว | `PENDING` |
| OR-1 | Oracle migration path | DDL ที่ generate ไป Oracle ได้ (syntax lint) | ระบุ blocker ต่อตาราง | `PENDING` |

> **ห้าม**ใช้ผล PF-1 เป็น production sizing

---

## 3. วิธีทำ

| ขั้น | รายละเอียด |
|---|---|
| 1 | สร้าง POC schema จาก `credit-poc-specification.md` §3 (ไม่ใช่ schema legacy) |
| 2 | โหลด synthetic data ≥ 10,000 records |
| 3 | รัน test matrix (§2) ทุกข้อ บันทึกผล + log |
| 4 | ทำ DDL lint ไป Oracle syntax (ไม่รันบน Oracle) |
| 5 | สรุปว่า candidate ผ่าน/ไม่ผ่าน + ข้อจำกัด |

**ห้าม:** ต่อ Oracle legacy จาก POC environment (ดู `spike-poc-isolation.md`)

---

## 4. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | DT-1/DT-2/SQL-1…4/SEQ-1/TX-1…2/MG-1…2 ผ่านครบ |
| AC-2 | มีตาราง mapping ที่ระบุ "portable" vs "dialect-specific" |
| AC-3 | ระบุ Oracle blockers ที่รู้แล้ว (ไม่ปิดบัง) |
| AC-4 | ผลถูกบันทึก + link ใน ADR-004 (revise) |
| AC-5 | ไม่มีข้อความอ้างว่า Oracle compatible |

---

## 5. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| ADR-004 | finalize engine หลัง POC | Architect | OPEN |
| CLR-003 | `CREDIT_LIMIT_TYPE` semantics (กระทบ model) | Business | OPEN |
| CLR-033 | สกุลเงิน | Business | OPEN |
| — | ใครเป็นเจ้าของ spike | Eng Mgmt | **UNKNOWN** |
| — | CI runner รองรับ Testcontainers หรือไม่ | Platform | **UNKNOWN** |

---

## 6. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| POC ผ่านแล้วทีมเข้าใจว่า Oracle ผ่าน | **High** | ADR-013 + ข้อความเตือนทุกเอกสาร |
| เลือก engine จากคะแนนโดยไม่มี test | High | spike นี้เป็น gate |
| Testcontainers ใช้ไม่ได้ใน CI องค์กร | Medium | ตรวจก่อน Sprint 0 |
| POC model ถูกใช้เป็น production model | High | ระบุชัดว่า simplified |

---

## 7. Related Documents

- `database/poc-database-evaluation.md` — เหตุผลของ candidate
- `database/sql-compatibility-matrix.md` — SQL ที่ต้อง map
- `database/data-type-mapping.md` — type mapping
- `credit-poc-specification.md` — POC schema/scope
- `technical-spikes/spike-poc-isolation.md` — isolation
- ADR-004, ADR-011, ADR-013
