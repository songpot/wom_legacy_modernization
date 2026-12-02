# Monitoring & Incident Response

| | |
|---|---|
| **Purpose** | กำหนด observability, alerting, incident process และ on-call requirement สำหรับระบบ 24x7 |
| **Scope** | API, worker, UI, integration, database, coexistence (legacy + new) |
| **Evidence / Source** | legacy: log4j + ไฟล์ log (`WEB-INF/logs`), ไม่พบ centralized; `InsertEvent` LOG.info; `WOM*.properties` (worker config) |
| **Decision / Recommendation** | ต้องมี observability stack + on-call **ก่อน go-live** — 24x7 ที่ไม่มี on-call ไม่ใช่ 24x7 (ADR-019) |
| **Status** | `DESIGN_PROPOSED — OWNER/SEVERITY/SLA ยังไม่ยืนยัน (CLR-043)` |
| **วันที่** | 2026-12-02 |
| **Related** | `deployment/24x7-high-availability-and-disaster-recovery.md`, `performance/production-nonfunctional-requirements.md`, `integration/integration-recovery-runbook.md`, `integration/event-processing-state-machine.md`, ADR-006, ADR-019 |

---

## 1. Observability ที่ต้องมี (3 pillars + audit)

| ชั้น | อะไร | เก็บที่ไหน | Retention |
|---|---|---|---|
| Metrics | request rate/latency/error, queue depth, lease expiry, integration success | metrics store (Prometheus-compatible) | `UNKNOWN` (CLR-019) |
| Logs | application log (structured), integration log | log aggregation | `UNKNOWN` |
| Traces | OTel span ต่อ request/event | tracing backend | `UNKNOWN` |
| **Audit** | ใครเปลี่ยนอะไร (L1) | **แยกจาก app log** (ADR-006) | `UNKNOWN` |

> ❗ legacy มีเพียง log4j ไฟล์บนเครื่อง + `LOG.info` จำนวนมาก → ระบบใหม่ต้องมี **structured log + correlation id** ตั้งแต่ต้น

---

## 2. Metric ที่ต้องมี (ขั้นต่ำ)

### 2.1 API

| Metric | Type | ใช้ตัดสิน |
|---|---|---|
| `http_requests_total{path,method,status}` | counter | error rate |
| `http_request_duration_seconds` | histogram | p95/p99 vs timeout |
| `http_inflight_requests` | gauge | saturation |
| `http_request_bytes` / `response_bytes` | histogram | payload anomaly |
| `auth_failures_total{endpoint}` | counter | attack detection |

### 2.2 Worker / Event

| Metric | Type | ใช้ตัดสิน |
|---|---|---|
| `event_state_total{state}` | counter | ค้าง/ไหล |
| `event_processing_duration_seconds` | histogram | lease sizing |
| `event_attempts` | histogram | poison |
| `event_lease_expired_total` | counter | worker health |
| `event_duplicate_total` | counter | idempotency quality |
| `dead_letter_total` | counter | alert |
| `replay_total{actor}` | counter | abuse/audit |

### 2.3 Integration (ต่อระบบ — 14 รายการ)

| Metric | หมายเหตุ |
|---|---|
| `integration_calls_total{system,operation,outcome}` | outcome = ok/error/timeout |
| `integration_duration_seconds{system}` | เทียบ timeout |
| `integration_retry_total{system}` | ต้องไม่สูงเรื่อย ๆ |
| `integration_circuit_state{system}` | closed/open/half-open |
| `integration_last_success_timestamp{system}` | stale detection |

### 2.4 Database

| Metric | หมายเหตุ |
|---|---|
| connection pool usage | legacy pool 4–32 |
| query duration (per repository) | เทียบ `MaxQueryTimeout=5` |
| failed transactions | partial write risk |
| long-running queries | lock risk |

### 2.5 Coexistence

| Metric | ทำไม |
|---|---|
| traffic split legacy vs new ต่อ module | รู้ว่าย้ายจริงหรือยัง |
| legacy `.php` hit count | เกณฑ์ retire |
| reconciliation diff count | ต้องเป็น 0 |

