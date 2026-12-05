# Decision and Approval Register

> Last reviewed: 2026-12-05.

| ID | Decision | Authority role | Evidence | Status |
|---|---|---|---|---|
| DEC-01 | Modular monolith / separate API and Worker direction | Architecture Owner | Blueprint ADR-001/002; verify approval record | `DOCUMENTED` |
| DEC-02 | PostgreSQL isolated POC; Oracle eventual target | Architecture Owner + DBA | ADR-004; Oracle compatibility outstanding | `DOCUMENTED` |
| DEC-03 | OIDC/BFF for new UI; legacy consumers retain contracts | IAM/API Owners | ADR-007, ADR-015 | `DOCUMENTED` |
| DEC-04 | Evaluation/import of `legacy/sql/NORMALISED_EVENT.sql` into isolated PostgreSQL POC as synthetic/test data without sensitive data, conditional on inspection | User authorization in the master prompt; Data/Security review for the safety condition | Source hash and streaming scan recorded in package 22; sensitive-domain keyword hits require value-safe classification | Scope `APPROVED`; content-safety condition `NEED_CLARIFICATION` |
| DEC-05 | First business vertical slice and scope | Business Owner | Approval artifact not found in inspected baseline | `NEED_CLARIFICATION` |
| DEC-06 | Active integrations and contracts | Provider/Consumer/API Owners | Sprint 18: 0/301 contract-test-ready | `NEED_CLARIFICATION` |

Record approval source, approver role, date, scope, review trigger and evidence link before changing status to `APPROVED`.
