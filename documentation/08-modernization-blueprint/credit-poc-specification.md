# Credit POC Specification (Full CRUD, Isolated POC Database)

| | |
|---|---|
| **สถานะ** | SPECIFICATION — ยังไม่ implement · POC scope เท่านั้น |
| **Database** | POC DB (PostgreSQL candidate) — **ไม่เชื่อมต่อ Legacy Oracle** |
| **Data** | synthetic/generated 100% |
| **ห้าม** | สร้าง production migration · แก้ `CUSTOMER` ใน Oracle · อนุมาน business rule เอง |

---

## 1. สิ่งที่ยืนยันได้จาก source (VERIFIED)

### 1.1 ตารางที่เกี่ยวกับ credit ใน dump (`legacy/sql/ATLANTA_OPERATOR.sql`, Oracle **12.2.0.1**)

**`CUSTOMER`** — PK `SYS_C00213628 (ID)`; 16 คอลัมน์:

| Column | Type | หมายเหตุ |
|---|---|---|
| `ID` | NUMBER(11,0) NOT NULL | PK |
| `ACCOUNT_NAME` | VARCHAR2(100) NOT NULL | |
| `CUSTOMER_NAME` | VARCHAR2(255) NOT NULL | |
| `CUSTOMER_NODE_TYPE_ID` | NUMBER(11) | |
| `CURENT_BILL_AMOUNT` | NUMBER(17,2) | **สะกดผิดใน legacy** (CURENT) — ต้องคงชื่อเดิมถ้าอ่านจาก Oracle |
| `BILLED_DATE` | DATE | |
| `AUTO_CREDIT_LIMIT` | NUMBER(17,2) | credit |
| `FIX_CREDIT_LIMIT` | NUMBER(17,2) | credit |
| `TEMP_CREDIT_LIMIT` | NUMBER(17,2) | credit |
| `CREDIT_LIMIT_TYPE` | NUMBER(11) | type เป็น **ตัวเลข** |
| `CREDIT_START_DATE` | DATE | |
| `CREDIT_END_DATE` | DATE | |
| `SERVICE_NAME` | VARCHAR2(255) | |
| `PRODUCT_ID` | NUMBER(11) | |
| `SERVICE_TYPE_ID` | NUMBER(11) | |
| `LAST_MODIFIED` | DATE | **ไม่มีผู้แก้** (ไม่มี `MODIFIED_BY`) |

**`SUB_CREDIT_LIMIT`** — ไม่มี PK ใน dump; 3 คอลัมน์:
`PRIMARY_IDENTITY VARCHAR2(50) NOT NULL`, `CREDIT_LIMIT_TYPE VARCHAR2(50) NOT NULL` (**ที่นี่เป็น string**), `AMOUNT NUMBER(18,2)`

**`CREDIT_SEARCH`** — `SEQ`, `CUSTOMER_TYPE_ID`, `PRODUCT_ID`, `SERVICE_TYPE_ID` (ทั้งหมด nullable) — ดูเหมือน criteria ที่ผู้ใช้บันทึกไว้

**`CREDIT_HISTORY`** — PK `SYS_C00213607 (CREDIT_ID)`:
`CREDIT_ID`, `CUSTOMER_TYPE_ID`, `PRODUCT_ID`, `SERVICE_TYPE_ID`, `BILLED_AMOUNT NUMBER(17,2)`, `CREDIT_LIMIT NUMBER(17,2)`, `EFFECTIVE_START_DATE`, `EFFECTIVE_END_DATE`, `CREDIT_UNIT_TYPE_ID`

### 1.2 ข้อสรุปเชิงสถาปัตยกรรมจากหลักฐาน

