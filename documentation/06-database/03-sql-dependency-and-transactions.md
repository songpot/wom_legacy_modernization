# 06.3 — SQL Dependency Map & Transaction Analysis

## 1. SQL Access Points

| Layer | กลไก | ไฟล์ |
|---|---|---|
| Java | JDBC `PreparedStatement` (ส่วนใหญ่) | `InsertEvent`, `FlowUtil`, `WoUtil`, `HSS9860` |
| Java | `Statement` (บางจุด) | `InsertEvent:122`, `ConnectionPool` validation |
| PHP | PDO `prepare()/execute()` | `util.php::ConnectDb()` และ endpoints |
| PHP | **string-concatenated SQL** | `getdata/execData/showDropdown`, 17 ไฟล์ (SEC-004) |
| PHP | **meta-SQL (client-defined)** | `getdata.php`, `execData.php` (SEC-001) |

## 2. SQL Dependency Map (module → table)

| Module | Tables |
|---|---|
| M-01 Event Ingestion | `NORMALISED_EVENT`, `_TEMP`, `_1479`, `_1481`, `_1481_2` |
| M-02 Flow Engine | (ผ่าน InsertEvent/WoUtil) + `SUBSCRIBER`* |
| M-03 Provisioning | `HLR_VALIDITY`, `SUB_CREDIT_LIMIT` (INFERRED) |
| M-04 CBS/OCS/SCG | `NORMALISED_EVENT` (อ่าน/อัปเดตสถานะ) |
| M-05 Notification | `NORMALISED_EVENT` |
| M-07 Auth | `ATLANTA_OPERATOR`, `ATLANTA_PROFILE`, `PROFILE_MENU`, `MENU` |
| M-08 Credit | `CUSTOMER`, `CREDIT_SEARCH`, `CREDIT_HISTORY`, `SUB_CREDIT_LIMIT`, `CUSTOMER_NODE_TYPE`, `SERVICE_TYPE`, `PRODUCT_HISTORY` |
| M-09 Reference | `REFERENCE_CODE`, `REFERENCE_TYPE`, `EMP`, `PRODUCT_HISTORY`, `CUSTOMER` |
| M-10 Payment | `PAYMENT`, `PAYMENT_BATCH`, `PAYMENT_TYPE` |
| M-11 Monitoring | `NORMALISED_EVENT`, **view `normalised_event_v`** |
| M-12 Bulk/Map | `BULK_LOAD`, `BULK_LOAD_COLUMN`, `BULK_LOAD_FILE` |
| M-13 Attachment | `ATTACH_HISTORY`, `REFERENCE_*` |
| M-14 SQL Bridge | **ทุกตาราง (ไม่จำกัด)** |

\* `SUBSCRIBER` ถูกอ้างใน `WoUtil` (96 hit) แต่ **ไม่มีใน dump** → คาดว่าเป็นตารางของ schema อื่น (CBS/OCS) หรือ schema ที่ไม่ถูก dump → **UNKNOWN (UNK-019)**

## 3. Cross-schema / cross-system dependency

```mermaid
flowchart LR
    A[cat_rtc_om (PHP)] -->|PDO oci| S[(CAT_RTC_OM)]
    J[cat_wom (Java)] -->|JDBC thin| S
    J -->|"SELECT ... SUBSCRIBER (96 refs)"| X[("Schema อื่น?<br/>UNKNOWN")]
    J -->|SOAP| CBS[Huawei CBS]
    J -->|Telnet| HLR[HLR/HSS/UDM]
    P[PHP ws clients] -->|SOAP| EXT[PCF/IMS/SimOTA/MSISDN]
```

## 4. Transaction Analysis

### 4.1 Java — **ไม่มี declarative transaction** (CONFIRMED)

| หลักฐาน | ความหมาย |
|---|---|
| ไม่พบ Spring/JTA (`@Transactional`, `UserTransaction`) | ไม่มี transaction manager |
| `PoolConnection.setAutoCommit(false)` reset เป็น `true` เมื่อ `close()` | ทุก connection กลับเป็น autocommit |
| ไม่พบ `connection.commit()` ใน flow หลัก | ทุก statement commit ทันที |
| `ConnectionPool.getConnection()` คืน connection จาก `Math.random()` | connection ใดก็ได้ ไม่มี isolation ต่อ request |

**ผลกระทบ:** multi-step operations (เช่น สร้าง subscriber → ผูก offering → ปรับ balance) **ไม่ atomic**
→ ถ้าขั้นกลางล้ม จะเหลือข้อมูลครึ่ง ๆ (สอดคล้องกับ BL-04 HLR sequencing)

### 4.2 PHP — autocommit ทั้งหมด

- `PDO` ไม่มีการเรียก `beginTransaction()` ในโค้ดที่อ่าน (CONFIRMED จากการค้น)
- การอัปเดตหลายตาราง (เช่น credit → history) ทำแบบหลาย request แยก → ไม่ atomic

### 4.3 Concurrency

| ประเด็น | สถานะ |
|---|---|
| การหยิบงานจาก `NORMALISED_EVENT` | ไม่พบ `FOR UPDATE` / `SKIP LOCKED` → **เสี่ยง double processing** (UNK-013) |
| `SEQ` increment | read-modify-write แบบไม่ atomic → เลขซ้ำได้ |
| Workforce | `static synchronized` ภายใน JVM เดียว — **ไม่ครอบคลุม multi-node** |

## 5. ข้อเสนอเชิงออกแบบ (สำหรับระบบใหม่ — ยังไม่ implement)

> ⚠️ ฉบับปรับปรุงตาม Phase 2 baseline: native SQL ใน business logic **ไม่ได้รับอนุญาต** — ต้องผ่าน repository adapter เท่านั้น (ADR-011) และ audit ต้องแยก 5 ชั้น (ADR-006) ไม่ใช่เพิ่มคอลัมน์ `MODIFIED_BY` อย่างเดียว

1. **Outbox/Queue**: ใช้ transactional outbox (ตารางใหม่ `ORD_OUTBOX`) + `FOR UPDATE SKIP LOCKED` (fallback `NOWAIT`) หรือ message broker (ADR-005 ยัง OPEN)
2. **Idempotency key** ต่อ event: `(NORMALISED_EVENT_TYPE_ID, EXTERNAL_FILE_RECORD_NR, A_PARTY_ID)`
3. **Transaction boundary** ต่อ use case + **compensation** สำหรับ HLR (saga) — Telnet ไม่ transactional
4. **Oracle SEQUENCE** จริงแทน `SEQ` table (หรือ identity column) — สำหรับ object ใหม่เท่านั้น
5. **Audit**: ใช้ business audit (L1) ที่มี actor/before/after (ADR-006) — **ห้ามแก้ตาราง legacy เพื่อเพิ่มคอลัมน์** โดยไม่อนุมัติ
6. **Portability**: query ทั้งหมดต้องอยู่ใน repository adapter และผ่าน SQL compatibility lint (ADR-004/011)
