# 12 — Integration Foundation (Order flow)

> **สถานะ: FOUNDATION_IMPLEMENTED / CONTRACT_NOT_VERIFIED**
> โครงสร้าง order + outbox + SOAP boundary ถูก implement และทดสอบบน PostgreSQL POC
> แต่ **ยังไม่มีการเรียก OCS/CBS/Provisioning/HLR/SCG จริงแม้แต่ครั้งเดียว**
> และไม่มี business rule ของ legacy ที่ยังไม่ยืนยันถูก implement

> หมายเหตุ: เอกสารนี้เป็น baseline ของ Sprint 2; worker lease/retry และ mock pipeline เพิ่มเติม
> อยู่ใน [`../14-reliable-order-processing/`](../14-reliable-order-processing/README.md)
> โดย Maven/Compose และ synthetic Chromium order E2E ผ่านบน isolated test volume; ไม่มี legacy target ถูกเรียก

## 1. ขอบเขตของ sprint นี้

| งาน | สถานะ | หลักฐาน |
|---|---|---|
| Order domain model (order, item, step, status, correlation id, idempotency key) | implement | `wom-domain/.../order/` |
| State machine + transition guard | implement | `OrderStateMachine`, `OrderStateMachineTest` (7 tests) |
| PostgreSQL schema + Flyway `V6` | implement | `db/migration/poc/V6__integration_foundation.sql` |
| Order submission use case (local only) | implement | `OrderSubmissionService` + test (5 tests) |
| Transactional outbox (append/claim/ack/nack) | implement | `OutboxAdapter` + `OrderFoundationIntegrationTest` |
| Order status history (append-only) | implement | `integration.order_status_history` |
| SOAP envelope writer / response & fault parser | implement | `infrastructure/integration/soap` + `SoapMessageTest` (9 tests) |
| Mock SOAP server round-trip | implement (test only) | `MockSoapServerTest` (3 tests) |
| Real SOAP client ไป OCS/CBS | **ไม่มี** — refusing client เท่านั้น | `RefusingSoapOperationClient` |
| Provisioning / HLR / SCG client | **ไม่มี** | design ใน `04-soap-adapter-architecture.md` |
| Worker retry/backoff | **ไม่มี** — outbox claim พร้อม แต่ยังไม่ผูก job | `OutboxRepository` + CLR-10 |
| API endpoint สำหรับ order | **ไม่มี** — ยังไม่มี UI/contract ที่ยืนยัน | CLR-25 |

## 2. เอกสารในชุดนี้

| ไฟล์ | เนื้อหา |
|---|---|
| [01-order-domain-design.md](01-order-domain-design.md) | entity, ความสัมพันธ์, invariant, transaction boundary, ownership |
| [02-order-state-machine.md](02-order-state-machine.md) | transition table, retry, partial success, restart recovery |
| [03-order-database-design.md](03-order-database-design.md) | schema, key, constraint, concurrency, outbox, retention |
| [04-soap-adapter-architecture.md](04-soap-adapter-architecture.md) | layer แยก SOAP, namespace, auth, timeout, error mapping, logging |
| [05-soap-fixture-strategy.md](05-soap-fixture-strategy.md) | fixture สังเคราะห์ + mock server + สิ่งที่ยังยืนยันไม่ได้ |
| [06-integration-clarifications.md](06-integration-clarifications.md) | `INT-CLR-*` ที่ต้องปิดก่อนต่อระบบจริง |

## 3. หลักการที่ยึด

1. **ไม่เดา business rule** — ทุกจุดที่ต้องใช้กติกา legacy ที่ไม่มีในเอกสาร (retry, compensation, partial resume, `OrderItemId`) จะหยุดที่ `NEED_CLARIFICATION`
2. **Domain ไม่รู้จัก SOAP/XML/JPA** — บังคับด้วย `ArchitectureTest` (rule `soapIsolationIsEnforced`)
3. **HTTP 200 ไม่เท่ากับสำเร็จ** — parser ต้องเห็น result code `0` ก่อนจึงจะคืน `SUCCESS`
4. **Outbox commit พร้อม business change** — `OrderSubmissionService.submit` เขียน order + item + step + outbox ใน transaction เดียว
5. **Idempotency ที่ระดับฐานข้อมูล** — `UNIQUE (idempotency_key)` ไม่ใช่แค่การตรวจใน service
6. **ไม่มีการเชื่อมระบบจริง** — `app.integration.soap.enabled=false` เป็นค่าเริ่มต้น และ bean ที่มีคือ refusing client

## 4. หลักฐานการตรวจ (2026-12-05)

| ตรวจ | ผล |
|---|---|
| `mvn -B clean package` (Docker, test DB) | BUILD SUCCESS — **71 tests / 0 failure** (domain 7, application 21, infrastructure 12, api 31) |
| Flyway `V6` บน `wom_poc_test` | apply สำเร็จผ่าน test context (`ddl-auto: validate` ผ่าน) |
| Order + outbox integration test | 6 tests ผ่าน (atomic write, idempotency, transition guard, history, claim, failed delivery) |
| SOAP serialization/fault/XXE | 12 tests ผ่าน |
| Mock SOAP server | 3 tests ผ่าน (success, fault, transport error) |
| Docker stack | build + start + health + BFF flow (ดู `10-wom-backend/08-implementation-status.md` §3.1) |

> ยังไม่ตรวจ: Oracle, WSDL/XSD จริง, SIT/UAT ของ OCS/CBS, SLA/timeout จริง,
> error code จริงของปลายทาง → **ห้ามอ้าง ORACLE_COMPATIBLE / PRODUCTION_READY**

## 5. ลำดับถัดไปที่แนะนำ

1. ปิด `INT-CLR-01…08` (สัญญา/auth/timeout/error) กับเจ้าของระบบ
2. นำ WSDL/XSD ที่อนุมัติแล้วมา generate contract แล้วแทนที่ writer/parser แบบ generic
3. เพิ่ม worker ที่อ่าน outbox (ใช้ `claimDue`) หลังได้กติกา retry (CLR-10)
4. เพิ่ม API/UI เมื่อมี screen spec ของ order (CLR-25) — ก่อนหน้านั้นไม่ควรเปิด endpoint
