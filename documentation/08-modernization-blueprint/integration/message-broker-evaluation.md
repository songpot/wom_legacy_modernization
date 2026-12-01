# Message Broker Evaluation

> สถานะ: **OPEN** (ADR-005) — เอกสารนี้คือ **แผนประเมิน** ไม่ใช่ข้อสรุป
> กฎ: ห้ามเลือกจากความนิยม — ต้องมี benchmark + scored comparison

## 1. Workload ที่ต้องรองรับ (ต้องวัดจริง — CLR-018)

| ประเภทงาน | ลักษณะ | ตัวอย่าง |
|---|---|---|
| Order/Event ingestion | burst, at-least-once | event จาก CBS |
| Provisioning job | long-running, retry, ordering ต่อ MSISDN | HLR command sequence |
| Notification | fan-out, retry, low latency | CRM/SMS |
| Bulk import | large batch, chunked | BULK_LOAD |

| ตัวชี้วัดที่ต้องได้จาก ops |
|---|---|
| events/day, peak events/min |
| ขนาด message (avg/p99) |
| ต้องการ ordering ระดับใด (global / per key) |
| latency ที่ยอมรับได้ (วินาที/นาที) |
| retention ที่ต้องการ (replay) |

## 2. Candidate & เกณฑ์

| Candidate | Throughput | Ordering | Replay | Ops burden | Spring Boot 4.2 | หมายเหตุ |
|---|---|---|---|---|---|---|
| Kafka | สูงมาก | per-partition | ✅ | สูง | ✅ | ต้องมี schema registry/ops |
| RabbitMQ | กลาง-สูง | per-queue | จำกัด | กลาง | ✅ | quorum queue |
| Cloud queue (managed) | สูง | จำกัด | จำกัด | ต่ำ | ✅ | vendor lock-in |
| DB outbox (interim) | ต่ำ-กลาง | ตาม DB | ✅ (ตาราง) | ต่ำ | ✅ (ไม่มี dependency) | ใช้ระหว่างรอ ADR |

## 3. Scoring Model (ถ่วงน้ำหนัก)

| เกณฑ์ | น้ำหนัก |
|---|---|
| Throughput/latency vs workload จริง | 25 |
| Delivery semantics + idempotency support | 20 |
| Operational burden (ทีม/platform) | 20 |
| Ecosystem (SB 4.2, OTel, K8s) | 15 |
| Coexistence กับ outbox/Oracle | 10 |
| Cost/licensing | 10 |

## 4. Benchmark Plan (ต้องทำก่อนปิด ADR)

| Test | รายละเอียด | เกณฑ์ |
|---|---|---|
| B-1 Throughput | producer/consumer 1KB, 10KB | ≥ 3× peak |
| B-2 Latency | p50/p95/p99 end-to-end | ตาม SLO |
| B-3 Burst | spike 10× เป็นเวลา 5 นาที | ไม่มี message loss |
| B-4 Ordering | ต่อ key (MSISDN) | 100% ถูกต้อง |
| B-5 Redelivery | consumer ล่มกลางทาง | at-least-once + dedup ทำงาน |
| B-6 Replay | replay 1 ชม. | ทำได้ตามที่ต้องการ |
| B-7 HA | kill 1 node | ไม่มี data loss, recovery < 60s |
| B-8 Ops | upgrade/backup/monitoring | documented + ทำได้จริง |

## 5. Interim Architecture (ไม่ผูก vendor)

```java
// application port
public interface MessagePublisher { void publish(DomainMessage msg); }
public interface MessageConsumer { void subscribe(String topic, Handler h); }
```

- implementation แรก = `OutboxMessagePublisher` (เขียนตาราง `ORD_OUTBOX` ใน transaction เดียวกับ business change)
- relay job (worker) อ่าน outbox → ส่ง (ภายหลังเปลี่ยนเป็น broker ได้โดยไม่แก้ domain)
- **ต้องมี** idempotency key + dedup table (`CRD_IDEMPOTENCY` / generic)

## 6. Decision log (ต้องกรอกเมื่อปิด ADR)

| รายการ | ค่า |
|---|---|
| Workload ที่วัดได้ | `<pending>` |
| ผล benchmark | `<pending>` |
| Candidate ที่เลือก | `<pending>` |
| เหตุผล | `<pending>` |
| ผู้อนุมัติ | `<pending — มนุษย์>` |

> ห้าม AI เติมผล benchmark หรือเลือกผู้ให้บริการแทน
