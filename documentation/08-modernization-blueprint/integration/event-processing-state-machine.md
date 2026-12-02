# Event Processing State Machine

| | |
|---|---|
| **Status** | `PROPOSED_DESIGN` — vendor-neutral (broker ยังไม่เลือก, ADR-005 OPEN) |
| **Guarantee** | **At-least-once + Idempotency** — ❌ ไม่มีการอ้าง Exactly-Once |
| **Based on** | legacy `InsertEvent.java`, `AsynchronousFlow`, `NotifyFlow`, `adjustment_sms.php` |
| **วันที่** | 2026-12-02 |

---

## 1. Legacy mechanism ที่ต้องรักษาพฤติกรรม (หลักฐาน)

| กลไก legacy | หลักฐาน | ปัญหาที่ต้องแก้ |
|---|---|---|
| `NORMALISED_EVENT_TYPE_ID` = **1 Sync / 2 Async / 3 Notify** | comment ใน `InsertEvent.FilterAndNotifyEvent` (`call type (1=Syn,2=Asyn,3=Notify)`) | ต้องแยก lane ต่อ type |
| `EVENT_CLASS_CODE` = **0 Success / 1 Error / -2 Queue / -1 Process** | comment ใน source | mapping ตรงไปยัง state machine |
| `CASCADE_CARRIER_CODE` = reply status (0/1/-2/-1) | comment + `LockAsynResponseEvent` | เป็น **second dimension** (response lane) |
| Claim = `UPDATE … SET EVENT_CLASS_CODE=-1 WHERE id=? AND LAST_MODIFIED=? AND type IN (1,2) AND EVENT_CLASS_CODE=-2` | `LockAsynEvent` | ✅ optimistic claim ที่ถูกต้อง (CAS) |
| Claim (response) = `CASCADE_CARRIER_CODE` -2 → -1 | `LockAsynResponseEvent` | — |
| Claim (notify) = type=3, -2 → -1 | `LockNotifyEvent` | — |
| ปลดล็อก/คืนคิว = `-1` → `-2` | ไม่พบใน source | ❗ **ไม่มี reaper** — event ที่ worker ตายกลางทางจะค้าง `-1` ตลอดกาล |
| Worker = in-process thread pool `NoOfWorker` 4/32/64, `SleepTime` 2–5 s | `WOM*.properties`, `WorkerChild.java` | ต้องเปลี่ยนเป็น lease/heartbeat |
| ไม่มี heartbeat | ไม่พบใน source | ❗ **Gap หลัก** |
| Sequence = `MY_NEXTVAL('NORMALISED_EVENT')` | `InsertEvent.InsertEvent` | ต้องรักษา monotonic id |
| Parent/child = `PARENT_NORMALISED_EVENT_ID` | `InsertEvent`, `FilterAndNotifyEvent` | ต้องรักษา correlation |
| Notify fan-out = split `A_PARTY_ROUTE` ด้วย `,` แล้ว insert ทีละ route | `FilterAndNotifyEvent` | 1 event → N notify events |

> 🔎 **ข้อสรุปสำคัญ:** legacy ใช้ **optimistic claim ที่ถูกต้อง** แต่ **ไม่มี lease expiry / heartbeat / reaper** → ระบบใหม่ต้องเพิ่ม โดยไม่เปลี่ยน business semantics

---

## 2. State Model

### 2.1 States

| State | ความหมาย | legacy equivalent | ปลายทาง |
|---|---|---|---|
| `RECEIVED` | รับเข้า ยังไม่ validate | (insert ทันทีเป็น -2) | → VALIDATING |
| `VALIDATING` | ตรวจ schema/business precondition | ไม่มี (validate ใน flow) | → PROCESSING / REJECTED |
| `PROCESSING` | มี worker ถือ lease | `EVENT_CLASS_CODE=-1` | → SUCCEEDED / RETRY_PENDING / FAILED / MANUAL_REVIEW |
| `SUCCEEDED` | สำเร็จ (terminal) | `0` | — |
| `RETRY_PENDING` | รอ retry ตาม backoff | `-2` (queue) | → PROCESSING |
| `FAILED` | ล้มเหลวถาวร (terminal) | `1` | → (manual) REPLAY_PENDING |
| `REJECTED` | ข้อมูลไม่ถูกต้อง — ไม่ควร retry | ไม่มี | — (terminal) |
| `MANUAL_REVIEW` | ต้องให้คนตัดสิน | ไม่มี | → REPLAY_PENDING / CANCELLED |
| `CANCELLED` | ยกเลิกโดยผู้มีสิทธิ์ | ไม่มี | terminal |
| `REPLAY_PENDING` | ถูกส่งกลับเข้าคิวโดยเจตนา | (ทำมือ) | → PROCESSING |
| `DEAD_LETTER` | เกิน retry / poison | ไม่มี | → REPLAY_PENDING / CANCELLED |

