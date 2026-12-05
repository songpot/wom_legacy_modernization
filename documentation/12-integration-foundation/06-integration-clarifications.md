# 12.6 — Integration Clarifications

> ทุกข้อ **OPEN** — ยังไม่มีคำตอบจากเจ้าของระบบ
> ข้อที่อ้าง `API-DOC-CLR-*` คือข้อเดิมจาก `11-api-documentation-analysis/need-clarification.md`

## A. Contract

| ID | ประเด็น | ต่อจาก | ผลถ้าไม่มีคำตอบ |
|---|---|---|---|
| INT-CLR-01 | WSDL/XSD ฉบับที่ใช้จริง + namespace/prefix ที่ปลายทางต้องการ | API-DOC-CLR-03 | writer/parser เป็น generic approximation; ห้ามเปิด `enabled=true` |
| INT-CLR-02 | `OrderItemId`/`OrderItemType` ที่ถูกต้องต่อ operation | API-DOC-CLR-13 | item ถูก reject หรือทำงานผิดรายการ |
| INT-CLR-03 | response field ที่ครบถ้วนของแต่ละ operation | API-DOC-CLR-05 | parse ได้แค่ result code; อ้างผลลัพธ์เชิงธุรกิจไม่ได้ |
| INT-CLR-04 | `OrderCallType=A` callback/ผลลัพธ์ทางกลับ | API-DOC-CLR-11 | async path ใช้งานไม่ได้ |
| INT-CLR-05 | `Revision`/resubmit semantics + การ dedupe ปลายทาง | API-DOC-CLR-15 | เสี่ยงทำรายการซ้ำ (การเงิน/สถานะ) |
| INT-CLR-06 | `MessageSeq` unique หรือไม่ และใช้เป็น idempotency key ได้หรือไม่ | API-DOC-CLR-12 | ต้องใช้ key ฝั่งเราเท่านั้น; ซ้ำที่ปลายทางยังกันไม่ได้ |

## B. Security & transport

| ID | ประเด็น | ต่อจาก | ผลถ้าไม่มีคำตอบ |
|---|---|---|---|
| INT-CLR-07 | auth ของ WOM endpoint (WS-Security/mTLS/IP allowlist/ผู้เรียก) | API-DOC-CLR-08 | เปิด endpoint/transport ไม่ได้ |
| INT-CLR-08 | timeout/SLA ต่อ OCS/Provisioning/HLR/SCG | API-DOC-CLR-09 | ค่าที่ใช้เป็นเพียง default ของเรา (3s/10s) |
| INT-CLR-09 | retry policy: จำนวน, interval, เงื่อนไข, สิ่งที่ทำเมื่อครบ | API-DOC-CLR-10 | ไม่มี auto-retry; outbox ค้างจนมีคนสั่ง |
| INT-CLR-10 | ต้องเก็บ raw SOAP response เป็นหลักฐานหรือไม่ และเก็บที่ใด/นานเท่าใด | — (ใหม่) | เก็บเฉพาะ metadata ใน `integration_attempts` |

## C. Business semantics

| ID | ประเด็น | ต่อจาก | ผลถ้าไม่มีคำตอบ |
|---|---|---|---|
| INT-CLR-11 | partial success: item ที่สำเร็จแล้วข้ามหรือ rollback | API-DOC-CLR-14 | `PARTIALLY_COMPLETED` ต้องรอ operator เท่านั้น |
| INT-CLR-12 | ลำดับ OCS กับ HLR/Provisioning ที่ถูกต้องต่อ operation | API-DOC-CLR-16 | `order_steps.sequence` เป็นลำดับที่ผู้เรียกส่งมา ไม่ใช่กติกา legacy |
| INT-CLR-13 | operation ใดต้องผ่าน WOM (channel 3) | API-DOC-CLR-17 | ขอบเขต WOM อาจกว้าง/แคบเกิน |
| INT-CLR-14 | ตาราง `SCG Product Mapping` (TPLID/bandwidth profile) | API-DOC-CLR-18 | provisioning/SCG step ทำไม่ได้ |
| INT-CLR-15 | สูตร credit limit ของ postpaid/hybrid | API-DOC-CLR-19 | ห้ามส่ง credit limit เข้าระบบการเงิน |
| INT-CLR-16 | `OwnershipInfo.BEID` ที่ถูกต้อง (20101 vs 101) | API-DOC-CLR-07 | ส่ง order เข้า BE ผิด |
| INT-CLR-17 | `BusinessCode` ที่อนุญาต | API-DOC-CLR-22 | header อาจไม่ครบ |

## D. Architecture / ownership

| ID | ประเด็น | ต่อจาก | ผลถ้าไม่มีคำตอบ |
|---|---|---|---|
| INT-CLR-18 | ใครเป็นเจ้าของ `QueryValidity`/`QueryMultiSim` (PHP บน `cat_rtc_om`) ในสถาปัตยกรรมใหม่ | API-DOC-CLR-21 | วาง service boundary ผิด |
| INT-CLR-19 | ต้องมี UI/API ของ order ในระบบใหม่หรือไม่ (screen spec) | API-DOC-CLR-25 | ไม่ควรเปิด endpoint/หน้าจอเดา |
| INT-CLR-20 | retention ของ order/attempts/outbox และผู้อนุมัติ | — (ใหม่) | ยังไม่ implement การลบข้อมูลใด ๆ |

## สรุป

- OPEN: **20 ข้อ** (INT-CLR-01…20)
- blocker ต่อการเปิด `app.integration.soap.enabled=true`: **01, 02, 07, 08, 09**
- blocker ต่อการ implement worker retry: **09**
- blocker ต่อการส่ง order จริงเข้า OCS: **01–06, 11–17**
