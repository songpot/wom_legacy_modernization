# Credit POC — Isolation Checklist

> Goal: prove the POC cannot read, write or depend on Production Oracle / legacy systems.
> Each item lists the check and the observed result on 2026-12-03.

## 1. Code and dependency isolation

| # | Check | Command | Observed |
|---|---|---|---|
| I-01 | No Oracle JDBC driver | `grep -ril "ojdbc\|oracle.jdbc" apps/` | no matches |
| I-02 | No legacy datasource | inspect `application.yml`, Compose env | only `jdbc:postgresql://db:5432/wom_poc` |
| I-03 | No legacy host/port | `grep -rniE "atlan\|1521" apps/` | no matches |
| I-04 | No legacy write path | review credit module | no SQL/JPA access to `CUSTOMER`, `SUB_CREDIT_LIMIT`, `CREDIT_HISTORY` |
| I-05 | No external integration client | inspect `pom.xml`, `package.json` | only Postgres, Flyway, springdoc, web stack |
| I-06 | `legacy/` excluded from images | inspect `.dockerignore` / Dockerfiles | build context is `apps/api`, `apps/web`; `legacy/` never copied |

## 2. Runtime isolation

| # | Check | Command | Observed |
|---|---|---|---|
| I-07 | Database is not reachable from host | `docker compose ps` | `db` shows `5432/tcp` with no binding |
| I-08 | Ports bound to loopback only | `docker compose ps` | `127.0.0.1:18080->8080`, `127.0.0.1:13000->3000` |
| I-09 | Separate bridge network | `docker network inspect legacy_modernization_poc` | only the three POC containers |
| I-10 | Ephemeral POC data | `docker compose down -v` | volume `pgdata` is POC-only; no shared mount |
| I-11 | Sample mounted read-only | `docker-compose.yml` | `./data/sample:/sample:ro` |

## 3. Credentials and data handling

| # | Check | Observed |
|---|---|---|
| I-12 | No production credential in repo | `.env` git-ignored; `.env.example` contains POC-only values |
| I-13 | No legacy credential | no Oracle user/password appears in any file |
| I-14 | Sample dump not committed | `legacy/` and `data/sample/` are git-ignored (`git check-ignore` confirms) |
| I-15 | No real integration secrets | no API keys, no SMTP, no message broker |
| I-16 | Audit actor cannot be spoofed | actor comes from the session, not the payload (tested) |

## 4. Behavioural isolation

| # | Check | Observed |
|---|---|---|
| I-17 | No production migration is generated | single Flyway path `db/migration/poc`; no `db/migration` Oracle scripts |
| I-18 | No Oracle-specific SQL emitted | Hibernate `PostgreSQLDialect`; no `ROWNUM`, `NVL`, hints |
| I-19 | No background jobs / schedulers | none registered |
| I-20 | No outbound calls besides the POC API | web calls `API_BASE_URL` only; API calls only its database |

## 5. What this does NOT prove

- That the POC code will run unchanged against Oracle (no Oracle sandbox was available).
- That Docker network isolation equals production network controls.
- That the sample data may be used beyond this local POC (ownership/privacy decision pending).

Oracle compatibility remains `NOT_TESTED` and is not claimed anywhere in this POC.
