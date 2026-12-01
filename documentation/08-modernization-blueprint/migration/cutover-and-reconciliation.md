# Cutover & Reconciliation

> ใช้ร่วมกับ ADR-009, `integration/legacy-coexistence.md`, `database/table-to-module-ownership-matrix.md`

## 1. Cutover ต่อ Module — 5 ขั้น

```mermaid
flowchart LR
    S1["1. Shadow read<br/>อ่านเทียบ legacy"] --> S2["2. Dark launch<br/>ประมวลผลไม่เขียน"]
    S2 --> S3["3. Canary write<br/>test accounts"]
    S3 --> S4["4. Cutover<br/>flag switch + lock legacy"]
    S4 --> S5["5. Soak 2 สัปดาห์<br/>+ ถอด legacy path"]
```

| ขั้น | เกณฑ์เข้า | เกณฑ์ออก | Rollback |
|---|---|---|---|
| 1. Shadow read | API พร้อม, read-only user | diff = 0 ต่อเนื่อง 3 วัน | ปิด shadow |
| 2. Dark launch | shadow ผ่าน | ผลลัพธ์ตรง 100% (dry-run) | ปิด dark |
| 3. Canary write | dark ผ่าน | canary 2 สัปดาห์ ไม่มี incident | ปิด flag |
| 4. Cutover | canary ผ่าน + approval | write ownership เปลี่ยน, legacy read-only | flag off + reconcile |
| 5. Soak | cutover เสถียร | 2 สัปดาห์ไม่มี P1/P2 | คงทั้งสองแบบอ่าน |

## 2. Cutover Checklist (ต่อ module)

- [ ] Table ownership matrix อัปเดต + อนุมัติ
- [ ] Legacy path ถูกปิด (flag/code path/DB privilege)
- [ ] DB privilege ใหม่ (new app เขียนได้, legacy เขียนไม่ได้)
- [ ] Idempotency ทำงาน (test ซ้ำ)
- [ ] Reconciliation job พร้อม + baseline = 0 diff
- [ ] Rollback plan ทดสอบบน staging
- [ ] Runbook + on-call + escalation
- [ ] Communication กับผู้ใช้
- [ ] Monitoring/alert ครบ (error, lag, pool, latency)
- [ ] Backup/restore point (ถ้ามี DDL)

## 3. Reconciliation Design

| ประเภท | วิธี | ความถี่ | เกณฑ์ |
|---|---|---|---|
| Row count | count ต่อตารางที่มี ownership เปลี่ยน | รายวัน | 0 (หรือตามที่ตกลง) |
| Checksum | hash ของ key columns ต่อช่วงเวลา | รายวัน | 0 diff |
| Business invariant | เช่น จำนวนลูกค้าที่มี credit limit | รายวัน | 0 |
| Orphan check | `ATTACH_HISTORY` → reference | รายวัน | 0 ใหม่ |
| Event stuck | สถานะค้าง > N นาที | ทุก 15 นาที | alert |
| Duplicate | idempotency key ซ้ำ | real-time | 0 |
| Cross-system | เทียบกับ CBS/HR ส่วนที่ทำได้ | รายสัปดาห์ | ตามที่ตกลง |

### Output ของ reconciliation

```yaml
run_id: REC-2026-12-01-01
scope: credit
tables:
  - name: CUSTOMER
    rows_expected: <n>
    rows_actual: <n>
    diff: 0
  - name: CREDIT_HISTORY
    checksum_expected: <hash>
    checksum_actual: <hash>
    diff: 0
result: PASS            # PASS | FAIL
action_required: none
```

> ค่า `<n>`/`<hash>` ต้องมาจากการรันจริง — ห้ามกรอกค่าสมมติในเอกสาร

## 4. Rollback Strategy

| ระดับ | ขั้นตอน | ข้อจำกัด |
|---|---|---|
| Feature flag | ปิด → กลับ legacy | ต้องแน่ใจว่า legacy ยังพร้อม |
| Ownership | คืนสิทธิ์เขียนให้ legacy + ระงับ new | ต้องมี reconciliation ก่อน/หลัง |
| Data | compensating action (ไม่ลบ) | ต้องมี audit trail |
| Deployment | rollback image (Harbor digest) | ต้องคง schema compatible |

**ห้าม:** ลบข้อมูลที่ระบบใหม่สร้างเพื่อ rollback โดยไม่มี approval

## 5. Exit criteria (จบ module)

| # | เกณฑ์ |
|---|---|
| 1 | Soak 2 สัปดาห์ไม่มี P1/P2 |
| 2 | Reconciliation 0 diff ต่อเนื่อง |
| 3 | Legacy path ปิดถาวร + ownership matrix = NEW |
| 4 | เอกสาร/runbook อัปเดต |
| 5 | Retrospective + บทเรียนป้อนเข้า module ถัดไป |
