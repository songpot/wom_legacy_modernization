# Failure and recovery matrix

| Outcome | Remote acceptance | Order / attempt handling | Outbox handling |
|---|---|---|---|
| Synthetic success (`ReturnCode=0`) | accepted | step succeeds; order completes when all steps succeed | published |
| Business rejection | rejected by mock | step/order fail; no automatic retry | terminal failed |
| SOAP Fault | unknown contract result | recorded; manual review | terminal review |
| Connect timeout | mock marker says not accepted | technical attempt recorded | bounded retry |
| Read timeout / response lost | unknown; mock may have accepted | technical attempt recorded, stable key reused | bounded retry |
| HTTP 408/429/5xx | unknown | technical failure | bounded retry |
| HTTP 4xx | configuration/contract issue | manual review | terminal review |
| Malformed/unexpected XML | unverified | manual review; never success | terminal review |
| Duplicate delivery after completion | already completed | remote call suppressed | published as duplicate handled |
| Worker crash after claim | unknown | lease expires; no manual DB repair | reclaim and retry |
| Crash after remote success, before local acknowledgement | unknown/possibly accepted | possible redelivery | reclaim; mock idempotency key suppresses duplicate |
| Stale worker acknowledges after reclaim | newer worker owns row | stale update rejected by claim token | newer claim remains authoritative |
| Attempt limit reached | unresolved | operator investigation required | `REVIEW` |

Only local synthetic tests can validate these rows. No real SOAP response code, sequence, or downstream duplicate behavior is verified.
