# Sprint 0 Entry Gate

| | |
|---|---|
| **Purpose** | เกณฑ์ตัดสินว่าโครงการพร้อมเข้าสู่ Sprint 0 (harness + isolation) หรือยัง และแยกระดับความพร้อม 3 ชั้น |
| **Scope** | Governance, Documentation, Technical Spike, Implementation readiness |
| **Evidence / Source** | `roadmap/sprint-readiness-checklist.md`, `phase-3-gap-closure-report.md`, `need-clarification.md`, ADR-001…020 |
| **Decision / Recommendation** | **สถานะปัจจุบัน: Documentation Ready = PARTIAL, Technical Spike Ready = NOT READY, Implementation Ready = NOT READY** |
| **Status** | `BLOCKED` — ยังมี Blocking Gate ที่ไม่ผ่าน |
| **วันที่** | 2026-12-02 |
| **Related** | `roadmap/sprint-readiness-checklist.md`, `roadmap/sprint-plan.md`, `phase-3-gap-closure-report.md`, ADR-016…020 |

> ❗ **ห้ามประกาศ Implementation Ready** หากยังมี Gate ที่ Status = ⛔ และ Blocking = ✅

---

## 1. สรุป 3 ระดับ

| ระดับ | ความหมาย | สถานะ |
|---|---|---|
| **A. Documentation Ready** | Blueprint/ADR สอดคล้อง, inventory ครบเท่าที่รู้, unknown ถูกบันทึก, human review ผ่าน | 🟡 **PARTIAL** — เอกสารครบ แต่ human review ยังไม่เกิด และ owner ยังว่าง |
| **B. Technical Spike Ready** | มี environment, acceptance criteria, isolation strategy, test plan, ผู้รับผิดชอบ | ⛔ **NOT READY** — ไม่มี environment และไม่มีชื่อผู้รับผิดชอบ spike |
| **C. Implementation Ready** | Blueprint อนุมัติ, version ผ่าน spike, POC DB/isolation ผ่าน, CI/CD gate พร้อม, credit rule ยืนยัน, ownership ชัด, contract harness พร้อม | ⛔ **NOT READY** |

---

## 2. Gate A — Documentation Ready

| Gate | Requirement | Evidence | Owner | Status | Blocking |
|---|---|---|---|---|---|
| A-1 | Blueprint + ADR สอดคล้องกัน | `consistency-report.md` §Phase 3 | Architect | ✅ | ✅ |
| A-2 | Migration matrix ครบทุก component ที่พบ | `migration/legacy-module-migration-matrix.md` (31) | Architect | ✅ | ✅ |
| A-3 | Disposition ทุก module | `migration/legacy-module-disposition-report.md` | Architect | ✅ | ✅ |
| A-4 | API inventory (source-level) ครบ | `api/01`, `api/api-deployment-routing-inventory.md` (65) | Architect | ✅ | ✅ |
| A-5 | Integration inventory ครบ | `integration/integration-reliability-matrix.md` (14) | Architect | ✅ | ✅ |
| A-6 | DB writer inventory + lineage | `database/legacy-writer-inventory.md`, `credit-data-lineage…` | Architect + DBA | 🟡 (hidden writer ยังไม่ยืนยัน) | ✅ |
| A-7 | Unknown ทั้งหมดถูกบันทึกเป็น CLR | `need-clarification.md` (CLR-013…062) | Architect | ✅ | ✅ |
| A-8 | **Human Architecture Review ผ่าน** | approval record | Project Owner | ⛔ | ✅ |
| A-9 | Owner ต่อ module/integration ถูกระบุ | matrix §owner | Business + Eng Mgmt | ⛔ (0/34, 0/14) | ✅ |

---

## 3. Gate B — Technical Spike Ready

| Gate | Requirement | Evidence | Owner | Status | Blocking |
|---|---|---|---|---|---|
| B-1 | Spike plan ครบ 6 ฉบับ | `technical-spikes/*` | Architect | ✅ | ✅ |
| B-2 | Acceptance criteria วัดได้ต่อ spike | แต่ละ spike §Acceptance | Architect | ✅ | ✅ |
| B-3 | POC isolation strategy | `technical-spikes/spike-poc-isolation.md` | Dev + Platform | ✅ (design) / ⛔ (implement) | ✅ |
| B-4 | Test plan (contract/worker/DB) | `spike-api-contract-test-harness.md`, `spike-worker-outbox.md` | Dev | ✅ (plan) | ✅ |
| B-5 | **Environment สำหรับ spike** | CI runner + POC DB + (ถ้ามี) Oracle sandbox | Platform + DBA | ⛔ | ✅ |
| B-6 | **ผู้รับผิดชอบ spike (named)** | assignment | Eng Mgmt | ⛔ | ✅ |
| B-7 | Timebox + ลำดับ spike | plan | Eng Mgmt | ⛔ | ❌ (ไม่บล็อก A) |

