# 02 — Evidence request register

No production-system access is assumed. “Received” refers only to artifacts already in this repository, not owner approval or proof that a contract is current.

| Request ID | Required artifact | Owner role | Reason | Priority | Status / evidence received | Impact if unavailable |
|---|---|---|---|---|---|---|
| EVR-01 | Current, owner-approved WSDL/XSD bundle for every active SOAP service | API Owner | Define the supported wire contract, namespaces, fields and faults | P0 | Partial: local bundle scanned in Sprint 18 (`legacy/document/wsdl/`: 37 WSDL, embedded XSD); active versions and owner approval not established | Cannot safely implement or certify adapter |
| EVR-02 | Approved operation list, versions, endpoint and consumer per operation | API Owner | Separate active deployed services from generated/back-up inventory | P0 | Partial: PDF lists 24 operations/26 endpoint candidates; WSDD has 44 entries | Consumer cutover omissions or calls to obsolete services |
| EVR-03 | SOAP authentication/authorization, TLS, network and credential rotation spec | Security Owner | Prevent unauthenticated sensitive operations | P0 | Not received; PDF does not specify WOM caller auth | No safe external endpoint configuration |
| EVR-04 | SOAP business error, fault and return-code catalog | API Owner | Map success, transient/permanent failure and review cases | P0 | Partial: `ReturnCode` examples only in PDF/XLSX analysis | Incorrect retries or false success |
| EVR-05 | Timeout, retry, idempotency, async callback, partial-success and compensation rules | Business Owner | Prevent duplicate charging/provisioning and unsafe replay | P0 | Partial: PDF notes retry but omits full policy | No approved worker/recovery behavior |
| EVR-06 | Current endpoint inventory and owning team for CBS/OCS/HLR/SCG/CRM/SMS/SDP | Integration System Owner | Confirm actual dependencies/direction and test target | P0 | Partial: source properties and code references only | Cannot establish a safe SIT plan |
| EVR-07 | Active API consumer list, identity and migration owner | API Consumer | Establish impact and compatibility acceptance | P1 | Not received | Breaking or omitting consumers |
| EVR-08 | Oracle metadata-only export: tables, columns, constraints, views, indexes, sequences, triggers, packages | DBA | Close missing schema objects and type/locking assumptions | P1 | Partial: three SQL files; `normalised_event_v`/`ATLANTA_GROUP` definitions absent | Incomplete mapping and Oracle behavior unknown |
| EVR-09 | Oracle scheduler/DBMS_JOB/DBMS_SCHEDULER inventory and job owners | DBA | Find batch triggers not present in app source | P1 | Not received | Missed operational processes |
| EVR-10 | Current Legacy screen/workflow catalog and operator walkthrough | Business Owner | Validate screenshots and hidden actions | P1 | Partial: 29 supplied PNGs and earlier static analysis | Screen/action inventory may be incomplete |
| EVR-11 | Authentication, password, session, authorization and admin policy | Security Owner | Approve modern identity and access model | P0 | Partial: source and security assessment only | Cannot approve account cutover or production auth |
| EVR-12 | Legacy worker claim, restart, poison-item and reprocess behavior | Operations Owner | Compare existing worker to outbox lifecycle | P1 | Partial: source poll loops; claim guarantees not established | Duplicate/omitted processing risk |
| EVR-13 | Approved redacted/synthetic Event golden inputs and expected outputs | Business Owner | Establish reproducible behavioral comparison | P1 | Not received; proposed fixture in `documentation/17-event-compatibility/02-event-golden-test-cases.md` | Expected results remain documented, not approved |
| EVR-14 | Workbook classification, retention and repository-storage approval | Security Owner | Decide treatment of existing test artifact | P0 | Not received; header-level classification only | Cannot claim authorized retention/distribution |
| EVR-15 | User/profile permission truth table for every operation | Security Owner | Verify server-side authorization and segregation of duties | P0 | Partial: modern permission service source; no approved legacy policy | Access policy may not preserve intended roles |
| EVR-16 | Approved SIT endpoint, sanitized credentials and compatibility test authorization | Operations Owner | Define controlled non-production integration test | P1 | Not received | No SIT verification can be run |

