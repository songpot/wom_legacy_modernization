# Order observability

Metrics include order received/completed/failed counters, waiting/failed-current order gauges, delivery result counts by bounded outcome kind, total delivery duration, SOAP call duration/outcome, claimed count, stale-ack count, lease recovery count, retry scheduled count, max-attempt count, pending/review gauges, and expired-lease gauge. These labels do not contain order IDs, correlation IDs, subscriber identifiers, or secrets.

Worker logs include outbox event ID and order ID with technical outcome and elapsed time. Application correlation context is carried into SOAP requests; no payload is logged. Order search/detail APIs expose correlation ID, state history, integration attempt classification, and an outbox summary without raw SOAP XML.

The worker exposes health, info, and metrics on its management port. Health becomes down when no polling cycle has completed within the configured freshness window. This indicates worker liveness only; it does not prove legacy readiness or business correctness.

CI workflow artifacts should retain Maven Surefire reports and Playwright traces/reports on failure. Do not include `.env`, database dumps, or imported SIT values in artifacts.
