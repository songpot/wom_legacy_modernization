# Database Cutover Readiness

| | |
|---|---|
| **Purpose** | เกณฑ์และขั้นตอนพิสูจน์ว่าการโอน write ownership + cutover ระดับฐานข้อมูลปลอดภัยและย้อนกลับได้ |
| **Scope** | schema `CAT_RTC_OM` — ตารางที่ module ใหม่จะเป็นเจ้าของ, expand/contract migration, reconciliation, rollback |
| **Evidence / Source** | `database/legacy-writer-inventory.md`, `database/credit-data-lineage-and-source-of-truth.md`, `database/table-to-module-ownership-matrix.md`, `migration/cutover-and-reconciliation.md`, `database/oracle-schema-change-approval-process.md`, ADR-009/011/020 |
| **Decision / Recommendation** | **ห้าม cutover ตารางใดก่อนผ่าน Gate DB-1…DB-8 ครบ** และห้ามใช้ schema change แบบ destructive ในรอบเดียวกับ code |
| **Status** | `NOT_READY` — ติด CLR-032/040/056 (owner + hidden writer) |
| **วันที่** | 2026-12-02 |
| **Related** | ADR-020, ADR-011, `migration/cutover-and-reconciliation.md`, `deployment/24x7-high-availability-and-disaster-recovery.md` |

> 📌 **ไม่ซ้ำกับเอกสารอื่น:**
> `migration/cutover-and-reconciliation.md` = ขั้นตอน cutover ระดับ **module/ระบบ**
> `database/database-migration-strategy.md` = กลยุทธ์ migration (POC → Oracle)
> เอกสารนี้ = **readiness gate + หลักฐานระดับฐานข้อมูล** ที่ต้องมีก่อนอนุญาตให้ระบบใหม่เขียนตารางจริง

---

## 1. ข้อเท็จจริงที่กำหนดเกณฑ์ (จาก Phase 3)

| ข้อเท็จจริง | หลักฐาน | ผลต่อ cutover |
|---|---|---|
| `CUSTOMER` ถูกเขียนโดย 2 UI PHP | `customer.php`, `process_credit.php` (decoded) | ถ้าไม่ปิดทั้งคู่ = dual write |
| Java ไม่เขียน `CUSTOMER` | grep `com/` = 0 | การโอน `CUSTOMER` ไม่กระทบ SOAP path |
| `SUB_CREDIT_LIMIT` เขียนโดย Java เท่านั้น | `InsertEvent.LogCreditLimitEvent` | ถ้า `credit` module จะเขียน ต้องปิด event tap หรือโอน |
| `NORMALISED_EVENT` มี 3 writer + DDL job | `InsertEvent`, `adjustment_sms.php`, `maintain_partition.php` | cutover ตารางนี้ซับซ้อนที่สุด |
| PHP ไม่มี transaction boundary | `process_credit.php` (decoded) | ข้อมูลอาจ partial อยู่แล้วก่อน cutover → ต้อง reconcile ก่อน |
| `SUB_CREDIT_LIMIT` ไม่มี PK | dump | duplicate มีอยู่ได้ → reconciliation ต้องทน duplicate |
| มี trigger/scheduler ที่ยังไม่ยืนยัน | ไม่พบใน source | **hidden writer** (CLR-056) |

---

## 2. Gate DB-1…DB-8 (บังคับใช้ต่อตาราง)

| Gate | Requirement | Evidence ที่ต้องมี | Owner | Blocking |
|---|---|---|---|---|
| **DB-1** | Writer ครบ 100% (application + trigger + job + external) | `legacy-writer-inventory.md` + `DBA_TRIGGERS` + `DBA_SCHEDULER_JOBS` + grants | DBA + Architect | ✅ |
| **DB-2** | Owner อนุมัติ (CAP/WO/RD/TX) | approval record ต่อตาราง | Business + Architect | ✅ |
| **DB-3** | DB privilege เปลี่ยนจริง (least privilege) | `DBA_TAB_PRIVS` before/after | DBA | ✅ |
| **DB-4** | legacy write path ถูกปิดจริง (ไม่ใช่แค่แก้โค้ด) | test: legacy เขียนแล้ว error | Dev + DBA | ✅ |
| **DB-5** | Schema change ผ่าน expand/contract + approval | DDL record + approval | DBA | ✅ |
| **DB-6** | Reconciliation baseline = 0 diff (N รอบติดกัน) | reconciliation report | Dev + Ops | ✅ |
| **DB-7** | Rollback ทดสอบแล้ว (grant คืน + route คืน) | rollback test log | Dev + DBA | ✅ |
| **DB-8** | Backup/restore point ยืนยันก่อน cutover | ผล restore test | DBA | ✅ |