> `DEAD_LETTER` เพิ่มจากรายการในโจทย์ เพราะต้องมีที่พักของ poison event (แยกจาก `FAILED`)

### 2.2 Transition Diagram

```mermaid
stateDiagram-v2
  [*] --> RECEIVED
  RECEIVED --> VALIDATING
  VALIDATING --> PROCESSING : valid
  VALIDATING --> REJECTED : invalid (no retry)
  PROCESSING --> SUCCEEDED : ok
  PROCESSING --> RETRY_PENDING : retryable error
  PROCESSING --> FAILED : permanent error
  PROCESSING --> MANUAL_REVIEW : uncertainty (network/financial)
  PROCESSING --> RETRY_PENDING : lease expired (reaper)
  RETRY_PENDING --> PROCESSING : backoff elapsed
  RETRY_PENDING --> DEAD_LETTER : max attempts
  RETRY_PENDING --> MANUAL_REVIEW : attempts exhausted (financial)
  MANUAL_REVIEW --> REPLAY_PENDING : operator approves
  MANUAL_REVIEW --> CANCELLED : operator rejects
  FAILED --> REPLAY_PENDING : operator approves
  DEAD_LETTER --> REPLAY_PENDING : operator approves
  REPLAY_PENDING --> PROCESSING
  SUCCEEDED --> [*]
  REJECTED --> [*]
  CANCELLED --> [*]
```

### 2.3 Transition Table (บังคับใช้ใน code)

| From | To | Trigger | เงื่อนไข | ใครทำ |
|---|---|---|---|---|
| RECEIVED | VALIDATING | accepted | — | worker |
| VALIDATING | PROCESSING | schema+precondition ok | — | worker |
| VALIDATING | REJECTED | invalid | **ห้าม retry** | worker |
| PROCESSING | SUCCEEDED | downstream ok | — | worker |
| PROCESSING | RETRY_PENDING | retryable error | attempts < max **และ operation ไม่ใช่ financial/irreversible** | worker |
| PROCESSING | FAILED | permanent error | — | worker |
| PROCESSING | MANUAL_REVIEW | uncertainty | operation เป็น financial/irreversible **หรือ** ผลไม่ชัด | worker |
| PROCESSING | RETRY_PENDING | lease expired | reaper เห็น lease หมดอายุ | reaper |
| RETRY_PENDING | PROCESSING | due | backoff elapsed | worker |
| RETRY_PENDING | DEAD_LETTER | attempts ≥ max | — | worker |
| MANUAL_REVIEW | REPLAY_PENDING | approved | มี actor + reason | operator |
| MANUAL_REVIEW | CANCELLED | rejected | มี actor + reason | operator |
| FAILED / DEAD_LETTER | REPLAY_PENDING | approved | มี actor + reason | operator |
| REPLAY_PENDING | PROCESSING | claimed | — | worker |

**ห้าม transition:** `SUCCEEDED → *`, `REJECTED → *`, `CANCELLED → *` (terminal), `PROCESSING → PROCESSING` (ต้องผ่าน lease)

---

## 3. Event Claiming & Lease

