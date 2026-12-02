# Legacy Writer Inventory

| | |
|---|---|
| **Status** | `EVIDENCE_BASED` — ทุกแถวมีหลักฐาน path/method |
| **Scope** | INSERT / UPDATE / DELETE / MERGE / DDL / sequence ที่ legacy ทำกับ schema `CAT_RTC_OM` |
| **Method** | static analysis: grep DML + decode obfuscated PHP (`ru(...)` → base64+zlib) |
| **วันที่** | 2026-12-02 |

> ❗ เอกสารนี้ตอบ "**ใครเขียนอะไร**" ไม่ได้ตอบ "**ใครควรเป็นเจ้าของ**" (ownership ต้องรออนุมัติ — ADR-009)

---

## 1. วิธีการตรวจ (ทำซ้ำได้)

| ขั้น | วิธี | ผล |
|---|---|---|
| 1 | grep DML pattern ใน Java/PHP | พบ 8 ตารางที่มี DML แบบ literal |
| 2 | decode PHP ที่ obfuscated (`ru('base64…')` → `base64_decode` → `zlib.decompress(raw, 15)`) | พบตารางที่ซ่อนอยู่: `customer`, `credit_history`, `credit_search`, `payment`, `normalised_event` |
| 3 | grep ชื่อตารางระดับ literal | **ไม่ได้ผลกับ PHP UI** เพราะชื่อตารางถูกส่งเป็น string ไปให้ `execData.php`/`getdata.php` |
| 4 | ตรวจ generic bridge | `execData.php` รับ `table` จาก **client** → static analysis **พิสูจน์ไม่ได้** ว่าใครเขียนอะไรจาก bridge — ต้องอาศัย decode ฝั่ง caller |

> 🔎 **ข้อจำกัดที่ต้องบันทึก:** ถ้ามี caller ที่เราไม่มี source (หรือ JavaScript ที่สร้าง `table` แบบ dynamic) การเขียนผ่าน `execData.php` จะ **มองไม่เห็น** → ต้องใช้ DB audit (DBA) ยืนยัน (CLR-056)

---

## 2. Writer Inventory (ต่อตาราง)

