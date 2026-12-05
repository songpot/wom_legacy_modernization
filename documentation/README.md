# Legacy Modernization — Analysis & Documentation Package

> **สถานะปัจจุบัน:** เอกสาร 01–28 ครอบคลุม source analysis, POC, compatibility/evidence และ readiness review; package 19–28 เป็นแผน/การประเมิน ไม่ใช่ production approval
> Legacy source ใช้เป็น read-only evidence ในงานเอกสาร ไม่มีการแก้ไขหรือนำไป execute
>
> **เพิ่มเติม (ล่าสุด):** มี **POC implementation จริง** อยู่ที่ `apps/backend` (Spring Boot)
> และ `apps/web` (Next.js) เชื่อมกันผ่าน BFF + Docker Compose — ดู
> [`10-wom-backend/`](10-wom-backend/README.md) (สถานะ `BACKEND_MODULES_READY_FOR_REVIEW`)
> งานนี้ทำบน PostgreSQL POC เท่านั้น **ไม่แตะ Oracle / ไม่ deploy production**
>
> **Integration Foundation (historical, 2026-12-05):** Integration Foundation (order/outbox/SOAP boundary) ที่
> [`12-integration-foundation/`](12-integration-foundation/README.md) — implement บน PostgreSQL POC,
> **ยังไม่เชื่อมระบบจริง** — และงาน stabilize E2E ที่ [`13-e2e-stabilization/`](13-e2e-stabilization/README.md)
> (32/32 ผ่าน, พบและแก้ defect ของ numeric id filter)

> **Reliable order processing (POC evidence):** V7 lease/retry, worker, local Mock SOAP,
> order API, synthetic order E2E และ CI ถูกเพิ่มใน working tree ที่
> [`14-reliable-order-processing/`](14-reliable-order-processing/README.md); Maven/Compose และ synthetic
> order E2E ผ่านใน isolated test volume แต่ workflow CI ยังไม่รัน และไม่ใช่ SIT/production verification
>
> **API documentation ที่ได้รับใหม่** (`legacy/document/`: PDF 154 หน้า + XLSX)
> ถูกวิเคราะห์ที่ [`11-api-documentation-analysis/`](11-api-documentation-analysis/README.md)
> — เป็น SOAP order flow ไป OCS/CBS/HLR/SCG ซึ่ง **ยังไม่ implement** และ
> **ไม่กระทบ** `/api/ui/v1` ที่มีอยู่ (มี `API-DOC-CLR-*` 25 ข้อที่ยัง OPEN)

---

## 1. ขอบเขตของงาน

เอกสารชุดนี้เป็นผลลัพธ์ของ Phase 1–7 ตามข้อกำหนดโครงการ Modernize ระบบเดิม:

| Layer | เทคโนโลยีเดิม (จาก Source Code) |
|---|---|
| Java Web App | Apache Axis 1.x SOAP (`WEB-INF` deployment), Servlet API 2.3, Log4j 1.2.8 |
| PHP Web App | PHP แบบ procedural + jQuery/Bootstrap 3.1.1, PDO/OCI (Oracle) |
| Database | Oracle 12.2 (schema `CAT_RTC_OM`), JDBC `ojdbc` 11.1 |
| Domain | Telecom Order Management / Provisioning (WOM + RTC-OM) |

**ระบบคืออะไร (CONFIRMED จาก source):** ระบบบริหารคำสั่งงาน (Work Order Management — `cat_wom`) และระบบจัดการคำขอ/เครดิต/เหตุการณ์ (RTC Order Management — `cat_rtc_om`) ของผู้ให้บริการโทรคมนาคม โดยเชื่อมต่อกับ **Huawei CBS (BSS/OCS)**, **HLR/HSS/UDM ผ่าน Telnet**, **SCG**, **CRM/iSAg** และระบบภายนอกอื่น ๆ

---

## 2. สารบัญเอกสาร

