# 24x7 High Availability & Disaster Recovery Architecture

| | |
|---|---|
| **Status** | `PROPOSED_ARCHITECTURE` — ตัวเลขทั้งหมดต้องผ่าน approval |
| **Driver** | Project Owner D1: ให้บริการ 24x7 |
| **Constraint** | ห้ามกำหนด SLA/RTO/RPO เอง · ห้าม deploy · ห้ามสร้าง K8s cluster |
| **วันที่** | 2026-12-02 |

---

## 1. หลักการ

| # | หลักการ |
|---|---|
| H-1 | **24x7 ≠ ไม่มี maintenance** — ต้องมี maintenance policy ที่ธุรกิจอนุมัติ (CLR-028/043) |
| H-2 | Availability ของ WOM = **ค่าที่ต่ำที่สุดของ dependency** (Oracle, HLR, CBS) — ต้องขอ dependency SLO ก่อน |
| H-3 | ทุก component ต้อง **scale horizontally** หรือมี HA ที่พิสูจน์ได้ — single instance = single point of failure |
| H-4 | Deployment ต้อง **backward-compatible** กับ version ที่รันอยู่ (N และ N−1 ทำงานพร้อมกันได้) |
| H-5 | State ต้องอยู่ที่ DB/queue ไม่ใช่ใน memory ของ pod |
| H-6 | **ห้ามออกแบบ auto-failover ของ network element (HLR)** — การสลับระบบเครือข่ายต้องมีคนตัดสิน |
| H-7 | RTO/RPO ต้องมาจากธุรกิจ + DBA ยืนยันความเป็นไปได้ — ไม่ใช่จากเอกสารนี้ |

---

## 2. Legacy reality (สิ่งที่ต้องแทนที่)

| ประเด็น | Legacy | ผลต่อ HA |
|---|---|---|
| Java worker | in-process thread pool (`NoOfWorker`) ใน Tomcat | pod ตาย = งานในมือหาย (ไม่มี lease) |
| PHP | stateless ต่อ request แต่ session อยู่บน server เดียว | session หายเมื่อเครื่องล่ม |
| DB | Oracle single endpoint (dev host ใน config) | ต้องยืนยัน HA/Data Guard จริง (DBA) |
| Config | ไฟล์ properties + `hlr_switch.sh` (copy ไฟล์) | เปลี่ยน env = manual + เสี่ยง |
| Deploy | copy WAR/PHP ไฟล์ | ไม่มี rolling/rollback ที่เป็นระบบ |
| Monitoring | log4j + ไฟล์ log | ไม่มี centralized |
| `maintain_partition.php` | DDL จาก web | operation ที่อันตราย |

---

## 3. Target Topology (proposed)

```mermaid
flowchart TB
  subgraph Edge
    DNS[DNS / VIP]
    ING1[Ingress replica 1]
    ING2[Ingress replica 2]
  end
  subgraph App
    API1[API pod 1]
    API2[API pod N]
    WK1[Worker pod 1]
    WK2[Worker pod N]
    UI1[Next.js pod 1]
    UI2[Next.js pod N]
  end
  subgraph Data
    ORA[(Oracle primary)]
    ORADR[(Oracle standby / DR)]
    MQ[(Broker<br/>ยังไม่เลือก)]
  end
  subgraph Ext
    HLR[(HLR/UDM)]
    CBS[(CBS/OCS)]
    OTHER[(SCG/IMS/PCF/SMS/CRM)]
  end
  DNS --> ING1 & ING2
  ING1 --> UI1 & API1
  ING2 --> UI2 & API2
  API1 & API2 --> ORA
  API1 & API2 --> MQ
  WK1 & WK2 --> MQ
  WK1 & WK2 --> ORA
  WK1 & WK2 --> HLR & CBS & OTHER
  ORA -.-> ORADR
```

> ทุกกล่องเป็น **ข้อเสนอเชิงสถาปัตยกรรม** — จำนวน replica จริงต้องรอ benchmark (CLR-018) และ infra confirmation (CLR-023)

---

## 4. Component HA

