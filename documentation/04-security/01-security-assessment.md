# 04.1 — Security Findings

> 🔒 ค่า secret ทั้งหมดถูก withhold — ระบุเฉพาะตำแหน่ง
> ทุก finding มี file/line หรือ pattern ที่ตรวจสอบซ้ำได้

---

## 🔴 CRITICAL

### SEC-001 — Arbitrary SQL Execution ผ่าน Generic SQL Bridge

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-001 |
| **Severity** | 🔴 Critical (CVSS ~9.8) |
| **Source File** | `php/cat_rtc_om/getdata.php` (บรรทัด 11–19), `execData.php` (บรรทัด 9–31), `showDropdown.php` (บรรทัด 8–25) |
| **Function/Line** | ประกอบสตริง `$query` จาก `$_POST`/`$_GET` โดยตรง |
| **Evidence** | ```php $column=$_POST["column"].$_GET["column"]; $table=$_POST["table"].$_GET["table"]; $criteria=$_POST["criteria"].$_GET["criteria"]; $query="SELECT TOP 100 ".$column." FROM ".$table." ".$criteria;``` และ ```case 'UPDATE': $query="UPDATE ".$table." SET ".$column." WHERE ".$criteria;``` |
| **Potential Impact** | ผู้โจมตีกำหนดตาราง/คอลัมน์/เงื่อนไขเองได้ → อ่านทั้ง schema (`ATLANTA_OPERATOR` รวม hash, `CUSTOMER`, `PAYMENT`), แก้/ลบข้อมูล, เรียก PL/SQL ที่มีสิทธิ์, ยกระดับเป็น DBA ถ้า user มีสิทธิ์สูง |
| **Recommended Remediation** | 1) ปิด endpoint ทันทีถ้าไม่จำเป็น 2) แทนด้วย domain API ที่มี allowlist ต่อ operation 3) ใช้ PreparedStatement + column whitelist 4) least-privilege DB user 5) WAF rule ชั่วคราว |
| **Verification Method** | Static: ตรวจว่าไม่มี `"..." . $var` ใน query อีก · Dynamic (isolated): ส่ง `table=DUAL` / `column=1 FROM ATLANTA_OPERATOR--` แล้วต้องถูกปฏิเสธ |

---

### SEC-002 — Broken Access Control: PHP endpoints ไม่ตรวจสอบสิทธิ์

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-002 |
| **Severity** | 🔴 Critical |
| **Source File** | ทั้งหมดใน `php/cat_rtc_om/` (ตัวแทน: `getdata.php`, `execData.php`, `customer_get.php`, `payment_get.php`, `credit_list.php`) |
| **Evidence** | จาก 191 ไฟล์ที่ decode: ไฟล์ที่เรียก `ConnectDb()` = **99**; ไฟล์ที่ไม่มีการเรียก `session_start()` = **87**; ไฟล์ที่มี pattern guard `isset($_SESSION['OPERATOR_ID'])` = **0** |
| **Potential Impact** | เข้าถึง/แก้ไขข้อมูลลูกค้า การเงิน และ event ได้โดยไม่ต้อง login (unauthenticated). การเห็นเมนูไม่ใช่การบังคับสิทธิ์ → privilege escalation ระหว่าง profile |
| **Recommended Remediation** | Middleware auth กลาง + deny-by-default route policy; session fixation fix; บังคับ role ที่ API ไม่ใช่ที่ UI |
| **Verification Method** | Crawl ทุก endpoint แบบไม่มี cookie → ต้องได้ 401/403 ทั้งหมด (ยกเว้น login) |

---

