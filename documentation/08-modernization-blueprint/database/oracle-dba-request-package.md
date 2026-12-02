# Oracle DBA Request Package

> วัตถุประสงค์: ขอ **ข้อมูล + สภาพแวดล้อมทดสอบที่ไม่ใช่ production** เพื่อพิสูจน์ Oracle compatibility
> **สถานะ: ยังไม่ได้รับ / ยังไม่ยืนยัน** — ห้ามถือว่ามี sandbox พร้อมใช้ (ADR-004 P-7)
> **ห้าม** เชื่อมต่อ production, ห้ามรัน migration กับ legacy schema

---

## 1. ข้อมูลที่มีอยู่แล้ว (VERIFIED จาก dump)

| รายการ | ค่า | แหล่ง |
|---|---|---|
| Source DB | **Oracle Database 12c Enterprise Edition Release 12.2.0.1.0 (64-bit)** | header ของ `legacy/sql/ATLANTA_OPERATOR.sql` |
| Schema | `CAT_RTC_OM` | header + DDL |
| ตาราง | 29 ตาราง (ใน dump) | `06-database/01-table-inventory.md` |
| PK | พบ 5 ตาราง (CUSTOMER, CREDIT_HISTORY, REFERENCE_TYPE, SEQ, SERVICE_TYPE) — ชื่อระบบ `SYS_C…` | dump |
| Index | 44 คำสั่ง `CREATE INDEX` / PK | dump |
| FK | ไม่พบใน dump | dump |
| Sequence | ไม่พบ object; ใช้ตาราง `SEQ` + procedure `GET_NEW_SEQ_VAL_P` | dump + `getsequence.php` |
| Trigger / View / Procedure | **ไม่พบใน dump** | dump (แต่ dump อาจไม่ครบ — UNK-016) |
| NLS | UTF-8 dump (65001); ค่า server NLS **ไม่ทราบ** | header (เฉพาะไฟล์) |

> ⚠️ dump นี้เป็น **structure dump บางส่วน** — สิ่งที่ไม่มีในไฟล์ **ไม่ได้แปลว่าไม่มีใน DB จริง**

---

## 2. สิ่งที่ขอจาก DBA (คำขออย่างเป็นทางการ)

### 2.1 สภาพแวดล้อมทดสอบ (Non-Production)

| # | รายการ | เหตุผล |
|---|---|---|
| ENV-1 | Oracle instance สำหรับทดสอบ (**ไม่ใช่ production**) เวอร์ชันเดียวกับ production | compatibility suite ต้องวัดบนของจริง |
| ENV-2 | Edition ที่ตรง/ใกล้ production (EE หรือ SE2) | feature ต่างกัน (partitioning, AWR) |
| ENV-3 | Patch level (RU/PSU) ปัจจุบัน | พฤติกรรม optimizer ต่างตาม patch |
| ENV-4 | Schema ใหม่แยก เช่น `WOM_NEW` (owner ของ object ใหม่) | แยกจาก legacy โดยสิ้นเชิง |
| ENV-5 | สิทธิ์ใน schema ใหม่: `CREATE TABLE`, `CREATE SEQUENCE`, `CREATE INDEX`, `CREATE TRIGGER`, `CREATE PROCEDURE` | object ใหม่ (หลัง approval) |
| ENV-6 | สิทธิ์อ่าน legacy: `SELECT` บนตารางที่ระบุ (รายการอนุมัติ) | read-only |
| ENV-7 | **ห้าม** `INSERT/UPDATE/DELETE/ALTER/DROP` บน schema `CAT_RTC_OM` เว้นแต่มี approval เป็นราย object | ป้องกัน legacy เสียหาย |
| ENV-8 | `EXPLAIN PLAN` / `DBMS_XPLAN` สำหรับ user ทดสอบ | วัด plan |
| ENV-9 | ที่สำหรับ `TOAD_PLAN_TABLE` แยก (ไม่ใช้ของ legacy) |  éviter เขียนทับ |
| ENV-10 | Backup/restore หรือ snapshot ของ sandbox (reset ได้) | test ที่รันซ้ำได้ |

### 2.2 ข้อมูล & schema ตัวอย่าง

