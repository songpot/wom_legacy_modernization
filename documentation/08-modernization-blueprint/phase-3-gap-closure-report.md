# Phase 3 — Blueprint Gap Closure Report

| | |
|---|---|
| **Status** | **`PHASE_3_BLUEPRINT_GAP_CLOSURE_READY_FOR_HUMAN_REVIEW`** |
| **Branch** | `feature/phase-2-modernization-blueprint` |
| **Phase** | 3 — Blueprint Gap Closure & Architecture Deep Dive |
| **Scope** | Documentation / analysis / architecture design เท่านั้น — **ไม่มีการเขียน production code, ไม่ migrate, ไม่ deploy** |
| **Legacy source** | read-only — ไม่ถูกแก้ไขแม้แต่ไฟล์เดียว |
| **Production Oracle** | ไม่เชื่อมต่อ |
| **วันที่** | 2026-12-02 |

> ❗ สถานะนี้ **ไม่ใช่** `IMPLEMENTATION_APPROVED`
> ห้ามเริ่ม Sprint 0 / Sprint Implementation / Production Development จนกว่า Project Owner จะอนุมัติ Blueprint อย่างเป็นทางการ

---

## 1. Summary

Phase 3 ปิดช่องว่างของ Blueprint ด้วยการตรวจ source จริง (ไม่ใช่สรุปจากเอกสารเดิม) และสร้างเอกสาร 12 ฉบับ + ADR 5 ฉบับ + อัปเดต 4 ฉบับ

**ข้อค้นพบที่เปลี่ยนความเข้าใจเดิม (สำคัญที่สุด 8 ข้อ):**

| # | เดิมเข้าใจว่า | หลักฐานใหม่ | ผลต่อ Blueprint |
|---|---|---|---|
| 1 | "PHP UI ~120 modules" | 120 คือ **จำนวนไฟล์** ไม่ใช่ module → functional module = **22** | module count และ roadmap เปลี่ยน |
| 2 | "44 SOAP services = business" | 37 เป็น business, 7 เป็น Axis demo/admin | scope การ port SOAP ลดลง |
| 3 | credit ถูกเขียนโดย module `credit` | `CUSTOMER` ถูกเขียนโดย **2 UI PHP** (`customer.php`, `process_credit.php`) และ **Java ไม่เขียน `CUSTOMER` เลย** | CLR-032 มีหลักฐานชัดขึ้น — ต้อง column-level หรือ option อื่น |
| 4 | `SUB_CREDIT_LIMIT` เป็นคู่แข่งของ `CUSTOMER` | เขียนโดย **Java เท่านั้น** จาก OCS event 200/222, key = MSISDN, `CREDIT_LIMIT_TYPE` เป็น rate-band string | เป็น **คนละ data path** ไม่ใช่ตารางซ้ำ |
| 5 | event processing ใช้ CAS claim (ดีแล้ว) | CAS ถูกต้องแต่ **ไม่มี lease/heartbeat/reaper** → event ค้าง `-1` ได้ตลอดกาล | ต้องมี ADR-017 + lease/reaper |
| 6 | legacy UI ใช้ session ร่วมกับระบบใหม่ได้ | PHP session + MD5 แยกจาก OIDC โดยสิ้นเชิง → **แชร์ไม่ได้ถ้าไม่แก้ legacy** | UI coexistence = two independent sessions (ADR-016) |
| 7 | ไม่มี DML จาก JSP | **`util.jsp` ที่ web root มี INSERT/UPDATE** `tm_document_numbers` / `account_history` | เพิ่ม module MOD-JAVA-JSP-01 (retire) + security gap |
| 8 | `process_credit.php` เป็น CRUD ธรรมดา | เป็น **business rule engine**: อ่าน `credit_history` ตาม `billed_amount` → เขียน `CUSTOMER.auto_credit_limit` → เรียก Comverse | ต้องมี CLR-058 ก่อน implement credit |

---

## 2. Current Branch & Commit

| รายการ | ค่า |
|---|---|
| Branch | `feature/phase-2-modernization-blueprint` |
| Base commit (ก่อน Phase 3) | `8fe3ea8` — `docs: align clarification register range with new items` |
| Commit ของ Phase 3 | ดู §18 (สร้างหลัง validation ผ่าน) |
| Working tree ก่อนเริ่ม | clean (ยืนยันด้วย `git status --short` = ว่าง) |

---

## 3. Files Created (12)

