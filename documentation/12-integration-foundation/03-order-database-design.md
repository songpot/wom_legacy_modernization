# 12.3 — Order Database Design (PostgreSQL POC)

> Migration: `apps/backend/wom-infrastructure/src/main/resources/db/migration/poc/V6__integration_foundation.sql`
> schema ใหม่ `integration` — **ไม่ใช่** schema ของ Oracle legacy และไม่มีการแก้ object เดิม
>
> POC เท่านั้น: ชื่อ/ชนิดคอลัมน์ออกแบบให้พอร์ตไป Oracle ได้ (ไม่ใช้ JSONB, ไม่ใช้ enum ของ PG,
> ไม่ใช้ identity แบบ vendor-specific ในโดเมน) แต่ยังไม่ได้ทดสอบบน Oracle

## 1. ตาราง

| ตาราง | หน้าที่ | PK | Unique / FK |
|---|---|---|---|
| `integration.orders` | aggregate root | `order_id` (identity) | `uq_orders_idempotency_key`, `ck_orders_status`, `ck_orders_call_type` |
| `integration.order_items` | งานย่อยของ order | `order_item_id` | `uq_order_items_sequence (order_id, sequence)`, FK → orders |
| `integration.order_steps` | ขั้นการเรียกต่อระบบ | `order_step_id` | `uq_order_steps_sequence (order_item_id, sequence)`, FK → items |
| `integration.integration_attempts` | ทุกครั้งที่พยายามเรียก | `attempt_id` | `uq_attempt_number (order_step_id, attempt_no)`, FK → steps |
| `integration.external_references` | id ที่ปลายทางคืน | `external_reference_id` | `uq_external_reference (order_id, reference_type)` |
| `integration.order_status_history` | ประวัติสถานะ (append-only) | `history_id` | FK → orders, `ck_order_history_trigger` |
| `integration.outbox_events` | งานที่ต้องส่ง (transactional outbox) | `event_id` | `uq_outbox_intent (aggregate_type, aggregate_id, event_type)`, `ck_outbox_status` |

Index: `ix_orders_status(status, updated_at)`, `ix_orders_correlation`, `ix_order_history_order`,
`ix_outbox_due(status, next_attempt_at)`

## 2. Key และ constraint ที่ตั้งใจ

- **Idempotency**: `UNIQUE (idempotency_key)` — service ตรวจก่อน แต่ DB เป็นผู้กันชนะการแข่ง
  (สอง request พร้อมกันจะเหลือแถวเดียว; request ที่แพ้ได้ `ConflictException`/อ่านแถวเดิม)
- **Sequence**: ห้าม item/step ลำดับซ้ำในพ่อเดียวกัน — ลำดับเป็นข้อมูล business-adjacent ที่ต้องคงที่
- **Outbox intent ซ้ำไม่ได้**: 1 order มี `ORDER_RECEIVED` ได้แถวเดียว ป้องกันการสร้างงานซ้ำเมื่อ service ถูกเรียกซ้ำ
- **FK `ON DELETE RESTRICT`**: ไม่มีการลบหลักฐานแบบ cascade
- **CHECK บน status**: ค่าที่ไม่รู้จักถูกปฏิเสธที่ DB ไม่ใช่เก็บไว้เงียบ ๆ

## 3. Concurrency control

| กลไก | ใช้ที่ | พฤติกรรม |
|---|---|---|
| `@Version` (optimistic lock) | `integration.orders.version` | อัปเดตสถานะชนกัน → `OptimisticLockingFailureException` → `ConflictException` (409) |
| `FOR UPDATE SKIP LOCKED` | outbox claim | worker สองตัวไม่ได้รับ event เดียวกัน |
| unique constraint | idempotency, sequence, outbox intent | กันข้อมูลซ้ำเชิงโครงสร้าง |

ไม่ใช้ pessimistic lock กับ order: คำขอเปลี่ยนสถานะไม่ควรถือ lock ข้ามการเรียกภายนอก

## 4. เวลา (UTC)

- คอลัมน์เวลาเป็น `TIMESTAMP(3) WITH TIME ZONE` และ domain ใช้ `Instant`
- Hibernate ตั้ง `hibernate.jdbc.time_zone: UTC` ไว้แล้ว (`application.yml`)
- เวลาที่แสดงผลเป็น Bangkok ทำที่ web layer (`apps/web/src/lib/datetime.ts`) ไม่ใช่ที่ storage

## 5. Audit และ retention

- `order_status_history` เป็น audit ของสถานะ — **ไม่มีการแก้/ลบ** ในโค้ด
- `integration_attempts` เก็บ metadata เท่านั้น: ไม่มี payload/MSISDN/credential
- `audit.audit_entry` (เดิม) ยังใช้กับ action ของผู้ใช้; สองชุดไม่ทับกัน
- Retention ที่เสนอ (ยังไม่ implement, ต้องอนุมัติ): order + history ≥ 90 วัน, attempts ≥ 30 วัน,
  outbox ที่ `PUBLISHED` ≥ 30 วัน — ลบได้เฉพาะ job ที่อนุมัติและต้องไม่ลบ outbox ที่ยัง `PENDING/IN_PROGRESS/FAILED`
- ไม่มีตารางใดเก็บ password, API key หรือ token

## 6. Transactional outbox

| ข้อกำหนด | วิธีที่ทำ |
|---|---|
| เขียน business change + งานส่ง พร้อมกัน | `OrderSubmissionService.submit` เป็น `@Transactional` เดียว เรียก `orders.save` แล้ว `outbox.append` |
| ไม่ publish ก่อน commit | ไม่มี publisher ใน transaction; การส่งเกิดหลัง commit ผ่าน `claimDue` |
| duplicate delivery | at-least-once; `eventId` ให้ผู้รับ dedupe; intent ต่อ aggregate/type มีแถวเดียว |
| retry แยกจาก business status | `attempts`/`nextAttemptAt`/`status` ของ outbox ไม่ผูกกับ `orders.status` |
| ไม่ทิ้ง event ที่ fail เงียบ ๆ | `markFailed` เพิ่ม attempts และเก็บ `last_error_code`; ครบ `maxAttempts` → `FAILED` (ไม่ลบ) |

**ยังไม่ทำ:** worker ที่เรียก `claimDue` เป็นรอบ ๆ — รอ `INT-CLR-04` (retry policy) และต้องมี
คำสั่งให้ปลดล็อกแถวที่ค้าง `IN_PROGRESS` เมื่อ process ตาย

## 7. Deterministic tests

- test ใช้ฐานข้อมูล `wom_poc_test` ที่ Flyway สร้างจากว่าง (พิสูจน์ว่า V1–V6 apply ได้)
- `OrderFoundationIntegrationTest` สร้าง idempotency key เฉพาะ (`it-idem-*`) และรันใน transaction ที่ rollback
- ไม่มี test ใดเรียกเครือข่ายภายนอก

## 8. สิ่งที่ยังไม่ตัดสิน

| ID | ประเด็น |
|---|---|
| INT-CLR-07 | retention จริงและผู้อนุมัติการลบ |
| INT-CLR-08 | ต้องเก็บ raw SOAP response เป็นหลักฐานหรือไม่ (และที่ไหน) — ยังห้ามเก็บจนอนุมัติ |
| INT-CLR-09 | จำนวน/ชนิดของ external reference ที่ต้องเก็บต่อ operation |
| INT-CLR-10 | ต้องมี outbox cleanup/compaction หรือไม่ |
