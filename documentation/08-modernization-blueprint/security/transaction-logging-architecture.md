# Transaction Logging Architecture

> อ้าง ADR-006 · แยก 5 ชั้น (L1–L5) — ห้ามรวมเป็นไฟล์เดียว

## 0. สถานะการอนุมัติ (ADR-006 revised)

| ระดับ | สถานะ |
|---|---|
| หลักการแยก 5 ชั้น (L1–L5) | ✅ **APPROVED** |
| schema/field ของแต่ละชั้น | 🟡 PROPOSED |
| **storage technology** | 🟡 **NOT COMMITTED** — ต้องเทียบ Oracle / PG / OpenSearch / Loki / object storage ก่อน |
| retention / masking | ⛔ รอ CLR-019/022 |

> ⚠️ ทุกตารางในเอกสารนี้เป็น **ข้อเสนอ** ไม่ใช่การตัดสินใจ — ห้ามอ้างว่า “อนุมัติให้ใช้ Oracle เป็น audit store”

## 1. ภาพรวม

```mermaid
flowchart LR
    REQ[Request/Job] --> API[API / Worker]
    API -->|L1 business audit| A1[(AUD_BUSINESS_CHANGE)]
    API -->|L2 integration| A2[(INT_LOG + payload store)]
    API -->|L3 app log| A3[(Log platform)]
    API -->|L4 security| A4[(SEC_EVENT / SIEM)]
    API -->|L5 trace| A5[(OTel backend)]
```

## 2. L1 — Business Audit

| ด้าน | รายละเอียด |
|---|---|
| ตอบคำถาม | ใครเปลี่ยนอะไร จากอะไรเป็นอะไร เมื่อไร ทำไม |
| เขียนเมื่อ | ทุก mutation ที่กระทบข้อมูลธุรกิจ |
| ฟิลด์ | `AUDIT_ID, ACTOR_SUB, ACTOR_NAME, ACTION, ENTITY, ENTITY_ID, BEFORE_JSON, AFTER_JSON, REASON, TRACE_ID, CREATED_AT` |
| Storage | ตาราง Oracle `AUD_BUSINESS_CHANGE` (C1 approval) — append-only |
| Transaction | เขียนใน transaction เดียวกับ business change (strong) **หรือ** outbox (eventual + reconciliation) |
| Retention | ตาม CLR-019 (ข้อเสนอ 5–10 ปี) |
| Immutability | ไม่มี UPDATE/DELETE จาก app; retention job แยก + approval |
| PII | mask ค่า sensitive บางฟิลด์ (เช่น MSISDN บางส่วน) ตาม CLR-022 |

**BEFORE/AFTER:** เก็บเฉพาะ field ที่เปลี่ยน (diff) เพื่อลดขนาด + ต้องมี schema version

## 3. L2 — Integration Log

| ด้าน | รายละเอียด |
|---|---|
| ตอบคำถาม | คุยกับใคร ส่งอะไร ได้อะไร ใช้เวลาเท่าไร ลองกี่ครั้ง |
| ฟิลด์ | `INT_LOG_ID, SYSTEM, OPERATION, CORRELATION_ID, DIRECTION, REQUEST_HASH, REQUEST_REF, RESPONSE_CODE, LATENCY_MS, ATTEMPT, STATUS, CREATED_AT` |
| Payload | เก็บใน object storage (ถ้าต้องการ) — **mask PII**, ไม่เก็บ credential |
| Retention | 90–365 วัน (ข้อเสนอ) |
| ใช้ทำ | debug integration, SLA, dispute |

## 4. L3 — Application Log

| ด้าน | รายละเอียด |
|---|---|
| รูปแบบ | structured JSON (timestamp, level, logger, msg, trace_id, span_id, module) |
| ห้าม | log credential/token/PII เต็ม, log SQL ที่มีค่า parameter จริง |
| Retention | 7–30 วัน |
| ระดับ | INFO ปกติ; DEBUG เปิดชั่วคราวผ่าน config + audit |

## 5. L4 — Security Events

| Event | ตัวอย่าง |
|---|---|
| Auth | login success/fail, logout, MFA, token error |
| AuthZ | 403, privilege change |
| Admin | config approve/activate/rollback, role change |
| Data access | export, bulk download, attachment download |
| Secret | resolve failure, rotation |

| ด้าน | รายละเอียด |
|---|---|
| ฟิลด์ | `SEC_EVENT_ID, EVENT_TYPE, PRINCIPAL, SOURCE_IP, USER_AGENT, DECISION, DETAIL, CREATED_AT` |
| ปลายทาง | SIEM (หรือตารางแยก) |
| Retention | ≥ 1 ปี (ข้อเสนอ) |
| Alert | fail login ผิดปกติ, 403 spike, config change นอกเวลา |

## 6. L5 — Distributed Trace

| ด้าน | รายละเอียด |
|---|---|
| มาตรฐาน | OpenTelemetry (W3C traceparent) |
| Span | HTTP → service → repository → external (SOAP/Telnet) |
| Propagation | API → outbox record (`TRACE_ID`) → worker |
| Sampling | 10% ปกติ, 100% เมื่อ error/slow |
| Retention | 7–14 วัน |

## 7. ความสัมพันธ์กับตาราง legacy

| Legacy | New |
|---|---|
| `LAST_MODIFIED` | ยังใช้ในตาราง legacy (อ่าน) — **ไม่ทดแทน L1** |
| ไม่มีผู้แก้ | L1 `ACTOR_SUB` แก้ปัญหานี้ |
| log4j ไฟล์ | แทนด้วย L3 structured |

## 8. Performance & capacity

| ประเด็น | แนวทาง |
|---|---|
| Write amplification | audit diff เฉพาะ field ที่เปลี่ยน; async outbox ถ้าไม่ต้อง strong |
| Index | `(ENTITY, ENTITY_ID, CREATED_AT)`, `(ACTOR_SUB, CREATED_AT)` |
| Partition | range by `CREATED_AT` (รายเดือน) — ต้องอนุมัติ |
| Purge | job แยก + approval + legal hold |

## 9. Verification

| Test | เกณฑ์ |
|---|---|
| ทุก mutation มี L1 | 100% (coverage matrix ต่อ endpoint) |
| L1 มี before/after + actor + trace | 100% |
| PII ไม่ปรากฏใน L3/L5 | 0 (regex/detector ใน CI) |
| L2 มี correlation id ต่อเนื่อง API→worker | 100% |
| Audit immutable | ไม่มี endpoint แก้/ลบ |
| Purge เคารพ legal hold | test case แยก |
