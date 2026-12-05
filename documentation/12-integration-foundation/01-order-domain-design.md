# 12.1 — Order Domain Design

> ทุก field ถูกจัดชั้นเป็น **DOCUMENTED** (มีในเอกสาร `legacy/document/`),
> **DERIVED_FROM_DOCUMENT** (อนุมานจากโครงสร้างที่เอกสารแสดง แต่ไม่มีชื่อ field),
> **TECHNICAL_DESIGN** (เราออกแบบเองเพื่อความถูกต้องของระบบใหม่) หรือ
> **NEED_CLARIFICATION** (ต้องรอเจ้าของระบบ)
>
> Domain model นี้ **ไม่ใช่** การอ้างว่าเป็น schema ของ legacy — เป็น aggregate ของระบบใหม่
> ที่จะ map เข้ากับ contract จริงเมื่อได้รับ WSDL/XSD

## 1. Entity และ field

### 1.1 Order (`com.cat.wom.domain.order.Order`)

| Field | ความหมาย | ชั้น | หมายเหตุ |
|---|---|---|---|
| `orderId` | PK ของระบบใหม่ | TECHNICAL_DESIGN | ไม่ใช่ `OrderId` ของ legacy |
| `correlationId` | รหัสตาม request ข้ามระบบ | DERIVED_FROM_DOCUMENT | เอกสารมี `MessageSeq`/envelope แต่ไม่ระบุ correlation (CLR-12) |
| `idempotencyKey` | กันส่งซ้ำ | TECHNICAL_DESIGN | ยังไม่ยืนยันว่า legacy ใช้ `MessageSeq` เป็น key (CLR-12) |
| `sourceSystem` | ระบบต้นทาง (เช่น OM) | DERIVED_FROM_DOCUMENT | เอกสารระบุผู้เรียกเป็น OM (p5) |
| `businessCode` | header ของ envelope | DOCUMENTED (มีใน XLSX) / NEED_CLARIFICATION (ค่าที่อนุญาต) | API-DOC-CLR-22 |
| `callType` | `S` (sync) / `A` (async) | DOCUMENTED (`OrderCallType`, p11) | async callback ไม่มีในเอกสาร (CLR-11) |
| `status` | สถานะของระบบใหม่ | TECHNICAL_DESIGN | ดู `02-order-state-machine.md` |
| `version` | optimistic lock | TECHNICAL_DESIGN | |
| `submittedAt`, `updatedAt` | เวลา UTC | TECHNICAL_DESIGN | |
| `items` | รายการงาน | DERIVED_FROM_DOCUMENT | `OrderItem` มีในเอกสาร (p11) |

**ไม่ใส่ใน domain:** `BEID`, `TPLID`, credit limit, owner, balance — เป็นค่าที่เอกสารขัดแย้งหรือไม่มีกติกา
(`API-DOC-CLR-07`, `API-DOC-CLR-18`, `API-DOC-CLR-19`) และต้องมาจาก adapter/config ที่อนุมัติแล้วเท่านั้น

### 1.2 OrderItem

| Field | ชั้น | หมายเหตุ |
|---|---|---|
| `orderItemId` | TECHNICAL_DESIGN | |
| `orderId` | TECHNICAL_DESIGN | FK |
| `itemType` | DERIVED_FROM_DOCUMENT | เอกสารมี `OrderItemType` แต่ค่าคงที่ไม่สม่ำเสมอ (CLR-13) |
| `legacyItemId` | DOCUMENTED (`OrderItemId`) | **optional** เพราะเลขขัดกันระหว่าง API (CLR-13) |
| `sequence` | TECHNICAL_DESIGN | ลำดับที่ผู้เรียกส่งมา |
| `status` | TECHNICAL_DESIGN | `PENDING/IN_PROGRESS/WAITING_EXTERNAL/SUCCEEDED/FAILED/SKIPPED/MANUAL_REVIEW` |
| `externalReference` | DERIVED_FROM_DOCUMENT | id ที่ปลายทางคืน (ชื่อ field ยังไม่ยืนยัน) |
| `steps` | TECHNICAL_DESIGN | ลำดับการเรียกต่อระบบ |