| องค์ประกอบ | ข้อกำหนด |
|---|---|
| Claim | atomic CAS: `UPDATE event SET state='PROCESSING', lease_owner=?, lease_until=now()+L, version=version+1 WHERE id=? AND state IN ('RECEIVED','RETRY_PENDING','REPLAY_PENDING') AND version=?` → ต้องได้ rowcount=1 |
| Lease length | **Proposed**: ต้องมากกว่า p99 ของ operation นั้น (วัดก่อน, CLR-018) — ห้ามตั้งเดา |
| Heartbeat | worker ต่อ lease ทุก `L/3` |
| Lease expiry | reaper สแกน `state='PROCESSING' AND lease_until < now()` → `RETRY_PENDING` + เพิ่ม `attempts` + audit |
| Reaper | job แยก (worker เดียว/leader election) — **ห้ามให้ worker ทุกตัวสแกนพร้อมกัน** |
| Fencing | ก่อน commit ผล ต้องตรวจว่า `lease_owner` ยังเป็นของตัวเอง (กัน worker ที่ถูก reaper ยึดไปแล้ว) |
| Max attempts | ต่อ operation class (ไม่ใช่ค่ากลาง — B3) |
| Idempotency | `idempotency_key` unique; ซ้ำ → คืนผลเดิม ไม่ execute ซ้ำ |

```mermaid
sequenceDiagram
  participant W as Worker
  participant DB as Event Store
  participant R as Reaper
  participant D as Downstream
  W->>DB: claim (CAS)
  DB-->>W: lease_until, version
  loop ทุก L/3
    W->>DB: heartbeat (extend lease, WHERE lease_owner=me)
  end
  W->>D: call (timeout ต่อระบบ)
  D-->>W: ok / error
  W->>DB: commit (WHERE lease_owner=me) → SUCCEEDED
  Note over R: ถ้า W ตาย → lease หมดอายุ
  R->>DB: PROCESSING + expired → RETRY_PENDING (audit)
```

---

## 4. Retry / Backoff

| Operation class | Retry | Backoff | Max attempts |
|---|---|---|---|
| Read-only | ✅ | exponential + jitter | ตั้งได้ ( proposed 3–5 ) |
| Idempotent write (พิสูจน์แล้ว) | ✅ | exponential + jitter | 3 |
| Non-idempotent write | ❌ | — | 1 (fail → MANUAL_REVIEW) |
| Financial / charging | ❌ | — | 1 (fail → MANUAL_REVIEW) |
| Irreversible (SMS) | ❌ | — | 1 (fail → DEAD_LETTER + operator) |
| Network mutation (HLR) | ❌ | — | 1 (fail → MANUAL_REVIEW + verify) |

> ❗ ค่า max attempts เป็น **PROPOSED** — ต้องยืนยันกับ Ops/Business (CLR-042) และ **ห้ามใช้ค่าเดียวกับทุกระบบ**

**Jitter บังคับ** — ป้องกัน thundering herd เมื่อ downstream กลับมา

---

## 5. Idempotency & Duplicate Detection

| ระดับ | Key | หลักฐาน/ที่มา |
|---|---|---|
| Inbound CBS | `EXTERNAL_FILE_RECORD_NR` (prefix `WS` = MVNO, `OTA` = OTA) | `InsertEvent.FilterAndNotifyEvent` — **มีอยู่จริง** |
| Event ภายใน | `NORMALISED_EVENT_ID` (จาก `MY_NEXTVAL`) | `InsertEvent` |
| Business operation ใหม่ | `idempotency_key` จาก client (`Idempotency-Key`) | POC spec (§5) |
| Credit tap | `(PRIMARY_IDENTITY, CREDIT_LIMIT_TYPE)` | `LogCreditLimitEvent` (UPDATE … WHERE PRIMARY_IDENTITY) |
| Notify fan-out | `(parent_event_id, A_PARTY_ROUTE)` | `FilterAndNotifyEvent` |

**กฎ:** duplicate ที่ตรวจพบ → **ไม่ execute** แต่บันทึก `duplicate_detected` metric + คืนผลเดิม (ถ้ามี)

---

## 6. Ordering

| ระดับ | ข้อกำหนด |
|---|---|
| ต่อ entity (เช่น MSISDN เดียวกัน) | **ต้องเรียงตามลำดับ** (legacy ทำได้เพราะ worker pool + optimistic claim ไม่รับประกัน — เป็น gap ที่ต้องยืนยัน) |
| ข้าม entity | ไม่รับประกัน |
| กลไก | partition key = entity id → single consumer ต่อ partition |
| Out-of-order detection | `sequence_no` ต่อ entity + reject/hold ถ้าเจอช่องว่าง |
| ⚠️ | **ห้ามอ้างว่า legacy เรียงลำดับ** — ต้องพิสูจน์ด้วย log ก่อน (CLR-054) |

