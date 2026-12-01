# Table-to-Module Ownership Matrix (4 มิติ)

> อ้าง ADR-009 · **กติกา: เขียนได้เจ้าของเดียว ณ เวลาใดเวลาหนึ่ง**
> สถานะ `write_owner` ปัจจุบันของทุกตาราง = **LEGACY** (ระบบใหม่ยังไม่ได้รับสิทธิ์เขียน)

## 0. นิยาม 4 มิติ

| มิติ | สัญลักษณ์ | ความหมาย |
|---|---|---|
| Capability owner | **CAP** | module ที่รับผิดชอบพฤติกรรมธุรกิจ |
| Table write owner | **WO** | ผู้มีสิทธิ์ INSERT/UPDATE/DELETE |
| Read permission | **RD** | module ที่อ่านได้ |
| Transaction boundary | **TX** | ขอบเขต commit ร่วม |

> ❗ CAP ≠ WO เสมอ — capability อาจอ่านหลายตาราง หรือแชร์ตารางกับ module อื่น

## 1. Matrix

| Table | CAP | WO (วันนี้) | WO (เป้าหมาย) | RD | TX | หมายเหตุ / ความเสี่ยง | สถานะ |
|---|---|---|---|---|---|---|---|
| `CUSTOMER` | `customer` + `credit` (**ทับซ้อน**) | LEGACY | **OPEN (CLR-032)** | customer, credit, event, payment | ต่อ use case | มีทั้ง identity และ credit columns — ดู §2 | ⛔ **OPEN** |
| `SUB_CREDIT_LIMIT` | `credit` | LEGACY | `credit` (เสนอ) | credit, event | ต่อ use case | ไม่มี PK; type เป็น VARCHAR2 | 🟡 เสนอ |
| `CREDIT_HISTORY` | `credit` | LEGACY | `credit` | credit, event | ต่อ use case | PK `CREDIT_ID` | 🟡 เสนอ |
| `CREDIT_SEARCH` | `credit` | LEGACY | `credit` | credit | ต่อ use case | ไม่มี PK — เป็น preference ของผู้ใช้ | 🟡 เสนอ |
| `PAYMENT` | `payment` | LEGACY | `payment` | payment, event, credit | ต่อ use case | | 🟡 เสนอ |
| `PAYMENT_BATCH` | `payment` | LEGACY | `payment` | payment | ต่อ use case | | 🟡 เสนอ |
| `PAYMENT_TYPE` | `payment` | LEGACY | **LEGACY** (reference) | ทุก module | — | master data | 🔒 คงเดิม |
| `REFERENCE_CODE` | `customer` | LEGACY | **LEGACY** (reference) | ทุก module | — | master data | 🔒 คงเดิม |
| `REFERENCE_TYPE` | `customer` | LEGACY | **LEGACY** (reference) | ทุก module | — | PK `P_REFERENCE_TYPE` | 🔒 คงเดิม |
| `SERVICE_TYPE` | `customer` | LEGACY | **LEGACY** (reference) | ทุก module | — | PK `P_SERVICE_TYPE` | 🔒 คงเดิม |
| `CUSTOMER_NODE_TYPE` | `customer` | LEGACY | **LEGACY** (reference) | customer | — | | 🔒 คงเดิม |
| `PRODUCT_HISTORY` | `customer` | LEGACY | LEGACY (รอยืนยัน) | customer, event | — | ยังไม่วิเคราะห์ | ⚠️ NOT_ANALYSED |
| `NORMALISED_EVENT` | `event` | LEGACY | `event` (read model) | event, credit, payment | ต่อ event | 76 คอลัมน์, ปริมาณสูง | 🟡 เสนอ |
| `NORMALISED_EVENT_1479` | `event` | LEGACY | LEGACY (archive?) | event | — | ชื่อมีเลข — อาจเป็น partition/backup | ⚠️ CLR-039 |
| `NORMALISED_EVENT_1481` | `event` | LEGACY | LEGACY (archive?) | event | — | | ⚠️ CLR-039 |
| `NORMALISED_EVENT_1481_2` | `event` | LEGACY | LEGACY (archive?) | event | — | | ⚠️ CLR-039 |
| `NORMALISED_EVENT_TEMP` | `event` | LEGACY | LEGACY | event | — | staging | 🔒 |
| `ATTACH_HISTORY` | `attachment` | LEGACY | `attachment` | attachment, payment | ต่อ use case | ไม่มี FK; orphan ได้ | 🟡 เสนอ |
| `BULK_LOAD` | `event`/`attachment` | LEGACY | LEGACY | — | — | ยังไม่วิเคราะห์ | ⚠️ NOT_ANALYSED |
| `BULK_LOAD_COLUMN` | `event`/`attachment` | LEGACY | LEGACY | — | — | | ⚠️ |
| `BULK_LOAD_FILE` | `event`/`attachment` | LEGACY | LEGACY | — | — | | ⚠️ |
| `HLR_VALIDITY` | `provisioning` | LEGACY | `provisioning` | credit, provisioning | ต่อ use case | ผูกกับ HLR Telnet | 🟡 เสนอ |
| `ATLANTA_OPERATOR` | `iam` | LEGACY | **LEGACY** (อ่าน) | iam | — | password MD5 — ห้าม migrate | 🔒 คงเดิม |
| `ATLANTA_PROFILE` | `iam` | LEGACY | **LEGACY** (อ่าน) | iam | — | | 🔒 คงเดิม |
| `MENU` | `iam` | LEGACY | **LEGACY** (อ่าน) | iam | — | | 🔒 คงเดิม |
| `PROFILE_MENU` | `iam` | LEGACY | **LEGACY** (อ่าน) | iam | — | | 🔒 คงเดิม |
| `EMP` | `iam`/`customer` | LEGACY | LEGACY | — | — | ยังไม่วิเคราะห์ | ⚠️ |
| `SEQ` | platform | LEGACY | **LEGACY** | — | — | ใช้โดย `getsequence.php` — ห้ามแตะ | 🔒 คงเดิม |
| `TOAD_PLAN_TABLE` | (tooling) | LEGACY | **ไม่แตะ** | DBA | — | เป็นของ TOAD ไม่ใช่ของแอป | 🚫 |

