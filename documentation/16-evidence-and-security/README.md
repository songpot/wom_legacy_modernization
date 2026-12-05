# Sprint 16 — Evidence and Security

Evidence closure and security hardening for the WOM POC. This package records role-based owners without inventing individual names, requests missing artifacts, classifies the existing SIT workbook without copying its contents, and reports security posture from static source review.

## Scope and safety

- Current branch/starting commit: `feature/wom-backend-implementation` / `b4888523308810ec3340c820fc23608773953f85`.
- Legacy source is read-only. No production Oracle, CBS, OCS, HLR or SCG connection or exploit attempt was made.
- The workbook `legacy/document/TESTCASE_MML_CREATESUB_20260611_TB_WOM.xlsx` is preserved. No row values, credentials, subscriber identifiers, request/response payloads or MML values are copied into this package.
- Modern POC security changes in this sprint are limited to OIDC issuer property wiring, removal of built-in Dev API Key defaults, local-only profile exclusion for `prod`/`production`, and disabling Playwright screenshots/traces.
- No production approval or legacy compatibility is claimed. Owner decisions and artifacts still outstanding are explicit below.

## Findings at a glance

1. Legacy critical risks remain in the archived application: dynamic SQL bridge, missing endpoint authorization, Axis administration/authentication, and upload validation. The legacy application was not changed.
2. The modern API had a confirmed OIDC issuer configuration mismatch: `WOM_OIDC_ISSUER_URI` was stored under `app.security` while the resource-server config read Spring's `spring.security...issuer-uri`. The property now binds at the expected Spring location and OIDC test uses the environment variable path.
3. The API and BFF had the same publicly known local key fallback. Both fallbacks are removed; the API fails to start with an empty local key. Dev API filter is excluded when either `prod` or `production` is active.
4. Backend profile/menu checks exist for Event, Base Info and Security services. Order visibility/submission routes require authentication at the HTTP filter but do not apply a menu permission or user/object scope; this remains a security-owner decision before exposure.
5. BFF login is still a mock and has no authenticated browser session. Local Compose is loopback-only; production user authentication, session, CSRF, audience and CORS policy remain blockers.

## Documents

1. [Functional owner matrix](01-functional-owner-matrix.md)
2. [Evidence request register](02-evidence-request-register.md)
3. [SIT data classification](03-sit-data-classification.md)
4. [Modern security review](04-modern-security-review.md)
5. [API authorization matrix](05-api-authorization-matrix.md)
6. [SOAP contract readiness](06-soap-contract-readiness.md)
7. [Oracle readiness](07-oracle-readiness.md)
8. [Legacy security finding register](08-legacy-security-findings.md)

