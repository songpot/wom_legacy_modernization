# ADR-021 — Credit POC Implementation Decisions

**Status:** PROPOSED (POC scope only — does not change production decisions)
**Date:** 2026-12-03
**Deciders:** POC implementer, Architect (review pending)
**Related:** ADR-003, ADR-004, ADR-006, ADR-007, ADR-010, ADR-011, ADR-013, ADR-015, `../credit-poc/`

---

## Context

The blueprint specified the Credit POC but left version, schema and data decisions open. A runnable
vertical slice was required to validate the approach without touching Production Oracle or legacy
systems. The user also directed the POC to use sample data from `legacy/sql/NORMALISED_EVENT.sql`.

This ADR records the decisions taken **for the POC only**. It does not finalize ADR-003 (Java version),
ADR-004 (production database) or ADR-006 (audit storage).

---

## Decision

1. **Runtime versions:** Java 21 LTS (Temurin 21.0.13.1) with Spring Boot 4.2.0; PostgreSQL 17.12
   (`postgres:17.12-alpine`); Flyway via `spring-boot-flyway`; Next.js 16.5.0, React 19.3.1,
   Ant Design 6.7.2, TypeScript 5.9.3, Playwright 1.65.2.
   Java 25 remains the blueprint candidate; Java 21 was chosen for the POC because it is inside the
   Boot 4.2 support range and has the broadest tooling support. **This is not the production decision.**
2. **Permissive business rules:** no CHECK constraint or validation for rules classified
   UNCONFIRMED/ASSUMPTION (amount sign, period order, type vocabulary, at-least-one-limit, priority).
   Unknown values are stored and displayed verbatim.
3. **Schema is a new POC schema**, not a copy of `CUSTOMER`/`SUB_CREDIT_LIMIT`; no legacy table is read
   or written. Portability is kept mechanical (no `ENUM`, `JSONB`, `RETURNING`, `ON CONFLICT`).
4. **`customer_name` is nullable** in the POC, deviating from `CUSTOMER.CUSTOMER_NAME NOT NULL`,
   because the provided sample has no names and inventing them would falsify data. Production schema
   mapping stays open (CLR-069).
5. **Provenance column `data_origin`** (`OBSERVED_SAMPLE` / `SYNTHETIC` / `USER`) is added so no
   synthetic row can be mistaken for the user's sample.
6. **Audit** is written in the same transaction as the business change, stored as JSON text in
   `credit_audit`, protected by an append-only trigger and a read-only API. Actor identity comes from
   the session. Production storage remains ADR-006.
7. **Mock authentication** (BCrypt users, opaque hashed session tokens, HttpOnly cookie set by the
   Next.js BFF) is POC-only and does not amend ADR-007.
8. **Optimistic concurrency** via JPA `@Version`, with `If-Match` accepted but not required.
9. **No hard delete, no reactivation** in the POC (CLR-038/066 open).
10. **Ports are configurable** (`API_PORT`, `WEB_PORT`); published ports bind to `127.0.0.1` and the
    database is not published in the base Compose file.

---

## Consequences

**Positive**

- The slice is runnable and testable end-to-end on a developer machine.
- No business rule is silently enforced; gaps are visible in the UI and in CLRs.
- Domain/application code is framework-light and reusable if API/Worker split is later needed.
- Isolation is demonstrable: no Oracle driver, no legacy credential, no published DB port.

**Negative / risks**

- A nullable `customer_name` and permissive validation mean the POC cannot be used as a production
  schema without decisions (CLR-065/069).
- Mock auth could be mistaken for an approved authentication design; ADR-007 still governs production.
- Audit JSON in PostgreSQL may not survive the Oracle migration unchanged (ADR-006/013).
- Sample credit fields are absent (CLR-064), so seeded credit data does not exercise realistic values.
- Versions are pinned for the POC; ADR-003 still requires a compatibility spike.

---

## Verification

- Backend: 13 tests pass (`mvn -B test`), including CRUD+audit, 401/403, 409, unknown-value
  preservation, audit immutability and rollback.
- Frontend: ESLint, `tsc --noEmit`, `next build` pass.
- Stack: Compose services healthy; 2,000 sample identities imported.
- E2E: Playwright workflow passes against the running stack.
- Evidence and limitations: `../credit-poc/credit-poc-implementation-report.md`.

---

## Alternatives considered

| Alternative | Why not chosen |
|---|---|
| Java 25 + Boot 4.2 for the POC | No local toolchain guarantee and spike not approved (ADR-003) |
| PostgreSQL 16 | 17 is current and equally supported by driver/Flyway/Testcontainers |
| Copy legacy tables into the POC | Would imply legacy-compatible semantics that are unconfirmed |
| Synthetic-only data | The user directed the POC to use the provided sample; absence is documented instead |
| Enforce V-1/V-3 in DDL | Prompt forbids enforcing unconfirmed business rules |
| MySQL/MariaDB | PostgreSQL was the approved candidate and gives the required case-insensitive search and transactional DDL |

---

## Follow-up

CLR-064 (authoritative credit dataset), CLR-065 (amount/period rules), CLR-066 (reactivation),
CLR-068 (audit retention/PII), CLR-069 (production `customer_name` nullability), ADR-003 spike,
ADR-006 audit storage decision, Oracle compatibility suite.
