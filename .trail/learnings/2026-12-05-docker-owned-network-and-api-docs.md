# Docker stack must own its network/volume, and `legacy/document/` is an OCS order-flow spec

## Decided

- `docker-compose.yml` is the single entry point for `db` + `api` + `web`; the
  network (`legacy_modernization_app`) and volume (`pgdata`) are **compose-managed**,
  not external. A fresh machine only needs `cp .env.example .env && docker compose up -d --build`.
- Container names follow the project spec: `legacy_modernization_db`, `_api`, `_web`
  (not the compose-default `-1` suffix). Images: `legacy_modernization-db|-api|-web`,
  and `db` builds from `apps/db/Dockerfile` purely to pin the Postgres version and
  give it that image name.
- Credentials are required, not defaulted: compose uses `${VAR:?}` and
  `application.yml` has no datasource defaults (the loopback POC defaults live only
  in `application-local.yml`). The BFF returns 503 `CONFIGURATION_ERROR` in
  production when `WOM_API_BASE_URL`/`WOM_API_KEY` are missing.
- The renamed volume keeps the same docker name (`legacy_modernization_pgdata`),
  so the 1.58M imported events survive the switch from external to compose-managed.

## Tried and ruled out

- Keeping the external network: compose then refuses to create it and `docker
  compose up` fails on a machine that never ran `docker network create`. Removed the
  old network once (no data) and let compose own it.
- Setting a brand-new `POSTGRES_PASSWORD` in `.env`: the password lives inside the
  existing PGDATA volume, so a new value would lock the stack out of its own data.
  The POC password stays as-is in the (git-ignored) `.env`.
- Rendering the whole PDF's XML samples: they are screenshots, not text. The XLSX
  testbed file is the only complete envelope evidence.

## Watch out

- `legacy/document/` is **not** a UI/REST spec. It documents 26 SOAP endpoints
  (`/cat_wom/services/*`, plus two `cat_rtc_om` PHP SOAP queries) where WOM is an
  order adapter toward OCS/CBS, Provisioning, HLR and SCG. Nothing there touches
  `/api/ui/v1`, so do not "reconcile" the two contracts.
- The XLSX testbed sheet contains real SIT MSISDN/IMSI/OrderId values and an
  `AccessSecurity.Password` secret. Never copy those values into docs, commits or
  tickets; cite structure only.
- The Playwright specs in `apps/web/e2e` still assert mockup fixtures (fake event ids
  such as `1316637500`, "250" rows). They fail against the real SIT data even though
  the UI works — fix the fixtures before reading a red E2E run as an API regression.
- `build/doc-extract/` holds the extracted text/scratch for the analysis and is
  git-ignored on purpose (derived + SIT data).
