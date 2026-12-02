# API Compatibility Deliverables

| ไฟล์ | เนื้อหา |
|---|---|
| [`01-legacy-api-contract-inventory.md`](01-legacy-api-contract-inventory.md) | inventory ของ endpoint ที่ตรวจพบจาก source (พร้อมหลักฐาน) |
| [`02-api-compatibility-strategy.md`](02-api-compatibility-strategy.md) | สถาปัตยกรรม compatibility layer + namespace + auth |
| [`03-api-contract-test-strategy.md`](03-api-contract-test-strategy.md) | golden master / contract / negative tests + เกณฑ์ผ่าน |

## กฎหลัก

1. **Contract freeze** (ADR-015) — path/method/param/payload/status/error ห้ามเปลี่ยน
2. **Auth เดิมต้องคงเดิม** — OIDC+BFF ใช้กับ Web UI เท่านั้น (ADR-007)
3. **ไม่มี `COMPATIBLE` โดยไม่มีหลักฐานการทดสอบ** — ค่าเริ่มต้น `NOT_TESTED`
4. **ไม่ประดิษฐ์ behavior** — ที่ไม่รู้ → `NEED_CLARIFICATION`

## Phase 3 additions (2026-12-02)

| ไฟล์ | เนื้อหา |
|---|---|
| [`api-deployment-routing-inventory.md`](api-deployment-routing-inventory.md) | Source endpoint vs Runtime endpoint + routing rules |
| [`api-consumer-impact-and-change-governance.md`](api-consumer-impact-and-change-governance.md) | Change class C0–C4, approval workflow, versioning |

### รอบสอง — Gap Closure (2026-12-02)

| ไฟล์ | เนื้อหา |
|---|---|
| [`api-consumer-inventory-template.md`](api-consumer-inventory-template.md) | template + register ของ consumer (7 ยืนยัน, ~58 UNKNOWN) |
| [`api-contract-regression-plan.md`](api-contract-regression-plan.md) | execution plan + gate G-1…G-8 + quirk Q-1…Q-10 |

> `03-api-contract-test-strategy.md` = **เทคนิคการทดสอบ** · `api-contract-regression-plan.md` = **แผนดำเนินการ + gate**
