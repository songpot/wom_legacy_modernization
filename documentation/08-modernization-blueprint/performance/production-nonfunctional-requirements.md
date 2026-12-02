# Production Non-Functional Requirements (24x7)

| | |
|---|---|
| **Status** | `REQUIREMENTS_SKELETON — ตัวเลขส่วนใหญ่เป็น PROPOSED / REQUIRES_*` |
| **Constraint** | **ห้ามกำหนด Production sizing, SLA, RTO, RPO เองโดยไม่มีผู้อนุมัติ** |
| **วันที่** | 2026-12-02 |

---

## 0. ระบบการติดป้ายตัวเลข (บังคับทุกตารางในเอกสารนี้)

| ป้าย | ความหมาย | ใช้ตัดสินใจ sizing ได้หรือไม่ |
|---|---|---|
| `CONFIRMED` | มีหลักฐาน/ผู้อนุมัติยืนยันแล้ว | ✅ |
| `PROPOSED` | ข้อเสนอของทีม ยังไม่อนุมัติ | ❌ |
| `REQUIRES_BENCHMARK` | ต้องวัดก่อน | ❌ |
| `REQUIRES_BUSINESS_APPROVAL` | ต้องให้ธุรกิจอนุมัติ | ❌ |
| `REQUIRES_INFRA_CONFIRMATION` | ต้องให้ infra ยืนยันความเป็นไปได้ | ❌ |
| `UNKNOWN` | ไม่มีข้อมูล | ❌ |

> ❗ เอกสารนี้ **ไม่มีตัวเลขใดที่เป็น CONFIRMED** ยกเว้นค่าที่อ่านได้จาก config ของ legacy

---

## 1. Availability

| Requirement | ค่า | ป้าย | หมายเหตุ |
|---|---|---|---|
| Service window | 24x7 | `CONFIRMED` (Project Owner D1) | ไม่มี planned downtime เป็นค่าเริ่มต้น |
| SLA (%) | — | `REQUIRES_BUSINESS_APPROVAL` | CLR-017 |
| Maintenance window | — | `UNKNOWN` | CLR-028 / CLR-043 — 24x7 ≠ ไม่มี maintenance |
| Downtime ที่ยอมรับได้ต่อเดือน | — | `REQUIRES_BUSINESS_APPROVAL` | ต้องมาจาก SLA |
| API availability target | — | `REQUIRES_BUSINESS_APPROVAL` | ต้องแยกต่อ endpoint (legacy consumer vs UI) |
| Worker availability | — | `REQUIRES_BUSINESS_APPROVAL` | ถ้า worker ล่ม = event ค้าง ไม่ใช่ HTTP error |
| UI availability | — | `REQUIRES_BUSINESS_APPROVAL` | operator ทำงานไม่ได้ |
| DB availability | — | `REQUIRES_INFRA_CONFIRMATION` | ขึ้นกับ Oracle HA ที่มี |
| External integration availability | — | `UNKNOWN` | ขึ้นกับเจ้าของระบบปลายทาง |

**หลักการ:** availability ของ WOM ถูกจำกัดด้วย **dependency ที่ต่ำที่สุด** (HLR/CBS/DB) → ต้องระบุ dependency SLO ก่อนประกาศ composite SLO

---

## 2. Throughput / Capacity

| ปริมาณ | ค่า | ป้าย | ที่มาของการวัด |
|---|---|---|---|
| Events ต่อวัน | — | `UNKNOWN` (CLR-018) | ต้อง query `NORMALISED_EVENT` (ด้วย DBA) |
| Peak events/วินาที | — | `REQUIRES_BENCHMARK` | จาก event timestamp distribution |
| API requests/วินาที (legacy) | — | `UNKNOWN` | access log (CLR-036) |
| ผู้ใช้ UI พร้อมกัน | — | `UNKNOWN` | session log |
| SOAP inbound/นาที (CBS) | — | `UNKNOWN` | CBS log |
| HLR command/นาที | — | `UNKNOWN` | HLR log |
| DB connections ที่ใช้จริง | pool 4–32 (legacy config) | `CONFIRMED` (config) | `DB.properties` |
| Worker threads | 4 (dev) / 32 / 64 (server) | `CONFIRMED` (config) | `WOM*.properties` |

