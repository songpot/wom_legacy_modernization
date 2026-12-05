# Data quality and reconciliation

> Last reviewed: 2026-12-05. No production reconciliation was run in this review.

## SIT export safety boundary

The user's approval is explicit for this specific Oracle SIT export as synthetic/test data without sensitive data, for evaluation/import into isolated PostgreSQL POC, conditional on source inspection and sensitive-data scanning. The scope authorization is `APPROVED`; the safety condition is not yet met. A streaming scan completed without outputting values. It found keyword occurrences: `IMSI` 985, `MSISDN` 34, `password` 48, `subscriber` 360,245; these may be field names, payload keys or values and are not proof either way. The source file contains 1,627,916 INSERT statements and is 1,788,057,247 bytes. No records were extracted or loaded in this review. Keep row-level use `NEED_CLARIFICATION` until a safe field/value classification is complete. This approval does not extend to the workbook or any other export.

The repository's `tools/wom-data-profiler/profile.py` was inspected but not run: its output includes top values, parent-reference samples and min/max dates, which could disclose source values. Use a reviewed redacted profile mode before running it against this or another restricted export.

## Required reconciliation before any migration

- Record source snapshot/hash, allowed columns, row count and transformation version.
- Compare source/target counts, distinct keys, duplicates, null/empty/space frequencies, decimal precision, date/time ranges and referential constraints without publishing values.
- Quarantine rejected rows and report aggregate reason counts only.
- Establish deterministic rerun/idempotency and reset guard for a test-only database.
- Obtain Data Owner and DBA acceptance of tolerances and evidence retention.

No Oracle or PostgreSQL data comparison was executed in this review.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **Data quality and reconciliation** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

## Current evidence baseline

- `DOCUMENTED`: architecture direction is a modular monolith with API and Worker deployments; PostgreSQL is isolated POC only; Oracle is the eventual target. See the [blueprint](../08-modernization-blueprint/README.md).
- `IMPLEMENTED` applies only where source evidence is linked. A technical POC does not establish business acceptance, Oracle compatibility, legacy parity, SIT/UAT or production readiness.
- `NOT_VERIFIED`: this document adds no runtime evidence. External and production environments were not contacted.

## WOM-specific review

- The target database is Oracle; the running POC database is PostgreSQL and cannot establish Oracle compatibility (`documentation/08-modernization-blueprint/adr/ADR-004-database-strategy-poc-to-oracle.md`, `documentation/10-wom-backend/08-implementation-status.md`).

- Available SQL dump analysis documents 29 tables but no sequence, trigger, view or procedure metadata; `normalised_event_v` definition and CAT_RTC_OM grants/dependencies remain unknown (`documentation/README.md`, `documentation/17-event-compatibility/05-event-legacy-source-traceability.md`).

- The user approved the NORMALISED_EVENT export for isolated POC evaluation subject to source and sensitivity checks. A full streaming token scan found IMSI (985), MSISDN (34), password (48) and subscriber (360,245) keyword occurrences; these are keyword counts, not evidence that corresponding values are present or synthetic. Treat the approval as scoped, but data-content safety remains `NEED_CLARIFICATION` pending safe field/value classification. No rows were extracted or loaded.

### Evidence references

Sources: `documentation/06-database/README.md`; `documentation/08-modernization-blueprint/adr/ADR-004-database-strategy-poc-to-oracle.md`; `documentation/17-event-compatibility/05-event-legacy-source-traceability.md`; `documentation/16-evidence-and-security/03-sit-data-classification.md`.

## Required specification record

| Field | Current value | Evidence / decision needed |
|---|---|---|
| Scope | Data quality and reconciliation | Confirm boundary with accountable owner role |
| Business Owner | `NEED_CLARIFICATION` | Assign accountable role; no individual inferred |
| Technical Owner | `NEED_CLARIFICATION` | Assign accountable role |
| Source evidence | `DOCUMENTED` | Record file, section, version and exact span |
| Approval status | `NOT_VERIFIED` | Link approval decision, role and date |
| Readiness | `NOT_VERIFIED` | Attach repeatable evidence for acceptance criteria |

## Decisions and assumptions

No new business rule, owner, numeric target, external endpoint or production decision is inferred here. Blueprint architecture is treated as a documented target; approval provenance and implementation evidence are tracked separately.

## Required decisions and evidence

1. Identify authoritative legacy behavior and distinguish observed behavior from desired behavior.
2. Record inputs, outputs, validations, state effects, errors and data sensitivity where applicable.
3. Specify environments only from approved configuration; never copy production values.
4. Define tests, expected outcomes, evidence retention and accountable owner roles.
5. Record dependencies, recovery implications and approvals.
6. Keep unresolved items `NEED_CLARIFICATION`; keep unavailable execution evidence `NOT_VERIFIED`.

## Verification method

Compare exact DBA-provided Oracle metadata and PostgreSQL migrations; run type/SQL/locking/reconciliation cases only on approved synthetic data and Oracle non-production. Record result hashes and aggregate differences, never row values.

## Acceptance checklist

- [ ] Scope and affected modules/consumers confirmed.
- [ ] Source-to-requirement traceability includes exact evidence location.
- [ ] Owner roles and approval authority confirmed.
- [ ] Boundary, failure and recovery cases specified.
- [ ] Data handling and security reviewed where applicable.
- [ ] Verification is repeatable and its evidence is linked.
- [ ] No readiness claim exceeds its evidence.

## Open items

| ID | Question / evidence gap | Priority | Owner role | Status | Exit evidence |
|---|---|---|---|---|---|
| 22-07-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
22-07
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