### SEC-008 — Apache Axis: Default Admin Password + Plaintext Users File + AdminServlet เปิด

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-008 |
| **Severity** | 🔴 Critical |
| **Source File** | `java/cat_wom/WEB-INF/server-config.wsdd` (บรรทัด ~10 `<parameter name="adminPassword" value="[WITHHELD — ค่า default ที่รู้กันทั่วไป]"/>`), `WEB-INF/users.lst`, `WEB-INF/web.xml` (บรรทัด 46–48, 85–86) |
| **Evidence** | `users.lst` มี 3 บรรทัดรูปแบบ `user pass` แบบ **plaintext** (รวมผู้ใช้ที่รหัสว่าง) · `AdminServlet` ถูก map ที่ `/servlet/AdminServlet` · `enableRemoteAdmin=false` อยู่ใน service ที่ **ถูก comment** จึงไม่มีผล |
| **Potential Impact** | ถ้าเข้าถึง AdminServlet ได้ → deploy/replace SOAP service (RCE ผ่าน `java:MSG`/class loading) ; users.lst → เข้าใช้ SOAP service ที่ผูก `SimpleAuthenticationHandler` |
| **Recommended Remediation** | ลบ `users.lst`/AdminServlet mapping; ใช้ strong admin password; ปิด `AdminServlet` และ `/SOAPMonitor`; จำกัด network |
| **Verification Method** | ร้องขอ `/servlet/AdminServlet` → ต้อง 403/404; ตรวจว่า `users.lst` ไม่มีอยู่ใน build artifact |

---

### SEC-010 — File Upload Validation Bypass (ทุกนามสกุลผ่าน)

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-010 |
| **Severity** | 🔴 Critical |
| **Source File** | `php/cat_rtc_om/attached_upload.php` (plaintext, บรรทัด ~70–86) |
| **Evidence** | ```php $FileTypeList="jpg,png,jpeg,gif,csv,txt"; $found=strpos($FileTypeList,strtolower($imageFileType)); if ($found >=0) { /* allow */ } else { reject }``` — `strpos()` คืน `false` เมื่อไม่พบ และใน PHP `false >= 0` เป็น **`true`** → เงื่อนไข allow เป็นจริงเสมอ · การตรวจ MIME (`getimagesize`) ถูก comment ทิ้ง |
| **Potential Impact** | อัปโหลด `.php`, `.phtml`, `.phar` ลง `attached/` (ใต้ web root) → **Remote Code Execution** ถ้า web server execute PHP ในโฟลเดอร์นั้น |
| **Recommended Remediation** | ใช้ allowlist แบบเข้มงวด (`in_array($ext, ['jpg',...], true)`), ตรวจ magic bytes, ตั้งชื่อไฟล์ใหม่ทั้งหมด (ทำอยู่แล้ว), เก็บนอก web root, ปิด PHP execution ใน upload dir, สแกน AV |
| **Verification Method** | อัปโหลด `test.php` → ต้องถูกปฏิเสธ; ตรวจ config ว่า `attached/` ไม่ execute PHP |

---

## 🟠 HIGH

### SEC-003 — Weak Password Hashing (MD5 ไม่มี salt)

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-003 |
| **Severity** | 🟠 High |
| **Source File** | `login.php` (`$password = MD5($password);`) ; `user_get_password.php`; schema `ATLANTA_OPERATOR.PASS_WORD VARCHAR2(40)` |
| **Evidence** | MD5 hex = 32 ตัวอักษร แต่คอลัมน์ 40 → INFERRED ว่าอาจรองรับรูปแบบอื่นด้วย (ไม่ยืนยัน) |
| **Potential Impact** | rainbow table / GPU cracking; การรั่วของ DB = การรั่วของรหัสผ่านทันที |
| **Recommended Remediation** | Argon2id/bcrypt + migration on next login; บังคับ password policy |
| **Verification Method** | ตรวจว่าไม่มี `MD5(`/`md5(` ใน auth path; test hash format ใน DB (isolated) |

---

### SEC-004 — SQL Injection ผ่านการต่อสตริง (หลายไฟล์)

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-004 |
| **Severity** | 🟠 High |
| **Source File** | `normalised_event_get.php:19` (`... WHERE NORMALISED_EVENT_ID = " . $NORMALISED_EVENT_ID`), `payment_get.php:32`, `hotbill_get.php`, `map_upload_import.php`, `map_attach_import.php`, `showDropdown.php` |
| **Evidence** | 17 ไฟล์มี pattern `$query = "SELECT…" . $var` · ตัวอย่าง: `$NORMALISED_EVENT_ID=$_POST["NORMALISED_EVENT_ID"].$_GET["NORMALISED_EVENT_ID"];` แล้วต่อเข้า WHERE |
| **Potential Impact** | อ่านข้อมูลทั้ง schema, bypass filter, blind extraction |
| **Recommended Remediation** | Prepared statements ทุกจุด + cast ชนิดข้อมูล (`(int)`) + parameterized API |
| **Verification Method** | SAST rule (SonarQube S3649) ต้องผ่าน; fuzz ชุด endpoint ด้วย payload ใน isolated env |