**คำอธิบายสถานะ:** 🔒 คงเดิม (legacy เท่านั้น) · 🟡 เสนอ (รออนุมัติ) · ⛔ OPEN (ห้ามเขียน) · ⚠️ ยังไม่วิเคราะห์ · 🚫 ไม่แตะ

---

## 2. Column-level analysis — `CUSTOMER` (หัวใจของความกำกวม)

| กลุ่มคอลัมน์ | ใช้งานโดย | ธรรมชาติ |
|---|---|---|
| `ID`, `ACCOUNT_NAME`, `CUSTOMER_NAME` | customer | identity |
| `CUSTOMER_NODE_TYPE_ID`, `SERVICE_NAME`, `PRODUCT_ID`, `SERVICE_TYPE_ID` | customer | service/package |
| `CURENT_BILL_AMOUNT`, `BILLED_DATE` | payment/billing | ยอดค้างชำระ |
| **`AUTO_CREDIT_LIMIT`, `FIX_CREDIT_LIMIT`, `TEMP_CREDIT_LIMIT`, `CREDIT_LIMIT_TYPE`, `CREDIT_START_DATE`, `CREDIT_END_DATE`** | **credit** | **credit state** |
| `LAST_MODIFIED` | ทุกฝ่าย | audit (ไม่มี actor) |

**สรุป:** ตารางเดียวมี 3 โดเมนรวมกัน (identity / billing / credit) → **การให้ owner เดียวทั้งตารางจะทำให้ module หนึ่งต้องรับผิดชอบข้อมูลที่ไม่ใช่ของตน**

### ทางเลือก (ต้องให้ธุรกิจตัดสิน — CLR-032)

| Option | WO ของ `CUSTOMER` | ข้อดี | ข้อเสีย |
|---|---|---|---|
| **A** | LEGACY + `credit` ใช้ตารางใหม่ `CREDIT_LIMIT_STATE` (approved) | ไม่แตะ legacy, แยกชัด | ต้อง sync/อ่านจาก 2 ที่, เพิ่มความซับซ้อน |
| **B** | `credit` | ง่ายต่อ credit slice | customer module เขียนไม่ได้ → ขัดกับ CRUD ลูกค้า |
| **C** | `customer` (credit เรียกผ่าน service) | boundary สะอาด | ต้องทำ service ใน customer ก่อน credit |
| **D** | column-level grant | ไม่ต้องย้ายข้อมูล | ซับซ้อน, เสี่ยง, DBA ต้องอนุมัติเป็นพิเศษ |

> **ห้ามเริ่มต้นด้วย B โดยไม่มีการอนุมัติ** — แม้จะดูง่ายที่สุด

## 3. Legacy/New Write Ownership (ช่วง coexistence)

| ช่วง | ตาราง | เขียนโดย | อ่านโดย | หมายเหตุ |
|---|---|---|---|---|
| ก่อน cutover | ทุกตาราง | LEGACY | LEGACY + NEW (read-only) | shadow read |
| ระหว่าง canary | ตารางของ module ที่ cutover | NEW (เฉพาะ test accounts) | ทั้งคู่ | flag |
| หลัง cutover | ตารางของ module | **NEW เท่านั้น** | LEGACY (read-only, ถ้าจำเป็น) | ต้องถอด write path ของ legacy |
| Rollback | กลับเป็น LEGACY | — | ทั้งคู่ | ต้อง reconcile ก่อน/หลัง |

**ห้าม:** เขียนทั้งสองระบบพร้อมกันโดยไม่มี owner เดียว + compensating job + audit

## 4. กติกาการเปลี่ยน ownership

1. ต้องมี cutover checklist ครบ (`migration/cutover-and-reconciliation.md`)
2. ต้องมี DB privilege เปลี่ยนจริง (ไม่ใช่แค่ตกลงด้วยวาจา)
3. ต้องมี reconciliation baseline = 0 diff
4. ต้องมี rollback ที่ทดสอบแล้ว
5. ต้องอัปเดต matrix นี้ + approval record

## 5. ตารางที่ยังต้องวิเคราะห์เพิ่ม

`PRODUCT_HISTORY`, `EMP`, `BULK_LOAD*`, `NORMALISED_EVENT_1479/1481/1481_2` — ยังไม่มีข้อมูลการใช้งาน → **ห้ามสรุป ownership**
