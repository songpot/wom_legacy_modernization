# Credit Data Lineage & Source of Truth Analysis

| | |
|---|---|
| **Status** | `ANALYSIS — SOURCE OF TRUTH NOT DECIDED` |
| **Rule** | **ห้ามเลือก Source of Truth จากชื่อ table หรือ column** (constraint 11) |
| **Scope** | `CUSTOMER` (credit columns) · `SUB_CREDIT_LIMIT` · `CREDIT_HISTORY` · `CREDIT_SEARCH` |
| **วันที่** | 2026-12-02 |

---

## 0. บทสรุป (สั้นและตรง)

1. ค่า credit limit ถูกเก็บ **3 ที่ที่ต่างกัน** และมี **คนละ key** — `CUSTOMER` (คีย์ `ID`), `SUB_CREDIT_LIMIT` (คีย์ `PRIMARY_IDENTITY` = MSISDN), `CREDIT_HISTORY` (คีย์ `CREDIT_ID`, เป็นประวัติตาม criteria)
2. **ผู้เขียน `CUSTOMER` คือ PHP UI 2 ตัว** — `customer.php` (ฟอร์มเต็ม) และ `process_credit.php` (เฉพาะ `auto_credit_limit`)
3. **ผู้เขียน `SUB_CREDIT_LIMIT` คือ Java เท่านั้น** — `InsertEvent.LogCreditLimitEvent` จาก event OCS type 200/222
4. PHP credit UI **ไม่เคยเขียน `SUB_CREDIT_LIMIT`** (ยืนยันด้วย grep + decode) → เป็นคนละ data path อย่างสิ้นเชิง
5. `CREDIT_LIMIT_TYPE` มี **2 ชนิดข้อมูล** (`NUMBER(11)` ใน `CUSTOMER`, `VARCHAR2(50)` ใน `SUB_CREDIT_LIMIT`) และค่าใน `SUB_CREDIT_LIMIT` เป็น **rate-band code** (`W_DYNAMIC_LIMIT` ฯลฯ) ไม่ใช่ numeric type
6. **ยังไม่มีหลักฐานพอจะบอกว่าที่ไหน "จริง"** — ต้องได้ business rule + ตัวอย่างข้อมูลจริง (sanitized) จาก DBA/Business
7. ทุก hypothesis ข้างล่างเป็น **hypothesis** ไม่ใช่ fact — ห้าม implement จนกว่าจะปิด CLR-032/040

---

## 1. Lineage Map (ทุก path ที่เขียน credit data)

```mermaid
flowchart TB
  subgraph Actor
    OP[Operator]
    OCS[Huawei OCS/CBS<br/>event type 200 / 222]
    CUSCS[Comverse SubscriberService]
  end

  subgraph "PHP UI"
    CUSPHP["customer.php<br/>(ฟอร์ม customer)"]
    CREDPHP["credit.php<br/>(credit history CRUD)"]
    SEARCHPHP["credit_search.php"]
    PROCPHP["process_credit.php"]
    BRIDGE["execData.php<br/>(generic DML)"]
  end

  subgraph "Java (cat_wom)"
    INS["InsertEvent<br/>.FilterAndLogCreditLimtEvent<br/>.LogCreditLimitEvent"]
  end

  subgraph "Oracle CAT_RTC_OM"
    CUST[(CUSTOMER<br/>AUTO/FIX/TEMP_CREDIT_LIMIT<br/>CREDIT_LIMIT_TYPE NUMBER(11))]
    SCL[(SUB_CREDIT_LIMIT<br/>PRIMARY_IDENTITY, CREDIT_LIMIT_TYPE VARCHAR2(50), AMOUNT)]
    CH[(CREDIT_HISTORY<br/>CREDIT_ID, criteria, CREDIT_LIMIT)]
    CS[(CREDIT_SEARCH<br/>SEQ, criteria)]
    NE[(NORMALISED_EVENT)]
  end

  OP --> CUSPHP --> BRIDGE --> CUST
  OP --> CREDPHP --> BRIDGE --> CH
  OP --> SEARCHPHP --> BRIDGE --> CS
  OP --> PROCPHP -->|"UPDATE auto_credit_limit"| CUST
  PROCPHP -->|"SubscriberUpdateBalanceInstance"| CUSCS
  OCS -->|"event 200/222"| NE
  NE --> INS
  INS -->|"UPDATE→ถ้า 0 row INSERT"| SCL
  CREDPHP -->|"อ่าน"| CH
  PROCPHP -->|"อ่าน credit_history ตาม criteria"| CH
  PROCPHP -->|"อ่าน"| CS
```

---

## 2. Path-by-Path Evidence

### Path A — Operator แก้ credit ผ่านฟอร์ม customer

