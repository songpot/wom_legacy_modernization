# 13 — Need clarification

Open questions are grouped by owner. Existing IDs remain authoritative; this document adds cross-cutting questions and links rather than silently closing old issues.

## Legacy/API contract owner

| ID | Question | Why it blocks |
|---|---|---|
| CLR-15-01 | Is `WOMAPIspecificationTraining.v.0.1` current/approved? Provide revision history and owner | Contract freeze |
| CLR-15-02 | Provide current WSDL/XSD, endpoint list, namespace/SOAPAction/version, HTTP fault and error-code catalogs | Wire compatibility |
| CLR-15-03 | Resolve BEID 20101 vs 101, operation spelling/enum and OrderItemId differences | Wrong request may mutate wrong account/order |
| CLR-15-04 | Define timeout/SLA, retries/backoff, idempotency, async callback and partial-success/resume rules | Safe retries/recovery |
| CLR-15-05 | Identify which of 44 WSDD services and 120 PHP module candidates are deployed/used; consumer/owner per endpoint | Complete migration inventory |
| CLR-15-06 | Confirm endpoint authentication, authorization, network controls and credential rotation | Security design |

## WOM business/process owners

| ID | Question | Why it blocks |
|---|---|---|
| CLR-15-07 | What are canonical order states/transitions and per-operation provisioning sequence? | Do not equate new technical state machine with legacy |
| CLR-15-08 | What are HLR/OCS/SCG compensation rules after partial success? | Data/customer integrity |
| CLR-15-09 | Which user actions can reprocess, change SY, or mutate an event, and what role is required? | Functional/security parity |
| CLR-15-10 | Are customer/credit/payment/product/bulk/attachment modules in modernization scope? | Roadmap and capacity |
| CLR-15-11 | What are the authoritative event filter, date-boundary, lot/pagination, history and dashboard rules? | Event compatibility tests |

## Database/platform/security owners

| ID | Question | Why it blocks |
|---|---|---|
| CLR-15-12 | Provide metadata-only Oracle export including `normalised_event_v`, `ATLANTA_GROUP`, constraints, triggers, sequences, packages, views and scheduler jobs | Database completeness |
| CLR-15-13 | Confirm Oracle version/features and approved target DB/migration approach | Portability proof |
| CLR-15-14 | Approve IdP/OIDC, password migration/reset, session policy and authorization source of truth | Safe account cutover |
| CLR-15-15 | Confirm the SIT XLSX is authorized to remain in repository and define redaction/retention | Data privacy; workbook includes sensitive test values |
| CLR-15-16 | Provide current UI/screen catalog and validate the supplied 29 screenshots against production | Screen coverage |
| CLR-15-17 | Provide approved synthetic/redacted golden data and SIT test evidence mapping | Repeatable compatibility verification |

Existing `API-DOC-CLR-*`, `BACKEND-CLR-*`, `INT-CLR-*`, and `UNK-*` remain open according to their source documents; no owner answers were available in the repository evidence reviewed.