| # | ไฟล์ | หัวข้อ |
|---|---|---|
| 1 | `migration/legacy-module-migration-matrix.md` | 34 modules + evidence + dependencies |
| 2 | `migration/legacy-module-disposition-report.md` | Replace/Wrap/Retire + เหตุผล |
| 3 | `migration/ui-coexistence-architecture.md` | routing, session boundary, rollback, retirement criteria |
| 4 | `api/api-deployment-routing-inventory.md` | source vs runtime endpoint, 10 ช่องว่าง runtime |
| 5 | `security/external-api-security-boundary.md` | 17+ evidence, 15 gaps, 11 improvements |
| 6 | `api/api-consumer-impact-and-change-governance.md` | change class C0–C4, approval flow |
| 7 | `integration/integration-reliability-matrix.md` | 14 integrations + retry policy ต่อ operation class |
| 8 | `integration/event-processing-state-machine.md` | 11 states, lease/reaper, dead letter, replay |
| 9 | `performance/production-nonfunctional-requirements.md` | NFR + ป้ายกำกับตัวเลข + benchmark plan |
| 10 | `deployment/24x7-high-availability-and-disaster-recovery.md` | HA/DR/deployment/rollback/ops |
| 11 | `database/legacy-writer-inventory.md` | writer ต่อตาราง + hidden writer |
| 12 | `database/credit-data-lineage-and-source-of-truth.md` | 4 write paths + 5 hypotheses (ไม่ตัดสิน SoT) |
| 13 | `phase-3-gap-closure-report.md` | เอกสารนี้ |

**ADR ใหม่ (5):** `adr/ADR-016-full-modernization-scope-and-ui-coexistence.md`, `ADR-017-event-processing-guarantee.md`, `ADR-018-external-api-security-boundary.md`, `ADR-019-24x7-availability-and-dr.md`, `ADR-020-legacy-write-ownership-transfer.md`

---

## 4. Files Updated (5)

| ไฟล์ | สิ่งที่เพิ่ม |
|---|---|
| `database/oracle-dba-request-package.md` | §7 ใหม่: writer audit, credit sample (masked), NLS/JDBC, network, backup/restore, DBA-Q-13…22 |
| `need-clarification.md` | CLR-046…CLR-059 + ปรับสถานะ 8 รายการ + รายการที่ห้ามปิด |
| `architecture-decision-baseline.md` | 6 decision ใหม่, P-18…P-23, §7.1 doc map |
| `roadmap/sprint-readiness-checklist.md` | Gate G (G-1…G-10) + sprint mapping |
| `adr/README.md` | index ADR-016…020 |

---

## 5. Legacy Modules ที่ตรวจพบ

| Component | จำนวน | หมายเหตุ |
|---|---|---|
| Java files | 3,160 | 897 เป็น snapshot/sample → live 2,263 |
| PHP files | 657 | 126 snapshot → live 531 (root 120) |
| JSP (web root) | 7 | **`util.jsp` มี DML** |
| Axis `<service>` | 44 | business 37 + demo/admin 7 |
| **Module (functional)** | **34** | 22 PHP + 10 Java + 2 dead |

---

## 6. Migration Coverage

| ตัวชี้วัด | ค่า | Denominator | ยังไม่ครบ |
|---|---|---|---|
| Module ที่มี disposition | **34 / 34** | module ที่พบทั้งหมด | — (แต่ owner ยังว่าง) |
| Module ที่มี target module | 29 / 34 | ทั้งหมด | 5 = retire/no-target (SQL bridge, DDL job, JSP, dead×2) |
| Module ที่มี evidence path | **34 / 34** | ทั้งหมด | — |
| Module ที่มี **named owner** | **0 / 34** | ทั้งหมด | ❗ ต้องกรอกก่อนอนุมัติ |
| Module ที่มี acceptance criteria | 34 / 34 (ระดับ module) | — | criteria เชิงตัวเลขยังไม่มี |

> ❗ Coverage 100% ในเชิง "มี disposition" แต่ **0% ในเชิง "มีเจ้าของ"** — นี่คือช่องว่างที่สำคัญที่สุดที่เหลือ

---

## 7. API Coverage

| ตัวชี้วัด | ค่า | Denominator |
|---|---|---|
| REST/HTTP endpoint (source) | 13 | 13 ที่พบ |
| SOAP PHP (NuSOAP) | 11 | 11 |
| SOAP Java (business) | 37 | 37 (จาก 44 − 7 demo) |
| JWS | 4 | 4 (dead candidate) |
| **รวม endpoint ที่มี inventory record** | **65** | 65 |
| Endpoint ที่รู้ **consumer จริง** | 3 (CBS, CRM callback, `adjustment_sms` ← Java) | 65 |
| Endpoint ที่มี golden-master fixture | **0** | 65 |
| Runtime endpoint ที่ยืนยันได้ | **0** | 65 (ต้อง access log) |

