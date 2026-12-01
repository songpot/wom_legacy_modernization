# 03 — Requirements & Traceability

ผลลัพธ์ของ **Phase 7: REQUIREMENT TRACEABILITY**

| ไฟล์ | เนื้อหา |
|---|---|
| [`01-requirement-traceability.md`](01-requirement-traceability.md) | Requirement → legacy artifact → new API/UI → test case |
| [`02-unknowns-and-clarifications.md`](02-unknowns-and-clarifications.md) | UNK-001…UNK-019, CLR-001…CLR-012 |

> ⚠️ Requirement ทั้งหมดในที่นี้มีสถานะ **DRAFT** จนกว่าจะได้รับอนุมัติ
> Requirement ที่ต้องอาศัยกฎธุรกิจที่ยังไม่ยืนยัน จะถูกทำเครื่องหมาย `NEED_CLARIFICATION` และ **ห้ามกำหนดค่าแทน Business Owner**
> ทะเบียนที่ใช้ใน Phase 2 blueprint อยู่ที่ [`../08-modernization-blueprint/need-clarification.md`](../08-modernization-blueprint/need-clarification.md) (เป็น superset ที่รวม CLR-013…CLR-030)

## หลักการ

1. ทุก requirement ต้องย้อนกลับได้ถึง: legacy file · legacy function · table/procedure · business process · new API · new UI · test case
2. ถ้าขาดหลักฐาน → `NEED_CLARIFICATION` ไม่ใช่การเดา
3. Requirement ที่ derived จาก *statutory/regulatory* ยังไม่ถูกระบุใน source → ถือเป็น UNKNOWN
