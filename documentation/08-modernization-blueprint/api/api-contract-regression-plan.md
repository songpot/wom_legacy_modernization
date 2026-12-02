# API Contract Regression Plan

| | |
|---|---|
| **Purpose** | แผนดำเนินการ (execution plan) สำหรับพิสูจน์ว่า new implementation ให้ผลเหมือน legacy ในระดับที่ consumer สังเกตได้ |
| **Scope** | REST/JSON, bridge (JS output), PHP SOAP, Java Axis SOAP, JWS — **ทุก endpoint ที่จะแตะ** |
| **Evidence / Source** | ADR-015 (contract freeze), `api/01-legacy-api-contract-inventory.md`, `api/02-api-compatibility-strategy.md`, `api/03-api-contract-test-strategy.md`, decoded legacy PHP |
| **Decision / Recommendation** | **ห้าม enable compat layer ของ endpoint ใดก่อนผ่าน regression gate (§5)** |
| **Status** | `PLAN_READY — EXECUTION BLOCKED (ไม่มี legacy reference env / fixture)` |
| **วันที่** | 2026-12-02 |
| **Related** | ADR-015, `api/03` (test design), `api/api-consumer-inventory-template.md`, `security/external-api-security-boundary.md`, `roadmap/sprint-readiness-checklist.md` |

> 📌 **ไม่ซ้ำกับ `api/03-api-contract-test-strategy.md`:** เอกสารนั้นคือ **เทคนิคการทดสอบ** (L1–L7, comparison rules, test matrix)
> เอกสารนี้คือ **แผนปฏิบัติ + gate + หลักฐานที่ต้องมีก่อน cutover ต่อ endpoint** — ใช้ `api/03` เป็นคู่มือเชิงเทคนิค

---

## 1. หลักการ

| # | หลักการ |
|---|---|
| P-1 | **Legacy behavior ที่ดูผิดปกติ = contract** (HTTP 200 เสมอ, debug prefix, timestamp ใน body, JS output) |
| P-2 | **เก็บ bytes ดิบ** ไม่ใช่ parsed JSON — เพราะ consumer อาจ parse แบบเปราะ |
| P-3 | **ไม่มีหลักฐาน = ไม่ผ่าน** (ห้ามใช้คำว่า "น่าจะเหมือน") |
| P-4 | **ทดสอบกับ legacy reference environment** (non-production) เท่านั้น |
| P-5 | ทุก endpoint มี **rollback flag** ที่ทดสอบแล้ว |
| P-6 | Regression ต้องรัน **ทุก PR ที่แตะ `compatibility/`** ไม่ใช่แค่ตอน cutover |
| P-7 | Auth ของ consumer เดิม **ต้องไม่เปลี่ยน** — regression ต้องพิสูจน์ว่าไม่ต้อง login |

---

## 2. ขอบเขตต่อกลุ่ม endpoint

| กลุ่ม | จำนวน | ระดับความเสี่ยง | เหตุผล |
|---|---|---|---|
| REST JSON (`query_validity_rs`, `query_msim_rs`) | 2 | **สูง** | body มี timestamp + `StatusCode` ใน body + HTTP 200 เสมอ |
| REST path-dispatch (`simota_ws`) | 6 | **สูงมาก** | output ไม่ใช่ JSON บริสุทธิ์ (debug `<br>` นำหน้า), Content-Type ไม่ตั้ง |
| Bridge → JavaScript (`getdata`, `showDropdown`, `getsequence`) | 3 | **สูง** | output เป็น JS source, consumer คือ `eval`/`<script>` |
| Bridge → plain text (`execData`) | 1 | **สูง** | echo `LAST_ID` / error string |
| PHP SOAP (NuSOAP) | 11 | **สูง** | WSDL + `tns` namespace + RPC/literal |
| Java Axis SOAP (business) | 37 | **สูง** | WSDL จาก vendor, `allowedMethods="*"` |
| JWS | 4 | กลาง (คาดว่า dead) | ต้องพิสูจน์ก่อนปิด |
| HTML form POST เข้า `.php` (ถ้ามี consumer) | ? | **สูง** | field name = contract ที่ไม่ documented (CLR-060) |

---

## 3. Baseline ที่ต้องเก็บก่อนแตะ endpoint (Phase 0)

