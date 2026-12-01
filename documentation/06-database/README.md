# 06 — Database Analysis

ผลลัพธ์ของ **Phase 3: DATABASE ANALYSIS**

| ไฟล์ | เนื้อหา |
|---|---|
| [`01-table-inventory.md`](01-table-inventory.md) | Table inventory + column mapping (29 ตาราง) |
| [`02-keys-and-constraints.md`](02-keys-and-constraints.md) | Primary/Unique/FK, index, sequence/trigger/view inventory |
| [`03-sql-dependency-and-transactions.md`](03-sql-dependency-and-transactions.md) | SQL dependency map + transaction analysis |
| [`04-data-flow.md`](04-data-flow.md) | Data Flow Diagram |

## ขอบเขตและข้อจำกัด

| รายการ | สถานะ |
|---|---|
| แหล่งข้อมูล | `sql/ATLANTA_OPERATOR.sql` (75,828 bytes), `sql/CAT_RTC_OM.sql` (header only) |
| Oracle version | **12.2.0.1.0** (จาก header dump) — CONFIRMED |
| Schema | `CAT_RTC_OM` — CONFIRMED |
| ตาราง | **29** — CONFIRMED |
| Sequence | **0 ใน dump** (ระบบใช้ตาราง `SEQ` แทน) — CONFIRMED |
| Trigger / View / Procedure / Package | **0 ใน dump** — แต่ code อ้าง view `normalised_event_v` → **UNKNOWN (UNK-016)** |
| Foreign keys | **ไม่พบ FK constraint ใด ๆ** — CONFIRMED (นัยสำคัญ: integrity อยู่ที่ application) |
| ข้อมูลจริง (rows) | **ไม่มี** — dump เป็น DDL เท่านั้น |
| การ execute SQL | ❌ **ไม่ได้ execute** (ตาม Safety Rule 5) |

> ⚠️ dump นี้ไม่ใช่ schema ทั้งหมดของ production — เป็นเพียงบางตาราง (ชื่อไฟล์อ้าง `ATLANTA_OPERATOR`) จึง **ห้ามสรุปว่า production มี 29 ตาราง**
