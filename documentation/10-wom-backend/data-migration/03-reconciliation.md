# Data Migration 03 — Reconciliation

> หลักฐานดิบ: [`evidence/reconciliation.json`](evidence/reconciliation.json)
> ผลรอบที่โหลดล่าสุด: **`passed: true`**

## 1. เกณฑ์ที่ตรวจ

`load_poc.py` ตรวจต่อตาราง (ต้นทาง vs ปลายทาง):

| # | เกณฑ์ | ผล |
|---|---|---|
| 1 | source rows = transform rows + rejected rows | PASS (1,585,969) |
| 2 | target rows = transform rows | PASS |
| 3 | duplicate primary keys = 0 | PASS |
| 4 | null count ต่อคอลัมน์ตรงกับต้นทาง | PASS ทุกคอลัมน์ที่ตรวจ |
| 5 | max character length ต่อคอลัมน์ ≤ ความยาวที่ schema รองรับ | PASS |
| 6 | ค่า numeric (charge/amount) ตรงกับต้นทาง | PASS |
| 7 | rejected rows | 0 แถวทุกตาราง (`rejects-*.jsonl` ว่าง) |

สรุปตัวเลข:

| ตาราง | rows_read | rows_written | rejected | duplicate PK |
|---|---|---|---|---|
| `NORMALISED_EVENT` | 1,585,969 | 1,585,969 | 0 | 0 |
| `REFERENCE_CODE` | 254 | 254 | 0 | 0 |
| `SUB_CREDIT_LIMIT` | 41,667 | 41,667 | 0 | 0 |

`target_counts` ในหลักฐานตรงกับจำนวนที่ API เห็นจริง (หน้าจอแสดง
“1,585,969 records match”)

## 2. Integrity ที่รู้ตัวและยอมรับ

| ประเด็น | ค่า | การจัดการ |
|---|---|---|
| `parent_normalised_event_id` ชี้ไปนอกชุดข้อมูล | 141,644 | import ค่าเดิม, **ไม่สร้าง FK**, บันทึกใน `integrity.note` |
| parent เป็น null | 525,886 | เป็นค่าปกติของข้อมูล |
| `EVENT_CLASS` code `-2`/`-1` ไม่มีในข้อมูล | — | dashboard Queue/Process = 0 (BACKEND-CLR-10) |
| `SUB_CREDIT_LIMIT` อยู่นอก scope | 41,667 | เก็บใน `legacy_import.sub_credit_limit_quarantine` ไม่ให้ module ใดอ่าน |
| `REFERENCE_TYPE` ไม่มีใน dump | 13 type | seed ด้วยข้อมูลจาก mock/legacy (ดู comment ใน `V3__base_info.sql`) |

## 3. สิ่งที่ reconciliation นี้ **ไม่ได้** พิสูจน์

- ไม่ได้เทียบกับ production Oracle (เทียบกับ SIT dump เท่านั้น)
- ไม่ได้ตรวจ business correctness (เช่น event ที่ควรมี parent แต่ไม่มี)
- ไม่ได้ตรวจว่า label/type ที่ UI แสดงตรงกับที่ legacy แสดง (ตรวจได้แค่ข้อมูลดิบ)
- ตัวเลขบนหน้าจอเป็นของ SIT ไม่ใช่ของ production