| Component | HA mechanism (proposed) | ป้าย | ความเสี่ยง |
|---|---|---|---|
| Ingress | ≥2 replica + VIP/DNS failover | `REQUIRES_INFRA_CONFIRMATION` | ต้องยืนยันว่า VIP มีจริง |
| API | ≥2 replica, stateless, PDB-less | `PROPOSED` | session ต้องอยู่ใน BFF cookie |
| Worker | ≥2 replica + lease/claim (ไม่ใช่ leader-only) | `PROPOSED` | ต้องมี reaper |
| UI | ≥2 replica | `PROPOSED` | — |
| Broker | HA mode ของ broker ที่เลือก | `UNKNOWN` (ADR-005) | ยังไม่เลือก |
| Oracle | ขึ้นกับ DBA (RAC/Data Guard) | `REQUIRES_INFRA_CONFIRMATION` | **SPOF ที่ใหญ่ที่สุด** |
| Secret store | HA ตาม product | `REQUIRES_INFRA_CONFIRMATION` | CLR-025 |

### 4.1 Failure scenarios

| Scenario | พฤติกรรมที่ต้องการ | กลไก |
|---|---|---|
| Pod ตาย | request อื่นรับต่อ, event ที่ถืออยู่ถูก reaper ปลด | readiness/liveness + lease |
| Node ตาย | pod ถูก schedule ใหม่ | anti-affinity |
| AZ/DC fail | ระบบยังให้บริการ (ถ้ามี multi-AZ) | topology ที่ infra ยืนยัน |
| Ingress ตัวหนึ่งตาย | traffic ไปอีกตัว | health check + VIP |
| DB failover | connection pool reconnect, ไม่มี data loss ตาม RPO | DBA procedure |
| Network ไป HLR ขาด | **ไม่ retry mutation**, event → MANUAL_REVIEW | timeout + circuit breaker |
| Broker ล่ม | ingress ชะลอ/ปฏิเสธ (ใหม่) — legacy endpoint ต้องไม่เปลี่ยน behavior | backpressure |
| Secret store ล่ม | **fail closed** (ADR-008) | cache TTL สั้น + deny |

> ⚠️ "fail closed" อาจทำให้ระบบหยุดทั้งระบบ — ต้องตกลงกับธุรกิจว่า acceptable หรือไม่ (CLR-043)

---

## 5. Deployment Strategy

| กลไก | ใช้กับ | ข้อกำหนด |
|---|---|---|
| **Rolling** | API, UI, worker | `maxSurge`/`maxUnavailable` + readiness gate + N/N−1 compatible |
| **Blue/Green** | major change ของ API | ต้องมี DB compatible ทั้งสองสี (expand/contract) |
| **Canary** | compat layer ต่อ endpoint | flag ต่อ endpoint (rollback = ปิด flag) |
| **Feature flag** | module cutover | default = legacy |
| **DB expand/contract** | ทุก schema change | เพิ่มก่อน → ใช้ → ลบทีหลัง (ห้าม destructive ในรอบเดียว) |

### 5.1 Zero/Near-Zero Downtime Conditions

| # | เงื่อนไข | สถานะ |
|---|---|---|
| 1 | API backward compatible (N−1 clients ยังทำงาน) | ต้องบังคับด้วย contract test |
| 2 | DB migration แบบ expand/contract | ต้องมี process (ADR-011 + DBA approval) |
| 3 | Session ไม่ผูกกับ pod | BFF stateless + OIDC |
| 4 | Worker graceful shutdown (คืน lease) | ต้อง implement |
| 5 | Connection pool drain | ต้องตั้งค่า |
| 6 | Legacy PHP ยังรันอยู่ระหว่าง coexist | ✅ (ไม่แตะ) |
| 7 | ไม่มี DDL blocking (Oracle lock) | ต้องประสาน DBA |

> ❗ legacy endpoint ที่ frozen: การ deploy ใหม่ **ห้ามเปลี่ยน timeout/behavior** แม้ชั่วคราว

---

## 6. Rollback

| ระดับ | กลไก | ข้อจำกัด |
|---|---|---|
| Image | Harbor immutable tag → deploy version ก่อนหน้า | ต้องเก็บ N−1 ไว้ |
| Config | integration config rollback (ADR-008) | — |
| Feature flag | ปิด flag | ทันที |
| API contract | **ไม่มี rollback ที่เปลี่ยน contract** — ห้ามทำตั้งแต่แรก | — |
| DB | **ไม่ rollback schema ย้อนหลังแบบ destructive** — ใช้ forward fix | ต้องมี DBA |
| Data | compensating action + reconciliation | ตาม `migration/cutover-and-reconciliation.md` |

---

## 7. Disaster Recovery