| ด้าน | หลักฐาน |
|---|---|
| UI | `customer.php` (decoded): ฟิลด์ `auto_credit_limit`, `fix_credit_limit`, `temp_credit_limit`, `credit_limit_type`, `credit_start_date`, `credit_end_date` |
| การเขียน | `Url = "execData.php"`, `table = 'customer'`, `column = "ID,ACCOUNT_NAME,CUSTOMER_NAME,SERVICE_NAME,CURENT_BILL_AMOUNT,BILLED_DATE,AUTO_CREDIT_LIMIT,FIX_CREDIT_LIMIT,TEMP_CREDIT_LIMIT,CREDIT_LIMIT_TYPE,CREDIT_START_DATE,CREDIT_END_DATE,…"` |
| Key | `ID` (PK ของ `CUSTOMER`) |
| ผลข้างเคียง | เขียน identity + billing + credit **ในคำสั่งเดียว** |
| เรียก OCS? | ❌ ไม่พบ |
| เรียก Comverse? | ❌ ไม่พบ |

### Path B — Operator จัดการ credit history

| ด้าน | หลักฐาน |
|---|---|
| UI | `credit.php` (decoded): `table = 'credit_history'` สำหรับ INSERT/UPDATE/DELETE; `credit_get.php`/`credit_list.php` อ่าน |
| คอลัมน์ | `credit_id, customer_type_id, product_id, service_type_id, billed_amount, credit_limit, credit_unit_type_id, effective_start_date, effective_end_date` |
| Key | `credit_id` (สร้างจาก `MAX(credit_id)+1` ผ่าน `getdata.php` — ⚠️ race condition) |
| ความหมาย | เป็น **ตารางกฎ/ขั้นบันได** (criteria → limit) ไม่ใช่ "limit ปัจจุบันของลูกค้า" |
| เรียก OCS? | ❌ |

### Path C — `process_credit.php` (credit calculation + Comverse)

| ด้าน | หลักฐาน |
|---|---|
| อ่าน | `select * from credit_search order by seq` ; `select * from credit_history where customer_type_id = ? and product_id = ? and service_type_id = ? and billed_amount >= ?` ; `select PRODUCT_ID,PRODUCT_NAME,RECURRING_AMOUNT from product_history where product_id = ?` |
| เขียน | `update customer set auto_credit_limit = <val> where id = <id>` |
| เรียกภายนอก | `SubscriberUpdateBalanceInstance` → `http://10.100.130.150:8001/services/SubscriberService` |
| transaction | ❌ ไม่พบ |
| **ลำดับ** | update `CUSTOMER` **ก่อน** แล้วจึงเรียก Comverse → ถ้า Comverse fail ข้อมูลสองฝั่งไม่ตรงกัน |

> 🔎 **นี่คือ business logic ที่ซับซ้อนที่สุดของ credit** — เป็นการคำนวณ limit จาก `credit_history` ตาม `billed_amount` แล้วเขียนลง `CUSTOMER` + แจ้ง Comverse
> ⚠️ **ห้ามสรุปว่าเป็นการ "ตั้ง auto credit limit" ธรรมดา** — ต้องให้ Business อธิบาย rule จริง (CLR-058 ใหม่)

### Path D — OCS event → `SUB_CREDIT_LIMIT` (Java)

| ด้าน | หลักฐาน |
|---|---|
| Trigger | `NORMALISED_EVENT` ที่ `EVENT_CLASS_CODE=0` และ `RATE_BAND ∈ {8 ค่า}` และ (`EVENT_TYPE_CODE=200` หรือ (`222` และ `DURATION≠2`)) |
| เขียน | `update sub_credit_limit set CREDIT_LIMIT_TYPE=?, AMOUNT=? where PRIMARY_IDENTITY=?` ; ถ้า 0 row → `insert into sub_credit_limit (CREDIT_LIMIT_TYPE, AMOUNT, PRIMARY_IDENTITY)` |
| Key | `PRIMARY_IDENTITY` = `A_PARTY_ID` (MSISDN) — **ไม่ใช่ `CUSTOMER.ID`** |
| ค่า `CREDIT_LIMIT_TYPE` | = `RATE_BAND` → เป็น **rate-band code** (`C_DEMO_ALL_FEE_LIMIT`, `C_BILLCYCLE_CUTOFF_LIMIT`, `C_BILL_CYCLE_LIMIT`, `W_DYNAMIC_LIMIT`, `W_NON_FIX_LIMIT`, `C_BILL_CYCLE_LIMIT_Hybrid`, `W_DYNAMIC_LIMIT_Hybrid`, `W_NON_FIX_LIMIT_Hybrid`) |
| ค่า `AMOUNT` | = `CHARGE` ของ event |
| ทิศทาง | OCS → WOM (WOM เป็นผู้รับ) |

