# NEED_CLARIFICATION Register (Phase 2)

> Superset ของ [`../03-requirements/02-unknowns-and-clarifications.md`](../03-requirements/02-unknowns-and-clarifications.md)
> เพิ่ม CLR-013…CLR-040 (Phase 2 decisions + Phase 2 review) และ **ISM-01…ISM-12 (Infrastructure Assumptions)**
> **ห้าม implement ข้อที่สถานะ `BLOCKING`**

## 1. CLR-013…CLR-040

| ID | คำถาม | เหตุผลที่ต้องถาม | ผู้ตอบ | สถานะ | บล็อกอะไร |
|---|---|---|---|---|---|
| CLR-013 | นิยามสิทธิ์ของ `SUPERUSER_IND_CODE` (ทำอะไรได้เกินกว่า profile) | ไม่พบ logic ใน source (REQ-IAM-005) | Business Owner | OPEN | IAM design |
| CLR-014 | Oracle production เวอร์ชัน + patch level + options (partitioning/licensing) | dump ระบุ 12.2 แต่ production จริงต้องยืนยัน | DBA | OPEN | Oracle profile, SQL syntax |
| CLR-015 | ใครเป็นเจ้าของ (business owner) ของแต่ละตารางใน schema | ต้องใช้ทำ write ownership matrix | Business Owner + DBA | OPEN (BLOCKING) | Coexistence |
| CLR-016 | ลำดับ cutover ที่ต้องการ (Credit → Payment → …?) | กระทบ roadmap | Business Owner | OPEN | Roadmap |
| CLR-017 | SLA/RTO/RPO ของระบบ | ไม่มีข้อมูล (UNK-001) | Business + Ops | OPEN | HA/DR design |
| CLR-018 | ปริมาณงานจริง (events/day, orders/day, ผู้ใช้พร้อมกัน) | ใช้เลือก broker/autoscaling | Ops | OPEN | Broker evaluation, sizing |
| CLR-019 | นโยบาย retention ของ event/audit/PII (กี่ปี) | ไม่พบใน source | Compliance | OPEN | Storage design, logging |
| CLR-020 | Next.js เวอร์ชันที่องค์กรรับรอง + hosting model (Node/static+API) | ต้องยืนยันก่อน scaffold | Frontend lead | OPEN | Frontend baseline |
| CLR-021 | Identity provider ที่มีในองค์กร (Keycloak/Entra/ADFS) | ADR-007 เป็น provider-independent | IT Security | OPEN | Auth integration |
| CLR-022 | ข้อกำหนด PDPA/GDPR ที่บังคับกับข้อมูล MSISDN/IMSI | ไม่พบใน source | Compliance | OPEN | Data masking |
| CLR-023 | K8s cluster ที่มี (version, ingress controller, cert manager) | ISM-06 | Platform team | OPEN | Deployment design |
| CLR-024 | Harbor registry (project, retention, signing policy) | ISM-07 | Platform team | OPEN | CI/CD |
| CLR-025 | นโยบาย secret store (Vault/K8s Secret/cloud KMS) | ADR-008 ต้องมี secret backend | Security | OPEN | Integration config |
| CLR-026 | HLR/UDM command ใดห้าม automate (ต้อง manual approval) | ความเสี่ยงระดับเครือข่าย | Network Ops | OPEN (BLOCKING) | HLR adapter |
| CLR-027 | ใครอนุมัติ schema change และ SLA ของการอนุมัติ | ต้องใช้ใน approval process | DBA + Change Mgmt | OPEN | DB change gate |
| CLR-028 | Window ที่อนุญาตให้ cutover/downtime | ไม่มีข้อมูล | Ops | OPEN | Cutover plan |
| CLR-029 | ข้อกำหนด audit ที่ตรวจสอบได้ (regulator ใด, รูปแบบใด) | ADR-006 ต้องรู้ก่อนเลือก storage | Compliance | OPEN | Audit design |
| CLR-030 | ใครเป็นผู้อนุมัติ AI-generated code และระดับ review ที่ต้องการ | AI gate | Engineering Mgmt | OPEN | DoD |
| CLR-031 | อนุญาตให้ใช้ Oracle XE/Free container เป็น **compatibility sandbox** (ไม่ใช่ POC DB หลัก) หรือไม่ | ADR-004 ห้ามแตะ Legacy Oracle แต่ต้องยืนยันขอบเขต | Architect + DBA | OPEN | Phase 1 spike, Phase 4 |
| CLR-032 | ใครเป็นเจ้าของการเขียน `CUSTOMER` ระหว่าง `credit` และ `customer` module | ตารางเดียวมี 2 concerns | Business Owner + Architect | OPEN (BLOCKING) | Credit slice write |
| CLR-033 | ข้อมูลเงินมีสกุลเดียว (THB) หรือหลายสกุล | legacy `NUMBER(17,2)` ไม่มี currency column | Business Owner | OPEN | API schema (money), data model |
| CLR-034 | ใคร/อะไรป้องกัน external API ที่ไม่มี auth (firewall/WAF/IP allowlist/API gateway) | source ไม่พบ auth ใด ๆ (ADR-007 §3) | Network + Security | OPEN (BLOCKING) | Security design, exposure |
| CLR-035 | dedup key ของ inbound SOAP (CBS) คือ field ใด | ต้องกัน duplicate โดยไม่เปลี่ยน contract | CBS integration owner | OPEN | Idempotency |
| CLR-036 | รายชื่อ consumer จริงของแต่ละ endpoint + traffic profile | inventory ระบุ consumer ไม่ได้ | API owners | OPEN (BLOCKING) | Compat layer placement, tests |
| CLR-037 | `simota_ws.php` เป็น stub/mock ที่ใช้งานจริงหรือไม่ | response เป็น hardcoded literal | API owner | OPEN | Scope การ port |
| CLR-038 | กฎการลบ/ปิดใช้งาน credit record (hard delete ได้หรือไม่, ใครอนุมัติ) | source ไม่ชัด | Business Owner | OPEN | Credit POC delete |
| CLR-039 | `NORMALISED_EVENT_1479/1481/1481_2` คือ archive/partition หรือตารางที่ใช้จริง | ชื่อมีเลข, ไม่มีข้อมูลการใช้งาน | DBA + Ops | OPEN | Ownership, migration |
| CLR-040 | `SUB_CREDIT_LIMIT` กับ credit columns ใน `CUSTOMER` — อันไหนคือแหล่งความจริง | มีข้อมูลซ้ำ 2 ที่ (ADR-009 §3, CLR-032) | Business + DBA | OPEN (BLOCKING) | Production data model |