> ❗ ถ้า DB-1 ไม่ผ่าน = **ห้ามเริ่ม DB-3** เพราะอาจ revoke สิทธิ์ของ writer ที่ไม่รู้จัก

---

## 3. Expand/Contract Pattern (สำหรับ schema change ทุกครั้ง)

```
Phase 1 EXPAND   : เพิ่ม object ใหม่ (table/column/index) — ไม่แตะของเดิม
                   → code เก่ายังทำงาน, code ใหม่ยังไม่เขียน
Phase 2 MIGRATE  : backfill + dual-read (ห้าม dual write)
Phase 3 SWITCH   : code ใหม่เขียน object ใหม่ (feature flag)
Phase 4 CONTRACT : เลิกใช้ของเดิม + ลบ (รอบถัดไป, หลัง soak)
```

| กฎ | รายละเอียด |
|---|---|
| E-1 | ห้าม DROP/RENAME ในรอบเดียวกับ deploy code |
| E-2 | ห้าม `NOT NULL` โดยไม่มี default บนตารางที่มีข้อมูล |
| E-3 | Index ใหม่ต้องมี plan ก่อน/หลัง (บน sandbox) |
| E-4 | ทุก DDL ต้องระบุ downtime ที่ต้องใช้ (ถ้ามี) และได้รับการอนุมัติ |
| E-5 | Rollback ของ DDL = forward fix (ไม่ใช่ DROP ย้อนหลัง) |

---

## 4. Readiness ต่อตาราง (สถานะปัจจุบัน)

| Table | DB-1 | DB-2 | DB-3 | DB-4 | DB-5 | DB-6 | DB-7 | DB-8 | สถานะ |
|---|---|---|---|---|---|---|---|---|---|
| `CUSTOMER` | ⛔ (need CLR-056) | ⛔ CLR-032 | — | — | — | — | — | — | **NOT_READY** |
| `SUB_CREDIT_LIMIT` | 🟡 (Java only, ยืนยันแล้ว) | 🟡 CLR-040 | — | — | — | — | — | — | **NOT_READY** |
| `CREDIT_HISTORY` | ✅ (PHP 1 writer) | 🟡 | — | — | — | — | — | — | **NOT_READY** |
| `CREDIT_SEARCH` | ✅ (PHP 1 writer) | 🟡 | — | — | — | — | — | — | **NOT_READY** |
| `PAYMENT` | ✅ (2 PHP writers) | 🟡 | — | — | — | — | — | — | **NOT_READY** |
| `NORMALISED_EVENT` | ⛔ (3 writer + DDL) | ⛔ | — | — | — | — | — | — | **NOT_READY** |
| `HLR_VALIDITY` | ✅ (Java 1) | 🟡 | — | — | — | — | — | — | **NOT_READY** |
| `SCG` / `PCF` | ⛔ (object type UNKNOWN — CLR-048) | ⛔ | — | — | — | — | — | — | **NOT_READY** |
| `ATTACH_HISTORY` | ✅ (2 PHP) | 🟡 | — | — | — | — | — | — | **NOT_READY** |
| reference tables (`REFERENCE_*`, `SERVICE_TYPE`, `MENU`, …) | ⛔ (owner ไม่รู้ — CLR-057) | ⛔ | — | — | — | — | — | — | **NOT_READY** |

> ทุกตารางยัง `NOT_READY` — เป็นสถานะที่ถูกต้องของ Phase 3 (ห้ามประกาศพร้อมโดยไม่มีหลักฐาน)

---

## 5. Reconciliation Design

| งาน | วิธี | ความถี่ | เกณฑ์ผ่าน |
|---|---|---|---|
| Row count diff | เทียบ count ต่อตาราง/partition | รายวัน | 0 (หรืออธิบายได้) |
| Key diff | anti-join ด้วย key หลัก | รายวัน | 0 |
| Column checksum | hash ต่อ column group | รายวัน | 0 (ยกเว้น column ที่ระบบใหม่เป็นเจ้าของ) |
| Credit consistency | เทียบ `CUSTOMER` credit columns กับตารางที่ module ใหม่ใช้ | รายวัน | 0 divergence |
| Orphan check | `ATTACH_HISTORY` ไม่มี FK | รายวัน | ไม่มีใหม่ |
| Duplicate check | `SUB_CREDIT_LIMIT` (ไม่มี PK) | รายวัน | จำนวนไม่เพิ่ม |

