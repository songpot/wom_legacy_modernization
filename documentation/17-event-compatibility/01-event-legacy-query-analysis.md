# 01 — Event Legacy query analysis

## Evidence boundary

The checked-in PHP Event search/detail/summary/dashboard candidates inspected here place an encoded `ru()` payload on line 2, so their query bodies and transformations are not statically readable from those files. No runtime decoding/execution was attempted. `check_change_sim_ws.php` is readable and is the exception for SY Info; its exact query is captured in the traceability document. Prior reports in `documentation/01-discovery/02-entry-points.md`, `documentation/02-reverse-engineering/01-module-specification.md` (M-11), and `documentation/09-wom-ui-mockup/event-info-field-inventory.md` are documented observations, not a substitute for the opaque query bodies. No production Legacy runtime or approved Oracle view definition is available.

## Legacy behavior matrix

| Screen/query | Legacy evidence and expected behavior | SQL detail established? | Confidence / open point |
|---|---|---|---|
| Event Search | Prior field inventory lists normalized ID, parent ID, external file record, A-party, dates, class and type | Exact final SQL, joins and lot query are not readable in the inspected encoded wrapper | `NEED_CLARIFICATION`; prior inventory is not owner-approved query evidence |
| Normalised/parent IDs | Supplied Oracle DDL uses numeric ID columns; prior field inventory describes partial matching | Whether conversion/substring behavior is used by each route is not established | `NEED_CLARIFICATION`; test exact, substring, leading zero and large numeric behavior |
| External file record/A-party | Prior field inventory describes case-insensitive partial match | Exact SQL function/collation and whether empty values suppress filters are unknown | `NEED_CLARIFICATION`; inspect endpoint query and Oracle session semantics |
| Date range | Prior field inventory describes inclusive Event Start Date; SY Info source projects `CHARGE_START_DATE` | Event Search date column, boundary precision, timezone and invalid range behavior unknown | `NEED_CLARIFICATION`; no runtime comparison |
| Event class/type | UI has class codes Queue `-2`, Process `-1`, Success `0`, Error `1`; type values from reference data | Source of class labels and behavior for unknown/null codes not fully confirmed | Code values are in schema/POC docs; labels/missing rows need owner-approved fixture |
| Event Detail | PHP detail candidate; supplied source table `NORMALISED_EVENT` has 76 columns | Exact selected projection, joins/LOB fields and edit side effects not established as a single SQL contract | `NEED_CLARIFICATION`; fields not in Modern mapping remain open |
| Event History | Legacy history endpoint/UI exists in earlier inventory | Exact relationship/join, root/child traversal, direction and sorting not approved | `NEED_CLARIFICATION`; modern code currently returns direct children sorted by ID |
| Summary | `normalised_event_summary*` candidates; fields include external file record, A-party, date, source, class/type | Exact WHERE/GROUP BY, DISTINCT behavior and empty/null grouping not established | `NEED_CLARIFICATION` for exact aggregate parity |
| Dashboard | `normalised_event_dashboard*` candidates; UI shows Queue/Process/Success/Error by type | Exact source query, default window and class bucketing not fully traced | `NEED_CLARIFICATION` |
| Dashboard By System | UI lists system and four class buckets; `event_source` is candidate modern grouping field | Legacy system mapping may use reference/derived values; exact SQL/view absent | `NEED_CLARIFICATION` |
| SY Info | `check_change_sim_ws.php` SQL directly filters `A_PARTY_ID = ?`, `EVENT_TYPE_CODE = 144`, `ERROR_MESSAGE_ID = 0`, orders by `NORMALISED_EVENT_ID DESC`, and fetches the first row | Exact SQL confirmed; input normalization, authorization and result acceptance remain separate questions | `LEGACY_CONFIRMED` for query predicate/order only; not runtime verified |
| Pagination/lot/sorting | UI screenshots and historical analysis differ from modern server paging; no lot size is accepted as proven | Actual SQL row limit and page token/order stability unknown | `NEED_CLARIFICATION`; do not assume 100 or 250 |
| Export | No Legacy export contract was verified. Modern UI generates client-side CSV for list/detail/history/summary/dashboard rows. | Legacy endpoint/format/permission behavior not established. Modern search export receives the currently loaded API lot (`page=0`, `size=250`). | Modern export is `MODERN_IMPLEMENTED`; Legacy support is `NEED_CLARIFICATION`; parity comparison is `NOT_IN_SCOPE` until Legacy evidence exists. |

## Legacy schema evidence

`legacy/sql/ATLANTA_OPERATOR.sql` defines `CAT_RTC_OM.NORMALISED_EVENT` with 76 columns and indexes on charge start, event class/type, A-party, external file record and parent event. Only DDL/index source ranges were inspected; `legacy/sql/NORMALISED_EVENT.sql` contains operational rows and was not opened/read. No `CREATE VIEW` definition for `normalised_event_v` exists in the supplied SQL files. The supplied export does not establish whether the name is a view, synonym, or another object in the live Oracle catalog. Oracle triggers, packages, grants and query plans were not supplied.

## Modern query behavior to compare

`EventController` accepts optional text filters, date-time bounds, exact class/type codes, page default `0`, size default `10`, sort and direction. `EventRepositoryAdapter` applies substring filters to event/parent ID, external record and A-party; inclusive `charge_start_date` bounds; exact class/type; whitelisted sort keys; default descending ID. Summary filters include event source, groups class/type and counts. Dashboard buckets classes `-2/-1/0/1`; system dashboard currently groups the modern `event_source`; event history returns direct children ordered by ID ascending. For SY Info, Modern trims `aPartyId` before lookup; the readable PHP function binds the value it receives directly, while upstream Legacy normalization is unknown. These are **modern implementation facts**, not proof that Legacy behaves the same.

## Query items still needed

1. Exact legacy select/where/join/group/order/row-limit SQL for each PHP Event endpoint.
2. Definition/grants for `normalised_event_v` and any synonyms/materialized views.
3. Clarify whether parent/history is direct-child, recursive chain, same-batch or another relationship.
4. Confirm date timezone, inclusivity and precision; class/type null/unknown behavior; system normalization.
5. Confirm permission checks at the server/API layer, not just hidden menus.
6. Obtain source-readable/owner-approved copies of the opaque Event PHP entrypoints and their shared `run.php`/`util.php` transformation path, preserving access controls.
7. Confirm whether Legacy Event export exists and obtain its authorized contract; Modern UI export is implemented but Legacy export parity is not in scope until such evidence exists.