| # | รายการ | หมายเหตุ |
|---|---|---|
| DATA-1 | **DDL ครบ** ของ schema `CAT_RTC_OM` (`DBMS_METADATA.GET_DDL`) | ยืนยัน object ที่ dump ไม่มี (trigger/view/procedure/sequence) |
| DATA-2 | รายการ **object ทั้งหมด** (`USER_OBJECTS`) + row count โดยประมาณ | ปิด UNK-016 |
| DATA-3 | รายการ **constraint/index ทั้งหมด** (`USER_CONSTRAINTS`, `USER_IND_COLUMNS`) | ตรวจ FK/unique ที่ dump ไม่แสดง |
| DATA-4 | **Synthetic data** ที่ generate จาก DDL (ไม่ใช้ข้อมูลจริง) | POC/UAT |
| DATA-5 | (ถ้าจำเป็น) ชุดข้อมูลจริงที่ **mask แล้ว** + การอนุมัติเป็นลายลักษณ์อักษร | เฉพาะเมื่อ synthetic ไม่พอ — ต้องมี PDPA approval |
| DATA-6 | ขนาดข้อมูลจริงต่อตาราง (row count + segment size) | capacity/plan |
| DATA-7 | Top SQL / AWR snapshot (ถ้าให้ได้) | baseline performance |

### 2.3 การตั้งค่า (Configuration)

