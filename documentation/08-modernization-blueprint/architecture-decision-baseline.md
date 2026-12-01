# Architecture Decision Baseline

> **เอกสารนี้คือ source of truth ของการตัดสินใจ** — ถ้าขัดกับเอกสารใน `01-…07-` ให้ใช้เอกสารนี้
> ปรับปรุงล่าสุด: Phase 2 (การตัดสินใจชุด "WOM Next Phase 2")
> ทุกการเปลี่ยนแปลงต้องผ่าน ADR + อนุมัติ (ห้ามแก้เงียบ)

## 0. สถานะการอนุมัติ

| ชั้น | อนุมัติแล้ว | อยู่ระหว่างพิจารณา | ยังไม่ตัดสิน |
|---|---|---|---|
| Architecture style | Modular Monolith | — | การแยกเป็น microservice ในอนาคต |
| Deployment topology | API + Worker แยก deployment, shared Domain/Application | — | Autoscaling policy ปลีกย่อย |
| Backend | Spring Boot + Java LTS | — | **เวอร์ชันยังไม่ finalize** (4.2.x + Java 25 = CANDIDATE รอ spike, ADR-003) |
| Frontend | Next.js + TypeScript + Ant Design | — | State/data layer (TanStack Query?) |
| POC database | **ต้องไม่ใช่ Oracle legacy** + synthetic data | PostgreSQL = **CANDIDATE** | ยังไม่ finalize (ADR-004) |
| Production database | **Oracle + schema เดิม** | — | — |
| Message broker | — | ประเมิน candidate ด้วย benchmark | ✅ ยังไม่เลือก |
| Transaction logging | แยก 5 ชั้นข้อมูล | storage technology | — |
| Authentication | **OIDC + BFF สำหรับ Web UI เท่านั้น** | — | provider (Keycloak/Entra/อื่น) |
| External API auth | **ต้องคงเดิมทุก API** (ห้ามบังคับ OIDC) | — | กลไกของแต่ละ API (CLR-034) |
| External API contract | **FROZEN — ห้ามเปลี่ยน** (ADR-015) | — | — |
| Integration config | UI + version + approval + secret refs | — | — |
| Legacy coexistence | table-level ownership | — | ลำดับ cutover ต่อ module |
| Runtime | Docker/Harbor/K8s/NGINX Ingress | — | cluster topology |

## 1. หลักการที่ตัดสินแล้ว (Binding Principles)

| ID | Principle | ที่มา | ผลบังคับ |
|---|---|---|---|
| P-01 | Modular Monolith ที่มี module boundary ชัดเจน | ADR-001 | dependency rule ต้องบังคับด้วย ArchUnit |
| P-02 | API และ Worker เป็น **deployment เดียวกัน คนละ process** — ใช้ Domain/Application module ร่วม | ADR-002 | ห้าม copy business logic ระหว่างสอง deployment |
| P-03 | Domain ไม่รู้จัก technology (DB, HTTP, broker) | ADR-011 | domain module ห้าม import JPA/Web |
| P-04 | POC ต้อง isolated จาก Oracle legacy | ADR-004 | CI job ตรวจจับ datasource/Oracle driver ใน POC profile |
| P-05 | Production = Oracle schema เดิม, ห้ามแก้ object เดิมโดยไม่อนุมัติ | ADR-004 | DDL gate + approval record |
| P-06 | เขียน DB ได้เจ้าของเดียวต่อตาราง (write ownership) | ADR-009 | matrix + code review checklist |
| P-07 | ห้าม dual write ที่ไม่มีการควบคุม | ADR-009 | ต้องผ่าน outbox/reconciliation pattern |
| P-08 | Secret ต้องเป็น reference ไม่ใช่ค่า | ADR-008 | config schema บังคับ field `secretRef` |
| P-09 | Auth ต้องไม่ผูกกับ vendor | ADR-007 | ใช้ OIDC/JWT abstraction |
| P-10 | Audit แยกจาก application log | ADR-006 | คนละ store + retention |
| P-11 | ห้าม auto schema update ใน production | ADR-011 | `spring.jpa.hibernate.ddl-auto=validate` + Flyway |
| P-12 | ทุก sprint ต้องมี unit + integration + E2E + security check + human review | AI Development gate | definition of done |
| P-13 | **Legacy API contract ถูก freeze** — path/method/param/payload/status/error/auth ห้ามเปลี่ยน (ADR-015) | ADR-015 | compatibility layer + contract test ก่อนแตะ endpoint |
| P-14 | **OIDC+BFF ใช้กับ Web UI เท่านั้น** — external consumer ห้ามถูกบังคับให้ login (ADR-007) | ADR-007 | แยก security test 2 ชุด |
| P-15 | **ห้ามประกาศ technology version/storage/engine ว่า final โดยไม่มีหลักฐาน** | ADR-003/004/006 | ต้องมี spike/benchmark + ADR update |
| P-16 | **ทุกอย่างที่ยังไม่รู้ → NEED_CLARIFICATION** ไม่ใช่ assumption | ทั้งชุด | ตรวจใน consistency review |
| P-17 | Credit POC ใช้ **synthetic data + POC DB เท่านั้น** และห้ามสรุปว่า = Oracle compatible | ADR-004, ADR-013 | POC isolation + compat suite แยก |

