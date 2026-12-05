# Data Migration 01 — Source Profile

> ที่มา: `legacy/sql/NORMALISED_EVENT.sql` (dump ที่อนุมัติ) — profiled ด้วย
> `tools/wom-data-profiler/profile.py` แล้วบันทึกใน `evidence/source-profile.json`

## 1. วิธีสร้างโปรไฟล์

```bash
python tools/wom-data-profiler/profile.py \
  --source legacy/sql/NORMALISED_EVENT.sql \
  --tables NORMALISED_EVENT,REFERENCE_CODE,SUB_CREDIT_LIMIT \
  --output documentation/10-wom-backend/data-migration/evidence/source-profile.json
```

สคริปต์อ่านไฟล์ SQL แบบ streaming (ไม่ execute กับฐานข้อมูลใด) แล้วบันทึกต่อตาราง:
จำนวนแถว, จำนวน null ต่อคอลัมน์, ความยาวสูงสุดของคอลัมน์ข้อความ, ค่าที่กระจายตัว
และชนิดข้อมูลที่พบ

## 2. ตารางที่ใช้จริงใน POC

| ตาราง | แถว | ใช้ทำอะไร |
|---|---|---|
| `NORMALISED_EVENT` | 1,585,969 | Event Search/Detail/History/Summary/Dashboard/SY |
| `REFERENCE_CODE` | 254 | label ของ event class/type และ reference data |
| `SUB_CREDIT_LIMIT` | 41,667 | **ไม่ใช้** — module credit อยู่นอก scope; เก็บแบบ quarantine |

## 3. ข้อสังเกตจากข้อมูล (มีผลต่อ schema/API)

- `PARENT_NORMALISED_EVENT_ID` เป็น null 525,886 แถว และมี 141,644 ค่าที่ชี้ไปนอก
  ชุดข้อมูล → ไม่สร้าง FK
- `EVENT_CLASS_CODE` ในข้อมูลมีเฉพาะ `0` (Success) และ `1` (Error) → ไม่มี `-2`/`-1`
  ทำให้ Queue/Process ของ dashboard เป็น 0 (BACKEND-CLR-10)
- `EXTERNAL_FILE_RECORD_NR` ยาวสุด 33 ตัวอักษร → `VARCHAR(40)`; `A_PARTY_ID` ยาวสุด 30 → `VARCHAR(128)`
- `CHARGE`, `FILE_RECORD_NR`, `DURATION`, `VOLUME` เป็น numeric ที่มีทศนิยม → map เป็น
  `NUMERIC` ตามความละเอียดเดิม
- `GENERAL_20` เป็นข้อมูล binary → `BYTEA` (API ไม่อ่าน)

## 4. ข้อมูลที่ **ไม่** นำเข้า

- ตารางของ legacy ที่อยู่นอกขอบเขต Event/Base Info/Security (payment, attachment, credit, …)
- รหัสผ่าน legacy (`ATLANTA_OPERATOR.PASS_WORD`) — ไม่ถูกอ่าน/ไม่ถูกแปลง
- ข้อมูล production ใด ๆ