---

### SEC-005 — Hardcoded Credentials & Infrastructure Addresses (PHP)

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-005 |
| **Severity** | 🟠 High |
| **Source File** | `php/cat_rtc_om/util.php` (`ConnectDb()`) |
| **Evidence** | มี DSN/`$user`/`$pwd` ของ **dev และ prd** hardcode ในไฟล์ พร้อม IP ฐานข้อมูลจริง; มี dead branch `sqlserver`/`mysql` ที่มี credential ตัวอย่าง |
| **Potential Impact** | source leak = DB compromise; ผูก environment กับ IP |
| **Recommended Remediation** | ย้ายไป secret manager; rotate credential ทั้งหมด; ลบ dead branch |
| **Verification Method** | secret scan (gitleaks/Trivy) ต้องเป็นศูนย์ |

---

### SEC-006 — `DB.properties` อยู่ใน Web Root

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-006 |
| **Severity** | 🟠 High (→ Critical ถ้า static file ถูก serve) |
| **Source File** | `java/cat_wom/DB.properties` |
| **Evidence** | ไฟล์อยู่ที่ระดับเดียวกับ `index.jsp` (ไม่ใช่ใต้ `WEB-INF`) และมี `User`/`Password`/JDBC URL |
| **Potential Impact** | `GET /DB.properties` อาจได้ credential DB |
| **Recommended Remediation** | ย้ายเข้า `WEB-INF/` หรือ secret store; block `*.properties` ที่ reverse proxy |
| **Verification Method** | `curl /DB.properties` → ต้อง 403/404 |

---

### SEC-007 — HLR/OCS/SCG/PROV Credentials อยู่ใน Web Root + หลายสำเนา

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-007 |
| **Severity** | 🟠 High |
| **Source File** | `java/cat_wom/HLR*.properties` (8), `OCS*.properties` (5), `SCG*.properties` (13), `PROV*.properties` (3) |
| **Evidence** | ทุกไฟล์มี key `user`/`password`/`udm_user`/`udm_password` และอยู่ระดับ web root; มีไฟล์ `.bk20230405` และ dated copies |
| **Potential Impact** | เข้าสั่ง HLR (provisioning เครือข่าย) → ผลกระทบระดับโครงข่ายโทรคมนาคม |
| **Recommended Remediation** | secret store + network ACL + audit ทุกคำสั่ง HLR |
| **Verification Method** | ตรวจการเข้าถึงไฟล์ผ่าน HTTP; secret scan |

---

### SEC-009 — PHP Obfuscation Loader ด้วย `eval()` + `$_ENV` Dispatch

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-009 |
| **Severity** | 🟠 High |
| **Source File** | `php/cat_rtc_om/run.php` (loader), ใช้โดย 191 ไฟล์ |
| **Evidence** | `run.php` สร้างฟังก์ชันผ่าน `pack("H*", ...)` + `$_ENV` + เรียก `eval($content)`; payload = base64+zlib |
| **Potential Impact** | 1) ไม่สามารถ review/SAST ได้ตามปกติ 2) เป็น pattern เดียวกับ malware loader 3) ถ้า payload ถูกแก้ ผู้ตรวจจับไม่ได้ 4) Supply-chain risk |
| **Recommended Remediation** | ถอด obfuscation ใน Phase 2 (ทำแล้วในเชิงวิเคราะห์) และ **ห้ามนำ loader ไปใช้ในระบบใหม่**; ต้องมี provenance + code signing |
| **Verification Method** | ตรวจว่า build ใหม่ไม่มี `eval(`/`base64_decode(` ใน application code |