| ข้อ | หลักฐาน | ผล |
|---|---|---|
| ข้อมูล credit **กระจาย 2 ที่** | `CUSTOMER.AUTO/FIX/TEMP_CREDIT_LIMIT` + `SUB_CREDIT_LIMIT.AMOUNT` | ต้องตัดสินว่าแหล่งความจริงคือที่ใด (CLR-032/033) |
| `CREDIT_LIMIT_TYPE` มี **2 ชนิดข้อมูล** | NUMBER(11) ใน CUSTOMER vs VARCHAR2(50) ใน SUB_CREDIT_LIMIT | mapping ไม่ตรงกัน — ต้องมีตารางแปลง (approved) |
| ไม่มี `MODIFIED_BY` | dump | audit ต้องมาจากระบบใหม่ (ADR-006) |
| `LAST_MODIFIED` เป็น DATE | dump | timezone และความละเอียดต้องกำหนด (DATE = วินาที) |
| `SUB_CREDIT_LIMIT` ไม่มี PK | dump | duplicate ได้ — ต้องระวังตอนอ่าน/สรุป |
| `PRIMARY_IDENTITY` = MSISDN/identity | ชื่อคอลัมน์ + `query_validity_rs.php` ใช้ `msisdn` | join key กับลูกค้าคือ identity ไม่ใช่ `ID` |

> ⚠️ **ห้ามสรุปว่า** `CUSTOMER` เป็นของ module `credit` — ดู ADR-009 §3

---

## 2. Scope

### 2.1 In scope (POC)

| # | ฟังก์ชัน | รายละเอียด |
|---|---|---|
| F-1 | Search | ค้นหาตาม identity / customer name / product / service type + pagination |
| F-2 | View detail | แสดง auto/fix/temp + type + ช่วงวันที่ + ประวัติ (ถ้ามี) |
| F-3 | Create | สร้าง credit record ใหม่ (POC table) |
| F-4 | Update | แก้ไข + optimistic concurrency |
| F-5 | Delete / Deactivate | **soft-deactivate เป็นค่าเริ่มต้น**; hard delete เฉพาะเมื่อได้ rule (CLR-038) |
| F-6 | Validation | ตาม §4 |
| F-7 | Error handling | RFC 7807 (API ใหม่) — ไม่กระทบ legacy contract |
| F-8 | Audit | L1 ทุก mutation (before/after/actor) |
| F-9 | RBAC | VIEWER/OPERATOR ตาม ADR-007 |
| F-10 | Tests | unit + integration + E2E + API |

### 2.2 Out of scope (POC)

- การเขียนลง `CUSTOMER`/`SUB_CREDIT_LIMIT` จริง (Oracle)
- การเรียก CBS เพื่อเปลี่ยนวงเงินจริง
- HLR provisioning
- การ migrate ข้อมูล
- performance tuning ระดับ production

---

## 3. POC Data Model (แยกจาก legacy โดยสิ้นเชิง)

```sql
-- POC schema (PostgreSQL) — ไม่ใช่ schema ของ production
CREATE TABLE poc_credit_limit (
  id                 BIGSERIAL PRIMARY KEY,
  primary_identity   VARCHAR(50)  NOT NULL,          -- MSISDN แบบ synthetic
  customer_name      VARCHAR(255) NOT NULL,
  credit_limit_type  VARCHAR(20)  NOT NULL,          -- AUTO|FIX|TEMP (สมมติฐาน → CLR-003)
  auto_limit         NUMERIC(17,2),
  fix_limit          NUMERIC(17,2),
  temp_limit         NUMERIC(17,2),
  effective_start    DATE,
  effective_end      DATE,
  status             VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',  -- ACTIVE|INACTIVE
  version            INTEGER      NOT NULL DEFAULT 0,          -- optimistic lock
  created_by         VARCHAR(100) NOT NULL,
  created_at         TIMESTAMP    NOT NULL DEFAULT now(),
  updated_by         VARCHAR(100),
  updated_at         TIMESTAMP,
  CONSTRAINT ck_credit_amount CHECK (
    (auto_limit IS NULL OR auto_limit >= 0) AND
    (fix_limit  IS NULL OR fix_limit  >= 0) AND
    (temp_limit IS NULL OR temp_limit >= 0)
  ),
  CONSTRAINT ck_credit_period CHECK (
    effective_end IS NULL OR effective_start IS NULL OR effective_end >= effective_start
  )
);

CREATE TABLE poc_credit_audit (
  audit_id     BIGSERIAL PRIMARY KEY,
  entity       VARCHAR(50) NOT NULL,
  entity_id    BIGINT      NOT NULL,
  action       VARCHAR(20) NOT NULL,
  before_json  JSONB,
  after_json   JSONB,
  actor_sub    VARCHAR(100) NOT NULL,
  reason       VARCHAR(500),
  trace_id     VARCHAR(64),
  created_at   TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE poc_idempotency_key (
  key         VARCHAR(120) PRIMARY KEY,
  endpoint    VARCHAR(120) NOT NULL,
  request_hash VARCHAR(64) NOT NULL,
  response_json JSONB,
  created_at  TIMESTAMP NOT NULL DEFAULT now()
);
```

