# Spike 6 — CI/CD & Security Pipeline

| | |
|---|---|
| **Purpose** | ออกแบบและพิสูจน์ pipeline ที่มี security gate ครบ ก่อนเริ่มเขียน application จริง |
| **Scope** | build → test → scan → image → registry → deploy pipeline (**ยังไม่ deploy จริงใน Phase นี้**) |
| **Evidence / Source** | ADR-012 (Docker/Harbor/K8s), baseline §2 (SonarQube/Trivy/OWASP ZAP), ADR-011 (Flyway), `roadmap/sprint-readiness-checklist.md` Gate F |
| **Decision / Recommendation** | ทุก gate ต้องเป็น **blocking** — ไม่ใช่ advisory |
| **Status** | **`NOT_EXECUTED`** |
| **วันที่** | 2026-12-02 |
| **Related** | ADR-012, ADR-011, `technical-spikes/spike-poc-isolation.md`, `deployment/kubernetes-and-scaling.md`, `operations/monitoring-and-incident-response.md` |

> ❗ Phase นี้ **ห้าม deploy ไป K8s และห้าม push image ไป Harbor จริง** — spike นี้ทดสอบใน local/kind หรือ registry ทดสอบที่ได้รับอนุญาต

---

## 1. Pipeline Stages

```mermaid
flowchart LR
  A[Commit] --> B[Build]
  B --> C[Unit Test]
  C --> D[Integration Test<br/>Testcontainers]
  D --> E[POC Isolation Check]
  E --> F[SAST]
  F --> G[Dependency Scan]
  G --> H[Secret Scan]
  H --> I[Container Scan]
  I --> J[SBOM]
  J --> K[Image Build + Sign]
  K --> L[Registry<br/>Harbor or test registry]
  L --> M[Human Review Gate]
  M --> N[Deploy<br/>NOT IN PHASE 3]
```

---

## 2. Gate รายละเอียด

| # | Stage | เครื่องมือ (เสนอ) | Fail เมื่อ | Blocking |
|---|---|---|---|---|
| P-1 | Build | Maven/Gradle, Node | compile error | ✅ |
| P-2 | Unit test | JUnit 5 / Vitest | test fail หรือ coverage ต่ำกว่าเกณฑ์ | ✅ |
| P-3 | Integration test | Testcontainers (POC DB) | test fail | ✅ |
| P-4 | **POC isolation** | `spike-poc-isolation.md` | พบ Oracle driver/URL/credential | ✅ |
| P-5 | SAST | SonarQube | quality gate fail / critical issue | ✅ |
| P-6 | Dependency scan | OWASP Dependency-Check / Trivy fs | CVE ≥ ระดับที่กำหนด | ✅ |
| P-7 | Secret scan | gitleaks/trufflehog | พบ secret | ✅ |
| P-8 | Container scan | Trivy image | CVE ใน base image | ✅ |
| P-9 | SBOM | Syft/CycloneDX | ไม่สร้าง SBOM | ✅ |
| P-10 | Image sign | cosign | ไม่มี signature | ⚠️ ตามนโยบาย Harbor |
| P-11 | Human review | CODEOWNERS | ไม่มี reviewer | ✅ |
| P-12 | Contract test (ถ้ามี endpoint) | `spike-api-contract-test-harness.md` | diff fail | ✅ |

---

## 3. สิ่งที่ต้องพิสูจน์ใน Spike

| ID | พิสูจน์ | เกณฑ์ | ผล |
|---|---|---|---|
| CI-1 | pipeline รันครบทุก stage บน repo ตัวอย่าง | ทุก stage มีผล + เวลา | `PENDING` |
| CI-2 | gate fail ได้จริง (negative test) | ใส่ช่องโหว่/secret → fail | `PENDING` |
| CI-3 | ไม่มี credential ใน log/artifact | scan artifact | `PENDING` |
| CI-4 | SBOM ถูกสร้างและเก็บ | artifact มี SBOM | `PENDING` |
| CI-5 | image reproducible (tag immutable) | build 2 ครั้งได้ digest เดียว (หรืออธิบาย) | `PENDING` |
| CI-6 | branch protection บังคับ gate | merge ไม่ได้ถ้า fail | `PENDING` |
| CI-7 | POC isolation check ถูก include | ตาม spike 3 | `PENDING` |

---

## 4. Negative Test (บังคับ)

| # | ทำอะไร | คาดหวัง |
|---|---|---|
| N-1 | ใส่ dependency ที่มี CVE สูง | P-6 fail |
| N-2 | ใส่ secret ปลอม | P-7 fail |
| N-3 | ใส่ code ที่ SonarQube จับ (critical) | P-5 fail |
| N-4 | ใส่ `ojdbc` ใน POC module | P-4 fail |
| N-5 | ลบ reviewer | merge ถูกบล็อก |

---

## 5. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | P-1…P-9, P-11 implement และ blocking |
| AC-2 | negative test N-1…N-5 แสดงว่า fail ได้จริง (มี log) |
| AC-3 | branch protection เปิดใช้ |
| AC-4 | ไม่มี secret ใน log/artifact |
| AC-5 | ยังไม่มีการ deploy จริง / push image ไป production registry |

---

## 6. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| CLR-023 | CI runner + K8s ที่มี | Platform | OPEN |
| CLR-024 | Harbor project + retention + signing policy | Platform | OPEN |
| CLR-025 | secret store | Security | OPEN |
| — | เครื่องมือ SAST/scan ที่องค์กรมี licence | Platform + Security | **UNKNOWN** |
| — | coverage threshold ที่ต้องการ | Eng Mgmt | **UNKNOWN** |

---

## 7. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| gate เป็น advisory → ถูกข้าม | **High** | branch protection |
| scan ช้า → ทีม bypass | Medium | แยก stage ให้ขนาน |
| base image มี CVE ตลอด → alert fatigue | Medium | pinned digest + patch cadence |
| ไม่มี licence เครื่องมือ | Medium | ใช้ OSS ก่อน |
| เผลอ deploy ใน Phase นี้ | **High** | pipeline ไม่มี deploy stage จนกว่าจะอนุมัติ |

---

## 8. Related Documents

- ADR-012 — deployment platform
- `technical-spikes/spike-poc-isolation.md` — check P-4
- `technical-spikes/spike-api-contract-test-harness.md` — check P-12
- `deployment/kubernetes-and-scaling.md` — เป้าหมาย deployment (ยังไม่ทำ)
- `operations/monitoring-and-incident-response.md`
- `roadmap/sprint-readiness-checklist.md` Gate F
