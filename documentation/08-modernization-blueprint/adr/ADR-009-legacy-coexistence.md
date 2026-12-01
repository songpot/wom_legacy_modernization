# ADR-009 — Legacy Coexistence & Write Ownership

| | |
|---|---|
| **Status** | APPROVED |
| **Date** | 2026-12-01 |
| **Related** | ADR-004, ADR-005, ADR-006 · `migration/`, `database/table-to-module-ownership-matrix.md` |

## Context

Legacy (PHP `cat_rtc_om` + Java `cat_wom`) และระบบใหม่จะใช้ **Oracle schema เดียวกัน** ในช่วงเปลี่ยนผ่าน
ถ้าไม่มีข้อตกลงเรื่องเจ้าของการเขียน จะเกิด:
- lost update / race condition
- ข้อมูลไม่สอดคล้อง (double write)
- ไม่รู้ว่า bug มาจากระบบไหน

และ legacy **ไม่มี FK/transaction ที่ช่วยป้องกัน** (ดู `06-database/02`)

## Decision

### 1. Table-level Write Ownership (บังคับ)

> **ทุกตารางมี "เจ้าของการเขียน" ได้เจ้าของเดียว ณ เวลาใด ๆ** — ระบุใน `database/table-to-module-ownership-matrix.md`

| สถานะ | ความหมาย | ใครเขียนได้ |
|---|---|---|
| `LEGACY` | legacy ยังเป็นเจ้าของ | legacy เท่านั้น; ระบบใหม่ **read-only** |
| `SHARED-READ` | ระบบใหม่อ่าน, legacy เขียน | ระบบใหม่ห้ามเขียน |
| `TRANSITION` | ระหว่าง cutover (มี timebox) | **เฉพาะผ่าน mechanism ที่อนุมัติ** (outbox/reconciliation) |
| `NEW` | ระบบใหม่เป็นเจ้าของ | legacy **ห้ามเขียน** (ต้องปิด path ใน legacy หรือ read-only user) |
| `REFERENCE` | ตารางอ้างอิงที่ระบบใหม่เป็นเจ้าของข้อมูล แต่ legacy อ่าน | ระบบใหม่เขียน |

### 2. Business-Operation Ownership

แต่ละ business operation (เช่น "ปรับวงเงินเครดิต") มีเจ้าของเดียว:
- กำหนดใน matrix ระดับ operation
- ระหว่างเปลี่ยนผ่าน: operation ต้องถูก route ไปยังระบบเดียว (feature flag/ routing) — **ห้ามประมวลผลสองที่พร้อมกัน**

### 3. Read/Write Boundaries

| กฎ | รายละเอียด |
|---|---|
| RB-1 | ระบบใหม่ใช้ DB user ที่มีสิทธิ์เฉพาะตารางที่ตนเป็นเจ้าของ (least privilege) |
| RB-2 | Read จากตาราง `LEGACY` ต้องผ่าน read-only repository + ห้าม join ข้าม ownership โดยไม่มี view ที่อนุมัติ |
| RB-3 | ห้ามใช้ `SELECT *` ใน shared code (schema จะเปลี่ยนเมื่อมีตารางใหม่) |

### 4. Transaction Boundaries

- 1 use case = 1 transaction เฉพาะตารางที่ระบบใหม่เป็นเจ้าของ
- ถ้าต้องข้ามระบบ → ใช้ **outbox + compensation** ไม่ใช่ distributed transaction (XA หลีกเลี่ยง)

### 5. Idempotency & Duplicate Prevention

| กลไก | รายละเอียด |
|---|---|
| Idempotency key | ทุก write จากภายนอกต้องมี (`Idempotency-Key` header หรือ natural key) |
| Unique constraint | เพิ่ม unique index สำหรับ idempotency (ตารางใหม่/ index ใหม่ ต้องอนุมัติ) |
| Dedup window | เก็บ key + response ตาม retention |
| Sequence | ใช้ Oracle `SEQUENCE` สำหรับ id ใหม่ (ไม่ใช้ `SEQ` table ของ legacy) — CLR-005/R-DB-05 |

### 6. Concurrency Control

- Optimistic locking ด้วย `version` column **เฉพาะตารางใหม่** (ห้ามเพิ่มคอลัมน์ในตาราง legacy โดยไม่อนุมัติ)
- สำหรับตาราง legacy ที่ต้องเขียนช่วง transition: ใช้ `SELECT ... FOR UPDATE` อย่างระมัดระวัง + timeout สั้น
- ห้าม long-running transaction ข้าม external call (โดยเฉพาะ HLR Telnet)

### 7. Reconciliation

| งาน | ความถี่ |
|---|---|
| ตรวจ row count / checksum ต่อตารางที่ `TRANSITION` | รายวัน |
| ตรวจ orphan (polymorphic `ATTACH_HISTORY`) | รายวัน |
| ตรวจ event ที่ค้างสถานะ | ทุก 15 นาที |
| รายงานผล → dashboard + alert | — |

### 8. Gradual Module Cutover

```
1. Shadow read (ระบบใหม่อ่านเทียบผลกับ legacy) → ต้องตรง 100%
2. Dark launch (ระบบใหม่ประมวลผลแต่ไม่เขียน)
3. Canary write (เฉพาะ test account)
4. Cutover ต่อ module + feature flag ปิด legacy path
5. Soak 2 สัปดาห์ → ถอด legacy module
```

## Consequences

**Positive:** ควบคุมความเสี่ยง data corruption; rollback ทำได้; audit ชัด
**Negative:** ต้องมี discipline สูง + matrix ต้องอัปเดตทุก sprint; ช่วง transition มี overhead

## Alternatives

| ทางเลือก | เหตุผล |
|---|---|
| Dual write ทั้งสองระบบ | **ห้าม** — uncontrolled dual write (ข้อกำหนดชัดเจน) |
| แชร์ connection pool เดียวกัน | ไม่แก้ปัญหา ownership; ทำให้ least-privilege ทำไม่ได้ |
| Big-bang cutover | ความเสี่ยงสูงเกิน (R-AR-01, R-DB-03) |

## Verification

- Test: ระบบใหม่พยายามเขียนตาราง `LEGACY` → ต้องได้ permission error (DB-level test)
- Test: idempotency key ซ้ำ → ผลลัพธ์เดิม ไม่สร้าง record ใหม่
- Reconciliation report ต้องเป็น 0 diff ก่อน cutover
