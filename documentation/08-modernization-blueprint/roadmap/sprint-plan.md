# Sprint Plan (Phase 0–3 detail)

> Sprint = 2 สัปดาห์ · ทีมสมมติ: 2 backend, 1 frontend, 1 QA, 1 DevSecOps (50%), 1 architect (50%), SME (on-call)

## Definition of Done (ทุก sprint)

- [ ] Unit tests (backend ≥80% line สำหรับ module ใหม่; frontend component tests)
- [ ] Integration tests (Testcontainers กับ POC DB)
- [ ] E2E (Playwright) สำหรับ flow ที่เปลี่ยน
- [ ] Security checks: SonarQube gate + Trivy + secret scan (0 critical)
- [ ] Code review (1 senior) + **human review gate** (ไม่ merge โดย AI เพียงลำพัง)
- [ ] เอกสารอัปเดต (ADR/OpenAPI/register)
- [ ] ไม่มี: `eval`, dynamic SQL จาก input, secret, `ddl-auto` ที่ไม่ใช่ validate

## Phase 0

### Sprint 0.1 — Repository & Guardrails
| งาน | Acceptance |
|---|---|
| Multi-module skeleton (`domain`, `application`, `infrastructure`, `apps/api`, `apps/worker`) | build ผ่าน, ไม่มี logic |
| ArchUnit rules R1–R6 | test fail เมื่อ violate (มี negative test) |
| POC DB ใน Docker + Flyway `poc` | `flyway:info` ผ่าน, schema สร้างจาก 0 ได้ |
| `poc-isolation-check` | fail ถ้าเจอ ojdbc/oracle URL |
| Pre-commit: gitleaks, format | hook ทำงาน |

### Sprint 0.2 — Pipeline, Observability, Baseline
| งาน | Acceptance |
|---|---|
| CI: build → test (PG) → SAST → Trivy → image → Harbor (staging) | pipeline เขียว end-to-end |
| OTel + metrics skeleton | trace ปรากฏใน collector |
| Baseline measurement plan + เก็บข้อมูล legacy (ถ้าได้) | baseline report (หรือ UNKNOWN อย่างเป็นทางการ) |
| Workshop #1 (business rules) | CLR-001/002/006/007/010 อย่างน้อย 3 ข้อปิด |
| Workshop #2 (DB/infra) | CLR-015/014/027 + ISM-01..04 ตอบ |

---

## Phase 1 — Credit Slice

### Sprint 1.1
| งาน | Acceptance |
|---|---|
| `credit` domain model (ไม่รู้ DB) | unit test 100% business rules ที่ยืนยันได้ |
| Repository ports + PG adapter | integration test ผ่าน |
| **Oracle compatibility spike (10 queries)** | รายงานผลบน Oracle sandbox (ถ้ามี) หรือ status BLOCKED |
| OpenAPI draft (`/customers`, `/credit-limits`) | spec valid + mock server |

### Sprint 1.2
| งาน | Acceptance |
|---|---|
| Credit read/update use case + validation | tests: happy/invalid/forbidden |
| Audit L1 integration | ทุก mutation มีก่อน/หลัง |
| Idempotency (update) | request ซ้ำไม่สร้างผลซ้ำ |
| API auth (deny-by-default) | 401/403 matrix ผ่าน |

### Sprint 1.3
| งาน | Acceptance |
|---|---|
| Next.js UI: search/detail/edit (AntD) | E2E ผ่าน |
| BFF session (OIDC) | ไม่มี token ใน browser storage |
| Error surface (RFC 7807) | ไม่ leak stack/SQL |
| UAT pack + demo | stakeholder sign-off |

---

## Phase 2 — Core modules

| Sprint | งานหลัก | Acceptance |
|---|---|---|
| 2.1 | `customer` read + reference | API + UI + tests |
| 2.2 | `payment` list/record | audit + validation + tests |
| 2.3 | `attachment` (object storage, MIME allowlist, signed URL) | upload/download authz tests |
| 2.4 | IAM (OIDC hardening, role mapping, 403 matrix) | full authz matrix 100% |

---

## Phase 3 — Event/Integration

| Sprint | งานหลัก | Acceptance |
|---|---|---|
| 3.1 | outbox + worker claim (idempotent) | no duplicate ภายใต้ concurrency test |
| 3.2 | event ingestion + read model/dashboard | perf ตาม SLO (POC) |
| 3.3 | CBS/notify adapters | contract tests + timeouts/circuit breaker |
| 3.4 | integration config UI + secret resolver | maker-checker + rollback tests |
| 3.5 | broker benchmark | decision record (ADR-005) |

---

## AI Development Gates (บังคับ)

| Gate | เงื่อนไข | ผู้อนุมัติ |
|---|---|---|
| A1 | AI-generated code ต้องมี test + ผ่าน CI | CI (อัตโนมัติ) |
| A2 | PR ที่แตะ security/auth/DB ต้องมี human reviewer 2 คน | ทีม |
| A3 | PR ที่แตะ schema/migration ต้องมี DBA approval | DBA |
| A4 | PR ที่แตะ integration config/secret ต้องมี Security review | Security |
| A5 | ก่อน merge to main: no suppression (`@SuppressWarnings`/`// NOSONAR`) โดยไม่มีเหตุผล | Reviewer |

## Tracking

| Metric | เป้า |
|---|---|
| Sprint predictability (committed vs done) | ≥80% |
| Defect escape rate | ≤5% |
| Security findings/ sprint (new code) | 0 critical/high |
| CLR ปิด/ sprint | ≥2 |
