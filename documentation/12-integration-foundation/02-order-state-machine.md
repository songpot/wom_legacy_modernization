# 12.2 — Order State Machine

> สถานะทั้งหมดเป็น **TECHNICAL_DESIGN** ไม่ใช่สถานะที่ legacy ยืนยัน
> ทุก transition ที่ต้องอ้างกติกา legacy ที่ยังไม่มีคำตอบ จะไม่ถูกใส่ในตาราง
> (จึงไม่มี auto-compensation, auto-resume หรือ auto-retry)

## 1. สถานะ

| สถานะ | ความหมาย | Terminal |
|---|---|---|
| `RECEIVED` | บันทึก order แล้ว ยังไม่ตรวจอะไร | ✗ |
| `VALIDATING` | กำลังตรวจความครบถ้วนในเครื่อง | ✗ |
| `ACCEPTED` | ผ่านการตรวจ พร้อมส่งงาน | ✗ |
| `IN_PROGRESS` | เริ่มทำงาน (เตรียม/ส่ง step) | ✗ |
| `WAITING_EXTERNAL` | รอคำตอบจากระบบภายนอก | ✗ |
| `PARTIALLY_COMPLETED` | บาง item สำเร็จ บาง item ไม่ และยังสรุปไม่ได้ | ✗ (ต้องมีคนตัดสิน) |
| `COMPLETED` | ทุก item สำเร็จ | ✓ |
| `FAILED` | ไปต่อไม่ได้โดยไม่มีคำสั่งใหม่ | ✓ |
| `CANCELLED` | ยกเลิกก่อนมีผลภายนอก | ✓ |
| `MANUAL_REVIEW` | หยุดอัตโนมัติ รอคนตรวจ | ✗ |

## 2. ตาราง transition

`SYSTEM` = ระบบย้ายเอง, `OP` = operator สั่งผ่าน use case ที่ถูก audit

| จาก | ไป | trigger | เหตุผล |
|---|---|---|---|
| RECEIVED | VALIDATING | SYSTEM | เริ่มตรวจ |
| RECEIVED | CANCELLED | SYSTEM | ยกเลิกก่อนมี side effect ใด ๆ |
| VALIDATING | ACCEPTED | SYSTEM | ตรวจผ่าน |
| VALIDATING | FAILED | SYSTEM | ข้อมูลใช้ไม่ได้ |
| VALIDATING | MANUAL_REVIEW | SYSTEM | ต้องมีคนตัดสิน |
| VALIDATING | CANCELLED | SYSTEM | ยกเลิก |
| ACCEPTED | IN_PROGRESS | SYSTEM | เริ่มส่งงาน |
| ACCEPTED | MANUAL_REVIEW | SYSTEM | หยุดก่อนมี side effect |
| ACCEPTED | CANCELLED | SYSTEM | ยกเลิกก่อนส่ง |
| IN_PROGRESS | WAITING_EXTERNAL | SYSTEM | ส่งแล้วรอคำตอบ |
| IN_PROGRESS | COMPLETED | SYSTEM | ทุก item สำเร็จ |
| IN_PROGRESS | PARTIALLY_COMPLETED | SYSTEM | บาง item ล้มเหลว |
| IN_PROGRESS | FAILED | SYSTEM | ล้มเหลวก่อนมีผล |
| IN_PROGRESS | MANUAL_REVIEW | SYSTEM | ต้องมีคนตัดสิน |
| WAITING_EXTERNAL | IN_PROGRESS | SYSTEM | ได้คำตอบ ทำงานต่อ |
| WAITING_EXTERNAL | COMPLETED | SYSTEM | คำตอบสำเร็จครบ |
| WAITING_EXTERNAL | PARTIALLY_COMPLETED | SYSTEM | บางส่วนสำเร็จ |
| WAITING_EXTERNAL | FAILED | SYSTEM | คำตอบล้มเหลวและไปต่อไม่ได้ |
| WAITING_EXTERNAL | MANUAL_REVIEW | SYSTEM | คำตอบกำกวม |
| PARTIALLY_COMPLETED | MANUAL_REVIEW | SYSTEM | ส่งให้คนตรวจ |
| PARTIALLY_COMPLETED | IN_PROGRESS | **OP** | resume ด้วยคำสั่งคน (CLR-14) |
| PARTIALLY_COMPLETED | WAITING_EXTERNAL | **OP** | resume แล้วรอต่อ |
| MANUAL_REVIEW | IN_PROGRESS | SYSTEM/OP | คนสั่งให้ทำต่อ |
| MANUAL_REVIEW | CANCELLED | OP | คนสั่งยกเลิก |
| MANUAL_REVIEW | FAILED | SYSTEM/OP | สรุปว่าล้มเหลว |

