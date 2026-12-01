# Oracle Schema Change Approval Process

> บังคับกับ **ทุก** การเปลี่ยนแปลง object ใน Production Oracle
> หลักการ: **ไม่มี DDL ใดเข้า production โดยไม่มี approval record**

## 1. ประเภทการเปลี่ยนแปลง (Change Class)

| Class | ตัวอย่าง | ผู้อนุมัติ | SLA |
|---|---|---|---|
| **C0** | อ่าน metadata เท่านั้น (read-only) | DBA (inform) | 1 วัน |
| **C1** | **สร้าง object ใหม่** (table/index/sequence/view) ที่ไม่กระทบของเดิม | DBA + Architect | 2–3 วัน |
| **C2** | เพิ่ม index บนตาราง **legacy** | DBA + App Owner | 3–5 วัน |
| **C3** | เพิ่มคอลัมน์ nullable ในตาราง legacy | DBA + App Owner + Business Owner | 5–7 วัน |
| **C4** | เปลี่ยนชนิด/ขนาดคอลัมน์, เพิ่ม constraint บนข้อมูลเดิม | DBA + Architect + Business + Change Board | 2 สัปดาห์ |
| **C5** | Drop/rename object, ลบข้อมูล, เปลี่ยน PK/FK | **ต้องมี Change Board + rollback plan ที่ทดสอบแล้ว** | ตามรอบ |
| **C6** | ห้ามเด็ดขาดใน Phase 2 (เช่น drop ตาราง legacy) | — | — |

## 2. ขั้นตอน (Workflow)

```mermaid
flowchart TD
    A[Requirement / Need] --> B[Design note\n: purpose, object, DDL draft, rollback]
    B --> C[Impact analysis\n: tables, queries, legacy code paths, perf]
    C --> D{Class C1-C2?}
    D -- yes --> E[DBA review + Architect]
    D -- no --> F[Change Board review]
    E --> G[Test บน Oracle sandbox]
    F --> G
    G --> H[UAT / verification queries]
    H --> I[Approval record\nID + approvers + date]
    I --> J[Production window + backup]
    J --> K[Apply + verify + record result]
    K --> L[Update ownership matrix\n& documentation]
```

## 3. เอกสารที่ต้องแนบในทุกคำขอ

| # | รายการ |
|---|---|
| 1 | วัตถุประสงค์ทางธุรกิจ + module ที่เกี่ยวข้อง |
| 2 | DDL (up) และ rollback (down) |
| 3 | Impact analysis: ตาราง/query/legacy code ที่ได้รับผล |
| 4 | ประมาณการพื้นที่ + ผลต่อ performance (index) |
| 5 | ข้อมูลว่า object ใหม่หรือแก้ของเดิม |
| 6 | ผลทดสอบบน sandbox (log/ผลรัน) |
| 7 | แผน rollback + ผู้รับผิดชอบ |
| 8 | Naming compliance check (`oracle-object-naming-convention.md`) |

## 4. กฎที่ห้ามละเมิด

| ID | กฎ |
|---|---|
| AP-1 | ห้าม DDL ที่ไม่ผ่าน approval ลง production (ไม่ว่าจะด้วยเหตุผลใด) |
| AP-2 | ห้ามแก้ object legacy เพื่อ "ให้เข้ากับระบบใหม่" โดยไม่ผ่าน C3+ |
| AP-3 | ห้ามใช้ account ที่มีสิทธิ์ DBA ใน application runtime |
| AP-4 | ทุก change ต้องมี rollback ที่ **ทดสอบแล้ว** (ยกเว้น C1 ที่ลบ object ใหม่ได้ตรง ๆ) |
| AP-5 | ต้อง backup/restore point ก่อน C3+ |
| AP-6 | ต้องมี approval record ผูกกับ commit/Flyway version |
| AP-7 | ห้ามรัน migration ด้วยมือใน production (ผ่าน pipeline เท่านั้น) |

## 5. Approval Record Template

```yaml
change_id: CHG-2026-0001
class: C1
title: Add INT_CONFIG / INT_CONFIG_VERSION / INT_CONFIG_APPROVAL tables
module: integration
objects_created:
  - INT_CONFIG
  - INT_CONFIG_VERSION
  - INT_CONFIG_APPROVAL
  - SQ_INT_CONFIG / SQ_INT_CONFIG_VERSION / SQ_INT_CONFIG_APPROVAL
objects_modified: []          # ว่าง = ไม่แตะ legacy
flyway_version: oracle/V2__new_objects_int_config.sql
rollback: oracle/R2__drop_int_config.sql
tested_on: oracle-sandbox-01 (2026-12-??)
impact: none on legacy tables; new indexes only on new tables
approvers:
  - role: DBA
    name: <pending>
    decision: pending
  - role: Architect
    name: <pending>
    decision: pending
status: DRAFT            # DRAFT | PENDING | APPROVED | APPLIED | ROLLED_BACK
```

> ทุกช่อง `<pending>` ต้องถูกเติมโดยมนุษย์ — **ห้าม AI เติมชื่อผู้อนุมัติ**

## 6. การบันทึกหลัง apply

| ขั้น | ผู้รับผิดชอบ |
|---|---|
| ตรวจ object มีจริง + valid | DBA |
| อัปเดต `table-to-module-ownership-matrix.md` | Architect |
| อัปเดต `06-database/01-table-inventory.md` (ถ้ามี object ใหม่) | Tech Writer |
| เก็บ approval record ใน repo (`documentation/08.../database/approvals/`) | DevSecOps |
