# Dependency Matrix

> Last reviewed: 2026-12-05. Dependencies are logical gates; dates and durations remain intentionally unset.

```mermaid
flowchart LR
  B[Business scope and rules] --> C[Contract and consumer ownership]
  B --> D[Data classification and Oracle metadata]
  C --> S[Security and identity decisions]
  D --> V[Approved vertical slice]
  S --> V
  C --> V
  V --> I[Implementation and repeatable CI]
  I --> T[SIT and compatibility evidence]
  T --> U[UAT and security acceptance]
  U --> P[Production architecture and operations gates]
  P --> M[Rehearsed migration/cutover]
```

The critical path is currently blocked before vertical-slice selection by business scope, data/DB evidence, contract ownership (where needed), and security decisions. This is a dependency view, not a scheduled project plan.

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
