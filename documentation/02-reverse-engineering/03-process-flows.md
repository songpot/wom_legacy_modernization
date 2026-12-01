# 02.3 — Process Flows

> Sequence diagram แบบข้อความ (Mermaid-compatible) — ทุก flow อ้าง source

---

## PF-01 — Operator Login (CONFIRMED)

```mermaid
sequenceDiagram
    actor U as Operator
    participant B as Browser
    participant L as login.php
    participant DB as Oracle (CAT_RTC_OM)

    U->>B: กรอก user/password
    B->>L: POST user,password (หรือ GET)
    L->>L: MD5(password)
    L->>DB: SELECT ATLANTA_OPERATOR JOIN ATLANTA_PROFILE<br/>WHERE LOGIN=? AND PASS_WORD=? AND STATUS_CODE=1
    alt พบผู้ใช้
        DB-->>L: operator_id, profile
        L->>DB: UPDATE ATLANTA_OPERATOR SET GENERAL_2=CURRENT_TIMESTAMP
        L->>B: set $_SESSION[...] → redirect index.php
    else ไม่พบ
        L->>B: loginfail() → message + redirect index.php
    end
```
**Source:** `login.php` · **ข้อสังเกต:** ไม่มี session regeneration, ไม่มี CSRF, รับ credential ทาง GET ได้

---

## PF-02 — Generic CRUD (ทุกหน้าจอ master data) (CONFIRMED)

```mermaid
sequenceDiagram
    participant UI as credit.php / customer.php (JS)
    participant G as execData.php
    participant Q as getdata.php
    participant DB as Oracle

    UI->>Q: POST table,column,criteria,order,... (GET/POST)
    Q->>DB: SELECT TOP 100 <column> FROM <table> <criteria> ...
    DB-->>Q: rows
    Q-->>UI: "var table = new Array(); ..."  (JavaScript!)
    UI->>UI: eval/execute JS → render ตาราง
    UI->>G: POST execType=UPDATE, table, column="a=1,b=2", criteria="id=5"
    G->>DB: UPDATE <table> SET a=1,b=2 WHERE id=5
    G-->>UI: (silent success) / "query<br>Error:..."
```
**Source:** `getdata.php`, `execData.php`, `showDropdown.php`, `credit.php` — **นี่คือ pattern หลักของทั้งระบบ**
**ความเสี่ยง:** SQL injection / arbitrary SQL (SEC-001), error leak (SEC-020)

---

## PF-03 — Event Ingestion → Provisioning → Notification (CONFIRMED + INFERRED)

```mermaid
sequenceDiagram
    participant EXT as CBS / CRM / SCG
    participant AX as Axis (cat_wom)
    participant IE as InsertEvent
    participant DB as NORMALISED_EVENT
    participant AF as AsynchronousFlow (worker)
    participant FU as FlowUtil
    participant HLR as HLR/HSS/UDM (Telnet)
    participant NF as NotifyFlow

    EXT->>AX: SOAP request (BcServices*/WoServices*/CallBack)
    AX->>IE: insert event
    IE->>DB: INSERT NORMALISED_EVENT (+PROCESSED status?)
    IE->>IE: FilterAndNotifyEvent()

    loop ทุก SleepTime วินาที
        AF->>DB: poll งานที่ยังไม่ประมวลผล
        AF->>FU: process(connection, event, ...)
        alt ต้อง provisioning
            FU->>HLR: Telnet command sequence (MOD_*, H_SUB_*)
            HLR-->>FU: response (parameter=value)
        end
        alt ต้องแจ้งเตือน
            FU->>NF: enqueue notify
            NF->>EXT: HTTP POST (CRM/iSAg/SMS)
        end
        FU->>DB: UPDATE สถานะ + ERROR_MESSAGE (ถ้ามี)
    end
```
**INFERRED:** ช่วง "poll งาน" — ยังไม่ยืนยันกลไก lock (UNK-013)

---

## PF-04 — Attachment Upload & Link (CONFIRMED)

```mermaid
sequenceDiagram
    actor U as Operator
    participant A as attached_upload.php
    participant H as attachhistory_add.php
    participant FS as attached/ (web root)
    participant DB as ATTACH_HISTORY

    U->>A: multipart file
    A->>A: ตรวจขนาด ≤ 500,000 B; ตรวจชนิด (บกพร่อง — SEC-010)
    A->>A: getSequence("seq_file_attach_year_YYYY") → SEQ table
    A->>FS: move_uploaded_file → YYYY-MM-DD_NNNNNN.ext
    A-->>U: alert + hidden fields (ชื่อไฟล์เดิม → reflected XSS)
    U->>H: บันทึกการผูก (reference_type, reference_code, reference_id)
    H->>DB: INSERT ATTACH_HISTORY
```
**Source:** `attached_upload.php`, `attachhistory_add.php`, `getsequence.php` (`SEQ` table)

---

## PF-05 — Credit Search (CONFIRMED)

```mermaid
flowchart TD
    A[หน้า credit_search] --> B[เลือก customer type / product / service type]
    B --> C[execData INSERT/UPDATE CREDIT_SEARCH]
    C --> D[credit_search_list แสดงรายการ]
    D --> E[credit.php: กำหนด auto/fix/temp limit + ช่วงวันที่]
    E --> F[validateInputMain - client side]
    F --> G[execData UPDATE CUSTOMER]
    G --> H[บันทึก CREDIT_HISTORY?]
    H --> I[process_credit.php → แจ้ง CBS?]
```
**CONFIRMED:** UI + validation + ตาราง
**INFERRED:** ขั้น `CREDIT_HISTORY` และ `process_credit → CBS` (ไม่พบการเขียนใน code ที่ยืนยันได้)

---

## PF-06 — Sequence Generation (CONFIRMED)

```php
// getsequence.php → SEQ table (แทน Oracle SEQUENCE)
SELECT ... FROM SEQ WHERE SEQ_NAME = ?   → CURRENT_VALUE, INC
UPDATE SEQ SET CURRENT_VALUE = CURRENT_VALUE + INC
```
**CONFIRMED:** ระบบ **ไม่ใช้ Oracle SEQUENCE** (dump ก็ไม่มี sequence) แต่ใช้ตาราง `SEQ` แทน
→ **ความเสี่ยง concurrency** (race condition) เมื่อมีผู้ใช้พร้อมกัน (SEC-024)

---

## PF-07 — Bulk Load (INFERRED)

```
upload ไฟล์ → BULK_LOAD_FILE → map คอลัมน์ตาม BULK_LOAD_COLUMN
           → parse แต่ละ row → BULK_LOAD(COL_01..COL_70) → map_upload_import → ตารางปลายทาง
```
**CONFIRMED:** schema ทั้ง 3 ตาราง; **UNKNOWN:** รูปแบบไฟล์และ mapping จริง (CLR-011)