| Table | Writer (component) | Operation | หลักฐาน | สถานะ |
|---|---|---|---|---|
| **CUSTOMER** | `customer.php` (PHP UI) | INSERT, UPDATE (ทั้งแถว รวม `AUTO/FIX/TEMP_CREDIT_LIMIT`, `CREDIT_LIMIT_TYPE`, `CREDIT_START/END_DATE`) ผ่าน `execData.php` | decoded `customer.php`: `table = 'customer'`, `column = "ID,ACCOUNT_NAME,…,AUTO_CREDIT_LIMIT,…"` | ✅ confirmed |
| **CUSTOMER** | `process_credit.php` (PHP service) | **UPDATE เฉพาะ `auto_credit_limit`** | decoded: `update customer set auto_credit_limit = <val> where id = <id>` | ✅ confirmed |
| **CUSTOMER** | Java | **ไม่มี** | `grep -rniE '(insert into\|update\|delete from)\s+customer' com/` → 0 ผลลัพธ์ | ✅ confirmed (ไม่มี) |
| **SUB_CREDIT_LIMIT** | `InsertEvent.LogCreditLimitEvent` (Java) | UPDATE `SET CREDIT_LIMIT_TYPE,AMOUNT WHERE PRIMARY_IDENTITY`; ถ้า 0 row → INSERT | `InsertEvent.java` (method `LogCreditLimitEvent`) | ✅ confirmed |
| **SUB_CREDIT_LIMIT** | PHP UI | **ไม่พบ** | grep + decode `credit.php`/`customer.php`/`process_credit.php` → ไม่มีการอ้าง `sub_credit_limit` | ✅ confirmed (ไม่มี) |
| **CREDIT_HISTORY** | `credit.php` (PHP UI) | INSERT / UPDATE / DELETE ผ่าน `execData.php` | decoded: `table = 'credit_history'`, `Url="execData.php"` + `column="credit_id, customer_type_id, …"` | ✅ confirmed |
| **CREDIT_SEARCH** | `credit_search.php` (PHP UI) | INSERT / UPDATE / DELETE ผ่าน `execData.php` | decoded: `table = 'credit_search'` (3 call sites) | ✅ confirmed |
| **PAYMENT** | `payment.php` / `process_payment.php` | UPDATE (`payment_status_code`, `general_2`) | decoded `process_payment.php`: `update Payment set payment_status_code = 1 , general_2 = current_timestamp where payment_id = …` | ✅ confirmed |
| **NORMALISED_EVENT** | `InsertEvent.InsertEvent` (Java) | INSERT 76 คอลัมน์ (id จาก `MY_NEXTVAL`) | `InsertEvent.java` | ✅ confirmed |
| **NORMALISED_EVENT** | `InsertEvent.LockAsynEvent` / `LockAsynResponseEvent` / `LockNotifyEvent` (Java) | UPDATE (claim: `EVENT_CLASS_CODE` / `CASCADE_CARRIER_CODE` −2→−1, `LAST_MODIFIED`) | `InsertEvent.java` | ✅ confirmed |
| **NORMALISED_EVENT** | `InsertEvent.UpdateEvent` (Java) | UPDATE (ทั้งแถว) | `InsertEvent.java` | ✅ confirmed |
| **NORMALISED_EVENT** | `adjustment_sms.php` (PHP) | อ่าน + `$stmt->execute(...)` (แก้ event ของ `parent_normalised_event_id`) | decoded: `TABLES: NORMALISED_EVENT`; `$stmt->execute(array($parent_normalised_event_id))` | ⚠️ confirmed table / **operation ต้องอ่านต่อ** |
| **NORMALISED_EVENT** | `maintain_partition.php` (PHP) | **DDL: `ALTER TABLE normalised_event DROP PARTITION … UPDATE GLOBAL INDEXES`** | decoded source | ✅ confirmed |
| **NORMALISED_EVENT_1479 / _1481 / _1481_2** | — | ไม่พบ DML ใน source | grep | ❓ **UNKNOWN** (CLR-039) |
| **HLR_VALIDITY** | `InsertEvent.LogHlrValidity` (Java) | UPDATE … WHERE MSISDN+CODE; ถ้า 0 row → INSERT | `InsertEvent.java` | ✅ confirmed |
| **ATTACH_HISTORY** | `attachhistory_add.php` / `attachhistory_delete.php` (PHP) | INSERT / DELETE | grep DML | ✅ confirmed |
| **SCG** | `WoUtil` (Java) | **DELETE** (121 call sites) | `grep -rli 'delete from SCG'` → `com/png/WoUtil.java` | ✅ confirmed (table = queue) |
| **PCF** | `WoUtil` (Java) | **DELETE** (62 call sites) | `com/png/WoUtil.java` | ✅ confirmed |
| **TM_DOCUMENT_NUMBERS** | `util.jsp` (Java JSP ที่ web root) | INSERT, UPDATE | `legacy/java/cat_wom/util.jsp:287` (`insert into tm_document_numbers …`), `:302` (`update tm_document_numbers`) | ✅ confirmed |
| **ACCOUNT_HISTORY** | `util.jsp` (Java JSP ที่ web root) | INSERT, UPDATE | `util.jsp:489` (`insert into account_history(seqnr,…)`), `:457`/`:475` (UPDATE) | ✅ confirmed |

> 🔎 **ข้อค้นพบเพิ่ม (Phase 3):** `legacy/java/cat_wom/util.jsp` เป็น JSP ที่วางอยู่ **web root** (`/cat_wom/util.jsp`) มี DML + สร้าง JDBC pool — **ไม่ใช่ business service แต่เข้าถึงได้ทาง HTTP** (ต้องยืนยันด้วย access log — CLR-051) และ **ห้ามพอร์ต** เข้าระบบใหม่
| **SEQ** | `getsequence.php` → procedure `GET_NEW_SEQ_VAL_P` | procedure call (อ่าน/เพิ่มค่า) | decoded/grep `GET_NEW_SEQ_VAL_P` | ✅ confirmed (call), object = UNK-016 |
| **PRODUCT_HISTORY** | ไม่พบ DML | — | grep | ❓ master data (อ่านอย่างเดียวจาก app) |
| **REFERENCE_CODE / REFERENCE_TYPE / SERVICE_TYPE / CUSTOMER_NODE_TYPE / MENU / PROFILE_MENU / ATLANTA_OPERATOR / ATLANTA_PROFILE** | ไม่พบ DML จาก app | — | grep | ❓ อาจถูกดูแลด้วยมือ/DBA |
| **BULK_LOAD / BULK_LOAD_COLUMN / BULK_LOAD_FILE** | ไม่พบ DML | — | grep | ❓ NOT_ANALYSED |
| **NORMALISED_EVENT_TEMP** | ไม่พบ DML | — | grep | ❓ staging? |

