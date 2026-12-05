# Production Readiness Gates

> Last reviewed: 2026-12-05.

Production readiness is `NOT_VERIFIED`. Each gate requires owner-role approval and retained evidence.

- Business: UAT acceptance, continuity and exception ownership.
- Compatibility: approved legacy API/consumer matrix; identical-input behavior checks.
- Database: Oracle non-production compatibility, migration/reconciliation, HA, backup restore and approved changes.
- Security: threat review, OIDC/session, least privilege, secret rotation, vulnerability and penetration results.
- Platform: network/TLS, capacity, health checks, graceful shutdown, rollout and rollback.
- Reliability: failure injection, worker idempotency, backlog recovery and alert ownership.
- Operations: support model, runbooks, audit retention, DR objectives and rehearsal.
- Release: signed checklist, artifact provenance, rollback trigger and go/no-go authority.

Docker Compose, local builds, Mock SOAP and completed documents do not establish production readiness.
