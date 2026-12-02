# Sprint Readiness Checklist

> ใช้ก่อนเริ่ม **ทุก sprint** — ถ้าข้อใดเป็น `BLOCKING` และยังไม่ผ่าน **ห้ามเริ่มงานที่ขึ้นกับข้อนั้น**
> สถานะปัจจุบัน: **NOT READY** (Blueprint ยังรอ human approval)

---

## 0. สถานะรวม

| ด้าน | สถานะ | บล็อกอะไร |
|---|---|---|
| Blueprint approval | ⛔ **รอ human review** | ทุก sprint |
| Technology version (Boot/Java) | 🟡 CANDIDATE — รอ spike | Sprint 1 (build), SOAP |
| POC DB engine | 🟡 PostgreSQL = candidate | Sprint 0.1 |
| Oracle sandbox | ⛔ ไม่มี | Phase 1 spike, Phase 4 |
| API inventory | 🟡 v1 (จาก source) — ขาด consumer/traffic | compat layer |
| Ownership (`CUSTOMER`) | ⛔ OPEN (CLR-032/040) | production write path (ไม่บล็อก POC) |
| Module inventory | ✅ 31 modules + disposition | — |
| UI coexistence decision | 🟡 ADR-016 PROPOSED — รออนุมัติ | Sprint 1.3 (UI) |
| Event processing design | 🟡 ADR-017 PROPOSED — รออนุมัติ | Worker sprint |
| External API security controls | ⛔ ไม่มีข้อมูล (CLR-034/041) | exposure/compat cutover |
| 24x7 operational model | ⛔ ไม่มี on-call/SLA (CLR-043/017) | go-live (ไม่บล็อก POC) |
| Legacy writer audit (DB) | ⛔ ยังไม่ขอ DBA (CLR-056) | production write path |

---

## 1. Gate A — Governance

| # | เงื่อนไข | สถานะ | หลักฐาน |
|---|---|---|---|
| A-1 | Blueprint ได้รับอนุมัติเป็นลายลักษณ์อักษร | ⛔ | approval record |
| A-2 | ADR ที่ยัง OPEN ถูกระบุในแผน sprint (ไม่ถือว่าตัดสินแล้ว) | ✅ | `adr/README.md` |
| A-3 | ไม่มีการเปลี่ยน decision แบบเงียบ (มี changelog) | ✅ | `consistency-report.md` |
| A-4 | ทีมเข้าใจว่าห้ามแตะ production Oracle / legacy source | ✅ | เอกสาร 08 §3 |

## 2. Gate B — Technology

| # | เงื่อนไข | สถานะ | บล็อก |
|---|---|---|---|
| B-1 | `spike-boot-java-compat` เสร็จ + รายงาน S-1…S-8 | ⛔ | ทุก sprint ที่เขียนโค้ด |
| B-2 | ตัดสิน SOAP stack (CXF/Axis2/sidecar) — U-1 | ⛔ | compat layer SOAP |
| B-3 | POC DB engine finalize + CI เขียว | 🟡 | Sprint 0.1 |
| B-4 | Flyway profiles (`poc`/`oracle`) พร้อม + `validate` | ⛔ | migration ทุกตัว |
| B-5 | `poc-isolation-check` ทำงานใน CI | ⛔ | POC isolation |

## 3. Gate C — Database / Oracle

| # | เงื่อนไข | สถานะ |
|---|---|---|
| C-1 | ส่ง `oracle-dba-request-package.md` แล้ว | ⛔ |
| C-2 | ได้ DDL ครบ + object list (ปิด UNK-016) | ⛔ |
| C-3 | ได้ NLS settings + JDBC driver ที่อนุมัติ | ⛔ |
| C-4 | มี sandbox (non-production) สำหรับ compatibility suite | ⛔ |
| C-5 | Ownership matrix อนุมัติ (อย่างน้อยตารางของ slice) | 🟡 |
| C-6 | Approval process ของ DDL ถูกยอมรับโดย DBA | ⛔ |

## 4. Gate D — API Compatibility

| # | เงื่อนไข | สถานะ |
|---|---|---|
| D-1 | Inventory v1 ครบทุก endpoint ที่พบใน source | ✅ `api/01` |
| D-2 | ได้รายชื่อ consumer + traffic profile (CLR-036) | ⛔ |
| D-3 | Golden master fixtures ของ endpoint ที่จะแตะ | ⛔ |
| D-4 | Legacy reference environment (non-prod) สำหรับเก็บ fixture | ⛔ |
| D-5 | Contract test harness (bytes-level) พร้อม | ⛔ |
| D-6 | ยืนยันว่าไม่ต้องเพิ่ม auth ให้ consumer เดิม | 🟡 (CLR-034) |