---

## 3. Alert (ข้อเสนอ — severity ต้องรออนุมัติ)

| Alert | เงื่อนไข (PROPOSED) | Severity |
|---|---|---|
| API error rate สูง | > 5% ต่อ 5 นาที | S2 |
| API latency | p95 > timeout เดิม | S2 |
| dead letter ใหม่ | > 0 | S2 |
| worker lease expiry | > 5 ใน 15 นาที | S2 |
| integration down | last_success > 3× timeout | **S1** (ถ้าเป็น financial/HLR) |
| DB pool exhausted | > 90% ต่อ 5 นาที | S1 |
| reconciliation diff | > 0 | **S1** |
| legacy traffic ผิดปกติ (ลด/เพิ่มกะทันหัน) | เทียบ baseline | S2 |
| audit write failure | > 0 | S1 (ห้ามทำงานต่อโดยไม่มี audit) |

> ❗ ตัวเลขทั้งหมดเป็น **PROPOSED** — ต้องยืนยันกับธุรกิจ/Ops (CLR-043)

---

## 4. Dashboard ที่ต้องมี

| Dashboard | ผู้ใช้ | เนื้อหา |
|---|---|---|
| Service overview | on-call | error rate, latency, saturation ต่อ service |
| Integration health | on-call | 14 integration สถานะ + last success |
| Event pipeline | on-call | state distribution, dead letter, lease expiry |
| Coexistence | PM/Business | traffic split, module ที่ย้ายแล้ว |
| Reconciliation | Ops/DBA | diff counts รายวัน |
| Security | Security | auth failures, allowlist denies, anomaly |

---

## 5. Incident Management

### 5.1 Severity (ข้อเสนอ — ต้องอนุมัติ)

| Sev | นิยาม | ตัวอย่าง | Response (PROPOSED) |
|---|---|---|---|
| S1 | ระบบให้บริการไม่ได้ / ข้อมูลเสี่ยงเสียหาย | DB down, reconciliation diff, financial duplicate | ทันที + escalate |
| S2 | ฟีเจอร์สำคัญเสีย / degradation | integration หนึ่งล่ม, worker ค้าง | ภายใน 15 นาที |
| S3 | ผลกระทบจำกัด | endpoint หนึ่ง error, dashboard ผิด | ภายใน 1 ชม. |
| S4 | ไม่กระทบผู้ใช้ | alert noise, doc | ถัดไป |

> ตัวเลข response time เป็น **PROPOSED** — CLR-043

### 5.2 Incident flow

```mermaid
flowchart LR
  A[Detect<br/>alert/report] --> B[Triage<br/>severity]
  B --> C[Mitigate<br/>rollback/flag/block]
  C --> D[Communicate<br/>stakeholder]
  D --> E[Resolve]
  E --> F[Post-incident review]
  F --> G[Action items<br/>owner+due]
```

### 5.3 บทบาท (ยังไม่มีชื่อ — CLR-043)

| บทบาท | หน้าที่ | สถานะ |
|---|---|---|
| Incident Commander | ตัดสินใจ, สื่อสาร | `UNKNOWN` |
| Technical Lead | debug/mitigate | `UNKNOWN` |
| Comms | แจ้ง business/consumer | `UNKNOWN` |
| Scribe | timeline | `UNKNOWN` |
| Business Owner | ตัดสิน side-effect (เช่น rollback ข้อมูล) | `UNKNOWN` |

---

## 6. On-call Requirement

| # | Requirement | สถานะ |
|---|---|---|
| 1 | rotation ที่ครอบ 24x7 | ⛔ UNKNOWN |
| 2 | escalation path (L1 → L2 → vendor) | ⛔ UNKNOWN |
| 3 | runbook ต่อ integration | 🟡 `integration/integration-recovery-runbook.md` (draft) |
| 4 | access ที่จำเป็น (read-only prod, log, dashboard) | ⛔ UNKNOWN |
| 5 | ช่องทางแจ้งเตือน (pager/chat) | ⛔ UNKNOWN |
| 6 | compensation/handover policy | ⛔ UNKNOWN |

