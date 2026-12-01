# 02.2 — Business Logic Specification

> ทุกข้อความด้านล่างอ้าง source **หรือ** ถูกทำเครื่องหมาย INFERRED/UNKNOWN
> **ไม่มีการสร้าง Business Rule ขึ้นเอง** — สิ่งที่ไม่มีใน source จะถูกบันทึกเป็น UNKNOWN

---

## BL-01 — การยืนยันตัวตนของ Operator (CONFIRMED)

**Source:** `php/cat_rtc_om/login.php` (decoded)

```
input: user, password   (รับได้ทั้ง $_POST และ $_GET)
if (user=="" || password=="") → loginfail()
password = MD5(password)
SELECT O.ATLANTA_OPERATOR_ID, O.PASS_WORD, O.OPERATOR_LOGIN_NAME, O.OPERATOR_FULL_NAME,
       P.ATLANTA_PROFILE_ID, P.ATLANTA_PROFILE_NAME
  FROM ATLANTA_OPERATOR O, ATLANTA_PROFILE P
 WHERE O.ATLANTA_PROFILE_ID = P.ATLANTA_PROFILE_ID
   AND OPERATOR_LOGIN_NAME = ?      -- bind
   AND PASS_WORD = ?                -- bind
   AND STATUS_CODE = 1
if (operator_id != "") → set session, UPDATE GENERAL_2 = CURRENT_TIMESTAMP
else → loginfail()
```

**ข้อเท็จจริงที่ยืนยันได้:**
1. รหัสผ่านเก็บเป็น **MD5 ไม่มี salt** (`PASS_WORD VARCHAR2(40)`)
2. `STATUS_CODE = 1` = ผู้ใช้ที่ใช้งานได้ (INFERRED: ค่าอื่น = ถูกระงับ)
3. `GENERAL_2` ถูกใช้เก็บ **last sign-in timestamp** (CONFIRMED จาก UPDATE)
4. ไม่มี rate limit, ไม่มี lockout, ไม่มี MFA
5. Session เก็บ `OPERATOR_ID`, `USER_LOGIN`, `USER_NAME`, `PROFILE_ID`, `PROFILE_NAME`

**UNKNOWN:** นิยามของ `ATLANTA_GROUP_ID`, `PERSON_ID`, `SUPERUSER_IND_CODE` (มีคอลัมน์ แต่ไม่พบการใช้ใน code ที่อ่าน)

---

## BL-02 — การกำหนดวงเงินเครดิต (CONFIRMED บางส่วน)

**Source:** `credit.php`, `credit_search.php`, `customer.php`, schema `CUSTOMER`, `CREDIT_*`

**โครงสร้างข้อมูลที่ยืนยันได้:**

| แนวคิด | คอลัมน์ | ชนิด |
|---|---|---|
| วงเงินอัตโนมัติ | `CUSTOMER.AUTO_CREDIT_LIMIT` | NUMBER(17,2) |
| วงเงินคงที่ | `CUSTOMER.FIX_CREDIT_LIMIT` | NUMBER(17,2) |
| วงเงินชั่วคราว | `CUSTOMER.TEMP_CREDIT_LIMIT` | NUMBER(17,2) |
| ชนิดวงเงิน | `CUSTOMER.CREDIT_LIMIT_TYPE` | NUMBER(11) |
| ช่วงเวลาที่มีผล | `CREDIT_START_DATE`, `CREDIT_END_DATE` | DATE |
| ยอดบิลปัจจุบัน | `CUSTOMER.CURENT_BILL_AMOUNT` (สะกดตาม schema) | NUMBER(17,2) |
| ประวัติวงเงิน | `CREDIT_HISTORY(BILLED_AMOUNT, CREDIT_LIMIT, EFFECTIVE_START_DATE, EFFECTIVE_END_DATE, CREDIT_UNIT_TYPE_ID)` | — |
| ค้นหาตามกลุ่ม | `CREDIT_SEARCH(SEQ, CUSTOMER_TYPE_ID, PRODUCT_ID, SERVICE_TYPE_ID)` | — |
| วงเงินต่อ subscriber | `SUB_CREDIT_LIMIT(PRIMARY_IDENTITY, CREDIT_LIMIT_TYPE, AMOUNT)` | — |

**สิ่งที่ยืนยันได้:** มี 3 ประเภทวงเงิน (auto/fix/temp) + ช่วงเวลามีผล + หน่วย (unit type) + การค้นหาด้วย (customer type, product, service type)

