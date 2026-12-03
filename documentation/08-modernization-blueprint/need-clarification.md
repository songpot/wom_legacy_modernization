# NEED_CLARIFICATION Register (Phase 2)

> Superset ของ [`../03-requirements/02-unknowns-and-clarifications.md`](../03-requirements/02-unknowns-and-clarifications.md)
> เพิ่ม CLR-013…CLR-045 (Phase 2) + **CLR-046…CLR-059 (Phase 3)** และ **ISM-01…ISM-12 (Infrastructure Assumptions)**
> เพิ่ม **CLR-064…CLR-069** จากผลการทำ Credit POC (2026-12-03, `credit-poc/`)
> **ห้าม implement ข้อที่สถานะ `BLOCKING`**



## 0. User-confirmed decisions and operating context (2026-12-01)

> รายการนี้บันทึกคำตอบจาก Project Owner เพื่อใช้เป็น baseline ของ Blueprint
> สถานะ `CONFIRMED_BY_PROJECT_OWNER` หมายถึงยืนยันแนวทาง/บริบทโดยผู้ใช้ ไม่ใช่หลักฐานทางเทคนิคที่ตรวจจาก Production

| Ref | คำตอบที่ได้รับ | การนำไปใช้ | สถานะ / ข้อจำกัด |
|---|---|---|---|
| A1 | Modernize ทั้งระบบ: Java, PHP, UI, API และ Worker | Target state ต้องครอบคลุมทุก Legacy capability; คง Compatibility Layer ให้ Consumer เดิม | CONFIRMED_BY_PROJECT_OWNER |
| A2 | Legacy UI และ New UI ใช้งานคู่กันจน Migrate ครบ | วางแผน coexistence ระยะยาว; cutover เป็นราย module และคง Legacy UI ของ module ที่ยังไม่ย้าย | CONFIRMED_BY_PROJECT_OWNER |
| B1 | External Systems เรียกตรง WOM Server | Architecture ปัจจุบันให้ถือเป็น direct-to-WOM; ต้องสำรวจ firewall, DNS, TLS, port, source IP และ network segmentation เพิ่ม | CONFIRMED_BY_PROJECT_OWNER (routing) / security controls OPEN |
| B2 | ไม่มี / ยังไม่ทราบว่ามี Message Broker | ห้ามสรุปว่าองค์กรไม่มี Broker; ตรวจสอบ Platform/Infrastructure ก่อนเลือกเทคโนโลยี | UNVERIFIED |
| B3 | Recovery แตกต่างกันตาม Integration | ห้ามใช้ retry policy กลางแบบเดียว; จัดทำ failure/recovery matrix ต่อ integration | CONFIRMED_BY_PROJECT_OWNER |
| D1 | ให้บริการ 24x7 | NFR ต้องออกแบบโดยไม่มี planned service downtime เป็นค่าเริ่มต้น; ยังต้องกำหนด maintenance window, SLA, RTO/RPO และ on-call | CONFIRMED_BY_PROJECT_OWNER (service window) |
| D3 | API/Integration change ต้องผ่าน API Owner + Consumer | เพิ่ม impact assessment และ consumer sign-off เป็น change gate; ต้องระบุรายชื่อและ workflow จริง | CONFIRMED_BY_PROJECT_OWNER (approval roles) |
| C1 | Production target schema คือ CAT_RTC_OM | ใช้เป็น schema scope สำหรับการขอข้อมูล DBA; version/edition/patch และ object inventory ยังต้องยืนยัน | CONFIRMED_BY_PROJECT_OWNER (schema name) |
| C2 | ไม่มี Application อื่นเข้าถึง CAT_RTC_OM โดยตรง นอกจาก WOM | ใช้เป็นข้อมูลตั้งต้นสำหรับ coexistence; ขอ DBA ตรวจ grants, DB links, jobs และ service accounts เพื่อยืนยัน | CONFIRMED_BY_PROJECT_OWNER (ตามข้อมูลที่มี) / DBA verification OPEN |
| C3 | Oracle Non-Production ต้องขออนุมัติ DBA | เพิ่มการขอ sandbox ใน Oracle DBA request และห้ามถือว่ามี sandbox แล้ว | CONFIRMED_BY_PROJECT_OWNER |

### 0.1 ผลต่อ CLR เดิม

