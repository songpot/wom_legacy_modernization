# Database Migration Strategy

> ครอบคลุม: Flyway profiles, baseline, การนำ schema ใหม่เข้า Oracle (หลังอนุมัติ), และข้อห้าม

## 1. เครื่องมือและ Profiles

| Profile | Location | Database | ใช้ใน |
|---|---|---|---|
| `poc` | `db/migration/poc` | PostgreSQL | local, CI, POC |
| `oracle` | `db/migration/oracle` | Oracle (sandbox/prod) | nightly, sandbox, prod (หลังอนุมัติ) |

```
src/main/resources/db/migration/
├── poc/
│   ├── V1__baseline_schema.sql
│   ├── V2__credit_tables.sql
│   └── V100__seed_reference_data.sql      (synthetic)
└── oracle/
    ├── V1__baseline_legacy_schema.sql      (baseline = ระบุว่า legacy มีอยู่แล้ว)
    ├── V2__new_objects_credit.sql          (เฉพาะ object ใหม่ที่อนุมัติ)
    └── V100__seed_reference_data.sql
```

## 2. กฎ Flyway (บังคับ)

| # | กฎ |
|---|---|
| M-1 | `spring.jpa.hibernate.ddl-auto = validate` ในทุก env ที่มี DB จริง |
| M-2 | ห้าม `clean` บน database ที่ไม่ใช่ local/CI |
| M-3 | ทุก migration ต้อง idempotent หรือมี guard (Oracle DDL auto-commit → ต้องออกแบบให้รันซ้ำได้) |
| M-4 | ทุก migration ต้องมี rollback script (`.rollback.sql`) หรือ compensating migration ที่ทดสอบแล้ว |
| M-5 | ห้ามแก้ migration ที่ apply แล้ว — ต้องสร้าง version ใหม่ |
| M-6 | Migration ที่แตะตาราง **legacy** ต้องมี approval record แนบ (แม้เป็น index ใหม่) |
| M-7 | Migration ต้องมี checksum review โดย DBA ใน PR |
| M-8 | Production migration รันผ่าน pipeline (ไม่รันมือ) + มี backup/restore point |

## 3. Oracle Baseline Strategy

เพราะ production มี schema เดิมอยู่แล้ว:

| ขั้น | รายละเอียด |
|---|---|
| B-1 | กำหนด `baselineVersion` = สถานะ schema ที่ DBA ยืนยัน ณ วันเริ่ม |
| B-2 | `flyway.baselineOnMigrate=true` **เฉพาะ** environment ที่ schema มีอยู่แล้ว |
| B-3 | migration แรกใน `oracle` = **no-op / metadata only** (ไม่สร้างตารางเดิมซ้ำ) |
| B-4 | object ใหม่ทั้งหมดเริ่มที่ V2 ขึ้นไป |
| B-5 | ทุก object ใหม่ต้องมี script ที่ **rollback ได้** (drop object ที่สร้างเองเท่านั้น) |

## 4. การนำ Object ใหม่เข้า Production (process)

```mermaid
flowchart LR
    A[Design\nnew table/index] --> B[Naming + review\nnaming convention]
    B --> C[PR + Flyway script\n+ rollback]
    C --> D{DBA review\napproval}
    D -- reject --> A
    D -- approve --> E[Oracle sandbox\ntest migration]
    E --> F[UAT]
    F --> G[Production window\n+ backup]
    G --> H[Verify + record\napproval id]
```

- ทุก object ต้องมี **approval record** (ดู `oracle-schema-change-approval-process.md`)
- ห้ามแก้ object เดิม (rename/drop/alter column) เว้นแต่มี explicit approval + migration plan + rollback

## 5. ข้อห้าม (Hard limits)

| ❌ | เหตุผล |
|---|---|
| รัน migration กับ legacy schema ในงานนี้ | Safety restriction |
| ใช้ `ddl-auto=update` | ควบคุมไม่ได้, อันตรายกับ legacy |
| Auto-generate DDL จาก entity ไป production | จะสร้าง/แก้ object โดยไม่ตั้งใจ |
| Copy dump `ATLANTA_OPERATOR.sql` ไปรัน | มี `DROP TABLE` (SEC-023) |
| Migration ที่อ่าน/เขียนข้อมูล production ระหว่าง POC | ขัด ADR-004 |

## 6. Data Migration (ถ้ามี)

| ประเภท | แนวทาง |
|---|---|
| Reference data (lookup) | seed ผ่าน versioned script + review ค่า |
| Master data (customer) | **ไม่ migrate** — ใช้ข้อมูลเดิมในตาราง legacy (ระบบใหม่อ่าน) |
| ข้อมูลใหม่ (audit, config, outbox) | สร้างใหม่ ไม่ migrate |
| ไฟล์แนบ | ค่อย ๆ ย้ายไป object storage (dual-read ช่วงเปลี่ยน) — ต้องอนุมัติ |

> การ migrate ข้อมูลจริงไม่ใช่ scope ของ Phase 2 (blueprint)

## 7. Verification

- CI: `flyway:validate` + `flyway:info` ต้องผ่าน
- Test: apply migration บน DB เปล่า (PG) และบน Oracle sandbox ที่มี schema legacy จำลอง
- Test: rollback script คืนสภาพได้ (บน sandbox)
- Review: DBA sign-off ทุก script ที่แตะ legacy