---

## 3. ตารางสรุป: ใครเขียนตารางสำคัญ

| Table | Java | PHP | DDL/job | **จำนวน writer component** |
|---|---|---|---|---|
| `CUSTOMER` | ❌ | ✅ 2 ตัว (`customer.php`, `process_credit.php`) | ❌ | **2** |
| `SUB_CREDIT_LIMIT` | ✅ 1 (`InsertEvent`) | ❌ | ❌ | **1** |
| `CREDIT_HISTORY` | ❌ | ✅ 1 (`credit.php`) | ❌ | **1** |
| `CREDIT_SEARCH` | ❌ | ✅ 1 (`credit_search.php`) | ❌ | **1** |
| `NORMALISED_EVENT` | ✅ 2 (`InsertEvent`, `WoUtil`? ไม่ใช่) | ✅ 2 (`adjustment_sms`, `maintain_partition`) | ✅ partition DDL | **3 (+DDL)** |
| `PAYMENT` | ❌ | ✅ 2 (`payment.php`, `process_payment.php`) | ❌ | **2** |
| `HLR_VALIDITY` | ✅ 1 | ❌ | ❌ | **1** |
| `SCG` / `PCF` | ✅ 1 (`WoUtil`) | ❌ | ❌ | **1** |
| `ATTACH_HISTORY` | ❌ | ✅ 2 (`add`,`delete`) | ❌ | **2** |

### 3.1 ตารางที่มี **หลาย writer** (ต้องตัดสินก่อน cutover)

| Table | Writer | ความขัดแย้ง |
|---|---|---|
| `CUSTOMER` | `customer.php` (เขียน credit columns ด้วย) + `process_credit.php` (เขียน `auto_credit_limit`) | **สอง UI เขียนคอลัมน์เดียวกัน** — ใครก็ได้ที่แก้ทับ |
| `NORMALISED_EVENT` | Java (`InsertEvent`) + PHP (`adjustment_sms.php`) + DDL job | application เขียนตารางเดียวกับ batch และ DDL |
| `PAYMENT` | `payment.php` + `process_payment.php` | ต้องยืนยันว่าเป็น flow เดียวกันหรือคนละ flow |

---

## 4. Transaction Boundary (ตรวจแล้ว)

| Component | Transaction | หลักฐาน | ความเสี่ยง |
|---|---|---|---|
| `InsertEvent.InsertEvent` | ใช้ `Connection` ที่ส่งเข้ามา (caller ควบคุม commit) | method signature `(Connection connection, MyHashMap)` | ต้องดู caller ว่า commit ที่ไหน |
| `process_credit.php` | **ไม่พบ `beginTransaction`/`commit`/`rollback`** | decoded source | ⚠️ UPDATE `CUSTOMER` + INSERT history + เรียก SOAP โดยไม่มี transaction → **partial state** |
| `customer.php` (JS → `execData.php`) | ต่อ request = 1 statement (ไม่มี transaction ครอบหลายตาราง) | decoded | partial write ถ้าหลาย call |
| `adjustment_sms.php` | ใช้ prepared statement หลายครั้ง, ไม่พบ explicit transaction | decoded | partial |
| `maintain_partition.php` | DDL (implicit commit) | decoded | DDL commit ทันที — ย้อนกลับไม่ได้ |

> 🔎 **ข้อสรุป:** legacy ไม่มี transaction boundary ที่ชัดเจนใน PHP → ระบบใหม่ **ห้ามลอกแบบ** และต้องออกแบบ transaction ใหม่ (แต่ต้องรักษาผลลัพธ์ที่ผู้ใช้เห็น)