| # | ขั้น | ผลลัพธ์ | เจ้าของ |
|---|---|---|---|
| B-1 | ขอ legacy reference environment (non-prod) | environment พร้อม + credential อ่านอย่างเดียว | Ops + DBA |
| B-2 | เตรียม synthetic dataset ที่ทำให้ทุก branch ทำงานได้ | seed fixture | Dev + Business (rule) |
| B-3 | ยิงชุด request คงที่ เก็บ response ดิบ | `fixtures/<API-ID>/<case>/response.raw` | Dev |
| B-4 | บันทึก meta (status, headers, content-type, duration) | `response.meta.json` | Dev |
| B-5 | ระบุ field ที่เป็น dynamic (timestamp/random/id) | matcher list ต่อ endpoint | Dev + reviewer |
| B-6 | ให้ API Owner ยืนยันว่า fixture ตรงกับที่ consumer เห็น | sign-off | API Owner |

> ❗ ถ้า B-1 ทำไม่ได้ (ไม่มี non-prod) → endpoint นั้นเป็น **BLOCKED** และต้องบันทึกเป็นความเสี่ยง **ห้ามใช้ production แทน**

---

## 4. Test Layers ที่ต้องรัน (อ้าง `api/03` เป็นเทคนิค)

| Layer | ทำอะไร | เครื่องมือ | Gate |
|---|---|---|---|
| L1 Characterization | เก็บ golden master จาก legacy | k6/Postman | ก่อนแตะ |
| L2 Byte/structure diff | ยิง new เทียบ fixture | JUnit + REST-assured + XMLUnit | ทุก PR |
| L3 Semantic diff (XML) | namespace/prefix/element order | XMLUnit | ทุก PR |
| L4 Negative/edge | null/empty/missing/duplicate params/GET+POST | JUnit | ทุก PR |
| L5 Auth regression | ไม่ส่ง auth แล้วต้องได้ผลเดิม | JUnit | ทุก PR |
| L6 SOAP WSDL diff | WSDL + operation + SOAPAction + fault | WSDL diff tool | nightly |
| L7 Live shadow | read-only เทียบผลจริง | shadow runner | ก่อน cutover |

---

## 5. Regression Gate ต่อ endpoint (Definition of Done)

| # | ต้องมี | หลักฐาน |
|---|---|---|
| G-1 | fixture ครบทุก case ใน `api/03` §4 (T-01…T-15) | โฟลเดอร์ `fixtures/<API-ID>/` |
| G-2 | comparison ผ่าน 100% หรือมี exception ที่อนุมัติ + เหตุผล | diff report |
| G-3 | auth regression ผ่าน (consumer เดิมเรียกได้โดยไม่ login) | test run |
| G-4 | negative tests ผ่าน | test run |
| G-5 | ไม่มี secret/PII ใน fixture | scan |
| G-6 | rollback flag ทดสอบแล้ว | test log |
| G-7 | consumer ที่ใช้ endpoint ยืนยันผล (ถ้ามีตัวจริง) | sign-off |
| G-8 | สถานะใน `api/01` อัปเดตเป็น `COMPATIBLE` **พร้อมลิงก์หลักฐาน** | inventory |

> ❗ **ห้ามเปลี่ยนสถานะเป็น `COMPATIBLE` โดยไม่มีลิงก์ CI run** (กติกาเดียวกับ `api/03` §8–9)

---

## 6. Quirk ที่ **ต้อง** มี test เฉพาะ (ห้าม "แก้ให้ถูก")

| ID | Quirk | Endpoint | Test ที่ต้องมี |
|---|---|---|---|
| Q-1 | HTTP 200 เสมอ แม้ error | `query_validity_rs` | T-RS-001-14/-15 (upstream fail/timeout) |
| Q-2 | `StatusCode`/`StatusMessage` ใน body + timestamp | `query_validity_rs` | matcher `{{ISO_TS}}` |
| Q-3 | debug prefix `<br>` ก่อน JSON | `simota_ws` | byte-compare ส่วนต้น body |
| Q-4 | Content-Type ไม่ตั้ง (`text/html`) | `simota_ws`, bridge | header compare |
| Q-5 | output เป็น JavaScript source | `getdata`/`showDropdown`/`getsequence` | byte-compare + eval test |
| Q-6 | DELETE path ไม่ถึง branch DELETE | `simota_ws` | พิสูจน์ว่า response เหมือน GET |
| Q-7 | `$_GET` + `$_POST` ต่อสตริง | `query_validity_rs`, bridge | T-08 |
| Q-8 | `TOP 100` / `@@IDENTITY` syntax | bridge | ต้องยืนยันว่า path นี้ทำงานบน Oracle จริงหรือไม่ (CLR-048-adjacent) |
| Q-9 | ข้อความไทย `'-- เลือก --'` เป็น option แรก | `showDropdown` | byte-compare (UTF-8/Thai) |
| Q-10 | echo SQL + error message เมื่อ fail | `getdata` | error case compare |

