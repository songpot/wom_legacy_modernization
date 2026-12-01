# Migration Deliverables

| ไฟล์ | เนื้อหา |
|---|---|
| [`migration-risks.md`](migration-risks.md) | ความเสี่ยงการ migrate (DB + application) |
| [`cutover-and-reconciliation.md`](cutover-and-reconciliation.md) | coexistence, cutover ต่อ module, reconciliation, rollback |

> เกี่ยวข้อง: `database/poc-to-oracle-migration-strategy.md`, `integration/legacy-coexistence.md`, ADR-009

## หลักการ

1. Strangler ทีละ module — ไม่ big-bang
2. **Write ownership เดียวต่อตาราง** ตลอดเวลา
3. Idempotency + reconciliation ทุกช่วงเปลี่ยน
4. Rollback ต้องพร้อมก่อน cutover (ไม่ใช่หลัง)
5. ไม่มี dual write ที่ไม่ควบคุม
