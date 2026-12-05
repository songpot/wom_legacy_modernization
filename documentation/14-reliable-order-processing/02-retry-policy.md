# Retry policy

Technical settings are configurable in the worker: initial delay, maximum delay, exponential multiplier, jitter, maximum attempts, poll interval, batch size, concurrency, and lease duration. Defaults in the worker configuration are POC values, not external-system SLAs or approved business policy.

Transient connect/read timeouts, transport failures, and HTTP 408/429/5xx are retried with bounded backoff. A read timeout is an unknown outcome: the remote may have accepted the request. The mock consumer deduplicates by a stable per-order-step idempotency key. No real downstream idempotency contract is verified.

Business rejection, SOAP Fault, malformed or unexpected response, unverified contract, and permanent configuration failures are not automatically retried. They are marked failed or moved to manual review according to the outcome. An operator retry endpoint is not implemented.

After the attempt limit, the outbox row moves to `REVIEW`. Operators must investigate before any manual replay; the current POC does not provide a replay command.