---

## 7. Poison Event / Dead Letter

| ประเภท | ตัวอย่าง | การจัดการ |
|---|---|---|
| Malformed | JSON/XML เสีย | `REJECTED` (ไม่ retry) |
| Unknown event type | `EVENT_TYPE_CODE` ไม่รู้จัก | `REJECTED` + alert |
| Repeated failure | downstream ตอบ error เดิม | `DEAD_LETTER` หลัง max attempts |
| Oversized | payload ใหญ่ผิดปกติ | `REJECTED` |
| Loop | retry แล้วเกิด event ใหม่ซ้ำ | ตรวจ `PARENT_NORMALISED_EVENT_ID` depth |

**Dead letter ต้องมี:** เหตุผล, attempts, last error, payload (masked), trace, operator action log

---

## 8. Manual Replay

| ข้อ | ข้อกำหนด |
|---|---|
| สิทธิ์ | role เฉพาะ (`event:replay`) + ต้องมี reason |
| ขอบเขต | 1 event หรือ batch ที่ระบุ id ชัดเจน — **ห้าม replay ทั้งตาราง** |
| ก่อน replay | ต้องตรวจ downstream state (โดยเฉพาะ financial) |
| Audit | L1: actor, time, reason, before/after state |
| Rate | จำกัด (กัน replay ถล่ม downstream) |
| ห้าม | replay financial event โดยไม่ยืนยันสถานะจริงก่อน |

---

## 9. Worker Crash Recovery

| สถานการณ์ | พฤติกรรม |
|---|---|
| Worker ตายระหว่าง PROCESSING | lease หมดอายุ → reaper → `RETRY_PENDING` |
| Worker ตายหลัง downstream สำเร็จ แต่ก่อน commit | event ถูก retry → **duplicate ที่ downstream** → ต้องพึ่ง idempotency ของ downstream (หรือ mark `MANUAL_REVIEW` ถ้าไม่ idempotent) |
| Pod ถูก evict | เหมือนข้างบน |
| DB ล่ม | lease ทั้งหมดหยุด → หลัง recover reaper ทำงานต่อ |
| Deploy ใหม่ | graceful shutdown: หยุดรับ claim + คืน lease (`-1`→`RETRY_PENDING`) |

> ⚠️ เคส "success แต่ commit ไม่สำเร็จ" คือเหตุผลที่ต้องมี idempotency — **ห้ามแก้ด้วยการอ้าง exactly-once**

---

## 10. Reconciliation

| งาน | ความถี่ | ตรวจอะไร |
|---|---|---|
| Stuck events | ทุก 5 นาที | `PROCESSING` ที่ lease หมดอายุ (ควรเป็น 0 หลัง reaper) |
| Old RETRY_PENDING | ทุก 15 นาที | ค้างนานเกิน SLA |
| Dead letter growth | ทุกชั่วโมง | trend |
| Downstream vs event state | รายวัน | event = SUCCEEDED แต่ downstream ไม่มีข้อมูล (และกลับกัน) |
| Credit tap parity | รายวัน | `SUB_CREDIT_LIMIT` vs event 200/222 |
| Notify completeness | รายวัน | ทุก event ที่ต้อง notify มี notify event ครบ |

---

## 11. Backpressure & Concurrency

| กลไก | ข้อกำหนด |
|---|---|
| Queue depth limit | เมื่อเกิน → ชะลอ ingestion (shed load ที่ edge ไม่ใช่ทิ้งกลางทาง) |
| Per-integration concurrency | จำกัดต่อปลายทาง (bulkhead) — ห้ามให้ HLR ตายแล้วลาก CBS ตายด้วย |
| Worker pool | ปรับได้ต่อ lane (sync/async/notify) |
| Claim batch | จำกัดขนาด (เช่น 1–10) เพื่อ fairness |
| Fairness | กันไม่ให้ entity หนึ่งกิน worker ทั้งหมด |
| Shedding | 429/503 ที่ edge พร้อม `Retry-After` — **เฉพาะ endpoint ใหม่** (legacy contract ห้ามเปลี่ยน) |

