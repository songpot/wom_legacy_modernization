# 01.6 — Scheduled Jobs, Background Processing & File I/O

## 1. Background processing (Java) — CONFIRMED

### 1.1 Model

ไม่มี cron / Quartz / `ScheduledExecutorService` ในระบบ — ใช้ **`Thread` + poll loop**:

```
ContextManager.contextInitialized()
   ├─ HSS9860.SRV("WOM")                 // init HLR connection pool/state
   ├─ AsynchronousFlow.start()            // Thread (daemon)
   │     └─ WorkerChild("Y") × NoOfWorker
   ├─ AsynchronousResponseFlow.start()    // Thread (daemon)
   └─ NotifyFlow.start()                  // Thread (daemon)
          └─ NotifyWorkerChild × NoOfWorker
```

`AsynchronousFlow.ProcessEvent()`:
```java
while (run) {
    Thread.sleep(1000 * SleepTime);   // SleepTime จาก WOM.properties
    ...                               // ดึงงานจากคิว (NORMALISED_EVENT)
}
```

### 1.2 Queue = ตาราง `NORMALISED_EVENT`

| หลักฐาน | รายละเอียด |
|---|---|
| `InsertEvent.java:1892` | `ps = connection.prepareStatement(query)` — เขียน event |
| `InsertEvent.SelectEvent()` | `select * from normalised_event where normalised_event_id = ?` |
| `InsertEvent.FilterAndNotifyEvent(connection, hash)` | คัดกรอง + ส่ง notify หลัง insert |
| ตาราง | 76 คอลัมน์ (party A/B, event type, file record, reprocessed_count, …) |
| ตารางคู่ | `NORMALISED_EVENT_TEMP`, `NORMALISED_EVENT_1479`, `_1481`, `_1481_2` (partition-by-copy) |

**STATUS:** กลไก "หยิบงาน" (claim row) ยังไม่ยืนยัน — ไม่พบ `SELECT ... FOR UPDATE` หรือ `SKIP LOCKED` ในโค้ดที่อ่าน (UNK-013)
→ ถ้าไม่มี locking จะเกิด **double processing** เมื่อ worker หลายตัวทำงานพร้อมกัน (INFERRED ความเสี่ยงสูง)

### 1.3 Worker thread bookkeeping

`WorkerChild`:
- `static synchronized int FindChildIdleProcess(Thread[] th)`
- `static synchronized void UpdateChildStatus(int ChildNo, String Status)`
- `static synchronized String GetChildStatus(int ChildNo, boolean remove_flag)`
- `SetNoOfChild(NoOfWorker)`, `th[i].setDaemon(true)`

> สถานะ worker เก็บใน static field → **ไม่ survive restart** และไม่มี distributed coordination

## 2. PHP-side background / batch (CONFIRMED)

| ไฟล์ | หน้าที่ |
|---|---|
| `adjustment_sms.php` (+15 dated versions) | bulk adjustment + SMS แจ้งเตือน |
| `sendsms_process.php` | ประมวลผลคิว SMS |
| `process_credit.php`, `process_payment.php`, `process_send_error_event.php` | batch processors |
| `load_customer.php`, `load_payment.php`, `load_product.php` | bulk load |
| `maintain_partition.php` | **partition maintenance (DDL!)** |
| `map_upload_import.php`, `map_attach_import.php` | import ไฟล์ GIS/map |
| `ocs_converter.php` | แปลงข้อมูลสำหรับ OCS |
| `sy.php`, `sy_fix.php` | utility/migration scripts (ค้างอยู่ใน production path) |

> ไม่พบ scheduler ใน source → คาดว่าเรียกผ่าน cron ของ OS (UNK-014) — **ต้องขอ crontab**

## 3. File upload / download

### 3.1 Upload (PHP) — `attached_upload.php` (plaintext, CONFIRMED)

```php
$target_dir  = "attached/";
$target_file = $target_dir . basename($_FILES["fileToUpload"]["name"]);
$FileTypeList = "jpg,png,jpeg,gif,csv,txt";
$found = strpos($FileTypeList, strtolower($imageFileType));
if ($found >=0) { /* allow */ } else { /* reject */ }
move_uploaded_file($_FILES["fileToUpload"]["tmp_name"], $target_dir.$new_file);
```

| ประเด็น | รายละเอียด |
|---|---|
| ชื่อไฟล์ปลายทาง | `YYYY-MM-DD_NNNNNN.<ext>` (จาก sequence `seq_file_attach_year_YYYY`) → **path traversal ถูกตัดทอน** (ดี) |
| ขนาดสูงสุด | 500,000 bytes (hardcoded) |
| ตรวจชนิดไฟล์ | **ผิดพลาดร้ายแรง**: `strpos()` คืน `false` เมื่อไม่พบ และ `false >= 0` เป็น `true` → **ทุกนามสกุลผ่าน** (SEC-010) |
| ตรวจ MIME | ถูก comment ทิ้ง (`getimagesize`) |
| ที่เก็บ | `attached/` ซึ่ง **อยู่ใต้ web root** → ดาวน์โหลดตรงได้ ไม่มี access control (SEC-017) |
| Session | `session_start()` ถูกเรียก **หลัง** มี output แล้ว |
| Metadata | `attachhistory_add.php` → ตาราง `ATTACH_HISTORY` |

### 3.2 Upload (Java)
- Axis SOAP attachments: `<parameter name="attachments.Directory" value="./attachments"/>`
- ไม่จำกัดขนาด/ชนิดใน `server-config.wsdd` (SEC-015)
- `WEB-INF/attachments/` เป็นที่เก็บ

### 3.3 Download
- PHP: ไฟล์ใน `attached/` เข้าถึงด้วย URL ตรง
- Java: `GzipUtil` (บีบอัด payload), `ObjectToXml` (แนบ object XML) — ไม่มี endpoint ดาวน์โหลดแบบมี auth

### 3.4 Data-exchange files (Java web root, CONFIRMED)

| Pattern | จำนวน | ความหมาย |
|---|---|---|
| `OFFER_TO_SCG.YYYY-MM-DD.tab` | ~180 | snapshot รายการ offer ส่งให้ SCG (2019-11 → 2026-11) |
| `FU_TO_SCG.*.tab` | ~18 | follow-up/update ส่ง SCG |
| `WL_TO_SCG.tab` | 4 | whitelist |
| `SCG_TO_PRIORITY.tab` | 1 | mapping offer → priority |
| `PO_Tourist_SIM.csv` | 1 | ข้อมูล SIM นักท่องเที่ยว |

> ไฟล์เหล่านี้ **วางใน document root** → ข้อมูลลูกค้า/ผลิตภัณฑ์เปิดเผยได้ (SEC-022)
> ยังไม่พบ code ที่สร้าง/ส่งไฟล์เหล่านี้ในชุด source → **สร้างโดย process ภายนอกหรือ manual** (UNK-015)

## 4. ข้อสรุป

| # | Finding |
|---|---|
| JOB-01 | ไม่มี distributed job coordination — worker หลายตัวอาจหยิบงานซ้ำ |
| JOB-02 | ไม่มี retry/dead-letter policy ที่ชัดเจน (`REPROCESSED_COUNT` มีใน schema แต่ไม่พบ logic ที่ใช้) |
| JOB-03 | ไม่มี scheduler ใน source → operational dependency ที่ไม่ documented |
| JOB-04 | ไฟล์ upload/download และ data-exchange อยู่ใน web root ทั้งหมด |
| JOB-05 | `maintain_partition.php` รัน DDL ได้จาก web endpoint |
