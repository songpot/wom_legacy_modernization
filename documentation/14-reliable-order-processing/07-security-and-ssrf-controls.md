# Security and SSRF controls

- Real SOAP mode is refused. The worker's Compose configuration explicitly targets the local `mock-soap` hostname on the private Compose network.
- Mock mode requires an explicitly enabled configuration and a loopback or `mock-soap` base host. The destination host must also pass the endpoint allowlist guard.
- HTTP redirects are disabled; URLs with user-info, unsupported schemes, malformed paths, or a host outside the allowlist are refused.
- Connection/read timeouts are configured. Responses are streamed with a maximum byte limit before XML parsing.
- XML parsing disables DTD/external entity resolution; malformed and oversized responses are rejected.
- No SOAP bodies, secrets, or subscriber identifiers are logged or persisted. Attempts store outcome/error metadata only.
- The Mock SOAP service is not host-published. Health endpoints and metrics are local POC operational interfaces, not production authentication.

Before a future real integration, require approved WSDL/XSD, destination ownership, authentication, network egress policy, TLS/mTLS requirements, response limits, and a security review. Host allowlisting alone is not an approval to call a real system.
