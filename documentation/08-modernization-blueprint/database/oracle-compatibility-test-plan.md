# Oracle Compatibility Test Plan

> **จุดประสงค์:** พิสูจน์ว่าระบบที่พัฒนา/ทดสอบบน POC DB (PostgreSQL) ทำงานถูกต้องบน Oracle
> **หลักการ:** POC ผ่าน ≠ Oracle compatible → ต้องมีชุดทดสอบแยกที่รันบน Oracle sandbox

## 1. Environment

| Environment | Database | ใช้เมื่อ | ข้อห้าม |
|---|---|---|---|
| `poc` | PostgreSQL (container) | ทุก PR | — |
| `oracle-sandbox` | Oracle non-prod (XE/Free/dev instance ที่อนุมัติ) | nightly + ก่อน cutover | ❌ ห้ามเป็น production |
| `oracle-prod` | Oracle production | หลังอนุมัติ + window | ❌ ห้ามใช้ทดสอบ |

> การได้ `oracle-sandbox` ต้องอนุมัติ (CLR-014/CLR-023)

## 2. Test Suite

| Suite | รายการ | เกณฑ์ผ่าน |
|---|---|---|
| **OC-S1 Schema** | Flyway `oracle` profile apply จาก schema เปล่า + จาก schema legacy จำลอง | 100% success, ไม่มี object ซ้ำ |
| **OC-S2 Round-trip** | CRUD ต่อ entity ทุกตัว | ข้อมูลกลับมาตรง (รวมภาษาไทย) |
| **OC-S3 Datatype** | ตัวเลข precision/scale, วันที่/เวลา/timezone, null vs empty string | ตรง 100% |
| **OC-S4 Query equivalence** | 20 query สำคัญ (hot path + dashboard) | ผลตรงกับ PG บน dataset เดียวกัน |
| **OC-S5 Pagination/sorting** | ทุก list endpoint | ลำดับถูกต้อง, `NULLS` behavior ตรง |
| **OC-S6 Concurrency** | claim job, idempotency, optimistic lock | ไม่มี duplicate/lost update |
| **OC-S7 Transaction** | rollback, isolation, deadlock retry | ตามที่ออกแบบ |
| **OC-S8 Batch** | bulk insert/update | ปริมาณ/เวลาตามเกณฑ์ |
| **OC-S9 Sequence** | id generation ภายใต้ concurrency | ไม่มี id ซ้ำ/ข้ามเกิน |
| **OC-S10 Legacy read** | อ่านตาราง legacy ให้ผลตรงกับ legacy app | diff = 0 |
| **OC-S11 Perf** | 10 hot path | p95 ตาม SLO |
| **OC-S12 Error mapping** | exception translation (`ORA-xxxxx`) | error ที่ผู้ใช้เห็นถูกต้อง ไม่ leak |

## 3. Test Data

| ข้อกำหนด | รายละเอียด |
|---|---|
| แหล่งข้อมูล | **synthetic เท่านั้น** (ห้ามข้อมูล production/PII) |
| ปริมาณ | ≥100k rows ตารางหลัก, ≥1M `NORMALISED_EVENT` (เพื่อทดสอบ plan) |
| ลักษณะ | มีภาษาไทย, ค่า null, ค่าขอบ (0, ค่าสูงสุด), วันที่หลาย timezone |
| Reproducibility | seed script versioned + seed = deterministic |
| การ anonymize | ถ้าต้องใช้ข้อมูลจริง (อนาคต) ต้องผ่าน approval + masking |

## 4. Automation

```yaml
# pseudo CI (nightly)
oracle-compat:
  schedule: nightly
  services: [pg, oracle-sandbox(external)]
  steps:
    - run: mvn -Ppoc verify                       # PG
    - run: mvn -Poracle verify -Dgroups=compat    # Oracle sandbox
    - run: ./scripts/sql-lint.sh                  # vendor-specific syntax
    - run: ./scripts/compare-queries.sh           # OC-S4 equivalence
  gate: fail_if_any_skip
```

**Important:** `fail_if_any_skip` — ห้ามให้ test ถูก skip เงียบ ๆ (เช่น ไม่มี Oracle credential) มิฉะนั้นจะเข้าใจผิดว่าผ่าน

## 5. Acceptance (Exit Criteria ก่อน cutover ต่อ module)

| # | เกณฑ์ |
|---|---|
| 1 | OC-S1…S12 ผ่าน 100% (ไม่มี skip) |
| 2 | SQL lint = 0 violations |
| 3 | Query equivalence diff = 0 |
| 4 | Perf อยู่ใน SLO |
| 5 | DBA review + approval record |
| 6 | Rollback plan ทดสอบแล้วบน sandbox |
| 7 | Reconciliation script พร้อม + ผลทดสอบเป็น 0 diff |

## 6. ความเสี่ยงที่ต้องจับตาเป็นพิเศษ

| Risk | Test ที่ครอบ |
|---|---|
| empty string = NULL | OC-S3 |
| `VARCHAR2 BYTE` กับภาษาไทย | OC-S2/S3 |
| `SKIP LOCKED` ไม่มี/ต่าง | OC-S6 |
| DDL auto-commit | OC-S1 (partial failure scenario) |
| Plan เปลี่ยนเพราะ index ต่าง | OC-S11 |
| Boolean/number mapping | OC-S2 |

## 7. สิ่งที่ยังทำไม่ได้ใน Phase นี้ (ต้องรอ)

- ❌ รัน test บน Oracle จริง — ยังไม่มี environment/credential (CLR-014/023)
- ✅ ออกแบบ suite + script structure ได้ (เอกสารนี้)

> การรายงานผล: ต้องแยก "ผ่านบน POC" กับ "ผ่านบน Oracle" อย่างชัดเจน — ห้ามสรุปรวม
