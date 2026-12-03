# Credit POC — Business Rule Register

> Classification: **CONFIRMED** (evidence or explicit decision) · **UNCONFIRMED** (business decision
> missing) · **ASSUMPTION** (not approved, never enforced) · **TECHNICAL_VALIDATION** (data integrity,
> not business policy).
>
> No UNCONFIRMED or ASSUMPTION rule is enforced in code or DDL. Where a value is unknown it is stored
> and displayed as-is.

## 1. Field-level rules

| ID | Rule | Classification | Evidence / reason | POC behaviour |
|---|---|---|---|---|
| BR-01 | `primary_identity` required, ≤ 50 chars | CONFIRMED (length), TECHNICAL (required) | `SUB_CREDIT_LIMIT.PRIMARY_IDENTITY VARCHAR2(50) NOT NULL` | Reject blank/overlong |
| BR-02 | `customer_name` ≤ 255 chars | CONFIRMED (length) | `CUSTOMER.CUSTOMER_NAME VARCHAR2(255)` | Reject overlong; absence allowed (sample has no names) |
| BR-03 | Amount scale ≤ 2, integer digits ≤ 15 | CONFIRMED (datatype) | `NUMBER(17,2)` in `CUSTOMER`/`CREDIT_HISTORY` | Reject > 2 decimals / > 15 integer digits |
| BR-04 | Amount must be ≥ 0 | **ASSUMPTION** (V-1) | Not stated by source; spec labels it an assumption | **Not enforced**; negative stored and shown |
| BR-05 | `effective_end ≥ effective_start` | **ASSUMPTION** (V-3) | Calendar intuition only | **Not enforced**; reversed period stored and shown |
| BR-06 | At least one credit limit must be present | **UNCONFIRMED** (V-6) | Not evidenced | **Not enforced** |
| BR-07 | Limit priority / relationship (e.g. FIX ≥ AUTO) | **UNCONFIRMED** (CLR-002) | Not evidenced | **Not implemented** |
| BR-08 | `credit_limit_type` ∈ {AUTO, FIX, TEMP} | **UNCONFIRMED** (CLR-003) | Legacy stores a NUMBER code in `CUSTOMER` and a different VARCHAR rate-band in `SUB_CREDIT_LIMIT` | Free-text raw value, ≤50, never translated |
| BR-09 | Currency is THB only | **UNCONFIRMED** (CLR-033) | No currency column in legacy credit data | No currency field; amounts are unit-less |
| BR-10 | Customer ownership / source of truth (`CUSTOMER` vs `SUB_CREDIT_LIMIT`) | **UNCONFIRMED (BLOCKING for production)** (CLR-032/040) | Two writable locations | POC table only; no legacy write path |

## 2. Lifecycle and audit rules

| ID | Rule | Classification | POC behaviour |
|---|---|---|---|
| BR-11 | Create starts `ACTIVE` | TECHNICAL_VALIDATION (POC scope) | Applied |
| BR-12 | Deactivation is soft; record and audit retained | CONFIRMED (POC scope, spec F-5) | `status=INACTIVE`; no hard delete |
| BR-13 | Deactivating an inactive record fails | TECHNICAL_VALIDATION | `409 conflict` |
| BR-14 | Reactivation allowed? | **UNCONFIRMED** | No reactivate endpoint |
| BR-15 | Hard delete allowed / who approves | **UNCONFIRMED** (CLR-038) | No `DELETE` endpoint |
| BR-16 | Who may modify credit records | TECHNICAL_VALIDATION for POC (VIEWER/OPERATOR); production roles **UNCONFIRMED** (CLR-013) | `@RequireRole(OPERATOR)` |
| BR-17 | Every mutation audited with before/after and real actor | CONFIRMED (POC requirement) | Same transaction; actor from session |
| BR-18 | Audit is immutable through APIs/SQL | TECHNICAL_VALIDATION | Read-only API + append-only trigger |
| BR-19 | Concurrent edits must not silently overwrite | TECHNICAL_VALIDATION | `@Version` + `If-Match` → `409` |

## 3. Explicit non-rules

The following are **not** business validation and must not be presented as such:

- column lengths, decimal scale, required identity and role checks;
- POC lifecycle defaults (`ACTIVE`) and status vocabulary;
- `data_origin` provenance labels.

## 4. Behaviour visible to users

The UI states that business rules are permissive, shows raw type codes, shows `—` for absent values,
and never replaces an unknown value with a default. The audit page shows exactly what was written.

## 5. Open clarifications for this POC

CLR-002, CLR-003, CLR-013, CLR-032, CLR-033, CLR-038, CLR-040, CLR-064 (missing credit sample),
CLR-065 (amount/period rules are assumptions), CLR-066 (reactivation), CLR-067 (currency),
CLR-068 (audit retention/PII). See `../need-clarification.md`.
