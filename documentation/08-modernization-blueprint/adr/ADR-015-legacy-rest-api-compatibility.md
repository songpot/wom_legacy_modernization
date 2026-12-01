# ADR-015 — Legacy REST API Contract Compatibility (Contract Freeze)

| | |
|---|---|
| **Status** | **APPROVED (หลักการ) — inventory ยังไม่ครบทุก endpoint (NEED_CLARIFICATION)** |
| **Date** | 2026-12-01 |
| **Related** | ADR-007 (auth boundary), ADR-009, ADR-013 · `api/` (inventory + strategy + tests) |
| **Supplements** | ไม่มี ADR ก่อนหน้าครอบคลุมเรื่องนี้ — เป็น ADR ใหม่ |

---

## 1. Decision

**Existing external REST/SOAP APIs ถูกใช้โดยหลายหน่วยงานภายนอก ซึ่งไม่สามารถแก้ integration code ได้ → WOM Next ต้องรักษา contract เดิมไว้ 100%**

| # | กฎ |
|---|---|
| **CONTRACT STATUS** | **FROZEN** — ห้ามเปลี่ยนโดยไม่มีการอนุมัติจากเจ้าของ API และ consumer |
| A-1 | ห้ามเปลี่ยน URL/URI, method, ชื่อ parameter, payload structure, field name, status code, error structure, content-type |
| A-2 | **ห้ามบังคับ OIDC/session/CSRF** กับ consumer เดิม — auth contract ต้องคงเดิมต่อ API |
| A-3 | ห้ามตัดสินว่า "compatible" จากความคล้ายของชื่อ field — ต้องมีหลักฐานจาก behavior จริง |
| A-4 | Business logic ต้องอยู่ใน domain module เท่านั้น; compatibility layer ห้ามมี logic ซ้ำ |
| A-5 | **ห้ามประกาศ `COMPATIBLE` โดยไม่มีผลทดสอบ** — สถานะเริ่มต้นคือ `NOT_TESTED` |
| A-6 | ถ้าจำเป็นต้องเปลี่ยน behavior → ต้องมี formal change request + การอนุมัติจากเจ้าของ API และ consumer (ไม่ใช่ decision ของทีมเทคนิคฝ่ายเดียว) |
| A-7 | API ใหม่ (Web UI) ใช้ namespace แยก (`/api/v1/...`) — ห้ามใช้ path เดิมปนกับ contract ใหม่ |

## 2. สอง namespace ที่แยกจากกัน

```mermaid
flowchart LR
    subgraph L["Legacy contract (frozen)"]
      E1["/cat_rtc_om/query_validity_rs.php"]
      E2["/cat_rtc_om/simota_ws.php/api/ocsimota/..."]
      E3["/cat_rtc_om/getdata.php ฯลฯ"]
      E4["/services/BcServices* (SOAP)"]
    end
    subgraph N["New contract (Web UI only)"]
      V["/api/v1/customers, /credit-limits, ..."]
    end
    E1 --> CL[Compatibility Layer]
    E2 --> CL
    E3 --> CL
    E4 --> CL
    CL --> APP[Application services]
    V --> APP
    APP --> DOM[Domain modules]
```

| Namespace | ผู้ใช้ | Contract | Auth |
|---|---|---|---|
| Legacy paths (คงเดิม) | external consumers | **frozen** | ตามเดิมของแต่ละ API |
| `/api/v1/*` | Next.js BFF (Web UI) | ใหม่ (OpenAPI 3.1) | OIDC + BFF session |

## 3. Compatibility Layer — กติกาการออกแบบ

| ด้าน | กติกา |
|---|---|
| ที่อยู่ | `apps/compat-api` (deployment แยก) หรือ module `compatibility` ใน API — **ตัดสินตอนออกแบบ implementation** (ยังไม่ finalize) |
| หน้าที่ | route → parse → map → เรียก application service → map กลับเป็น response รูปแบบเดิม |
| ห้าม | คำนวณ/ตัดสิน business rule, เรียก SQL ตรง, มี state ของตัวเอง |
| Response fidelity | ต้อง reproduce **ความประหลาด** ของ legacy ด้วย (ดู §4) ไม่ใช่ "ทำให้ถูกกว่า" |
| Error | ต้องคงรูปแบบ error เดิม (เช่น HTTP 200 + `StatusCode` ใน body) |
| Timeout/retry | ต้องไม่สั้นกว่าของเดิม (consumer อาจพึ่ง long-running call) |
| Auth | pass-through ตามเดิม; ห้ามเพิ่ม/ลด |
| Side effects | ต้อง idempotent ตามที่ legacy เป็น (หรือดีกว่าโดยไม่เปลี่ยน observable behavior) |
| Observability | ทุก call → integration log + trace (ไม่เปลี่ยน response) |

