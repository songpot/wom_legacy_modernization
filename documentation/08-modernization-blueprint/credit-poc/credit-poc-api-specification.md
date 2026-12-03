# Credit POC — API Specification

> New internal POC contract. It is **not** a legacy WOM API and makes no backward-compatibility claim
> (ADR-015). OpenAPI is served at `/v3/api-docs` and Swagger UI at `/swagger-ui.html`.

Base path: `/api/v1` · Content type: `application/json` · Timestamps: UTC `LocalDateTime`.

## 1. Authentication

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/auth/login` | public | `{username, password}` → `{token, expiresAt, user}` |
| POST | `/auth/logout` | bearer | Revokes the session; `204` |
| GET | `/auth/me` | bearer | Current `{id, username, displayName, role}` |

The browser never calls these directly: Next.js BFF routes store the token in an HttpOnly cookie.
Tokens are opaque, 256-bit, stored server-side as SHA-256 hashes.

## 2. Credit records

| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/credit-records` | VIEWER+ | Search with pagination/sorting |
| GET | `/credit-records/{id}` | VIEWER+ | Detail |
| POST | `/credit-records` | OPERATOR | Create; returns `201` + `Location` |
| PUT | `/credit-records/{id}` | OPERATOR | Update with expected `version` (and optional `If-Match`) |
| POST | `/credit-records/{id}/deactivate` | OPERATOR | Soft deactivation to `INACTIVE` |
| GET | `/credit-records/{id}/audit` | VIEWER+ | Audit history, oldest first |

No `DELETE` endpoint exists: hard deletion is unresolved (CLR-038).

### Search parameters

| Param | Default | Notes |
|---|---|---|
| `identity` | — | case-insensitive contains on `primary_identity` |
| `customerName` | — | case-insensitive contains |
| `creditLimitType` | — | exact match on the raw stored code |
| `status` | — | `ACTIVE` or `INACTIVE` |
| `page` | `0` | zero-based, must be ≥ 0 |
| `size` | `20` | 1–100 |
| `sort` | `createdAt` | `id, primaryIdentity, customerName, creditLimitType, status, createdAt, updatedAt` |
| `direction` | `desc` | `asc` or `desc` |

Response: `{items, page, size, totalElements, totalPages}`.

### Create request

```json
{
  "primaryIdentity": "66190010050",
  "customerName": "Optional name",
  "creditLimitType": "AUTO",
  "autoLimit": 1500.00,
  "fixLimit": null,
  "tempLimit": null,
  "effectiveStart": "2026-01-01",
  "effectiveEnd": null
}
```

Validation is technical only: identity required (≤50), name ≤255, type ≤50, amounts 15 integer digits
and 2 decimals, dates ISO-8601. Negative amounts and end-before-start are accepted and preserved.
`customerName` may be omitted.

### Update request

Same fields plus `version` (required, must match the stored version). A mismatch returns `409`;
`If-Match: "<version>"`, when supplied, must equal `version`.

### Response

Includes `status`, `dataOrigin`, `version`, `createdBy/At`, `updatedBy/At` and all stored fields.

### Audit response

```json
[{
  "auditId": 12,
  "action": "UPDATE",
  "actorId": "operator",
  "actorName": "POC Operator",
  "timestamp": "2026-12-03T10:15:30",
  "correlationId": "corr-1",
  "beforeValues": {"autoLimit": 1500.00, "...": "..."},
  "afterValues": {"autoLimit": 2500.00, "...": "..."}
}]
```

## 3. Errors

RFC 7807 `application/problem+json`:

```json
{
  "type": "https://wom-poc.internal/problems/conflict",
  "title": "Conflict",
  "status": 409,
  "detail": "Credit record was modified by another user. Reload and retry.",
  "code": "conflict",
  "correlationId": "4a1c..."
}
```

| Status | Code | When |
|---|---|---|
| 400 | `validation_failed`, `invalid_request` | DTO validation, bad enum/sort/size |
| 401 | `unauthorized` | missing/invalid/expired session |
| 403 | `forbidden` | VIEWER attempting a write |
| 404 | `not_found` | unknown record |
| 405 | `method_not_allowed` | unsupported method (e.g. audit mutation) |
| 409 | `conflict`, `concurrent_modification` | stale version, already inactive |
| 500 | `internal_error` | sanitized; details logged with correlation id |

`X-Correlation-Id` is echoed on every response; a safe client value is reused, otherwise a UUID is
generated. It is stored in audit entries.

## 4. Authorization matrix (verified by tests)

| Operation | VIEWER | OPERATOR | Anonymous |
|---|---|---|---|
| Search / detail / audit | ✅ 200 | ✅ 200 | 401 |
| Create / update / deactivate | ❌ 403 | ✅ | 401 |
| Mutate audit | ❌ 405 | ❌ 405 | 401 |

## 5. Related

[Architecture](credit-poc-architecture.md) · [Business rules](credit-poc-business-rule-register.md) ·
[Test strategy](credit-poc-test-strategy.md)
