# API Compatibility Strategy (Compatibility Layer Design)

> อ้าง ADR-015 · เป้าหมาย: รักษา contract เดิม 100% โดยไม่ทำ logic ซ้ำ

## 1. หลักการ

| # | หลักการ |
|---|---|
| 1 | **Contract ≠ Implementation** — path/param/response เป็นสัญญา; logic อยู่ใน domain |
| 2 | **Byte-level fidelity** ที่ observable (รวมถึงความประหลาด Q-1…Q-12 ใน ADR-015) |
| 3 | **ไม่มี endpoint ใหม่บน path เดิม** |
| 4 | **Auth pass-through** — ไม่เพิ่ม/ลด |
| 5 | **Strangler ทีละ endpoint** — มี flag + rollback ต่อ endpoint |
| 6 | **ทุก response ที่ส่งออกต้องมีหลักฐานเทียบ legacy** ก่อน enable |

## 2. Placement (ยังไม่ finalize)

| Option | ข้อดี | ข้อเสีย |
|---|---|---|
| **A. module `compatibility` ใน `apps/api`** (แนะนำเริ่มต้น) | deploy น้อย, ใช้ domain เดียว, trace ต่อเนื่อง | API pod ต้องรับ legacy traffic ที่อาจหนัก/ช้า (HLR) |
| B. `apps/compat-api` แยก deployment | แยก scale/ขอบเขตชัด, legacy traffic ไม่กระทบ Web UI | เพิ่ม deployment, ต้องแชร์ domain module |
| C. Reverse proxy + sidecar | ไม่แตะแอปใหม่ | แก้ behavior ไม่ได้ ซับซ้อน |

**เกณฑ์ตัดสิน:** ถ้า legacy endpoint มี latency/ปริมาณสูงจนกระทบ SLO ของ Web UI → เลือก B. ตัดสินหลังวัด traffic (CLR-036)

## 3. โครงสร้างภายใน

```
compatibility/
  queryvalidity/         # API-RS-001
    QueryValidityController  (path/param เดิม)
    QueryValidityResponseMapper   (StatusCode/StatusMessage format)
  simota/                # API-RS-002..007
  sqbridge/              # API-RS-008..011 (JavaScript output)
  soap/                  # API-WS-*, API-AX-* (WSDL-first)
  shared/
    LegacyResponseWriter  # content-type, http status, encoding quirks
    LegacyAuthPassthrough
    LegacyErrorFormatter
```

| ชั้น | หน้าที่ | ห้าม |
|---|---|---|
| Controller/Endpoint | parse ตาม contract เดิม (รวม `$_GET . $_POST` behavior) | ตีความ/validate เชิงธุรกิจ |
| Mapper (request) | แปลงเป็น command/DTO ของ application | เรียก repository ตรง |
| Application service | business logic (ใช้ร่วมกับ Web UI) | รู้จัก legacy format |
| Mapper (response) | แปลงกลับเป็น legacy shape (รวม timestamp suffix) | เปลี่ยน field/ชื่อ/ชนิด |
| Writer | content-type/status/encoding ตาม legacy | "ปรับให้ถูกมาตรฐาน" |

## 4. การจัดการ endpoint ที่ output ไม่ใช่ JSON

| Endpoint | Output | วิธี implement |
|---|---|---|
| `getdata.php` / `showDropdown.php` / `getsequence.php` | JavaScript source | `LegacyJsArrayWriter` สร้าง string ตามรูปแบบเดิม (escape เดิม) — **ห้ามเปลี่ยนเป็น JSON** |
| `execData.php` | plain text (`LAST_ID`) | `LegacyPlainWriter` |
| `simota_ws.php` | debug lines + JSON | `LegacyRawWriter` (echo prefix ตามเดิม) — ยืนยันก่อนว่าเป็นของจริง (CLR-037) |

## 5. Auth compatibility

| กลุ่ม | Auth ที่ต้องคง | ห้าม |
|---|---|---|
| REST/JSON + bridge | ไม่มี (ณ ปัจจุบัน) | เพิ่ม OIDC/session/CSRF |
| SOAP (NuSOAP/Axis) | ไม่มี WS-Security | เพิ่ม WS-Security โดยไม่ได้รับอนุมัติ |
| ถ้าอนาคตจะเพิ่ม auth | ต้องเป็น **opt-in** ตาม consumer + transition period | เปิดใช้ทันทีแบบ breaking |

**มาตรการชดเชยที่ไม่เปลี่ยน contract:** network allowlist, rate limit ระดับ ingress, anomaly detection, audit log ทุก call — ต้องยืนยันว่าไม่กระทบ consumer (CLR-034)

## 6. Routing & coexistence

```mermaid
flowchart LR
    C[Consumer] -->|path เดิม| ING[Ingress]
    ING -->|/cat_rtc_om/*.php, /services/*, /api/ocsimota/*| COMPAT[Compatibility Layer]
    ING -->|/api/v1/*| API[WOM Next API]
    COMPAT --> APP[Application services]
    API --> APP
    APP --> DOM[Domain]
    DOM --> DB[(POC / Oracle)]
```

| กติกา | รายละเอียด |
|---|---|
| Path เดิมทั้งหมดยังตอบได้ | จนกว่าจะมี formal decommission |
| Shadow mode | รัน legacy + new พร้อมกัน **โดย new ไม่เขียนข้อมูล** (read-only shadow) เพื่อเทียบผล |
| Cutover ต่อ endpoint | flag ต่อ endpoint; rollback = ปิด flag |
| ห้าม dual write | ถ้าจำเป็นต้องมี write ทั้งคู่ → ต้องมี owner เดียว + compensating (ADR-009) |

## 7. Idempotency สำหรับ endpoint ที่เขียนข้อมูล

| Endpoint | กลไก |
|---|---|
| `execData.php` (INSERT/UPDATE/DELETE) | ต้องรักษาพฤติกรรมเดิม (ไม่มี idempotency) — แต่เพิ่ม **dedup ภายใน** เฉพาะเมื่อไม่เปลี่ยน observable behavior |
| SOAP inbound (CBS) | dedup ตาม transaction id ของ Huawei (ยืนยัน field จาก payload จริง — CLR-035) |
| Credit API ใหม่ (`/api/v1`) | `Idempotency-Key` (ไม่เกี่ยวกับ legacy) |

## 8. Observability (ไม่เปลี่ยน contract)

| สิ่งที่เก็บ | ที่ไหน |
|---|---|
| request/response (mask PII) | integration log |
| latency, error rate ต่อ endpoint | metrics |
| trace ต่อ request | OTel |
| ผู้เรียก (IP/consumer id ถ้ามี) | security event |

## 9. สิ่งที่ต้องห้ามชัด ๆ

| ❌ | เหตุผล |
|---|---|
| รวม `getdata.php` เป็น generic query endpoint ในระบบใหม่ | คือช่องโหว่ SEC-001 และไม่มี contract ที่ควบคุมได้ |
| เปลี่ยน HTTP 200 → 4xx "เพื่อความถูกต้อง" | ทำ consumer พัง |
| ลบ debug echo ใน `simota_ws.php` | เปลี่ยน response body |
| เพิ่ม validation ที่ปฏิเสธ input เดิมที่เคยผ่าน | breaking change |
| ใช้ path เดิมกับ Web UI ใหม่ | ปนสอง contract |