> ❗ legacy ใช้ `NoOfWorker` เป็นตัวกำหนด concurrency ทั้งระบบ → ระบบใหม่ต้องแยกต่อ integration

---

## 12. Observability

| Metric | Type | ใช้ทำอะไร |
|---|---|---|
| `event_state_total{state}` | counter | เห็นค้าง/ไหล |
| `event_processing_duration` | histogram | เทียบ lease/timeout |
| `event_attempts` | histogram | เห็น poison |
| `event_lease_expired_total` | counter | worker สุขภาพ |
| `event_duplicate_total` | counter | คุณภาพ idempotency |
| `dead_letter_total` | counter | alert |
| `replay_total{actor}` | counter | audit/abuse |
| Trace | OTel | ต่อ event id + parent id |

**Alert (proposed):** stuck > 2× lease, dead letter > 0 ใหม่, duplicate spike, downstream error rate > baseline

---

## 13. Mapping legacy → new state (สำหรับ migration/parity test)

| legacy | new |
|---|---|
| `EVENT_CLASS_CODE = -2` | `RECEIVED` / `RETRY_PENDING` (ขึ้นกับว่าเคยพยายามแล้วหรือยัง) |
| `EVENT_CLASS_CODE = -1` | `PROCESSING` |
| `EVENT_CLASS_CODE = 0` | `SUCCEEDED` |
| `EVENT_CLASS_CODE = 1` | `FAILED` |
| `CASCADE_CARRIER_CODE = -2/-1/0/1` | response lane (state เดียวกัน แต่คนละ field) |
| `NORMALISED_EVENT_TYPE_ID = 1/2/3` | lane: sync / async / notify |
| event ที่ค้าง `-1` ไม่มีใครปลด | **`MANUAL_REVIEW`** (ต้อง backfill ตอน migrate — CLR-055) |

---

## 14. สิ่งที่ห้าม

| ❌ | เหตุผล |
|---|---|
| ประกาศ exactly-once | ไม่มีหลักฐาน |
| Retry ทุก operation ด้วยค่าเดียวกัน | B3 |
| ให้ worker ทุกตัวเป็น reaper | race + load |
| Replay ทั้งตาราง | downstream ถล่ม |
| ใช้ DB row lock ยาวระหว่างเรียก network | connection หมด |
| เปลี่ยน state ด้วย `UPDATE` ที่ไม่มี condition | สูญเสีย CAS |

---

## 15. Open Items

| ID | เรื่อง | Owner |
|---|---|---|
| CLR-018 | ปริมาณ event/วัน (กำหนด lease, pool, backoff) | Ops |
| CLR-042 | recovery policy ต่อ integration | Integration Owner |
| CLR-054 | legacy ordering/runbook จริง (**ใหม่**) | Ops |
| CLR-055 | event ที่ค้าง `-1` ใน production มีเท่าไร (**ใหม่ — ต้อง DBA**) | DBA + Ops |
| ADR-005 | broker selection | Architect |
| ADR-017 (ใหม่) | event processing guarantee & storage | Architect |

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | กำหนด state machine ของ event processing ที่ปลอดภัยภายใต้ concurrency |
| **Scope** | event ingestion → claim → process → success/retry/fail/manual |
| **Evidence / Source** | `InsertEvent.java` (CAS, ไม่มี lease), `EVENT_CLASS_CODE` semantics |
| **Decision / Recommendation** | at-least-once + lease + reaper + idempotency (ADR-017); ไม่มี exactly-once |
| **Open Questions** | CLR-018 (ปริมาณ), CLR-055 (event ค้าง), ADR-005 (broker) |
| **Risks** | lease/reaper ผิด → งานซ้ำหรือค้างถาวร |
| **Acceptance Criteria** | ทุก transition มีเงื่อนไข + ผู้กระทำ + audit; duplicate ถูกตรวจได้ |
| **Related Documents** | ADR-017, `integration-reliability-matrix.md`, `../technical-spikes/spike-worker-outbox.md` |