---

## 7. Environment & Safety

| ข้อ | กติกา |
|---|---|
| Legacy side | non-production **เท่านั้น**; อ่านอย่างเดียวถ้าเป็นไปได้ |
| New side | POC/dev environment ที่ isolated จาก Oracle legacy |
| Data | synthetic 100% (ห้าม production/PII) |
| Isolation | network แยก; CI ตรวจว่า POC ไม่มี Oracle datasource |
| Reset | DB ของ reference reset ได้ต่อ test run |
| ห้าม | เรียก production endpoint, เขียนข้อมูลจริง, เก็บ response ที่มี PII |

---

## 8. Reporting

```
API-RS-001  QueryValidity      COMPATIBLE      cases 15/15  evidence: ci/run/1234
API-RS-005  simProfiles PUT    BLOCKED         reason: consumer unknown (CLR-036)
API-AX-001  BcServices (32)    BLOCKED         reason: SOAP stack not decided (ADR-003 U-1)
```

- regenerate ทุก sprint
- ห้ามมี endpoint ใดเป็น `COMPATIBLE` โดยไม่มีลิงก์หลักฐาน
- endpoint ที่ยัง `BLOCKED` ต้องระบุ CLR/ADR ที่บล็อก

---

## 9. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| CLR-036 | consumer + traffic | API Owner | **OPEN (BLOCKING)** |
| CLR-037 | `simota_ws` เป็น mock จริงหรือไม่ | API Owner | OPEN |
| CLR-060 | มี HTML form POST เข้า `.php` จากภายนอกหรือไม่ | Ops | OPEN (ใหม่) |
| ADR-003 U-1 | SOAP stack (CXF/Axis2/sidecar) | Architect | OPEN |
| — | legacy reference environment มีหรือไม่ | Ops + DBA | **UNKNOWN (BLOCKING)** |

---

## 10. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| ไม่มี legacy reference env → เก็บ fixture ไม่ได้ | **High** | ขอ non-prod ก่อน Phase 4; ถ้าไม่มีให้ escalate |
| Fixture ครอบ branch ไม่ครบ (synthetic ไม่ถึง) | High | ออกแบบ seed จาก branch ใน source |
| Byte-compare แตกเพราะ timestamp/id | Medium | matcher list + review |
| ทีม "แก้ quirk" ระหว่าง implement | **High** | code review checklist + Q-1…Q-10 |
| Consumer ไม่ยืนยันผล (ไม่มีใครตอบ) | High | บันทึกเป็นความเสี่ยงที่ยอมรับ + API Owner รับทราบ |

---

## 11. Acceptance Criteria ของแผนนี้

| # | เกณฑ์ |
|---|---|
| AC-1 | ทุก endpoint ที่จะแตะมี entry ใน §2 และมี gate G-1…G-8 |
| AC-2 | quirk Q-1…Q-10 มี test เฉพาะ |
| AC-3 | มี environment + isolation strategy ที่อนุมัติ |
| AC-4 | reporting format ถูกใช้จริงใน CI |
| AC-5 | ไม่มี endpoint ถูก mark `COMPATIBLE` โดยไม่มีหลักฐาน |

---

## 12. Related Documents

- `api/03-api-contract-test-strategy.md` — เทคนิคและ comparison rules
- `api/02-api-compatibility-strategy.md` — โครงสร้าง compat layer
- `api/api-deployment-routing-inventory.md` — path/context ที่ต้องคง
- `api/api-consumer-inventory-template.md` — ใครคือ consumer
- `api/api-consumer-impact-and-change-governance.md` — change approval
- `roadmap/sprint-readiness-checklist.md` — Gate D