| หัวข้อ | ค่า | ป้าย |
|---|---|---|
| RTO | — | `REQUIRES_BUSINESS_APPROVAL` (CLR-017) |
| RPO | — | `REQUIRES_BUSINESS_APPROVAL` (CLR-017) |
| DR site | — | `UNKNOWN` (มีหรือไม่ ไม่ทราบ) |
| DB replication | — | `REQUIRES_INFRA_CONFIRMATION` |
| Backup (DB) | — | `REQUIRES_INFRA_CONFIRMATION` (DBA) |
| Backup (object/attachment) | — | `REQUIRES_INFRA_CONFIRMATION` |
| Restore test | — | `REQUIRES_INFRA_CONFIRMATION` |
| Failover procedure | — | ต้องเขียน + drill |
| Failback | — | ต้องเขียน |
| DR drill frequency | — | `REQUIRES_BUSINESS_APPROVAL` |
| Runbook | — | `UNKNOWN` (CLR-054) |

> ❗ การขอข้อมูล backup/restore อยู่ใน `database/oracle-dba-request-package.md` แล้ว — **ห้ามสรุปว่า DR พร้อม** จนกว่าจะมีผล drill

---

## 8. Operations Model

| ด้าน | ข้อกำหนด | ป้าย |
|---|---|---|
| Monitoring | metrics + dashboards ต่อ endpoint/integration | `PROPOSED` |
| Alerting | ตาม severity + on-call routing | `REQUIRES_BUSINESS_APPROVAL` |
| Log aggregation | centralized + retention | `UNKNOWN` (CLR-019) |
| Tracing | OTel, propagate correlation id | `PROPOSED` |
| On-call | rotation, escalation | `UNKNOWN` (CLR-043) |
| Incident severity | นิยาม S1–S4 | `REQUIRES_BUSINESS_APPROVAL` |
| Escalation path | — | `UNKNOWN` |
| Capacity planning | รายไตรมาส | `REQUIRES_BENCHMARK` |
| Change management | ตาม `api/api-consumer-impact-and-change-governance.md` | `PROPOSED` |
| Post-incident review | ทุก S1/S2 | `PROPOSED` |

---

## 9. Coexistence-specific HA concerns

| ประเด็น | ความเสี่ยง | มาตรการ |
|---|---|---|
| Legacy PHP ล่ม | operator ใช้ module ที่ยังไม่ย้ายไม่ได้ | HA ของ PHP ตาม infra เดิม — **ห้ามแตะ** |
| New UI ล่ม | module ที่ย้ายแล้วใช้งานไม่ได้ | rollback ไป legacy (ถ้ายังไม่ retire) |
| DB shared | query หนักจากระบบใหม่กระทบ legacy | resource limit + separate service account + index review |
| Event table โต | partition maintenance (legacy job) อาจชนกับ worker ใหม่ | ต้องประสานช่วงเวลา + ownership (CLR-055) |
| Config divergence | legacy properties vs new config ไม่ตรง | checksum + review (ADR-008) |

---

## 10. สิ่งที่ห้าม

| ❌ | เหตุผล |
|---|---|
| ประกาศ RTO/RPO ในเอกสารนี้ | ต้องธุรกิจอนุมัติ |
| ออกแบบ auto-failover ไป HLR สำรอง | เปลี่ยน state เครือข่ายโดยไม่มีคนตัดสิน |
| ใช้ single replica ใน production | SPOF |
| Rolling deploy โดยไม่มี N−1 compatibility | downtime |
| DDL + code ในรอบเดียว | rollback ไม่ได้ |
| อ้างว่า "24x7" โดยไม่มี on-call | ไม่มีใครตอบ incident |

---

## 11. Open Items

CLR-017, CLR-018, CLR-019, CLR-023, CLR-024, CLR-025, CLR-028, CLR-043, CLR-054, ADR-005 (broker), ADR-019 (HA/DR decision)

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | ออกแบบ HA/DR/deployment สำหรับบริการ 24x7 |
| **Scope** | replica, scaling, rolling deploy, readiness/liveness, drain, backup/restore, DR |
| **Evidence / Source** | ADR-012, ADR-019, legacy single-instance behavior |
| **Decision / Recommendation** | multi-replica stateless + worker drain + rolling deploy (ADR-019); RTO/RPO รออนุมัติ |
| **Open Questions** | CLR-017 (RTO/RPO), CLR-023 (cluster), CLR-043 (on-call) |
| **Risks** | DR ไม่เคยทดสอบ; worker drain ไม่ครบ → งานหาย |
| **Acceptance Criteria** | มี DR test plan + drain procedure + readiness/liveness spec |
| **Related Documents** | ADR-019, `../operations/monitoring-and-incident-response.md`, `../technical-spikes/spike-cicd-security.md` |