> ❗ **ห้าม declare ว่า 24x7 พร้อม** ถ้าข้อ 1–5 ไม่มีคำตอบ

---

## 7. Security Incident (แยกจาก operational incident)

| ประเภท | ตัวอย่าง | การจัดการ |
|---|---|---|
| Unauthorized access | เรียก legacy endpoint จาก IP ที่ไม่ควร | block + forensics + แจ้ง Security |
| Data exposure | `getdata.php` ถูกใช้ exfil | block + audit review + PDPA assessment (CLR-022) |
| Credential compromise | HLR/CBS credential รั่ว | rotate ทันที (secret rotation §8) |
| Supply chain | dependency vulnerable | patch + SBOM review |
| Misconfiguration | debug port เปิด | ปิด + review |

**กติกา:** security incident ต้องมี **forensic log ที่ไม่ถูกแก้** และแยกช่องทางแจ้งจาก operational alert

---

## 8. Secret & Certificate Rotation

| รายการ | ความถี่ (PROPOSED) | วิธี | สถานะ |
|---|---|---|---|
| DB credential | 90 วัน | secret store + rolling restart | ⛔ secret store UNKNOWN (CLR-025) |
| HLR/CBS credential | 90 วัน | ADR-008 config + approval | ⛔ |
| SMS/CRM API key | 90 วัน | secret ref | ⛔ |
| TLS cert (external) | ตาม cert lifetime | cert-manager/ACME หรือ manual | ⛔ CLR-061 |
| TLS cert (internal/mTLS) | ตามนโยบาย | rotation + truststore update | ⛔ |
| Signing key (image) | ตามนโยบาย | Harbor policy (CLR-024) | ⛔ |

> ทุกการ rotate ต้องมี **rollback** (เก็บ secret เวอร์ชันก่อนหน้าในช่วง transition) และต้องไม่ทำให้ legacy หยุด (credential แยกกัน — ADR-020)

---

## 9. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| CLR-019 | retention ของ log/metric/trace/audit | Compliance | OPEN |
| CLR-023 | K8s + ingress + observability stack ที่มี | Platform | OPEN |
| CLR-025 | secret store | Security | OPEN |
| CLR-041 | security monitoring ที่มีอยู่ | Security | OPEN |
| CLR-043 | severity/SLA/on-call | Business + Ops | OPEN |
| CLR-061 | cert ownership/rotation (**ใหม่**) | Security | OPEN |
| CLR-062 | เครื่องมือ observability ที่องค์กรมี (ใช้ซ้ำหรือสร้างใหม่) (**ใหม่**) | Platform | OPEN |

---

## 10. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| ไม่มี on-call → incident ค้าง | **High** | ต้องมีก่อน go-live |
| ไม่มี centralized log → debug ไม่ได้ | High | observability stack ก่อน Sprint 0 จบ |
| Alert noise → คนเพิกเฉย | Medium | tune + SLO-based alert |
| Audit เก็บปนกับ app log | High | ADR-006 แยก store |
| Secret rotation ทำ legacy พัง | High | credential แยก legacy/new |

---

## 11. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | metric ครบตาม §2 และมี dashboard ตาม §4 |
| AC-2 | alert ทุกตัวมี owner + runbook link |
| AC-3 | severity + response time ได้รับอนุมัติ |
| AC-4 | on-call rotation + escalation มีจริง |
| AC-5 | secret/cert rotation มีขั้นตอน + ทดสอบแล้ว |
| AC-6 | security incident แยกช่องทางจาก operational |

---

## 12. Related Documents

- `deployment/24x7-high-availability-and-disaster-recovery.md` — HA/DR/ops
- `performance/production-nonfunctional-requirements.md` — NFR
- `integration/integration-recovery-runbook.md` — ขั้นตอนต่อ integration
- `integration/event-processing-state-machine.md` — state/dead letter
- `security/transaction-logging-architecture.md` — audit (ADR-006)
- `security/network-flow-and-security-requirements.md` — security monitoring input
