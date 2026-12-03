# Credit POC — Implementation Plan

| | |
|---|---|
| Status | Implemented (POC) |
| Branch | `feature/credit-poc-implementation` |
| Base | `080c439` (Phase 3 blueprint) |
| Scope | Credit Management vertical slice only |

## 1. Purpose

Deliver a runnable vertical slice (UI → REST API → application → domain → repository → PostgreSQL)
that demonstrates search, detail, create, update, soft deactivate and audit for credit records,
without touching legacy or production.

## 2. Work slices and status

| Slice | Content | Status |
|---|---|---|
| S0 Foundation | Repository inspection, version compatibility, PostgreSQL selection, plan | ✅ |
| S1 Backend | Flyway schema, mock auth sessions, credit domain/application, REST API, OpenAPI | ✅ |
| S2 UI | Login, shell, list/search/filter/sort/paging, detail, create, edit | ✅ |
| S3 Audit & RBAC | Transactional before/after audit, append-only guard, VIEWER/OPERATOR | ✅ |
| S4 Completion | Playwright workflow, Docker Compose, CI, isolation verification, docs | ✅ (see report for what was executed) |

## 3. Confirmed decisions applied

Mock authentication; PostgreSQL; Next.js + TypeScript + Ant Design; modular monolith; Docker;
permissive business rules; no Oracle/legacy connection; no production credentials.

## 4. Technology decisions (evidence in ADR-021)

| Area | Selected | Evidence |
|---|---|---|
| Java | Temurin 21.0.13.1 LTS | Build and tests executed on this JDK |
| Spring Boot | 4.2.0 | Compiles and runs; Boot 4.2 supports Java 17–27 |
| Database | PostgreSQL 17.12 (`postgres:17.12-alpine`) | Testcontainers integration suite and Compose stack |
| Migration | Flyway via `spring-boot-flyway` | Schema created and validated (`ddl-auto=validate`) |
| Frontend | Next.js 16.5.0, React 19.3.1, Ant Design 6.7.2, TypeScript 5.9.3 | Lint, typecheck and production build pass |
| E2E | Playwright 1.65.2 | Workflow spec executed against the Compose stack |

## 5. Deliberate deviations from `credit-poc-specification.md`

| # | Earlier specification | Implemented | Reason |
|---|---|---|---|
| D-1 | `ck_credit_amount CHECK (>= 0)` | No CHECK | V-1 is an **assumption**, not confirmed. The prompt forbids database constraints for unconfirmed business rules. |
| D-2 | `ck_credit_period CHECK (end >= start)` | No CHECK | V-3 is an assumption; the UI shows what was stored instead of rejecting it. |
| D-3 | `credit_limit_type` constrained to AUTO/FIX/TEMP | Free text, max 50 | CLR-003: legacy has two different type representations; mapping is unconfirmed. |
| D-4 | `customer_name NOT NULL` | Nullable | The provided sample has no party names. Inventing a name would misrepresent data; absence is preserved and shown as `—`. |
| D-5 | Synthetic data 100% | Observed sample identities + labelled synthetic fallback | The user directed the POC to use `NORMALISED_EVENT.sql`; see sample mapping doc. |
| D-6 | `Idempotency-Key` on create | Not implemented | Not requested by the POC prompt; recorded as a known limitation and follow-up. |
| D-7 | Hard DELETE endpoint (gated) | Not implemented | CLR-038 open; soft deactivation only. |

## 6. What is intentionally absent

- No connection, driver or credential for Oracle/Legacy.
- No CBS/HLR/external integration.
- No production identity provider (mock sessions only).
- No permanent deletion.
- No business rule mapping for credit type, amount sign, priority or period.
- No claim of Oracle compatibility.

## 7. Follow-ups

1. Obtain the real credit sample dataset (CLR-064) and replace the identity-only import.
2. Decide credit type mapping (CLR-003), amount/period rules (CLR-065), deletion policy (CLR-038).
3. Confirm data ownership for `CUSTOMER`/`SUB_CREDIT_LIMIT` before any production write path.
4. Idempotency and If-Match semantics for a production contract.
5. Production IdP + BFF session hardening (ADR-007).
