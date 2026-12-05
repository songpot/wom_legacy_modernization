# 04 — Legacy database inventory

## Sources and discovered objects

SQL evidence is limited to `legacy/sql/ATLANTA_OPERATOR.sql`, `legacy/sql/NORMALISED_EVENT.sql`, `legacy/sql/CAT_RTC_OM.sql`. Existing [table inventory](../06-database/01-table-inventory.md) lists 29 application table names and separately identifies `TOAD_PLAN_TABLE` as a tooling artifact. Some SQL files repeat table DDL/data; count unique table names, not `CREATE TABLE` statements across dumps.

Application table names: `ATLANTA_OPERATOR`, `ATLANTA_PROFILE`, `MENU`, `PROFILE_MENU`, `EMP`, `CUSTOMER`, `CUSTOMER_NODE_TYPE`, `CREDIT_SEARCH`, `CREDIT_HISTORY`, `SUB_CREDIT_LIMIT`, `SERVICE_TYPE`, `PRODUCT_HISTORY`, `PAYMENT`, `PAYMENT_BATCH`, `PAYMENT_TYPE`, `REFERENCE_CODE`, `REFERENCE_TYPE`, `SEQ`, `NORMALISED_EVENT`, `NORMALISED_EVENT_TEMP`, `NORMALISED_EVENT_1479`, `NORMALISED_EVENT_1481`, `NORMALISED_EVENT_1481_2`, `BULK_LOAD`, `BULK_LOAD_COLUMN`, `BULK_LOAD_FILE`, `ATTACH_HISTORY`, `HLR_VALIDITY`; `TOAD_PLAN_TABLE` is not business data. `ATLANTA_GROUP` is referenced by columns/code but its DDL is absent from the provided dump.

| Object class | Found | Evidence / limitation |
|---|---:|---|
| Tables | 28 application `CREATE TABLE` definitions + 1 tooling table in the provided DDL; the prior inventory lists 29 application names because it includes missing `ATLANTA_GROUP` | Oracle DDL files above; repeated definitions in `NORMALISED_EVENT.sql` are not unique objects |
| Views | 0 definitions in provided SQL; 1 view reference | `normalised_event_v` used by PHP per module inventory but definition absent: `NEED_CLARIFICATION` |
| Sequences | 0 Oracle `CREATE SEQUENCE` definitions found in provided dump | `SEQ` is an application table (name/value/inc), not proof of Oracle sequence objects |
| Procedures/functions/packages | 0 definitions found in provided SQL | Source may invoke behavior not represented in dumps; inventory is not an assertion none exist in deployed DB |
| Triggers | 0 definitions found in provided SQL | No complete database export/object catalog supplied |
| Jobs/schedulers | No Oracle scheduler definitions found | Java poll threads and PHP/manual file flows are in [batch inventory](10-batch-and-worker-inventory.md) |

Schema is `CAT_RTC_OM`. Several foreign keys, columns and object meanings remain inferred/unknown. `NORMALISED_EVENT` has 76 columns; `BULK_LOAD` uses `COL_01..COL_70`; multiple tables use `GENERAL_*`. `ATLANTA_GROUP` and `normalised_event_v` gaps are explicit. Refer to source inventory and [unknowns](../03-requirements/02-unknowns-and-clarifications.md).