---

### SEC-013 — TLS Certificate Validation ถูกปิด (Java)

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-013 |
| **Severity** | 🟠 High |
| **Source File** | `com/png/SendSMS.java:49–70` (`X509TrustManager` ที่ `checkServerTrusted` ว่าง), `HostnameVerifier` คืน `true`; `WoUtil.java:711` (`Protocol.registerProtocol("https", …TLSSocketFactory…)`) |
| **Evidence** | ไม่มี certificate validation ใด ๆ |
| **Potential Impact** | MITM ต่อ SMS gateway / CBS endpoint → ข้อมูลลูกค้าและคำสั่ง provisioning ถูกดัก |
| **Recommended Remediation** | ใช้ default truststore + pinning; ลบ custom TrustManager |
| **Verification Method** | ตรวจการเชื่อมต่อกับ cert ที่ผิดต้อง fail |

---

### SEC-015 — SOAP Services เปิดกว้าง ไม่มี WS-Security

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-015 |
| **Severity** | 🟠 High |
| **Source File** | `WEB-INF/server-config.wsdd` (44 services), `web.xml` (`/services/*`) |
| **Evidence** | `<parameter name="allowedMethods" value="*"/>` ในเกือบทุก service; `SimpleAuthenticationHandler` ถูกประกาศแต่ **ไม่ผูกกับ service ใด** (ไม่อยู่ใน requestFlow ของ service) |
| **Potential Impact** | ใครก็ตามที่เข้าถึง network ได้สามารถเรียก `BcServices*` (สร้าง subscriber, ปรับ balance, recharge) → ผลกระทบทางการเงิน |
| **Recommended Remediation** | mTLS + WS-Security/ OAuth2 ต่อ service; allowlist method; rate limit ที่ ingress |
| **Verification Method** | เรียก service จาก network/identity ที่ไม่อนุญาต → ต้องถูกปฏิเสธ |

---

### SEC-017 — ไฟล์อัปโหลดอยู่ใต้ Web Root ไม่มี Access Control

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-017 |
| **Severity** | 🟠 High |
| **Source File** | `php/cat_rtc_om/attached/` (dir), `attached_upload.php:: $target_dir="attached/"` |
| **Evidence** | ไฟล์ถูกเก็บใน `attached/` ของ document root; ไม่พบ authorization check ตอน download (ไม่มี download script ที่ตรวจสิทธิ์) |
| **Potential Impact** | IDOR / data exposure — เดา/ brute ชื่อไฟล์ `YYYY-MM-DD_NNNNNN.ext` ได้ |
| **Recommended Remediation** | เก็บใน object storage นอก web root + signed URL + authorization ตาม reference |
| **Verification Method** | เข้าถึงไฟล์โดยไม่มี session → ต้อง 401/403 |

---

### SEC-019 — Insecure Deserialization (`XMLDecoder`)

| Field | รายละเอียด |
|---|---|
| **Finding ID** | SEC-019 |
| **Severity** | 🟠 High |
| **Source File** | `com/png/ObjectToXml.java:4,68` (`import java.beans.XMLDecoder;` / `new XMLDecoder(bais)`) |
| **Evidence** | `XMLDecoder` ใช้ deserialize XML → object โดยไม่จำกัด class |
| **Potential Impact** | ถ้า XML มาจากภายนอก (SOAP payload) → **RCE (gadget chain)**; CVE-class เดียวกับ Java deserialization |
| **Recommended Remediation** | ห้ามใช้ `XMLDecoder` กับ input ภายนอก; ใช้ Jackson/JAXB แบบ explicit type + allowlist |
| **Verification Method** | grep `XMLDecoder` = 0 ใน codebase ใหม่; unit test กับ XML ที่มี `java.lang.Runtime` |

---

## 🟡 MEDIUM

### SEC-011 — Path/Filename Handling ใน Upload (partial)

