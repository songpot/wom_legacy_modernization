# 07 — Oracle compatibility readiness

Current implementation is PostgreSQL 17 POC. No Production Oracle access or migration execution occurred. Similar column names or source-level use of portable functions do not establish Oracle compatibility.

## Evidence gaps

| Topic | Repository evidence | Readiness / requested DBA evidence |
|---|---|---|
| Tables/columns/constraints | Three SQL files; repeated table DDL/data. 28 business table definitions are present; `ATLANTA_GROUP` is referenced but DDL absent; `TOAD_PLAN_TABLE` is tooling | Obtain canonical metadata-only export with schema/object owner and constraints |
| Views | PHP references `normalised_event_v`; no view DDL found | Obtain `DBMS_METADATA` definition, grants and dependencies |
| Sequences | `SEQ` table contains sequence-like data; no Oracle `CREATE SEQUENCE` definition found | Obtain sequence list, increment/cache/order/current-value and consumer usage |
| Procedures/functions/packages | No definitions found in supplied SQL; Java/PHP may call unseen DB routines | Export names/signatures/source/privileges and call sites |
| Triggers | No trigger DDL found | Export trigger definitions, firing order and transaction side effects |
| Scheduled jobs | No Oracle job DDL found | Export DBMS_JOB/DBMS_SCHEDULER metadata, schedules, credentials and owners (redacted) |
| Type precision | Oracle NUMBER/VARCHAR2/DATE vs POC BIGINT/NUMERIC/VARCHAR/TIMESTAMP | Field-by-field precision, scale, byte/char semantics and overflow policy |
| Empty string vs NULL | Oracle character empty strings may normalize differently from PostgreSQL empty strings | Golden null/empty cases for every searched/required field |
| Date/time | Legacy screens display Buddhist Era; DB has DATE; POC uses timestamp and Hibernate UTC | Confirm source timezone, session timezone, precision and daylight/BE conversion |
| Isolation/locking | Legacy worker claim locking not established; POC outbox uses leases/fencing | DBA-approved isolation, row-lock and concurrency expectations |
| Pagination/sorting | Legacy SQL includes DB-specific patterns; POC uses JPA Pageable and mapped sort whitelist | Compare stable ordering, collation, null placement and page boundaries |
| Numeric ID filtering | Legacy UI documents partial numeric text search; POC uses `to_char` format | Validate large/negative IDs, numeric precision and function/index plan on target Oracle |
| SQL functions/indexes | POC uses `to_char`, JPQL plus adapter-specific queries | EXPLAIN plans and matching Oracle index strategy on representative synthetic volume |
| Transactions/import | POC Flyway V1–V7 and importer target PostgreSQL | Define cutover, reconciliation, rollback and consistency window; no live data copy |

## Non-production validation plan

1. DBA supplies sanitized metadata export and a non-production Oracle version matching the proposed target.
2. Business Owner approves synthetic rows that cover null/empty, long identifiers, decimal boundaries, date edges, parent-child links and event classes.
3. Validate DDL/type mapping and Flyway/Oracle migration scripts in a disposable non-production schema; never run POC Flyway directly against Oracle.
4. Compare event search, history, summary/dashboard and order-status queries against approved expected outputs; capture result hashes/row counts without subscriber data.
5. Exercise simultaneous worker claims, transaction rollback, timeout and restart/replay. Confirm no duplicate side effects using a synthetic downstream stub.
6. Capture plans/index usage, precision/time-zone results and reconciliation. DBA + Business Owner sign the evidence before assigning `SIT_VERIFIED` or `COMPATIBILITY_VERIFIED`.

**Current label:** `UNVERIFIED` for Oracle compatibility; production Oracle remains untouched.

