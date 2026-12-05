# Dependency Matrix

| Dependency | Blocks | Owner role | Required evidence | Status |
|---|---|---|---|---|
| Business process, rules and exceptions | First vertical slice, UAT | Business Owner | Approved requirements and examples | `NEED_CLARIFICATION` |
| Active API/SOAP versions and consumer list | Compatibility, adapters | API Owner + Consumer/Provider Owners | Versioned contracts and approval | `NEED_CLARIFICATION` |
| Oracle object metadata and sandbox | Persistence and migration | DBA | Approved access, inventory, repeatable test | `NOT_VERIFIED` |
| Identity/session policy | Web production authentication | IAM/Security Owner | OIDC/BFF decisions and acceptance | `NOT_VERIFIED` |
| Environment/network/secret platform | SIT and deployment | Platform/Security Owner | Approved environment design | `NOT_VERIFIED` |
| Data classification and retention | Fixtures, import, observability | Data/Security Owner | Source-specific approval and controls | `NEED_CLARIFICATION` |
| Workload and service objectives | Sizing and performance gates | Business/Operations Owner | Peak, concurrency and latency targets | `NEED_CLARIFICATION` |
| Cutover ownership and reconciliation tolerances | Migration | Business/Data/Ops Owners | Signed runbook and rehearsal | `NOT_VERIFIED` |

No dependent work package inherits approval from a parent document or technical POC.
