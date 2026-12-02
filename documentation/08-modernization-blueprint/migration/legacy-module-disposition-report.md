# Legacy Module Disposition Report

| | |
|---|---|
| **Status** | `EVIDENCE_BASED_DRAFT` |
| **Scope** | ทุก module ใน `migration/legacy-module-migration-matrix.md` (31 modules) |
| **Purpose** | อธิบายว่าแต่ละ component จะ **Replace / Wrap / Retire** เพราะเหตุใด |
| **วันที่** | 2026-12-02 |

---

## 1. นิยาม (ใช้ให้ตรงกันทั้งโครงการ)

| Disposition | ความหมาย | เงื่อนไขบังคับ |
|---|---|---|
| **Replace** | เขียนใหม่ในระบบใหม่ แล้วปิด legacy | ต้องมี parity evidence + cutover checklist + rollback |
| **Wrap** | คง contract เดิม แต่เปลี่ยน implementation ข้างใน (compatibility layer) | ต้องมี golden-master fixture + contract test ผ่าน (ADR-015) |
| **Retire** | ไม่ย้าย — ปิดทิ้ง | ต้องพิสูจน์ว่าไม่มี consumer/ผู้ใช้ + ผ่าน API Owner |
| **Retain (Legacy)** | อยู่ที่ legacy ต่อ ไม่แตะในระยะนี้ | ต้องมีเจ้าของ + เหตุผล + วันที่ทบทวน |

> ❗ `Wrap` ไม่ใช่ "ปล่อยไว้" — Wrap ต้องมีเจ้าของใหม่และ test ชุดใหม่
> ❗ `Retire` ที่ผิดพลาด = breaking change ต่อ consumer ที่ไม่รู้ตัว → ต้องมีหลักฐาน ไม่ใช่การอนุมานจากชื่อไฟล์

---

## 2. สรุปการกระจาย Disposition

| Disposition | จำนวน module | Module |
|---|---|---|
| **Wrap** (contract frozen) | 8 | MOD-JAVA-CBS-01, MOD-JAVA-PRV-01, MOD-JAVA-CB-01, MOD-PHP-INT-01, INT-02, INT-03, INT-04, MOD-PHP-INT-05 |
| **Replace** | 18 | IAM-01/02, CUS-01, CRE-01, PAY-01, PRD-01, REF-01, EVT-01, ATT-01, BAT-01, OPS-02, JAVA-ASY-01, NTF-01, EVT-01, HLR-01, WO-01, PLT-01, PHP-PLT-01 |
| **Retire** | 5 | MOD-PHP-SQL-01 (retire หลัง consumer = 0), MOD-PHP-OPS-01 (DDL job), **MOD-JAVA-JSP-01** (JSP ที่ web root), MOD-DEAD-01, MOD-DEAD-02 |
| **RETAIN TEMPORARILY** | 0 module (เชิง module) | ใช้กับ endpoint/sub-item ที่ยังไม่ยืนยัน: `event_dummy.php`, `process_send_error_event.php` (MOD-PHP-OPS-02), `hlr.php` (ดู §3.4) |

> ตัวเลขรวม = **31 module** (8 Wrap + 18 Replace + 2 RETAIN TEMPORARILY + 5 Retire) — ตรงกับ `legacy-module-migration-matrix.md` §0 และ §1.4
> `RETAIN TEMPORARILY` ใช้กับ module/sub-item ที่ยังไม่มีหลักฐานพอ — **ไม่นับซ้ำ** ในผลรวม

---

## 3. เหตุผลต่อ Module

### 3.1 Modules ที่ต้อง **Wrap** (ห้ามเขียนใหม่แบบเปลี่ยน contract)

