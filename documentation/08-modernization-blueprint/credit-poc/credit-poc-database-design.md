# Credit POC — Database Design

## 1. Purpose

Document the implemented POC schema, why each constraint exists, and what must change for the Oracle
target. The POC database is isolated PostgreSQL; **nothing here proves Oracle compatibility**.

## 2. Engine decision

PostgreSQL **17.12** (`postgres:17.12-alpine`) was selected over 16 for the POC because:

- current supported minor with an official Alpine image (smaller, reproducible);
- PostgreSQL JDBC, Hibernate 7 (Spring Boot 4.2) and Flyway 13 support both 16 and 17, so 17 adds no
  driver/migration risk;
- Testcontainers starts the same image used by Compose, keeping tests and runtime identical.

PostgreSQL-specific implementation is limited to identity columns and the audit trigger. JSON is
stored as `TEXT` (not `JSONB`) and no `ENUM`, `ARRAY`, `ON CONFLICT` or `RETURNING` is used, to keep an
Oracle migration mechanical.

## 3. Tables

### `poc_user` (mock identity)

| Column | Type | Notes |
|---|---|---|
| `id` | BIGINT identity PK | Oracle: `NUMBER(19)` + sequence |
| `username` | VARCHAR(50) unique NOT NULL | login name |
| `display_name` | VARCHAR(100) NOT NULL | shown as audit actor name |
| `role` | VARCHAR(20) NOT NULL | `VIEWER` / `OPERATOR` (enforced in code, not DB) |
| `password_hash` | VARCHAR(100) NOT NULL | BCrypt; never plaintext |
| `enabled` | SMALLINT NOT NULL | 1/0; avoids PostgreSQL `BOOLEAN` |
| `created_at` | TIMESTAMP NOT NULL | UTC by convention |

### `poc_session`

| Column | Type | Notes |
|---|---|---|
| `token_hash` | VARCHAR(64) PK | SHA-256 hex of the opaque token |
| `user_id` | BIGINT FK → `poc_user` | `ON DELETE CASCADE` |
| `issued_at`, `expires_at` | TIMESTAMP NOT NULL | TTL 60 minutes by default |
| `revoked_at` | TIMESTAMP | set by logout |

Indexes: `user_id`, `expires_at`.

### `credit_record`

| Column | Type | Notes |
|---|---|---|
| `id` | BIGINT identity PK | |
| `primary_identity` | VARCHAR(50) NOT NULL | identity/MSISDN from the sample |
| `customer_name` | VARCHAR(255) NULL | absent in most sample rows; not invented |
| `credit_limit_type` | VARCHAR(50) NULL | **raw** legacy code, unmapped |
| `auto_limit`, `fix_limit`, `temp_limit` | NUMERIC(17,2) NULL | matches legacy `NUMBER(17,2)` |
| `effective_start`, `effective_end` | DATE NULL | no ordering constraint |
| `status` | VARCHAR(20) NOT NULL | `ACTIVE` / `INACTIVE` |
| `data_origin` | VARCHAR(20) NOT NULL | `OBSERVED_SAMPLE` / `SYNTHETIC` / `USER` |
| `version` | INTEGER NOT NULL | optimistic lock |
| `created_by`, `created_at` | VARCHAR(100)/TIMESTAMP NOT NULL | |
| `updated_by`, `updated_at` | nullable | |

Indexes: identity, customer name, status, created_at.

### `credit_audit` (append-only)

| Column | Type | Notes |
|---|---|---|
| `audit_id` | BIGINT identity PK | |
| `entity_type` | VARCHAR(50) NOT NULL | `CREDIT_RECORD` |
| `entity_id` | BIGINT NOT NULL | no FK, so history survives any future hard delete |
| `action` | VARCHAR(20) NOT NULL | `CREATE` / `UPDATE` / `DEACTIVATE` |
| `actor_id`, `actor_name` | VARCHAR(50)/VARCHAR(100) NOT NULL | taken from the session |
| `before_values`, `after_values` | TEXT NULL | JSON text; `NULL` before-values on create |
| `correlation_id` | VARCHAR(64) | request correlation id |
| `created_at` | TIMESTAMP NOT NULL | |

Indexes: `(entity_type, entity_id, created_at)`, `(actor_id, created_at)`.

## 4. Integrity rules actually enforced

| Rule | Classification | Implementation |
|---|---|---|
| Primary/foreign keys, uniqueness | TECHNICAL_VALIDATION | DDL |
| Required identity, status, origin | TECHNICAL_VALIDATION | `NOT NULL` |
| Length (50/255/50) and 2-decimal scale | CONFIRMED (legacy column definitions) | DDL + DTO validation |
| Audit rows cannot be updated/deleted | TECHNICAL_VALIDATION | PL/pgSQL trigger (POC); Oracle: grant INSERT/SELECT only |
| Amounts ≥ 0 | **not enforced** | V-1 is an assumption (CLR-065) |
| End ≥ start | **not enforced** | V-3 is an assumption (CLR-065) |
| At least one limit | **not enforced** | V-6 unconfirmed |
| Type ∈ AUTO/FIX/TEMP | **not enforced** | CLR-003 open |
| Delete policy | **not implemented** | CLR-038 open; soft deactivate only |

## 5. Migration and seed separation

- `src/main/resources/db/migration/poc/V1__credit_poc_baseline.sql` is the only application migration.
- `PocDataSeeder` runs only with `wom.seed.enabled=true` (default true for the POC) and never edits
  migrations. Sample CSV import is capped and idempotent (skipped when the table is non-empty).
- Tests use the same migration with seeding disabled and their own fixtures.
- Downgrade: drop the four tables and the trigger function; no production object is touched.

## 6. Oracle portability notes

| POC | Oracle target | Action |
|---|---|---|
| `BIGINT IDENTITY` | `NUMBER(19)` + sequence or `GENERATED ... AS IDENTITY` (12c+) | choose at migration design |
| `TIMESTAMP` | `TIMESTAMP` | keep UTC convention |
| `DATE` | `DATE` | same date-only semantics |
| `TEXT` audit JSON | `CLOB` | rewrite audit adapter or choose a different audit store (ADR-006 open) |
| trigger | `BEFORE UPDATE OR DELETE` trigger or privilege-only | requires DBA approval |
| `VARCHAR` | `VARCHAR2` | length semantics differ (bytes vs chars) |
