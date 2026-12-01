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
```

> จนกว่าจะได้ ENV-1: ทุกข้อใน `oracle-compatibility-test-plan.md` มีสถานะ **BLOCKED** และห้ามอ้างความเข้ากันได้กับ Oracle