| CLR | การปรับสถานะ | หมายเหตุ |
|---|---|---|
| CLR-016 | OPEN | A1/A2 ไม่ได้กำหนดลำดับการย้าย module |
| CLR-017 | PARTIALLY ANSWERED | 24x7 ยืนยันแล้ว แต่ SLA, RTO และ RPO ยัง OPEN |
| CLR-018 | OPEN | ยังไม่มี workload/traffic baseline |
| CLR-021 | OPEN | ยังไม่ทราบ Identity Provider |
| CLR-023/024/025 | OPEN | ยังต้องตรวจ K8s, Harbor และ Secret Store |
| CLR-028 | OPEN | 24x7 ไม่ได้แปลว่าไม่มี maintenance window; ต้องกำหนดเวลาที่อนุญาต |
| CLR-034 | OPEN (BLOCKING) | direct-to-WOM ไม่ได้ยืนยัน Firewall/WAF/IP allowlist/TLS หรือวิธีป้องกัน API |
| CLR-036 | OPEN (BLOCKING) | บทบาทผู้อนุมัติทราบแล้ว แต่รายชื่อ Consumer และ traffic profile ยังไม่มี |
| CLR-040 | OPEN (BLOCKING) | คำตอบ C1/C2 ไม่ได้ตัดสิน source of truth หรือ CUSTOMER ownership |
| ISM-05 | UNVERIFIED | คำตอบ “ไม่มี/ยังไม่ทราบ” ไม่ใช่การยืนยันว่าไม่มี broker ในองค์กร |

### 0.2 ข้อกำหนดที่ตามมาจากคำตอบ

1. **Full modernization with compatibility:** ทุก Legacy module ต้องมี disposition (replace / wrap / retire) และ mapping ไปยัง New module; external contract คงเดิมจน Consumer แต่ละรายอนุมัติการเปลี่ยนแปลง
2. **Long-running coexistence:** ต้องมี per-module UI routing, identity/session boundary, data ownership, support model และแผนปิด Legacy UI หลังผ่าน cutover
3. **Direct integration exposure:** ต้องทำ network flow diagram และ security boundary ต่อ endpoint ก่อนยืนยันการเปิดให้เรียกตรง
4. **Integration-specific recovery:** แต่ละ integration ต้องระบุ timeout, retryability, idempotency, duplicate handling, compensation, reconciliation และ manual recovery owner
5. **24x7 operations:** ต้องมี HA/DR, zero/near-zero downtime deployment strategy, monitoring, alerting, on-call, backup/restore drill และ maintenance policy; ห้ามกำหนด RTO/RPO เองโดยไม่มีผู้อนุมัติ
6. **Change governance:** API/Integration change ต้องมี API Owner approval และ Consumer impact/sign-off พร้อม contract regression evidence
7. **Oracle access assurance:** DBA ต้องยืนยัน grants, schema objects, DB links, scheduler jobs, stored procedures, triggers และ service accounts ก่อนสรุปว่า WOM เป็นผู้เข้าถึงเพียงรายเดียว

## 1. CLR-013…CLR-040

| ID | คำถาม | เหตุผลที่ต้องถาม | ผู้ตอบ | สถานะ | บล็อกอะไร |
|---|---|---|---|---|---|
| CLR-013 | นิยามสิทธิ์ของ `SUPERUSER_IND_CODE` (ทำอะไรได้เกินกว่า profile) | ไม่พบ logic ใน source (REQ-IAM-005) | Business Owner | OPEN | IAM design |
| CLR-014 | Oracle production เวอร์ชัน + patch level + options (partitioning/licensing) | dump ระบุ 12.2 แต่ production จริงต้องยืนยัน | DBA | OPEN | Oracle profile, SQL syntax |
| CLR-015 | ใครเป็นเจ้าของ (business owner) ของแต่ละตารางใน schema | ต้องใช้ทำ write ownership matrix | Business Owner + DBA | OPEN (BLOCKING) | Coexistence |
| CLR-016 | ลำดับ cutover ที่ต้องการ (Credit → Payment → …?) | กระทบ roadmap | Business Owner | OPEN | Roadmap |
| CLR-017 | SLA/RTO/RPO ของระบบ | ยืนยันให้บริการ 24x7 แล้ว แต่ยังไม่มีค่า SLA/RTO/RPO | Business + Ops | PARTIALLY ANSWERED | HA/DR design |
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
| CLR-028 | Window ที่อนุญาตให้ cutover/downtime / maintenance window | ยืนยัน 24x7 แต่ยังไม่ระบุ maintenance window หรือข้อยกเว้น downtime | Ops | OPEN | Cutover plan / 24x7 operations |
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

