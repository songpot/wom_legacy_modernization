# 07 — API owner clarification register

Questions needed before contract tests or adapter implementation. No owner names are inferred; the role is listed until the repository contains an approved owner roster.

| ID | Question | Related service / scope | Impact | Owner | Priority | Status |
|---|---|---|---|---|---|---|
| WSDL-CLR-01 | Which of the 37 local WSDLs and versions are currently deployed and supported? | All services | Selects contract-test scope and prevents obsolete operation calls | API Owner | P0 | Open |
| WSDL-CLR-02 | Are operation-specific WSDLs and the broad ``BcServicesPort.wsdl`` generated from the same deployment version? | CBS BC | Resolves overlapping definitions and version drift | API Owner | P0 | Open |
| WSDL-CLR-03 | Does ``CreateSubscriberBinding`` map to WSDL operation ``CreateSubscriber``? | CBS BC | Request routing and contract name | API Owner | P0 | Open |
| WSDL-CLR-04 | Does training ``WoService`` map to WSDL ``WorkOrder`` and which request semantics apply? | WoServices | Order state and side effects | Business + API Owner | P0 | Open |
| WSDL-CLR-05 | Where are the current WSDLs for ``QueryMultiSim`` and ``QueryValidity``? | PHP SOAP candidates | Schema and endpoint gaps | API Owner | P1 | Open |
| WSDL-CLR-06 | What are approved dev/SIT/UAT endpoints, routing, DNS, TLS and certificate requirements? | All services | Safe environment setup | Integration System Owner | P0 | Open |
| WSDL-CLR-07 | What caller authentication and authorization are required (mTLS, WS-Security, username token, network identity)? | All services | Prevents unauthenticated sensitive integration | Security Owner | P0 | Open |
| WSDL-CLR-08 | Are SOAP body-level ``RequestHeader`` fields the complete header contract, or are SOAP headers required? | CBS and related services | Envelope construction | API Owner | P0 | Open |
| WSDL-CLR-09 | What do the absolute SOAPAction values represent, and are they stable in each environment? | HSS, OrderItem, callback | Client interoperability | API Owner | P1 | Open |
| WSDL-CLR-10 | What are timeout, SLA, connection-pool and backoff settings per operation? | All services | Prevents stuck workers and unsafe retry | Operations Owner | P0 | Open |
| WSDL-CLR-11 | Which operations are idempotent, and what key/version fields provide deduplication? | Mutations | Duplicate side effects | Business + API Owner | P0 | Open |
| WSDL-CLR-12 | Which fault/return-code values are transient, permanent, review-required or successful? | All services; ``IBException`` | Correct order state and retry policy | API Owner | P0 | Open |
| WSDL-CLR-13 | Do non-SDP operations return business errors inside normal response bodies? | CBS, HSS, OrderItem, callback | WSDL faults alone may not describe business failure | API Owner | P0 | Open |
| WSDL-CLR-14 | What transaction boundary and partial-success behavior apply to operations that affect multiple systems? | CBS/HLR/SCG/SDP | Compensation and recovery | Business Owner | P0 | Open |
| WSDL-CLR-15 | Which operations are query-only versus mutating, and which require worker/outbox processing? | 301 WSDL operations | Architecture and authorization | Business Owner | P1 | Open |
| WSDL-CLR-16 | What callback authentication, signature, replay protection and duplicate-delivery behavior is required? | CallBackWebService | Forged/replayed status changes | Security + API Owner | P0 | Open |
| WSDL-CLR-17 | What is the compatibility/versioning and deprecation policy? | All services | Safe upgrade strategy | API Owner | P1 | Open |
| WSDL-CLR-18 | Which API consumer and business capability owns each operation? | All services | Authorization, monitoring and support | Business Owner | P1 | Open |
| WSDL-CLR-19 | What request size, array cardinality, encoding and character-set limits apply? | HSS, OrderItem, CBS | Payload safety and interoperability | Integration System Owner | P1 | Open |
| WSDL-CLR-20 | Are local endpoint address elements generated placeholders, obsolete targets, or still used? | All WSDLs | Prevents using stale/private endpoint addresses | Integration System Owner | P0 | Open |
| WSDL-CLR-21 | What audit fields and retention rules are required for request/response/fault evidence? | Mutations/callbacks | Traceability without retaining secrets/PII | Security + Operations Owner | P1 | Open |
| WSDL-CLR-22 | Which approved synthetic/non-production fixtures and expected responses can be used for contract tests? | First selected operation | Repeatable tests without production data | API Owner | P1 | Open |
| WSDL-CLR-23 | For each repeated namespace, are messages/types schema-identical across WSDL files? | ``bcservices``, ``arservices`` | Avoids incorrect shared code generation | API Owner | P1 | Open |

Prioritize WSDL-CLR-01/02/03/04/06/07/08/10/11/12/13/14/16/20 before selecting a first real integration. No external endpoint or credentials were used in this analysis.