| # | รายการ | ทำไม |
|---|---|---|
| CFG-1 | `NLS_CHARACTERSET`, `NLS_NCHAR_CHARACTERSET` | ภาษาไทย/unicode |
| CFG-2 | `NLS_LENGTH_SEMANTICS` (BYTE vs CHAR) | **ตัดข้อความไทย** |
| CFG-3 | `NLS_COMP`, `NLS_SORT` | การเปรียบเทียบ string |
| CFG-4 | `optimizer_mode`, `optimizer_features_enable` | plan |
| CFG-5 | `open_cursors`, `sessions`, `processes` | pool sizing |
| CFG-6 | Timezone ของ DB (`DBTIMEZONE`) และ session | DATE/TIMESTAMP semantics |
| CFG-7 | Network: host/port/**service name** (ไม่ใช่ SID ถ้าใช้ service), TLS ที่ต้องใช้ | connectivity |
| CFG-8 | Firewall rule จาก K8s (production) และจาก dev (sandbox) | E-3 isolation |

### 2.4 JDBC / Driver

| # | คำถาม | สถานะ |
|---|---|---|
| JDBC-1 | Oracle JDBC driver version ที่องค์กรอนุมัติ | **UNKNOWN** |
| JDBC-2 | driver 23.x (`ojdbc17`) ใช้งานกับ server **12.2** ได้หรือไม่ (ตาม policy ของ Oracle/องค์กร) | **UNKNOWN — ต้องยืนยัน** |
| JDBC-3 | ต้องใช้ `ojdbc8` (JDK8/11) หรือ `ojdbc11`/`ojdbc17` | ขึ้นกับ JDBC-1/2 + Java version (ADR-003) |
| JDBC-4 | Wallet/TLS requirement | UNKNOWN |
| JDBC-5 | Connection limit ต่อ user/schema | ต้องใช้คำนวณ pool |

> ⚠️ หลักฐานที่ตรวจแล้ว: `ojdbc17.jar` (23.x) certified กับ JDK 17/19/21/25 — **แต่การรองรับ server 12.2 ต้องยืนยันกับ Oracle/DBA** อย่าสรุปเอง

---

## 3. คำถามที่ต้องได้คำตอบ (DBA-Q)

| ID | คำถาม | บล็อก |
|---|---|---|
| DBA-Q-01 | Production Oracle version/edition/patch จริงคืออะไร (ยืนยัน 12.2.0.1?) | ADR-013, driver |
| DBA-Q-02 | มี sandbox ที่ version เดียวกันหรือไม่ ถ้าไม่มี จะจัดให้ได้เมื่อไร | Phase 1 spike, Phase 4 |
| DBA-Q-03 | object ที่ไม่มีใน dump (trigger/view/procedure/sequence/job) มีอะไรบ้าง | UNK-016/018 |
| DBA-Q-04 | procedure `GET_NEW_SEQ_VAL_P` มีจริงหรือไม่ signature อะไร | `getsequence.php` compatibility |
| DBA-Q-05 | ตาราง `SEQ` ถูกใช้โดยระบบใดบ้าง (concurrency) | id generation |
| DBA-Q-06 | NLS settings จริง | ภาษาไทย, index |
| DBA-Q-07 | ใครถือสิทธิ์เขียน `CUSTOMER` ปัจจุบัน (user/schema ใด) | ownership (CLR-032) |
| DBA-Q-08 | มี DB job/scheduler ที่แตะตาราง credit หรือไม่ | coexistence |
| DBA-Q-09 | นโยบาย index ใหม่บนตาราง legacy (ต้อง downtime?) | index strategy |
| DBA-Q-10 | ขนาดข้อมูลและ growth rate | capacity |
| DBA-Q-11 | Backup/RMAN policy + RTO/RPO | CLR-017 |
| DBA-Q-12 | การอนุมัติ DDL ใน production: ใคร signed-off, นานแค่ไหน | approval process |

---

## 4. ข้อห้ามที่ผูกมากับคำขอนี้

| ❌ | เหตุผล |
|---|---|
| ขอ production credential | ห้ามตามข้อกำหนดงาน |
| ขอสิทธิ์ `DBA` role | เกินจำเป็น |
| รัน DDL บน `CAT_RTC_OM` เพื่อทดลอง | ผิดนโยบาย |
| คัดลอกข้อมูลลูกค้าจริงออกมาโดยไม่ mask | PDPA |
| ใช้ `TOAD_PLAN_TABLE` ของ legacy | รบกวนระบบเดิม |

---

## 5. สิ่งที่เราจะส่งให้ DBA (เพื่อขออนุมัติ)

| # | เอกสาร |
|---|---|
| 1 | DDL ของ object ใหม่ (หลัง design review) — `oracle-schema-change-approval-process.md` |
| 2 | เหตุผลทางธุรกิจ + ผลกระทบ + rollback |
| 3 | ผลทดสอบบน sandbox (plan ก่อน/หลัง) |
| 4 | ประมาณการขนาด/โต |
| 5 | ช่วงเวลาและ downtime ที่ต้องการ |

---

## 6. สถานะปัจจุบัน

```
Oracle sandbox:        NOT AVAILABLE (ไม่มีการยืนยัน)
Oracle version:        12.2.0.1 (จาก dump header — ต้องยืนยันกับ production)
JDBC driver:           UNKNOWN
NLS:                   UNKNOWN
Privileges:            ยังไม่ขอ / ยังไม่อนุมัติ
Compatibility suite:   BLOCKED (ต้องมี ENV-1 ก่อน)
Writer audit:          NOT REQUESTED (เพิ่มใน Phase 3 — ดู §7)
Backup/restore policy: UNKNOWN (เพิ่มใน Phase 3 — ดู §7.5)
```

> จนกว่าจะได้ ENV-1: ทุกข้อใน `oracle-compatibility-test-plan.md` มีสถานะ **BLOCKED** และห้ามอ้างความเข้ากันได้กับ Oracle

---

## 7. Phase 3 additions (คำขอใหม่จากผลการวิเคราะห์ source)

> คำขอในหัวข้อนี้ **ใหม่** หลังตรวจ source จริงใน Phase 3 — ไม่ได้อยู่ในชุดเดิม
> ทุกข้อเป็น **การขอข้อมูล/การยืนยัน** ไม่ใช่การขอแก้ database

### 7.1 Writer / Object verification (ความสำคัญสูงสุด)

| # | ขออะไร | ทำไม (หลักฐาน) | ผู้อนุมัติ | Phase | ถ้าไม่ได้ |
|---|---|---|---|---|---|
| 7.1.1 | `DBA_TAB_PRIVS` + `DBA_COL_PRIVS` ของ schema `CAT_RTC_OM` (ใครมีสิทธิ์อะไร) | source ยืนยันว่า legacy เขียน `CUSTOMER` จาก 2 UI + `SUB_CREDIT_LIMIT` จาก Java → ต้องรู้ว่ามี account ใดอีก | DBA + Security | Phase 3 (ตอนนี้) | ตัดสิน ownership ไม่ได้ (CLR-056) |
| 7.1.2 | `DBA_TRIGGERS`, `DBA_SOURCE`, `DBA_DEPENDENCIES` ที่อ้างตาราง credit/event | อาจมี trigger เขียนตารางโดยไม่ผ่าน application (hidden writer) | DBA | Phase 3 | อาจมี dual writer ที่มองไม่เห็น |
| 7.1.3 | `DBA_SCHEDULER_JOBS` + job log ที่แตะ `NORMALISED_EVENT`, `CUSTOMER`, `SUB_CREDIT_LIMIT` | legacy มี `maintain_partition.php` (DDL) และอาจมี DB job | DBA | Phase 3 | partition/cleanup ชนกับระบบใหม่ |
| 7.1.4 | `SCG` และ `PCF` เป็น TABLE หรือ SYNONYM/VIEW (ระบุ object type + owner) | `WoUtil.java` ทำ `DELETE FROM SCG` 121 ครั้ง / `PCF` 62 ครั้ง โดยไม่มี DDL ใน dump | DBA | Phase 3 | อาจ DELETE ผิด object (CLR-048) |
| 7.1.5 | object type + row count (โดยประมาณ) ของ `NORMALISED_EVENT_1479`, `_1481`, `_1481_2`, `NORMALISED_EVENT_TEMP`, `BULK_LOAD*` | ไม่พบ DML ใน source → อาจเป็น archive/partition ที่ยังใช้ | DBA | Phase 3 | ownership/migration ผิด (CLR-039) |
| 7.1.6 | ระบุว่า `MY_NEXTVAL` และ `GET_NEW_SEQ_VAL_P` เป็น procedure/function อะไร (signature, owner) | Java เรียก `{? = call MY_NEXTVAL(?)}`; PHP เรียก `GET_NEW_SEQ_VAL_P ?,?` | DBA | Phase 3 | สร้างระบบใหม่ที่ gen id ไม่ตรง (UNK-016) |
| 7.1.7 | Row count ของ `NORMALISED_EVENT` ที่ `EVENT_CLASS_CODE = -1` (ค้างประมวลผล) | legacy ไม่มี reaper → event อาจค้างสะสม | DBA + Ops | Phase 3 | migrate แล้วพา poison ไปทั้งชุด (CLR-055) |

### 7.2 Credit data sample (sanitized)

| # | ขออะไร | ทำไม | ข้อจำกัด |
|---|---|---|---|
| 7.2.1 | ตัวอย่าง 10–20 แถวที่ join `CUSTOMER` และ `SUB_CREDIT_LIMIT` ด้วย MSISDN โดย **mask** เลขหมาย/ชื่อ | พิสูจน์ว่า 2 ตาราง sync กันหรือไม่ (H-5) | ต้อง mask 100%, ห้าม export ออกนอกสภาพแวดล้อมที่อนุมัติ |
| 7.2.2 | จำนวนแถว `CUSTOMER` ที่มี `AUTO_CREDIT_LIMIT` ไม่เท่ากับ `SUB_CREDIT_LIMIT.AMOUNT` (aggregate count เท่านั้น) | วัดขนาดปัญหาโดยไม่ต้องเห็นข้อมูล | aggregate only |
| 7.2.3 | Distinct values ของ `CUSTOMER.CREDIT_LIMIT_TYPE` (NUMBER) และ `SUB_CREDIT_LIMIT.CREDIT_LIMIT_TYPE` (VARCHAR2) | ยืนยัน mapping 2 ชนิดข้อมูล (CLR-003) | distinct only |
| 7.2.4 | ตัวอย่าง 5 แถว `CREDIT_HISTORY` + `CREDIT_SEARCH` (mask) | ยืนยันว่าเป็น "กฎ" หรือ "ประวัติ" (H-3/H-4) | mask |

> ❗ **ห้าม:** ขอ full export, ขอ credential, หรือคัดลอกข้อมูลออกนอก environment ที่ DBA อนุมัติ

### 7.3 NLS / Character set / Driver (ย้ำ + ขยาย)

| # | ขออะไร | ทำไม |
|---|---|---|
| 7.3.1 | `NLS_DATABASE_PARAMETERS` (โดยเฉพาะ `NLS_CHARACTERSET`, `NLS_LANGUAGE`, `NLS_DATE_FORMAT`, `NLS_SORT`) | `maintain_partition.php` อ่าน `NLS_DATABASE_PARAMETERS`; ภาษาไทย + DATE semantics |
| 7.3.2 | Oracle JDBC driver ที่องค์กรอนุมัติ (เวอร์ชัน + ที่มา + license) | ADR-003 ยังไม่ finalize; ต้องรู้ว่า ojdbc รุ่นใดรองรับ |
| 7.3.3 | ข้อจำกัดการใช้ `DATE` (ไม่มีเวลา) กับ timezone ของระบบ | `CREDIT_START_DATE`/`LAST_MODIFIED` เป็น DATE |
| 7.3.4 | Partitioning ของ `NORMALISED_EVENT` (range/list? interval?) + retention ที่ตกลง | `maintain_partition.php` DROP PARTITION — ต้องรู้ policy จริง |

### 7.4 Connection / Network

| # | ขออะไร | ทำไม |
|---|---|---|
| 7.4.1 | Connection pool ที่ production ใช้จริง (min/max) และ session limit ต่อ schema | config ใน repo เป็น dev (`MinPool=4`,`MaxPool=32`) |
| 7.4.2 | Network path ที่อนุญาตให้เชื่อม (VIP/host/port) + ข้อกำหนด firewall สำหรับ pod ใหม่ | `DB.properties` ชี้ dev host — production ต้องยืนยัน |
| 7.4.3 | Service account แยกสำหรับระบบใหม่ (least privilege) ทำได้หรือไม่ + กระบวนการขอ | ADR-020 ต้องบังคับ ownership ด้วย privilege |
| 7.4.4 | Resource limit / consumer group สำหรับระบบใหม่ (ถ้ามี) | ป้องกัน query ใหม่กระทบ legacy |

### 7.5 Backup / Restore / DR

| # | ขออะไร | ทำไม |
|---|---|---|
| 7.5.1 | RMAN policy (full/incremental), retention, ที่เก็บ | ADR-019 ต้องรู้ว่า DR ทำได้แค่ไหน |
| 7.5.2 | ผล restore test ครั้งล่าสุด + วันที่ | พิสูจน์ว่า backup ใช้ได้จริง |
| 7.5.3 | มี standby (Data Guard/RAC) หรือไม่ + สถานะ | DB เป็น SPOF ที่ใหญ่ที่สุด |
| 7.5.4 | RTO/RPO ที่ DBA ทำได้จริง (ข้อเสนอ) | ใช้ประกอบการตัดสินของธุรกิจ (CLR-017) |
| 7.5.5 | ข้อจำกัดการ restore ตารางเดี่ยว (point-in-time per table) | จำเป็นสำหรับ rollback ระดับ module |

### 7.6 คำถามใหม่ (DBA-Q-13…DBA-Q-22)

| ID | คำถาม | บล็อก |
|---|---|---|
| DBA-Q-13 | `SCG`/`PCF` เป็น table หรือ synonym และ owner คือใคร | writer inventory (CLR-048) |
| DBA-Q-14 | มี trigger ใดเขียน `CUSTOMER`, `SUB_CREDIT_LIMIT`, `NORMALISED_EVENT` หรือไม่ | hidden writer (CLR-056) |
| DBA-Q-15 | มี `DBMS_SCHEDULER` job ที่ DROP PARTITION หรือ purge event หรือไม่ | retention/coexistence |
| DBA-Q-16 | `MY_NEXTVAL` / `GET_NEW_SEQ_VAL_P` signature + concurrency behavior | id generation |
| DBA-Q-17 | จำนวน event ค้าง `EVENT_CLASS_CODE=-1` และอายุมากสุด | migration risk (CLR-055) |
| DBA-Q-18 | `CUSTOMER` และ `SUB_CREDIT_LIMIT` มีข้อมูลไม่ตรงกันกี่แถว (aggregate) | credit lineage (CLR-040) |
| DBA-Q-19 | Service account สำหรับระบบใหม่แยกได้หรือไม่ และใช้ least privilege ได้แค่ไหน | ADR-020 |
| DBA-Q-20 | Partitioning strategy + retention ของ `NORMALISED_EVENT` ที่ใช้จริง | event design |
| DBA-Q-21 | ผล restore test ล่าสุด + RTO/RPO ที่ทำได้ | ADR-019 |
| DBA-Q-22 | มี schema อื่น/DB link ที่อ่าน `CAT_RTC_OM` หรือไม่ | ยืนยัน C2 |

### 7.7 สิ่งที่ **ไม่** ขอ (โดยเจตนา)

| ❌ | เหตุผล |
|---|---|
| Production credential | ข้อห้ามของโครงการ |
| สิทธิ์แก้ DDL บน production | ยังไม่อยู่ใน Phase นี้ |
| Full data export | PDPA + ไม่จำเป็น |
| การเปลี่ยน partition policy ตอนนี้ | ต้องรอ retention decision (CLR-019) |
