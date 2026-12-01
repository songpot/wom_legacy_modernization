# ADR-001 — Modular Monolith

| | |
|---|---|
| **Status** | APPROVED |
| **Date** | 2026-12-01 |
| **Deciders** | Enterprise Architecture, Principal Architect |
| **Supersedes** | — |
| **Related** | ADR-002, ADR-011 |

## Context

Legacy มี two-app + shared-DB (PHP + Java) ที่ไม่มี boundary (ดู `05-architecture/02`). การเริ่มด้วย microservices ทันทีจะเพิ่ม operational cost และเสี่ยงต่อการถอด business logic ที่ยังไม่เข้าใจ (FlowUtil 18.8k LOC, R-AR-01)

## Decision

ใช้ **Modular Monolith**: deployable เดียวต่อ process (`apps/api`, `apps/worker` ตาม ADR-002) แต่ภายในแบ่ง **module (bounded context)** ชัดเจน:

`credit` · `customer` · `payment` · `order` · `event` · `attachment` · `integration` · `iam`

**Dependency rules (บังคับด้วย ArchUnit):**
- R1 `domain` ไม่ขึ้นกับเทคโนโลยี
- R2 `application` ใช้ port (interface) ไม่ขึ้นกับ `infrastructure`
- R3 `infrastructure` implement port
- R4 ข้าม module ผ่าน application port / domain event เท่านั้น
- R5 native SQL เฉพาะใน `infrastructure` repository adapter
- R6 `apps/*` มีเฉพาะ wiring/handler

## Consequences

**Positive**
- ลด distributed complexity; transaction boundary ง่าย; test ได้ด้วย Testcontainers
- แยก module ได้ภายหลังโดยไม่ต้องรื้อ domain

**Negative / Risks**
- อาจเกิด "big ball of mud" ถ้าไม่บังคับ ArchUnit (mitigate: build fail เมื่อ violate)
- Shared JVM อาจมี noisy-neighbor ระหว่าง module (mitigate: bulkhead + resource isolation)

## Alternatives considered

| ทางเลือก | เหตุผลที่ไม่เลือก |
|---|---|
| Microservices ทันที | ไม่มี boundary ที่ยืนยันได้ + ทีมยังไม่มี ops maturity สำหรับ distributed tracing/SAGA หลาย service |
| คง two-app (PHP+Java) | หนี้ทางเทคนิค/ความปลอดภัยสูง (SEC-001/002/009) |
| Rewrite as serverless | ไม่เหมาะกับ Telnet/HLR long-lived connections และ transaction กับ Oracle |

## Compliance & verification

- CI: ArchUnit test ต้องผ่าน (rule R1–R6)
- Code review checklist: ห้าม cross-module entity import
- ทุก module ต้องมี `module-info`-style package boundary + README ของ module

## References

`05-architecture/03-target-architecture.md`, `architecture-decision-baseline.md` §3
