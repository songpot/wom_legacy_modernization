# Integration Deliverables

| ไฟล์ | เนื้อหา |
|---|---|
| [`integration-configuration-management.md`](integration-configuration-management.md) | ออกแบบ UI/versioning/approval/secret-ref/rollback (ADR-008) |
| [`message-broker-evaluation.md`](message-broker-evaluation.md) | เกณฑ์ + แผน benchmark (ADR-005 ยัง OPEN) |
| [`legacy-coexistence.md`](legacy-coexistence.md) | coexistence ในมุม integration (endpoint ownership, routing) |

## Integration landscape (จาก `01-discovery/05`)

| ID | ระบบ | Protocol | Owner ใหม่ |
|---|---|---|---|
| INT-01 | HLR/HSS/UDM | Telnet | `integration` adapter (saga) |
| INT-02..05 | Huawei CBS (AR/BC/UVC/WO) | SOAP | `integration` adapter |
| INT-06 | SDP/iSAg | SOAP | `integration` adapter |
| INT-07 | SCG | SOAP + file | adapter + job |
| INT-08 | OCS | SOAP | adapter |
| INT-09 | CRM/iSAg notify + callback | SOAP/HTTP | adapter + inbound endpoint |
| INT-10 | SMS gateway | HTTP | adapter |
| INT-12..16 | PCF/IMS/SimOTA/MSISDN/LINE | SOAP/HTTP | adapter (ตามลำดับ cutover) |

> **หลักการ:** ทุก integration อยู่หลัง port ใน `application` — domain ไม่รู้จัก SOAP/Telnet

## ข้อกำหนดร่วม (บังคับ)

1. Timeout ทุก call (connect + read) — ไม่มี infinite wait
2. Retry เฉพาะ idempotent operation + exponential backoff + jitter
3. Circuit breaker ต่อ endpoint
4. Bulkhead (pool แยกต่อระบบปลายทาง)
5. ทุก call → integration log (ADR-006 L2) + trace
6. Credential จาก secret reference เท่านั้น (ADR-008)
7. Contract test ต่อระบบ + recorded fixtures (ไม่ยิง production)

## Phase 3 additions (2026-12-02)

| ไฟล์ | เนื้อหา |
|---|---|
| [`integration-reliability-matrix.md`](integration-reliability-matrix.md) | 14 integration + retry policy ต่อ operation class |
| [`event-processing-state-machine.md`](event-processing-state-machine.md) | 11 states, lease/reaper, dead letter, replay |

| [`integration-recovery-runbook.md`](integration-recovery-runbook.md) | runbook RB-01…RB-08 (manual recovery, reconciliation, escalation) |

> owner ต่อ integration ยังเป็น **UNKNOWN** — recovery runbook ทำได้แต่ยังไม่มีผู้รับผิดชอบยืนยัน