| CLR-041 | Network security boundary ของ direct-to-WOM integrations (firewall rules, source IPs, ports, TLS, segmentation, WAF/allowlist ถ้ามี) | ยืนยันว่าเรียกตรง WOM แต่ยังไม่ทราบ controls ที่ป้องกัน endpoint | Network + Security + Ops | OPEN (BLOCKING) | External API exposure / security design |
| CLR-042 | Failure/recovery policy ต่อ Integration (timeout, retryable errors, backoff, idempotency, compensation, reconciliation, manual owner) | ยืนยันว่าแต่ละ Integration มีวิธี recovery ต่างกัน; ยังไม่มีรายละเอียดรายระบบ | Integration Owner + Ops | OPEN | Integration reliability / worker design |
| CLR-043 | 24x7 operational model (maintenance window, on-call, incident severity, service-level objectives, zero-downtime constraints) | ยืนยัน 24x7 แต่ยังไม่ทราบ operational commitments และข้อยกเว้น | Business + Ops + Platform | OPEN | HA/DR, deployment, support model |
| CLR-044 | Direct-to-WOM network flow inventory (consumer/source system, destination VIP/host, port/protocol, DNS, TLS termination, firewall owner) | ยืนยันเส้นทาง direct-to-WOM; ต้องเก็บ topology จริงเพื่อออกแบบ compatibility ingress | Network + API Owner | OPEN | API routing / network architecture |
| CLR-045 | API/Integration change approval workflow (named API Owner, consumer list, notice period, test/UAT evidence, sign-off record) | ยืนยันหลักการอนุมัติโดย API Owner + Consumer แต่ยังไม่มีรายชื่อและ workflow | API Owner + Consumer | PARTIALLY ANSWERED | API governance / change management |

## 2. ISM — Infrastructure Assumptions (สมมติฐานที่ **ยังไม่ยืนยัน**)

> 🚩 ทุกข้อในหัวข้อนี้เป็น **สมมติฐาน** ไม่ใช่ข้อเท็จจริง — ห้ามอ้างว่า verified

| ID | สมมติฐาน | หลักฐาน/ที่มา | ผลถ้าสมมติฐานผิด | ยืนยันโดย |
|---|---|---|---|---|
| ISM-01 | Legacy Java รันบน Tomcat/JBoss ที่รองรับ Servlet 2.3 | INFERRED จาก `web.xml` (UNK-005) | migration plan เปลี่ยน | Ops |
| ISM-02 | Legacy PHP รันบน Apache + mod_php, PHP 5.x–7.x | INFERRED (UNK-007) | behavior ต่าง (เช่น `strpos` semantics) | Ops |
| ISM-03 | PHP และ Java เข้าถึง Oracle ด้วย network path ปัจจุบัน | INFERRED จาก config | coexistence แบบ DB-shared ทำไม่ได้ | Ops |
| ISM-04 | มี cron ภายนอกเรียก PHP batch | INFERRED (UNK-014) | ต้องสร้าง scheduler ใหม่ทั้งหมด | Ops |
| ISM-05 | ไม่มี message broker ในองค์กรปัจจุบัน | ยังไม่ทราบจากคำตอบ Project Owner (“ไม่มี/ยังไม่ทราบ”); ไม่พบใน source ไม่ใช่หลักฐานว่าไม่มี | อาจมี Kafka/RabbitMQ ที่ใช้ได้ | Platform |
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

## 4. Phase 3 — รายการใหม่ (CLR-046…CLR-059) และการปรับสถานะ

> เพิ่มใน Phase 3 (2026-12-02) จากผลการตรวจ source จริง
> **ห้ามปิดรายการใดเป็น VERIFIED/CLOSED โดยไม่มีหลักฐานจากเจ้าของข้อมูล** — การพบข้อความในเอกสารที่ทีมเขียนเองไม่นับ

