# Document Consistency Report — Phase 2 Review

> รอบ: Architecture Review / Blueprint Correction (2026-12-01)
> ผลลัพธ์สุดท้ายของรอบนี้: **BLUEPRINT_READY_FOR_HUMAN_REVIEW** (ไม่ใช่ IMPLEMENTATION_APPROVED)

---

## 1. ขอบเขตการตรวจ

| ตรวจ | วิธี |
|---|---|
| ADR ↔ baseline ↔ เอกสารประกอบ | grep คำสำคัญ + อ่าน cross-reference |
| ลิงก์ภายใน | script ตรวจทุก markdown link (relative) |
| ข้อความภาษาต่างประเทศตกค้าง | regex CJK |
| ข้อความที่ขัดกับ decision ใหม่ | grep "Oracle" + "POC", "OIDC", "COMPATIBLE", "APPROVED" |
| legacy ไม่ถูกแก้ | `git status -- legacy` |
| assumption ที่ถูกเขียนเป็น fact | ตรวจคำว่า "ยืนยันแล้ว/VERIFIED" เทียบกับหลักฐาน |

---

## 2. การเปลี่ยนแปลงที่ทำให้สอดคล้อง (Correction Log)

| # | เรื่อง | เดิม | ใหม่ | ไฟล์ |
|---|---|---|---|---|
| X-01 | Spring Boot/Java version | "4.2.x + Java 25" = ข้อสรุป | **CANDIDATE + spike** (S-1…S-8) | `adr/ADR-003`, baseline §2 |
| X-02 | POC database | PostgreSQL = ข้อสรุป | **CANDIDATE** + เกณฑ์ finalize | `adr/ADR-004`, `database/poc-database-evaluation.md`, baseline |
| X-03 | POC scope | Credit read-only slice | **Full CRUD + synthetic data** | `credit-poc-specification.md`, `roadmap/roadmap.md` |
| X-04 | Transaction logging storage | ระบุ Oracle `AUD_BUSINESS_CHANGE` | **ไม่ commit storage**, ตารางเทียบ 5 ทางเลือก | `adr/ADR-006`, `security/transaction-logging-architecture.md` |
| X-05 | Authentication | OIDC ใช้ทุกช่องทาง | **OIDC+BFF = Web UI เท่านั้น**; external API คงเดิม | `adr/ADR-007`, `security/authentication-architecture.md`, `05/05` |
| X-06 | Legacy API | ไม่มีนโยบาย compatibility | **ADR-015 contract freeze + compatibility layer + inventory** | `adr/ADR-015`, `api/*` |
| X-07 | Ownership | "table-level ownership" (มิติเดียว) | **4 มิติ (CAP/WO/RD/TX)** + column-level analysis | `adr/ADR-009`, `database/table-to-module-ownership-matrix.md` |
| X-08 | `CUSTOMER` ownership | ถูกอนุมานว่าเป็นของ credit | **OPEN (CLR-032/CLR-040)** + 4 ทางเลือก | ADR-009 §3, ownership matrix §2 |
| X-09 | Oracle version | "12.2+ (UNK)" | **12.2.0.1 EE (จาก dump header)** + ยังต้องยืนยัน production | `database/sql-compatibility-matrix.md` §0.1, DBA package |
| X-10 | Oracle test env | "จะได้ใช้" | **NOT ASSUMED** + DBA request package | `database/oracle-dba-request-package.md` |
| X-11 | Database compatibility | กระจัดกระจายใน SQL matrix | **ADR-013 + levels C0–C4 + สถานะ NOT_TESTED** | `adr/ADR-013`, `database/sql-compatibility-matrix.md` |
| X-12 | Sprint readiness | ไม่มี | **Gate A–F checklist** | `roadmap/sprint-readiness-checklist.md` |
| X-13 | PK ใน legacy | เอกสารเดิมสรุปว่า "ไม่มี PK/FK" | **พบ PK 5 ตาราง** (ชื่อระบบ `SYS_C…`) — ต้องแก้ความเข้าใจ | report นี้ §4 |

---

## 3. ผลการตรวจตาม Validation Requirements

| # | เงื่อนไข | ผล | หลักฐาน |
|---|---|---|---|
| V-1 | approved decisions สอดคล้องทุกเอกสาร | ✅ | §2 + link check 0 broken |
| V-2 | POC ไม่เชื่อมต่อ Legacy Oracle | ✅ | ADR-004 P-2, `poc-isolation-check`, E-1…E-3 |
| V-3 | Oracle = production target | ✅ | ADR-004 P-4, baseline P-05 |
| V-4 | new tables/indexes ต้องอนุมัติ | ✅ | approval process C0–C3 + baseline §3 |
| V-5 | OIDC+BFF เฉพาะ Web UI | ✅ | ADR-007 §1–2, security §0 |
| V-6 | external REST contract preserved | ✅ (นโยบาย) / 🟡 (ยังไม่มี test) | ADR-015, `api/03` |
| V-7 | external API auth preserved | ✅ (นโยบาย) / ⛔ (ยังไม่รู้กลไกจริง — CLR-034) | ADR-007 §3 |
| V-8 | inventory ครอบ endpoint ที่พบ | ✅ 11 REST path + 7 SOAP (PHP) + 44 Axis + 4 JWS + ~120 UI | `api/01` |
| V-9 | Credit POC = synthetic + isolated | ✅ | `credit-poc-specification.md` §3 |
| V-10 | `CUSTOMER` ambiguity ไม่ถูกซ่อน | ✅ | ADR-009 §3 + matrix §2 + CLR-032/040 |
| V-11 | ไม่มี assumption เป็น fact | ✅ | ทุกหัวข้อมีสถานะ VERIFIED / UNVERIFIED / BLOCKED |
| V-12 | ไม่แก้ production code / legacy | ✅ | `git status -- legacy` = 0 |

