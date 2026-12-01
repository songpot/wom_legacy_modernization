# API Contract Regression Test Strategy

> เป้าหมาย: พิสูจน์ว่า new implementation ให้ผลเหมือน legacy **ในระดับที่ consumer สังเกตได้**
> อ้าง ADR-015 · ทุก test ใช้ **synthetic data + legacy reference environment** เท่านั้น

## 1. ระดับการทดสอบ

| ระดับ | ชื่อ | ทำอะไร | เมื่อ |
|---|---|---|---|
| L1 | **Characterization (Golden Master)** | ยิง legacy ด้วยชุด request คงที่ เก็บ response ดิบเป็น fixture | ก่อนแตะ endpoint (Phase 0/1) |
| L2 | **Contract comparison** | ยิง new ด้วย request เดียวกัน เทียบกับ fixture | ทุก PR ที่แตะ compat layer |
| L3 | **Structural comparison** | เทียบโครงสร้าง JSON/XML (key set, type, order ที่มีนัย) | ทุก PR |
| L4 | **Negative/edge** | null/empty/missing/ผิดชนิด/ซ้ำ/ใหญ่เกิน | ทุก endpoint |
| L5 | **Auth compatibility** | พิสูจน์ว่า consumer เดิมยังเรียกได้โดยไม่ต้อง login | ทุก endpoint |
| L6 | **SOAP contract** | WSDL diff + payload/fault comparison | ทุก SOAP service |
| L7 | **Live shadow** | เทียบผลจริงแบบ read-only ในสภาพแวดล้อมอ้างอิง | ก่อน cutover |

## 2. Golden Master — วิธีเก็บ

```
fixtures/<API-ID>/<case-id>/
  request.http        # method, path, headers, body (sanitized)
  response.raw        # bytes ดิบ (สำคัญ: เก็บ whitespace/encoding)
  response.meta.json  # status, headers, content-type, duration
  seed.json           # synthetic data ที่ใช้
  notes.md            # สิ่งที่ "ดูแปลก" และตั้งใจ preserve
```

**กฎ:**
- เก็บ **bytes ดิบ** ไม่ใช่ parsed JSON (เพราะ Q-1…Q-12)
- ถ้า response มี timestamp/random → เก็บเป็น **matcher** (`{{ISO_TS}}`) ไม่ใช่ค่าคงที่
- fixture ต้องมาจาก synthetic data เท่านั้น
- ห้าม commit ข้อมูลส่วนบุคคลหรือ credential

## 3. Comparison rules (เกณฑ์ผ่าน)

| ด้าน | เกณฑ์ | หมายเหตุ |
|---|---|---|
| HTTP status | ตรงกันเป๊ะ | legacy = 200 เสมอ ใน API-RS-001 |
| Content-Type | ตรงกัน (รวมการไม่ตั้ง header) | |
| Body structure | key set + nesting ตรงกัน | |
| Body values | ตรงกัน ยกเว้น field ที่ประกาศเป็น dynamic | ต้องมีรายการยกเว้นต่อ endpoint |
| Field order | ตรงกันถ้า consumer อาจพึ่ง | XML: สำคัญ |
| Number formatting | ตรง (ทศนิยม, string vs number) | legacy อาจส่ง number เป็น string |
| Empty/null | ตรง (`""` vs `null` vs ไม่มี key) | **ห้าม normalize** |
| Encoding | ตรง (UTF-8/Thai) | |
| SOAP namespace | ตรง (prefix อาจต่างได้ถ้า semantic เท่ากัน — ต้องตกลง) | |
| Fault | โครงสร้าง fault ตรง | |

## 4. Test matrix ต่อ endpoint (ขั้นต่ำ)

