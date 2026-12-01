# ADR-002 — แยก API และ Worker Deployment (Shared Domain/Application)

| | |
|---|---|
| **Status** | APPROVED |
| **Date** | 2026-12-01 |
| **Related** | ADR-001, ADR-005, ADR-012 |

## Context

Legacy รวม 3 worker thread pools ไว้ใน web application เดียวกัน (`ContextManager` → `AsynchronousFlow`, `AsynchronousResponseFlow`, `NotifyFlow`) ทำให้:
- scale ไม่แยก (ขยาย API = ขยาย worker ด้วย)
- worker ล่ม = API ล่ม (single failure domain)
- ไม่มี backpressure ที่ชัดเจน

## Decision

แยกเป็น **สอง deployment** จาก codebase เดียว:

| Deployment | หน้าที่ | Scale |
|---|---|---|
| `apps/api` | REST API, auth, validation, synchronous use cases | ตาม RPS (HPA) |
| `apps/worker` | async processing, integration adapters, scheduled jobs, outbox relay | ตาม queue depth / lag |

ทั้งสอง **ใช้ `domain` + `application` module ร่วมกัน** (ไม่ copy logic) ต่างกันเฉพาะ adapter/handler ที่ wire เข้ามา

**ข้อบังคับ:**
1. Business logic ต้องอยู่ใน `domain`/`application` เท่านั้น — ห้ามอยู่ใน controller หรือ consumer
2. Worker ต้อง idempotent (idempotency key ต่อ message/job)
3. API ต้องไม่ทำ long-running work แบบ synchronous เกิน timeout ที่กำหนด → ส่งเข้า queue แล้วตอบ 202
4. ห้ามใช้ in-memory state ข้าม request (ไม่มี sticky session)
5. Shared code ห้ามมี `main()` หรือ `@SpringBootApplication` ของตัวเอง

## Consequences

**Positive:** scale แยก, failure isolation, ปรับ worker concurrency ได้โดยไม่กระทบ API, ตรงกับ NFR (independent scaling)

**Negative / Risks:**
- ต้องมีสัญญา (contract) ชัดเจนระหว่างสอง process (ผ่าน DB outbox/queue) → ผูกกับ ADR-005
- เสี่ยง logic duplication ถ้า discipline ต่ำ (mitigate: ArchUnit R6 + code review)

## Alternatives

| ทางเลือก | เหตุผล |
|---|---|
| Deployment เดียว (all-in-one) | ไม่ตอบ NFR independent scaling |
| แยกเป็น microservice ต่อ worker type | เร็วเกินไป (ADR-001) |

## Verification

- K8s: 2 Deployment, 2 HPA, แยก resource limits
- Test: load test ยืนยันว่า API latency ไม่ขึ้นกับ worker backlog (`PERF-003`)
- ArchUnit: `apps/api` และ `apps/worker` ไม่มี business rule
