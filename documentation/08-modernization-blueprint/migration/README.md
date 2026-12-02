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

## Phase 3 additions (2026-12-02)

| ไฟล์ | เนื้อหา |
|---|---|
| [`legacy-module-migration-matrix.md`](legacy-module-migration-matrix.md) | 31 module + evidence + dependency + acceptance |
| [`legacy-module-disposition-report.md`](legacy-module-disposition-report.md) | Replace/Wrap/Retire + เหตุผลต่อ module |
| [`ui-coexistence-architecture.md`](ui-coexistence-architecture.md) | routing, session boundary (สองชุด), rollback, retirement criteria |
