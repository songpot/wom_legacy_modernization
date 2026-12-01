# Architecture Decision Records — Index

> เลข ADR ในชุดนี้เป็น **canonical** — เอกสารอื่นต้องอ้างตามนี้
> สถานะ: `APPROVED` =  decision ล่าสุดที่อนุมัติแล้ว · `PROPOSED` = ข้อเสนอของทีม (ต้องอนุมัติ) · `OPEN` = ยังไม่ตัดสิน

| ADR | หัวข้อ | สถานะ | หมายเหตุ |
|---|---|---|---|
| [ADR-001](ADR-001-modular-monolith.md) | Modular Monolith + module boundaries | APPROVED | |
| [ADR-002](ADR-002-api-worker-deployment.md) | แยก API / Worker deployment, shared domain | APPROVED | |
| [ADR-003](ADR-003-spring-boot-and-java-version.md) | Spring Boot & Java version | APPROVED (version = PROPOSED) | อิง lifecycle ณ พ.ย. 2026 |
| [ADR-004](ADR-004-database-strategy-poc-to-oracle.md) | **Database strategy: POC ≠ Oracle, Production = Oracle** | APPROVED (revised) | ฉบับ revise ของเดิม |
| [ADR-005](ADR-005-message-broker.md) | Message broker selection | OPEN | ต้อง benchmark |
| [ADR-006](ADR-006-transaction-logging.md) | Transaction logging architecture | APPROVED | storage = PROPOSED |
| [ADR-007](ADR-007-authentication.md) | Provider-independent authentication | APPROVED | provider = OPEN |
| [ADR-008](ADR-008-integration-configuration.md) | Integration configuration management | APPROVED | |
| [ADR-009](ADR-009-legacy-coexistence.md) | Legacy coexistence & write ownership | APPROVED | |
| [ADR-010](ADR-010-frontend-stack.md) | Frontend stack (Next.js/TS/AntD) | APPROVED | |
| [ADR-011](ADR-011-persistence-portability.md) | Persistence portability | APPROVED | |
| [ADR-012](ADR-012-deployment-platform.md) | Deployment platform (Docker/Harbor/K8s) | APPROVED | |

## เทมเพลต ADR

```
# ADR-xxx — Title
Status: PROPOSED | APPROVED | SUPERSEDED | REJECTED
Date: YYYY-MM-DD
Deciders: ...
Context / Problem
Decision
Consequences (positive / negative / risks)
Alternatives considered
Compliance & verification
Related decisions / references
```

## กติกา

- ห้ามแก้ ADR ที่ APPROVED แล้วให้เปลี่ยนความหมาย — ต้องออก ADR ใหม่ที่ `supersede`
- ADR-004 ฉบับนี้ **แทน** ข้อความ "Database: existing Oracle (เดียว)" ที่เคยอยู่ใน `05-architecture/03`
- ADR-004 ยังคงชื่อเดิม (เลขเดิม) แต่เนื้อหาฉบับ revise ระบุชัดว่าเป็น POC→Oracle strategy