**กติกา:** reconciliation ต้อง **read-only** ต่อทั้งสองฝั่ง และห้ามแก้ข้อมูลอัตโนมัติ — ถ้าพบ diff → alert + manual review

---

## 6. Rollback Matrix

| ระดับ | วิธี | ข้อจำกัด |
|---|---|---|
| Write ownership | คืน grant ให้ legacy + ปิด flag ของ new | ต้องทดสอบล่วงหน้า (DB-7) |
| Data | **ไม่ rollback** — compensating + reconcile | ต้องรู้ว่า new เขียนอะไรไปแล้ว |
| Schema | forward fix (expand ใหม่) | ห้าม DROP ย้อนหลัง |
| Module routing | คืน legacy path | ตาม `migration/ui-coexistence-architecture.md` §9 |

---

## 7. ตาราง Procedure / Sequence / Trigger (สิ่งที่ต้องยืนยัน)

| Object | หลักฐาน | สถานะ |
|---|---|---|
| `MY_NEXTVAL('NORMALISED_EVENT')` | `InsertEvent.java` (`{? = call MY_NEXTVAL(?)}`) | ต้องยืนยัน signature/concurrency (DBA-Q-16) |
| `GET_NEW_SEQ_VAL_P ?,?` | `getsequence.php` | ต้องยืนยันว่ามีจริง (UNK-016) |
| `SEQ` table | ใช้โดย `getsequence.php` | ต้องรู้ concurrency (DBA-Q-05) |
| Triggers | ไม่พบใน source | **UNKNOWN** (CLR-056) |
| PK/FK | พบ PK 5 ตาราง (CUSTOMER, CREDIT_HISTORY, REFERENCE_TYPE, SEQ, SERVICE_TYPE) | ต้องยืนยัน FK ทั้งหมดจาก DBA |
| Indexes | dump มี 44 statement (index/PK) | ต้องได้รายการจริงจาก DBA |

---

## 8. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| CLR-032 | owner ของ `CUSTOMER` | Business + Architect | **BLOCKING** |
| CLR-040 | source of truth ของ credit | Business + DBA | **BLOCKING** |
| CLR-048 | `SCG`/`PCF` object type | DBA | OPEN |
| CLR-056 | trigger/scheduler/grant ที่มีอยู่ | DBA | **BLOCKING** |
| CLR-057 | owner ของ master data | Business + DBA | OPEN |
| CLR-019 | retention ของ event/audit | Compliance | OPEN |
| CLR-027 | ผู้อนุมัติ schema change + SLA | DBA + Change Mgmt | OPEN |

---

## 9. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| revoke สิทธิ์ผิด → legacy ล่ม | **High** | DB-1 ครบก่อน + rollback grant |
| hidden writer (trigger/job) เขียนทับ | **High** | DB-1 + DBA audit |
| dual write ระหว่าง canary | **High** | flag default legacy + DB-4 |
| reconciliation ไม่ทันข้อมูลโต | Medium | partition-aware query + index |
| DDL lock บนตารางใหญ่ (`NORMALISED_EVENT`) | **High** | ต้องมี downtime window จากธุรกิจ (CLR-028) |

---

## 10. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | ทุกตารางใน scope มีสถานะใน §4 และเหตุผล |
| AC-2 | Gate DB-1…DB-8 ถูกใช้อ้างใน change record ทุกครั้ง |
| AC-3 | reconciliation job มีอยู่จริงและรันได้ (บน POC ก่อน) |
| AC-4 | rollback test ผ่านก่อน canary |
| AC-5 | ไม่มีตารางใดถูกประกาศพร้อมโดยไม่มีหลักฐาน |

---

## 11. Related Documents

- `database/legacy-writer-inventory.md` — ใครเขียนอะไร
- `database/credit-data-lineage-and-source-of-truth.md` — credit ambiguity
- `database/table-to-module-ownership-matrix.md` — ownership 4 มิติ
- `database/oracle-schema-change-approval-process.md` — approval
- `database/oracle-dba-request-package.md` §7 — คำขอข้อมูล DBA
- `migration/cutover-and-reconciliation.md` — cutover ระดับ module
- ADR-020 — write ownership transfer
