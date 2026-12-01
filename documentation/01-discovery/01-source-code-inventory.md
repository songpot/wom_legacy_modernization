# 01.1 — Source Code Inventory

## 1. โครงสร้างระดับบนสุด

```
legacy/
├── java/                      6,152 files   → Web application "cat_wom" (Work Order Management)
│   └── cat_wom/
│       ├── *.properties (50)               → DB / HLR / OCS / SCG / PROV / WOM config (web root!)
│       ├── *.jws, *.jsp, *.html            → Axis JWS web services + legacy JSP
│       ├── *.tab, *.csv                    → operational data-exchange files (200+)
│       └── WEB-INF/
│           ├── web.xml, server-config*.wsdd (30 backups), users.lst
│           ├── classes/com/                 → 3,023 .java (application)
│           ├── classes/samples/             → 131 .java (Axis demo code)
│           ├── lib/                         → 23 jars
│           ├── logs/                        → 3 log files (2019)
│           ├── attachments/                 → SOAP attachment dir
│           └── jwsClasses/                  → compiled JWS
├── php/                       1,074 files  → Web application "cat_rtc_om" (RTC Order Management)
│   └── cat_rtc_om/
│       ├── *.php (243)                      → 191 obfuscated + 52 plaintext
│       ├── attached/                        → user uploads (web-accessible)
│       ├── class/                           → PHPExcel, TCPDF, pChart, PHPJasperXML, nusoap
│       ├── css/, js/, fonts/, image/
│       └── event_data.json, template.html
└── sql/                       2 files      → Oracle DDL dump (schema CAT_RTC_OM)
```

## 2. การจำแนกไฟล์ (File Classification)

### 2.1 Java — `java/cat_wom`

| กลุ่ม | จำนวน | หมายเหตุ |
|---|---|---|
| Application source `com/png/**` (hand-written runtime) | **17 ไฟล์ / 37,084 บรรทัด** | หัวใจของระบบ — วิเคราะห์ครบ |
| Application source `com/png/service/**` (HLR, provisioning) | รวมใน 17 ข้างต้น | `HSS9860` 5,315 บรรทัด |
| Generated SOAP stubs (Huawei CBS AR/BC/UVC/WO, SDP) | ~2,200 ไฟล์ | โครงสร้างซ้ำ (Request/Result/PortType/Stub/Skeleton) — อ่านเชิงโครงสร้าง |
| Dated backups `*.YYYY-MM-DD.java` | **764** | สำเนาประวัติ — **ไม่ใช่ active** (UNK-002) |
| Axis `samples/` | 131 | demo ภายนอก — ไม่ใช่ระบบงาน (UNK-003) |
| `.class` | 2,396 | major version **46 = JDK 1.2 bytecode** (CONFIRMED) |

**ไฟล์ hand-written ที่สำคัญ (CONFIRMED active — ไม่มี date suffix):**

| File | LOC | Role |
|---|---|---|
| `com/png/FlowUtil.java` | 18,796 | Business flow engine (event processing หลัก) |
| `com/png/WoUtil.java` | 5,102 | Work-order / external call orchestration |
| `com/png/service/hlr/HSS9860.java` | 5,315 | HLR/HSS/UDM provisioning ผ่าน Telnet |
| `com/png/InsertEvent.java` | 1,982 | Event queue writer/reader (`NORMALISED_EVENT`) |
| `com/png/NotifyUtil.java` | 1,809 | Outbound notification (CRM, iSAg, SMS) |
| `com/png/WorkerChild.java` | 666 | Async worker pool |
| `com/png/SynchronousWorkerChild.java` | 670 | Sync worker |
| `com/png/AsynchronousWorkerChild.java` | 658 | Async worker |
| `com/png/AsynchronousFlow.java` | 415 | Thread pool #1 (async orders) |
| `com/png/AsynchronousResponseFlow.java` | 337 | Thread pool #2 (responses) |
| `com/png/NotifyFlow.java` | 335 | Thread pool #3 (notifications) |
| `com/png/ConnectionPool.java` | ~900 | Home-made JDBC pool |
| `com/png/DBUtil.java` | 137 | Pool bootstrap |
| `com/png/ContextManager.java` | 80 | ServletContextListener — start/stop workers |
| `com/png/HttpServletUtil.java` | 47 | Axis MessageContext bridge |
| `com/png/SendSMS.java` | 224 | SMS via HTTP (TLS trust disabled — SEC-013) |
| `com/png/ObjectToXml.java` | 85 | **`XMLDecoder` deserialization (SEC-019)** |

> ⚠️ ไฟล์จำนวนมากมีชื่อซ้ำกัน (เช่น `AcctAccessCode.java` 3 ไฟล์, `RequestHeader.java` 2 ไฟล์) อยู่ต่าง package — เป็นเรื่องปกติของ generated stubs แต่ทำให้การ build แบบ manual กำกวม

### 2.2 PHP — `php/cat_rtc_om`

| กลุ่ม | จำนวน | สถานะ |
|---|---|---|
| Root `.php` ทั้งหมด | **243** | วิเคราะห์ครบ |
| — obfuscated payload (ต้อง static decode) | **191** | ✅ decode สำเร็จ 191/191 |
| — plaintext (อ่านได้ตรง) | **52** | ✅ |
| Distinct module names (ตัด version suffix) | **120** | — |
| Third-party libs (`class/`) | 414 | ระบุเวอร์ชัน/ความเสี่ยง |
| `nusoap.php` | 1 | SOAP client lib (เก่า) |

**ตัวอย่างไฟล์ plaintext ที่สำคัญ:** `attached_upload.php` (file upload — SEC-010), `attachhistory_add/get/delete.php`, `check_env.php`, `event_dummy.php`, `nusoap.php`, `adjustment_sms.php`, `*.wsdl/*.xml` partners

### 2.3 ส่วนที่ **วิเคราะห์ไม่ได้ / ไม่ได้วิเคราะห์** (ตามข้อกำหนด)

| รายการ | จำนวน | เหตุผล |
|---|---|---|
| `.class` binaries | 2,396 | ไม่ decompile (นอกขอบเขต, ไม่มีประโยชน์เท่า source) |
| `samples/` Axis demo | 131 | ไม่ใช่ระบบงาน — ต้องยืนยันก่อนลบ |
| Dated backups | 764 (.java) + ~250 (.php/.properties) | superseded — ไม่ใช่ state ปัจจุบัน |
| Binary assets (gif/png/font/eot/woff) | ~1,300 | ไม่มี business logic |
| WSDL/XSD (27/9) | 36 | ใช้เป็น API contract ได้ แต่เป็นของ Huawei (third-party) |
| `PHPExcel`/`TCPDF`/`pChart` internals | 414 | third-party — ตรวจเฉพาะ version/ช่องโหว่ |

## 3. ข้อสังเกตเชิงโครงสร้าง (Architecture smell)

1. **Two apps, one schema** — ไม่มี service boundary; PHP และ Java เขียนตารางเดียวกัน (`PAYMENT`, `CREDIT_*`, `NORMALISED_EVENT`)
2. **Web root ปนกับ config** — `DB.properties`, `HLR.properties`, `*.tab` อยู่ระดับเดียวกับ `index.jsp` (SEC-006/007)
3. **Version control แบบ manual** — สำเนาไฟล์พร้อมวันที่แทน branch/tag (764 + 250 ไฟล์)
4. **Generated code ~70% ของ Java** — ทำให้อ่านโค้ดธุรกิจจริงได้ยาก
5. **ไม่มี test ใด ๆ** — ไม่พบ test framework หรือ test file ในทั้งสองแอป (CONFIRMED)