| โฟลเดอร์ | เนื้อหา | Phase |
|---|---|---|
| [`01-discovery/`](01-discovery/README.md) | Source Code Inventory, Entry Points, Configuration, Dependencies, Integrations, Jobs/File I/O | 1 |
| [`02-reverse-engineering/`](02-reverse-engineering/README.md) | Module Specification, Business Logic, Process Flow | 2 |
| [`03-requirements/`](03-requirements/README.md) | Requirement Traceability, Unknowns & Clarification | 7 |
| [`04-security/`](04-security/README.md) | Security Assessment (26 findings) | 4 |
| [`05-architecture/`](05-architecture/README.md) | System Overview, Legacy & Target Architecture, API Spec, AuthN/AuthZ, ADR | 5, 6 |
| [`06-database/`](06-database/README.md) | Table Inventory, Keys, SQL Dependency, Transactions, Data Flow | 3 |
| [`07-operations/`](07-operations/README.md) | CI/CD + Security Gates, First Vertical Slice (roadmap = pointer) | 6 |
| [`08-modernization-blueprint/`](08-modernization-blueprint/README.md) | **Phase 2 Blueprint** — decision baseline, ADR-001…012, database portability/POC→Oracle, integration config, auth, deployment, roadmap, risk register | 2 (Phase 2) |
| [`09-wom-ui-mockup/`](09-wom-ui-mockup/README.md) | UI mockup ของ WOM Event Info/Base Info/Security (ปัจจุบันต่อ backend จริงแล้ว) | — |
| [`10-wom-backend/`](10-wom-backend/README.md) | **POC implementation** — Spring Boot modules, UI API `/api/ui/v1`, database design, security/audit design, test strategy, implementation status, data migration | — |
| [`11-api-documentation-analysis/`](11-api-documentation-analysis/README.md) | **วิเคราะห์เอกสาร API ใหม่** (`legacy/document/`) — 26 SOAP endpoint, contract matrix, integration flows, business rules, error codes, NEED_CLARIFICATION, impact ต่อ backend | — |
| [12-integration-foundation/](12-integration-foundation/README.md) | **Integration Foundation POC** — order/outbox/SOAP boundary; internal synthetic Mock SOAP only | — |
| [13-e2e-stabilization/](13-e2e-stabilization/README.md) | **Historical E2E stabilization** — outcomes tied to original test data and environment | — |
| [14-reliable-order-processing/](14-reliable-order-processing/README.md) | **Reliable order POC** — worker lease/retry, local Mock SOAP and historical synthetic E2E; not SIT/production | — |
| [`15-legacy-capability-matrix/`](15-legacy-capability-matrix/README.md) | **Legacy capability inventory & gap assessment** — traceable comparison of legacy evidence, modern POC, API/DB mappings, tests, risks and roadmap; compatibility is not claimed | — |
| [`16-evidence-and-security/`](16-evidence-and-security/README.md) | **Sprint 16 evidence/security** — role-based owners, evidence requests, SIT data classification, modern authorization review, SOAP/Oracle readiness | — |
| [`17-event-compatibility/`](17-event-compatibility/README.md) | **Event behavior baseline** — Legacy query evidence, proposed synthetic golden cases, field mapping and parity status; no compatibility claim without an approved Legacy run | — |
| [`18-wsdl-contract-analysis/`](18-wsdl-contract-analysis/README.md) | **Sprint 18 SOAP/WSDL analysis** — 37 WSDL, 301 operations, embedded schema maps, faults, training comparison and adapter readiness; no production/compatibility claim | — |

## 3. Remaining workstreams and readiness packages

The following packages are **proposed documentation and evidence controls**, not approvals or proof of implementation. See the [Master Modernization Roadmap](19-master-modernization-roadmap/README.md) for status and open evidence.

