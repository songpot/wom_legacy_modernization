# Environment Architecture

## 1. Environments

| Env | Database | Legacy access | วัตถุประสงค์ | ใครใช้ |
|---|---|---|---|---|
| **Local** | PostgreSQL (container) | ❌ | dev รายบุคคล | developer |
| **POC** | PostgreSQL (container/managed) | ❌ | พิสูจน์ business/API/UI | ทีม + stakeholder |
| **CI** | PostgreSQL (Testcontainers) | ❌ | test อัตโนมัติ | pipeline |
| **UAT** | PostgreSQL หรือ Oracle sandbox (ต้องอนุมัติ) | อ่านได้เฉพาะที่อนุมัติ | ทดสอบกับผู้ใช้ | business + QA |
| **Staging** | Oracle sandbox (โครงเดียว prod) | read-only (ถ้าจำเป็น) | pre-prod verification, DAST | QA + security |
| **Production** | **Oracle (schema เดิม)** | ✅ (ระบบใหม่เป็นเจ้าของบางส่วน) | ใช้งานจริง | ops |

> ⚠️ UAT/Staging ใช้ Oracle ได้ **เฉพาะ sandbox ที่ไม่ใช่ production** และต้องอนุมัติ (CLR-014/023)

## 2. Network zoning

```mermaid
flowchart TB
    subgraph Z1["User zone"]
      U[Browser]
    end
    subgraph Z2["DMZ / Ingress"]
      ING[NGINX Ingress + TLS]
    end
    subgraph Z3["App zone (K8s)"]
      API[api pods]
      WK[worker pods]
      WEB[web pods]
    end
    subgraph Z4["Data zone"]
      ORA[(Oracle)]
      PG[(PostgreSQL POC)]
      OBS[(Object storage)]
      SEC[(Secret store)]
    end
    subgraph Z5["External"]
      CBS[CBS], HLR[HLR], SCG[SCG], CRM[CRM], SMS
    end
    U --> ING --> WEB
    ING --> API
    API --> ORA
    API --> PG
    API --> SEC
    WK --> ORA
    WK --> OBS
    WK --> CBS
    WK --> HLR
    WK --> SCG
    WK --> CRM
    WK --> SMS
```

**กฎ zone:**
- `api` ไม่มี egress ไป CBS/HLR (เฉพาะ `worker`) → ลด attack surface
- `web` ไม่ต่อ DB
- Data zone เข้าได้เฉพาะจาก app zone (NetworkPolicy)
- POC env **ห้ามมี route** ไป Oracle legacy

## 3. Isolation rules (บังคับด้วย CI + infra)

| # | Rule | ตรวจอย่างไร |
|---|---|---|
| E-1 | POC/CI ไม่มี Oracle driver dependency | dependency check (`poc-isolation-check`) |
| E-2 | POC config ไม่มี Oracle URL/SID | config validation (fail build) |
| E-3 | POC ไม่มี network path ไป Oracle | egress policy + smoke test |
| E-4 | ไม่มี secret ใน repo/image | gitleaks + Trivy |
| E-5 | image digest pinned | admission policy |
| E-6 | prod deploy ต้อง manual approve | pipeline gate |

## 4. Configuration per environment

| ชนิด | ที่เก็บ | หมายเหตุ |
|---|---|---|
| Non-secret (URL, timeout, feature flag) | ConfigMap | versioned ใน Git (GitOps) |
| Secret | Secret store (Vault/CSI) | pod resolve ตอน runtime |
| Integration config | DB `INT_CONFIG*` (ADR-008) | runtime, approved, versioned |
| Build metadata | image label | commit SHA, version |

## 5. Data handling per environment

| Env | ข้อมูล |
|---|---|
| Local/CI | synthetic seed เท่านั้น |
| POC | synthetic (≥100k rows) |
| UAT | synthetic หรือ masked subset (**ต้องอนุมัติ**) |
| Staging | masked/synthetic — **ห้าม PII จริง** เว้นแต่ approved |
| Production | ข้อมูลจริง |

## 6. Promotion path

```
feature branch → CI (PG) → PR review → merge
   → build image → Harbor (scan) → deploy POC
   → UAT (approval) → Staging (DAST + perf) → Production (approval + window)
```

## 7. สิ่งที่ต้องยืนยัน (ISM/CLR)

| ID | ประเด็น |
|---|---|
| ISM-06/07/08 | K8s cluster, Harbor, secret store มีหรือไม่ |
| ISM-09 | Network path จาก K8s ไป Oracle |
| ISM-10 | Network path ไป HLR (Telnet) |
| CLR-023/024/025 | รายละเอียด platform |
| CLR-017 | SLA/RTO/RPO → HA/DR design |
