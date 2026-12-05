# 05.3 — Target Architecture (PROPOSED — รออนุมัติ)

> 🔴 เอกสารนี้เป็น **ข้อเสนอ** ไม่ใช่ implementation
> **อัปเดตตาม Phase 2 baseline** — ฉบับนี้อ้าง [`../08-modernization-blueprint/architecture-decision-baseline.md`](../08-modernization-blueprint/architecture-decision-baseline.md) เป็น source of truth
> สิ่งที่เปลี่ยนจากฉบับก่อน: (1) POC ใช้ DB อื่น ไม่ใช่ Oracle, (2) แยก API และ Worker deployment, (3) module boundary + dependency rules, (4) integration config/audit/auth ตาม ADR ใหม่

## 1. หลักการออกแบบ

1. **Strangler Fig** — ค่อย ๆ แทนที่ legacy ทีละ vertical slice ไม่ big-bang
2. **Modular Monolith** (ADR-001) — boundary ชัด, บังคับด้วย ArchUnit
3. **API และ Worker แยก deployment** แต่ใช้ `domain` + `application` ร่วม (ADR-002)
4. **Database: POC = PostgreSQL (ไม่แตะ Oracle legacy) / Production = Oracle schema เดิม** (ADR-004 revised)
5. **Persistence portability** — repository/port + Flyway profiles, ห้าม uncontrolled native SQL (ADR-011)
6. **API-first** — OpenAPI 3.1 เป็น contract, generate client สำหรับ Next.js
7. **Security by design** — deny-by-default + RBAC ที่ API + audit ทุก mutation (ADR-007)
8. **Observability** — structured log + metrics + trace ตั้งแต่ day 1 (ADR-006)
9. **No obfuscation / No eval** — source ต้องอ่าน/สแกนได้ 100%

## 2. Layered architecture

```mermaid
flowchart TB
    subgraph Client
      NX[Next.js + TypeScript<br/>Ant Design + BFF]
    end
    subgraph Edge
      ING[NGINX Ingress<br/>TLS, rate limit]
    end
    subgraph App["Spring Boot — 2 deployments, shared modules"]
      direction TB
      API["apps/api<br/>REST + auth"]
      WK["apps/worker<br/>async + adapters + jobs"]
      subgraph Core["domain + application"]
        OM[order]
        CR[credit]
        CU[customer]
        PY[payment]
        EV[event]
        AT[attachment]
        IN[integration]
        IAM[iam]
      end
    end
    subgraph Data
      PG[("PostgreSQL — POC")]
      ORA[("Oracle — Production<br/>(schema เดิม)")]
      OBS[(Object storage)]
      OUT[(outbox)]
    end
    subgraph Ext
      CBS[Huawei CBS]
      HLR[HLR/HSS/UDM]
      SCG[SCG/OCS]
      CRM[CRM/iSAg/SMS]
    end
    NX -->|HTTPS /api| ING
    ING --> API
    API --> Core
    WK --> Core
    Core --> PG
    Core --> ORA
    AT --> OBS
    WK --> OUT
    WK --> CBS
    WK --> HLR
    WK --> SCG
    WK --> CRM
```

## 3. Module → Bounded Context

| Module | Aggregate หลัก | Legacy ที่แทน | Owner tables |
|---|---|---|---|
| `order` | `WorkOrder`, `NormalisedEvent`, `Outbox` | M-01, M-02, M-06 | `ORD_OUTBOX` (ใหม่) + read `NORMALISED_EVENT` |
| `credit` | `CreditLimit`, `CreditHistory` | M-08 | `CUSTOMER` (credit fields), `CREDIT_*` |
| `customer` | `Customer`, `ReferenceCode` | M-09 | `CUSTOMER`, `REFERENCE_*` |
| `payment` | `Payment`, `PaymentBatch` | M-10 | `PAYMENT*` |
| `event` | projections (read model) | M-11 | read-only |
| `attachment` | `Attachment` | M-13 | `ATTACH_HISTORY` |
| `integration` | adapters (ACL) + `IntegrationConfig` | M-03, M-04, M-05 | `INT_CONFIG*` (ใหม่) |
| `iam` | `Operator`, `Role`, `Menu` | M-07 | `ATLANTA_*`, `MENU` |

> ownership ที่แน่นอนดู [`../08-modernization-blueprint/database/table-to-module-ownership-matrix.md`](../08-modernization-blueprint/database/table-to-module-ownership-matrix.md)