**UNKNOWN (ห้ามเดา) — ต้องถาม Business Owner:**
- สูตรการคำนวณวงเงินอัตโนมัติจาก `CURENT_BILL_AMOUNT` / `BILLED_AMOUNT`
- ลำดับความสำคัญเมื่อมีทั้ง auto/fix/temp พร้อมกัน
- `CREDIT_LIMIT_TYPE` แต่ละค่าหมายถึงอะไร
- `CREDIT_UNIT_TYPE_ID` มีหน่วยอะไรบ้าง
- `SUB_CREDIT_LIMIT.CREDIT_LIMIT_TYPE` (VARCHAR) สัมพันธ์กับ `CUSTOMER.CREDIT_LIMIT_TYPE` (NUMBER) อย่างไร
→ บันทึกเป็น **CLR-001..CLR-005** ใน `03-requirements/02`

---

## BL-03 — Event Lifecycle (CONFIRMED + INFERRED)

**Source:** `InsertEvent.java`, `FlowUtil.java`, `AsynchronousFlow.java`, `NORMALISED_EVENT` schema

```
[ภายนอก] ──SOAP──▶ M-01 InsertEvent ──insert──▶ NORMALISED_EVENT (status?)
                                                     │
                                    AsynchronousFlow poll (SleepTime)
                                                     ▼
                              M-02 FlowUtil.process(event, ...)
                                     │              │
                          success ───┘              └─── fail
                              │                          │
                     M-03/M-04/M-05                ERROR_MESSAGE ใน RequestOutput
                              │                    (ไม่พบ retry/dead-letter ชัดเจน)
                     อัปเดตสถานะ + notify
```

**CONFIRMED:** มีตาราง `NORMALISED_EVENT` ที่มี `PARENT_NORMALISED_EVENT_ID` (รองรับ event ลูก/โซ่), `REPROCESSED_COUNT` (รองรับ retry), `NORMALISED_EVENT_FILE_ID` + `FILE_RECORD_NR` (รองรับ batch/file)
**INFERRED:** `REPROCESSED_COUNT` ใช้จำกัดจำนวน retry แต่ไม่พบ code ที่เพิ่มค่า
**UNKNOWN:** ค่า `NORMALISED_EVENT_TYPE_ID` และความหมายของสถานะ (ไม่พบตาราง lookup ของ event type ใน dump) → **CLR-006**

---

## BL-04 — HLR Command Sequencing (CONFIRMED)

**Source:** `HSS9860.java` — `OCS_TO_HLR_CMDS(CODES, VALUES, ISDN, IMSI)`

```
for each i in CODES:
    if CODES[i] == "H_SUB_MOD_APN_V2"  → MOD_APN_V2(ISDN, TPLID, IP)
    if CODES[i] == "MOD_RSZI"          → MOD_RSZI(ISDN, "Y"/"N")
    ... (catalog ของ command ~100+ รายการ)
    ส่งผ่าน Telnet socket → อ่าน response → GetCMDParameter(CMD, parameter)
```

**CONFIRMED:**
- การสั่ง HLR เป็น **sequence ของ command ตาม array `CODES`** (order สำคัญ)
- response ถูก parse ด้วย `parameter=value` substring
- มี `retry` และ `ConnectionTimeOut` จาก properties
- รองรับ **สองปลายทาง**: HLR (`server`/`port`) และ **UDM** (`udm_server`/`udm_port`) — เลือกตามเงื่อนไข (ดู `HSS9860` line ~288-292)

**INFERRED:** ถ้า command ใดล้มเหลวกลาง sequence จะไม่ rollback คำสั่งก่อนหน้า → **state ไม่สอดคล้อง** (สอดคล้องกับ M-03 "ไม่มี transaction")

**UNKNOWN:** mapping ระหว่าง `CODES` (จาก OCS) กับ HLR command ฉบับสมบูรณ์, และ HLR response code ที่ถือว่า success → **CLR-007**

---

## BL-05 — การเลือก Product Priority (CONFIRMED มีไฟล์หลักฐาน)

**Source:** `SCG_TO_PRIORITY.tab`, `WL_TO_SCG.tab`, `WOMUtil.FindMinPriorityFromProducts`, `WoUtil.FindMinPriorityFromProducts(SCG_PRODUCTS, SCG_TO_PRIORITY)`

