# ADR-017 — Event Processing Guarantee & State Machine

**Status:** PROPOSED
**Date:** 2026-12-02
**Deciders:** Architect, Ops (pending), Business (pending)
**Related:** ADR-002, ADR-005 (OPEN), ADR-006, `integration/event-processing-state-machine.md`

---

## Context

Legacy event processing (หลักฐานจาก `com/png/InsertEvent.java`):

| กลไก | ข้อเท็จจริง |
|---|---|
| Lane | `NORMALISED_EVENT_TYPE_ID` 1=Sync, 2=Async, 3=Notify |
| State | `EVENT_CLASS_CODE` 0=Success, 1=Error, −2=Queue, −1=Process |
| Claim | optimistic CAS: `UPDATE … SET EVENT_CLASS_CODE=-1 WHERE id=? AND LAST_MODIFIED=? AND EVENT_CLASS_CODE=-2` |
| Worker | in-process thread pool (`NoOfWorker` 4/32/64), `SleepTime` 2–5 s |
| **Lease/heartbeat** | **ไม่มี** |
| **Reaper** | **ไม่มี** |
| Idempotency | `EXTERNAL_FILE_RECORD_NR` (prefix `WS`/`OTA`) สำหรับ notify filter |
| Broker | ไม่มี (polling DB) — ADR-005 ยัง OPEN |

ปัญหาที่ต้องแก้:
1. event ที่ worker ตายกลางทางจะค้าง `-1` ตลอดกาล (ไม่มีใครปลด)
2. ไม่มี backpressure — worker pool เดียวรับทุกงาน
3. ไม่มีการแยก retry ตามประเภท operation (ขัด decision B3)

---

## Decision

1. **Guarantee = At-least-once + Idempotency** — ❌ **ไม่มีการอ้าง Exactly-Once** (ห้ามโดย constraint 14)
2. **State machine 11 states** ตาม `integration/event-processing-state-machine.md`:
   `RECEIVED → VALIDATING → PROCESSING → {SUCCEEDED | RETRY_PENDING | FAILED | MANUAL_REVIEW}` + `REJECTED`, `CANCELLED`, `REPLAY_PENDING`, `DEAD_LETTER`
3. **Claim = atomic CAS + lease + heartbeat + fencing token** (แทน `LAST_MODIFIED` CAS)
4. **Reaper แยกจาก worker** (leader-elected) ปลด lease หมดอายุ → `RETRY_PENDING`
5. **Retry policy ต่อ operation class** ไม่ใช่ค่ากลาง:
   - read-only / idempotent write → retry + exponential backoff + jitter
   - non-idempotent / financial / irreversible / network mutation → **ไม่ retry** → `MANUAL_REVIEW`
6. **DEAD_LETTER แยกจาก FAILED** เพื่อรองรับ poison event + manual replay
7. **Vendor-neutral**: design ต้องไม่ผูกกับ broker ใด ๆ (ADR-005 ยัง OPEN) — ใช้ port/adapter
8. การ migrate event ที่ค้าง `-1` ใน legacy → **`MANUAL_REVIEW`** ไม่ใช่ auto-replay

---

## Consequences

### Positive
- ไม่มี event ค้างถาวร (แก้ gap หลักของ legacy)
- retry ปลอดภัยต่อระบบเงิน/เครือข่าย
- replay ตรวจสอบได้ (audit + reason)
- เปลี่ยน broker ได้โดยไม่แก้ domain

### Negative
- เพิ่มความซับซ้อน (lease, heartbeat, reaper, fencing) — ต้องมี test ที่ดี
- ต้องมี operational tooling สำหรับ replay/manual review (ยังไม่มี)
- state เพิ่มขึ้น → ต้อง migrate mapping กับ legacy

### Risks
| Risk | ระดับ | การลด |
|---|---|---|
| Duplicate ไปถึง downstream ที่ไม่ idempotent | **High** | whitelist เฉพาะ idempotent + `MANUAL_REVIEW` สำหรับ financial |
| Reaper ทำงานผิด → event ถูกประมวลผลซ้ำ | Medium | fencing token + audit |
| Lease สั้นเกิน → งานปกติถูก reclaim | Medium | lease จาก p99 จริง (CLR-018) |
| Ordering ต่อ entity เสียไป | Medium | partition key = entity id |

---

## Alternatives Considered

| Option | ทำไมไม่เลือก |
|---|---|
| Exactly-once (transactional outbox + dedup ปลายทาง) | ต้องมีหลักฐาน/idempotency ที่ปลายทาง ซึ่งยังไม่มี → ห้ามอ้าง |
| คง polling DB + `LAST_MODIFIED` CAS | ขาด lease/reaper → ค้างถาวร (ปัญหาปัจจุบัน) |
| Leader-only worker | scale ไม่ได้ + SPOF |
| เลือก broker ก่อนออกแบบ | ผูก vendor ก่อนมี benchmark (ขัด ADR-005) |

---

## Compliance & Verification

| # | ตรวจอย่างไร |
|---|---|
| 1 | ไม่มีข้อความ "exactly-once" ในโค้ด/เอกสาร (grep gate) |
| 2 | Chaos test: kill worker กลาง processing → event ถูก reclaim + processed once (observable) |
| 3 | Chaos test: reaper race → fencing ป้องกัน double commit |
| 4 | Financial operation ไม่ถูก retry (unit test บน policy) |
| 5 | Replay ต้องมี actor + reason + audit |
| 6 | Dead letter มี payload ที่ mask PII |

---

## Open Items

ADR-005 (broker), ADR-006 (logging storage), CLR-018 (volume), CLR-042 (recovery per integration), CLR-054/055 (legacy runbook/stuck events)
