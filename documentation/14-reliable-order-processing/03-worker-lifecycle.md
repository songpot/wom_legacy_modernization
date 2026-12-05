# Worker lifecycle

The dedicated `worker` service runs the `wom-worker` Maven module in the same Compose project as `db`, `api`, `web`, and `mock-soap`. The API owns Flyway migrations; the worker waits for the API and database health checks before starting. Its health endpoint is published only on host loopback at port 18083 by default.

Worker processing is disabled in the standalone application profile by default. The root Compose POC explicitly enables it and configures the local mock target.

Polling is scheduled with a fixed delay. Each cycle claims at most `min(batch-size, concurrency)` rows so claimed work does not wait in a local queue while its lease expires. A bounded thread pool limits memory and parallel SOAP calls. Per-event failures do not abort the rest of the batch.

Shutdown stops new scheduled work, drains the executor for the configured grace period, then interrupts remaining tasks. If a task does not finish, the lease expires and normal recovery reclaims it. Compose grants a 30-second stop grace period; worker shutdown defaults to 20 seconds.

CPU and memory limits are set per Compose service: worker 1 CPU / 768 MiB; Mock SOAP 0.5 CPU / 256 MiB. Worker health checks report scheduling freshness and selected technical settings. A running process is not proof that external integration is ready.