## 2. Technology Baseline

| ชั้น | เลือก | เวอร์ชัน (ข้อเสนอ) | เหตุผล/หลักฐาน |
|---|---|---|---|
| Language (backend) | Java LTS | **25 = CANDIDATE** | Boot 4.2 รองรับ Java 17–27 (ยืนยันแล้ว) — แต่ Jakarta migration ยังไม่ผ่าน spike |
| Backend framework | Spring Boot | **4.2.x = CANDIDATE** (OSS ถึง 31 ธ.ค. 2027) | 4.0 OSS หมด 31 ธ.ค. 2026; 3.5 OSS หมด 30 มิ.ย. 2026 — **ห้าม finalize ก่อน `spike-boot-java-compat` ผ่าน** |
| Build | Maven (หรือ Gradle 8.14+/9) | — | Spring Boot 4.2 รองรับ Maven 3.6.3+ |
| Frontend | Next.js + TypeScript + Ant Design | Next.js เวอร์ชัน stable ที่ทีมยืนยัน (CLR-020) | ตามการตัดสินใจ |
| POC DB | PostgreSQL (**candidate**) | 16/17 | ดู `database/poc-database-evaluation.md` — finalize หลัง Credit CRUD POC |
| Production DB | Oracle (เดิม) | 12.2+ (UNK) | ต้องยืนยันเวอร์ชัน (CLR-014) |
| Migration | Flyway (db-specific profiles) | — | ADR-011 |
| Container | Docker + Harbor | — | ตามการตัดสินใจ |
| Orchestration | Kubernetes + NGINX Ingress | — | ตามการตัดสินใจ |
| Observability | OpenTelemetry + Micrometer | — | ตาม ADR-006 |
| Testing | JUnit 5 + Testcontainers + Playwright | — | ตามการตัดสินใจ |
| Security gate | SonarQube + Trivy + OWASP ZAP | — | ตามการตัดสินใจ |

## 3. Module Map & Dependency Rules (ADR-001)

```
┌─────────────────────────────────────────────────────────────┐
│  apps/api (Spring Boot)          apps/worker (Spring Boot)   │
│  ├─ web/adapter layer            ├─ scheduler/consumer       │
│  └─ depends on: application      └─ depends on: application  │
└───────────────┬─────────────────────────────┬───────────────┘
                │                             │
        ┌───────▼─────────────────────────────▼───────┐
        │  application (use cases, ports, transactions)│
        └───────┬─────────────────────────────┬───────┘
                │                             │
        ┌───────▼───────┐            ┌────────▼────────┐
        │  domain        │            │  domain        │
        │  (credit,      │            │  (order,       │
        │   customer,    │            │   provisioning)│
        │   payment)     │            │                │
        └───────▲────────┘            └────────▲───────┘
                │                              │
        ┌───────┴──────────────────────────────┴───────┐
        │  infrastructure (JPA/repository impl,        │
        │  Oracle/PG adapters, SOAP/Telnet clients,    │
        │  outbox, audit, security adapters)           │
        └─────────────────────────────────────────────┘
```

**Dependency rules (บังคับด้วย ArchUnit test):**