---

## 5. Hidden Writers ที่ต้องตรวจเพิ่ม (ห้ามสรุปว่ามี/ไม่มี)

| # | ผู้ต้องสงสัย | ทำไม | วิธีตรวจ |
|---|---|---|---|
| HW-1 | Stored procedures / triggers | ไม่พบใน source แต่ dump มี `MY_NEXTVAL`, `GET_NEW_SEQ_VAL_P` → อาจมี trigger เขียนตาราง | DBA: `DBA_TRIGGERS`, `DBA_SOURCE`, `DBA_DEPENDENCIES` |
| HW-2 | Scheduler jobs (`DBMS_SCHEDULER`) | ไม่พบใน source | DBA |
| HW-3 | Batch script ภายนอก (cron) | ISM-04 ยังไม่ยืนยัน | Ops crontab |
| HW-4 | External app เขียน schema ตรง | Project Owner บอกว่าไม่มี (C2) — ยังไม่ยืนยัน | DBA grants + audit |
| HW-5 | DBA/manual SQL | เป็นไปได้เสมอ | audit log |
| HW-6 | `execData.php` caller ที่ไม่รู้จัก | generic bridge | access log + DB audit |
| HW-7 | Replication/ETL อ่าน-เขียน | ไม่พบ | DBA |

---

## 6. Ownership Transfer Plan (ข้อเสนอ — ต้องอนุมัติ)

| ขั้น | สิ่งที่ต้องทำ | เกณฑ์ผ่าน |
|---|---|---|
| T-1 | ระบุ writer ทั้งหมดต่อตาราง (เอกสารนี้ + DBA audit) | ครบ 100% ของตารางใน scope |
| T-2 | ตัดสิน CAP/WO/RD/TX ต่อตาราง | business + architect อนุมัติ |
| T-3 | เปลี่ยน DB privilege จริง (grant/revoke) | DBA ดำเนินการ + บันทึก |
| T-4 | ปิด write path ของ legacy (โค้ด/route) | legacy ไม่สามารถเขียนได้จริง |
| T-5 | reconciliation = 0 diff | job ยืนยัน |
| T-6 | rollback ที่ทดสอบแล้ว | checklist |

> ❗ **ห้ามเริ่ม T-3/T-4 ก่อน T-2 อนุมัติ** — การถอด write โดยไม่มี owner ใหม่ = data loss

---

## 7. Open Items

| ID | เรื่อง | Owner |
|---|---|---|
| CLR-015 | business owner ของแต่ละตาราง | Business Owner + DBA |
| CLR-032 | owner ของ `CUSTOMER` | Business + Architect |
| CLR-039 | `NORMALISED_EVENT_1479/1481*` | DBA |
| CLR-048 | `SCG`/`PCF` เป็น table หรือ synonym | DBA |
| CLR-055 | event ที่ค้าง `-1` | DBA + Ops |
| CLR-056 | DB audit/trigger/scheduler ที่มีอยู่ (**ใหม่**) | DBA |
| CLR-057 | ใครดูแล master data (`REFERENCE_*`, `SERVICE_TYPE`) (**ใหม่**) | Business + DBA |

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | ระบุว่า component ใดเขียน/อ่านตารางใดใน `CAT_RTC_OM` |
| **Scope** | 20 ตารางที่มี app DML จาก source |
| **Evidence / Source** | grep DML ใน Java/PHP/JSP + decoded PHP |
| **Decision / Recommendation** | multi-writer 4 ตาราง; hidden writer 7 ตารางต้องยืนยันกับ DBA |
| **Open Questions** | CLR-056 (trigger/job/grant), CLR-048 |
| **Risks** | hidden writer ไม่ถูกพบ → dual write โดยไม่รู้ |
| **Acceptance Criteria** | ทุกตารางมี writer list + หลักฐาน; hidden writer ยืนยันหรือระบุ UNKNOWN |
| **Related Documents** | `credit-data-lineage-and-source-of-truth.md`, `table-to-module-ownership-matrix.md`, ADR-020 |
