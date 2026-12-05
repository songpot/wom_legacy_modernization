# Master Traceability Matrix

> Last reviewed: 2026-12-05.

**Purpose:** connect business capability to evidence without inventing missing links. `PARTIAL` means one or more links are evidenced while at least one required link remains open.
**Review date:** 2026-12-05.

| Capability ID | Requirement | Legacy source | Business rule | UI | API | Application module | Database object | Integration | Test case/evidence | Approval | Trace status |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CAP-EVENT-01 | REQ-EVENT-01 (draft: Event search/read) | SY Info: `legacy/php/cat_rtc_om/check_change_sim_ws.php:11-45`; other Event wrappers opaque | Event criteria/aggregation and boundary semantics `NEED_CLARIFICATION` | `apps/web/src/app/event-info/event` (see UI inventory) | `/api/ui/v1/events/**` | Event application/service and repository adapter | PostgreSQL POC `event.normalised_event`; Oracle view definition unknown | None verified | `UiApiIntegrationTest` source exists; Sprint 17 run not executed | Not approved | `PARTIAL` |
| CAP-EVENT-02 | REQ-EVENT-02 (draft: history/detail) | Legacy history traversal not established | Parent/child traversal rule `NEED_CLARIFICATION` | Event detail/history components | `/api/ui/v1/events/{id}` / history routes (confirm exact contract before consumer use) | Event query service | POC event table/view mapping; Legacy view DDL unknown | None verified | Unit/integration test source cited in Sprint 17 report; no new execution | Not approved | `PARTIAL` |
| CAP-REF-01 | REQ-REF-01 (draft: reference maintenance) | Legacy mapping in capability matrix; active behavior requires source/owner validation | Code uniqueness, lifecycle, delete semantics require business approval | Base Info Reference Type/Code | `/api/ui/v1` Base Info endpoints per backend status | Reference application module | PostgreSQL POC reference schema; Oracle mapping not verified | None identified | Implementation/test evidence in backend status; no business UAT | Not approved | `PARTIAL` |
| CAP-SEC-01 | REQ-SEC-01 (draft: user/profile/menu administration) | Legacy roles/screens in packages 02/04/15; mapping not approved | Role lifecycle and permission inheritance not approved | Security User/Profile/Menu screens | Backend security CRUD API | Security application module | PostgreSQL POC security schema | IdP not integrated with Web session | Tests cited in backend status; security acceptance absent | Not approved | `PARTIAL` |
| CAP-ORDER-01 | REQ-ORDER-01 (technical POC only) | Training SOAP flow and WSDL candidates, not current behavior | Business state/outcome and compensation `NEED_CLARIFICATION` | Order visibility UI | POC Order API | Order/outbox application + worker | PostgreSQL `integration` schema; Oracle mapping unknown | Internal synthetic Mock SOAP; no provider | `OrderFoundationIntegrationTest`, synthetic order E2E historical mock evidence | No contract approval | `PARTIAL` |
| CAP-CREDIT-01 | No approved requirement ID | Legacy Credit evidence not validated for selected slice in this review | Credit limit behavior `NEED_CLARIFICATION` | Not confirmed | Not confirmed | Blueprint candidate only | Oracle/source mapping not established | Unknown | No approved acceptance suite | Not approved | `NEED_CLARIFICATION` |

## Notes

- Rows are capability-level anchors, not a complete field-level inventory.
- Route names above are pointers to the documented Modern API; verify actual endpoint shape from the OpenAPI/source before creating callers. No contract is declared approved by this matrix.
- Stable IDs are review identifiers. They do not replace legacy `UNK-*`, `CLR-*`, `API-DOC-CLR-*`, `BACKEND-CLR-*` or sprint finding IDs; cross-reference those rather than renumbering them.
- Database objects, test execution, business rules and approval columns remain unresolved where evidence is absent.