| Field | รายละเอียด |
|---|---|
| **Severity** | 🟡 Medium |
| **Source** | `attached_upload.php` (`basename()` ใช้แล้ว — ดี) แต่ `$target_file` คำนวณจากชื่อเดิมก่อน แล้วใช้แจ้ง alert |
| **Impact** | ไม่พบ path traversal โดยตรง (ชื่อปลายทางถูกสร้างใหม่) แต่การ echo ชื่อไฟล์เดิม → XSS (ดู SEC-012) |
| **Remediation** | encode output; ตรวจ `$_FILES['error']` ก่อนทุกกรณี |

### SEC-012 — Reflected/Stored XSS

| Field | รายละเอียด |
|---|---|
| **Severity** | 🟡 Medium |
| **Source** | `attached_upload.php` (`echo "<script>alert('...".basename($_FILES[...])."')"`), `getdata.php`/`showDropdown.php` (echo ค่าจาก DB ลง JS string โดยไม่ escape — `$value = "'".$arr[$i]."'"`) |
| **Impact** | ขโมย session, ทำ action แทนผู้ใช้ (โดยเฉพาะเมื่อรวมกับ SEC-002) |
| **Remediation** | Context-aware output encoding + CSP |

### SEC-014 — Session Security ไม่เพียงพอ

| Field | รายละเอียด |
|---|---|
| **Severity** | 🟡 Medium |
| **Source** | `login.php` (ไม่เรียก `session_regenerate_id()`), `attached_upload.php` (`session_start()` หลัง output), `web.xml` (timeout 10 นาที) |
| **Impact** | Session fixation, session hijacking; ไม่พบการตั้ง `HttpOnly/Secure/SameSite` ใน source |
| **Remediation** | regenerate on login, cookie flags, idle+absolute timeout |

### SEC-016 — Password Policy / Credential Handling อ่อน

| **Severity** | 🟡 Medium |
| **Source** | `login.php`, `user.php`, `user_get_password.php` (ชื่อไฟล์บ่งชี้การดึงรหัสผ่าน — ต้อง review), `users.lst` |
| **Impact** | ไม่มี policy, ไม่มี lockout, รหัสอาจถูกแสดง/ดึงได้ |
| **Remediation** | policy engine, ลบ endpoint ที่ดึงรหัส, force reset |

### SEC-018 — Vulnerable / EOL Dependencies

| **Severity** | 🟡 Medium (aggregate; บางตัว High ถ้าใช้งานจริง) |
|---|---|
| **Source** | `WEB-INF/lib`: **log4j 1.2.8** (CVE-2019-17571, CVE-2021-4104), **commons-beanutils 1.7.0** (deserialization gadget), **axis 1.x** (EOL, CVE หลายรายการ), **commons-httpclient 3.1** (EOL), `dom4j 1.6.1`, `mysql.jar` (ไม่ใช้) · PHP: **PHPExcel** (EOL 2017), **TCPDF** เก่า, **NuSOAP 0.9** (EOL), **Bootstrap 3.1.1** (XSS advisories), jQuery 1.x |
| **Impact** | ช่องโหว่ที่ทราบแล้วหลายรายการ สแกนเนอร์จะ block gate |
| **Remediation** | สร้าง SBOM → Trivy/Snyk → อัปเกรดเป็น Log4j2, Commons Collections/Beanutils ใหม่, Axis → CXF/Spring-WS, PhpSpreadsheet, TCPDF 6.6+ |
| **Verification** | Trivy scan ต้องไม่มี CRITICAL/HIGH ที่ยังไม่แก้ |

### SEC-020 — Error Message / Query Leakage

| **Severity** | 🟡 Medium |
|---|---|
| **Source** | `execData.php`: `echo "$query <br> Error:" . $e;` · หลายไฟล์ `echo $e` · Java: `e.printStackTrace()` ลง stdout |
| **Impact** | เปิดเผย schema, SQL, stack trace → ช่วยโจมตี |
| **Remediation** | central error handler + correlation id + log ภายในเท่านั้น |

### SEC-021 — ไม่มี CSRF Protection

| **Severity** | 🟡 Medium |
|---|---|
| **Source** | ทั้ง PHP app — grep `csrf`/`token` = **0 ไฟล์**; state-changing ผ่าน GET ได้ (`$_GET` ใน execData) |
| **Impact** | CSRF บน operation การเงิน (payment/credit) |
| **Remediation** | SameSite=Lax + CSRF token + POST-only mutations |

