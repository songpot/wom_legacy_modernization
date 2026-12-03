# Credit POC — Implementation Report

| | |
|---|---|
| **Final status** | **`CREDIT_POC_IMPLEMENTATION_COMPLETE`** (POC only, with documented limitations) |
| Date | 2026-12-03 |
| Branch | `feature/credit-poc-implementation` |
| Stack | Spring Boot 4.2.0 / Java 21 · PostgreSQL 17.12 · Next.js 16.5.0 / React 19.3.1 / Ant Design 6.7.2 |
| Verdict | Working vertical slice, executed and verified locally. **Not production-ready; Oracle compatibility not tested.** |

## 1. What was delivered

| Area | Delivered |
|---|---|
| Backend | Credit CRUD (search, pagination, sorting, detail, create, update, soft deactivate), audit trail, mock auth, RBAC, OpenAPI |
| Frontend | Login, shell, list/search/filter/sort/paging, detail, create, edit, audit history, profile, BFF proxy |
| Database | Flyway baseline with `credit_record`, `credit_audit` (append-only trigger), `poc_user`, `poc_session` |
| Data | Repeatable importer for the provided sample identities; labelled synthetic fallback |
| Security | BCrypt passwords, hashed opaque session tokens, HttpOnly cookie, same-origin BFF, role enforcement server-side |
| Ops | Dockerfiles, Compose (loopback-only), health checks, dev override, CI workflow |
| Tests | 13 backend tests (unit + Testcontainers integration), Playwright workflow, lint/typecheck/build |
| Docs | This folder (10 documents) + ADR-021 + 6 new CLR entries |

## 2. Executed verification (evidence)

```text
# Backend
cd apps/api && mvn -B test
Tests run: 13, Failures: 0, Errors: 0, Skipped: 0

# Frontend
cd apps/web && npm run lint      → exit 0
npx tsc --noEmit                → exit 0
npm run build                   → exit 0

# Stack (host port 8080 was already in use, so POC ports were remapped)
API_PORT=18080 WEB_PORT=13000 docker compose up -d --build
db   Up (healthy)
api  Up (healthy)   127.0.0.1:18080->8080
web  Up (healthy)   127.0.0.1:13000->3000
api log: "Imported 2000 identities observed in the provided sample (credit fields left NULL)"

# End-to-end (Playwright 1.65.2, Chromium)
E2E_BASE_URL=http://127.0.0.1:13000 npx playwright test
1 passed (3.5s)
```

The E2E run covers login → search → detail → create → list → edit → audit (before/after, actor) →
deactivate → logout → viewer read-only → server-side 403 for a viewer write.

## 3. Sample data outcome

Source `legacy/sql/NORMALISED_EVENT.sql` was parsed by `scripts/derive-sample-data.py`:

- 254,714 rows parsed, 142,468 with a party identity, 2,000 distinct identities exported (cap),
  28 identities had a name.
- The table contains **no credit amount, credit type or credit validity columns**. Imported rows
  therefore keep `credit_limit_type`, `auto/fix/temp_limit` and `effective_*` as `NULL`; they are not
  invented.
- Rows are labelled `data_origin=OBSERVED_SAMPLE`; fallback rows would be `SYNTHETIC`.

This is a real dependency, recorded as **CLR-064**, not a defect of the POC.

## 4. Notable issues found and fixed during verification

| Issue | Fix |
|---|---|
| Flyway migrations did not run on Spring Boot 4 | added `org.springframework.boot:spring-boot-flyway` |
| `CHAR(64)` token column conflicted with Hibernate validation | changed to `VARCHAR(64)` |
| Login rejected in Docker: BFF compared `request.url` host (`localhost:3000`) with the browser origin | compare `X-Forwarded-Host`/`Host` instead |
| E2E could not click the first table row | Ant Design renders a measure row; select `tr.ant-table-row` |
| E2E audit assertion failed | expanded audit details render in a sibling `ant-table-expanded-row` |
| React lint error (setState synchronously in effect) | fetch inside effect with async state updates; explicit `refresh()` for reloads |

## 5. Limitations (explicit)

1. **Oracle compatibility is not proven** — no Oracle sandbox; all `OC-*` cases remain `NOT_TESTED`.
2. **Business rules are permissive by design** — amount sign, period order, type vocabulary,
   at-least-one-limit, priority and delete policy are not enforced (CLR-002/003/038/065).
3. **No hard delete** and **no reactivation** (CLR-066).
4. **No idempotency key** on create; update uses optimistic `version`/`If-Match`.
5. **Mock authentication only** — not a production IdP; session store is PostgreSQL.
6. **Audit storage** is PostgreSQL JSON text; the production audit storage decision (ADR-006) is open.
7. **Sample credit fields are absent** (CLR-064); seeded credit values are NULL.
8. **Docker images were built and run locally**, but not published to any registry and not scanned.
9. **CI workflow was authored but not executed on GitHub** — local commands it mirrors were executed.
10. Docs are written in English while older blueprint docs are Thai; content mapping is 1:1.

## 6. Compliance against the prompt

| Requirement | Status |
|---|---|
| POC only, mock login, no Oracle/legacy | ✅ isolation checklist |
| VIEWER/OPERATOR | ✅ tests + E2E |
| Credit CRUD + soft deactivate | ✅ |
| Search/pagination/sorting/detail | ✅ |
| Audit before/after, real actor, immutable | ✅ tests + trigger |
| Strict rule classification, no invented enforcement | ✅ business rule register |
| Preserve unknown values, no invented defaults | ✅ tests + UI `—` |
| Use user-provided sample | ✅ derived from `NORMALISED_EVENT.sql`, gaps documented |
| Next.js + TS + Ant Design | ✅ |
| Modular monolith, DTOs, centralized errors | ✅ |
| Docker Compose | ✅ |
| CI | ✅ authored (not run remotely) |
| Docs | ✅ |
| Tests unit/integration/E2E | ✅ executed |
| OpenAPI | ✅ `/v3/api-docs`, `/swagger-ui.html` |
| No push | ✅ commit only, on request |

## 7. Recommended next steps

1. Answer CLR-064 and provide an authoritative credit dataset.
2. Approve or reject V-1/V-3 and decide credit type mapping (CLR-003/065).
3. Run the Oracle compatibility spike (ADR-003/004) before any migration claim.
4. Decide audit retention/PII policy (CLR-068) and production audit storage (ADR-006).
5. Add idempotency and contract tests before exposing the API beyond the POC.
