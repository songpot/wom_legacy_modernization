# 14 — Reliable Order Processing (POC)

## Status

This sprint extends the existing Order/Outbox/SOAP foundation with a lease-based worker, bounded technical retries, a local synthetic SOAP server, order visibility APIs, and operational metrics. Verification ran in an isolated Compose project and database volume. `mvn -B clean verify` completed with **116 tests, 0 failures, 0 errors**; Web typecheck passed; Compose image builds passed; and the synthetic Chromium order flow passed **1/1**. The verification containers were stopped without deleting the test volume. The existing 32 SIT-backed UI E2E cases were not rerun against the clean synthetic database.

The worker is enabled in the root Compose stack and targets only `mock-soap` on the Compose network. `mode=REAL` is refused in this POC. Do not enable external destinations. This evidence is **MOCK_TESTED** only; it is not SIT, production, Oracle, or legacy-contract verification.

## Documents

1. [Outbox lease and recovery](01-outbox-lease-and-recovery.md)
2. [Retry policy](02-retry-policy.md)
3. [Worker lifecycle](03-worker-lifecycle.md)
4. [Mock SOAP server](04-mock-soap-server.md)
5. [End-to-end order flow](05-end-to-end-order-flow.md)
6. [Failure and recovery matrix](06-failure-and-recovery-matrix.md)
7. [Security and SSRF controls](07-security-and-ssrf-controls.md)
8. [Operational runbook](08-operational-runbook.md)
9. [Order observability](09-order-observability.md)

## Evidence labels

- **DOCUMENTED** — described in this POC documentation.
- **CONTRACT_VERIFIED** — verified against approved legacy contracts; none of the mock SOAP response shapes qualify.
- **TECHNICAL_DESIGN** — local implementation choice, not legacy business policy.
- **MOCK_TESTED** — verified only by an executed deterministic local test.
- **SIT_VERIFIED / PRODUCTION_APPROVED** — not claimed by this sprint.
- **NEED_CLARIFICATION** — requires a system owner/business answer before real integration.
