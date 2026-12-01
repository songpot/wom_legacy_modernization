# Oracle Performance & Index Strategy

> เป้าหมาย: รักษาหรือดีกว่า performance ของ legacy บน Oracle schema เดิม โดยไม่เพิ่มภาระเกินควรต่อ OLTP
> **ยังไม่มีการวัดใด ๆ ในงานนี้** — ตัวเลขทั้งหมดเป็นเกณฑ์/แผน ไม่ใช่ผลลัพธ์

## 1. หลักการ

| # | หลักการ |
|---|---|
| P-1 | วัดก่อนปรับ (no guess tuning) — ต้องมี baseline query + plan |
| P-2 | Index ใหม่บนตาราง legacy = Class C2 (ต้องอนุมัติ) |
| P-3 | หลีกเลี่ยง function ใน WHERE ที่ไม่มี function-based index |
| P-4 | Pagination ที่มี `ORDER BY` ต้องมี index รองรับ |
| P-5 | Dashboard/รายงานใช้ read model หรือ materialized view (อนุมัติ) ไม่ชน OLTP |
| P-6 | ห้าม `SELECT *` ใน hot path |
| P-7 | ทุก query ต้องมี row limit (กัน full scan) |

## 2. Hot path ที่ต้องวัด (จาก legacy)

| # | Use case | ตาราง | Query pattern | ความเสี่ยง |
|---|---|---|---|---|
| 1 | Customer search | `CUSTOMER` | filter by name / product / service type | full scan (ไม่มี index ยืนยัน) |
| 2 | Credit search | `CREDIT_SEARCH`, `CREDIT_HISTORY` | 3-key lookup | — |
| 3 | Event dashboard | `NORMALISED_EVENT` (76 cols) | aggregate by type/date | **สูงมาก** (ตารางใหญ่ + view ไม่ทราบ) |
| 4 | Event detail | `NORMALISED_EVENT` | PK lookup | ต่ำ |
| 5 | Payment list | `PAYMENT` | date range + status | กลาง |
| 6 | Attachment lookup | `ATTACH_HISTORY` | polymorphic 3-key | กลาง (ไม่มี FK/index ยืนยัน) |
| 7 | Bulk load staging | `BULK_LOAD` (88 cols) | insert + status update | กลาง |
| 8 | Sequence | `SEQ` | read+update (legacy) | สูง (contention) |
| 9 | Worker claim | `NORMALISED_EVENT` | status filter + lock | **สูง** (UNK-013) |
| 10 | Menu load | `MENU`, `PROFILE_MENU` | join by profile | ต่ำ |

## 3. Index ที่เสนอ (ต้องอนุมัติ — C2)

| # | Table | Index | เหตุผล | Class |
|---|---|---|---|---|
| I-1 | `NORMALISED_EVENT` | `(NORMALISED_EVENT_TYPE_ID, LAST_MODIFIED)` | dashboard/filter | C2 |
| I-2 | `NORMALISED_EVENT` | `(PARENT_NORMALISED_EVENT_ID)` | hierarchy | C2 |
| I-3 | `NORMALISED_EVENT` | `(A_PARTY_ID)` | ค้นหา subscriber | C2 |
| I-4 | `CUSTOMER` | `(PRODUCT_ID, SERVICE_TYPE_ID)` | credit search | C2 |
| I-5 | `CUSTOMER` | `(CUSTOMER_NAME)` หรือ function-based `UPPER()` | ค้นชื่อ | C2 |
| I-6 | `PAYMENT` | `(PAYMENT_DATE, PAYMENT_STATUS_CODE)` | list/filter | C2 |
| I-7 | `ATTACH_HISTORY` | `(REFERENCE_TYPE_ID, REFERENCE_CODE, REFERENCE_ID)` | polymorphic lookup | C2 |
| I-8 | `CREDIT_HISTORY` | `(CUSTOMER_TYPE_ID, PRODUCT_ID, SERVICE_TYPE_ID)` | search | C2 |
| I-9 | `BULK_LOAD` | `(BULK_LOAD_FILE_ID, STATUS_CODE)` | batch processing | C2 |

> ทุกตัวเป็น **ข้อเสนอ** — ต้องวัด plan ก่อน/หลัง และผ่าน approval process (ห้าม AI สร้างใน production)

## 4. Read model สำหรับ dashboard (ADR-001/006)

ạng dashboard ที่ aggregate ตารางใหญ่ → ใช้:
1. **Materialized view** (Oracle) รีเฟรชตามรอบ — ต้องอนุมัติ C1
2. หรือ **projection table** ที่ worker เขียน (`EV` module เป็นเจ้าของ)

**ห้าม** query aggregate ตรงบน `NORMALISED_EVENT` จาก UI ในทุก request

## 5. Partitioning

| ประเด็น | สถานะ |
|---|---|
| Legacy partition จริงหรือไม่ | **UNKNOWN** (มีตาราง `_1479`, `_1481`, `_1481_2` ที่ดูเหมือน partition-by-copy — UNK) |
| ข้อเสนอ | พิจารณา range partition by `LAST_MODIFIED` (รายเดือน) — **Class C4/C5 ต้องอนุมัติ + migration plan** |
| Interim | archive job + index strategy |

## 6. Performance testing

| Test | เครื่องมือ | เกณฑ์ |
|---|---|---|
| Query benchmark (10 hot path) | JMH/JDBC harness | p95 ≤ legacy baseline (ต้องวัด baseline ก่อน) |
| Load test API | k6/Gatling | p95 < 500ms ที่ target RPS |
| Worker throughput | harness + synthetic events | ≥ peak × 3 (CLR-018) |
| Soak test | 24 ชม. | ไม่มี memory/connection leak |
| Oracle plan check | `EXPLAIN PLAN`/`DBMS_XPLAN` | ไม่มี full scan บนตารางใหญ่ |

## 7. ข้อห้าม

- ❌ เพิ่ม index โดยไม่วัด (write penalty)
- ❌ ใช้ hint ใน shared code
- ❌ `SELECT *` บน `NORMALISED_EVENT`/`BULK_LOAD` (76/88 คอลัมน์)
- ❌ aggregate บนตารางใหญ่ทุก request
- ❌ เปลี่ยน `optimizer` settings ใน session โดยไม่ปรึกษา DBA