> 🔎 **หลักฐาน sizing ที่มีอยู่จริงมีเพียง 2 ค่า:** DB pool (4–32) และ worker threads (4–64) — **ไม่พอสำหรับ sizing ระบบใหม่**

---

## 3. Latency

| Operation | Target | ป้าย | หมายเหตุ |
|---|---|---|---|
| Web UI page load (p95) | — | `REQUIRES_BENCHMARK` | ต้องวัด legacy ก่อน |
| Legacy API (query_validity) p95 | — | `REQUIRES_BENCHMARK` | ขึ้นกับ HLR |
| Event end-to-end (ingest → processed) p95 | — | `REQUIRES_BUSINESS_APPROVAL` | ธุรกิจต้องบอกว่าช้าได้แค่ไหน |
| Credit update (UI → DB → OCS) p95 | — | `REQUIRES_BUSINESS_APPROVAL` | — |
| Notify (event → CRM/SMS) p95 | — | `REQUIRES_BUSINESS_APPROVAL` | — |

**ห้าม:** ตั้ง target ให้ต่ำกว่า legacy โดยไม่มี benchmark — จะทำให้ออกแบบผิดและตัดสินว่า legacy "ช้า" โดยไม่มีหลักฐาน

---

## 4. Scalability

| ด้าน | ข้อกำหนด | ป้าย |
|---|---|---|
| API | horizontal scale (stateless) | `PROPOSED` |
| Worker | horizontal scale + partition | `PROPOSED` |
| UI (Next.js) | scale แยกจาก API | `PROPOSED` |
| DB | scale up (Oracle) — scale out ต้อง DBA | `REQUIRES_INFRA_CONFIRMATION` |
| Autoscaling metric | queue depth / CPU / RPS | `REQUIRES_BENCHMARK` |
| Min/max replicas | — | `REQUIRES_INFRA_CONFIRMATION` |

---

## 5. Reliability / Durability

| Requirement | ค่า | ป้าย |
|---|---|---|
| Event durability | ต้องไม่หายหลัง respond 2xx | `PROPOSED` (ต้องอนุมัติ) |
| Write durability (credit) | commit ก่อนตอบผู้ใช้ | `PROPOSED` |
| Backup frequency | — | `REQUIRES_INFRA_CONFIRMATION` (มี DBA อยู่แล้ว?) |
| RPO | — | `REQUIRES_BUSINESS_APPROVAL` (CLR-017) |
| RTO | — | `REQUIRES_BUSINESS_APPROVAL` (CLR-017) |
| Message loss tolerance | 0 สำหรับ financial, >0 ไม่ได้ | `REQUIRES_BUSINESS_APPROVAL` |
| Duplicate tolerance | ต้องได้ (at-least-once) | `PROPOSED` |

---

## 6. Security NFR

| Requirement | ค่า | ป้าย | อ้าง |
|---|---|---|---|
| External API auth | **คงเดิม (ไม่มี)** | `CONFIRMED` (ADR-007/015) | ห้ามเพิ่ม |
| Web UI auth | OIDC + BFF | `CONFIRMED` (ADR-007) | |
| Transport | TLS สำหรับ UI + internal | `PROPOSED` | |
| Secret storage | secret store + reference | `CONFIRMED` (ADR-008) | backend = OPEN |
| PII masking | ต้องมี strategy | `REQUIRES_BUSINESS_APPROVAL` (CLR-022) | |
| Audit retention | — | `UNKNOWN` (CLR-019) | |

---

## 7. Observability NFR

| Requirement | ค่า | ป้าย |
|---|---|---|
| Metrics | ทุก endpoint/integration | `PROPOSED` |
| Tracing | OTel, sample rate | `REQUIRES_BENCHMARK` (sample rate) |
| Log retention | — | `UNKNOWN` (CLR-019) |
| Alert latency | — | `REQUIRES_BUSINESS_APPROVAL` |
| Dashboard ต่อ integration | ต้องมี | `PROPOSED` |
| Audit แยกจาก app log | ต้องมี | `CONFIRMED` (ADR-006) |

---

## 8. Maintainability / Operability

| Requirement | ค่า | ป้าย |
|---|---|---|
| Deploy โดยไม่ downtime | ต้องรองรับ | `PROPOSED` (ADR-019) |
| Rollback time | — | `REQUIRES_BENCHMARK` |
| Config change โดยไม่ deploy | integration config | `CONFIRMED` (ADR-008) |
| Schema change | ต้องผ่าน DBA | `CONFIRMED` |
| Runbook ต่อ integration | ต้องมี | `PROPOSED` |

