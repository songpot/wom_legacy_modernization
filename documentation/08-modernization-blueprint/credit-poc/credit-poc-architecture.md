# Credit POC — Architecture

## 1. Purpose

Describe the implemented runtime and code structure of the Credit POC so it can be reviewed and later
split into API and Worker deployments without rewriting business logic.

## 2. Runtime flow

```
Browser
  │  same-origin fetch, HttpOnly session cookie (no token in JS)
  ▼
Next.js 16.5 (apps/web)
  ├─ App Router pages (client components, Ant Design)
  ├─ Middleware: cookie presence redirect only
  └─ BFF route handlers /api/*  ──Bearer token──▶ Spring Boot 4.2 (apps/api)
                                                   ├─ web/api (controllers, DTOs, validation)
                                                   ├─ application (use cases, transactions)
                                                   ├─ domain (records, ports, no framework)
                                                   └─ infrastructure (JPA, Flyway, audit adapter)
                                                              │
                                                              ▼
                                                        PostgreSQL 17
```

- The browser never sees the API token: the BFF stores it in an `HttpOnly`, `SameSite=Lax` cookie.
- State-changing BFF routes reject foreign `Origin` headers.
- Backend authorization is authoritative; the UI only hides actions it knows are unavailable.

## 3. Backend module boundaries

| Package | Responsibility | Forbidden |
|---|---|---|
| `credit.domain` | `CreditRecord`, status, audit entry, repository/audit ports | Spring, JPA, HTTP |
| `credit.application` | Use cases, transaction boundary, optimistic version check | SQL, JPA |
| `credit.infrastructure` | JPA entities/repositories, specifications, audit JSON adapter | Business rules |
| `credit.api` | REST controller, request/response DTOs, validation | Persistence access |
| `iam` | Mock users, sessions, login/logout/me | Credit rules |
| `shared` | Correlation id, RFC 7807 handler, role checks, errors | Module-specific logic |
| `config` | Clock, password encoder, interceptor wiring, OpenAPI | Business logic |

Dependency direction points inward. `CreditController` maps domain records to DTOs explicitly; JPA
entities are never serialized.

## 4. Authentication and authorization

- POC mock identity: `poc_user` with BCrypt password hashes, `poc_session` with SHA-256 token hashes,
  TTL (`SESSION_TTL_MINUTES`, default 60).
- Login issues a 256-bit opaque token once; logout revokes the server-side session.
- `AuthInterceptor` authenticates every `/api/**` route except login, then enforces `@RequireRole`.
- `VIEWER`: read/search/audit. `OPERATOR`: additionally create, update, deactivate.
- The audit actor comes from the session, never from the request body.
- **This is not a production identity solution**; production uses OIDC + BFF (ADR-007).

## 5. Error model

RFC 7807 `ProblemDetail` with `code`, `detail`, `correlationId` and optional `errors[]`.
Handled: 400 validation/invalid input, 401 unauthenticated, 403 role/authorization, 404 not found,
405 unsupported method, 409 optimistic conflict or invalid lifecycle, 500 sanitized internal error.

## 6. Concurrency and consistency

- `credit_record.version` is a JPA `@Version` optimistic lock.
- Updates submit the expected version; `If-Match` is also accepted and must agree.
- Audit append runs inside the same transaction as the business write; a failure rolls both back.
- `credit_audit` has no update/delete API and a PostgreSQL trigger rejects UPDATE/DELETE.

## 7. Future API/Worker split

Domain and application packages have no web dependency, so a worker can reuse them. The audit port
and repository ports already isolate infrastructure. POC audit storage is PostgreSQL-specific by
choice; ADR-006 still requires a production storage decision.

## 8. Related documents

[Implementation plan](credit-poc-implementation-plan.md) · [Database design](credit-poc-database-design.md) ·
[API specification](credit-poc-api-specification.md) · [ADR-021](../adr/ADR-021-credit-poc-implementation.md)
