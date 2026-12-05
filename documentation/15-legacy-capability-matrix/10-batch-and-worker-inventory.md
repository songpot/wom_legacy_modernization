# 10 — Batch, worker and file-flow inventory

## Legacy

| Process | Trigger/model | Evidence | Unknowns |
|---|---|---|---|
| Async event processing | Servlet boot starts `AsynchronousFlow`; worker pool polls `NORMALISED_EVENT` | `ContextManager.java`, `AsynchronousFlow.java`, `WorkerChild.java`, `InsertEvent.java`; [job analysis](../01-discovery/06-jobs-and-file-io.md) | Atomic claim/lock, duplicate prevention, crash recovery and exact reprocess states |
| Async response processing | `AsynchronousResponseFlow` poll/thread | class and ContextManager wiring | Queue/claim semantics, ordering, retry/dead-letter |
| Notification worker | `NotifyFlow` → `NotifyWorkerChild` poll | `NotifyFlow.java`, `NotifyUtil.java` | Delivery guarantees, retries, dedupe, backpressure |
| HLR service lifecycle | `HSS9860.SRV("WOM")` startup and `SHD("WOM")` shutdown | `ContextManager.java`, `HSS9860.java` | connection recovery, command timeout, partial side effects |
| PHP bulk/customer/payment/product loads | HTTP upload/import pages and processing scripts | `load_customer.php`, `load_payment.php`, `load_product.php`, `map_upload*`, `BULK_LOAD*` | file schemas, scheduling, retry/reconciliation and ownership |
| Map/layer upload | PHP modules and shell script | `map_upload*`, `map_upload_layer.sh`, `map_attach_*` | runtime host, privilege, trigger conditions |
| `.tab` export/exchange | static/generated files, some `scg_switch.sh` | 190 `.tab` in current file enumeration; previous docs report 200+ depending file patterns | uploader/delivery method and authoritative inventory |
| Attachment flow | HTTP upload + DB history | `attached_upload.php`, `attachhistory_*`, `ATTACH_HISTORY` | retention, scanning, access control |
| SMS/partner reports | HTTP and report/send PHP modules | `sendsms_process.php`, `report_customer.php`, `process_send_error_event.php` | scheduler and delivery confirmation |
| OS/Oracle scheduled jobs | not established | no scheduler definition in provided SQL/source inventory | Absence in repo does not prove absence in deployed environment |

## Modernized POC

| Process | Implementation/evidence | Test evidence | Compatibility |
|---|---|---|---|
| Order outbox worker | `apps/backend/wom-worker/src/main/java/com/cat/wom/worker/OutboxWorker.java`, `OutboxDispatcher.java`, `WorkerConfiguration.java`; V7 leases/retry | unit/integration tests and order E2E | Local technical flow only; `NEED_CLARIFICATION` for legacy semantics |
| Mock SOAP request | `apps/backend/wom-infrastructure/.../SoapHttpTransport.java`, `SoapResponseParser.java`; `apps/backend/wom-mock-soap/**` | Soap tests + synthetic Playwright order flow | `MOCK_TESTED`; no actual OCS/CBS contract verification |
| Data import | `tools/wom-data-profiler/**` | reconciliation artifacts in backend docs; synthetic/approved local data only | Snapshot import, not live CDC/batch parity |
| Compose lifecycle | root Compose dependencies/health checks | prior build/health verification | POC runtime only |

Modern lease/fencing/retry behavior is new technical design. It must not be described as the legacy job behavior until old worker claim/retry/compensation semantics are observed and approved.
