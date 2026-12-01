# 06.2 — Keys, Constraints, Sequences, Triggers, Views

## 1. Primary / Unique Keys (CONFIRMED จาก dump)

| Table | Constraint | ชนิด | คอลัมน์ |
|---|---|---|---|
| `ATLANTA_OPERATOR` | `P_ATLANTA_OPERATOR` | UNIQUE | `ATLANTA_OPERATOR_ID` |
| `ATLANTA_OPERATOR` | `P_OPERATOR_LOGIN_NAME` | UNIQUE | `OPERATOR_LOGIN_NAME` |
| `ATLANTA_PROFILE` | `U_PROFILE_ID` | UNIQUE | `ATLANTA_PROFILE_ID` |
| `CUSTOMER` | `SYS_C00213628` | **PRIMARY KEY** | `ID` (INFERRED จากชื่อ constraint) |
| `CUSTOMER` | `U_CUSTOMER` | UNIQUE | (ไม่ระบุคอลัมน์ในเอกสารนี้) |
| `CUSTOMER_NODE_TYPE` | `P_CUSTOMER_NODE_TYPE` / `U_CUSTOMER_NODE_TYPE` | UNIQUE ×2 | — |
| `CREDIT_HISTORY` | `SYS_C00213607` | **PRIMARY KEY** | `CREDIT_ID` (INFERRED) |
| `CREDIT_HISTORY` | `I_CREDIT_HISTORY` | UNIQUE | — |
| `MENU` | `U_MENU` | UNIQUE | — |
| `NORMALISED_EVENT` | `P_NORMALISED_EVENT` | UNIQUE | `NORMALISED_EVENT_ID` |
| `PAYMENT` | `P_PAYMENT` + `U_PAYMENT` | UNIQUE ×2 | `PAYMENT_ID` / `RECEIPT_NR` (INFERRED) |
| `PAYMENT_BATCH` | `P_PAYMENT_BATCH` + `P_PAYMENT_BATCH_NR` | UNIQUE ×2 | — |

> ⚠️ **ข้อสังเกตสำคัญ:** ตารางจำนวนมาก (เช่น `ATLANTA_OPERATOR`, `SEQ`, `HLR_VALIDITY`, `BULK_LOAD*`, `ATTACH_HISTORY`, `EMP`, `SERVICE_TYPE`, `REFERENCE_*`, `PRODUCT_HISTORY`) **ไม่มี PRIMARY KEY** — มีเพียง UNIQUE หรือ CHECK
> → ไม่มี row identity ที่ DB บังคับ → เสี่ยง duplicate จาก application bug

## 2. Foreign Keys

**ผลการตรวจ: ไม่พบ `FOREIGN KEY` constraint ใด ๆ ใน dump (CONFIRMED, 0 รายการ)**

ความสัมพันธ์ทั้งหมดถูกบังคับที่ application layer ตัวอย่างที่ **INFERRED** จากชื่อคอลัมน์/โค้ด:

```mermaid
erDiagram
    ATLANTA_PROFILE ||--o{ ATLANTA_OPERATOR : "ATLANTA_PROFILE_ID"
    ATLANTA_GROUP   ||--o{ ATLANTA_OPERATOR : "ATLANTA_GROUP_ID"
    ATLANTA_PROFILE ||--o{ PROFILE_MENU : "ATLANTA_PROFILE_ID"
    MENU            ||--o{ PROFILE_MENU : "MENU_ID"
    MENU            ||--o{ MENU : "PARENT_MENU_ID"
    CUSTOMER_NODE_TYPE ||--o{ CUSTOMER : "CUSTOMER_NODE_TYPE_ID"
    CUSTOMER        ||--o{ ATTACH_HISTORY : "REFERENCE_ID (polymorphic)"
    PAYMENT_BATCH   ||--o{ PAYMENT : "PAYMENT_BATCH_ID"
    PAYMENT_TYPE    ||--o{ PAYMENT : "PAYMENT_TYPE_ID"
    REFERENCE_TYPE  ||--o{ REFERENCE_CODE : "REFERENCE_TYPE_ID"
    REFERENCE_TYPE  ||--o{ ATTACH_HISTORY : "REFERENCE_TYPE_ID"
    REFERENCE_CODE  ||--o{ ATTACH_HISTORY : "REFERENCE_CODE"
    BULK_LOAD_FILE  ||--o{ BULK_LOAD : "BULK_LOAD_FILE_ID"
    BULK_LOAD_COLUMN||--o{ BULK_LOAD : "(mapping)"
    NORMALISED_EVENT||--o{ NORMALISED_EVENT : "PARENT_NORMALISED_EVENT_ID"
    SERVICE_TYPE    ||--o{ CUSTOMER : "SERVICE_TYPE_ID"
    PRODUCT_HISTORY ||--o{ CUSTOMER : "PRODUCT_ID"
```