## 3. Transition ที่ **ไม่อนุญาต** โดยเจตนา

| transition | เหตุผล |
|---|---|
| `PARTIALLY_COMPLETED → COMPLETED` | ต้องมีกติกา partial success/compensation (CLR-14) |
| `PARTIALLY_COMPLETED → CANCELLED` | การยกเลิกหลังมีผลบางส่วน = compensation ซึ่งยังไม่มีกติกา |
| `FAILED → *` (ทุกทิศ) | retry ของ order ที่ถูก reject ต้องมีกติกา retry (CLR-10/CLR-15) — ต้องสร้าง order ใหม่แทน |
| `COMPLETED/CANCELLED → *` | terminal |
| `RECEIVED → COMPLETED` | ข้ามขั้นตอนทั้งหมด |

## 4. Retry eligibility

- `OrderStateMachine.isRetryEligible(status)` คืน `true` เฉพาะ `IN_PROGRESS`, `WAITING_EXTERNAL`
- **ตัวนโยบาย retry ไม่ได้อยู่ใน state machine** — จำนวนครั้ง/backoff/เวลารอ อยู่ใน outbox
  (`attempts`, `nextAttemptAt`) และยังไม่มีค่าเริ่มต้นที่อนุมัติ (CLR-10)
- เอกสารระบุ "retry 3 times" (p6) แต่ไม่ระบุ interval/เงื่อนไข/สิ่งที่ทำเมื่อครบ → ยังไม่ implement
  automatic retry; `markFailed` ทำได้เฉพาะเก็บ attempt และตั้งเวลารอที่ผู้เรียกกำหนด

## 5. Partial success

- item ที่สำเร็จแล้ว **ไม่ถูกย้อนกลับ** และ order ไม่ถูกปิดเป็น `FAILED` เอง
- operator ต้องเลือก resume (`PARTIALLY_COMPLETED → IN_PROGRESS`) หรือส่งตรวจ (`MANUAL_REVIEW`)
- `StartOrderItemId` (เอกสาร p11) ยังไม่ถูกใช้ เพราะไม่ชัดว่าใช้ resume อัตโนมัติหรือ manual (CLR-14)

## 6. Duplicate submission

- ซ้ำที่ระดับคำขอ: `idempotencyKey` ซ้ำ → คืน order เดิม (`duplicate=true`) ไม่สร้าง item/outbox เพิ่ม
- ซ้ำที่ระดับ transport (ส่ง SOAP ซ้ำเพราะ timeout): **ยังไม่ตัดสิน** ว่าปลายทาง dedupe ด้วยอะไร
  (CLR-12/CLR-15) → adapter ต้องไม่ retry เองจนกว่าจะได้คำตอบ
- outbox delivery เป็น at-least-once: consumer/handler ต้องทน duplicate ได้

## 7. Manual intervention

- `MANUAL_REVIEW` เป็นสถานะที่ automation หยุดทั้งหมด
- ทุกการเปลี่ยนสถานะด้วย `OPERATOR` ต้องเขียน history พร้อม `actor` และ `reasonCode`
- ไม่มี endpoint/UI สำหรับสั่งการใน sprint นี้ — `OrderLifecycleService` พร้อมให้ controller ในอนาคตเรียก

## 8. Recovery after application restart

| สถานะตอนตาย | สิ่งที่ทำได้หลัง restart | สิ่งที่ **ไม่** ทำ |
|---|---|---|
| RECEIVED/VALIDATING | ตรวจซ้ำได้ (idempotent, ไม่มี side effect) | ไม่ข้ามไป ACCEPTED เอง |
| ACCEPTED/IN_PROGRESS | อ่าน outbox ที่ `PENDING`/`IN_PROGRESS` มาทำต่อได้ | ไม่เดาว่างานถูกส่งไปแล้วหรือยัง |
| WAITING_EXTERNAL | ต้อง query ปลายทางก่อน (ยังไม่มี query contract) หรือรอ callback | ไม่ resend อัตโนมัติ |
| PARTIALLY_COMPLETED | แสดงให้ operator ตัดสิน | ไม่ resume/compensate เอง |

> outbox row ที่ค้าง `IN_PROGRESS` หลัง process ตายจะไม่ถูก claim ซ้ำ เพราะ query claim
> เลือกเฉพาะ `PENDING` — ต้องมี job/คำสั่งที่อนุมัติมาก่อนจะปลดล็อก (ยังไม่ implement โดยเจตนา)

## 9. Tests

`OrderStateMachineTest` (7 tests) ครอบ: happy path, partial ไม่จบเอง, operator resume,
terminal ปิดทุกทิศ, retry ไม่ทำงานกับ FAILED, illegal transition, และ `Order.withStatus` ปฏิเสธ transition ที่ผิด
