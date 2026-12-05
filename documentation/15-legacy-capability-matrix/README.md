# Legacy Capability Inventory & Gap Assessment

สถานะ: **evidence-based baseline, ยังไม่ใช่ compatibility sign-off**. เอกสารชุดนี้เทียบสิ่งที่ตรวจพบใน `legacy/` กับ implementation ปัจจุบันใน `apps/` โดยผูกข้อสรุปกับ path, symbol, schema, page หรือ test ที่ระบุได้.

## ขอบเขตและวิธีทำ

- ใช้ source และเอกสารที่อยู่ใน working tree ณ 2026-12-05; ไม่แก้ไขหรือ execute legacy application และไม่แตะ Oracle.
- อ่าน inventory เดิมใน `documentation/01-discovery`, `02-reverse-engineering`, `06-database`, `09-wom-ui-mockup`, `10-wom-backend`, `11-api-documentation-analysis`, `13-e2e-stabilization`, `14-reliable-order-processing` แล้วเทียบกับ source จริงที่เอกสารชี้.
- อ่านต้นฉบับ `legacy/document/WOMAPIspecificationTraining.v.0.1_30102020.pdf` (154 หน้า) และ `TESTCASE_MML_CREATESUB_20260611_TB_WOM.xlsx` (1 sheet) ผ่าน coverage ที่บันทึกไว้ใน [document inventory](../11-api-documentation-analysis/document-inventory.md). XLSX มีข้อมูล SIT/MSISDN/IMSI/OrderId/password: ไม่ทำสำเนาค่าลงเอกสาร.
- `legacy/sql/ATLANTA_OPERATOR.sql`, `NORMALISED_EVENT.sql`, `CAT_RTC_OM.sql` เป็นหลักฐาน Oracle SQL ที่มีใน repo. ไม่อนุมานว่าเป็น production-complete schema.
- ตัวเลขเป็น file/object counts ตามรายการที่ตรวจและเอกสารอ้างอิง. แยกจำนวน screenshots, PHP module candidates, Axis services และ API endpoints เพราะไม่ใช่จำนวน “screens” หรือ “APIs” ประเภทเดียวกัน.
- Trail CLI และ Trail MCP ใช้งานไม่ได้ใน environment นี้; อ่าน `.trail/cache/INDEX.md` และ `.trail/learnings/` ที่มีแทน.

## ความหมายสถานะ

| สถานะ | ใช้เมื่อ |
|---|---|
| `NOT_ANALYZED` | ยังไม่มีการตรวจหลักฐานเพียงพอ |
| `LEGACY_CONFIRMED` | พบพฤติกรรม/โครงสร้างใน legacy source, SQL หรือเอกสารอ้างหน้าได้ |
| `DESIGNED` | มี design/contract ฝั่งใหม่ แต่ยังไม่ implement |
| `IMPLEMENTED` | พบ code/migration/UI ที่ทำความสามารถได้ โดยยังไม่กล่าวถึงระดับทดสอบ |
| `UNIT_TESTED` | test unit ครอบคลุม logic ที่ระบุ |
| `INTEGRATION_TESTED` | test เชื่อมหลายชั้นหรือ dependency ใน test environment |
| `SIT_VERIFIED` | มีผลทดสอบใน SIT ที่ trace กลับไปยัง capability และ dataset ได้ |
| `COMPATIBILITY_VERIFIED` | ผล observable ตรงกับ legacy behavior/contract ที่เจ้าของอนุมัติ และหลักฐานเทียบซ้ำได้ |
| `NEED_CLARIFICATION` | หลักฐานขาด/ขัดแย้ง จึงยังตัดสิน behavior ไม่ได้ |
| `NOT_IN_SCOPE` | ไม่มีใน scope implementation ปัจจุบันโดยเจตนา |

สถานะเป็นระดับความสามารถรายรายการ; ความสามารถเดียวอาจมี legacy confirmed แต่ modernized need clarification. `COMPATIBILITY_VERIFIED` ต้องมี approved contract/behavior และการเทียบผลจริง. Unit, mock, local E2E หรือหน้าตาคล้ายกันเพียงอย่างเดียวไม่เพียงพอ.

## ชนิดหลักฐาน

