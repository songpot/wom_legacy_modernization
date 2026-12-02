# Database Deliverables

| ไฟล์ | เนื้อหา |
|---|---|
| [`poc-database-evaluation.md`](poc-database-evaluation.md) | ประเมิน POC DB (PostgreSQL = **candidate**) |
| [`poc-to-oracle-migration-strategy.md`](poc-to-oracle-migration-strategy.md) | กลยุทธ์ POC → Oracle |
| [`database-portability-design.md`](database-portability-design.md) | repository/port + dialect |
| [`sql-compatibility-matrix.md`](sql-compatibility-matrix.md) | **Database & SQL Compatibility Matrix** (engine + syntax) |
| [`data-type-mapping.md`](data-type-mapping.md) | mapping datatype |
| [`database-migration-strategy.md`](database-migration-strategy.md) | Flyway profiles, ห้าม auto-DDL |
| [`oracle-object-naming-convention.md`](oracle-object-naming-convention.md) | naming ของ object ใหม่ |
| [`oracle-schema-change-approval-process.md`](oracle-schema-change-approval-process.md) | approval workflow (C0–C3) |
| [`table-to-module-ownership-matrix.md`](table-to-module-ownership-matrix.md) | **ownership 4 มิติ** + column-level analysis |
| [`connection-and-pooling-strategy.md`](connection-and-pooling-strategy.md) | pool sizing/roles |
| [`oracle-performance-and-index-strategy.md`](oracle-performance-and-index-strategy.md) | index/plan บน Oracle |
| [`oracle-compatibility-test-plan.md`](oracle-compatibility-test-plan.md) | compatibility suite |
| [`oracle-dba-request-package.md`](oracle-dba-request-package.md) | **คำขอ DBA** (env, สิทธิ์, NLS, driver, data) |

## หลักการ

1. **POC ไม่แตะ Oracle legacy** (ADR-004) — บังคับด้วย CI
2. **Oracle = production target** (schema เดิม)
3. **New object ต้องอนุมัติ** (C1/C2) ก่อนสร้าง
4. **Ownership 4 มิติ** — CAP ≠ WO (ADR-009)
5. **ไม่มีความเข้ากันได้ที่ยังไม่ทดสอบ** (ADR-013)

## Phase 3 additions (2026-12-02)

| ไฟล์ | เนื้อหา |
|---|---|
| [`legacy-writer-inventory.md`](legacy-writer-inventory.md) | ใครเขียนตารางอะไร + hidden writer |
| [`credit-data-lineage-and-source-of-truth.md`](credit-data-lineage-and-source-of-truth.md) | 4 write paths + hypothesis (ยังไม่ตัดสิน SoT) |

`oracle-dba-request-package.md` เพิ่ม §7 (writer audit, credit sample, NLS/JDBC, backup/restore, DBA-Q-13…22)

### รอบสอง — Gap Closure (2026-12-02)

| ไฟล์ | เนื้อหา |
|---|---|
| [`database-cutover-readiness.md`](database-cutover-readiness.md) | Gate DB-1…DB-8, expand/contract, reconciliation, rollback |

> ทุกตารางยังเป็น **NOT_READY** จนกว่า CLR-032/040/056 จะปิด