| Rule | คำอธิบาย |
|---|---|
| R1 | `domain` ไม่อ้าง `application`, `infrastructure`, `apps` |
| R2 | `application` อ้าง `domain` ได้ แต่ไม่อ้าง `infrastructure` (ใช้ port interface) |
| R3 | `infrastructure` อ้าง `application`/`domain` ได้ |
| R4 | module ข้าม module: ผ่าน **application port** หรือ domain event เท่านั้น — ห้าม import entity ของ module อื่น |
| R5 | ห้ามใช้ native SQL ใน `domain`/`application` (อนุญาตเฉพาะ `infrastructure` repository adapter) |
| R6 | `apps/api` และ `apps/worker` ห้ามมี business logic (เฉพาะ wiring/handler) |

**Bounded contexts (เริ่มต้น):** `credit`, `customer`, `payment`, `order`, `event`, `attachment`, `integration`, `iam`

## 4. Database Baseline (ADR-004 — revised)

| ประเด็น | POC | Production |
|---|---|---|
| เป้าหมาย | พิสูจน์ business logic / API / UI | แทน legacy โดยใช้ schema เดิม |
| Database | **ไม่ใช่ Oracle legacy** — PostgreSQL (ข้อเสนอ) | Oracle (schema `CAT_RTC_OM` เดิม) |
| Schema | สร้างใหม่จาก Flyway (clean-room) | ตารางเดิม + ตารางใหม่ที่อนุมัติ |
| Connection | local/dev container เท่านั้น | หลัง cutover ที่อนุมัติ |
| Driver | PostgreSQL JDBC | Oracle JDBC (ojdbc) |
| Migration | `db/migration/poc` | `db/migration/oracle` (+ baseline) |
| ข้อห้าม | ❌ ห้ามเชื่อม Oracle legacy | ❌ ห้ามแก้ object เดิมโดยไม่อนุมัติ |

**Non-negotiable:** "POC ผ่าน" **ไม่ใช่** หลักฐานว่า Oracle compatible → ต้องมี `oracle-compatibility-test-plan.md` เป็น gate แยก

## 5. Integration Baseline

| ประเด็น | Decision |
|---|---|
| การตั้งค่า | UI-managed, versioned, approved, environment-specific, secret-ref, testable, rollback ได้ |
| Credentials | เก็บใน secret store (Vault/K8s Secret) — DB เก็บเฉพาะ reference |
| Outbound | adapter + timeout + retry (idempotent) + circuit breaker + bulkhead |
| Inbound | ต้องมี auth (mTLS/OAuth2) + allowlist + rate limit |
| Observability | ทุก call บันทึกเป็น integration log (ADR-006) |

## 6. Legacy Coexistence Baseline

| ประเด็น | Decision |
|---|---|
| Write ownership | **ตารางหนึ่งมีเจ้าของการเขียนได้เจ้าของเดียว ณ เวลาใด ๆ** |
| Dual write | ❌ ห้าม uncontrolled — อนุญาตเฉพาะผ่าน outbox + reconciliation |
| Cutover | ทีละ module (strangler), มี rollback plan |
| Idempotency | ทุก write จากระบบใหม่ต้องมี idempotency key |
| Read boundary | ระบบใหม่ห้ามเขียนตารางที่ legacy ยังเป็นเจ้าของ |

## 7. Definition of Done (ต่อ sprint)

- [ ] Unit tests (coverage ตามเกณฑ์ที่กำหนด)
- [ ] Integration tests (Testcontainers กับ POC DB)
- [ ] E2E tests (Playwright) สำหรับ flow ที่เปลี่ยน
- [ ] Security check (SonarQube gate + Trivy + dependency scan)
- [ ] Code review + **human review gate**
- [ ] อัปเดตเอกสาร (ADR/register/API spec)
- [ ] ไม่มี secret ใน repo, ไม่มี `eval`, ไม่มี dynamic SQL จาก input

## 8. การทบทวน baseline

| กิจกรรม | ความถี่ |
|---|---|
| Review ADR ที่ยัง Open (ADR-005) | ทุก sprint |
| ทบทวน ownership matrix | ทุกครั้งก่อน cutover module |
| ทบทวน risk register | รายสัปดาห์ |
| Re-baseline เมื่อมีการเปลี่ยน decision | ทันที + ADR ใหม่ |