---

## 4. ข้อค้นพบที่แก้ความเข้าใจเดิม (Important Corrections)

| # | สิ่งที่เคยเชื่อ | หลักฐานใหม่ | ผล |
|---|---|---|---|
| F-1 | legacy ไม่มี REST API (มีแต่ SOAP + SQL bridge) | `query_validity_rs.php` (JSON, GET/POST/PUT/DELETE), `simota_ws.php` (path-based `/api/ocsimota/...`) | ต้องมี contract freeze กับ REST จริง |
| F-2 | legacy มี authentication บางรูปแบบ | ไม่พบ `Authorization`/API key/Bearer ใน entry point ใด ๆ | external API = **ไม่มี auth** → CLR-034 |
| F-3 | HTTP status สื่อผลลัพธ์ | `$statusCode` ถูกคำนวณแต่ไม่ถูกใช้ → **200 เสมอ** | ต้อง preserve |
| F-4 | bridge คืน JSON | คืน **JavaScript source** (`var table = new Array()`) | ต้องมี writer แยก |
| F-5 | SQL bridge ใช้ Oracle syntax | พบ `SELECT TOP 100`, `SELECT @@IDENTITY` | อาจเป็น dead code/ported จาก DB อื่น (CLR-036) |
| F-6 | schema ไม่มี PK | พบ PK 5 ตาราง (`SYS_C00213607`, `SYS_C00213628`, `P_REFERENCE_TYPE`, `P_SEQUENCE`, `P_SERVICE_TYPE`) | ต้องแก้ `06-database/02-keys-and-constraints.md` |
| F-7 | credit อยู่ใน `CUSTOMER` | พบ `SUB_CREDIT_LIMIT` (PRIMARY_IDENTITY, CREDIT_LIMIT_TYPE, AMOUNT) | แหล่งความจริงซ้ำสองที่ (CLR-040) |
| F-8 | `CREDIT_LIMIT_TYPE` เป็น NUMBER | ใน `SUB_CREDIT_LIMIT` เป็น **VARCHAR2(50)** | ต้องมี mapping (CLR-003) |
| F-9 | Oracle version ไม่ทราบ | dump header = **12.2.0.1 EE** | ใช้เป็น baseline (ยังต้องยืนยัน production) |
| F-10 | `getsequence.php` เรียก procedure | `GET_NEW_SEQ_VAL_P ?,?` (bind 2 params) | ต้องยืนยันว่ามีใน DB (UNK-016) |

---

## 5. ความขัดแย้งที่ยังเหลือ (ไม่แก้เงียบ — บันทึกไว้)

| # | ความขัดแย้ง | ทางออกที่เสนอ | สถานะ |
|---|---|---|---|
| K-1 | `05-architecture/03` ระบุ deployment เดียว; ADR-002 ระบุแยก | แก้ 05/03 แล้ว (revised) | ✅ resolved |
| K-2 | `07-operations/01` roadmap เดิม vs `08/roadmap` | 07/01 เป็น pointer | ✅ resolved |
| K-3 | `docs/01-discovery` ระบุ "120 modules" แต่ไม่มีรายละเอียด consumer | inventory v1 + CLR-036 | 🟡 OPEN |
| K-4 | `06-database` กล่าวว่าไม่มี PK/FK | พบ PK 5 ตาราง | ⚠️ ต้องแก้เอกสาร 06 (งานถัดไป) |
| K-5 | ADR-005 (broker) ยัง OPEN แต่ roadmap Phase 3 อ้างถึง | outbox interim + benchmark sprint 3.5 | 🟡 OPEN |
| K-6 | `simota_ws.php` เป็น stub แต่ถูกจัดเป็น "API" | CLR-037 ก่อน port | 🟡 OPEN |

---

## 6. สิ่งที่ **ยังไม่ทำ** ในรอบนี้ (โดยเจตนา)

| # | ไม่ทำ | เหตุผล |
|---|---|---|
| 1 | เขียน production code | ข้อกำหนดงาน |
| 2 | Sprint 0 implementation | ต้องรอ approval |
| 3 | production migration script | ข้อกำหนดงาน |
| 4 | เรียก legacy/production API จริงเพื่อเก็บ fixture | ต้องมี reference env + approval |
| 5 | แก้ `06-database/02-keys-and-constraints.md` | อยู่นอกขอบเขตไฟล์ที่อนุญาตให้แก้ในรอบนี้ → บันทึกเป็น K-4 + งานถัดไป |
| 6 | เลือก Boot version / POC engine / logging storage | ต้องมีหลักฐาน (spike/benchmark) |

---

## 7. สรุปสถานะ

```
BLUEPRINT_READY_FOR_HUMAN_REVIEW
```

| เกณฑ์ | สถานะ |
|---|---|
| เอกสารสอดคล้องกัน (link 0 broken) | ✅ |
| ไม่มี decision เปลี่ยนแบบเงียบ | ✅ (บันทึกใน §2) |
| ทุก unknown ถูกบันทึกเป็น CLR/UNK | ✅ |
| ไม่แตะ legacy/production | ✅ |
| พร้อมให้มนุษย์ตรวจ + อนุมัติ | ✅ |

**ยังไม่พร้อมสำหรับ implementation** จนกว่า: (1) อนุมัติ Blueprint, (2) spike Boot/Java เสร็จ, (3) ได้ Oracle sandbox, (4) ปิด CLR blocking (032/034/036/040)
