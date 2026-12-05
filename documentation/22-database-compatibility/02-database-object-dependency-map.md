# Object dependency map

> Last reviewed: 2026-12-05. Edges below are only recorded where an artifact establishes them.

| Object / component | Known dependency | Evidence | Confidence |
|---|---|---|---|
| Legacy Event SY query | PHP `CheckChangSim` selects from `normalised_event_v` and references event columns/filters | `documentation/17-event-compatibility/05-event-legacy-source-traceability.md` | `SOURCE_OBSERVED` for SQL text; view definition unknown |
| `normalised_event_v` | Underlying table/view joins, synonyms and grants | Not available | `NOT_VERIFIED` |
| Modern Event repository | `event.normalised_event` in PostgreSQL POC | Backend source/docs and migrations | `IMPLEMENTED` for POC only |
| Order/outbox | POC integration schema tables; worker claims with lease/fencing | Sprint 14 and source test cards | `IMPLEMENTED` for POC; Oracle dependency unknown |

Do not infer a full graph from references in PHP or names in dump files. Add an edge only with source SQL, catalog metadata or approved runtime trace.

> Status: `PROPOSED` — controlled specification/evidence template, not approved requirements or proof of capability.

## Purpose

This document records WOM-specific evidence, decisions and verification criteria for the subject in its title. It makes no claim beyond the sources listed below.

## Scope

This specification addresses **Object dependency map** for WOM modernization. It covers the evidence currently available in this repository and the decisions needed to validate this concern; it does not approve production behavior.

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
| Scope | Object dependency map | Confirm boundary with accountable owner role |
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
| 22-02-01 | Confirm authoritative scope, behavior and approval evidence. | P0 | Business Owner / technical owner | NEED_CLARIFICATION | Approved decision with evidence link |
|
22-02
-02 | Confirm target environment, constraints and acceptance criteria. | P1 | Platform / Operations Owner | `NEED_CLARIFICATION` | Approved environment and verification record |

## References

- [Master roadmap](../19-master-modernization-roadmap/README.md).
- [Existing blueprint and ADRs](../08-modernization-blueprint/README.md).
- [Backend implementation status](../10-wom-backend/08-implementation-status.md).
- [Sprint 17 Event Compatibility](../17-event-compatibility/README.md).
- [Sprint 18 WSDL analysis](../18-wsdl-contract-analysis/README.md).
