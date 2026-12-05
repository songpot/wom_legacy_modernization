# 12 — Gap and risk register

Priority reflects impact/evidence, not code volume. P0 means block real integration/release until resolved; P1 is core modernization scope; P2 support; P3 enhancement. Ratings are provisional and need owner validation.

| ID | Priority | Gap / risk | Impact | Evidence confidence | Action / clarification |
|---|---|---|---|---|---|
| GAP-01 | P0 | Legacy contract currentness unknown; no WSDL/XSD and training spec V0.1 contradictions | External calls may be rejected or cause wrong business changes | High that contract absent; low on current behavior | Obtain approved current contract/version, owner and test endpoint; see API-DOC-CLR-01/03/24 |
| GAP-02 | P0 | No parity proof for financial/subscriber provisioning operations | Monetary/customer data integrity and irreversible side effects | High | No live integration until operation sequence, compensation, idempotency and return-code policy approved |
| GAP-03 | P0 | Legacy endpoint/admin and dynamic SQL security exposure | Authentication bypass, arbitrary DB access, SOAP admin exposure | High from source assessment `documentation/04-security/01-security-assessment.md` | Security architecture/operation-specific authorization review before migration |
| GAP-04 | P0 | Legacy passwords/credential handling and modern identity migration unresolved | Account takeover or lockout | High for legacy MD5/GET/session concerns; modern IdP unverified | Decide IdP, migration/reset, lockout, MFA and session controls |
| GAP-16 | P0 | Modern BFF login is a mock; Order API has no menu/profile/consumer scope; configured OIDC audience is not validated | Any authenticated API principal may access all POC orders; production identity boundary is incomplete | High from `login/page.tsx`, `OrderController`, `OrderQueryService`, `OrderSubmissionService`, and security config | Keep local-only; Security Owner/API Owner decide BFF identity, audience and Order scopes; add tests before exposure |
| GAP-05 | P1 | Legacy event filters, lot/pagination, detail/history and aggregate semantics lack golden comparison | Operator decisions can differ | Medium-high | Capture approved synthetic/redacted query/result pairs and test boundary cases |
| GAP-06 | P1 | Legacy DB object export incomplete (`normalised_event_v`, `ATLANTA_GROUP`, jobs) | Incorrect schema/query mapping | High that artifacts absent from repo | Request complete Oracle metadata-only export and view definitions |
| GAP-07 | P1 | Legacy worker row claim/retry/dedupe behavior not known | Duplicate/omitted processing | Medium; code inventory found no confirmed claim primitive | Inspect runtime/DB behavior with owner; define legacy-to-new state mapping |
| GAP-08 | P1 | API surface inventory not normalized beyond 26 doc APIs and 44 WSDD entries | Consumer migration omissions | High on source counts, low on active production use | Identify live consumers/operations and owner for each endpoint |
| GAP-09 | P1 | Credit/payment/customer scope absent from modern UI/API | Core capability gap if required | High | Do not reuse Credit POC; gather approved requirements and prioritize separately |
| GAP-10 | P1 | Bulk/map/file and attachment flows not migrated | Operational process/data loss risk | Medium | Inventory authoritative file formats, owners, schedules and controls |
| GAP-11 | P2 | Notification/SMS and CRM callback parity absent | Delayed/missing customer/CRM notifications | Medium | Obtain endpoint/auth/content/retry and delivery evidence |
| GAP-12 | P2 | SIT evidence is not linked to modern compatibility assertions | Acceptance cannot be reproduced | High | Create synthetic/redacted SIT cases, test IDs, data ownership and signed outcomes |
| GAP-13 | P2 | Legacy screenshot set is incomplete/uncertain (29 images) | UI workflow coverage may miss screens | High | Get current screen catalog and operator walkthrough |
| GAP-14 | P2 | Operational runbooks/monitoring in POC not production-ready | Incident detection/recovery gaps | High | Define SLOs, alerting, secrets, backups, restore and worker replay controls |
| GAP-15 | P3 | Exact screen visual refinements and lower-priority reports not fully mapped | Usability gaps | Medium | Address after behavior/data parity baseline |

Counts: **P0 5, P1 6, P2 4, P3 1**. The OIDC issuer wiring/default-key defect found in Sprint 16 is fixed in code with regression tests, pending test execution; this does not close the broader identity/BFF/Order authorization gate. No gap is closed by mock-only or unit-only evidence where external compatibility is required.