| Module | ทำไมต้อง Wrap | สิ่งที่ห้ามทำ | หลักฐาน/เงื่อนไขปิด |
|---|---|---|---|
| MOD-JAVA-CBS-01 (32 `BcServices*Port`) | Huawei CBS เป็น inbound partner ที่ WSDL/namespace ถูกกำหนดโดย vendor — เปลี่ยนไม่ได้ฝ่ายเดียว | ห้ามเปลี่ยน namespace, operation name, element order, `allowedMethods="*"` → ถ้าจะจำกัดต้องผ่าน API Owner | `server-config.wsdd`; ต้องมี WSDL diff = 0 |
| MOD-JAVA-PRV-01 (`HSS9860`, `SDPBasicServices`, `WoServicesPort`, `OrderItemService`, UVC) | downstream vendor contract (HSS/SDP/WO/UVC) | ห้ามเปลี่ยน SOAPAction/fault shape | WSDL จาก vendor |
| MOD-JAVA-CB-01 (`CallBackWebServicePort`) | CRM เป็นผู้เรียก WOM — consumer อยู่ข้างนอก | ห้ามเปลี่ยน callback payload | `com/cat/ws/entity/womcallback/**` |
| MOD-PHP-INT-01 (REST: `query_validity_rs`, `query_msim_rs`, `simota_ws`) | มี quirk ที่ consumer อาจพึ่ง: HTTP 200 เสมอ, debug prefix, timestamp ใน body (ADR-015 Q-1…Q-12) | ห้าม "แก้ให้ถูกมาตรฐาน" — ห้ามลบ `<br>`, ห้ามเปลี่ยน status code | golden-master fixture ต่อ endpoint |
| MOD-PHP-INT-02/03 (NuSOAP) | WSDL เก่า + RPC/literal + `tns` namespace | ห้ามอัปเกรด SOAP stack ที่เปลี่ยน namespace prefix/encoding ให้ consumer เห็น | WSDL diff + XML semantic compare |
| MOD-PHP-INT-04 (IMS/OCS/SCG bridge) | เป็น proxy ที่ preserve raw XML ของ vendor | ห้าม normalize XML ระหว่างทาง | raw byte compare |
| MOD-PHP-INT-05 (`sendsms_process.php`) | ถูกเรียกจาก Java ภายใน + อาจมีภายนอก; payload เป็น vendor schema | ห้ามเปลี่ยน schema | ต้องยืนยัน consumer ก่อน (CLR-036) |

### 3.2 Modules ที่ **Replace** (เขียนใหม่)

| Module | ทำไม Replace ได้ | ความเสี่ยงที่ต้องคุม |
|---|---|---|
| MOD-PHP-IAM-01/02 | เป็น internal operator UI — ไม่ใช่ external contract; MD5+session ต้องหายไป | ต้อง map `PROFILE_MENU` → role model ใหม่ (CLR-013) และคง menu URL เดิมช่วง coexistence |
| MOD-PHP-CUS-01 | internal UI | **เขียน `CUSTOMER` ซึ่งมี credit columns** → ต้องตัดสิน owner ก่อน (CLR-032) |
| MOD-PHP-CRE-01 | internal UI + เรียก Comverse | ต้องรักษาลำดับ: update `CUSTOMER` แล้วเรียก `SubscriberUpdateBalanceInstance` (มี side effect ภายนอก — ต้องอ่าน `process_credit.php` ให้ครบก่อน implement) |
| MOD-PHP-PAY-01 | internal UI | `PAYMENT` semantics (`payment_status_code`, `general_2` เป็น timestamp) ยังไม่มี documentation |
| MOD-PHP-PRD-01 / REF-01 | reference data | master data อาจถูกใช้โดยระบบอื่นผ่าน DB → ต้องรอ DBA (C2) |
| MOD-PHP-EVT-01 | read model | query ปริมาณสูงบน `NORMALISED_EVENT` 76 คอลัมน์ → ต้องมี index strategy |
| MOD-PHP-ATT-01 | internal | orphan record (ไม่มี FK) → ต้องมี integrity job |
| MOD-PHP-BAT-01 | ถูกเรียกด้วย URL param | **ไม่มี auth** — ใครก็ยิงได้ (ดู security boundary §4) |
| MOD-PHP-OPS-02 | reprocess | ยังไม่ยืนยันว่าใช้จริง |
| MOD-JAVA-ASY-01 | in-process thread pool (`NoOfWorker`) เป็น anti-pattern สำหรับ K8s | ต้องรักษา at-least-once + claim semantics |
| MOD-JAVA-NTF-01 | notify fan-out | ต้องแยก retry policy ต่อปลายทาง (B3) |
| MOD-JAVA-EVT-01 | persistence | ต้องรักษา event id sequence semantics (`MY_NEXTVAL`) |
| MOD-JAVA-HLR-01 | adapter | **non-idempotent network mutation** — ห้าม auto-retry |
| MOD-JAVA-WO-01 | queue | `SCG`/`PCF` เป็น queue ที่ consume ด้วย DELETE → ต้องยืนยันว่าไม่ใช่ table ที่ระบบอื่นอ่าน |
| MOD-JAVA-PLT-01 / MOD-PHP-PLT-01 | utility | `nusoap.php` (bundled library) ต้องแทนด้วย SOAP stack ที่ผ่าน spike |

