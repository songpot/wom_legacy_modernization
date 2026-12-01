# ADR-012 — Deployment Platform (Docker / Harbor / Kubernetes / NGINX Ingress)

| | |
|---|---|
| **Status** | APPROVED |
| **Date** | 2026-12-01 |
| **Related** | ADR-002, ADR-007, ADR-008 · `deployment/` |

## Context

Legacy ไม่มี container/build pipeline ที่ตรวจสอบได้ (ไม่มี build descriptor — UNK-004) และ config ผูกกับไฟล์บนเครื่อง (CFG-04)

## Decision

| ชั้น | เลือก | ข้อกำหนด |
|---|---|---|
| Image | **Docker** (multi-stage, distroless/JRE base, non-root) | image เดียวต่อ deployment (`api`, `worker`, `web`) |
| Registry | **Harbor** | immutable tags (digest), vulnerability scan gate, retention policy |
| Orchestration | **Kubernetes** | Deployment + HPA + PDB + probes + NetworkPolicy + resource limits |
| Ingress | **NGINX Ingress** | TLS (cert-manager), rate limit, request size limit, security headers |
| Config | ConfigMap + **Secret (จาก secret store)** | ห้าม plaintext credential ใน manifest |
| CI/CD | pipeline → Harbor → GitOps (Helm/ArgoCD) | manual approval gate สำหรับ production |
| Observability | OTel collector + metrics/logs backend | SLO + alert |

### Topology (ภาพรวม)

```
Internet/Intranet
   │ HTTPS
   ▼
NGINX Ingress (TLS, WAF/rate limit)
   ├── /        → web (Next.js)      [2+ replicas]
   └── /api     → api (Spring Boot)  [2+ replicas, HPA on CPU/RPS]
                        │
                        ├── Oracle (prod) / PostgreSQL (POC)
                        ├── outbox/queue → worker [2+ replicas, HPA on backlog]
                        └── external: CBS/HLR/SCG/CRM (egress allowlist)
```

### ข้อกำหนด HA / Scaling

| ข้อ | ค่าเริ่มต้น |
|---|---|
| API replicas | ≥2, PDB ≥1 |
| Worker replicas | ≥2, HPA ตาม queue depth/lag |
| Zero downtime | rolling update, readiness gate, graceful shutdown (drain in-flight) |
| Egress | NetworkPolicy allowlist ต่อ CBS/HLR/SCG เฉพาะ worker |
| Secrets | mounted จาก secret store หรือ CSI driver |
| Non-root | `runAsNonRoot`, read-only root FS, drop capabilities |

## Consequences

**Positive:** scale แยก, deploy reproducible, secret ไม่ฝังใน image
**Negative:** ต้องมี cluster/registry/secret store (ISM-06/07/08) — ถ้าไม่มี จะบล็อก deployment design final (ไม่บล็อก POC/local dev)

## Alternatives

| ทางเลือก | เหตุผล |
|---|---|
| VM + systemd | ไม่ตอบ horizontal scaling/HA requirement |
| Serverless containers | worker ที่ต้องถือ Telnet long-lived ไม่เหมาะ |
| Docker Compose บน production | ไม่มี HA |

## Restriction

❌ **ห้าม deploy ในงานนี้** — ADR นี้กำหนดDesign เท่านั้น; การ deploy ต้องได้รับอนุมัติแยก
