# End-to-end order flow

1. `POST /api/ui/v1/orders` validates and submits a synthetic POC order.
2. Order, items, steps, status history, and outbox intent commit atomically.
3. A worker claims the due outbox row with a lease and fencing token.
4. The application service loads the order and dispatches configured steps through the SOAP port.
5. The worker's mock transport calls only `mock-soap`; SOAP/XML remains outside the domain.
6. A verified synthetic `ReturnCode=0` marks the step successful. HTTP 200 alone is insufficient.
7. Integration attempts record classification and error code only; the order state machine controls status transitions.
8. The worker publishes, reschedules, or moves the event to review, verifying current claim ownership.

The stable mock idempotency key is derived from order ID and step ID and sent only as an HTTP header to the local mock. No undocumented field is added to the SOAP body. This demonstrates a consumer idempotency boundary for tests but does not establish that any legacy target accepts or honors the key.

This flow is a technical POC, not an approved WOM provisioning sequence. Unsupported transitions and unverified response shapes remain blocked or require review.