---

## 9. Compliance

| Requirement | ค่า | ป้าย |
|---|---|---|
| PDPA/GDPR | — | `UNKNOWN` (CLR-022) |
| Audit ที่ regulator ยอมรับ | — | `UNKNOWN` (CLR-029) |
| Data residency | — | `UNKNOWN` |
| Log ที่มี PII | ต้อง mask | `PROPOSED` |

---

## 10. Benchmark Plan (ก่อนกำหนดตัวเลขใด ๆ)

| # | สิ่งที่ต้องวัด | วิธี | ต้องได้ |
|---|---|---|---|
| B-1 | Event volume + distribution | query `NORMALISED_EVENT` (ด้วย DBA, sanitized) | TPS เฉลี่ย/peak |
| B-2 | API traffic ต่อ endpoint | access log | RPS + payload size |
| B-3 | Legacy latency ต่อ operation | access log / APM ถ้ามี | p50/p95/p99 |
| B-4 | HLR latency | log เวลา command | timeout ที่เหมาะสม |
| B-5 | DB load | AWR report (DBA) | IOPS/CPU/waits |
| B-6 | UI concurrency | session log | concurrent users |
| B-7 | POC load test | k6/Gatling บน POC DB | throughput ceiling ของสถาปัตยกรรม |

> ❗ B-1…B-6 ต้องใช้ production data/log → **ต้องขอ DBA/Ops** (ไม่ใช่เชื่อมต่อเอง)
> ❗ B-7 ทำได้บน POC DB ที่ isolated (ไม่ต้องรอ Oracle)

---

## 11. Dependency SLO (ต้องได้จากเจ้าของระบบ)

| Dependency | SLO ที่ต้องขอ | Owner |
|---|---|---|
| Oracle (production) | availability, maintenance window | DBA |
| HLR / UDM | availability, command latency | Network Ops |
| CBS / OCS | availability, rate limit | CBS owner |
| SCG / SDP | availability | SDP owner |
| IMS / SPG | availability | IMS owner |
| PCF | availability | PCF owner |
| SMS Gateway | throughput, latency | SMS owner |
| CRM | callback latency/retry expectation | CRM owner |

---

## 12. สิ่งที่ห้าม

| ❌ | เหตุผล |
|---|---|
| ใส่ตัวเลข CPU/RAM/replica ในเอกสารนี้โดยยังไม่ benchmark | จะกลายเป็น "ข้อเท็จจริง" ที่ไม่มีที่มา |
| ประกาศ SLA เอง | ต้องธุรกิจอนุมัติ |
| สรุป RTO/RPO จากความรู้สึก | ต้องธุรกิจอนุมัติ |
| อ้างว่า legacy "ช้า" โดยไม่มีตัวเลข | ไม่มีหลักฐาน |
| ใช้ตัวเลขจาก vendor marketing เป็น baseline | ไม่ใช่ workload จริง |

---

## 13. Open Items

CLR-017 (SLA/RTO/RPO), CLR-018 (volume), CLR-019 (retention), CLR-028 (maintenance window), CLR-036 (traffic), CLR-043 (operational model), CLR-022 (PDPA), CLR-029 (audit)

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | กำหนด NFR สำหรับระบบ 24x7 พร้อมป้ายกำกับว่าตัวเลขใดเป็นข้อเสนอ |
| **Scope** | latency, throughput, availability, retention, capacity |
| **Evidence / Source** | legacy config (`NoOfWorker`, pool size); ไม่มี SLA ที่อนุมัติ |
| **Decision / Recommendation** | ทุกตัวเลขเป็น PROPOSED จนธุรกิจอนุมัติ |
| **Open Questions** | CLR-017 (SLA/SLO/RTO/RPO), CLR-018 (traffic) |
| **Risks** | ใช้ตัวเลขที่ยังไม่อนุมัติไป sizing → ระบบไม่พอหรือเกินงบ |
| **Acceptance Criteria** | ทุก NFR มีป้าย PROPOSED/APPROVED + ผู้อนุมัติ |
| **Related Documents** | ADR-019, `../deployment/24x7-high-availability-and-disaster-recovery.md` |