---

## 3. ตารางเปรียบเทียบ (หลักฐานเทียบหลักฐาน)

| มิติ | `CUSTOMER` credit columns | `SUB_CREDIT_LIMIT` | `CREDIT_HISTORY` | `CREDIT_SEARCH` |
|---|---|---|---|---|
| Key | `ID` | `PRIMARY_IDENTITY` (MSISDN) | `CREDIT_ID` | `SEQ` |
| จำนวนแถวต่อลูกค้า | 1 | **ไม่จำกัด** (ไม่มี PK) | หลาย (ตาม criteria) | หลาย (เป็น preference) |
| `CREDIT_LIMIT_TYPE` | `NUMBER(11)` | `VARCHAR2(50)` = rate-band code | — | — |
| ค่า limit | 3 ค่าแยก (`AUTO`/`FIX`/`TEMP`) | 1 ค่า (`AMOUNT`) | 1 ค่า (`CREDIT_LIMIT`) + `BILLED_AMOUNT` | — |
| ช่วงเวลา | `CREDIT_START_DATE`/`CREDIT_END_DATE` | ❌ ไม่มี | `EFFECTIVE_START/END_DATE` | ❌ |
| ผู้เขียน | PHP (2 UI) | Java (OCS tap) | PHP UI | PHP UI |
| แหล่งที่มา | operator | **OCS event** | operator (กฎ) | operator (criteria) |
| Audit actor | ❌ (`LAST_MODIFIED` ไม่มีผู้แก้) | ❌ | ❌ | ❌ |

---

## 4. Hypothesis (ห้ามถือเป็นข้อสรุป)

| ID | Hypothesis | หลักฐานสนับสนุน | หลักฐานค้าน | ต้องพิสูจน์ด้วย |
|---|---|---|---|---|
| H-1 | `CUSTOMER.AUTO_CREDIT_LIMIT` = limit **ปัจจุบัน** ที่ operator ตั้ง/ระบบคำนวณ | Path A + Path C เขียนคอลัมน์นี้ | ไม่มี `MODIFIED_BY`, ไม่มีประวัติในตัว | business rule + ตัวอย่างข้อมูล |
| H-2 | `SUB_CREDIT_LIMIT.AMOUNT` = limit **ล่าสุดที่ OCS แจ้ง** (mirror ของ OCS) | Path D เขียนจาก event 200/222 | ไม่มี timestamp, ไม่มี PK | ตัวอย่างข้อมูล + OCS owner |
| H-3 | `CREDIT_HISTORY` = **ตารางกฎ** (criteria → limit) ไม่ใช่ประวัติการเปลี่ยนแปลง | Path C ใช้ query แบบ `billed_amount >= ?` แล้วเลือก limit | ชื่อ "history" ทำให้เข้าใจผิด | business rule (CLR-058) |
| H-4 | `CREDIT_SEARCH` = **criteria ที่ผู้ใช้บันทึกไว้** สำหรับคำนวณ | `process_credit.php` วน `order by seq` | ไม่มี owner column | UX review + ข้อมูล |
| H-5 | `CUSTOMER` และ `SUB_CREDIT_LIMIT` **ไม่ sync กัน** | ไม่พบโค้ด sync ทั้งสองทิศ | อาจมี job ภายนอก (HW-1/HW-2) | DBA: trigger/scheduler |

> ⚠️ **H-5 ถ้าจริง = data integrity risk ระดับสูง**: ลูกค้าอาจมี limit ที่ UI แสดง (CUSTOMER) ไม่ตรงกับที่ OCS ใช้ (SUB_CREDIT_LIMIT)

---

## 5. สิ่งที่ต้องได้ก่อนตัดสิน Source of Truth

| # | ต้องการ | จากใคร | ใช้ตัดสินอะไร |
|---|---|---|---|
| 1 | Business rule: auto/fix/temp ใช้เมื่อไร, ใคร override ได้ | Business Owner | CLR-002/032 |
| 2 | ตัวอย่างข้อมูลจริง (sanitized): 10–20 MSISDN ที่มีทั้ง `CUSTOMER` และ `SUB_CREDIT_LIMIT` | DBA | พิสูจน์ H-5 |
| 3 | ความหมายของ rate-band code 8 ค่า | OCS/CBS owner | mapping `CREDIT_LIMIT_TYPE` |
| 4 | OCS event 200/222 semantics | OCS owner | H-2 |
| 5 | มี trigger/job ที่ sync สองตารางหรือไม่ | DBA | H-5 |
| 6 | `CREDIT_HISTORY` ถูกใช้ตัดสินใจจริงหรือเป็นแค่ reference | Business | H-3 |
| 7 | ใครคือ consumer ของ `SUB_CREDIT_LIMIT` (ระบบอื่นอ่าน?) | DBA/Network | ownership |

