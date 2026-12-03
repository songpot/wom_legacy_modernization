# Credit POC — Deployment and Developer Guide

## 1. Prerequisites

- Docker Desktop / Docker Engine with Compose v2
- Python 3.10+ (only for the sample extractor)
- Optional for local development without containers: JDK 21 + Maven 3.9, Node.js 22

## 2. One-command startup

```bash
cp .env.example .env          # change POC passwords if the environment is shared
python scripts/derive-sample-data.py \
  --source legacy/sql/NORMALISED_EVENT.sql \
  --out-sql-samples data/sample/normalised_event_identities.csv \
  --out-report data/sample/normalised_event_sample_report.json \
  --max-identities 2000
docker compose up -d --build
```

| Service | URL |
|---|---|
| Web UI | http://127.0.0.1:3000 |
| API | http://127.0.0.1:8080 |
| Swagger UI | http://127.0.0.1:8080/swagger-ui.html |
| Health | http://127.0.0.1:8080/actuator/health |

Default POC accounts (mock identity, change via `.env`):

| Username | Password | Role |
|---|---|---|
| `operator` | `Operator#2026` | OPERATOR |
| `viewer` | `Viewer#2026` | VIEWER |

The database is **not** published to the host in the base Compose file.

## 3. Port conflicts

Host ports are configurable: `API_PORT`, `WEB_PORT`.

```bash
API_PORT=18080 WEB_PORT=13000 docker compose up -d --build
```

Then use `http://127.0.0.1:13000` and `E2E_BASE_URL=http://127.0.0.1:13000 npm run test:e2e`.

## 4. Database access for development

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d db
# PostgreSQL on 127.0.0.1:5433, database wom_poc, user wom
```

Migrations run automatically at API startup (Flyway, `db/migration/poc`, `ddl-auto=validate`).
There is no manual migration step in Docker. To reset the POC database:

```bash
docker compose down -v
```

## 5. Environment variables

| Variable | Default | Purpose |
|---|---|---|
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `wom_poc` / `wom` / `wom_poc_password` | POC database |
| `POC_SEED_ENABLED` | `true` | runs user + credit seeding at startup |
| `POC_OPERATOR_PASSWORD` / `POC_VIEWER_PASSWORD` | see above | mock accounts (BCrypt-hashed at seed) |
| `POC_SAMPLE_CSV` | `/sample/normalised_event_identities.csv` | derived sample path inside the API container |
| `POC_SAMPLE_MAX_RECORDS` | `2000` | import cap |
| `POC_SYNTHETIC_FALLBACK_RECORDS` | `200` | labelled fallback when no sample exists |
| `SESSION_TTL_MINUTES` | `60` | mock session lifetime |
| `API_BASE_URL` (web) | `http://127.0.0.1:8080` | BFF → API base URL |

No secret belongs in the repository. `.env` is git-ignored; `.env.example` contains POC-only defaults.

## 6. Local development (without rebuilding containers)

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d db
cd apps/api && mvn spring-boot:run        # uses DB_URL default 127.0.0.1:5433
cd apps/web && npm ci && npm run dev      # http://127.0.0.1:3000
```

## 7. Health checks and verification

```bash
docker compose ps
curl -fsS http://127.0.0.1:8080/actuator/health
curl -fsS http://127.0.0.1:3000/login | head
```

Both images define container health checks (`wget` against `/actuator/health` and `/login`).

## 8. Troubleshooting

| Symptom | Cause / action |
|---|---|
| `ports are not available ... 8080` | another service owns the port; set `API_PORT` / `WEB_PORT` |
| API restarts with "Schema validation: missing table" | Flyway did not run; confirm `spring-boot-flyway` dependency and `db/migration/poc` |
| API restarts with "wrong column type" | schema edited without a new migration; reset with `down -v` in POC |
| UI shows "POC API is not reachable" | API container unhealthy; `docker compose logs api` |
| Login fails after changing `.env` passwords | users are seeded once; reset with `docker compose down -v` |
| Empty credit list | seeding disabled or table already seeded; check API logs for `Seed` messages |
| Sample rows absent | `data/sample/...csv` missing; the seeder falls back to `SYNTHETIC` rows, visible as origin tags |
| 401 immediately after login | session cookie blocked; confirm same host (`127.0.0.1`, not `localhost` mixed with `127.0.0.1`) |

## 9. Security notes

- POC mock authentication only; not a production IdP.
- Passwords are BCrypt-hashed; session tokens are stored as SHA-256 hashes.
- API token is held in an HttpOnly cookie by the BFF and forwarded server-side.
- Database port is closed in the base Compose file; all published ports bind to `127.0.0.1`.
- No Oracle driver, legacy credential or external integration is present.
