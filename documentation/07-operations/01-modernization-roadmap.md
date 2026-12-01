# 07.1 — Modernization Roadmap (pointer)

> เนื้อหา roadmap ฉบับสมบูรณ์ (Phase 0–6 + sprint plan) อยู่ที่:
> #### ➡️ [`../08-modernization-blueprint/roadmap/roadmap.md`](../08-modernization-blueprint/roadmap/roadmap.md)
> #### ➡️ [`../08-modernization-blueprint/roadmap/sprint-plan.md`](../08-modernization-blueprint/roadmap/sprint-plan.md)

## ทำไมย้าย

Roadmap เดิม (ก่อน Phase 2) ไม่สอดคล้องกับการตัดสินใจใหม่:
- POC database ≠ Oracle (ADR-004 revised)
- API และ Worker แยก deployment (ADR-002)
- ต้องมี Phase 0 (harness/isolation) และ Oracle compatibility gate ก่อน cutover

## สรุปสั้น (เพื่อการอ้างอิงเร็ว)

| Phase | เป้าหมาย | Gate หลัก |
|---|---|---|
| 0 | Foundation (skeleton, POC DB, isolation CI, baseline) | POC ไม่มี Oracle dependency |
| 1 | Credit vertical slice | UAT + Oracle spike |
| 2 | Customer/Payment/Attachment/IAM | 403 matrix + DoD |
| 3 | Event/Order/Integration | worker throughput + no duplicate |
| 4 | HLR + Oracle hardening | compatibility suite 100% |
| 5 | First production cutover | reconcile 0 + rollback tested |
| 6 | Scale cutover | legacy module ปิด |

> รายละเอียด/ระยะเวลา/ลำดับ dependency: ดูไฟล์ roadmap.md (source of truth)
