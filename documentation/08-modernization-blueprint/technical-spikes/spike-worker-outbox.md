# Spike 5 — Worker / Outbox / Lease

| | |
|---|---|
| **Purpose** | พิสูจน์ว่า worker model (lease + claim + idempotency + reconciliation) ทำงานถูกภายใต้ concurrency และ crash |
| **Scope** | design เท่านั้น — ยังไม่ผูก broker (ADR-005 OPEN); ทดสอบบน POC DB |
| **Evidence / Source** | `InsertEvent.java` (CAS claim, ไม่มี lease/reaper), `WorkerChild.java` (in-process pool, `NoOfWorker`), `WOM*.properties`, ADR-017 |
| **Decision / Recommendation** | **At-least-once + idempotency** — ห้ามอ้าง exactly-once |
| **Status** | **`NOT_EXECUTED`** |
| **วันที่** | 2026-12-02 |
| **Related** | ADR-017, ADR-005, `integration/event-processing-state-machine.md`, `integration/integration-reliability-matrix.md`, `technical-spikes/spike-poc-database.md` |

---

## 1. สมมติฐานที่ต้องทดสอบ

| ID | สมมติฐาน | ถ้าผิด |
|---|---|---|
| H-1 | CAS claim + lease ป้องกัน double processing ได้ | ต้องมี fencing ที่แข็งกว่านี้ |
| H-2 | Reaper ปลด lease ที่หมดอายุได้โดยไม่แย่งงานที่ยังวิ่งอยู่ | งานซ้ำเพิ่ม |
| H-3 | Heartbeat ต่ออายุ lease ได้แม้งานยาว | ต้องออกแบบ lease ต่อขั้น |
| H-4 | Idempotency key กัน duplicate side-effect ได้ | ต้องมี dedup ที่ปลายทาง |
| H-5 | Backpressure ทำงาน (ชะลอ ingestion ไม่ทิ้งงาน) | ข้อมูลหายหรือระบบล้ม |
| H-6 | Reconciliation ตรวจความไม่ตรงได้ | ตรวจไม่พบ = แย่กว่าการไม่มี |

---

## 2. Test Matrix

| ID | สถานการณ์ | วิธี | เกณฑ์ผ่าน | ผล |
|---|---|---|---|---|
| W-1 | concurrent workers 2–4 ตัว แย่ง event เดียว | ยิง event 1,000 ตัว, worker 4 | แต่ละ event ถูก process **1 ครั้ง** (observable) | `PENDING` |
| W-2 | worker crash กลาง processing | kill -9 ระหว่างงาน | lease หมดอายุ → reclaim → process สำเร็จ | `PENDING` |
| W-3 | lease expiry ขณะงานยังวิ่ง (heartbeat ขาด) | ตัด heartbeat | ต้องไม่ commit ซ้ำ (fencing) | `PENDING` |
| W-4 | duplicate delivery | ส่ง event ซ้ำด้วย idempotency key เดิม | side-effect เกิดครั้งเดียว | `PENDING` |
| W-5 | retry + backoff | downstream fail ชั่วคราว | retry ตาม policy + jitter, ไม่ถล่ม | `PENDING` |
| W-6 | poison event | downstream fail ตลอด | ถึง max → DEAD_LETTER + alert | `PENDING` |
| W-7 | manual replay | replay จาก dead letter | audit + process ใหม่ + ไม่ duplicate | `PENDING` |
| W-8 | backpressure | ใส่ event เกิน capacity | ชะลอที่ edge, ไม่ทิ้ง, latency bounded | `PENDING` |
| W-9 | graceful shutdown | SIGTERM ระหว่างงาน | คืน lease, ไม่มีงานค้าง | `PENDING` |
| W-10 | ordering ต่อ entity | event หลายตัวของ entity เดียว | เรียงตามลำดับ (ถ้าเลือก partition key) | `PENDING` |
| W-11 | reconciliation | จงใจทำให้ข้อมูลไม่ตรง | job ตรวจพบภายในรอบ | `PENDING` |
| W-12 | DB restart | restart POC DB กลางงาน | ระบบกลับมาทำงาน, ไม่มี event หาย | `PENDING` |

> ทุกข้อต้องมี **หลักฐาน observable** (log/metric/row count) ไม่ใช่ "ดูแล้วเหมือนทำงาน"

---

## 3. Outbox (ถ้าเลือกใช้)

| ประเด็น | ต้องพิสูจน์ |
|---|---|
| atomicity | เขียน business row + outbox row ใน transaction เดียว |
| relay | relay ส่งแล้ว mark sent (at-least-once) |
| duplicate | relay crash หลังส่ง → duplicate → idempotency ที่ปลายทาง |
| ordering | outbox ต่อ aggregate ต้องเรียง |
| cleanup | retention ของ outbox row (ต้องอนุมัติ) |

> ❗ Outbox ไม่ได้ให้ exactly-once — ให้ **atomicity ระหว่าง DB กับข้อความ**

---

## 4. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | W-1…W-12 ผ่าน พร้อมหลักฐาน |
| AC-2 | ไม่มีข้อความ "exactly-once" ในโค้ด/เอกสารที่ spike สร้าง |
| AC-3 | crash/lease/fencing test มี negative case (จับ duplicate ได้จริง) |
| AC-4 | metric ที่ใช้ตัดสินมีอยู่จริง (ไม่ใช่ log อย่างเดียว) |
| AC-5 | ผลถูกบันทึก + link ใน ADR-017 |

---

## 5. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| ADR-005 | broker (ถ้าใช้) | Architect | OPEN |
| CLR-018 | ปริมาณ event (กำหนด lease/pool) | Ops | OPEN |
| CLR-042 | retry policy ต่อ integration | Integration Owner | PARTIAL |
| CLR-055 | event ค้าง `-1` ใน legacy (กรณี migrate) | DBA + Ops | OPEN |

---

## 6. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| ทดสอบบน DB เดียวกับ POC ที่ข้อมูลน้อย → ผลไม่จริง | Medium | ใช้ 10k+ rows + concurrency จริง |
| เข้าใจผิดว่า lease = exactly-once | **High** | เอกสาร + test ที่แสดง duplicate |
| Broker ยังไม่เลือก → ออกแบบผูก vendor | High | port/adapter |
| Reaper race ไม่ถูกทดสอบ | **High** | W-3 |

---

## 7. Related Documents

- ADR-017 — event processing decision
- `integration/event-processing-state-machine.md` — states/transition
- `integration/integration-reliability-matrix.md` — retry ต่อระบบ
- `integration/integration-recovery-runbook.md` — manual recovery
- `technical-spikes/spike-poc-database.md` — DB ที่ใช้ทดสอบ