**ทั้งหมดเป็น INFERRED** (ชื่อคอลัมน์ + JOIN ในโค้ด) — **ต้องยืนยันด้วยการ query data dictionary บน DB จริง** (read-only) ก่อนออกแบบ FK ในระบบใหม่

## 3. Index

- `CREATE INDEX` / `CREATE UNIQUE INDEX` ใน dump: **32 รายการ**
- ตัวอย่างที่ยืนยัน: `PRIMARY_ATLANTA_GROUP_ID` บน `CAT_RTC_OM`
- **ไม่มี index ใดถูกออกแบบสำหรับ query ของ `normalised_event` dashboard** (INFERRED จาก dump) → อาจเป็นสาเหตุ performance ใน M-11 (ต้องวัดจริง)

## 4. Sequence Inventory

| รายการ | ผล |
|---|---|
| Oracle `SEQUENCE` objects | **0 (ไม่พบใน dump)** |
| กลไกทดแทน | ตาราง **`SEQ(SEQ_NAME VARCHAR2(50), CURRENT_VALUE NUMBER(11), INC NUMBER(11))`** |
| การใช้งาน | `getsequence.php` → read + update; PHP เรียกชื่อเช่น `seq_file_attach_year_YYYY` |
| ชื่อ sequence ที่พบ | `seq_file_attach_year_<YYYY>` (CONFIRMED) + อื่น ๆ (UNKNOWN) |
| ความเสี่ยง | race condition (SEC-024); `NUMBER(11)` = เพดาน ~2.1e9 ต่อ sequence |

**UNKNOWN:** รายการ `SEQ_NAME` ทั้งหมดใน production (CLR-012)

## 5. Trigger Inventory

**ไม่พบ trigger ใน dump** — แต่ควรตรวจ production ด้วย:
```sql
-- READ-ONLY, รันได้หลังได้อนุญาต (ห้ามรันในเอกสารนี้)
SELECT trigger_name, table_name, triggering_event, status
  FROM all_triggers WHERE owner = 'CAT_RTC_OM';
```
→ **UNKNOWN (UNK-018)**

## 6. View Inventory

| View | หลักฐาน | สถานะ |
|---|---|---|
| `normalised_event_v` | `normalised_event_get.php:19` — `SELECT * FROM normalised_event_v WHERE ...` | **CONFIRMED ว่าถูกใช้** แต่ **ไม่มีนิยามใน dump** → UNKNOWN (UNK-016) |

> View นี้อาจมี logic การรวม event class/type ที่สำคัญ (โค้ดภายหลัง join `ec.ABBREVIATION EVENT_CLASS`, `et.ABBREVIATION EVENT_TYPE`) → **ต้องขอ DDL ของ view**

## 7. Procedure / Function / Package Inventory

**ไม่พบใน dump (0 รายการ)** และไม่พบ `prepareCall(...)` / `CallableStatement` ที่เรียก PL/SQL ใน Java core (มีเฉพาะใน wrapper `PoolConnection` ซึ่งไม่ได้ใช้)
→ **INFERRED: ระบบไม่ได้ใช้ stored procedure** (ควรยืนยันด้วย `all_procedures`)

## 8. สรุปสิ่งที่ต้องขอจาก DBA (read-only, เมื่อได้อนุญาต)

| # | รายการ |
|---|---|
| DB-1 | DDL ครบของ schema `CAT_RTC_OM` (`DBMS_METADATA.GET_DDL`) |
| DB-2 | `all_sequences`, `all_triggers`, `all_views`, `all_procedures`, `all_constraints`, `all_indexes` |
| DB-3 | row count + storage size ต่อตาราง (สำหรับ sizing) |
| DB-4 | ค่า distinct ของ `*_STATUS_CODE`, `*_TYPE_ID`, `NORMALISED_EVENT_TYPE_ID` |
| DB-5 | นิยาม `GENERAL_*`, `COL_*` จาก SME |
