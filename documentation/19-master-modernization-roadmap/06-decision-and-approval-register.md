# Decision and Approval Register

| ID | Decision | Authority role | Evidence | Status |
|---|---|---|---|---|
| DEC-01 | Modular monolith / separate API and Worker direction | Architecture Owner | Blueprint ADR-001/002; verify approval record | `DOCUMENTED` |
| DEC-02 | PostgreSQL isolated POC; Oracle eventual target | Architecture Owner + DBA | ADR-004; Oracle compatibility outstanding | `DOCUMENTED` |
| DEC-03 | OIDC/BFF for new UI; legacy consumers retain contracts | IAM/API Owners | ADR-007, ADR-015 | `DOCUMENTED` |
| DEC-04 | Classification of `legacy/sql/NORMALISED_EVENT.sql` for POC use | Data + Security Owners | Prompt asserts approval; 1,788,057,247-byte file was not parsed | `NEED_CLARIFICATION` |
| DEC-05 | First business vertical slice and scope | Business Owner | Approval artifact not found in inspected baseline | `NEED_CLARIFICATION` |
| DEC-06 | Active integrations and contracts | Provider/Consumer/API Owners | Sprint 18: 0/301 contract-test-ready | `NEED_CLARIFICATION` |

Record approval source, approver role, date, scope, review trigger and evidence link before changing status to `APPROVED`.