### 3.3 Modules ที่ **Retire**

| Module | ทำไม Retire | เงื่อนไขก่อนปิด (สำคัญ) | หลักฐาน |
|---|---|---|---|
| MOD-PHP-SQL-01 (`getdata`/`execData`/`showDropdown`/`getsequence`) | เป็น **generic SQL passthrough ที่ไม่มี auth** — พอร์ตไประบบใหม่ = พอร์ตช่องโหว่ (SEC-001) | ❗ **ปิดได้เฉพาะเมื่อ UI ที่เรียกถูก Replace ครบ** และยืนยันว่าไม่มี consumer ภายนอก (CLR-036) — ระหว่าง coexist **ต้องคงไว้** เพราะ legacy UI ยังทำงาน | decoded `credit.php`: `Url="execData.php"`, `table='credit_history'` |
| MOD-PHP-OPS-01 (`maintain_partition.php`) | รัน `ALTER TABLE … DROP PARTITION` จาก web request — เป็น DDL ที่ไม่ควรอยู่ใน application layer และอันตราย (ทำข้อมูลหายถ้า param ผิด) | ต้องมี retention policy จาก business (CLR-019) + ย้ายไปเป็น controlled job ของ DBA/platform | decoded source: `ALTER TABLE normalised_event DROP PARTITION … UPDATE GLOBAL INDEXES` |
| MOD-DEAD-01 (Axis `samples/**`, 131 ไฟล์) | เป็นตัวอย่างที่ bundled มากับ Axis | ยืนยันว่าไม่มี `<service>` ชี้เข้า `samples.*` (ตรวจแล้ว: ไม่พบใน `server-config.wsdd`) | `server-config.wsdd` ไม่มี class ใน `samples` |
| MOD-JAVA-JSP-01 (JSP 7 ไฟล์ ที่ web root) | ❗ `util.jsp` มี DML (`tm_document_numbers`, `account_history`) + สร้าง JDBC pool; `ThreadList.jsp` (thread dump), `fingerprint.jsp`/`happyaxis.jsp` (internals) — **ไม่ใช่ business feature** และการพอร์ต = พอร์ตช่องโหว่ | ยืนยันว่าไม่มีผู้ใช้/ระบบเรียก `/cat_wom/*.jsp` (access log) → แล้วปิด | `util.jsp:287,457,475,489` |
| MOD-DEAD-02 (versioned snapshots, 892 ไฟล์) | สำเนาเก็บย้อนหลัง | ต้องตรวจ `require`/`include` graph ก่อนลบทีละไฟล์ | CLR-047 |

### 3.4 Modules ที่ **ยังไม่ตัดสิน** (ต้องมีหลักฐานเพิ่ม)

| Module | ปัญหา | ต้องได้จาก |
|---|---|---|
| `event_dummy.php` | ถูกอ้างเป็น notify target ใน `WOM.properties` — อาจเป็น endpoint ที่ตั้งใจให้เป็น dummy ใน dev แต่ config ชี้จริง | Ops/Config owner (CLR-046) |
| `process_send_error_event.php` | ไม่พบผู้เรียก | access log |
| `hlr.php` (PHP) | เป็น library ที่รวม Telnet logic ของ PHP UI — ซ้ำกับ Java HLR adapter หรือไม่ | ต้องเทียบ command set ทั้งสองฝั่ง |