---

## 6. ผลกระทบต่อ Architecture (ถ้าตัดสินไม่ได้)

| ถ้า... | ผลต่อ POC | ผลต่อ Production design |
|---|---|---|
| H-1 จริง (CUSTOMER = truth) | POC model ใกล้เคียง spec ปัจจุบัน | `credit` ต้องเขียน `CUSTOMER` → ชนกับ `customer` module (CLR-032) |
| H-2 จริง (SUB_CREDIT_LIMIT = truth) | ต้องเพิ่ม field rate-band ใน POC | ต้องอ่านจากตารางที่ไม่มี PK + ไม่มี timestamp |
| ทั้งคู่จริงแต่คนละความหมาย | POC ต้องมี 2 entity | ต้องมี read model ที่รวมสองแหล่ง + กฎการเลือก |
| H-5 จริง (ไม่ sync) | POC ต้องจำลอง conflict | ต้องมี reconciliation + business decision ว่าใครชนะ |

> ❗ **ทุกกรณีห้ามเริ่ม implement production write path** จนกว่า CLR-032/040 จะปิด

---

## 7. Credit POC Alignment

| POC element (`credit-poc-specification.md`) | สอดคล้องกับหลักฐานหรือไม่ | หมายเหตุ |
|---|---|---|
| `poc_credit_limit.auto_limit/fix_limit/temp_limit` | ✅ สอดคล้อง Path A | — |
| `credit_limit_type VARCHAR(20)` (`AUTO\|FIX\|TEMP`) | ⚠️ **เป็นสมมติฐาน** — legacy `CUSTOMER` เป็น NUMBER(11), `SUB_CREDIT_LIMIT` เป็น rate-band string | CLR-003 ยังเปิด |
| `primary_identity` เป็น key | ⚠️ ใช้ key ของ `SUB_CREDIT_LIMIT` แต่ค่า limit ของ `CUSTOMER` | POC กำลัง **รวมสองโมเดลเข้าด้วยกัน** — ต้องบันทึกว่าเป็น simplification |
| ไม่มี rate-band | ❌ ไม่ครอบคลุม Path D | POC อาจไม่พอสำหรับ production model |
| ไม่มี `billed_amount`/criteria | ❌ ไม่ครอบคลุม Path B/C | — |

**ข้อสรุป:** POC model ปัจจุบันเป็น **simplified model** ที่เพียงพอสำหรับทดสอบ CRUD/API/UI แต่ **ไม่ใช่** production data model — ต้องบอกเรื่องนี้ในการ review (ไม่ใช่ข้อบกพร่องของ POC แต่ต้องบันทึกเป็น simplification)

---

## 8. Open Items

| ID | เรื่อง | Owner | สถานะ |
|---|---|---|---|
| CLR-002 | ลำดับความสำคัญ auto/fix/temp | Business | OPEN |
| CLR-003 | ความหมาย `CREDIT_LIMIT_TYPE` | Business + OCS | OPEN |
| CLR-032 | owner ของ `CUSTOMER` | Business + Architect | **BLOCKING** |
| CLR-040 | แหล่งความจริงระหว่าง `CUSTOMER` vs `SUB_CREDIT_LIMIT` | Business + DBA | **BLOCKING** |
| CLR-058 | business rule ของ `process_credit.php` (**ใหม่**) | Business | OPEN |
| CLR-059 | rate-band code 8 ค่า + OCS event 200/222 semantics (**ใหม่**) | OCS/CBS owner | OPEN |

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | แสดงเส้นทางข้อมูล credit ทั้งหมดและระบุว่า SoT ยังไม่ถูกตัดสิน |
| **Scope** | `CUSTOMER.auto_credit_limit`, `SUB_CREDIT_LIMIT`, event 200/222, Comverse |
| **Evidence / Source** | decoded `process_credit.php`, `InsertEvent.LogCreditLimitEvent`, RATE_BAND |
| **Decision / Recommendation** | ไม่เลือก SoT — บันทึกเป็น hypothesis H-1…H-5 + CLR |
| **Open Questions** | CLR-032 (ownership), CLR-040 (SoT), CLR-053 (Comverse), CLR-058 (business rule) |
| **Risks** | ตัดสิน SoT ผิด → ตัวเลข credit ไม่ตรงกับ OCS |
| **Acceptance Criteria** | ทุก write path มีหลักฐาน; ไม่มีข้อความสรุป SoT ที่ไม่มีเจ้าของยืนยัน |
| **Related Documents** | `legacy-writer-inventory.md`, `database-cutover-readiness.md`, ADR-020, ADR-009 |