## 4. Cross-cutting

| Concern | แนวทาง |
|---|---|
| AuthN | OIDC + BFF session (ADR-007) — provider-independent |
| AuthZ | RBAC ที่ API, deny-by-default, scope ตาม profile/menu |
| Audit | 5 ชั้น logging (ADR-006) + `AUD_BUSINESS_CHANGE` |
| Integration | adapter + timeout/retry/circuit breaker + **config ผ่าน UI ที่ versioned/approved/secret-ref** (ADR-008) |
| HLR | adapter แยก + saga/compensation (Telnet ไม่ transactional) |
| Files | object storage + presigned URL + MIME allowlist (ปิด SEC-010/017) |
| Errors | RFC 7807 + correlation id (ปิด SEC-020) |
| Config | ConfigMap/Secret + integration config ใน DB; **ห้าม config/secret ใน repo** |
| Migration | Flyway (`poc` / `oracle`) — **ห้าม auto DDL** |
| Jobs | worker (แทน poll loop) + CronJob สำหรับ scheduled |

## 5. Deployment (K8s) — design only

| Resource | ค่าเริ่มต้น |
|---|---|
| `Deployment` api | 2+ replicas, HPA (CPU/RPS) |
| `Deployment` worker | 2+ replicas, HPA (queue depth) |
| `Deployment` web (Next.js) | 2 replicas |
| `Service` + `Ingress` (NGINX) | TLS, path `/api` → api, `/` → web |
| `ConfigMap`/`Secret` | config + secret store reference |
| `CronJob` | reconcile/report |
| `NetworkPolicy` | egress allowlist ต่อ CBS/HLR/SCG (เฉพาะ worker) |

รายละเอียด: [`../08-modernization-blueprint/deployment/`](../08-modernization-blueprint/deployment/README.md)

## 6. CI/CD pipeline (ภาพรวม)

```
PR → lint → unit → build → SonarQube gate → Trivy (fs+image)
   → integration (POC DB) → Playwright E2E → Harbor
   → deploy POC → UAT → Staging (ZAP + perf) → Production (approval)
   + nightly: Oracle sandbox compatibility suite
```
ดู [`../08-modernization-blueprint/roadmap/`](../08-modernization-blueprint/roadmap/README.md) และ `07-operations/02-cicd-and-security-gates.md`

## 7. สถานะ implementation ที่มีจริง (POC)

> อัปเดตล่าสุด: POC ถูกสร้างแล้วใน `apps/backend` + `apps/web` — **subset** ของ architecture นี้
> รายละเอียด: [`../10-wom-backend/01-architecture.md`](../10-wom-backend/01-architecture.md)

| องค์ประกอบในเอกสารนี้ | สถานะจริง |
|---|---|
| Modular monolith + ArchUnit boundary | ✅ implement แล้ว (`wom-domain/application/infrastructure/api`) |
| API + Worker แยก deployment | 🟡 แยก module/jar แล้ว แต่ worker ยังเป็น placeholder |
| PostgreSQL POC | ✅ `wom_poc` (Postgres 17) + Flyway `poc` |
| Oracle adapter / Flyway `oracle` | ❌ ยังไม่มี (ต้องมี sandbox + approval) |
| Next.js + BFF | ✅ `apps/web` + `/api/wom/[...path]` same-origin proxy |
| OIDC + BFF session | 🟡 OIDC resource-server path มีอยู่แต่ยังไม่ผูก IdP; POC ใช้ dev API key (profile `local`) |
| RBAC deny-by-default + audit | ✅ ต่อเมนู (VIEW/INSERT/UPDATE/DELETE) + `audit.audit_entry` |
| Integration adapters (CBS/HLR/SCG/CRM) | ❌ ยังไม่มี |
| Object storage / attachment | ❌ ยังไม่มี |
| Message broker / outbox | ❌ ยังไม่มี (ADR-005 OPEN) |
| K8s / ingress / HPA | ❌ มีเพียง Docker Compose สำหรับ POC |
| OpenAPI-first client generation | 🟡 มี `openapi.yaml` ที่เขียนมือ; client ของ Web เขียนเอง |

## 8. สิ่งที่ **ไม่** เปลี่ยนในเฟสนี้

- ❌ ไม่แตะ legacy source
- ❌ ไม่ migrate/reset DB schema ในงานนี้
- ❌ ไม่ deploy
- ❌ ไม่เลือก message broker (ADR-005 OPEN) — ใช้ transactional outbox เป็น interim
