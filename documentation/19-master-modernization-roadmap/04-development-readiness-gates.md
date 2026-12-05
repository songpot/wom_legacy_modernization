# Development Readiness Gates

> Last reviewed: 2026-12-05.

A real business slice may start only after evidence is recorded for each applicable gate.

| Gate | Minimum evidence | Current status |
|---|---|---|
| Business | Accountable role; approved process, rules, exceptions and acceptance cases | `NOT_VERIFIED` |
| API/Integration | Approved contract, consumers, auth, errors, idempotency and test environment | `NOT_VERIFIED` |
| Data | Approved mapping, ownership, schema changes, retention and safe fixtures | `NOT_VERIFIED` |
| Security | Identity, authorization, threat review, sensitive-data handling and test plan | `NOT_VERIFIED` |
| Technical | Module boundary, observability, failure/recovery and deployment design | `NOT_VERIFIED` |
| QA | Traceability, repeatable verification and acceptance owner | `NOT_VERIFIED` |
| Operations | Monitoring, support, rollback and environment ownership | `NOT_VERIFIED` |

Existing POC code/tests are evidence of implementation only where linked; they do not pass business, Oracle, SIT/UAT or production gates. Overall gate: `BLOCKED` pending P0 items in [risk register](07-risk-and-issue-register.md).
