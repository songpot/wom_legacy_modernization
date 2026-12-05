# Risk, Issue and Contradiction Register

> Last reviewed: 2026-12-05.

| ID | Finding / conflicting evidence | Impact | Recommended action | Owner role | Status |
|---|---|---|---|---|---|
| CI-01 | Backend status records 40 and 76 tests at earlier checkpoints; Sprint 14 records a later 116-test run. These are historical runs with different scopes, not interchangeable totals. | Readers may mistake the latest recorded run for a fresh verification. | Retain each dated result; mark 116 as the latest documented run only, and do not claim current verification without a new artifact. | Engineering/QA | `RESOLVED` |
| CI-02 | Sprint 16 restricts SIT data; backend reports imported SIT counts; Sprint 17 says its fixtures used no source rows; user expressly approves one SQL export for isolated evaluation as synthetic/test, conditional on safety checks. | Approval scope is limited to one file and purpose; source contains sensitive-domain keyword hits that need classification. | Preserve the user's scoped authorization; complete a safe field/value review before row use. Keep workbook and all other exports restricted. | Data/Security Owner | Scope `APPROVED`; safety condition `NEED_CLARIFICATION` |
| CI-03 | Proposed architecture/roadmap appears beside implemented POC claims. | Plan may be mistaken for delivered capability. | Label future items `PROPOSED`; separate implementation evidence. | Architecture Owner | `IN_PROGRESS` |
| CI-04 | Sprint 18 reports 37 WSDL / 301 operations and 0 contract-test-ready; integration inventory has candidate systems. | Active consumers/contracts unknown. | Obtain owner-confirmed inventory before adapters or calls. | API/Provider/Consumer Owners | `NEED_CLARIFICATION` |
| CI-05 | Sprint 17 has narrow static SY Info evidence; runtime parity and `normalised_event_v` metadata unavailable. | Event compatibility cannot be claimed. | Obtain runtime, view DDL, permission truth table and expected results; run approved comparison. | Legacy/API/Business Owners | `ANALYSIS_COMPLETE_RUNTIME_COMPATIBILITY_PENDING` |
| CI-06 | Documentation catalog ended at 18 despite new packages 19–27. | New readiness material undiscoverable. | Extend index. | Documentation Owner | `RESOLVED` |

`NORMALISED_EVENT.sql` metadata only: SHA-256 `E51D38D030B97317F5773095720DAB5CBAF4DD754993AC205FDC6FAF8208C646`; size 1,788,057,247 bytes. Full read failed due memory limits; no rows were inspected or used. The prompt-level approval assertion is not independently traceable to a repository approval artifact.
