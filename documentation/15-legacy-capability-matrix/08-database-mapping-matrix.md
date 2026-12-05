# 08 — Database mapping matrix

Oracle source: `legacy/sql/ATLANTA_OPERATOR.sql`, `NORMALISED_EVENT.sql`, `CAT_RTC_OM.sql`; modern POC source: `apps/backend/wom-infrastructure/src/main/resources/db/migration/poc/**`, importer `tools/wom-data-profiler/**`. No Oracle compatibility is inferred from similar names or portable-looking SQL.

| Legacy Oracle object | Modernized object | Mapping/evidence | Status and gap |
|---|---|---|---|
| `NORMALISED_EVENT` (76 cols; snapshot data) | `event.normalised_event` | V2 migration, POC importer; lower-case columns; `general_20` bytea; imported SIT snapshot documented in `10-wom-backend/04-database-design.md` | Partial schema/data mapping; parent references may point outside export; no production Oracle verification |
| `NORMALISED_EVENT_TEMP`, `_1479`, `_1481`, `_1481_2` | None directly | Oracle dump tables | `NOT_IN_SCOPE`; partition/archive lifecycle not mapped |
| `REFERENCE_CODE` | `basedata.reference_code` | V3, imported values + synthetic event-class codes | Partial; source rows/type coverage and constraints differ |
| `REFERENCE_TYPE` | `basedata.reference_type` | V3 seed; source dump absent/incomplete per existing design | Synthetic seed; no direct parity claim |
| `ATLANTA_OPERATOR` | `security.app_user` | V4; identity fields and status map conceptually | Not 1:1; no legacy password import; operator/group/audit semantics need approval |
| `ATLANTA_PROFILE` | `security.profile` | V4 | Partial; profile semantics and IDs/permissions need reconciliation |
| `PROFILE_MENU` | `security.profile_menu_permission` | V4 | Permission model expanded to booleans; legacy allow/deny semantics need proof |
| `MENU` | `security.menu` | V4 | Partial; URL/visibility/hierarchy mapping needs validation |
| Legacy audit columns/logging | `audit.audit_entry` | V5 new table | New design; retention and action mapping unverified |
| No direct legacy equivalent (technical order model) | `integration.orders`, `order_items`, `order_steps`, history, attempts/outbox | V6/V7 | New technical POC schema; must not present as verified legacy state machine |
| `SEQ` table | No proven 1:1 target | Legacy table has sequence-like columns | Semantics/atomicity unknown; not an Oracle sequence definition |
| `BULK_LOAD*`, `ATTACH_HISTORY`, CUSTOMER/CREDIT/PAYMENT/PRODUCT tables | None in current modern feature scope | Oracle DDL + PHP modules | `NOT_IN_SCOPE`; requires mapping and migration design |
| `HLR_VALIDITY` | None | Oracle DDL; `HSS9860` code | `NOT_IN_SCOPE`; provisioning reference rules not mapped |
| `normalised_event_v` | No view equivalent confirmed | PHP query source references it; view DDL absent | `NEED_CLARIFICATION`; need deployed view definition and grants |

POC schema includes `event`, `basedata`, `security`, `audit`, `integration`, `legacy_import`; Flyway V1–V7 is PostgreSQL POC only. Column types, identity/sequence behavior, boolean representation, indexes, isolation and query semantics must be verified against supported Oracle version before any Oracle claim. Never apply POC migrations to production Oracle.