---

## 4. Gate C — Implementation Ready

| Gate | Requirement | Evidence | Owner | Status | Blocking |
|---|---|---|---|---|---|
| C-1 | Blueprint อนุมัติเป็นลายลักษณ์อักษร | approval record | Project Owner | ⛔ | ✅ |
| C-2 | Spring Boot/Java version ผ่าน spike | `spike-boot-java-compat.md` RESULT | Architect | ⛔ (`NOT_EXECUTED`) | ✅ |
| C-3 | POC DB ผ่านเกณฑ์ | `spike-poc-database.md` RESULT | Dev | ⛔ | ✅ |
| C-4 | POC isolation ผ่าน (CI check เขียว + negative test) | CI logs | Dev + Platform | ⛔ | ✅ |
| C-5 | CI/CD security gate พร้อม (blocking) | `spike-cicd-security.md` RESULT | Platform | ⛔ | ✅ |
| C-6 | Credit business rules ยืนยัน | CLR-002/003/032/040/053/058 ปิด | Business | ⛔ | ✅ |
| C-7 | Ownership ของ POC slice ชัด | `database/table-to-module-ownership-matrix.md` | Business + Architect | ⛔ | ✅ |
| C-8 | API contract harness พร้อม (ก่อนพัฒนา API ที่แตะ legacy) | `spike-api-contract-test-harness.md` RESULT | Dev | ⛔ | ✅ |
| C-9 | Event/worker model ผ่าน spike (ถ้า Sprint 0 แตะ worker) | `spike-worker-outbox.md` RESULT | Dev | ⛔ | ❌ (ขึ้นกับ scope) |
| C-10 | On-call/maintenance policy (สำหรับ go-live ไม่ใช่ Sprint 0) | `operations/monitoring-and-incident-response.md` | Ops | ⛔ | ❌ (บล็อก go-live) |

---

## 5. Sprint 0 scope ที่ทำได้ทันทีเมื่อ A-8/A-9 ผ่าน

| งาน | ขึ้นกับ |
|---|---|
| สร้าง repo skeleton + module boundary (ADR-001) | A-8 |
| วาง CI pipeline + isolation check | B-5 |
| เขียน spike harness (ยังไม่รันกับ legacy) | B-5 |
| เตรียม POC schema + synthetic data generator | A-8 |
| ตั้ง ADR/CLR process ต่อ sprint | A-8 |

**ห้ามทำใน Sprint 0:** เขียน business logic, แตะ Oracle, deploy, เปลี่ยน contract

---

## 6. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| CLR-030 | ใครอนุมัติ AI-generated code + ระดับ review | Eng Mgmt | OPEN |
| CLR-043 | operational model (on-call/severity) | Business + Ops | OPEN |
| — | ใครเป็นเจ้าของ spike ทั้ง 6 | Eng Mgmt | **UNKNOWN** |
| — | CI runner อยู่ network ใด | Platform | **UNKNOWN** |

---

## 7. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| เริ่ม Sprint 0 โดยไม่มี owner | **High** | A-9 เป็น gate |
| Spike กลายเป็น implementation | High | timebox + spike code ทิ้งได้ |
| ประกาศพร้อมทั้งที่ gate ยัง ⛔ | **High** | เอกสารนี้เป็น single source ของ readiness |
| ไม่มี environment → spike ไม่เกิด | **High** | escalate ก่อน Sprint 0 |

---

## 8. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | ทุก gate มี owner + evidence + status |
| AC-2 | ไม่มี gate ใดเป็น ✅ โดยไม่มีหลักฐาน |
| AC-3 | สถานะ 3 ระดับถูกอัปเดตทุก sprint |
| AC-4 | Implementation Ready ประกาศได้เฉพาะเมื่อ Blocking ทุกข้อ ✅ |

---

## 9. Related Documents

- `roadmap/sprint-readiness-checklist.md` — Gate A–G เดิม
- `phase-3-gap-closure-report.md` — สรุปช่องว่าง
- `roadmap/sprint-plan.md`, `roadmap/roadmap.md`
- `technical-spikes/*`
