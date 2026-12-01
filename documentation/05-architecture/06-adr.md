# 05.6 — ADR Index (pointer)

> ADR ทั้งหมดอยู่ใน [`../08-modernization-blueprint/adr/`](../08-modernization-blueprint/adr/README.md) — ไม่มีข้อสรุปซ้ำสองที่

| ADR | หัวข้อ | สถานะ |
|---|---|---|
| ADR-001 | Modular Monolith | APPROVED |
| ADR-002 | API / Worker deployment แยก (shared domain) | APPROVED |
| ADR-003 | Spring Boot & Java version | APPROVED (framework) — **version NOT FINALIZED** |
| ADR-004 | **Database strategy: POC ≠ Oracle / Production = Oracle** | APPROVED — PostgreSQL = candidate |
| ADR-005 | Message broker | OPEN |
| ADR-006 | Transaction logging | APPROVED (หลักการ) — storage not committed |
| ADR-007 | Authentication & Web/API boundary | APPROVED — OIDC+BFF = Web UI only |
| ADR-008 | Integration configuration management | APPROVED |
| ADR-009 | Legacy coexistence & write ownership (4 มิติ) | APPROVED — `CUSTOMER` = OPEN |
| ADR-010 | Frontend stack | APPROVED |
| ADR-011 | Persistence portability | APPROVED |
| ADR-012 | Deployment platform | APPROVED |
| ADR-013 | Database compatibility (POC ↔ Oracle) | APPROVED (หลักการ) |
| ADR-014 | *(สงวนเลข)* | — |
| ADR-015 | **Legacy REST API contract compatibility (freeze)** | APPROVED (หลักการ) |

**Baseline:** [`../08-modernization-blueprint/architecture-decision-baseline.md`](../08-modernization-blueprint/architecture-decision-baseline.md)
