# 07.2 — CI/CD & Security Gates

> อัปเดตตาม Phase 2 baseline (ADR-002/004/006/008/011/012)

## 1. Pipeline (per merge request)

```mermaid
flowchart LR
    A[PR] --> B[lint + format]
    B --> C[unit tests]
    C --> D[build]
    D --> E[SonarQube gate]
    E --> F[Trivy fs]
    F --> G[secret scan]
    G --> H[integration tests<br/>POC DB]
    H --> I[Playwright E2E]
    I --> J[image build + Trivy image]
    J --> K[Harbor push]
    K --> L[deploy POC]
    L --> M[UAT / approval]
    M --> N[Staging: DAST + perf]
    N --> O[Production: approval gate]
```

## 2. Gates & เกณฑ์

| Gate | เครื่องมือ | เกณฑ์ (new code) | บล็อก merge? |
|---|---|---|---|
| G-LINT | Spotless/ESLint/Prettier | 0 error | ✅ |
| G-UNIT | JUnit 5 / Vitest | ผ่าน 100%; coverage ≥80% (module ใหม่) | ✅ |
| G-ARCH | ArchUnit | R1–R6 ผ่าน | ✅ |
| G-SAST | SonarQube | 0 Blocker/Critical; 0 new Major บน security hotspot | ✅ |
| G-SCA | Trivy (fs) | 0 CRITICAL; HIGH ต้องมี exception ที่อนุมัติ | ✅ |
| G-SECRET | gitleaks | 0 | ✅ |
| G-SQL | custom lint (`SQL-001…010`) | 0 | ✅ |
| G-ISOLATION | `poc-isolation-check` | POC ไม่มี Oracle dep/URL | ✅ |
| G-INT | Testcontainers (PG) | ผ่าน 100% | ✅ |
| G-E2E | Playwright | ผ่าน 100% (flow ที่เปลี่ยน) | ✅ |
| G-IMG | Trivy image | 0 CRITICAL; base image pinned | ✅ |
| G-DAST | OWASP ZAP baseline | 0 High (staging) | ⚠️ ก่อน promote |
| G-PERF | k6/Gatling | ตาม SLO (staging) | ⚠️ ก่อน promote |
| G-OCI | Oracle compatibility suite | 100% ไม่มี skip | ⚠️ nightly + ก่อน cutover |
| G-DB | Flyway validate + DBA review | ผ่าน + approval record | ✅ (ถ้ามี migration) |

## 3. Nightly / scheduled

| Job | รายละเอียด |
|---|---|
| Oracle compatibility suite | รันบน Oracle sandbox (ถ้ามี) — fail_if_any_skip |
| Full regression (E2E) | ทุก flow |
| Dependency refresh scan | Trivy DB update |
| Perf micro-benchmark | ตรวจจับ regression > 10% |
| Config drift check | integration config active version vs expected |

## 4. Branching & release

| ประเภท | กติกา |
|---|---|
| Branch | `feature/<ticket>-<slug>` |
| PR | ต้องมี description + test evidence + risk note |
| Merge | squash หลัง review ครบ (A2–A5 gates) |
| Version | SemVer + build metadata (commit SHA) |
| Image tag | `vX.Y.Z-<sha>` + digest pinned |
| Production | manual approval + window + rollback plan |

## 5. Security gate exceptions

| ประเภท | กระบวนการ |
|---|---|
| Dependency vulnerability ที่ยังไม่มี fix | สร้าง VEX/exception record + compensating control + expiry date |
| False positive ของ SAST | mark ใน SonarQube พร้อมเหตุผล + reviewer |
| ห้าม | ปิด rule ทั้ง repo / `@SuppressWarnings` โดยไม่มีเหตุผล |

## 6. Rollback

| ระดับ | ขั้นตอน |
|---|---|
| Image | deploy digest ก่อนหน้า (immutable) |
| Config | integration config rollback (ADR-008) |
| DB | compensating migration (ไม่ revert schema โดยไม่ approval) |