**หมายเหตุการออกแบบ:**
- ใช้ `NUMERIC(17,2)` ให้ตรงกับ `NUMBER(17,2)` ของ legacy (ทดสอบ rounding)
- ใช้ `DATE` (ไม่มีเวลา) ให้ตรงกับ `CREDIT_START_DATE/DATE` ของ Oracle
- **ไม่ใช้ `JSONB` ในที่ที่ต้อง port ไป Oracle** — `poc_credit_audit.before_json` เป็น POC-only; production ต้องออกแบบใหม่ (ADR-006 ยังไม่ตัดสิน storage)
- `VARCHAR` ทุกตัวใน POC ต้อง **ห้ามใช้ `''` แทน NULL** (ADR-013)

---

## 4. Validation rules (เฉพาะที่ยืนยันได้)

| # | Rule | ที่มา | สถานะ |
|---|---|---|---|
| V-1 | amount ≥ 0 | `NUMBER(18,2)`/`NUMBER(17,2)` + ความหมายทางธุรกิจ | **สมมติฐาน — ต้องยืนยัน** |
| V-2 | ทศนิยม ≤ 2 ตำแหน่ง | datatype | ✅ |
| V-3 | `effective_end ≥ effective_start` | ความหมายช่วงเวลา | **สมมติฐาน** |
| V-4 | identity ไม่ว่าง, ≤ 50 ตัว | `VARCHAR2(50)` | ✅ (length) |
| V-5 | ชื่อลูกค้า ≤ 255 | `VARCHAR2(255)` | ✅ |
| V-6 | limit ต้องมีอย่างน้อย 1 ค่า | — | **ไม่ยืนยัน — ห้ามบังคับ** |
| V-7 | ความสัมพันธ์ auto/fix/temp (เช่น fix ต้อง ≥ auto) | — | **CLR-002 — ห้าม implement** |
| V-8 | ใครแก้ได้ (scope) | — | CLR-013 |

> **กฎ:** rule ที่ไม่ยืนยัน → **ไม่บังคับใช้** ใน POC; แสดงค่าและบันทึกเป็น CLR

---

## 5. API (POC, `/api/v1` — ไม่ใช่ legacy path)

| Method | Path | Permission | หมายเหตุ |
|---|---|---|---|
| GET | `/api/v1/credit-records?identity=&name=&page=&size=` | `credit:read` | max size 100 |
| GET | `/api/v1/credit-records/{id}` | `credit:read` | |
| POST | `/api/v1/credit-records` | `credit:write` | `Idempotency-Key` required |
| PUT | `/api/v1/credit-records/{id}` | `credit:write` | `If-Match: <version>` |
| POST | `/api/v1/credit-records/{id}/deactivate` | `credit:write` | soft delete |
| DELETE | `/api/v1/credit-records/{id}` | `credit:admin` | **ปิดไว้จนกว่า CLR-038 จะปิด** |

**Error format (ใหม่):** RFC 7807 + `traceId` — ไม่ใช้กับ legacy endpoints

---

## 6. Audit behavior

| Event | เก็บ |
|---|---|
| CREATE | after_json + actor + trace |
| UPDATE | before/after diff + reason (ถ้ามี) |
| DEACTIVATE | before/after (status) |
| READ (ไม่บังคับ) | security event ถ้าเป็น bulk/export |

**ห้าม:** แก้/ลบ audit record ผ่าน API

---

## 7. Test plan

### 7.1 Unit

