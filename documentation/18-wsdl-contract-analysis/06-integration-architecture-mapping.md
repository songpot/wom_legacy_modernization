# 06 — Integration architecture mapping

Mapping is a candidate boundary based on WSDL service/namespace names and the current modular-monolith + API/Worker + Integration Adapter + outbox architecture. It does not prove call direction or business workflow. All 301 operations remain ``NEED_CLARIFICATION`` before real adapter work.

| WSDL service family | Operations | Candidate integration module | Candidate adapter | Candidate capability | Processing fit (hypothesis) | Status |
|---|---:|---|---|---|---|---|
| ``bcservices`` namespace / CBS base | 201 operation instances: 176 in broad portType + 25 operation-specific WSDLs | ``infrastructure.integration`` | CBS SOAP adapter behind ``SoapOperationClient`` | Account, subscriber, offering, group and business service operations (validate operation-by-operation) | Mutations: worker/outbox candidate; queries: synchronous candidate | ``NEED_CLARIFICATION`` |
| ``arservices`` namespace | 5 operation-specific services | ``infrastructure.integration`` | CBS AR SOAP adapter | Recharge, balance and adjustment candidates | Mutations: worker/outbox candidate | ``NEED_CLARIFICATION`` |
| ``uvcservices`` namespace | 1 service | ``infrastructure.integration`` | Voucher SOAP adapter | Voucher lock modification candidate | Worker candidate | ``NEED_CLARIFICATION`` |
| ``woservices`` namespace | 1 service / ``WorkOrder`` | Order application + ``infrastructure.integration`` | Work-order SOAP adapter candidate | Legacy work order; mapping to modern order submission not established | Worker/outbox candidate | ``NEED_CLARIFICATION`` |
| ``HSS9860`` service | 85 operations | ``infrastructure.integration`` | HLR/HSS adapter; protocol must be validated against implementation evidence | HLR command/query candidates | Worker for state changes; synchronous for queries is only a hypothesis | ``NEED_CLARIFICATION`` |
| ``OrderItemService`` | 3 operations | ``infrastructure.integration`` | Order-item SOAP adapter candidate | Order-item service | Synchronous candidate; workflow unknown | ``NEED_CLARIFICATION`` |
| ``SDPBasicServices`` | 4 operations | ``infrastructure.integration`` | SDP/iSAg SOAP adapter | Product subscription and synchronization candidates | Mixed sync/async; owner to determine | ``NEED_CLARIFICATION`` |
| ``CallBackWebService`` | 1 operation | Order application inbound callback boundary | SOAP callback controller/adapter candidate | Order-status callback | Callback-driven asynchronous transition candidate | ``NEED_CLARIFICATION`` |

## Architecture constraints

- Current implementation has a generic SOAP adapter boundary and a synthetic Mock SOAP server. The real client remains refusing/disabled by default.
- Keep deployment boundary: API handles request/auth; Worker handles outbox processing; shared Domain/Application modules do not depend on SOAP libraries.
- Outbox, retries, callback deduplication, compensation, and order state mapping require approved semantics before using these candidate fits.
- No WSDL addresses are used to configure the modern system; no SOAP calls were made.
- Architecture references: [Integration Foundation](../12-integration-foundation/README.md), [integration dependency map](../15-legacy-capability-matrix/09-integration-dependency-map.md).
