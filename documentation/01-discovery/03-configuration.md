# 01.3 — Configuration Analysis

> 🔒 **ค่าของ secret ทั้งหมดถูก withhold** — เอกสารระบุเฉพาะ ตำแหน่ง/ชื่อ key/ประเภทความเสี่ยง

## 1. Configuration model (CONFIRMED)

ทั้งสองแอปใช้ **flat properties / hardcoded constants** ไม่มี config server, ไม่มี secret manager, ไม่มี environment variable

### 1.1 Java (`java/cat_wom/*.properties` — วางที่ web root)

| ไฟล์ | Key สำคัญ | ใช้โดย |
|---|---|---|
| `DB.properties` | `Driver`, `DataSource` (JDBC URL), `User`, `Password`, `MinPool`, `MaxPool`, `MaxIdleTime`, `CleaningInterval`, `MaxUseTime`, `MaxQueryTimeout`, `ValidationQuery` | `ConnectionPool.setApplication()` |
| `WOM.properties` | `NoOfWorker`, `ConnectionTimeOut`, `SleepTime`, `AsynchronousResponseURL`, `iSAgNotifyURL`, `CrmNotifyURL`, `WO-RTC*NotifyURL` (5 ตัว), `SmsURL` | `AsynchronousFlow`, `NotifyFlow`, `NotifyUtil` |
| `HLR.properties` | `server`, `port`, `user`, `password`, `udm_server`, `udm_port`, `udm_user`, `udm_password`, `timeout`, `retry`, `ConnectionTimeOut`, `env` | `HSS9860.LoadProperties()` |
| `OCS.properties` | OCS endpoint/credential | `WoUtil` (ocs branch) |
| `SCG.properties` | SCG endpoint/credential | `WoUtil` (scg branch) |
| `PROV.properties` | Provisioning endpoint | `WoUtil` (prov branch) |

### 1.2 Environment switching — **ทำด้วยไฟล์ ไม่ใช่ profile**

รูปแบบ: ไฟล์ variant ต่อ environment แล้ว **copy ทับ** ไฟล์หลักด้วย script:

```bash
# hlr_switch.sh (CONFIRMED)
1 = DEV BRK  → cp HLR.dev.BRK.properties  HLR.properties
2 = DEV NTB  → cp HLR.dev.NTB.properties  HLR.properties
3 = PRD BRK  → cp HLR.server.BRK.properties HLR.properties
4 = PRD NTB  → cp HLR.server.NTB.properties HLR.properties
```
`scg_switch.sh` มี 8 ตัวเลือก (DEV/PRD × BRK/NTB × with/noSCG)

> 🚨 **Manual switch = human error risk สูง**: การรัน script ผิดข้ออาจชี้ dev ไปที่ PRD หรือกลับกัน
> (`scg_switch.sh` มี **bug จริง**: `[5]*` ถูกใช้ 2 ครั้ง → ตัวเลือก 6 ใช้งานไม่ได้, CONFIRMED)

### 1.3 PHP (`php/cat_rtc_om/util.php::ConnectDb()`)

- **Environment ถูกเลือกจาก IP ของ server** (hardcoded whitelist): ถ้า `SERVER_ADDR` อยู่ในชุด IP dev → `dev`; ไม่งั้น → `prd`
- DSN/credential ถูก **hardcode ในไฟล์** ทั้ง dev และ prd
- `putenv("NLS_LANG=AMERICAN_AMERICA.UTF8")` + `charset=UTF8`
- มี dead branch สำหรับ `sqlserver`/`mysql` (โค้ดค้าง)

## 2. Secrets inventory (ตำแหน่งเท่านั้น — ห้ามนำค่าไปใช้)

| ID | ตำแหน่ง | ประเภท | สถานะปัจจุบัน |
|---|---|---|---|
| CFG-S1 | `java/cat_wom/DB.properties` | DB username/password | **อยู่ใน web root** (SEC-006) |
| CFG-S2 | `java/cat_wom/HLR*.properties` (8 ไฟล์) | Telnet user/password + HLR/UDM IP | web root (SEC-007) |
| CFG-S3 | `java/cat_wom/OCS/SCG/PROV*.properties` (14 ไฟล์) | External system credentials | web root |
| CFG-S4 | `php/cat_rtc_om/util.php` | Oracle user/password (dev + prd) | hardcode ใน source |
| CFG-S5 | `WEB-INF/server-config.wsdd` | Axis `adminPassword` (ค่า default ที่ทราบกัน) | SEC-008 |
| CFG-S6 | `WEB-INF/users.lst` | Axis users แบบ **plaintext** | SEC-008 |
| CFG-S7 | `*.properties.bk20230405`, `*.2022-11-07.properties` etc. | secret ชุดเก่าที่ค้างอยู่ | SEC-022 |

## 3. ข้อค้นพบเชิงโครงสร้าง

| ID | Finding | ระดับ |
|---|---|---|
| CFG-01 | Config อยู่ใน document root → ถ้า web server serve static file จะดาวน์โหลดได้ | **Critical ถ้า confirm** |
| CFG-02 | ไม่มี schema/validation ของ config — parse ด้วย `Long.parseLong` ตรง ๆ → boot fail ถ้าค่าเพี้ยน | Medium |
| CFG-03 | `MaxQueryTimeout` ถูกอ่านแต่ **comment การใช้งานไว้** ใน `ConnectionPool` | Low |
| CFG-04 | PHP เลือก env จาก IP → ถ้าIP เปลี่ยน/ย้าย DC จะสลับ env ผิดโดยไม่รู้ตัว | High |
| CFG-05 | ตัวแปร `env` ใน HLR.properties ซ้ำกับ logic ตรวจ IP | Medium |

**UNKNOWN:** ไม่ทราบว่าปัจจุบัน web server (Tomcat/Apache?) ตั้ง `blockAccess` ไฟล์ `.properties` หรือไม่ → **ต้องขอ config จาก ops** (UNK-006)
