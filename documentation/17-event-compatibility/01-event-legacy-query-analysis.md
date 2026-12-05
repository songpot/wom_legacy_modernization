# 01 — Event Legacy query analysis

## Evidence boundary

Existing reverse-engineering reports document static decoding of the PHP application and cite event query modules, but no production Legacy runtime or approved Oracle view definition is available here. The application PHP endpoints are obfuscated wrappers in source; existing behavior notes are traceable via `documentation/01-discovery/02-entry-points.md`, `documentation/02-reverse-engineering/01-module-specification.md` (M-01/M-11/M-14), `documentation/09-wom-ui-mockup/event-info-field-inventory.md`, and `documentation/10-wom-backend/09-need-clarification.md`. Do not treat a screenshot label alone as proof of SQL semantics.

## Legacy behavior matrix

| Screen/query | Legacy evidence and expected behavior | SQL detail established? | Confidence / open point |
|---|---|---|---|
| Event Search | PHP `normalised_event*` list/search modules use event search inputs documented in the field inventory: normalised ID, parent ID, external file record, A-party, from/to event date, class and type | Exact final SQL, joins and lot query are not fully reproduced in the approved source package; generic bridge `getdata.php` accepts table/column/criteria but does not prove every event endpoint query | `DOCUMENTED_EXPECTATION`; confirm per endpoint from decoded method/source and owner-approved cases |
| Normalised/parent IDs | Existing field inventory describes partial text matching; IDs stored numeric in Oracle DDL | Whether upper/lower conversion or Oracle implicit conversion is relied on by every route is not established | `DOCUMENTED_EXPECTATION`; test exact and substring ID, leading zero and large numeric behavior |
| External file record/A-party | Existing field inventory describes case-insensitive partial match | Exact SQL function/collation and whether empty values suppress filter are unknown | `DOCUMENTED_EXPECTATION`; inspect endpoint query and Oracle session semantics |
| Date range | Existing field inventory describes Event Start Date lower/upper inclusive; relevant event date is documented as `CHARGE_START_DATE` | Time component, boundary precision, session timezone and invalid range server behavior unknown | `DOCUMENTED_EXPECTATION`; no live comparison |
| Event class/type | UI has class codes Queue `-2`, Process `-1`, Success `0`, Error `1`; type values from reference data | Source of class labels and behavior for unknown/null codes not fully confirmed | Code values are in schema/POC docs; labels/missing rows need owner-approved fixture |
| Event Detail | PHP event detail candidate and 20-field UI inventory; source table `NORMALISED_EVENT` has 76 columns | Exact selected projection, joins/LOB fields and edit side effects not established as a single SQL contract | `DOCUMENTED_EXPECTATION`; fields not in POC mapping remain open |
| Event History | Legacy history endpoint/UI exists in earlier inventory | Exact relationship/join, root/child traversal, direction and sorting not approved | `NEED_CLARIFICATION`; modern code currently returns direct children sorted by ID |
| Summary | `normalised_event_summary*` candidates; fields include external file record, A-party, date, source, class/type | Exact WHERE/GROUP BY, DISTINCT behavior and empty/null grouping not established | `NEED_CLARIFICATION` for exact aggregate parity |
| Dashboard | `normalised_event_dashboard*` candidates; UI shows Queue/Process/Success/Error by type | Exact source query, default window and class bucketing not fully traced | `NEED_CLARIFICATION` |
| Dashboard By System | UI lists system and four class buckets; `event_source` is candidate modern grouping field | Legacy system mapping may use reference/derived values; exact SQL/view absent | `NEED_CLARIFICATION` |
| SY Info | `check_change_sim_ws.php` and modern `EventQueryService` comments identify event type 144 and successful event lookup | Legacy tie-breaker, subscriber identity normalization and data access policy need confirmation | `DOCUMENTED_EXPECTATION`; SQL order and matching not signed off |
| Pagination/lot/sorting | UI screenshots and historical analysis differ from modern server paging; no lot size is accepted as proven | Actual SQL row limit and page token/order stability unknown | `NEED_CLARIFICATION`; do not assume 100 or 250 |

## Legacy schema evidence

`legacy/sql/ATLANTA_OPERATOR.sql` defines `CAT_RTC_OM.NORMALISED_EVENT` with 76 columns and indexes on charge start, event class/type, A-party, external file record and parent event. `legacy/sql/NORMALISED_EVENT.sql` repeats DDL and includes operational row data; this analysis used only DDL/index lines and does not use or reproduce rows. `normalised_event_v` is referenced by the PHP event inventory but no `CREATE VIEW` definition was found. Oracle triggers, packages and query plans were not supplied.

## Modern query behavior to compare

`EventController` accepts optional text filters, date-time bounds, exact class/type codes, page default `0`, size default `10`, sort and direction. `EventRepositoryAdapter` applies substring filters to event/parent ID, external record and A-party; inclusive `charge_start_date` bounds; exact class/type; whitelisted sort keys; default descending ID. Summary filters include event source, groups class/type and counts. Dashboard buckets classes `-2/-1/0/1`; system dashboard currently groups the modern `event_source`; event history returns direct children ordered by ID ascending. These are **modern implementation facts**, not proof that Legacy behaves the same.

## Specific query items still needed

1. Exact legacy select/where/join/group/order/row-limit SQL for each PHP Event endpoint.
2. Definition/grants for `normalised_event_v` and any synonyms/materialized views.
3. Clarify whether parent/history is direct-child, recursive chain, same-batch or another relationship.
4. Confirm date timezone, inclusivity and precision; class/type null/unknown behavior; system normalization.
5. Confirm permission checks at the server/API layer, not just hidden menus.

