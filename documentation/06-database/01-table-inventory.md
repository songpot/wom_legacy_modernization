# 06.1 — Table Inventory & Column Mapping

ทั้งหมดอยู่ใน schema `CAT_RTC_OM` · ที่มา: `sql/ATLANTA_OPERATOR.sql` (CONFIRMED)

## 1. Inventory (29 ตาราง)

| # | Table | Cols | หมวด | Module | หมายเหตุ |
|---|---|---|---|---|---|
| 1 | `ATLANTA_OPERATOR` | 26 | Security/master | M-07 | ผู้ใช้ระบบ + `PASS_WORD` (MD5) |
| 2 | `ATLANTA_PROFILE` | — | Security/master | M-07 | profile/สิทธิ์ |
| 3 | `ATLANTA_GROUP`* | — | Security/master | M-07 | *อ้างโดย `ATLANTA_GROUP_ID` — **ไม่มีใน dump** (UNK-017) |
| 4 | `MENU` | 10 | Security/master | M-07 | menu tree |
| 5 | `PROFILE_MENU` | — | Security/master | M-07 | profile↔menu |
| 6 | `EMP` | — | Master | M-09 | พนักงาน |
| 7 | `CUSTOMER` | 16 | Business | M-08 | ข้อมูลลูกค้า + วงเงิน |
| 8 | `CUSTOMER_NODE_TYPE` | — | Reference | M-08/09 | ชนิดโหนดลูกค้า |
| 9 | `CREDIT_SEARCH` | 4 | Business | M-08 | เงื่อนไขค้นหาวงเงิน |
| 10 | `CREDIT_HISTORY` | 9 | Business/history | M-08 | ประวัติวงเงิน |
| 11 | `SUB_CREDIT_LIMIT` | 3 | Business | M-08 | วงเงินต่อ subscriber |
| 12 | `SERVICE_TYPE` | — | Reference | M-08/09 | ชนิดบริการ |
| 13 | `PRODUCT_HISTORY` | 20 | Business/history | M-09 | product master (versioned) |
| 14 | `PAYMENT` | 23 | Business | M-10 | การชำระเงิน |
| 15 | `PAYMENT_BATCH` | — | Business | M-10 | รอบนำส่ง |
| 16 | `PAYMENT_TYPE` | — | Reference | M-10 | ชนิดการชำระ |
| 17 | `REFERENCE_CODE` | — | Reference | M-09/13 | lookup code |
| 18 | `REFERENCE_TYPE` | — | Reference | M-09/13 | lookup type |
| 19 | `SEQ` | 3 | Infra | M-14 | sequence จำลอง (`SEQ_NAME`,`CURRENT_VALUE`,`INC`) |
| 20 | `NORMALISED_EVENT` | **76** | Core/queue | M-01/M-11 | คิว event หลัก |
| 21 | `NORMALISED_EVENT_TEMP` | — | Core/queue | M-01 | staging |
| 22 | `NORMALISED_EVENT_1479` | — | Core/archive | M-01 | partition-by-copy |
| 23 | `NORMALISED_EVENT_1481` | — | Core/archive | M-01 | partition-by-copy |
| 24 | `NORMALISED_EVENT_1481_2` | — | Core/archive | M-01 | partition-by-copy |
| 25 | `BULK_LOAD` | **88** | Batch | M-12 | staging (`COL_01..COL_70`) |
| 26 | `BULK_LOAD_COLUMN` | — | Batch | M-12 | column mapping |
| 27 | `BULK_LOAD_FILE` | — | Batch | M-12 | ไฟล์ที่อัปโหลด |
| 28 | `ATTACH_HISTORY` | 9 | Business | M-13 | ไฟล์แนบ (polymorphic) |
| 29 | `HLR_VALIDITY` | 3 | Integration | M-03 | mapping MSISDN→code/value |
| — | `TOAD_PLAN_TABLE` | — | **Tooling artifact** | — | ตารางของ TOAD (ไม่ใช่ของแอป) — ควรตัดออก |

## 2. Column Mapping — ตารางสำคัญ

### 2.1 `CUSTOMER` (16 cols)

| Column | Type | Null | Business meaning |
|---|---|---|---|
| `ID` | NUMBER(11) | NOT NULL | PK (INFERRED) |
| `ACCOUNT_NAME` | VARCHAR2(100) | — | ชื่อบัญชี |
| `CUSTOMER_NAME` | VARCHAR2(255) | — | ชื่อลูกค้า |
| `CUSTOMER_NODE_TYPE_ID` | NUMBER(11) | — | FK→`CUSTOMER_NODE_TYPE` (INFERRED) |
| `CURENT_BILL_AMOUNT` | NUMBER(17,2) | — | ยอดบิลปัจจุบัน (**สะกดผิดใน schema**) |
| `BILLED_DATE` | DATE | — | วันที่เรียกเก็บ |
| `AUTO_CREDIT_LIMIT` | NUMBER(17,2) | — | วงเงินอัตโนมัติ |
| `FIX_CREDIT_LIMIT` | NUMBER(17,2) | — | วงเงินคงที่ |
| `TEMP_CREDIT_LIMIT` | NUMBER(17,2) | — | วงเงินชั่วคราว |
| `CREDIT_LIMIT_TYPE` | NUMBER(11) | — | ชนิดวงเงิน (ค่าความหมาย UNKNOWN) |
| `CREDIT_START_DATE` / `CREDIT_END_DATE` | DATE | — | ช่วงมีผล |
| `SERVICE_NAME` | VARCHAR2(255) | — | ชื่อบริการ |
| `PRODUCT_ID` / `SERVICE_TYPE_ID` | NUMBER(11) | — | FK (INFERRED) |
| `LAST_MODIFIED` | DATE | — | audit (ไม่มี `MODIFIED_BY`!) |