**CONFIRMED:** มีการหาค่า priority ต่ำสุด (`Min`) จาก mapping ระหว่าง product และ priority table
**INFERRED:** ใช้เลือก offering ที่จะ activate เมื่อมีหลายตัวเลือก
**UNKNOWN:** กฎการเลือกเมื่อ priority เท่ากัน, ที่มาของไฟล์ `.tab` → **CLR-008**

> ไฟล์ `SCG_TO_PRIORITY.tab` มีขนาด 131 bytes (เล็ก) — ไม่สามารถสรุปกฎทั้งหมดได้ ชื่อและเนื้อหาถือเป็นข้อมูลภายใน (ไม่นำมาแสดง)

---

## BL-06 — Payment Status Model (CONFIRMED โครงสร้าง)

**Source:** `PAYMENT` schema

| คอลัมน์ | ความหมาย (INFERRED จากชื่อ) |
|---|---|
| `PAYMENT_STATUS_CODE` | สถานะ (ค่าตัวเลข — ไม่พบ lookup) |
| `PAYMENT_REJECTED_CODE` + `REJECTED_DATE` | การปฏิเสธ |
| `PAYMENT_RECEIVED_DATE` vs `PAYMENT_DATE` | วันที่รับเงิน vs วันที่ทำรายการ |
| `RECEIPT_NR`, `PAYMENT_BATCH_ID` | เลขใบเสร็จ + รอบนำส่ง |
| `GENERAL_1..10` | ส่วนขยาย (ความหมาย UNKNOWN) |

**UNKNOWN:** นิยามของ `PAYMENT_STATUS_CODE` และ `PAYMENT_REJECTED_CODE` → **CLR-009**
**UNKNOWN:** `GENERAL_1..10` ของทุกตาราง (มีเป็นสิบตาราง) → **CLR-010** (สำคัญมาก: อาจมีข้อมูลธุรกิจซ่อนอยู่)

---

## BL-07 — การจัดการไฟล์แนบ (CONFIRMED)

**Source:** `attached_upload.php`, `attachhistory_add.php`, `ATTACH_HISTORY`

```
upload → validate (ผิดพลาด — SEC-010) → ตั้งชื่อ date_seq.ext
       → move ไป attached/ → session: RESULT_UPLOAD, UPLOAD_FILE_NAME, UPLOAD_NAME
attachhistory_add → INSERT ATTACH_HISTORY(REFERENCE_TYPE_ID, REFERENCE_CODE, REFERENCE_ID,
                                          ATTACH_DATE, ATTACH_NAME, ATTACH_FILE, STATUS_CODE, OPERATOR_ID)
```
**CONFIRMED:** การผูกไฟล์ใช้ triple `(REFERENCE_TYPE_ID, REFERENCE_CODE, REFERENCE_ID)` — เป็น **polymorphic association** (ไม่มี FK ตรง)
**INFERRED:** `STATUS_CODE` = สถานะไฟล์ (active/deleted)

---

## BL-08 — Menu / Permission Model (CONFIRMED โครงสร้าง)

**Source:** `menu.php`, `profile_menu.php`, schema `MENU` + `PROFILE_MENU`

- `MENU(MENU_ID, MENU_NAME, URL, PARENT_MENU_ID, MENU_ORDER, MENU_SYSTEM, SHOW_FLAG, LEVEL_NO)` — menu tree 2+ ระดับ
- `PROFILE_MENU` — mapping profile → menu
- **INFERRED:** สิทธิ์ = การเห็นเมนูเท่านั้น **ไม่ใช่การบังคับใช้ที่ API** (สอดคล้องกับ SEC-002: endpoints ไม่ตรวจสิทธิ์)

---

## ข้อสรุป Phase 2

| # | ผลกระทบต่อ Modernization |
|---|---|
| 1 | Business logic ที่ "มีค่าที่สุด" อยู่ที่ **FlowUtil (18.8k LOC)** ซึ่งต้องใช้ SME อ่านร่วม |
| 2 | กฎธุรกิจจำนวนมาก **ไม่ได้อยู่ใน source** (สูตรเครดิต, HLR success code, status code) → ต้องดึงจาก SME |
| 3 | `GENERAL_*` / `COL_*` columns = **ความเสี่ยงซ่อนเร้น** (อาจเป็น business data สำคัญ) |
| 4 | PHP UI ผูกกับ SQL โดยตรง → **ไม่สามารถ lift-and-shift** ต้อง redesign API |