### 1.3 OrderStep

| Field | ชั้น | หมายเหตุ |
|---|---|---|
| `orderStepId` | TECHNICAL_DESIGN | |
| `orderItemId` | TECHNICAL_DESIGN | FK |
| `sequence` | TECHNICAL_DESIGN | ลำดับภายใน item |
| `targetSystem` | DERIVED_FROM_DOCUMENT | `OCS / PROVISIONING / HLR / SCG` (p5) |
| `operation` | DOCUMENTED | ชื่อ operation เช่น `SubActivation` (แต่การสะกดไม่คงที่ — CLR-06) |
| `status` | TECHNICAL_DESIGN | |
| `attemptCount` | TECHNICAL_DESIGN | retry policy ยังไม่ยืนยัน (CLR-10) |
| `lastErrorCode` | TECHNICAL_DESIGN | map จาก fault/business error (CLR-20) |

### 1.4 IntegrationAttempt

บันทึก **metadata ของการพยายามเรียก** ไม่เก็บ payload: `attemptNo`, `startedAt`, `finishedAt`,
`outcome` (`SUCCEEDED/SOAP_FAULT/BUSINESS_ERROR/TRANSPORT_ERROR/CONTRACT_NOT_VERIFIED`),
`errorCode`, `correlationId` — ทั้งหมด TECHNICAL_DESIGN

### 1.5 ExternalReference

`referenceType` + `referenceValue` ที่ปลายทางคืน (TECHNICAL_DESIGN / DERIVED_FROM_DOCUMENT)
ชื่อ type ต้องมาจาก adapter ที่อนุมัติ ไม่ hardcode ใน domain

### 1.6 OrderStatusHistory

`fromStatus`, `toStatus`, `trigger` (`SYSTEM|OPERATOR`), `reasonCode`, `actor`, `correlationId`, `occurredAt`
— TECHNICAL_DESIGN, **append-only** (ไม่มี update/delete)

### 1.7 OutboxEvent

`aggregateType`, `aggregateId`, `eventType`, `payload`, `status`, `attempts`, `occurredAt`,
`nextAttemptAt`, `publishedAt`, `lastErrorCode` — TECHNICAL_DESIGN

## 2. ความสัมพันธ์

```
Order 1 ── * OrderItem 1 ── * OrderStep 1 ── * IntegrationAttempt
  │                │
  │                └── (optional) ExternalReference   [per order]
  ├── * OrderStatusHistory
  └── 1 OutboxEvent (ORDER_RECEIVED)  → event ต่อ 1 aggregate+type
```

- FK ทุกตัวเป็น `ON DELETE RESTRICT`: ไม่มี cascade delete ของหลักฐาน
- ไม่มี bidirectional JPA relationship: adapter โหลด item/step แยกตาม `orderId` เพื่อคุม query

## 3. Invariants (บังคับใน domain + DB)

| # | Invariant | ที่บังคับ |
|---|---|---|
| I-01 | order ต้องมี `correlationId`, `idempotencyKey`, `sourceSystem`, `callType ∈ {S,A}` | `Order` compact constructor |
| I-02 | `idempotencyKey` ไม่ซ้ำทั้งระบบ | `UNIQUE (idempotency_key)` |
| I-03 | order มีอย่างน้อย 1 item และ item มีอย่างน้อย 1 step | `OrderSubmissionService` (ValidationException) |
| I-04 | เปลี่ยนสถานะได้เฉพาะเส้นที่ state machine อนุญาต | `OrderStateMachine.requireTransition` |
| I-05 | ทุกการเปลี่ยนสถานะมี history row ใน transaction เดียวกัน | `OrderLifecycleService` |
| I-06 | `sequence` ของ item/step ไม่ซ้ำภายในพ่อ | `UNIQUE (order_id, sequence)`, `UNIQUE (order_item_id, sequence)` |
| I-07 | outbox intent ต่อ (aggregate, event type) มีได้ 1 แถว | `UNIQUE (aggregate_type, aggregate_id, event_type)` |
| I-08 | attempt number ไม่ซ้ำต่อ step | `UNIQUE (order_step_id, attempt_no)` |