**ช่องว่างหลัก:** consumer 62/65 = UNKNOWN, fixture 0/65, runtime path 0/65 → **compat layer ยังเริ่มไม่ได้**

---

## 8. Integration Coverage

| ตัวชี้วัด | ค่า |
|---|---|
| Integration ที่ระบุ | **14** |
| มี endpoint/timeout จาก config | 12 / 14 |
| มี retry ที่พบใน legacy | 1 / 14 (HLR เท่านั้น) |
| มี idempotency mechanism ที่ยืนยันได้ | 1 / 14 (CBS `EXTERNAL_FILE_RECORD_NR`) |
| มี compensation | 1 / 14 (`RechargeRollBack`) |
| มี reconciliation job | 1 / 14 (`HLR_VALIDITY` table) |
| มี named owner | **0 / 14** |
| Operation ที่เป็น financial/irreversible | **6** → ห้าม auto-retry |

---

## 9. Database Writer Coverage

| ตัวชี้วัด | ค่า | Denominator |
|---|---|---|
| ตารางที่มี DML จาก application (พิสูจน์ได้) | **20** | 20 |
| ตารางที่มี writer มากกว่า 1 component | **4** (`CUSTOMER` 2, `NORMALISED_EVENT` 3+DDL, `PAYMENT` 2, `ATTACH_HISTORY` 2) | — |
| ตารางที่ยืนยันว่า **ไม่มี** writer จาก app | 10 (reference/master data) | — |
| ตารางที่ยัง **UNKNOWN** | 6 (`NORMALISED_EVENT_1479/1481/1481_2`, `NORMALISED_EVENT_TEMP`, `BULK_LOAD×3`, `SCG`, `PCF` type) | — |
| Hidden writer ที่ต้องให้ DBA ตรวจ | **7 รายการ** (trigger, scheduler, cron, external app, manual SQL, bridge caller, ETL) | — |
| ตารางที่มี transaction boundary ชัดเจน | **0** (PHP ไม่พบ transaction) | — |

> 🔎 ข้อจำกัดที่บันทึกไว้: `execData.php`/`getdata.php` รับชื่อตารางจาก client → static analysis **พิสูจน์ไม่ได้ทั้งหมด** ต้องใช้ DB audit

---

## 10. Security Findings

| ระดับ | จำนวน | ตัวอย่าง |
|---|---|---|
| **Critical** | 6 | no auth บน external API, generic DML bridge, generic SELECT bridge, `adjustment_sms` ไม่มี auth, DDL จาก web, SQL injection |
| High | 6 | MD5, ไม่มี CSRF, JSP ที่ web root, Axis admin/SOAPMonitor, ไม่มี authorization ต่อ operation, ไม่มี actor audit |
| Medium | 3 | `allowedMethods="*"`, ไม่มี rate limit, PII ใน log/echo |
| **รวม gaps** | **15** | |
| Improvements ที่เสนอ (ไม่เปลี่ยน contract) | 11 | allowlist, mTLS, rate limit, audit, anomaly detection |
| Improvements ที่ **เป็น breaking** (ห้ามทำตอนนี้) | 2 | ลบ debug echo, ปิด bridge endpoint |

**สถานะ:** `SECURITY_BOUNDARY_INCOMPLETE` — ไม่สามารถสรุปว่าปลอดภัยหรือไม่ จนกว่า Network/Security จะให้ control inventory (CLR-034/041)

---

## 11. 24x7 Architecture Findings

| หัวข้อ | ผล |
|---|---|
| ตัวเลขที่ `CONFIRMED` | 2 ค่าเท่านั้น (DB pool 4–32, worker 4/64) |
| SLA / RTO / RPO | **ไม่มี** → `REQUIRES_BUSINESS_APPROVAL` (CLR-017) |
| SPOF ที่ใหญ่ที่สุด | Oracle (ต้อง DBA ยืนยัน HA/Data Guard) |
| Legacy HA mechanism | ไม่มี (in-process pool, session บนเครื่องเดียว) |
| Deployment strategy ที่เสนอ | rolling (default) / blue-green (major) / canary (compat) |
| Zero-downtime conditions | 7 ข้อ — ยังไม่ผ่านข้อ 1, 2, 4 |
| On-call / maintenance policy | **ไม่มี** → บล็อก go-live (CLR-043) |
| DR drill | ไม่มีข้อมูล |