## 5. Gate E — Security

| # | เงื่อนไข | สถานะ |
|---|---|---|
| E-1 | IdP เลือกแล้ว + dev client (CLR-021) | ⛔ |
| E-2 | Role model อนุมัติ (CLR-013) | ⛔ |
| E-3 | Secret store พร้อม (CLR-025) | ⛔ |
| E-4 | PDPA/masking policy (CLR-022) | ⛔ |
| E-5 | Security test matrix (401/403/CSRF) พร้อม | ✅ |

## 6. Gate F — Delivery

| # | เงื่อนไข | สถานะ |
|---|---|---|
| F-1 | CI/CD pipeline พร้อม (build/test/scan/image) | ⛔ |
| F-2 | Harbor project + scan policy (CLR-024) | ⛔ |
| F-3 | K8s cluster + ingress (CLR-023) | ⛔ |
| F-4 | Observability stack (metrics/logs/traces) | ⛔ |
| F-5 | Definition of Done + AI review gates ประกาศให้ทีม | ✅ `07-operations/02` |

## 6.1 Gate G — Phase 3 Architecture (ใหม่)

| # | เงื่อนไข | สถานะ | บล็อก |
|---|---|---|---|
| G-1 | ADR-016 (scope + UI coexistence) อนุมัติ | ⛔ PROPOSED | Sprint 1.3 (UI) |
| G-2 | Module Routing Registry ถูกสร้าง + เจ้าของ | ⛔ | UI canary |
| G-3 | Role mapping จาก `PROFILE_MENU` จริง (CLR-013) | ⛔ | Sprint 1.3 |
| G-4 | ADR-017 (event guarantee) อนุมัติ | ⛔ PROPOSED | Worker implementation |
| G-5 | Retry policy ต่อ integration อนุมัติ (CLR-042) | ⛔ | Worker/integration |
| G-6 | ADR-018 (security boundary) + control inventory (CLR-034/041) | ⛔ | compat cutover |
| G-7 | ADR-019 + on-call/maintenance policy (CLR-043) | ⛔ | go-live |
| G-8 | ADR-020 + DBA writer audit (CLR-056) + owner (CLR-032) | ⛔ | production write |
| G-9 | Golden master fixture ครบ endpoint ที่แตะ | ⛔ | compat layer |
| G-10 | NFR ตัวเลขที่อนุมัติได้ (SLA/RTO/RPO) | ⛔ | go-live |

---

## 7. Sprint-by-sprint minimum

| Sprint | ต้องผ่าน gate |
|---|---|
| 0.1 (skeleton) | A-1, B-3, B-5 |
| 0.2 (pipeline/fixtures) | B-1, F-1, D-3, D-4 |
| 1.1 (credit domain CRUD) | B-1, B-2, B-3, C-5 |
| 1.2 (API) | B-1, E-2, E-5 |
| 1.3 (UI) | E-1, E-3, **G-1, G-2, G-3** |
| 2.x (worker) | **G-4, G-5** |
| 3.x (compat layer) | B-2, D-2…D-6, **G-6, G-9** |
| 4.x (Oracle hardening) | C-1…C-6, **G-8** |
| go-live | C-1…C-6, **G-7, G-10** |

---

## 8. กติกาการใช้ checklist นี้

1. ทุกต้น sprint: owner ตรวจ + ลงวันที่ใน PR/บันทึก
2. ถ้ามีข้อ ⛔ ที่บล็อกงาน → **หยุดและรายงาน** ไม่ใช่ "ทำส่วนอื่นไปก่อน" โดยไม่แจ้ง
3. ห้าม downgrade เกณฑ์เพื่อให้ sprint เริ่มได้
4. checklist นี้อัปเดตได้ แต่ต้องผ่าน approval (เป็นส่วนของ baseline)

---

## Sprint 0 Entry Gate (3 ระดับ)

Phase 3 เพิ่ม gate ระดับโครงการที่ต้องผ่าน **ก่อน** Gate A–G ของ sprint แรก:

| ระดับ | เอกสาร | สถานะ |
|---|---|---|
| A. Documentation Ready | [`sprint-0-entry-gate.md`](sprint-0-entry-gate.md) §2 | 🟡 PARTIAL |
| B. Technical Spike Ready | [`sprint-0-entry-gate.md`](sprint-0-entry-gate.md) §3 | ⛔ NOT READY |
| C. Implementation Ready | [`sprint-0-entry-gate.md`](sprint-0-entry-gate.md) §4 | ⛔ NOT READY |

> Gate A–G ในเอกสารนี้ = ระดับ sprint · Entry Gate = ระดับโครงการ (ต้องผ่านทั้งคู่)
