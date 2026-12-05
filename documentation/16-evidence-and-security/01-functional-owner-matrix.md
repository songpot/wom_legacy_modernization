# 01 — Functional owner matrix

Role-based decision owners only. Names and teams have not been provided, so no individuals are inferred. One person may hold multiple roles, but ownership needs explicit assignment.

| Functional area / decision | Accountable owner role | Required contributors | Decision/evidence needed |
|---|---|---|---|
| WOM event search/detail/history | Business Owner | Application Owner, API Owner, API Consumer, DBA | Filter defaults, result/lot semantics, field and history mapping |
| Event summary/dashboard/by-system/SY | Business Owner | Application Owner, API Owner, DBA, Operations Owner | Buckets, event-source mapping, time zone, date ranges, aggregation |
| Event reprocess and recovery | Business Owner | Application Owner, Operations Owner, Security Owner, Integration System Owner | Allowed actions, replay limits, duplicate handling, audit and rollback |
| Login, identity and password migration | Security Owner | Application Owner, Business Owner, Operations Owner | IdP, claims, session/CSRF, credential reset/migration and account lifecycle |
| Profile, menu and permission policy | Security Owner | Business Owner, Application Owner, API Consumer | Authoritative server-side roles, deny-by-default policy, admin separation |
| Legacy SOAP/CBS/OCS operations | API Owner | API Consumer, Integration System Owner, Business Owner, Security Owner | Approved WSDL/XSD, version, error/fault, authentication and side effects |
| HLR/HSS/UDM, SCG, SMS, CRM/iSAg | Integration System Owner | API Owner, API Consumer, Operations Owner, Security Owner | Current endpoint, protocol, credential, timeout/retry, replay/compensation |
| Order state and subscriber provisioning | Business Owner | Application Owner, API Owner, Integration System Owner, Operations Owner | Canonical state/sequence, partial success, balance/charging and recovery rules |
| Oracle objects and data mapping | DBA | Application Owner, Business Owner, API Owner | Metadata export, views/jobs/procedures/sequences, precision and migration constraints |
| SIT workbook and synthetic test use | Security Owner | Business Owner, Application Owner, Operations Owner | Classification, retention, authorization to store, approved synthetic fixtures |
| Batch, file exchange and attachments | Operations Owner | Business Owner, Application Owner, DBA, Security Owner | Schedules, source/target, formats, controls, retention and replay |
| Production monitoring and recovery | Operations Owner | Application Owner, DBA, Security Owner, Integration System Owner | SLOs, alarms, backup/restore, secrets, worker replay and incident runbook |

**Required gate:** appoint one accountable owner per row and record decision date/evidence before changing an unresolved capability from `NEED_CLARIFICATION`.

