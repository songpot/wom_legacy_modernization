# Mock SOAP server

The `wom-mock-soap` service is a synthetic-only responder inside the Compose network. It is not part of the business domain, has no real credentials, is not published to the host, and logs only operation/scenario metadata. Request and response bodies are not logged or stored.

Scenarios: `success`, `fault`, `business-error`, `http-500`, `http-503`, `connect-timeout`, `read-timeout`, `malformed`, `unexpected`, `duplicate`, and `response-lost`.

All response structures and response codes are invented technical fixtures. The `connect-timeout` scenario uses a mock-only marker to represent a connection failure; it does not simulate TCP connection establishment. `read-timeout` and `response-lost` delay the response beyond the worker's read timeout after the mock has accepted the idempotency key. A subsequent request with the same key receives a synthetic duplicate success. The mock's idempotency cache is in memory and resets if the mock service restarts; it is not a durable consumer implementation.

`WOM_SOAP_MOCK_SCENARIO` selects a scenario for the worker. Leave empty for the mock's configured default. The production-shaped SOAP mode remains OFF by default; `REAL` is refused by the POC configuration.