### 4.1 รายการใหม่

| ID | คำถาม | เหตุผล / หลักฐานที่ทำให้ต้องถาม | ผู้ตอบ | สถานะ | บล็อกอะไร |
|---|---|---|---|---|---|
| CLR-046 | Batch/scheduled job ที่รันจริงมีอะไรบ้าง (cron/ scheduler ภายนอก) และ `event_dummy.php` / `process_send_error_event.php` / `maintain_partition.php` / `adjustment_sms.php` ถูกเรียกจากไหน | ไม่พบ scheduler ใน source (ISM-04); `WOM.properties` ชี้ `event_dummy.php` เป็น notify target | Ops | OPEN | Batch migration, partition policy |
| CLR-047 | ไฟล์ versioned snapshot (`*.YYYY-MM-DD.*` 766 Java + 126 PHP) และไฟล์ที่ถูก `require` แบบมีวันที่ ยังถูกใช้งานหรือไม่ | `sy.php` → `sy_fix.php` แสดงว่าอาจมีไฟล์วันที่ที่ยังถูกเรียก | Dev Lead + Ops | OPEN | Dead-code cleanup |
| CLR-048 | `SCG` และ `PCF` เป็น TABLE, SYNONYM หรือ VIEW (owner?) | `WoUtil.java` ทำ `DELETE FROM SCG` 121 ครั้ง, `PCF` 62 ครั้ง แต่ไม่มี DDL ใน dump | DBA | OPEN | Writer inventory, queue design |
| CLR-049 | Browser/OS baseline ที่องค์กรรองรับสำหรับ UI ใหม่ | legacy ใช้ jQuery/bootstrap เก่า — ไม่มีข้อมูลนโยบาย | IT/Frontend lead | OPEN | Frontend support matrix |
| CLR-050 | Support model: ใครดูแล operator ระหว่าง coexist, ช่องทาง, SLA ของ helpdesk | ต้องมีคู่มือสองระบบ + แยกปัญหา session/สิทธิ์ | Business + IT Support | OPEN | Training/Support plan |
| CLR-051 | debug/utility endpoint ที่เข้าถึงได้จริง: `check_env.php`, `util.jsp`, `ThreadList.jsp`, `fingerprint.jsp`, `happyaxis.jsp`, `/SOAPMonitor` | `util.jsp` มี DML (`tm_document_numbers`, `account_history`); JSP อยู่ web root | Ops + Security | OPEN | Security hardening scope |
| CLR-052 | ช่องทางสื่อสาร/ระบบ ticket ที่ใช้จริงสำหรับ change notice (อีเมล/ITSM/meeting) | governance ต้องมี notice period ที่วัดได้ | PMO | OPEN | API change governance |
| CLR-053 | Comverse `SubscriberUpdateBalanceInstance` idempotent หรือไม่ และมี compensation API หรือไม่ | `process_credit.php` update `CUSTOMER` ก่อนเรียก Comverse → ถ้า fail ข้อมูลไม่ตรง | OCS/Comverse owner | OPEN (BLOCKING สำหรับ credit write) | Credit write path |
| CLR-054 | Runbook/manual recovery ที่มีอยู่จริง + หลักฐานว่า legacy เรียงลำดับ event ต่อ entity หรือไม่ | ไม่พบ runbook; worker pool + CAS ไม่รับประกัน ordering | Ops | OPEN | Event design, DR |
| CLR-055 | มี event ค้าง `EVENT_CLASS_CODE=-1` กี่รายการ และจะจัดการตอน migrate อย่างไร | legacy ไม่มี reaper → ค้างถาวรได้ | DBA + Ops | OPEN | Event migration |
| CLR-056 | มี trigger / DB scheduler job / DB link / grant ที่เขียนหรืออ่านตาราง credit/event หรือไม่ | hidden writer ที่ source มองไม่เห็น | DBA | OPEN (BLOCKING) | Ownership (ADR-020) |
| CLR-057 | ใครดูแล master data (`REFERENCE_CODE`, `REFERENCE_TYPE`, `SERVICE_TYPE`, `CUSTOMER_NODE_TYPE`, `PRODUCT_HISTORY`, `MENU`, `PROFILE_MENU`) | ไม่พบ DML จาก app → อาจดูแลด้วยมือ/DBA | Business + DBA | OPEN | Reference module ownership |
| CLR-058 | business rule ของ `process_credit.php` (คำนวณ limit จาก `credit_history` ตาม `billed_amount` แล้วเขียน `CUSTOMER.auto_credit_limit`) | decoded source — logic ซับซ้อนที่สุดของ credit | Business Owner | OPEN (BLOCKING สำหรับ credit) | Credit rules, POC scope |
| CLR-059 | ความหมายของ rate-band 8 ค่า (`C_DEMO_ALL_FEE_LIMIT`, `C_BILLCYCLE_CUTOFF_LIMIT`, `C_BILL_CYCLE_LIMIT`, `W_DYNAMIC_LIMIT`, `W_NON_FIX_LIMIT`, `C_BILL_CYCLE_LIMIT_Hybrid`, `W_DYNAMIC_LIMIT_Hybrid`, `W_NON_FIX_LIMIT_Hybrid`) + OCS event 200/222 | `InsertEvent.FilterAndLogCreditLimtEvent` ใช้ค่าเหล่านี้เป็น `CREDIT_LIMIT_TYPE` | OCS/CBS owner | OPEN | Credit lineage mapping |