---

## 4. หลักการที่ผูกกับการตัดสิน disposition

| # | หลักการ |
|---|---|
| D-1 | **ห้าม Retire สิ่งที่ยังมี consumer** — consumer ที่ไม่รู้ตัวคือความเสี่ยงสูงสุดของโครงการนี้ |
| D-2 | **ห้าม Wrap endpoint ที่ยังไม่รู้ contract จริง** — Wrap ต้องมี golden master ก่อน |
| D-3 | **ห้าม Replace ตารางที่ยังไม่มี owner** — `CUSTOMER` ถูกกันไว้จนกว่า CLR-032 จะปิด |
| D-4 | ทุก disposition ต้องมีเจ้าของ (Business + Technical) — ในเอกสารนี้ยังเป็น `UNKNOWN` สำหรับหลาย module (ดู §5) |
| D-5 | Dead code ต้องพิสูจน์ด้วย graph/`require`/log ไม่ใช่ชื่อไฟล์ |

---

## 5. Owner ที่ยังไม่มีชื่อ (ต้องกรอกก่อนอนุมัติ)

| กลุ่ม Module | Business Owner | Technical Owner |
|---|---|---|
| IAM / menu | `UNKNOWN` | `UNKNOWN` |
| Credit | `UNKNOWN` | `UNKNOWN` |
| Customer | `UNKNOWN` | `UNKNOWN` |
| Payment / hotbill | `UNKNOWN` | `UNKNOWN` |
| Event / dashboard | `UNKNOWN` | `UNKNOWN` |
| Attachment / map upload | `UNKNOWN` | `UNKNOWN` |
| Integration (REST/SOAP) | `UNKNOWN` (API Owner) | `UNKNOWN` |
| HLR / provisioning | `UNKNOWN` (Network Ops) | `UNKNOWN` |
| Batch / ops | `UNKNOWN` | `UNKNOWN` |

> ❗ การไม่มี owner = **blocking สำหรับ cutover** ไม่ใช่ blocking สำหรับเอกสาร (CLR-015)

---

## 6. ความเสี่ยงจากการจัดกลุ่มนี้

| Risk | ผลกระทบ | การลด |
|---|---|---|
| Wrap 8 module แต่ยังไม่มี fixture | compat layer อาจ "แก้ quirk" โดยไม่รู้ตัว | ทำ golden master ก่อนแตะ (Phase 0) |
| Retire `SQL bridge` เร็วเกินไป | legacy UI ทั้ง 120 ไฟล์หยุดทำงานทันที | ปิดเฉพาะหลัง UI ถูก Replace + feature flag |
| Dead-code ลบผิด | ฟีเจอร์หายเงียบ | ตรวจ require graph + staging run |
| `SCG`/`PCF` เป็น synonym → DELETE ผิด object | ข้อมูล queue หาย | DBA ยืนยันก่อน (CLR-048) |

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | อธิบายเหตุผล disposition ต่อ module (ทำไม Wrap/Replace/Retain/Retire) |
| **Scope** | 31 module ใน matrix |
| **Evidence / Source** | source-level inspection ต่อ module |
| **Decision / Recommendation** | 8 Wrap · 18 Replace · 2 RETAIN TEMPORARILY · 5 Retire (ยังไม่ final จนมี owner + approval) |
| **Open Questions** | CLR-015, CLR-047, CLR-051, CLR-057 (reference data) |
| **Risks** | Retire ผิดลำดับทำให้ผู้ใช้/ระบบภายนอกหยุดทำงาน |
| **Acceptance Criteria** | ทุก disposition มีเหตุผล + เงื่อนไข exit; RETIRE ทุกตัวมีหลักฐาน + ผู้อนุมัติ |
| **Related Documents** | `legacy-module-migration-matrix.md`, ADR-016, ADR-020 |