### 2.2 `NORMALISED_EVENT` (76 cols — core table)

| กลุ่มคอลัมน์ | ตัวอย่าง | ความหมาย |
|---|---|---|
| Identity | `NORMALISED_EVENT_ID`, `NORMALISED_EVENT_TYPE_ID` | PK + ชนิด event |
| Hierarchy | `PARENT_NORMALISED_EVENT_ID` | event ลูก/โซ่ |
| Batch/file | `NORMALISED_EVENT_FILE_ID`, `FILE_RECORD_NR`, `EXTERNAL_FILE_RECORD_NR`, `ORIGINAL_FILE_ID`, `ORIGINAL_FILE_RECORD_NR` | tracing ระดับไฟล์ |
| Retry | `REPROCESSED_COUNT` | จำนวน reprocess |
| Party A (caller) | `A_PARTY_ID`, `A_PARTY_NETWORK_ID`, `A_PARTY_NAME`, `A_PARTY_TON_CODE`, `A_PARTY_CELL_ID`, `A_PARTY_CARRIER_CODE`, `A_PARTY_LOCATION_CODE`, `A_PARTY_ROUTE` | ข้อมูลผู้เรียก |
| Party B (callee) | `B_PARTY_*` (โครงเดียวกัน) | ข้อมูลผู้ถูกเรียก |
| Audit | `LAST_MODIFIED` | — |

> คอลัมน์ที่เหลือ (อีก ~50) เป็นฟิลด์เฉพาะธุรกิจ/`GENERAL_*` — **ไม่แสดงรายละเอียดทั้งหมดในเอกสารนี้** เพราะยังไม่ยืนยันความหมาย (CLR-010)

### 2.3 `PAYMENT` (23 cols)

ดู `02-reverse-engineering/02-business-logic-specification.md` §BL-06

### 2.4 `ATLANTA_OPERATOR` (26 cols)

| Column | Type | หมายเหตุ |
|---|---|---|
| `ATLANTA_OPERATOR_ID` | NUMBER(11) NOT NULL | PK (UNIQUE constraint `P_ATLANTA_OPERATOR`) |
| `OPERATOR_LOGIN_NAME` | VARCHAR2(44) NOT NULL | UNIQUE (`P_OPERATOR_LOGIN_NAME`) |
| `PASS_WORD` | VARCHAR2(40) | MD5 hash (SEC-003) |
| `ATLANTA_PROFILE_ID` | NUMBER(11) | FK→`ATLANTA_PROFILE` (INFERRED) |
| `ATLANTA_GROUP_ID` | NUMBER(11) | FK→`ATLANTA_GROUP` (**ตารางไม่มีใน dump**) |
| `SUPERUSER_IND_CODE` | NUMBER(1) | flag superuser |
| `STATUS_CODE` | NUMBER(11) | 1 = active (CONFIRMED จาก login query) |
| `GENERAL_1..10` | VARCHAR2(100) | **ความหมาย UNKNOWN** (พบว่า `GENERAL_2` = last sign-in) |
| `LAST_MODIFIED` / `LAST_MOD_ATLANTA_OPERATOR_ID` | DATE / NUMBER | audit |

### 2.5 ตารางที่มี "GENERAL"/"COL" เป็นสิบ

`PAYMENT.GENERAL_1..10`, `BULK_LOAD.COL_01..COL_70`, `ATLANTA_OPERATOR.GENERAL_1..10`, `PRODUCT_HISTORY.*`
→ **ความเสี่ยงสูงต่อ modernization**: อาจมีข้อมูลธุรกิจสำคัญซ่อนอยู่ ต้องให้ SME ยืนยันทีละคอลัมน์ (CLR-010)

## 3. Column naming conventions ที่ตรวจพบ

| Pattern | ความหมาย |
|---|---|
| `*_ID` | surrogate key (NUMBER(11)) |
| `*_CODE` | code (มัก NUMBER แต่บางที่เป็น VARCHAR เช่น `HLR_VALIDITY.CODE`) |
| `*_IND_CODE` | boolean flag |
| `*_DATE` / `LAST_MODIFIED` | timestamp |
| `*_NR` | เลขที่เอกสาร (`RECEIPT_NR`, `FILE_RECORD_NR`) |
| `GENERAL_n`, `COL_nn` | ที่เก็บข้อมูลอเนกประสงค์ (anti-pattern) |
| `CURENT_BILL_AMOUNT` | **typo** ของ CURRENT |