### 4.2 การปรับสถานะของรายการเดิม (Phase 3)

| CLR | สถานะใหม่ | เหตุผล (หลักฐานจาก source) |
|---|---|---|
| CLR-003 | **PARTIALLY ANSWERED** | พบว่า `CUSTOMER.CREDIT_LIMIT_TYPE = NUMBER(11)` แต่ `SUB_CREDIT_LIMIT.CREDIT_LIMIT_TYPE = VARCHAR2(50)` และเก็บ rate-band code → ยังต้องให้ธุรกิจยืนยันความหมาย |
| CLR-032 | ยัง **OPEN (BLOCKING)** | พบหลักฐานว่า `CUSTOMER` ถูกเขียนโดย 2 UI PHP (`customer.php`, `process_credit.php`) แต่ยังไม่มีการตัดสิน owner |
| CLR-036 | **PARTIALLY ANSWERED** | ยืนยัน consumer ได้บางรายจาก config/source (Java → `adjustment_sms.php`, CRM callback, CBS) แต่ยังไม่มีรายชื่อ/traffic ครบ |
| CLR-037 | ยัง **OPEN** | ยังยืนยันไม่ได้ว่า `simota_ws.php` เป็น mock ที่ใช้งานจริง |
| CLR-039 | ยัง **OPEN** | ไม่พบ DML ต่อ `NORMALISED_EVENT_1479/1481*` — ไม่ได้ทำให้ปิดได้ |
| CLR-040 | ยัง **OPEN (BLOCKING)** | พบว่าเป็นคนละ key (ID vs PRIMARY_IDENTITY) และคนละ writer → ต้องธุรกิจตัดสิน |
| CLR-042 | **PARTIALLY ANSWERED** | พบ timeout/retry บางค่าจาก properties แต่ไม่มี recovery policy/ผู้รับผิดชอบ |
| CLR-045 | ยัง **PARTIALLY ANSWERED** | บทบาทอนุมัติทราบแล้ว แต่รายชื่อ/notice period/ช่องทางยังไม่มี (ดู CLR-052) |

### 4.3 รายการที่ยัง **ห้ามปิด**

| CLR | เหตุผล |
|---|---|
| CLR-014 | ต้องได้จาก DBA เท่านั้น (ห้ามอนุมานจาก dump header) |
| CLR-015 | ต้องมีชื่อ business owner จริงต่อตาราง |
| CLR-026 | ต้องได้จาก Network Ops (ความปลอดภัยเครือข่าย) |
| CLR-034 / CLR-041 | ต้องได้จาก Network + Security (ไม่อยู่ใน source) |
| CLR-040 | ต้องมี business rule + ข้อมูลจริง (sanitized) |

---

### 4.4 รายการใหม่รอบสอง (Phase 3 · Workstream E/F)

