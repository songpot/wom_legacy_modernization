# Credit Management POC — Implementation Documentation

> Status: **CREDIT_POC_IMPLEMENTATION_COMPLETE (POC only)** — see [`credit-poc-implementation-report.md`](credit-poc-implementation-report.md).
> This is **not** a production readiness statement and does **not** prove Oracle compatibility.

## Purpose

This folder documents the working Credit Management vertical slice that implements the scope in
`../credit-poc-specification.md` and the confirmed decisions of the POC prompt. It does not replace
the Phase 2/3 blueprint; it records what was actually built and tested.

## Documents

| Document | Content |
|---|---|
| [implementation plan](credit-poc-implementation-plan.md) | Slices, decisions, conflicts with the earlier specification |
| [architecture](credit-poc-architecture.md) | Modular monolith layout, BFF, auth and error model |
| [database design](credit-poc-database-design.md) | Tables, constraints, indexes, portability notes |
| [API specification](credit-poc-api-specification.md) | Endpoints, DTOs, errors, pagination and authorization |
| [sample data mapping](credit-poc-sample-data-mapping.md) | `NORMALISED_EVENT.sql` analysis, mapping and import |
| [business rule register](credit-poc-business-rule-register.md) | CONFIRMED / UNCONFIRMED / ASSUMPTION / TECHNICAL_VALIDATION |
| [test strategy](credit-poc-test-strategy.md) | Unit, integration and Playwright coverage and results |
| [deployment guide](credit-poc-deployment-guide.md) | Docker Compose, environment, troubleshooting |
| [isolation checklist](credit-poc-isolation-checklist.md) | Evidence that legacy/production is not reachable |
| [implementation report](credit-poc-implementation-report.md) | Final status, limitations and open clarifications |

## Code locations

| Path | Content |
|---|---|
| `apps/api` | Spring Boot 4.2 REST API, domain/application/infrastructure layers, Flyway migrations |
| `apps/web` | Next.js 16.5 App Router UI + same-origin BFF route handlers |
| `scripts/derive-sample-data.py` | Streaming extractor for the provided `NORMALISED_EVENT.sql` sample |
| `docker-compose.yml` | PostgreSQL 17 + API + Web, loopback-only published ports |

## Quick start

```bash
python scripts/derive-sample-data.py \
  --source legacy/sql/NORMALISED_EVENT.sql \
  --out-sql-samples data/sample/normalised_event_identities.csv \
  --out-report data/sample/normalised_event_sample_report.json \
  --max-identities 2000
docker compose up -d --build
# UI:  http://127.0.0.1:3000
# API: http://127.0.0.1:8080/swagger-ui.html
```

Default POC accounts are documented in the deployment guide (mock identity only).