---

## 12. NEED_CLARIFICATION Summary

| สถานะ | จำนวน | รายการสำคัญ |
|---|---|---|
| **BLOCKING** | 8 | CLR-015, CLR-026, CLR-032, CLR-034, CLR-036, CLR-040, CLR-041, CLR-053, CLR-056, CLR-058 (บางส่วน) |
| OPEN (ไม่บล็อก POC) | 25+ | CLR-013, 017, 018, 019, 020, 021, 022, 023, 024, 025, 027, 028, 029, 030, 031, 033, 035, 037, 038, 039, 042, 043, 044, 045, 046…059 |
| PARTIALLY ANSWERED | 4 | CLR-003, CLR-036, CLR-042, CLR-045 |
| **CLOSED / VERIFIED ใน Phase 3** | **0** | ✅ ถูกต้องตามกติกา (ห้ามปิดเอง) |
| รายการใหม่ใน Phase 3 | **14** | CLR-046…CLR-059 |

---

## 13. Blocking Items (ต้องแก้ก่อน proceed)

| # | Blocking | ผลกระทบ | ใครต้องแก้ |
|---|---|---|---|
| B-1 | **ไม่มี named owner ต่อ module/ตาราง** (CLR-015) | cutover ไม่ได้ | Business Owner |
| B-2 | **`CUSTOMER` ownership + source of truth** (CLR-032/040) | production write path ไม่ได้ | Business + Architect + DBA |
| B-3 | **Network/security control inventory** (CLR-034/041) | ยืนยัน exposure ไม่ได้ | Network + Security |
| B-4 | **Consumer list + traffic** (CLR-036) | compat layer + retire ไม่ได้ | API Owner |
| B-5 | **DB hidden writer audit** (CLR-056) | ownership transfer ไม่ได้ | DBA |
| B-6 | **Credit business rule** (CLR-058, CLR-053) | implement credit ไม่ได้ | Business + OCS owner |
| B-7 | **HLR commands ที่ห้าม automate** (CLR-026) | provisioning adapter ไม่ได้ | Network Ops |
| B-8 | **On-call/maintenance/SLA** (CLR-017/043) | go-live ไม่ได้ | Business + Ops |

---

## 14. Architecture Decisions ที่เสนอ (รออนุมัติ)

| ADR | เรื่อง | สถานะ |
|---|---|---|
| ADR-016 | Full scope + UI coexistence (two independent sessions) | **PROPOSED** |
| ADR-017 | Event processing: at-least-once + lease/reaper | **PROPOSED** |
| ADR-018 | External API security boundary (network compensating controls) | **PROPOSED** |
| ADR-019 | 24x7 availability/deployment/DR | **PROPOSED** (RTO/RPO NOT DECIDED) |
| ADR-020 | Write ownership transfer บังคับด้วย DB privilege | **PROPOSED** |

**ยังไม่ finalize (คงเดิม):** ADR-003 (Boot/Java version), ADR-004 (POC engine), ADR-005 (broker), ADR-006 (logging storage)

---

## 15. Technical Risks (ใหม่/ยกระดับ)

| ID | Risk | ระดับ | ที่มา |
|---|---|---|---|
| R-P3-01 | Event ค้าง `-1` สะสม (ไม่มี reaper) | **High** | `InsertEvent` |
| R-P3-02 | `CUSTOMER` มี 2 UI เขียนทับกันระหว่าง coexist | **High** | decoded source |
| R-P3-03 | `CUSTOMER` vs `SUB_CREDIT_LIMIT` ไม่ sync | **High** | lineage analysis (H-5) |
| R-P3-04 | `process_credit.php` ไม่มี transaction → partial state + Comverse fail | **High** | decoded source |
| R-P3-05 | `util.jsp` (web root) มี DML | **High** | `util.jsp:287,489` |
| R-P3-06 | Retire `execData` เร็ว → legacy UI 120 ไฟล์หยุด | **High** | decoded `credit.php` |
| R-P3-07 | Static analysis มองไม่เห็น writer ผ่าน generic bridge | Medium | ข้อจำกัดวิธี |
| R-P3-08 | Auth สองชุด → operator สับสน/session ค้าง | Medium | ADR-016 |

---

## 16. Human Decisions Required

