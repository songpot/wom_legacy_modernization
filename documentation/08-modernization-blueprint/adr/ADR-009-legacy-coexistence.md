# ADR-009 (REVISED) — Legacy Coexistence, Write Ownership & Capability Ownership

| | |
|---|---|
| **Status** | APPROVED (หลักการ) — **ownership ของ `CUSTOMER` ยังไม่ตัดสิน (OPEN)** |
| **Date** | 2026-12-01 (revised) |
| **Supersedes** | ADR-009 ฉบับเดิม (ซึ่งอนุมาน ownership ระดับตารางจาก business capability) |
| **Related** | ADR-004, ADR-015 · `database/table-to-module-ownership-matrix.md`, `integration/legacy-coexistence.md` |

---

## 1. Decision — แยก 4 มิติ (ห้ามรวมเป็น "เจ้าของตาราง" เดียว)

| มิติ | ความหมาย | ตัวอย่าง |
|---|---|---|
| **Capability ownership** | module ใดรับผิดชอบ *พฤติกรรมธุรกิจ* | `credit` เป็นเจ้าของ law การคำนวณวงเงิน |
| **Table write ownership** | module/ระบบใดมีสิทธิ์ `INSERT/UPDATE/DELETE` ตารางนั้น | **ต้องมีเจ้าของเดียว ณ เวลาใดเวลาหนึ่ง** |
| **Read permission** | module ใดอ่านได้ (ไม่จำกัดจำนวน) | `event` อ่าน `CUSTOMER` ได้ |
| **Transaction boundary** | ขอบเขตที่ commit/rollback ร่วมกัน | ต่อ use case ใน module ที่เป็น write owner |

> ❌ **ห้ามสรุปว่า** "module ที่เป็นเจ้าของ capability เป็นเจ้าของทุกตารางที่อ่าน"
> ✅ capability หนึ่งอาจอ่านหลายตาราง; ตารางหนึ่งอาจถูกอ่านโดยหลาย module แต่ **เขียนได้เจ้าของเดียว**

## 2. กฎที่บังคับ

| # | กฎ |
|---|---|
| W-1 | ทุกตารางที่ระบบใหม่แตะ ต้องมี `write_owner` ระบุชัด (LEGACY / module / SHARED-APPROVED) |
| W-2 | **ห้าม dual write ที่ไม่ควบคุม** — ถ้าจำเป็นต้องมีช่วงเปลี่ยน ต้องมี owner เดียว + compensating job + audit |
| W-3 | Ownership เปลี่ยนได้เฉพาะผ่าน cutover checklist + approval (`migration/cutover-and-reconciliation.md`) |
| W-4 | Read ที่ไม่ declarative (เขียนนอก repository) = violation → CI fail |
| W-5 | ตารางที่ยังไม่ตัดสิน ownership → **ห้ามเขียน** (read-only) จนกว่าจะมี CLR ปิด |

## 3. `CUSTOMER` — ความกำกวมที่ต้องเปิดเผย (ไม่ซ่อน)

| ข้อเท็จจริง | หลักฐาน |
|---|---|
| `CUSTOMER` มีคอลัมน์ที่เป็น credit fields (auto/fix/temp limit) | `06-database/01-table-inventory.md`, dump |
| `CUSTOMER` ถูกใช้โดยหน้าจอ customer (M-09) และ credit (M-08) | `02-reverse-engineering/01-module-specification.md` |
| ไม่มี FK/constraint แยกความเป็นเจ้าของ | dump ไม่มี FK |
| legacy PHP เขียนผ่าน `execData.php` แบบ generic (ไม่รู้ module) | SEC-001 |

**สถานะ: OPEN (CLR-032)** — ทางเลือกที่ต้องให้ธุรกิจตัดสิน:

| Option | คำอธิบาย | ผลกระทบ |
|---|---|---|
| A | `credit` เป็น write owner ของ credit columns ผ่าน **ตารางใหม่** (`CREDIT_LIMIT`) และ `CUSTOMER` ยังเป็นของ legacy | ต้องสร้างตารางใหม่ (approval) + sync/read |
| B | `credit` เป็น write owner ของ `CUSTOMER` (ทั้งตาราง) | `customer` module ต้องเป็น read-only → ขัดกับแผน CRUD ลูกค้า |
| C | `customer` เป็น write owner ของ `CUSTOMER`; `credit` ส่งคำสั่งผ่าน application service ของ `customer` | boundary สะอาด แต่ต้อง coordinate transaction |
| D | `CUSTOMER` แยก ownership ตามคอลัมน์ (column-level grant) | Oracle ทำได้ด้วย column-level privilege แต่ซับซ้อน/เสี่ยง |

> **จนกว่าจะปิด CLR-032: Credit POC เขียนได้เฉพาะตาราง POC ของตัวเอง (`POC_CREDIT_*`) — ห้ามออกแบบ production write ลง `CUSTOMER`**

## 4. Cutover model (ไม่เปลี่ยนจากฉบับเดิม)

Shadow read → dark launch → canary write → cutover (flag + lock legacy) → soak → ปิด legacy path
รายละเอียด: `migration/cutover-and-reconciliation.md`

## 5. Idempotency & duplicate prevention

| ระดับ | กลไก |
|---|---|
| API | `Idempotency-Key` + ตาราง `IDEMPOTENCY_KEY` (ใหม่, POC) |
| Worker | claim ด้วย `SELECT … FOR UPDATE SKIP LOCKED` (fallback `NOWAIT`) |
| External event | unique key `(EVENT_TYPE, EXTERNAL_RECORD, PARTY)` |
| SOAP inbound | dedup ตาม `OrderItem`/transaction id ที่ legacy ใช้ (ต้องยืนยันจาก source — CLR-035) |

## 6. Consequences

- Credit POC **ไม่พิสูจน์** production write path จนกว่า CLR-032 ปิด
- ต้องมี ownership matrix ที่ระบุ column-level notes สำหรับตารางที่แชร์
- ห้ามใช้ `execData.php` pattern ในระบบใหม่ (ไม่มี generic SQL endpoint — ADR-015 §4)