ใช้ `LEGACY_SOURCE`, `LEGACY_SQL`, `LEGACY_DOCUMENT`, `LEGACY_SCREENSHOT`, `LEGACY_API_CONTRACT`, `MODERN_SOURCE`, `MODERN_DATABASE`, `MODERN_API`, `MODERN_UI`, `AUTOMATED_TEST`, `MANUAL_TEST`, `SIT_EVIDENCE`. ทุก record ใน matrix ต้องมี repo-relative path และ symbol/table/endpoint/page เมื่อมี. `SIT_EVIDENCE` ใช้เฉพาะเมื่อพบผล SIT ที่สอดคล้อง; ไฟล์ testcase ที่มีอยู่เป็น input artifact ไม่ใช่หลักฐานว่า POC ผ่าน SIT.

## ข้อจำกัดหลัก

มี 29 ภาพหน้าจอ (`legacy/ui/1.png`–`30.png`, ไม่มี 26) แต่ไม่ยืนยันว่าเป็น 29 หน้าจอที่ครบถ้วน. PHP มี 120 distinct module names ตาม inventory เดิม ไม่เท่ากับจำนวน REST endpoint. เอกสาร SOAP เป็น training spec V0.1 ไม่ได้รับการยืนยันว่าเป็น production contract ปัจจุบัน. Oracle dump ไม่แสดง view/procedure/trigger/sequence ครบ; `normalised_event_v` ถูกอ้างจาก PHP แต่ไม่พบใน dump. ดูรายละเอียดและข้อยกเว้นในเอกสารย่อย.

## สรุปจาก inventory ที่เข้าถึงได้

| ตัวชี้วัด | จำนวน/ผลที่พบ | วิธีนับและข้อจำกัด |
|---|---|---|
| Legacy modules | 14 functional module groups (M-01…M-14); 120 distinct PHP module names ใน inventory ก่อนหน้า | ไม่ใช่ deployable services; Java มี 7 functional groups ในเอกสารนี้ |
| Screens | 29 supplied screenshots | จำนวน unique/production screens ยังไม่ยืนยัน |
| API candidates | 26 endpoints ใน training catalog; 44 service entries ใน Java WSDD; 120 PHP module names | คนละชุด/คนละชนิด ห้ามบวกเป็นยอด APIs เดียว |
| Database | 29 application table names in prior inventory; 28 application table definitions + `TOAD_PLAN_TABLE` found in supplied SQL | `ATLANTA_GROUP` is referenced but missing DDL; view/procedure/function/trigger/Oracle sequence DDL found = 0; `normalised_event_v` referenced but definition missing |
| External integrations | 11 system groups / 17 endpoint families ในเดิม | บางรายการเป็น inferred/owner ยังไม่ยืนยัน |
| Legacy workers | 3 Java poll/thread loops | PHP bulk/report/file flows เพิ่มเติม; OS/Oracle scheduler inventory ไม่ครบ |
| Modernized implemented scope | Event read/query; reference CRUD; profile/menu/user; audit; technical order/outbox; worker; mock SOAP | Functional groups มี implementation; ไม่เท่ากับ legacy parity |
| Compatibility verified | **0** | ไม่มี approved legacy baseline + observable comparison/SIT evidence |
| Open questions in this package | 17 new cross-cutting questions | Existing `API-DOC-CLR-*`, `BACKEND-CLR-*`, `INT-CLR-*`, `UNK-*` ยังคงอยู่ |
| Prioritized gaps | P0 5 · P1 6 · P2 4 · P3 1 | Includes modern Order API/BFF authorization gate; provisional ratings in [risk register](12-gap-and-risk-register.md) |

Sprint 16 owner/security/Event/contract evidence is tracked in [evidence and security](../16-evidence-and-security/README.md) and [Event compatibility](../17-event-compatibility/README.md).

These counts are based on accessible repository artifacts and pre-existing inventories. Because the Legacy tree has dated copies, generated stubs and repeated SQL dumps, the counts describe the stated counting unit, not current production deployment.

## Deliverables

1. [Legacy modules](01-legacy-module-inventory.md)
2. [Legacy screens & workflows](02-legacy-screen-inventory.md)
3. [Legacy API inventory](03-legacy-api-inventory.md)
4. [Legacy database objects](04-legacy-database-inventory.md)
5. [Modernized capability inventory](05-modernized-capability-inventory.md)
6. [Main comparison matrix](06-legacy-modernization-matrix.md)
7. [API compatibility matrix](07-api-compatibility-matrix.md)
8. [Database mapping](08-database-mapping-matrix.md)
9. [Integration dependency map](09-integration-dependency-map.md)
10. [Batch & worker inventory](10-batch-and-worker-inventory.md)
11. [Test coverage](11-test-coverage-matrix.md)
12. [Gap & risk register](12-gap-and-risk-register.md)
13. [Open questions](13-need-clarification.md)
14. [Evidence-based roadmap](14-modernization-roadmap.md)
