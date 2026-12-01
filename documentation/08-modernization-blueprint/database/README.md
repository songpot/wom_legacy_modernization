# Database Deliverables

| ไฟล์ | เนื้อหา |
|---|---|
| [`poc-database-evaluation.md`](poc-database-evaluation.md) | ประเมินตัวเลือก POC DB + ข้อเสนอ |
| [`poc-to-oracle-migration-strategy.md`](poc-to-oracle-migration-strategy.md) | กลยุทธ์ POC → Oracle |
| [`database-portability-design.md`](database-portability-design.md) | ออกแบบ portability (abstraction, dialect) |
| [`sql-compatibility-matrix.md`](sql-compatibility-matrix.md) | ตารางเทียบ SQL feature PG ↔ Oracle |
| [`data-type-mapping.md`](data-type-mapping.md) | mapping ชนิดข้อมูล |
| [`database-migration-strategy.md`](database-migration-strategy.md) | กลยุทธ์ migration (Flyway, profiles, baseline) |
| [`oracle-object-naming-convention.md`](oracle-object-naming-convention.md) | naming convention สำหรับ object ใหม่ |
| [`oracle-schema-change-approval-process.md`](oracle-schema-change-approval-process.md) | กระบวนการอนุมัติแก้ schema |
| [`table-to-module-ownership-matrix.md`](table-to-module-ownership-matrix.md) | **write ownership matrix** (preliminary) |
| [`connection-and-pooling-strategy.md`](connection-and-pooling-strategy.md) | connection/pooling |
| [`oracle-performance-and-index-strategy.md`](oracle-performance-and-index-strategy.md) | index/performance |
| [`oracle-compatibility-test-plan.md`](oracle-compatibility-test-plan.md) | แผนทดสอบ compatibility |

## หลักการร่วม

1. **POC ไม่แตะ Oracle legacy** (ADR-004)
2. **Production = Oracle schema เดิม**, object เดิมห้ามแก้โดยไม่อนุมัติ
3. **ตาราง/index ใหม่ต้องอนุมัติ + naming convention**
4. **ห้าม auto schema update**
5. เอกสารทั้งหมดอ้างอิง schema ที่มีหลักฐานจาก `06-database/` (29 ตารางใน dump) — ส่วนที่ไม่มีหลักฐานถูกทำเครื่องหมาย UNKNOWN