| Folder | Purpose |
|---|---|
| [19 — Master Roadmap](19-master-modernization-roadmap/README.md) | Proposed workstream order, dependency/approval gates, risks; no dates or capacity inferred |
| [20 — Business Requirements](20-business-requirements/README.md) | POC capability evidence and draft WOM requirements; Business Owner acceptance pending |
| [21 — Integration Contracts](21-integration-contracts/README.md) | Candidate SOAP inventory vs static WSDL bundle; 0/301 contract-test-ready |
| [22 — Database Compatibility](22-database-compatibility/README.md) | Incomplete Oracle metadata, POC mapping and data-classification gaps |
| [23 — Security Specification](23-security-specification/README.md) | POC auth vs unapproved production identity and security controls |
| [24 — Production Architecture](24-production-architecture/README.md) | Compose evidence vs proposed Kubernetes/HA/DR architecture |
| [25 — NFR and Performance](25-nfr-performance/README.md) | Metrics and test methods without invented numeric targets |
| [26 — Migration and Cutover](26-migration-cutover/README.md) | Writer/consumer discovery, reconciliation, rollback and cutover gates |
| [27 — Development Readiness](27-development-readiness/README.md) | Candidate assessment; no business slice selected, entry gate blocked |
| [28 — Documentation Quality Review](28-documentation-quality-review/README.md) | Inventory, contradictions, cross-package traceability, open issues and final readiness decision |

> ⚠️ **ลำดับความสำคัญของเอกสาร:** [`08-modernization-blueprint/`](08-modernization-blueprint/README.md) เป็น **baseline ล่าสุด** และ supersede ข้อความที่ขัดแย้งใน 01–07 (ดู [`conflicts-and-resolutions.md`](08-modernization-blueprint/conflicts-and-resolutions.md))

---

## 4. ข้อจำกัดที่ต้องอ่านก่อน (Critical Limitations)

1. **PHP layer ถูก obfuscate 100%** — ไฟล์ PHP 191 จาก 243 ไฟล์ที่ root เป็น payload เข้ารหัส (base64 + zlib) ที่ถูก `eval()` ผ่าน `run.php`
   - ใน Phase นี้ทำ **static decode** (ไม่ execute) สำเร็จ **191/191 ไฟล์** และวิเคราะห์ได้ตามปกติ
   - อย่างไรก็ตาม **ไม่มีการ execute ใด ๆ** ตาม Safety Rule ข้อ 7 และไม่มี runtime documentation
2. **ไม่มี Database จริงให้ตรวจ** — วิเคราะห์จาก SQL dump เท่านั้น (`sql/ATLANTA_OPERATOR.sql`, 29 ตาราง)
   - **ไม่มี Sequence / Trigger / View / Procedure ใน dump** → รายการเหล่านี้เป็น `UNKNOWN`
3. **ไม่มี Build descriptor**（ไม่มี `build.xml`, `pom.xml`, `composer.json`) → dependency version มาจาก `WEB-INF/lib` และ `class/` เท่านั้น
4. **Source = production copy ที่มี backup files ปนอยู่** (764 ไฟล์ `.java` และ PHP/properties ที่มีวันที่ในชื่อ) → ต้องยืนยันว่าไฟล์ใดคือ "active"
5. **ไม่มีการเชื่อมต่อ Production DB, ไม่มีการยิง attack, ไม่มีการ deploy** ตาม Safety Rules

---

## 5. Legacy Analysis Final Report (historical inventory)

| # | รายการ | ค่า | หลักฐาน |
|---|---|---|---|
| 1 | จำนวนไฟล์ทั้งหมด (ใต้ `legacy/`) | **7,228** | `find legacy -type f` |
| 2 | ไฟล์ที่วิเคราะห์สำเร็จ | **3,201** (ดู §4.1) | — |
| 3 | Module ที่ค้นพบ | **14 logical modules** / 120 PHP endpoints | `02-reverse-engineering/` |
| 4 | Database Tables | **29** (28 business + 1 tooling artifact) | `06-database/01-table-inventory.md` |
| 5 | External Integrations | **11** | `01-discovery/05-integrations.md` |
| 6 | Security Findings | **26** (Critical 4 / High 10 / Medium 9 / Low 3) | `04-security/01-security-assessment.md` |
| 7 | Unknown / Clarification | **23** | `03-requirements/02-unknowns-and-clarifications.md` |
| 8 | Architecture Recommendation | Modular Monolith + Next.js + Spring Boot on Kubernetes (proposed target) | `05-architecture/03-target-architecture.md` |
| 9 | Roadmap | Historical 6-phase / ~14-month estimate; not a committed schedule | `07-operations/01-modernization-roadmap.md` |
| 10 | First Vertical Slice | **ยังไม่มี capability ที่ได้รับอนุมัติ**; Credit Limit remains an unverified proposal | `27-development-readiness/02-first-vertical-slice-selection.md` |
| 11 | POC ที่ implement จริง | **WOM Event Info (read-only) + Base Info/Security CRUD** บน PostgreSQL | `10-wom-backend/08-implementation-status.md` |
| 12 | Order reliability POC | Lease/retry + Worker + internal Mock SOAP + order visibility; no real integration | `14-reliable-order-processing/README.md` |

