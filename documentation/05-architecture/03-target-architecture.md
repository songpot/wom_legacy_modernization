# 05.3 — Target Architecture (PROPOSED — รออนุมัติ)

> 🔴 เอกสารนี้เป็น **ข้อเสนอ** ไม่ใช่ implementation
> ทุกการเปลี่ยน technology ที่ต่างจาก target ที่กำหนด (Next.js / Spring Boot / Oracle / REST+OpenAPI / JUnit+Playwright / SonarQube+Trivy+OWASP ZAP / Docker / Harbor / K8s+NGINX Ingress) ต้องมี ADR + อนุมัติ

## 1. หลักการออกแบบ

1. **Strangler Fig** — ค่อย ๆ แทนที่ legacy ทีละ vertical slice ไม่ big-bang
2. **Modular Monolith (เริ่มต้น)** — Spring Boot เดียว แบ่ง module ตาม bounded context; แยก service เมื่อมีเหตุผลจริง (ADR-002)
3. **Database ยังเป็น Oracle เดิม** — read/write ผ่าน JPA + native query ที่ควบคุมได้ (ADR-003)
4. **API-first** — OpenAPI 3.1 เป็น contract, generate client สำหรับ Next.js
5. **Security by design** — deny-by-default, RBAC ที่ API, audit ทุก mutation
6. **Observability** — structured log + metrics + trace ตั้งแต่ day 1
7. **No obfuscation / No eval** — source ต้องอ่าน/สแกนได้ 100%

## 2. Layered architecture

```mermaid
flowchart TB
    subgraph Client
      NX[Next.js + TypeScript<br/>Ant Design]
    end
    subgraph Edge
      ING[NGINX Ingress<br/>TLS, rate limit, WAF(optional)]
    end
    subgraph App["Spring Boot (Modular Monolith)"]
      direction TB
      SEC[Security Filter Chain<br/>OIDC/JWT, RBAC]
      subgraph Modules
        OM[Order Management]
        CR[Credit Management]
        CU[Customer & Reference]
        PY[Payment]
        EV[Event & Monitoring]
        AT[Attachment]
        IN[Integration Adapters<br/>CBS / HLR / SCG / Notify]
      end
      AUD[Audit & Outbox]
    end
    subgraph Data
      ORA[("Oracle 12.2+ (existing)")]
      OBS[(Object Storage<br/>ไฟล์แนบ)]
      MQ[(Outbox/Queue)]
    end
    subgraph Ext
      CBS[Huawei CBS]
      HLR[HLR/HSS/UDM]
      SCG[SCG/OCS]
      CRM[CRM/iSAg/SMS]
    end
    NX -->|HTTPS /api| ING --> SEC --> Modules
    Modules --> ORA
    AT --> OBS
    IN --> MQ
    IN --> CBS
    IN --> HLR
    IN --> SCG
    IN --> CRM
    AUD --> ORA
```

## 3. Module → Bounded Context

| Module | Bounded context | Aggregate หลัก | Legacy ที่แทน |
|---|---|---|---|
| OM | Order/Event lifecycle | `WorkOrder`, `NormalisedEvent` | M-01, M-02, M-06 |
| CR | Credit | `CreditLimit`, `CreditHistory` | M-08 |
| CU | Customer/Reference | `Customer`, `ReferenceCode` | M-09 |
| PY | Payment | `Payment`, `PaymentBatch` | M-10 |
| EV | Monitoring (read model) | projections | M-11 |
| AT | Attachment | `Attachment` | M-13 |
| IN | Integration | adapters (ACL) | M-03, M-04, M-05 |
| IAM | Identity/Access | `Operator`, `Role`, `Menu` | M-07 |

## 4. Cross-cutting

| Concern | แนวทาง |
|---|---|
| AuthN | OIDC (Keycloak/Entra) → JWT; session ฝั่ง browser ผ่าน BFF ของ Next.js |
| AuthZ | RBAC ที่ API (`@PreAuthorize`), scope ตาม profile/menu; **ไม่พึ่ง UI** |
| Audit | `AUDIT_LOG(entity, entity_id, action, before, after, actor, trace_id, ts)` — append-only |
| Integration | Adapter ต่อระบบ + **circuit breaker + timeout + retry (idempotent)** + contract test |
| HLR | Adapter แยก + **saga/compensation** เพราะ Telnet ไม่ transactional |
| Files | Object storage + presigned URL + AV scan + MIME allowlist (ปิด SEC-010/017) |
| Errors | RFC 7807 Problem Details + correlation id (ปิด SEC-020) |
| Config | Spring profiles + K8s ConfigMap/Secret; **ห้าม config ใน repo** |
| Migration | Flyway (versioned) แทนการรัน dump |
| Observability | Micrometer + OpenTelemetry + JSON log |

## 5. Deployment (K8s)

| Resource | ค่าเริ่มต้น |
|---|---|
| `Deployment` backend | 2+ replicas, HPA ตาม CPU/RPS |
| `Deployment` frontend (Next.js) | 2 replicas |
| `Service` + `Ingress` (NGINX) | TLS, path `/api` → backend, `/` → frontend |
| `ConfigMap`/`Secret` | config + credential (จาก vault) |
| `CronJob` | งานที่ legacy ทำด้วย poll (ถ้าคงไว้) |
| `NetworkPolicy` | จำกัด egress ไป CBS/HLR/SCG เป็น allowlist |
| Probes | liveness/readiness + startup |
| PDB | เพื่อ zero-downtime |

## 6. CI/CD pipeline (ภาพรวม)

```
PR → lint → unit (JUnit/Vitest) → build → SonarQube gate → Trivy (image+fs)
   → Playwright E2E (ephemeral env) → push Harbor → ArgoCD/Helm → K8s (dev→staging→prod)
   → DAST (OWASP ZAP baseline) บน staging → promote
```
ดูรายละเอียด `07-operations/02-cicd-and-security-gates.md`

## 7. สิ่งที่ **ไม่** เปลี่ยนในเฟสนี้

- ❌ ไม่แตะ legacy source
- ❌ ไม่ migrate DB schema (จะทำใน slice แรกที่มี migration plan)
- ❌ ไม่ deploy
- ❌ ไม่ตัดสินใจเรื่อง message broker/ vendor (ADR-005 = proposed)