### SEC-022 — Information Disclosure จากไฟล์ค้างใน Web Root

| **Severity** | 🟡 Medium |
|---|---|
| **Source** | 764 `.java` backups + ~250 `.php/.properties` dated copies, 30 `server-config*.wsdd`, `.jarx`/`.jar.old`, `logs/`, `OFFER_TO_SCG*.tab` (~180 ไฟล์ข้อมูลธุรกิจ), `happyaxis.jsp`, `fingerprint.jsp` |
| **Impact** | เปิดเผยโค้ด/ประวัติ/config/ข้อมูลผลิตภัณฑ์; ช่วยโจมตี |
| **Remediation** | แยก artifact ที่ deploy ออกจาก source archive; block path ที่ proxy |

### SEC-024 — Concurrency / Transaction Integrity

| **Severity** | 🟡 Medium |
|---|---|
| **Source** | `ConnectionPool` (list ไม่ synchronized ครบ, `Math.random()` เลือก connection), `SEQ` table แทน sequence, worker หลายตัวไม่มี lock (UNK-013), ไม่พบ `commit/rollback` ชัดเจนใน flow |
| **Impact** | duplicate processing, เลข running ซ้ำ, ข้อมูลไม่สอดคล้อง |
| **Remediation** | ใช้ `SEQUENCE`/identity, `SELECT … FOR UPDATE SKIP LOCKED`, transaction boundary ต่อ use case |

---

## 🔵 LOW

### SEC-023 — Destructive DDL ใน Repository

| **Severity** | 🔵 Low |
|---|---|
| **Source** | `sql/ATLANTA_OPERATOR.sql` มี `DROP TABLE "CAT_RTC_OM"."..."` ก่อนทุก `CREATE TABLE` |
| **Impact** | ถ้ารันโดยไม่ตั้งใจบน DB จริง = data loss |
| **Remediation** | แยก DDL/Migration (Flyway/Liquibase) + ห้ามรัน dump ตรง |

### SEC-025 — Platform EOL

| **Severity** | 🔵 Low |
|---|---|
| **Source** | bytecode JDK 1.2, Servlet 2.3, Axis 1.x, PHP 5.x era, `com.sun.net.ssl.*` |
| **Impact** | ไม่มี security patch; upgrade path ยาก |
| **Remediation** | Modernization ( roadmap ) |

### SEC-026 — Third-party Endpoint Trust (LINE/CRM/Huawei)

| **Severity** | 🔵 Low (ต้องยืนยัน) |
|---|---|
| **Source** | decoded PHP พบ `https://api.line.me`, `http://crm.soap.api.com`, `http://10.0.117.143`, `http://10.100.74.21:8000`, `http://10.100.130.150:8001` |
| **Impact** | endpoint บางตัวเป็น **http ไม่เข้ารหัส** → ข้อมูลวิ่ง plaintext ใน network |
| **Remediation** | บังคับ TLS; ตรวจ certificate |

---

## ตารางสรุป Remediation Priority

| ลำดับ | Finding | ทำเมื่อ |
|---|---|---|
| 1 | SEC-001, SEC-002, SEC-010 | **ทันที** (hotfix) ก่อน Phase 0 |
| 2 | SEC-006, SEC-007, SEC-008 | ทันที (ย้าย secret/ปิด admin) |
| 3 | SEC-003, SEC-004, SEC-013, SEC-019 | Phase 0–1 |
| 4 | SEC-009, SEC-015, SEC-017, SEC-018 | Phase 1 |
| 5 | ที่เหลือ | Phase 2+ (ระบบใหม่ปิดช่องทางเหล่านี้โดยการออกแบบ) |

> **หมายเหตุ:** ระบบใหม่ (Next.js + Spring Boot) จะปิด SEC-001/002/004/009/010/012/014/017/020/021 **โดยการออกแบบ** — ไม่ต้องรอ hotfix ในระบบเดิม ยกเว้นช่องที่ถูกใช้อยู่ใน production
