# Conflicts & Resolutions

> ตรวจสอบเอกสาร `01-discovery` … `07-operations` เทียบกับ **การตัดสินใจชุด Phase 2**
> หลักการ: **preserve เอกสารเดิม** และแก้เฉพาะที่ทำให้เกิดข้อสรุปขัดกัน

## สรุป: 8 ความขัดแย้งที่พบ

| # | หัวข้อ | เอกสารเดิม (ก่อน) | การตัดสินใจใหม่ (baseline) | การจัดการ |
|---|---|---|---|---|
| C-01 | จำนวน database ในโครงการ | `05-architecture/03` ระบุ database เดียวคือ Oracle เดิม | POC ต้องใช้ DB อื่น; Oracle = production เท่านั้น | **แก้** `05-architecture/03` + ADR-004 |
| C-02 | Deployment topology | `05-architecture/03` ระบุ "Spring Boot เดียว" (single deployment) | แยก API และ Worker เป็น 2 deployment (shared modules) | **แก้** `05-architecture/03` + ADR-002 |
| C-03 | การใช้ native SQL | `06-database/03` เสนอ "JPA + native query ที่ควบคุมได้" | ห้าม uncontrolled native SQL ใน business logic; ต้องผ่าน repository adapter + portability review | **แก้** `06-database/03` §5 + ADR-011 |
| C-04 | ADR numbering | `05-architecture/README` อ้าง `06-adr.md` (ADR-001…008) ซึ่งไม่มีไฟล์ | ADR มี 12 ฉบับ อยู่ที่ `08/adr/` | **สร้าง** index `05/06-adr.md` ชี้ไป 08 |
| C-05 | ADR-004 content | อ้างใน `02/01` ว่า "ADR-004 = domain API ใหม่" | ADR-004 = **Database Strategy POC→Oracle** | **แก้** ข้อความอ้างใน `02/01` (เปลี่ยนเป็น ADR-011 สำหรับ persistence/API) |
| C-06 | Roadmap | อ้าง `07-operations/01-modernization-roadmap.md` (ไม่มีไฟล์) | Roadmap ใหม่อยู่ที่ `08/roadmap/` | **สร้าง** 07/01 เป็น pointer (ไม่ทำซ้ำ) |
| C-07 | Auth | เอกสารเดิมไม่มีดีไซน์ (ช่องโหว่ SEC-002) | provider-independent + RBAC ที่ API | **เพิ่ม** `08/security/authentication-architecture.md` |
| C-08 | Audit logging | `06-database/03` §5 เสนอ `MODIFIED_BY` เพียงอย่างเดียว | แยก 5 ชั้น logging (audit/integration/app/security/trace) + storage แยก | **แก้** `06-database/03` §5 + ADR-006 |

## รายละเอียด

### C-01 — Database strategy
- **เดิม:** "Database: Existing Oracle Database" เป็น target เดียว
- **ใหม่:** POC = PostgreSQL (ข้อเสนอ) / Production = Oracle schema เดิม
- **เหตุผล:** ลดความเสี่ยงระหว่าง POC (ไม่แตะ production), ทำให้ develop/test เร็ว, และบังคับให้เกิด portability layer
- **ผลกระทบ:** ต้องมี portability design, SQL compatibility matrix, Oracle compatibility test plan (สร้างแล้ว)

### C-02 — API vs Worker deployment
- **เดิม:** single Spring Boot module
- **ใหม่:** `apps/api` + `apps/worker` แยก deployment, shared `domain`+`application`
- **ผลกระทบ:** ต้องมี module structure (สร้างใน baseline §3) + ArchUnit rules

### C-03 — Native SQL
- **เดิม:** อนุญาต native query "ที่ควบคุมได้"
- **ใหม่:** native SQL อนุญาตเฉพาะใน infrastructure adapter, ต้องมี portability review + compatibility test
- **ผลกระทบ:** repository abstraction (ADR-011)

### C-04/C-06 — เอกสารอ้างถึงไฟล์ที่ไม่มี
- **การจัดการ:** สร้างไฟล์ index/pointer แทนการทำซ้ำเนื้อหา (กัน duplicate conclusions)

### C-05 — เลข ADR ไม่ตรงกัน
- **การจัดการ:** กำหนดเลข ADR ใหม่ให้คงที่ (ดู `adr/README.md`) และแก้ข้อความอ้างใน `02/01` ให้ชี้ ADR-011

### C-07/C-08 — ช่องว่างที่เอกสารเดิมไม่มี
- **การจัดการ:** เพิ่มเอกสารใหม่ (ไม่ทับของเดิม)

## เอกสารที่ถูกแก้ไข (ไฟล์จริง)

| ไฟล์ | ลักษณะการแก้ |
|---|---|
| `documentation/README.md` | เพิ่ม 08 ในสารบัญ + note ว่า 08 supersede |
| `documentation/05-architecture/03-target-architecture.md` | POC/Prod DB, API/Worker split, module map |
| `documentation/05-architecture/06-adr.md` | **สร้างใหม่** — index ชี้ 08/adr |
| `documentation/05-architecture/README.md` | ปรับตารางสารบัญ ADR |
| `documentation/06-database/03-sql-dependency-and-transactions.md` | ปรับข้อเสนอ §5 (native SQL, audit, portability) |
| `documentation/02-reverse-engineering/01-module-specification.md` | แก้ reference ADR-004 → ADR-011 |
| `documentation/07-operations/01-modernization-roadmap.md` | **สร้างใหม่** — pointer ไป 08/roadmap |

> เอกสาร `01-discovery/`, `02/02`, `02/03`, `04-security/` **ไม่ถูกแก้** — เนื้อหายังถูกต้อง (เป็นข้อเท็จจริง as-is)
