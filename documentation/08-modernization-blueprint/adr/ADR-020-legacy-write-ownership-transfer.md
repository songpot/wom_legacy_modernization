# ADR-020 — Legacy Data Write Ownership Transfer

**Status:** PROPOSED (transfer mechanics) / owner ของ `CUSTOMER` ยัง OPEN
**Date:** 2026-12-02
**Deciders:** Architect, DBA, Business Owner (per table), Security
**Related:** ADR-009, ADR-013, `database/legacy-writer-inventory.md`, `database/credit-data-lineage-and-source-of-truth.md`

---

## Context

Phase 3 inspection (static + decode obfuscated PHP) ให้ข้อเท็จจริงใหม่ที่ ADR-009 ยังไม่ครอบคลุม:

| ข้อค้นพบ | หลักฐาน |
|---|---|
| `CUSTOMER` ถูกเขียนโดย **2 UI PHP** (`customer.php` ฟอร์มเต็ม, `process_credit.php` เฉพาะ `auto_credit_limit`) | decoded source |
| `SUB_CREDIT_LIMIT` ถูกเขียนโดย **Java เท่านั้น** (`InsertEvent.LogCreditLimitEvent`) จาก OCS event 200/222 | `InsertEvent.java` |
| PHP credit UI **ไม่เคยเขียน** `SUB_CREDIT_LIMIT` | grep + decode |
| `NORMALISED_EVENT` มี writer 3 ทาง: Java (`InsertEvent`), PHP (`adjustment_sms.php`), และ **DDL job** (`maintain_partition.php`) | decoded + source |
| Java **ไม่มี DML บน `CUSTOMER`** เลย | grep `com/` = 0 ผลลัพธ์ |
| PHP ไม่มี transaction boundary ที่ชัดเจน (`process_credit.php`) | decoded source |
| มี JSP ที่ web root (`util.jsp`) ที่มี DML (`tm_document_numbers`, `account_history`) | `legacy/java/cat_wom/util.jsp:287,457,475,489` |

ADR-009 กำหนดหลักการ 4 มิติ (CAP/WO/RD/TX) แล้ว แต่ **ยังไม่มีกลไก transfer** ที่บังคับได้จริง

---

## Decision

1. **Write ownership ต้องบังคับด้วย DB privilege ไม่ใช่ข้อตกลง** — การถอด write path ต้องมี `REVOKE` จริง (ไม่ใช่แค่แก้โค้ด)
2. **Transfers เป็น per-table, per-column เมื่อจำเป็น** — ไม่ยอมรับ "โอนทั้ง schema"
3. **ลำดับ transfer 6 ขั้น (บังคับ):**
   `T-1 ระบุ writer ครบ → T-2 ตัดสิน CAP/WO/RD/TX + อนุมัติ → T-3 REVOKE/GRANT → T-4 ปิด write path legacy → T-5 reconciliation = 0 → T-6 rollback ทดสอบแล้ว`
4. **Legacy ต้องไม่สามารถเขียนตารางที่โอนแล้วได้จริง** — ถ้าปิดโค้ดแต่สิทธิ์ DB ยังอยู่ ถือว่า **ไม่ผ่าน**
5. **Column-level ownership** ใช้ได้เฉพาะกรณี `CUSTOMER` และต้องมี DBA อนุมัติเป็นพิเศษ (Option D ของ ADR-009) — **ห้ามใช้เป็นทางลัดเพื่อหลีกเลี่ยงการตัดสิน CLR-032**
6. **ห้ามเริ่ม T-3/T-4 ก่อน T-2 อนุมัติ** — การถอด write โดยไม่มีเจ้าของใหม่ = data loss
7. **Transaction boundary ใหม่เป็นของ module ใหม่** — ห้ามลอกแบบ "ไม่มี transaction" ของ `process_credit.php`
8. **DDL/batch (partition maintenance) ไม่ใช่ ownership ของ application** — ต้องย้ายเป็น platform/DBA job

---

## Consequences

### Positive
- ป้องกัน dual write ได้จริง (ไม่ใช่แค่ policy)
- ตรวจสอบได้ด้วย DB privilege (auditable)
- ลดความเสี่ยง partial write จาก PHP ที่ไม่มี transaction

### Negative
- ต้องประสาน DBA ทุกครั้งที่ transfer (ช้า)
- ถ้า privilege ผิด → legacy หยุดทำงาน (ต้องมี rollback grant)
- Column-level ownership ทำให้ query/permission ซับซ้อน

### Risks
| Risk | ระดับ | การลด |
|---|---|---|
| REVOKE ผิด → legacy ล่ม | **High** | ทดสอบใน non-prod ก่อน + rollback grant ทันที |
| `process_credit.php` และ `customer.php` เขียนทับกันระหว่าง coexist | **High** | column ownership หรือปิดตัวหนึ่งก่อน |
| PHP ไม่มี transaction → ข้อมูลครึ่งๆ | **High** | module ใหม่ต้อง transactional + reconciliation |
| ตารางที่ไม่มี PK (`SUB_CREDIT_LIMIT`) → duplicate | Medium | dedup + unique constraint (ต้องอนุมัติ DDL) |

---

## Alternatives Considered

| Option | ทำไมไม่เลือก |
|---|---|
| พึ่ง code review อย่างเดียว | ไม่บังคับได้, ตรวจไม่ได้ |
| โอนทั้ง schema พร้อมกัน | เสี่ยงสูงเกินไป, rollback ยาก |
| ให้ legacy และ new เขียนพร้อมกันโดยมี reconciliation | ขัด ADR-009 (no uncontrolled dual write) |
| Column-level grant เป็นค่าเริ่มต้น | ซับซ้อน + DBA ต้องอนุมัติพิเศษ |

---

## Compliance & Verification

| # | ตรวจอย่างไร |
|---|---|
| 1 | `DBA_TAB_PRIVS` แสดงว่า legacy account เขียนตารางที่โอนแล้วไม่ได้ |
| 2 | พยายามเขียนจาก legacy → ต้อง error (test) |
| 3 | reconciliation job = 0 diff ต่อเนื่อง N วัน |
| 4 | rollback grant ทดสอบแล้ว |
| 5 | writer inventory ตรงกับ `DBA_TAB_PRIVS` (audit) |

---

## Open Items

CLR-015 (business owner per table), CLR-032 (BLOCKING), CLR-040 (BLOCKING), CLR-056 (triggers/jobs/grants), CLR-057 (master data owner)