| # | Test |
|---|---|
| U-01 | คำนวณ/validate amount ≥ 0, ทศนิยม 2 ตำแหน่ง |
| U-02 | ช่วงวันที่ไม่ถูกต้อง → reject |
| U-03 | optimistic lock: version ไม่ตรง → conflict |
| U-04 | idempotency: key ซ้ำ → คืนผลเดิม |
| U-05 | state transition: ACTIVE → INACTIVE (และห้ามย้อน) |

### 7.2 Integration (POC DB, Testcontainers)

| # | Test |
|---|---|
| I-01 | CRUD ครบวงจรบน POC DB |
| I-02 | unique/constraint violation → error ที่คาด |
| I-03 | transaction rollback เมื่อ audit ล้มเหลว |
| I-04 | pagination/sorting |
| I-05 | **portability check:** query ทั้งหมดรันได้บน dialect ที่ 2 (ถ้าเลือก PG → ทดสอบ Oracle syntax lint) |

### 7.3 API/E2E

| # | Test |
|---|---|
| A-01 | 401 ไม่มี token / 403 role ไม่พอ |
| A-02 | POST ซ้ำด้วย key เดิม → ผลเดียวกัน |
| A-03 | PUT ด้วย version เก่า → 409 |
| A-04 | validation error → 400 + problem+json |
| E-01 | UI: search → detail → edit → save → เห็น audit |
| E-02 | UI: operator ไม่เห็นปุ่ม delete (เมื่อปิด DELETE) |

### 7.4 Negative / edge

| # | Test |
|---|---|
| N-01 | identity 51 ตัว → reject |
| N-02 | name 256 ตัว → reject |
| N-03 | amount = 0 / ค่าติดลบ |
| N-04 | start > end |
| N-05 | SQL/HTML injection string |
| N-06 | concurrent update 2 users → 1 สำเร็จ 1 conflict |

### 7.5 Oracle compatibility (POC ยังไม่แตะ Oracle)

| # | Test | สถานะ |
|---|---|---|
| OC-01 | ตาราง POC ที่ map ไป Oracle ได้ (datatype) | รัน language-level check ได้ |
| OC-02 | query ที่ใช้ใน repository รันบน Oracle sandbox | **BLOCKED** (ไม่มี sandbox) |
| OC-03 | `NUMBER(17,2)` rounding เท่ากัน | **BLOCKED** |
| OC-04 | DATE (ไม่มีเวลา) semantics | **BLOCKED** |

> ❗ **ห้ามสรุปว่า Credit POC ผ่าน = Oracle compatible** (ADR-004 P-8)

---

## 8. Acceptance criteria (POC)

| # | เกณฑ์ |
|---|---|
| 1 | CRUD ครบ (ยกเว้น DELETE ที่ปิด) ทำงานบน POC DB |
| 2 | synthetic data ≥ 10,000 records โหลดได้ |
| 3 | ทุก mutation มี audit |
| 4 | 401/403 matrix ผ่าน |
| 5 | ไม่มี SQL นอก repository (ArchUnit) |
| 6 | `poc-isolation-check` เขียว (ไม่มี Oracle dep) |
| 7 | unit + integration + E2E ผ่าน |
| 8 | CLR ที่ยังเปิดอยู่ ถูกบันทึก (ไม่ถูกเดา) |

---

## 9. NEED_CLARIFICATION ที่บล็อก POC บางส่วน

| ID | คำถาม | บล็อกอะไร |
|---|---|---|
| CLR-002 | ลำดับความสำคัญ auto/fix/temp | validation V-7, การแสดงผล |
| CLR-003 | ความหมาย `CREDIT_LIMIT_TYPE` (NUMBER vs VARCHAR) | mapping, UI dropdown |
| CLR-032 | เจ้าของ `CUSTOMER` (credit vs customer) | **production write path** (ไม่บล็อก POC) |
| CLR-033 | `SUB_CREDIT_LIMIT` vs `CUSTOMER` = แหล่งความจริงใด | model design |
| CLR-038 | กฎการลบ/ปิดใช้งาน credit record | DELETE endpoint |
| CLR-013 | สิทธิ์ของ SUPERVISOR/SUPERUSER | RBAC |
