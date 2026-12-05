# Sprint 16 — Event compatibility baseline

First focused comparison of Legacy Event Info with the modern Event API. This package records source-derived/documented expectations separately from live comparison. No safe, approved Legacy runtime was available in the repository, so **no `COMPATIBILITY_VERIFIED` result is claimed**.

## Evidence and status

- Legacy evidence: PHP event endpoint candidates under `legacy/php/cat_rtc_om/`, Oracle DDL/data snapshot files under `legacy/sql/`, supplied UI screenshots, and existing reverse-engineering documents.
- Modern evidence: `apps/backend/wom-api/.../EventController.java`, `apps/backend/wom-application/.../EventQueryService.java`, `apps/backend/wom-infrastructure/.../EventRepositoryAdapter.java`, related JPA repository/entity and Event UI under `apps/web/src/app/event-info/` and `apps/web/src/components/event-info/`.
- Existing `legacy/sql/NORMALISED_EVENT.sql` includes operational records; do not print, copy, or seed from its rows. Use schema definitions only. Current E2E test environment can include SIT snapshots, so Playwright trace/screenshots have been disabled.
- Proposed event fixture data is synthetic and uses reserved `SYNTH-*` labels. It is **not owner-approved**. Until approval, results are `DOCUMENTED_EXPECTATION` or `NEED_CLARIFICATION`, never compatibility evidence.

## Documents

1. [Legacy query analysis](01-event-legacy-query-analysis.md)
2. [Golden case design](02-event-golden-test-cases.md)
3. [Field mapping](03-event-field-mapping.md)
4. [Parity report](04-event-parity-report.md)