| # | Case | ตัวอย่าง |
|---|---|---|
| T-01 | happy path | ค่าปกติ |
| T-02 | missing required param | ไม่ส่ง `msisdn` → legacy คืนอะไร? |
| T-03 | empty string param | `msisdn=` |
| T-04 | null-ish | `msisdn=0`, `null` |
| T-05 | wrong type | ตัวอักษรใน numeric |
| T-06 | special chars / Thai / อักขระ SQL | `'`, `"`, `<`, `&`, Thai |
| T-07 | duplicate params | `?msisdn=a&msisdn=b` |
| T-08 | GET+POST same param | พิสูจน์ Q-11 (ค่าต่อกัน) |
| T-09 | no body / invalid JSON | POST `{` |
| T-10 | extra unknown params | ต้องไม่ error |
| T-11 | large payload | ขนาดที่เคยเจอ |
| T-12 | no auth | ต้องได้ผลเหมือนเดิม |
| T-13 | wrong content-type | `text/plain` กับ JSON body |
| T-14 | upstream failure (HLR down) | ต้องได้ `StatusCode 999` แบบเดิม |
| T-15 | timeout | ต้องไม่สั้นกว่าเดิม |

## 5. Per-endpoint scenarios (เริ่มต้น)

| API | Scenarios |
|---|---|
| API-RS-001 | `T-RS-001-01..15` + HLR mock (success/lock/notfound) + timestamp matcher |
| API-RS-002..007 | 6 path × (happy, missing id, wrong method, extra segment) + พิสูจน์ว่า DELETE ไม่ถึง branch DELETE (Q-6) |
| API-RS-008 | `object_type=Table` vs อื่น, `criteria` ว่าง, injection string, table ไม่มี |
| API-RS-009 | INSERT (มี/ไม่มี last_id), UPDATE, DELETE, execType แปลก |
| API-RS-010 | `option=1` vs อื่น, `data_type=hidden`, รายการว่าง |
| API-RS-011 | sequence มี/ไม่มี, procedure error |
| API-WS-001..007 | WSDL diff, operation happy/error, SOAPAction ผิด, ไม่มี SOAPAction |
| API-AX-001..007 | WSDL diff ต่อ service (37), payload ตัวอย่างจาก fixture, fault |

## 6. Environment & safety

| ข้อ | กติกา |
|---|---|
| Legacy reference | ต้องเป็น environment ที่ไม่ใช่ production (ถ้าไม่มี → `BLOCKED`, บันทึกเป็นความเสี่ยง) |
| Data | synthetic เท่านั้น; ถ้าจำเป็นต้องมีรูปร่างใกล้จริง → generate |
| ห้าม | เรียก production API, เขียนข้อมูลจริง, ทดสอบบนตารางจริง |
| Isolation | network แยก, credential อ่านอย่างเดียวถ้าจำเป็น |
| Reset | DB ของ reference ต้อง reset ได้ต่อ test run |

## 7. Automation

| ระดับ | เครื่องมือ | ที่รัน |
|---|---|---|
| L1 | k6/Postman/newman + script เก็บ fixture | manual, one-off (Phase 0) |
| L2–L4 | JUnit + REST-assured / XMLUnit | CI ทุก PR (เฉพาะ endpoint ที่แตะ) |
| L5 | test ที่ไม่ส่ง auth | CI |
| L6 | WSDL diff + SOAP client | CI nightly |
| L7 | shadow runner + diff report | staging |

## 8. Definition of Done ต่อ endpoint

| # | ต้องมี |
|---|---|
| 1 | fixture ครบทุก case ใน §4 |
| 2 | comparison ผ่าน 100% (หรือมี documented exception + approval) |
| 3 | auth compatibility ผ่าน |
| 4 | negative tests ผ่าน |
| 5 | ไม่มี secret/PII ใน fixture |
| 6 | สถานะใน inventory อัปเดตเป็น `COMPATIBLE` **พร้อมลิงก์หลักฐาน** |
| 7 | rollback flag ทดสอบแล้ว |

## 9. การรายงานสถานะ

```
API-RS-001  QueryValidity        COMPATIBLE        cases 15/15  evidence: ci/run/1234
API-RS-005  simProfiles PUT      NOT_TESTED        blocked: consumer unknown (CLR-036)
API-AX-001  BcServices (32)      NEED_CLARIFICATION blocked: SOAP stack (ADR-003 U-1)
```

> รายงานนี้ต้องถูก regenerate ทุก sprint และ **ห้ามมีตัวใดเป็น COMPATIBLE โดยไม่มีลิงก์หลักฐาน**
