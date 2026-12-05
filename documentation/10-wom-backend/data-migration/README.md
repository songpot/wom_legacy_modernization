# Data Migration — Oracle SIT export → PostgreSQL POC

การนำเข้าข้อมูลจาก **dump ที่อนุมัติแล้ว** (`legacy/sql/NORMALISED_EVENT.sql`) เข้า
PostgreSQL container `legacy_modernization-db-1` (db `wom_poc`) ซึ่งเป็นข้อมูลที่
backend POC ใช้จริง **ไม่มีการเชื่อมต่อ Oracle production หรือใช้ credential ใด ๆ**

| ไฟล์ | เนื้อหา |
|---|---|
| [`01-source-profile.md`](01-source-profile.md) | ข้อมูลต้นทาง: ตาราง/จำนวนแถว/ช่วงค่า (จาก `evidence/source-profile.json`) |
| [`02-import-procedure.md`](02-import-procedure.md) | คำสั่งและขั้นตอน import + seed |
| [`03-reconciliation.md`](03-reconciliation.md) | ผลตรวจความถูกต้อง + integrity ที่รู้ตัว |
| `evidence/source-profile.json` | โปรไฟล์ต้นทางแบบละเอียด (คอลัมน์, null count, ความยาวสูงสุด) |
| `evidence/reconciliation.json` | ผล reconcile จริงของรอบที่โหลด |

## สรุปผลรอบที่ใช้อยู่

| ตาราง | ต้นทาง | ปลายทาง | แถว |
|---|---|---|---|
| `NORMALISED_EVENT` | 1,585,969 | `event.normalised_event` | 1,585,969 (rejected 0) |
| `REFERENCE_CODE` | 254 | `basedata.reference_code` | 254 (rejected 0) |
| `SUB_CREDIT_LIMIT` | 41,667 | `legacy_import.sub_credit_limit_quarantine` | 41,667 ( quarantine — module credit อยู่นอก scope ที่อนุมัติ) |

`reconciliation.json` → `passed: true`

## ข้อควรระวัง

- ห้ามรัน `load_poc.py` กับฐานข้อมูลอื่น หรือกับ Oracle
- `--reset` จะ DROP schema `event, basedata, security, audit, legacy_import` — ใช้เฉพาะ
  กับ `wom_poc` บนเครื่องพัฒนา
- ข้อมูลเป็น SIT ไม่ใช่ production: ตัวเลข/ตัวอย่างบนจอไม่ใช่ข้อมูลธุรกิจจริง
- ไฟล์กลาง (`build/wom-import/*.tsv`, ~1.1 GB) ไม่ได้ commit
