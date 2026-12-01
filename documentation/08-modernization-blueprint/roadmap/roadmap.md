# Modernization Roadmap (Phase 0–6)

> อิงการตัดสินใจชุด Phase 2 · ระยะเวลาประมาณการ (สมมติทีม 6–8 คน) — **ยังไม่ผูกพัน**

## ภาพรวม

| Phase | เป้าหมาย | ระยะเวลา | Gate ออก |
|---|---|---|---|
| **0** | Foundation & Harness (ไม่แตะ Oracle) | 4 สัปดาห์ | ทีม/สภาพแวดล้อม/CI พร้อม + baseline |
| **1** | Vertical Slice: Credit (POC DB) | 6 สัปดาห์ | slice ผ่าน UAT บน POC |
| **2** | Customer/Payment/Attachment + IAM | 8 สัปดาห์ | module พร้อม cutover plan |
| **3** | Event/Order + Integration adapters | 10 สัปดาห์ | worker + outbox + notify |
| **4** | HLR Provisioning + Oracle sandbox hardening | 8 สัปดาห์ | compat suite ผ่าน |
| **5** | First production cutover (module เดียว) | 6 สัปดาห์ | cutover สำเร็จ + reconcile 0 |
| **6** | ขยาย cutover + ถอด legacy | ต่อเนื่อง | legacy module ปิด |

**รวมประมาณ 42 สัปดาห์ (~10 เดือน) ถึง cutover แรก; ~14 เดือนถึงถอด legacy หลัก**

---

## Phase 0 — Foundation (4 สัปดาห์)

| สัปดาห์ | งาน | Output |
|---|---|---|
| 1 | ตั้ง repo structure (multi-module), ArchUnit rules, lint + **`spike-boot-java-compat` (ADR-003)** | module skeleton + spike report |
| 2 | POC DB + Flyway profiles + Testcontainers + isolation CI + **synthetic data generator** | `poc-isolation-check` เขียว |
| 3 | Observability + auth skeleton + OpenAPI-first + mock server + **golden master fixtures ของ legacy API** | pipeline พื้นฐาน + fixtures |
| 4 | Baseline + workshops (CLR-001/002/006/007/010) + **ยื่น Oracle DBA package** | baseline + DBA request ส่งแล้ว |

**Gate G0:** 
- [ ] POC รันได้โดยไม่มี Oracle dependency (CI proof)
- [ ] ArchUnit/lint/secret-scan ผ่าน
- [ ] **Boot/Java compatibility spike เสร็จ + มีข้อสรุป SOAP stack (U-1)**
- [ ] **API contract inventory v1 + fixtures เริ่มต้น**
- [ ] **Oracle DBA request ส่งแล้ว + ได้รับการตอบรับหรือ timeline**
- [ ] CLR blocking อย่างน้อย 50% มีคำตอบ
- [ ] Baseline มีตัวเลข (หรือระบุ UNKNOWN อย่างเป็นทางการ)

---

## Phase 1 — Credit Vertical Slice (6 สัปดาห์)

| Sprint | งาน |
|---|---|
| S1 | domain `credit` + repository ports + **full CRUD** บน POC DB (`credit-poc-specification.md`); Oracle compatibility spike (query สำคัญ 10) |
| S2 | REST API ใหม่ (`/api/v1`: CRUD + idempotency + audit L1) + validation + 403 matrix |
| S3 | Next.js UI (search/detail/create/edit/deactivate) + AntD + BFF auth |
| S3b | **Compatibility layer เริ่มที่ API-RS-001 (QueryValidity)** + golden master comparison |

