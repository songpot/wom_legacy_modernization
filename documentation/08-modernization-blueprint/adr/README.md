# Architecture Decision Records — Index

> เลข ADR ในชุดนี้เป็น **canonical** — เอกสารอื่นต้องอ้างตามนี้
> สถานะ: `APPROVED` =  decision ล่าสุดที่อนุมัติแล้ว · `PROPOSED` = ข้อเสนอของทีม (ต้องอนุมัติ) · `OPEN` = ยังไม่ตัดสิน

| ADR | หัวข้อ | สถานะ | หมายเหตุ |
|---|---|---|---|
| [ADR-001](ADR-001-modular-monolith.md) | Modular Monolith + module boundaries | APPROVED | |
| [ADR-002](ADR-002-api-worker-deployment.md) | แยก API / Worker deployment, shared domain | APPROVED | |
| [ADR-003](ADR-003-spring-boot-and-java-version.md) | Spring Boot & Java version | **APPROVED (framework) / version = NOT FINALIZED** | revised — ต้องมี compatibility spike (U-1…U-7) |
| [ADR-004](ADR-004-database-strategy-poc-to-oracle.md) | **Database strategy: POC ≠ Oracle, Production = Oracle** | APPROVED (revised 2) | PostgreSQL = **candidate**, ไม่ใช่ final |
| [ADR-005](ADR-005-message-broker.md) | Message broker selection | OPEN | ต้อง benchmark |
| [ADR-006](ADR-006-transaction-logging.md) | Transaction logging architecture | APPROVED (หลักการ 5 ชั้น) | **storage = NOT COMMITTED** (revised) |
| [ADR-007](ADR-007-authentication.md) | Authentication & Web/API boundary | APPROVED | OIDC+BFF = Web UI เท่านั้น (revised) |
| [ADR-008](ADR-008-integration-configuration.md) | Integration configuration management | APPROVED | |
| [ADR-009](ADR-009-legacy-coexistence.md) | Legacy coexistence & write ownership (4 มิติ) | APPROVED | `CUSTOMER` ownership = **OPEN** (CLR-032) |
| [ADR-010](ADR-010-frontend-stack.md) | Frontend stack (Next.js/TS/AntD) | APPROVED | |
| [ADR-011](ADR-011-persistence-portability.md) | Persistence portability | APPROVED | |
| [ADR-012](ADR-012-deployment-platform.md) | Deployment platform (Docker/Harbor/K8s) | APPROVED | |
| [ADR-013](ADR-013-database-compatibility.md) | **Database compatibility (POC ↔ Oracle)** | APPROVED (หลักการ) | สถานะรายการ = NOT_TESTED จนมีหลักฐาน |
| ADR-014 | *(สงวนเลข — ยังไม่มีเอกสาร)* | — | จะใช้สำหรับ broker/logging storage เมื่อตัดสิน |
| [ADR-015](ADR-015-legacy-rest-api-compatibility.md) | **Legacy REST API contract compatibility (freeze)** | APPROVED (หลักการ) | inventory ยังไม่ครบ (CLR-034…037) |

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
