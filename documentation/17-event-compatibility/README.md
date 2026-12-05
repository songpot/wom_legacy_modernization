# Sprint 17 — Event compatibility verification and evidence closure

## Objective and scope

Establish an evidence-based baseline for Event Search, Detail, History, Summary, Dashboard, Dashboard By System, SY Info, pagination, sorting, date filtering, field mapping, authorization and export. This is a continuation of the Sprint 16 baseline; historical observations are retained and status changes are tied to source/test evidence.

## Execution summary

The actual Legacy `CheckChangSim` query was confirmed from `legacy/php/cat_rtc_om/check_change_sim_ws.php` (see [source traceability](05-event-legacy-source-traceability.md)). Other Event list/detail/summary/dashboard PHP candidates are compressed wrappers on their entrypoint line; their SQL could not be inspected as source text. No approved Legacy non-production runtime, Oracle access, `normalised_event_v` definition, owner-approved expected results, or permission truth table was available. No Legacy-vs-Modern run was performed.

The Modern source and its prior integration-test design were inspected. Sprint 17 tests/builds could not be executed in this host: Maven is absent, no Node version is active, Docker Engine is unavailable, and the configured local test PostgreSQL port is closed. Results from earlier sprints remain historical evidence only.

## Status

**`ANALYSIS_COMPLETE_RUNTIME_COMPATIBILITY_PENDING`**

| Evidence status | Sprint 17 result |
|---|---|
| `LEGACY_CONFIRMED` | SY Info query only; static source and DDL facts noted per traceability matrix |
| `MODERN_IMPLEMENTED` | Event read paths, summaries, dashboards, permissions and read-only API exist |
| `UNIT_TESTED` / `INTEGRATION_TESTED` | Not newly executed in this environment; prior reports are not carried forward as Sprint 17 runs |
| `SIT_VERIFIED` | 0 |
| `COMPATIBILITY_VERIFIED` | 0 |
| `NEED_CLARIFICATION` | Legacy query semantics, object metadata, authorization, and expected outputs remain open |
| `NOT_IN_SCOPE` | Legacy export parity only; Modern UI CSV export exists, but no Legacy export contract was verified |

## Deliverables

1. [Legacy query analysis](01-event-legacy-query-analysis.md)
2. [Synthetic case design](02-event-golden-test-cases.md)
3. [Field mapping](03-event-field-mapping.md)
4. [Parity report](04-event-parity-report.md)
5. [Legacy source traceability](05-event-legacy-source-traceability.md)
6. [Test execution report](06-event-test-execution-report.md)
7. [Compatibility gap register](07-event-compatibility-gap-register.md)
8. [Closure checklist](08-event-closure-checklist.md)
9. [Evidence traceability](09-evidence-traceability.md)
10. [Synthetic fixture generator](fixtures/generate-ev-synth-01.ps1) and [generated seed/reset SQL](fixtures/seed-reset-ev-synth-01.sql)

## Safety and limitations

- No production/SIT data was copied, displayed, seeded, or used as an expected result. Existing data-bearing Legacy SQL and workbook contents were not read as rows.
- The proposed fixture uses synthetic labels only, is not owner-approved, and its SQL refuses to run unless the target database is exactly `wom_poc_test`.
- No Legacy, Oracle, CBS, OCS, HLR/HSS/UDM, CRM, SCG, or other external service was called. No Legacy source, UI behavior, Sprint 18 document, or code was changed.
- Local source analysis and a fixture definition do not establish runtime compatibility.

The Sprint 16 baseline remains in the [parity report](04-event-parity-report.md) and historical execution summary in [Backend implementation status](../10-wom-backend/08-implementation-status.md); Sprint 17 results above do not replace those historical outcomes.

