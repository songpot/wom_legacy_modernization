# 01.2 — Entry Points

## 1. Java Web Application (`cat_wom`)

### 1.1 Servlet / URL mapping (CONFIRMED — `WEB-INF/web.xml`)

| URL pattern | Servlet | ความเสี่ยง |
|---|---|---|
| `/services/*` | `org.apache.axis.transport.http.AxisServlet` | จุดเข้า SOAP ทั้งหมด |
| `*.jws` | AxisServlet | JWS (source ถูก compile runtime) |
| `/servlet/AxisServlet` | AxisServlet | WSDL/list |
| `/servlet/AdminServlet` | Axis AdminServlet | **Admin surface (SEC-008)** |
| `/SOAPMonitor` (port 5001) | `SOAPMonitorService` | debug surface |
| `/` → `index.jsp`, `index.html`, `index.jws` | welcome files | — |

- Session timeout: **10 นาที**
- Listener: `com.png.ContextManager` → start worker threads ตอน boot
- Listener: `AxisHTTPSessionListener`

### 1.2 SOAP services (CONFIRMED — `WEB-INF/server-config.wsdd`, 44 `<service>`)

**กลุ่มที่เปิดใช้งาน (ไม่ถูก comment):**

| กลุ่ม service | จำนวน | Class หลัก |
|---|---|---|
| `BcServices*Port` (Huawei CBS BC) | 32 | `com.huawei.www.bme.cbsinterface.*.BcServics*BindingSkeleton` |
| `CallBackWebServicePort` | 1 | `com.cat.ws.entity.womcallback.CallBackWebServiceServiceSoapBindingSkeleton` |
| `HSS9860` | 1 | `com.png.service.hlr.HSS9860` (ผ่าน `HSS9860SoapBindingSkeleton`) |
| `OrderItemService` | 1 | `com.png.www.service.orderitem.OrderItemService` |
| `SDPBasicServices` | 1 | `com.huawei.sdp.ib.basicservices.BasicServicesSoapBindingSkeleton` |
| `UvcServicesModifyVoucherLockPort` | 1 | Huawei UVC |
| `WoServicesPort` | 1 | `com.huawei...woservices.WoServicsBindingSkeleton` |
| *ถูก comment*: `AdminService`, `Version`, `command_rpc/_document/_wrapped`, `MyService`, `urn:xmltoday-delayed-quotes` | — | — |

**Global config ที่สำคัญ (CONFIRMED):**
```xml
<parameter name="adminPassword" value="[WITHHELD]"/>   <!-- plaintext default (SEC-008) -->
<parameter name="attachments.Directory" value="./attachments"/>
<requestFlow> ... JWSHandler(scope=session) ... log ... </requestFlow>
```
> `allowedMethods="*"` ถูกใช้กับ service ส่วนใหญ่ → **เปิดทุก public method โดยไม่มี WS-Security** (SEC-015)

### 1.3 JWS / JSP (legacy, CONFIRMED)
- `My.jws`, `echo`/`EchoHeaders.jws`, `SAM.jws`, `StockQuoteService.jws`, `SAM.jsp`
- `fingerprint.jsp`, `happyaxis.jsp`, `i18nLib.jsp`, `util.jsp` (39KB), `index.jsp`, `ThreadList.jsp`
- ⚠️ `happyaxis.jsp` / `fingerprint.jsp` เป็น Axis sample ที่เปิดเผยข้อมูล environment (SEC-022)

## 2. PHP Web Application (`cat_rtc_om`)

### 2.1 Dispatch mechanism (CONFIRMED)

ทุก endpoint ทำรูปแบบเดียวกัน:
```php
<?php
require_once('run.php');
ru('<base64+zlib payload>');     // ← eval() ภายใน run.php
?>
```
`run.php` สร้างตัวถอดรหัสด้วย `$_ENV` + `pack()` + ตัวแปรฟังก์ชัน แล้วเรียก `eval()` (SEC-009)

### 2.2 หมวด endpoint (CONFIRMED — 120 distinct modules)

| หมวด | ตัวอย่าง | จำนวน |
|---|---|---|
| Authentication | `login.php`, `logout.php`, `user_get_password.php` | 3 |
| Master CRUD | `customer`, `credit`, `credit_search`, `payment`, `product`, `profile`, `menu`, `profile_menu`, `bf_reference_code`, `bf_reference_type`, `user`, `setting`, `operatorinformation_get` | ~40 |
| Event / monitoring | `normalised_event*` (dashboard/summary/grep/zgrep/list/get), `event_dummy` | ~50 |
| Bulk / map upload | `map_upload*`, `map_attach_*`, `bulk` | ~15 |
| Attachment | `attached_upload`, `attachhistory_add/get/delete` | 4 |
| External WS clients | `query_custinfo_{ws,rs,raw_xml,gws}`, `query_validity_*`, `query_msim_*`, `simota_ws`, `ocs_ws`, `pcf_ws`, `pcfgw*`, `reorder_*`, `ims_ws`, `check_change_sim_ws`, `hotbill*` | ~25 |
| Generic SQL bridge | `getdata.php`, `execData.php`, `showDropdown.php`, `getsequence.php` | 4 |
| Reports | `report_customer`, `process_credit`, `process_payment`, `process_send_error_event`, `send*` | ~8 |

### 2.3 Entry point ที่อันตรายที่สุด (CONFIRMED)

`getdata.php`, `execData.php`, `showDropdown.php` รับ **ชื่อตาราง/คอลัมน์/เงื่อนไข/ค่า จาก HTTP request** แล้วประกอบเป็น SQL โดยตรง:

```php
// getdata.php
$query = "SELECT TOP 100 ".$column."  FROM ".$table." ".$criteria." ".$group_by." ".$order;

// execData.php
case 'INSERT': $query = "INSERT INTO ".$table." ( ".$column." ) VALUES ( ".$values." )";
case 'UPDATE': $query = "UPDATE ".$table." SET ".$column." WHERE ".$criteria;
case 'DELETE': $query = "DELETE FROM ".$table." WHERE ".$criteria;
```
→ **Arbitrary SQL execution / authentication bypass / data exfiltration** (SEC-001)

## 3. Background entry points (Java, CONFIRMED)

`ContextManager.contextInitialized()` เริ่ม thread 3 ตัว (daemon):

| Thread | Class | หน้าที่ |
|---|---|---|
| 1 | `AsynchronousFlow` → `WorkerChild` × `NoOfWorker` | ประมวลผล event คิว async |
| 2 | `AsynchronousResponseFlow` → workers | ประมวลผล response จากปลายทาง |
| 3 | `NotifyFlow` → `NotifyWorkerChild` × `NoOfWorker` | ส่ง notification (CRM/iSAg/SMS) |

`contextDestroyed()` เรียก `StopProcess()` + `HSS9860.SHD("WOM")` พร้อม `Thread.sleep(3000)`

**ไม่มี OS-level scheduler (cron/quartz) ใน source** — การตั้งเวลาเป็นการ poll loop + `SleepTime` จาก `WOM.properties` (CONFIRMED)
