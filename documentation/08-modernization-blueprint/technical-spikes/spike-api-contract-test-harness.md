# Spike 4 — API Contract Test Harness

| | |
|---|---|
| **Purpose** | พิสูจน์ว่า harness ตรวจความต่างระหว่าง legacy และ new ได้จริงในระดับ byte/structure/header/status **ก่อน** เริ่ม port endpoint |
| **Scope** | REST/JSON, bridge (JS output), SOAP (NuSOAP + Axis), error response, headers |
| **Evidence / Source** | `api/03-api-contract-test-strategy.md`, `api/api-contract-regression-plan.md`, `api/01-legacy-api-contract-inventory.md`, decoded `simota_ws.php`/`query_validity_rs.php` |
| **Decision / Recommendation** | **harness ต้องผ่าน negative test** (จับ diff ได้จริง) ก่อนใช้เป็น gate |
| **Status** | **`NOT_EXECUTED`** |
| **วันที่** | 2026-12-02 |
| **Related** | `api/03`, `api/api-contract-regression-plan.md`, `technical-spikes/spike-boot-java-compat.md`, `api/02-api-compatibility-strategy.md` |

> ❗ harness ที่ "compare แล้วผ่านตลอด" คือ harness ที่เสีย — ต้องพิสูจน์ด้วย negative case

---

## 1. สิ่งที่ harness ต้องเทียบได้

| # | มิติ | ตัวอย่างที่ต้องจับได้ |
|---|---|---|
| C-1 | HTTP status | legacy 200 → new 400 (ต้อง fail) |
| C-2 | Content-Type | legacy ไม่ตั้ง header → new ตั้ง `application/json` (ต้อง fail) |
| C-3 | Raw body (byte) | debug prefix `<br>` หาย (ต้อง fail) |
| C-4 | JSON structure (key set) | เพิ่ม/ลบ key (ต้อง fail) |
| C-5 | JSON value type | `"100"` → `100` (ต้อง fail) |
| C-6 | Null/empty/missing | `""` → `null` → absent (ต้อง fail) |
| C-7 | Field order (กรณีที่ consumer อาจพึ่ง) | ต้องตั้งค่าได้ต่อ endpoint |
| C-8 | XML namespace/prefix | `tns:` เปลี่ยน (ต้อง fail) |
| C-9 | SOAP fault shape | faultcode/faultstring ต่าง (ต้อง fail) |
| C-10 | JS output (bridge) | `var table = new Array()` เปลี่ยนรูปแบบ (ต้อง fail) |
| C-11 | Encoding (Thai/UTF-8) | ตัวอักษรไทยเพี้ยน (ต้อง fail) |
| C-12 | Dynamic field handling | timestamp ต่างได้ แต่ต้อง match pattern (ไม่ fail) |
| C-13 | Header ที่ consumer ใช้ | `Content-Length`, `charset` (ต้อง fail ถ้าเปลี่ยน) |

---

## 2. Test Harness Design

```
fixtures/<API-ID>/<case>/
  request.http          # method, path, headers, body (sanitized)
  seed.json             # synthetic data ที่ต้องมี
  response.raw          # bytes ดิบจาก legacy
  response.meta.json    # status, headers, content-type, duration
  matchers.json         # field ที่เป็น dynamic + pattern
  notes.md              # quirk ที่ตั้งใจ preserve
```

```
runner/
  replay.ts|java        # ยิง request ไป new (และ legacy ถ้าอนุญาต)
  compare-bytes.ts      # byte diff
  compare-json.ts       # structural + type + null semantics
  compare-xml.ts        # namespace-aware
  report.md             # สรุป pass/fail + diff
```

---

## 3. Spike Items

| ID | ทดสอบ | เกณฑ์ | ผล |
|---|---|---|---|
| H-1 | เก็บ fixture จาก legacy reference env ได้ | ได้ `response.raw` + meta | `PENDING` |
| H-2 | byte compare จับ diff ได้ (negative test) | แก้ 1 byte → fail | `PENDING` |
| H-3 | JSON structural compare จับ type change ได้ | `"1"`→`1` → fail | `PENDING` |
| H-4 | null vs empty vs missing แยกได้ | 3 กรณี → fail ต่างกัน | `PENDING` |
| H-5 | XML namespace compare ทำงาน | เปลี่ยน prefix → ตามนโยบาย (fail/pass ตาม config) | `PENDING` |
| H-6 | dynamic field matcher ทำงาน | timestamp ต่าง → pass; format ผิด → fail | `PENDING` |
| H-7 | รายงานผลเป็น machine-readable | JSON/summary ที่ CI อ่านได้ | `PENDING` |
| H-8 | รันใน CI บน endpoint อย่างน้อย 1 ตัว | pipeline เขียว + report | `PENDING` |
| H-9 | auth regression case | ไม่ส่ง auth → ผลเหมือน legacy | `PENDING` |

---

## 4. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | C-1…C-13 มี test ที่พิสูจน์ว่าจับ diff ได้ (negative case ทุกข้อที่ทำได้) |
| AC-2 | รองรับทั้ง REST, bridge (non-JSON), SOAP |
| AC-3 | มี fixture format ที่ระบุ dynamic field ชัดเจน |
| AC-4 | report ใช้เป็น gate ใน CI ได้ |
| AC-5 | ไม่มี secret/PII ใน fixture (scan) |
| AC-6 | เอกสารวิธีเพิ่ม case ใหม่ |

---

## 5. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| — | มี legacy reference environment (non-prod) หรือไม่ | Ops + DBA | **UNKNOWN (BLOCKING)** |
| CLR-037 | `simota_ws` เป็น mock จริงหรือไม่ (ถ้า mock, fixture มีความหมาย?) | API Owner | OPEN |
| CLR-036 | consumer จริง (เพื่อเลือก case ที่สำคัญ) | API Owner | OPEN |
| ADR-003 U-1 | SOAP stack (กระทบวิธีเทียบ SOAP) | Architect | OPEN |

---

## 6. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| ไม่มี legacy reference env | **High** | escalate; ห้ามใช้ production |
| harness ผ่านตลอด (ไม่จับ diff) | **High** | negative test บังคับ |
| fixture ครอบ branch ไม่ครบ | High | seed design จาก source branch |
| ทีมใช้ parse-then-compare (พลาด whitespace) | Medium | byte compare เป็น default |

---

## 7. Related Documents

- `api/03-api-contract-test-strategy.md` — test levels/technique
- `api/api-contract-regression-plan.md` — execution plan + gate
- `api/02-api-compatibility-strategy.md` — compat layer design
- `technical-spikes/spike-boot-java-compat.md` — SOAP stack