### 5.1 รายละเอียดการวิเคราะห์ไฟล์

| กลุ่ม | จำนวน | สถานะ |
|---|---|---|
| PHP root (functional endpoints) | 243 | ✅ 243 วิเคราะห์ได้ (191 decode + 52 plaintext) |
| PHP third-party (`class/PHPExcel`, `tcpdf`, `pchart*`, `nusoap.php`) | 414 | ⚠️ ระบุเวอร์ชัน/ความเสี่ยง แต่ไม่อ่านทุกบรรทัด (ไม่ใช่ business logic) |
| Java application source (`com/`) | 3,023 | ✅ โครงสร้าง + runtime ทั้งหมด; 764 เป็น dated backup (ไม่วิเคราะห์เชิงลึก) |
| Java Axis `samples/` (third-party demo) | 131 | ❌ ไม่วิเคราะห์ — ไม่ใช่ระบบงาน (ต้องยืนยันก่อนลบ) |
| `.class` binaries | 2,396 | ❌ ไม่ decompile (bytecode major=46 → JDK 1.2) |
| SQL dump | 2 | ✅ ทั้ง 2 ไฟล์ |
| Config (`*.properties`) | 50 | ✅ ตรวจ key ทั้งหมด (ค่าถูก redact) |
| WSDL/XSD/wsdd | 30 wsdd + 27 wsdl + 9 xsd | ✅ service inventory |
| Assets (gif/png/font/css/js) | ~1,300 | ❌ ไม่เกี่ยว business logic |

> **สรุป:** วิเคราะห์สำเร็จ **3,201 ไฟล์** = 100% ของไฟล์ที่มี business logic ที่อ่านได้ใน Phase นี้

---

## 6. สิ่งที่ห้ามทำจนกว่าจะได้รับอนุมัติ

- ❌ Rewrite / แก้ไข legacy source
- ❌ Deploy application ใหม่
- ❌ เชื่อมต่อ Production Database
- ❌ เปิดเผย secrets (เอกสารนี้ระบุ *ตำแหน่ง* ของ secret แต่ **ไม่แสดงค่า**)

**Next gate:** Review เอกสารชุดนี้ → อนุมัติ ADR (`05-architecture/06-adr.md`) → อนุมัติ First Vertical Slice → เริ่ม Phase 0 (baseline & harness)

---

## 7. POC implementation (เพิ่มเติมจากเอกสารวิเคราะห์)

สิ่งที่ทำแล้วและ **ไม่ใช่** ส่วนของ legacy:

| รายการ | ที่อยู่ | หมายเหตุ |
|---|---|---|
| WOM Backend (Spring Boot, modular monolith) | `apps/backend` | Java 25 + Boot 4.2.0, 6 Maven modules |
| Web UI + BFF | `apps/web` | Next.js, เรียก `/api/wom/*` → backend |
| Docker stack | `docker-compose.yml` | `db` + `api` + `web` + `worker` + internal `mock-soap`; local evidence only |
| ข้อมูล POC | `wom_poc` (PostgreSQL 17) | POC dataset/import evidence exists; source-specific classification/authorization boundary in `16-evidence-and-security/03-sit-data-classification.md` and `22-database-compatibility/07-data-quality-and-reconciliation.md` |

ข้อจำกัดที่ยังคงอยู่: ไม่มีข้อมูล production, ไม่ได้ทดสอบ Oracle/IdP จริง, dev API key
เป็นกลไกของ POC, และ business rule ที่ไม่มีใน source ถูกบันทึกเป็น `BACKEND-CLR-*`
(ดู [`10-wom-backend/09-need-clarification.md`](10-wom-backend/09-need-clarification.md))
