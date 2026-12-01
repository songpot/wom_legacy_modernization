# ADR-005 — Message Broker Selection

| | |
|---|---|
| **Status** | **OPEN** — ยังไม่เลือก (ต้องประเมินด้วย workload + benchmark) |
| **Date** | 2026-12-01 |
| **Related** | ADR-002, ADR-006 · `integration/message-broker-evaluation.md`, `performance/` |

## Context

Legacy ใช้ **DB เป็น queue**: ตาราง `NORMALISED_EVENT` + 3 thread pools poll (ไม่มี lock ที่ยืนยันได้ — UNK-013) ทำให้เกิด duplicate processing, ไม่มี backpressure, และ scale ไม่ได้ (worker ผูกกับ JVM เดียว)

ADR-002 แยก Worker deployment → ต้องการกลไกส่งงานจาก API ไป Worker และระหว่าง adapter ที่ **ทนทาน + idempotent + scale ได้**

## Decision

**ยังไม่ตัดสิน** — กำหนดกระบวนการตัดสินใจและเกณฑ์ให้ชัด แล้ววัดจริงก่อนเลือก

### เกณฑ์การประเมิน (ถ่วงน้ำหนัก)

| เกณฑ์ | น้ำหนัก | ตัวชี้วัด |
|---|---|---|
| Throughput/latency ที่ปริมาณงานจริง | 25% | msg/s, p99 latency (วัดด้วย benchmark) |
| Delivery semantics ที่ต้องการ (at-least-once + idempotency) | 20% | มี dedup/ordering ตามต้องการ |
| Operational burden (ทีม/แพลตฟอร์ม) | 20% | HA, upgrade, monitoring, on-call |
| Ecosystem (Spring Boot 4.2 / K8s / OTel) | 15% | official starter, tracing |
| Coexistence กับ Oracle + outbox | 10% | transactional outbox pattern รองรับ |
| Licensing/cost | 10% | — |

### ตัวเลือกที่ต้องประเมิน (อย่างน้อย)

| Candidate | ข้อดี | ข้อควรระวัง |
|---|---|---|
| **Kafka** | throughput สูง, replay ได้, ecosystem แข็ง | ops หนัก, ordering ต่อ partition, ต้องมี schema registry |
| **RabbitMQ** | routing ยืดหยุ่น, ง่ายกว่า Kafka | throughput ต่ำกว่า, quorum queue tuning |
| **Cloud queue (SQS/managed)** | ops ต่ำ | vendor lock-in, อาจไม่ตรง ISM-05 |
| **DB outbox + polling (interim)** | ไม่เพิ่ม infra, ใช้ Oracle/PG ที่มี | throughput จำกัด, ต้อง lock ที่ถูกต้อง |

## Interim Decision (ไม่ผูก vendor)

ระหว่างที่ ADR ยัง OPEN:
- ใช้ **Transactional Outbox** (ตาราง `outbox_event` — ตารางใหม่ ต้องอนุมัติตาม approval process)
- Worker อ่านด้วย `SELECT … FOR UPDATE SKIP LOCKED` (PG) / `FOR UPDATE NOWAIT` + batch (Oracle — ต้อง compatibility test)
- interface `MessagePublisher` / `MessageConsumer` ใน `application` port → เปลี่ยน implementation ได้โดยไม่แก้ domain

## Consequences

- ✅ ไม่บล็อก Sprint 1–2 (ใช้ outbox ได้)
- ⚠️ ต้องออกแบบ idempotency ตั้งแต่ต้น (ไม่ว่า broker ใด)
- ⚠️ ต้องมี benchmark จริงก่อนเลือก (ห้ามเลือกจากความนิยม)

## Verification / Exit criteria สำหรับปิด ADR

1. Benchmark บน workload ตัวแทน (CLR-018: events/day) ≥ 3 เท่าของ peak
2. PoC HA (node loss) ไม่ทำให้ message หาย
3. Spring Boot 4.2 compatibility ยืนยัน
4. ผล benchmark + ตาราง scored comparison บันทึกใน `integration/message-broker-evaluation.md`
5. อนุมัติโดย Architect + Platform

## References

`integration/message-broker-evaluation.md`, `deployment/environment-architecture.md`