| # | ต้องการ decision | ตัวเลือก | ผู้อนุมัติ |
|---|---|---|---|
| D-1 | อนุมัติ Blueprint Phase 3 ทั้งชุด | อนุมัติ / แก้ไข / ตีกลับ | Project Owner |
| D-2 | UI coexistence model | Option A (สอง session) / อื่น | Project Owner + Architect |
| D-3 | Event guarantee | at-least-once (แนะนำ) / อื่น | Architect + Business |
| D-4 | Security posture ของ legacy API | network compensating controls / ระงับการ expose | Security + Business |
| D-5 | `CUSTOMER` ownership | A/B/C/D (ADR-009 §2) | Business + Architect |
| D-6 | ลำดับ module ที่จะ migrate | ตาม CLR-016 | Business |
| D-7 | SLA/RTO/RPO | ต้องกำหนด | Business + Ops |
| D-8 | อนุมัติส่ง DBA request package | ใช่/ไม่ | Project Owner |

---

## 17. Validation Results

| # | การตรวจ | ผล |
|---|---|---|
| 1 | Legacy source ไม่ถูกแก้ | ✅ `git status` ไม่มีไฟล์ใต้ `legacy/` |
| 2 | ไม่มี production code / migration script | ✅ ไม่มีไฟล์นอก `documentation/` |
| 3 | ไม่มี secret/credential ในเอกสาร | ✅ ค่า password ถูก redact ทั้งหมด (`<REDACTED>`) |
| 4 | Markdown internal links | ✅ ตรวจแล้ว (ดู §17.1) |
| 5 | ไม่มีอักขระ CJK/จีนในเอกสารใหม่ | ✅ ตรวจแล้ว |
| 6 | ADR index ตรงกับไฟล์ | ✅ 15 → 20 (ADR-014 สงวน) |
| 7 | Baseline สอดคล้องกับ ADR | ✅ เพิ่ม P-18…P-23 + §7.1 |
| 8 | NEED_CLARIFICATION สอดคล้องทุกเอกสาร | ✅ CLR ที่อ้างในเอกสารใหม่มีอยู่ในทะเบียน |
| 9 | ทุก module มี disposition | ✅ 34/34 |
| 10 | ทุก API มี inventory record | ✅ 65/65 (runtime = UNKNOWN ระบุชัด) |
| 11 | ทุก integration มี reliability record | ✅ 14/14 |
| 12 | ทุก writer มี evidence หรือ UNKNOWN | ✅ |
| 13 | Batch/scheduled job ไม่ถูกละเลย | ✅ ระบุ 4 + CLR-046 |

### 17.1 รายละเอียดการตรวจ link/encoding

- ตรวจ link ทุกไฟล์ `.md` ใต้ `documentation/08-modernization-blueprint/`
- ตรวจว่าไม่มีลิงก์ชี้ไฟล์ที่ไม่มีอยู่
- ตรวจ encoding ว่าไม่มีอักขระจีน/ญี่ปุ่น/เกาหลีหลุดเข้าเอกสาร (พบและแก้ระหว่างทาง 5 บรรทัด ใน 5 ไฟล์)

---

## 18. Git Commit

| รายการ | ค่า |
|---|---|
| Branch | `feature/phase-2-modernization-blueprint` |
| Commit | สร้างในขั้นตอนสุดท้ายของ Phase 3 (ดู `git log -1`) |
| ไฟล์ที่ commit | เฉพาะ `documentation/08-modernization-blueprint/**` |
| Push | **ยังไม่ push** — รอคำสั่ง Project Owner |

> เหตุผลที่ยังไม่ push: การ push ไป remote เป็นการกระทำภายนอกที่ต้องได้รับการยืนยัน แม้ branch นี้จะเคย push มาก่อน

---

## 19. Recommended Next Phase

| ลำดับ | งาน | เหตุผล |
|---|---|---|
| 1 | **Human Architecture Review** ของ Phase 3 (D-1…D-8) | gate ตามกำหนด |
| 2 | ส่ง `database/oracle-dba-request-package.md` (§7) ให้ DBA | ปลด CLR-014/048/055/056 + credit sample |
| 3 | ขอ access log 30–90 วัน (sanitized) จาก Ops | ปลด CLR-036 + runtime endpoint |
| 4 | ขอ network flow/security control จาก Network+Security | ปลด CLR-034/041/044 |
| 5 | Business workshop: credit rule + owner | ปลด CLR-032/040/058 |
| 6 | Phase 4: Golden-master fixture collection (non-prod legacy) | เริ่ม compat layer ได้ |
| 7 | หลังอนุมัติ: Sprint 0 (harness + isolation) ตาม Gate A–G | เริ่ม implementation |

> ❗ **ห้ามเริ่ม Sprint 0 ก่อนได้อนุมัติ Blueprint อย่างเป็นทางการ**