| ID | คำถาม | เหตุผล / หลักฐาน | ผู้ตอบ | สถานะ | บล็อกอะไร |
|---|---|---|---|---|---|
| CLR-060 | มี consumer ที่ POST เข้า `.php` UI โดยตรง (ไม่ผ่าน browser) หรือไม่ | PHP UI รับ `$_POST`/`$_GET` โดยไม่มี authz; ถ้ามี external POST field name = contract ที่ไม่ documented | Ops + API Owner | OPEN | UI migration / retire |
| CLR-061 | TLS/certificate: termination point, owner, lifetime, rotation process (รวม internal TLS ที่ WOM เรียก CBS/SMS) | `TLSSocketFactory.java` เป็น custom; ไม่พบ cert policy | Security | OPEN | security requirement NR-07, rotation |
| CLR-062 | องค์กรมี observability stack อะไรอยู่แล้ว (metrics/logs/traces) ที่ใช้ซ้ำได้ | legacy มีเฉพาะ log4j ไฟล์; ไม่รู้ว่ามี Grafana/ELK/APM องค์กรหรือไม่ | Platform | OPEN | operations design |
| CLR-063 | ผู้รับผิดชอบ (named owner) ของ technical spike ทั้ง 6 และลำดับ/timebox | spike ทั้ง 6 เป็น blocking Gate B-6 แต่ยังไม่มีชื่อ | Eng Mgmt | OPEN (BLOCKING) | Sprint 0 |
| CLR-064 | ข้อมูล credit ตัวอย่างจากแหล่งใด (credit amount/type/effective date) | `legacy/sql/NORMALISED_EVENT.sql` เป็น event/HLR table ไม่มีคอลัมน์ credit เลย; POC import ได้เฉพาะ identity/name และปล่อย credit field เป็น NULL | Business Owner + Data Owner | OPEN (BLOCKING สำหรับ realistic sample) | POC seed data, credit test data |
| CLR-065 | ยืนยันหรือปฏิเสธ V-1 (amount ≥ 0) และ V-3 (end ≥ start) | ทั้งสองเป็น ASSUMPTION ใน `credit-poc-specification.md`; POC ไม่ enforce ตามข้อกำหนด | Business Owner | OPEN | validation rules, production DDL |
| CLR-066 | อนุญาตให้ reactivate credit record ที่ INACTIVE หรือไม่ และใครอนุมัติ | POC มีเฉพาะ soft deactivate; ไม่มี reactivate endpoint | Business Owner | OPEN | lifecycle design |
| CLR-067 | สกุลเงินของ credit limit (THB เดียวหรือหลายสกุล) | legacy credit tables ไม่มี currency column | Business Owner | OPEN | data model, UI |
| CLR-068 | audit retention, PII masking และสิทธิ์เข้าถึง audit | POC เก็บ before/after เป็น JSON text ครบถ้วน ไม่มี retention/masking | Security + Compliance | OPEN | audit design (ADR-006), PDPA |
| CLR-069 | production schema จะคง `CUSTOMER.CUSTOMER_NAME NOT NULL` หรือยอมให้ NULL | POC ใช้ nullable เพราะ sample ไม่มีชื่อ; ถ้า production NOT NULL ต้องมีกติกา name source | Data Owner + DBA | OPEN | Oracle migration mapping |

### 4.5 Gate ที่ยังไม่ผ่าน (โยงกับ `roadmap/sprint-0-entry-gate.md`)

| Gate | สถานะ | CLR ที่ต้องปิด |
|---|---|---|
| A-8 Human review | ⛔ | — (รอ Project Owner) |
| A-9 Named owner ต่อ module/integration | ⛔ | CLR-015, CLR-042 |
| B-5 Environment สำหรับ spike | ⛔ | CLR-023, CLR-014, CLR-031 |
| B-6 Named owner ของ spike | ⛔ | CLR-063 |
| C-2 Technology version | ⛔ | ADR-003 (spike) |
| C-6 Credit business rules | ⛔ | CLR-002/003/032/040/053/058 |
| C-8 Contract harness | ⛔ | CLR-036 + legacy reference env |

---

## 5. กติกาการปิด CLR

1. คำตอบต้องมาจาก **เจ้าของข้อมูล** (ไม่ใช่การอนุมานของทีม)
2. บันทึกเป็น decision log พร้อมวันที่/ผู้อนุมัติ
3. อัปเดตเอกสารที่อ้างถึง (baseline/ADR/matrix/test plan)
4. ถ้าคำตอบเปลี่ยน decision → ต้องมี ADR ใหม่