## 2. ISM — Infrastructure Assumptions (สมมติฐานที่ **ยังไม่ยืนยัน**)

> 🚩 ทุกข้อในหัวข้อนี้เป็น **สมมติฐาน** ไม่ใช่ข้อเท็จจริง — ห้ามอ้างว่า verified

| ID | สมมติฐาน | หลักฐาน/ที่มา | ผลถ้าสมมติฐานผิด | ยืนยันโดย |
|---|---|---|---|---|
| ISM-01 | Legacy Java รันบน Tomcat/JBoss ที่รองรับ Servlet 2.3 | INFERRED จาก `web.xml` (UNK-005) | migration plan เปลี่ยน | Ops |
| ISM-02 | Legacy PHP รันบน Apache + mod_php, PHP 5.x–7.x | INFERRED (UNK-007) | behavior ต่าง (เช่น `strpos` semantics) | Ops |
| ISM-03 | PHP และ Java เข้าถึง Oracle ด้วย network path ปัจจุบัน | INFERRED จาก config | coexistence แบบ DB-shared ทำไม่ได้ | Ops |
| ISM-04 | มี cron ภายนอกเรียก PHP batch | INFERRED (UNK-014) | ต้องสร้าง scheduler ใหม่ทั้งหมด | Ops |
| ISM-05 | ไม่มี message broker ในองค์กรปัจจุบัน | INFERRED (ไม่พบใน source) | อาจมี Kafka/RabbitMQ ที่ใช้ได้ | Platform |
| ISM-06 | มี K8s cluster ที่ใช้ NGINX Ingress | ตาม target ที่กำหนด | ต้องสร้าง cluster ใหม่ | Platform |
| ISM-07 | มี Harbor registry สำหรับ image | ตาม target ที่กำหนด | ต้อง provision | Platform |
| ISM-08 | มี secret store กลาง (Vault หรือเทียบเท่า) | ยังไม่ยืนยัน | ต้องใช้ K8s Secret ชั่วคราว | Security |
| ISM-09 | Oracle production รองรับ connection จาก K8s pod (network/firewall) | ยังไม่ยืนยัน | ต้องมี proxy / private link | Network |
| ISM-10 | HLR เข้าถึงได้ด้วย Telnet จาก network ใหม่ | INFERRED จาก legacy | ต้องขอ firewall change | Network |
| ISM-11 | ไม่มี vendor lock-in ในสัญญา CBS ที่ห้ามเปลี่ยน middleware | ยังไม่ยืนยัน | อาจจำกัดทางเลือก broker/auth | Procurement |
| ISM-12 | ทีมมีทักษะ Java 25 + Spring Boot 4.x และ Next.js | ยังไม่ยืนยัน | ต้องมี training/mentoring ใน Sprint 0 | Eng Mgmt |

## 3. ลำดับความสำคัญในการขอคำตอบ

```mermaid
flowchart LR
    A[Sprint 0] --> B["CLR-015, CLR-014, CLR-027<br/>(DB ownership/version/approval)"]
    A --> C["CLR-001/002/006/007/010<br/>(business rules)"]
    A --> D["ISM-01..04, CLR-017/018<br/>(infra baseline)"]
    B --> E[Sprint 1-2: Credit slice]
    C --> E
    D --> F[Sprint 3+: deployment design final]
```

## 4. กติกาการปิด CLR

1. คำตอบต้องมาจาก **เจ้าของข้อมูล** (ไม่ใช่การอนุมานของทีม)
2. บันทึกเป็น decision log พร้อมวันที่/ผู้อนุมัติ
3. อัปเดตเอกสารที่อ้างถึง (baseline/ADR/matrix/test plan)
4. ถ้าคำตอบเปลี่ยน decision → ต้องมี ADR ใหม่
