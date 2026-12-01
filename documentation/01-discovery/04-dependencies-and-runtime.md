# 01.4 — Dependencies & Runtime

## 1. Java

| รายการ | ค่า | หลักฐาน |
|---|---|---|
| Bytecode version | **major 46 → JDK 1.2** | `od -j6 -N2 ContextManager.class` = `0 46` |
| Servlet spec | **2.3** (DTD `web-app_2_3.dtd`) | `web.xml` |
| SOAP stack | **Apache Axis 1.x** (2007-era) | `lib/axis.jar`, `server-config.wsdd` |
| Logging | **Log4j 1.2.8** (2007) | `lib/log4j-1.2.8.jar` |
| JDBC | `oracle11.1.jar` (ojdbc, 2008) | `lib/` |
| Build system | **ไม่พบ** (`build.xml`/`pom.xml` ไม่อยู่ในชุด source) | UNK-004 |
| Target runtime | Servlet container (Tomcat/JBoss?) ที่รองรับ Servlet 2.3 | UNK-005 |

### Libraries (`WEB-INF/lib`, CONFIRMED)

| JAR | Version | หมายเหตุ |
|---|---|---|
| `axis.jar` (+ `.jarx` 3 สำเนา, `.jar.old`) | 1.x | SOAP engine — EOL |
| `commons-httpclient` | 3.1 (2012) | EOL |
| `commons-beanutils` | 1.7.0 | **ช่องโหว่ deserialization ที่มีชื่อเสียง** |
| `commons-codec` | 1.3 | เก่า |
| `commons-discovery` / `commons-logging` | 0.2 / 1.0.4 | เก่า |
| `dom4j` | 1.6.1 (2009) | XML parser เก่า |
| `log4j` | **1.2.8** | CVE-2019-17571, CVE-2021-4104 |
| `bcprov-jdk14-161` | 1.61 | JCE provider |
| `oracle11.1.jar` | 11.1 | JDBC |
| `mysql.jar` | 2006 | **ไม่ได้ใช้** (DB เป็น Oracle) — dead dependency |
| `jaxrpc`, `saaj`, `wsdl4j-1.5.1`, `openjms-client-0.7.6.1`, `exolabcore-0.3.7`, `jms-1.0.2a`, `activation` | 2002–2007 | legacy stack |
| `axis-ant.jar` | 2007 | build-time only |

> **ไม่มี dependency management** → ไม่สามารถ scan ด้วย Trivy/Snyk ได้ตรง ๆ ต้องมี SBOM ก่อน (ดู `07-operations/02`)

## 2. PHP

| รายการ | ค่า | หลักฐาน |
|---|---|---|
| PHP version | **ไม่ระบุใน source**; ใช้ `$_ENV` + `eval` + `MD5()` + `PDO` | INFERRED: PHP 5.x–7.x |
| DB driver | `PDO` + `oci` (Oracle), fallback `sqlsrv`/`mysql` | `util.php` |
| Extension ที่ต้องมี | `pdo_oci`, `zlib`, `openssl`, `gd` (pChart/TCPDF) | INFERRED |
| Composer | **ไม่พบ `composer.json`** | CONFIRMED |
| Web server | ไม่ทราบ (Apache + mod_php?) — `map_upload_layer.sh` hint | UNK-007 |

### Bundled libraries (`class/`)

| Lib | Version/อายุ | ความเสี่ยง |
|---|---|---|
| **PHPExcel** | ~1.7 (2013) | EOL 2017 → แทนด้วย PhpSpreadsheet |
| **TCPDF** | 5.x/6.x (เก่า) | EOL branch; ต้องอัปเป็น 6.6+ |
| **pChart / pChart2** | 2.x | เก่า, ไม่ maintain |
| **PHPJasperXML** | 2018 modified | custom patch, hard to upgrade |
| **NuSOAP** (`nusoap.php`) | 0.9.x (2008) | EOL, SOAP 1.1 เท่านั้น |
| jQuery / Bootstrap | 1.x / **3.1.1** | Bootstrap 3.1.1 มี XSS advisory หลายรายการ |
| jsDatePick, DataTables | เก่า | — |

## 3. Runtime assumptions ที่ต้องยืนยัน

| # | Assumption | สถานะ |
|---|---|---|
| 1 | Container รองรับ Servlet 2.3 + `com.sun.net.ssl.*` (internal API) | INFERRED — `WoUtil` import `com.sun.net.ssl.TrustManagerFactory` → ผูกกับ JDK รุ่นเก่า/เฉพาะ |
| 2 | PHP ต้องมี `pdo_oci` | INFERRED |
| 3 | Java ต้องเข้าถึง HLR ด้วย **Telnet (raw socket)** — ต้องมี network path ไป 10.99.x/10.100.x | CONFIRMED จาก code |
| 4 | PHP ต้องเขียนไฟล์ลง `attached/` (permission) | CONFIRMED |

> **ความเสี่ยงเชิงสถาปัตยกรรม:** `com.sun.net.ssl.*` ถูก **ถอดออกตั้งแต่ JDK 6** → การอัปเกรด JDK ตรง ๆ จะทำให้ `WoUtil` compile ไม่ผ่าน (ต้องแก้ dependency ก่อน) — เป็นเหตุผลหนึ่งที่ระบบค้างที่ Java เก่า