## 4. "ความประหลาด" ที่ต้อง preserve (หลักฐานจาก source)

| # | พบใน | พฤติกรรม | ทำไมสำคัญ |
|---|---|---|---|
| Q-1 | `query_validity_rs.php` | คำนวณ `$statusCode` (200/404) แต่ **ไม่เคยเรียก `http_response_code()`** → HTTP status เป็น 200 เสมอ; error สื่อด้วย `StatusCode` ใน body | ถ้าใหม่คืน 404 จริง consumer ที่เช็ค `response.ok` หรือ parse body จะพัง |
| Q-2 | `query_validity_rs.php` | body เป็น JSON จาก `Json_Encode($rawData)` (ฟังก์ชันของ legacy ไม่ใช่ `json_encode` มาตรฐาน) | encoding/key order/escape อาจต่าง |
| Q-3 | `query_validity_rs.php` | `StatusMessage` ต่อท้ายด้วย `' on ' . date('Y-m-d H:i:s')` | consumer อาจ parse ข้อความนี้ |
| Q-4 | `simota_ws.php` | echo บรรทัด debug `request_uri ...<br>` และ `param ...<br>` **ก่อน** JSON | response **ไม่ใช่ JSON ที่ valid** — consumer ต้อง strip prefix อยู่แล้ว |
| Q-5 | `simota_ws.php` | response เป็น **hardcoded literal** (stub) — ไม่มี DB, ไม่มี business logic | ต้องยืนยันว่าเป็นของจริงที่ใช้งานหรือเป็น mock (CLR-037) |
| Q-6 | `simota_ws.php` | PUT และ DELETE ใช้ path เดียวกัน (`/api/ocsimota/simProfiles/`) และ `if` แรกจะ match ก่อน → **DELETE ไม่ถึง branch DELETE** | ถ้าเรา "แก้ให้ถูก" จะเปลี่ยน behavior |
| Q-7 | `getdata.php`, `showDropdown.php`, `getsequence.php` | response เป็น **JavaScript source** (`var table = new Array(); table.push(row);` / `DataArray['value']=...`) ไม่ใช่ JSON | consumer evaluate เป็น JS |
| Q-8 | `execData.php` | INSERT แล้ว `echo` ค่า `LAST_ID` เป็น plain text; error กรณีอื่น echo ข้อความ error | content-type ไม่ใช่ JSON |
| Q-9 | `getdata.php` | ใช้ `SELECT TOP 100` (ไม่ใช่ syntax Oracle) | อาจเป็น dead path หรือชี้ว่าเคยรันบน DB อื่น (CLR-036) |
| Q-10 | `execData.php` | ใช้ `SELECT @@IDENTITY` (MySQL/SQL Server) | เช่นเดียวกับ Q-9 |
| Q-11 | ทุก bridge endpoint | `$_POST["x"] . $_GET["x"]` — ค่า **ต่อกัน** (ไม่ใช่ fallback) | ถ้าส่งทั้งสองที่ ค่าจะกลายเป็น `A` + `B` |
| Q-12 | ทุก bridge endpoint | **ไม่มี authentication ใด ๆ** | ต้องยืนยันว่าใคร/blocks ชั้น network (CLR-034) |

## 5. สถานะความเข้ากันได้ (บังคับ)

| สถานะ | ความหมาย |
|---|---|
| `COMPATIBLE` | มีผลทดสอบเปรียบเทียบ legacy ↔ new และผ่านทุกเกณฑ์ |
| `INCOMPATIBLE` | พบความต่างที่ยืนยันแล้ว |
| `NOT_TESTED` | ยังไม่ทดสอบ (**ค่าเริ่มต้นของทุก API**) |
| `NEED_CLARIFICATION` | ต้องข้อมูลจากเจ้าของระบบ/consumer ก่อนทดสอบได้ |

> ณ วันนี้ **ทุก API = `NOT_TESTED` หรือ `NEED_CLARIFICATION`** — ไม่มีตัวใดเป็น `COMPATIBLE`

## 6. Consequences

- ต้องมี **golden master fixtures** จาก legacy (synthetic data) ก่อนแตะ endpoint ใด
- SOAP 44 services ของ Axis: ต้องมี SOAP compatibility test (WSDL + payload) ก่อนเลือกเทคโนโลยี (ผูกกับ ADR-003 U-1)
- ถ้า endpoint ใดพิสูจน์แล้วว่าเป็น dead code → **ห้ามลบเอง** ต้องมีหลักฐาน (log/traffic) + approval
- การเพิ่ม security ให้ endpoint เดิม = breaking change → ต้อง change request (ยกเว้นทำที่ชั้น network โดยไม่เปลี่ยน contract)
