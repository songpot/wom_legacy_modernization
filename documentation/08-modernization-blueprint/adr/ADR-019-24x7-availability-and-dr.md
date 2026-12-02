# ADR-019 — 24x7 Availability, Deployment & Disaster Recovery

**Status:** PROPOSED (architecture) / RTO-RPO ยังไม่ตัดสิน
**Date:** 2026-12-02
**Deciders:** Architect, Ops, DBA, Business (RTO/RPO)
**Related:** ADR-012, ADR-011, `deployment/24x7-high-availability-and-disaster-recovery.md`, `performance/production-nonfunctional-requirements.md`

---

## Context

Project Owner ยืนยัน (D1) ว่าให้บริการ **24x7**

Legacy reality:
- Java worker = in-process thread pool ใน Tomcat (pod ตาย = งานหาย)
- PHP session อยู่บน server เดียว
- Deploy = copy WAR / PHP files, ไม่มี rolling/rollback
- Config = properties + `hlr_switch.sh` (copy ไฟล์)
- ไม่มี centralized logging/monitoring ที่ยืนยันได้

ADR-012 อนุมัติ Docker/Harbor/K8s/NGINX Ingress แต่ยังไม่มี decision เรื่อง HA topology, deployment strategy และ DR

ไม่มีข้อมูล SLA/RTO/RPO (CLR-017) และไม่มี traffic baseline (CLR-018)

---

## Decision

1. **Availability architecture = active-active ภายใน site** (≥2 replica ต่อ component) + **DR ตามที่ infra ยืนยันว่ามี** — ห้ามสมมติว่ามี DR site
2. **Deployment = Rolling เป็นค่าเริ่มต้น**, Blue/Green สำหรับ major change, Canary สำหรับ compat layer (flag ต่อ endpoint)
3. **DB change = expand/contract เท่านั้น** — ห้าม destructive migration ในรอบเดียวกับ code
4. **Worker = horizontal + lease/claim** (ไม่ใช่ leader-only) + **graceful shutdown คืน lease** (ADR-017)
5. **Session ต้องไม่ผูกกับ pod** — BFF stateless + OIDC
6. **Legacy endpoints ต้องไม่ถูกกระทบจากการ deploy ใหม่** แม้ชั่วคราว (frozen contract)
7. **RTO/RPO/backup/DR drill = REQUIRES_BUSINESS_APPROVAL / REQUIRES_INFRA_CONFIRMATION** — **ห้ามกำหนดในเอกสารนี้**
8. **On-call + incident severity ต้องมีก่อน go-live** — 24x7 ที่ไม่มี on-call = ไม่ใช่ 24x7
9. **Maintenance window ต้องมีคำตอบ** — 24x7 ไม่ได้แปลว่าไม่มี maintenance (CLR-028/043)

---

## Consequences

### Positive
- ไม่มี SPOF ใน application layer
- Deploy ได้โดยไม่ต้อง downtime (ตามเงื่อนไข §5.1)
- rollback ที่ทดสอบได้

### Negative
- ต้นทุน infra สูงขึ้น (replica ×2 ขึ้นไป)
- ต้องมี operational maturity (observability, on-call, runbook) ที่ยังไม่มี
- DB ยังเป็น SPOF ถ้า DBA ไม่มี HA

### Risks
| Risk | ระดับ | การลด |
|---|---|---|
| DB เป็น SPOF เดียว | **Critical** | DBA ยืนยัน HA/Data Guard |
| ไม่มี on-call → incident ค้าง | **High** | ต้องมีก่อน go-live |
| Rolling deploy ทำ legacy timeout เปลี่ยน | High | contract test + ingress timeout คงเดิม |
| Broker HA ยังไม่รู้ (ADR-005) | High | ต้องตัดสินก่อน worker production |
| Secret store ล่ม → fail closed หยุดทั้งระบบ | Medium | business ตัดสิน acceptable |

---

## Alternatives Considered

| Option | ทำไมไม่เลือก |
|---|---|
| Active-passive ทั้งระบบ | failover ช้า + ต้องมีคนสลับ |
| Multi-region active-active | เกินความจำเป็น และ DB replication ยังไม่ยืนยัน |
| Recreate deployment (downtime) | ขัด 24x7 |
| Leader-only worker | SPOF + scale ไม่ได้ |

---

## Compliance & Verification

| # | ตรวจอย่างไร |
|---|---|
| 1 | ไม่มี single replica ใน production manifest (policy check) |
| 2 | Rolling deploy test: 0 failed request |
| 3 | Graceful shutdown: worker คืน lease (test) |
| 4 | Expand/contract migration test บน POC DB |
| 5 | Rollback drill (image + flag) |
| 6 | RTO/RPO มีลายอนุมัติก่อน go-live |
| 7 | DR drill มีผลบันทึก |

---

## Open Items

CLR-017 (SLA/RTO/RPO), CLR-018 (capacity), CLR-019 (retention), CLR-023 (K8s), CLR-024 (Harbor), CLR-025 (secret store), CLR-028 (maintenance), CLR-043 (operational model), CLR-054 (runbook), ADR-005 (broker)