**Gate G1 (Definition of Done ของ slice):**
- [ ] Unit/integration (POC DB) + E2E (Playwright) ผ่าน
- [ ] Credit CRUD ครบ (ยกเว้น DELETE ที่ปิดจนกว่า CLR-038)
- [ ] Security: SAST/Trivy/ZAP baseline ผ่าน + 403 matrix
- [ ] Audit ครบทุก mutation
- [ ] ไม่มี SQL ที่ประกอบจาก input
- [ ] UAT sign-off (business)
- [ ] **Oracle compatibility spike รายงานผลแล้ว** (ไม่ใช่แค่ POC DB)
- [ ] **API-RS-001 compatibility = COMPATIBLE พร้อมหลักฐาน** (หรือ NOT_TESTED + เหตุผล)

---

## Phase 2 — Core Modules (8 สัปดาห์)

| Sprint | งาน |
|---|---|
| S4 | `customer` + reference + read API |
| S5 | `payment` (list/record) + validation + audit |
| S6 | `attachment` (object storage, MIME allowlist, signed URL) |
| S7 | IAM: OIDC integration, role mapping, 403 matrix |

**Gate G2:** 4 module ผ่าน DoD + 403 matrix 100% + reconciliation พร้อม

---

## Phase 3 — Event & Integration (10 สัปดาห์)

| Sprint | งาน |
|---|---|
| S8 | `order` aggregate + outbox + worker skeleton (idempotent claim) |
| S9 | Event ingestion API + read model/dashboard |
| S10 | Adapters: CBS (AR/BC), notify (CRM/SMS) + contract tests |
| S11 | Integration config UI (ADR-008) + secret resolver |
| S12 | Broker benchmark + decision (ADR-005) |

**Gate G3:** worker throughput ≥ 3× peak (POC), no duplicate, notify E2E

---

## Phase 4 — Provisioning & Oracle Hardening (8 สัปดาห์)

| Sprint | งาน |
|---|---|
| S13 | HLR adapter + saga/compensation + audit + dry-run mode |
| S14 | Oracle sandbox: schema `oracle`, compat suite (OC-S1..S12) |
| S15 | Performance tuning + index approval (C2) + read model |
| S16 | Full regression + security retest |

**Gate G4:** compat suite 100% (ไม่มี skip), perf ตาม SLO, DBA approvals ครบ

---

## Phase 5 — First Production Cutover (6 สัปดาห์)

| สัปดาห์ | งาน |
|---|---|
| 1–2 | Shadow read + diff = 0 |
| 3 | Dark launch |
| 4 | Canary write (test accounts) |
| 5 | Cutover + lock legacy path |
| 6 | Soak + reconcile + retrospective |

**Gate G5:** cutover criteria ครบ + rollback ทดสอบ + reconcile 0

---

## Phase 6 — Scale Cutover

| ลำดับ | Module | หมายเหตุ |
|---|---|---|
| 1 | Customer/Payment | ต่อจาก credit |
| 2 | Attachment | dual-read ไฟล์ |
| 3 | Event/Notify | ปิด legacy poller |
| 4 | Provisioning | ความเสี่ยงสูงสุด — ทำท้าย |
| 5 | IAM legacy menu | ถอด PHP ทั้งหมด |

---

## Dependencies & critical path

```mermaid
flowchart LR
    P0[Phase 0] --> P1[Credit slice]
    P1 --> P2[Core modules]
    P1 --> P4[Oracle hardening]
    P2 --> P3[Event/integration]
    P3 --> P4
    P4 --> P5[First cutover]
    P5 --> P6[Scale cutover]
    CLR["CLR-001/002/006/007/010"] -.-> P1
    CLR -.-> P3
    ISM["ISM-06/07/08, CLR-014/023"] -.-> P4
```

## ความเสี่ยงต่อ timeline

| ปัจจัย | ผลกระทบ |
|---|---|
| CLR blocking ไม่ปิด | +2–4 สัปดาห์ต่อ sprint ที่ติด |
| ไม่มี Oracle sandbox | Phase 4 เลื่อนทั้งหมด |
| SME ไม่พร้อม | Phase 1/3 เลื่อน |
| Broker decision ช้า | ไม่บล็อก Phase 1–2 (outbox) แต่กระทบ Phase 3 |
