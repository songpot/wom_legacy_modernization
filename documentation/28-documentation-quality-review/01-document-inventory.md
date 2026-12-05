# Document Inventory

> Last reviewed: 2026-12-05.

**Purpose:** identify the reviewed documentation scope and distinguish package presence from content completeness.
**Review date:** 2026-12-05.
**Evidence:** repository paths and scripted Markdown inventory; counts include non-Markdown assets where stated.

| Package | Scope | Markdown / files | Inventory assessment |
|---|---|---:|---|
| 01 | Discovery | 7 / 7 | Historical source inventory; active/backup distinction remains open |
| 02 | Reverse engineering | 4 / 4 | Workflow and module evidence, with source opacity limits |
| 03 | Requirements | 3 / 3 | Draft traceability and clarification baseline |
| 04 | Security | 2 / 2 | Legacy security findings; not a modern security acceptance |
| 05 | Architecture | 7 / 7 | Target architecture and ADR pointer; see package 08 for later decisions |
| 06 | Database | 5 / 5 | Dump-derived inventory; incomplete Oracle metadata |
| 07 | Operations | 4 / 4 | Historical plans and gates; not current platform evidence |
| 08 | Blueprint | 59 / 59 | Broad proposal/ADR library; approval status remains decision-specific |
| 09 | UI mockup | 8 / 27 | UI screens/docs; 19 non-Markdown assets are not documentation |
| 10 | Backend POC | 14 / 17 | Implementation/status and data-migration docs; test results are checkpoint-specific |
| 11 | API documentation analysis | 9 / 9 | 2020 training material analysis; not proof of active contracts |
| 12 | Integration foundation | 7 / 7 | POC technical foundation; real provider integration not verified |
| 13 | E2E stabilization | 5 / 5 | Historical test stability findings; distinguish datasets/environments |
| 14 | Reliable order processing | 10 / 10 | Local mock/order POC evidence; no real SOAP verification |
| 15 | Legacy capability matrix | 15 / 15 | Cross-system inventory with source limitations and open questions |
| 16 | Evidence and security | 9 / 9 | Data classification, evidence requests and readiness gaps |
| 17 | Event compatibility | 10 / 12 | 10 Markdown plus 2 synthetic fixture files; analysis only, runtime pending |
| 18 | WSDL analysis | 10 / 10 | Static WSDL/XSD analysis; 0/301 contract-test-ready |
| 19 | Roadmap | 9 / 9 | Workstream control package; proposals, gates and risks |
| 20 | Business requirements | 9 / 9 | WOM capability evidence and unresolved business decisions |
| 21 | Integration contracts | 12 / 12 | Candidate inventory and contract-readiness gaps |
| 22 | Database compatibility | 10 / 10 | Oracle evidence limits and POC-to-target separation |
| 23 | Security specification | 12 / 12 | POC security facts and unapproved production controls |
| 24 | Production architecture | 12 / 12 | Compose facts and unverified target environment |
| 25 | NFR/performance | 9 / 9 | Metric framework; numerical targets intentionally unresolved |
| 26 | Migration/cutover | 11 / 11 | Ownership and cutover evidence gaps |
| 27 | Development readiness | 10 / 10 | Candidate comparison; entry decision is blocked |
| 28 | Quality review | 10 / 10 | Inventory, findings, traceability, issues and final decision |

Counts were captured from the repository on the review branch. “File present” is not treated as “complete.” Package 28 counts include this inventory and are completed as the review proceeds.
