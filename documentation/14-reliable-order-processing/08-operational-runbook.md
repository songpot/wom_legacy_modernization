# Operational runbook

## Start and inspect

Copy `.env.example` to `.env`, set local-only `WOM_DB_PASSWORD` and `WOM_DEV_API_KEY`, then run `docker compose up -d --build` and `docker compose ps`. Do not run `docker compose down -v` against the shared POC volume.

Check `docker compose logs --tail=100 api worker mock-soap`; logs must contain no SOAP bodies. Check `http://127.0.0.1:18083/actuator/health` and `/actuator/metrics` for worker status. API order visibility uses `/api/ui/v1/orders` with the local dev API key.

## Failure handling

- `PENDING` growth: inspect worker health, database health, and mock health; check scenario configuration and worker concurrency.
- Expired leases: the worker recovers them automatically. Do not update rows manually.
- `REVIEW` or `FAILED`: inspect order detail, attempt outcome/error code, and outbox summary. The POC has no operator replay API; do not reset rows with SQL.
- `READ_TIMEOUT`: treat as unknown remote outcome. In the mock pipeline, retry uses the same per-step key. A real target requires verified idempotency semantics before retry is enabled.
- Worker unhealthy: inspect logs, fix the configuration or dependency, then restart with `docker compose restart worker`. Lease recovery handles abandoned claims.

## Clean isolated verification

Use a separate Compose project name and a separately named disposable test volume/database. Never remove or replace the default `legacy_modernization_pgdata` volume. Record the project name and confirm its volume before any cleanup.