## 4. Transaction boundaries

| Use case | ขอบเขต transaction | เหตุผล |
|---|---|---|
| `OrderSubmissionService.submit` | order + items + steps + outbox append | ถ้า outbox fail ทั้ง order ต้อง rollback (ไม่รับ order ที่ไม่มีงานค้าง) |
| `OrderLifecycleService.transition` | order update + history append | สถานะกับหลักฐานต้องไม่มีทางไม่ตรงกัน |
| `OutboxAdapter.claimDue` | lock + mark `IN_PROGRESS` | `FOR UPDATE SKIP LOCKED` กันสอง worker ได้แถวเดียวกัน |
| `OutboxAdapter.markPublished/markFailed` | แถวเดียว | ไม่ผูกกับ business transaction ของ order |
| API call ภายนอก (อนาคต) | **นอก** transaction | ห้ามถือ DB transaction ขณะรอ network |

## 5. Failure handling

| กรณี | พฤติกรรม |
|---|---|
| validation ล้มเหลว | `ValidationException` → 400, ไม่เขียนอะไร |
| idempotency key ซ้ำ | คืน order เดิม + `duplicate=true`, ไม่เขียน outbox เพิ่ม |
| optimistic lock ชน | `ConflictException` (409) ให้ผู้เรียกโหลดใหม่ |
| SOAP fault / business error | บันทึก `IntegrationAttempt` + คง order ไว้ในสถานะที่ต้องมีคนตัดสิน; **ไม่** retry อัตโนมัติจนได้กติกา (CLR-10) |
| transport error | เหมือนกัน แต่ `outcome=TRANSPORT_ERROR`; outbox ของงานนั้นจะถูก mark failed ตามนโยบายที่อนุมัติ |
| process ตายกลางทาง | order ที่ `IN_PROGRESS`/`WAITING_EXTERNAL` ถูกตรวจซ้ำได้จาก outbox ที่ยัง `PENDING/IN_PROGRESS`; **ไม่มี** auto-compensation |

## 6. Ownership of state changes

- `OrderStatus` เปลี่ยนได้เฉพาะผ่าน `OrderLifecycleService` (application layer)
- `ItemStatus`/`StepStatus` ยังไม่มีผู้เปลี่ยนใน sprint นี้ — จะเป็น adapter/worker หลังได้ contract
- Domain ไม่มี setter; ทุกการเปลี่ยนสร้าง record ใหม่ (immutable) และ DB เป็นผู้ให้ version
- API controller (ถ้ามีในอนาคต) ต้องเรียก use case เท่านั้น ไม่แตะ repository

## 7. สิ่งที่ยังไม่ตัดสิน (NEED_CLARIFICATION)

| ID | ประเด็น |
|---|---|
| INT-CLR-01 | ความหมายของ `OrderItemId` และความสัมพันธ์กับ `itemType` (ต่อจาก API-DOC-CLR-13) |
| INT-CLR-02 | partial success: item ที่สำเร็จแล้วจะถูกข้ามหรือ rollback (API-DOC-CLR-14) |
| INT-CLR-03 | `Revision`/resubmit semantics และการ dedupe ที่ปลายทาง (API-DOC-CLR-15) |
| INT-CLR-04 | ลำดับ OCS กับ HLR/Provisioning ที่ถูกต้องต่อ operation (API-DOC-CLR-16) |
| INT-CLR-05 | สถานะของ legacy ที่ต้อง map เข้ากับสถานะใหม่ (ยังไม่มีเอกสาร) |
| INT-CLR-06 | ใครเป็นเจ้าของการเปลี่ยนสถานะเมื่อได้ async callback (API-DOC-CLR-11) |
