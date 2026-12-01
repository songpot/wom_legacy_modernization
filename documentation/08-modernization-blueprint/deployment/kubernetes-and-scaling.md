# Kubernetes & Scaling Design

> Design only — **ห้าม deploy ในงานนี้**

## 1. Workloads

| Workload | Kind | Replicas (min/max) | Resources (เริ่มต้น) | Scale trigger |
|---|---|---|---|---|
| `wom-web` | Deployment | 2 / 6 | 100m–500m CPU, 256–512Mi | CPU 70%, RPS |
| `wom-api` | Deployment | 2 / 10 | 500m–1 CPU, 512Mi–1Gi | CPU 70%, RPS, p95 latency |
| `wom-worker` | Deployment | 2 / 10 | 500m–1 CPU, 512Mi–1Gi | queue depth / lag |
| `outbox-relay` | Deployment (หรือ worker role) | 1 / 2 | 100m–300m | lag |
| `db-migrate` | Job (pre-deploy) | 1 | 200m | — |
| `reconcile` | CronJob | — | 200m | schedule |

> `wom-worker` **ไม่ควรมี HPA จาก CPU เพียงอย่างเดียว** — ใช้ queue depth เป็นหลัก (CPU อาจต่ำแต่ค้าง)

## 2. Probes & lifecycle

| Probe | Endpoint | ค่าเริ่มต้น |
|---|---|---|
| startup | `/actuator/health/liveness` | failureThreshold 30 × 2s |
| liveness | `/actuator/health/liveness` | period 10s, timeout 2s, fail 3 |
| readiness | `/actuator/health/readiness` (รวม DB + config) | period 5s, fail 2 |

**Graceful shutdown:**
- `terminationGracePeriodSeconds: 60`
- Spring: `server.shutdown=graceful`, `spring.lifecycle.timeout-per-shutdown-phase=30s`
- Worker: หยุดรับงานใหม่ + รองานปัจจุบันจบ (drain) — ต้องไม่ทำให้ message ค้างไม่ได้รับ ack

## 3. HA

| องค์ประกอบ | HA approach |
|---|---|
| web/api/worker | ≥2 replicas, spread across nodes (`topologySpreadConstraints`) |
| PDB | `minAvailable: 1` ต่อ deployment |
| Ingress | ≥2 replicas + `externalTrafficPolicy` ตาม infra |
| Database | Oracle HA ตาม DBA (ไม่ใช่ขอบเขตงานนี้) |
| Object storage | replicated/managed |
| Secret store | HA ตาม platform |
| Anti-affinity | กระจาย pod ข้าม node/zone |

## 4. Network policy (สรุป)

| From | To | อนุญาต |
|---|---|---|
| ingress | web, api | 443 |
| web | api | 8080 (internal) |
| api | Oracle/PG | 1521/5432 |
| api | secret store | 8200 (หรือตาม platform) |
| worker | Oracle/PG, object storage | ตาม port |
| worker | CBS/HLR/SCG/CRM/SMS | allowlist IP:port |
| api | external | ❌ (default deny) |

## 5. Secrets

| วิธี | ใช้เมื่อ |
|---|---|
| External Secrets Operator / CSI driver | แนะนำ (sync จาก Vault) |
| K8s Secret (จาก GitOps ที่เข้ารหัส) | fallback ถ้าไม่มี Vault (ISM-08) |

**ห้าม:** secret ใน ConfigMap, image layer, repo, log

## 6. Resource & scaling math

```
api_replicas ≈ ceil(peak_RPS / RPS_per_pod) × 1.3 (headroom)
worker_replicas ≈ ceil(peak_queue_depth / jobs_per_pod_per_min / 60) × 1.3
db_connections = api_replicas × api_pool + worker_replicas × worker_pool + reserve
```

> ค่าจริงต้องมาจาก load test (CLR-018) — ห้ามใช้ตัวเลขในเอกสารนี้เป็น capacity plan

## 7. Observability hooks

| ชั้น | สิ่งที่เก็บ |
|---|---|
| Metrics | RED (rate/error/duration) + pool + queue lag |
| Logs | JSON → log platform (L3) |
| Traces | OTel ไป collector |
| Alerts | error rate, p95, queue lag, pool saturation, cert expiry, config drift |

## 8. Rollout strategy

| Env | Strategy |
|---|---|
| POC | recreate |
| UAT/Staging | rolling |
| Production | canary (5% → 25% → 100%) + metric gate + auto-rollback |

## 9. Backup / DR (ระดับ design)

| รายการ | ข้อเสนอ |
|---|---|
| RTO/RPO | รอ CLR-017 |
| DB backup | ตาม DBA (RMAN) — ไม่ใช่ขอบเขตระบบใหม่ |
| Object storage | versioning + lifecycle |
| Config | Git (GitOps) + DB config backup (export รายวัน) |
| Runbook | ต้องมีก่อน go-live |

## 10. สิ่งที่ยังไม่ยืนยัน

ISM-06/07/08/09/10, CLR-017/023/024 — ห้ามสรุป capacity/HA เป็นข้อเท็จจริงก่อนได้คำตอบ
