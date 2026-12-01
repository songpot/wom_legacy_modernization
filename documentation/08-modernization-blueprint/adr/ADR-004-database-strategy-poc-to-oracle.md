# ADR-004 (REVISED) — Database Strategy: POC ≠ Oracle, Production = Oracle

| | |
|---|---|
| **Status** | **APPROVED (revised)** — แทน ADR-004 ฉบับก่อน |
| **Date** | 2026-12-01 |
| **Supersedes** | ADR-004 ฉบับเดิม (ที่สรุปว่า "database เป้าหมายคือ Oracle เดิม เพียงอย่างเดียว") |
| **Related** | ADR-001, ADR-011, ADR-005 · `database/` ทุกไฟล์ |

---

## 1. Context

เอกสารเดิม (`05-architecture/03-target-architecture.md` ฉบับก่อน revise) ระบุว่า database เป้าหมายคือ **Oracle เดิม** เพียงอย่างเดียว ซึ่งทำให้:
- การพัฒนา/POC ต้องพึ่ง Production Oracle (ขัดกับข้อห้ามแตะ production)
- ไม่มีแรงกดดันให้เกิด portability layer → ผูกกับ Oracle syntax โดยไม่รู้ตัว
- ไม่มีสภาพแวดล้อมทดลองที่ปลอดภัยและ reproducible

การตัดสินใจล่าสุดกำหนดให้ **แยกสองช่วงชัดเจน**: POC ใช้ DB อื่น, Production ใช้ Oracle schema เดิม

## 2. Decision

### 2.1 POC Phase
| ประเด็น | ข้อกำหนด |
|---|---|
| Database | **ต้องไม่ใช่ Legacy Oracle** — ใช้ PostgreSQL (ข้อเสนอ; ดู `database/poc-database-evaluation.md`) |
| การเชื่อมต่อ | ❌ **ห้ามเชื่อมต่อ/แก้ไข Legacy Oracle ในทุกกรณีระหว่าง POC** |
| Schema | สร้างใหม่ clean-room ด้วย Flyway (`db/migration/poc`) — **ไม่ copy DDL จาก dump แบบ 1:1** |
| ข้อมูล | synthetic/seed data เท่านั้น — **ห้ามใช้ข้อมูล production/PII จริง** |
| ทางเลือกอื่น | ประเมิน MySQL/MariaDB, SQL Server, H2 (dev-only) ตามเกณฑ์ใน evaluation |
| เกณฑ์เลือก | development simplicity + migration feasibility ไป Oracle (รายละเอียดใน evaluation) |

### 2.2 Production Phase
| ประเด็น | ข้อกำหนด |
|---|---|
| Database | **Oracle** (schema เดิม `CAT_RTC_OM`) |
| ตารางเดิม | **ต้องคงอยู่** — ห้าม drop/rename |
| คอลัมน์/constraint/trigger/sequence/procedure เดิม | **ห้ามแก้ไข** เว้นแต่ได้รับอนุมัติชัดเจนเป็นรายกรณี |
| ตาราง/index ใหม่ | สร้างได้ **เมื่อผ่าน design review + approval** (`database/oracle-schema-change-approval-process.md`) |
| Naming | ตาม `database/oracle-object-naming-convention.md` |
| Migration | Flyway profile `oracle` + baseline; **ห้าม auto-DDL** |

### 2.3 หลักการที่ผูกทั้งสองช่วง
1. **Portability first** — business logic ไม่รู้จัก DB (ADR-011)
2. **POC passing ≠ Oracle compatible** — ต้องมี Oracle compatibility test เป็น gate แยก
3. **Database-specific adapter** อนุญาตเมื่อจำเป็น แต่ต้องมี test คู่กันทั้งสอง profile
4. **ห้าม uncontrolled native SQL** ใน business logic

## 3. Consequences

**Positive**
- ลดความเสี่ยงต่อ production ระหว่างพัฒนา
- บังคับให้เกิด abstraction ที่ทำให้ Oracle migration ตรวจสอบได้
- POC ทำได้เร็ว (container, ไม่ต้องรอ DBA/provisioning)

**Negative / Risks**
- **R-DB-01 (score 20):** ความต่าง SQL/datatype/locking/pagination อาจทำให้ POC ผ่านแต่ Oracle ไม่ผ่าน
- ต้องลงทุนใน compatibility test suite + dual-profile CI ตั้งแต่ต้น
- PostgreSQL-only features (JSONB, `ON CONFLICT`, `RETURNING`, `SERIAL`) **ห้ามใช้** ใน shared code

## 4. Non-negotiable rules (บังคับด้วย CI)

| Rule | การบังคับ |
|---|---|
| POC ไม่มี Oracle dependency | `poc-isolation-check`: fail ถ้าพบ `ojdbc`/`oracle.jdbc`/Oracle URL ใน POC profile |
| POC ไม่มี network path ไป Oracle | config validation + egress policy |
| ไม่มี auto DDL | `ddl-auto=validate` + Flyway only |
| ไม่มี PostgreSQL-only syntax ใน shared code | SQL lint + code review checklist |
| ทุก DDL ใหม่ต้องมี approval record | PR template + gate |

## 5. Alternatives considered

| ทางเลือก | เหตุผลที่ไม่เลือก |
|---|---|
| POC บน Oracle โดยตรง (schema แยก) | ต้อง provision/credential/network แตะ production infra; ขัดข้อห้าม; ช้า |
| POC บน H2 in-memory | ต่างจาก production เกินไป (แม้จะเร็ว) — ใช้ได้เฉพาะ unit test |
| เปลี่ยน production เป็น PostgreSQL | **ไม่อยู่ในอำนาจการตัดสินใจนี้** — schema/ระบบเดิมและข้อกำหนดองค์กรกำหนด Oracle |
| ใช้ Oracle XE ใน Docker | ยังถือเป็น Oracle; licensing/ขนาดจำกัด; ไม่ตอบเป้าหมาย "ไม่ผูกกับ Oracle ระหว่าง POC" (แต่ใช้เป็น **compatibility sandbox** ได้ — ดู test plan) |

## 6. Verification & gates

| Gate | เกณฑ์ |
|---|---|
| G1 (ทุก PR) | `poc-isolation-check` + ArchUnit + unit/integration บน POC DB |
| G2 (ก่อน merge feature) | SQL compatibility lint ผ่าน (ไม่มี vendor-specific syntax) |
| G3 (ก่อน cutover module) | Oracle compatibility suite ผ่านบน **Oracle sandbox** (ไม่ใช่ production) |
| G4 (ก่อน production) | DBA review + approval record + rollback plan |

## 7. References

- `database/poc-database-evaluation.md`
- `database/poc-to-oracle-migration-strategy.md`
- `database/database-portability-design.md`
- `database/oracle-compatibility-test-plan.md`
- `migration/migration-risks.md`
