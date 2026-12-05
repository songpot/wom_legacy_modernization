# Order foundation + E2E stabilization (2026-12-05)

## Decided

- Order/outbox/SOAP foundation ถูก implement บน PostgreSQL POC (`integration` schema, Flyway V6)
  โดย **ไม่** เปิด outbound SOAP: `app.integration.soap.enabled=false` และ bean ที่ลงทะเบียนคือ
  `RefusingSoapOperationClient` คืน `CONTRACT_NOT_VERIFIED` — ไม่มีทางยิง OCS/CBS โดยไม่ตั้งใจ
- Domain ไม่รู้จัก XML โดยเจตนา: `SoapCallRequest` เป็น application record และ writer/parser
  อยู่ใน infrastructure; บังคับด้วย ArchUnit rule `soapIsolationIsEnforced`
- Idempotency บังคับที่ DB (`UNIQUE (idempotency_key)`) ไม่ใช่แค่ service check
- E2E ทุกค่าคาดหวังมาจาก BFF API (`e2e/support/api.ts`) ไม่มี event id/row count/label hardcode
- ไม่เขียนทับข้อมูลร่วมใน E2E: user password ไม่ถูกเปลี่ยน, ฟอร์ม CRUD เปิดแล้ว Cancel;
  CRUD ฝั่งเขียนตรวจที่ backend integration test แทน

## Tried and ruled out

- `Path.as(String.class)` / `CriteriaBuilder.cast(...)` สำหรับ LIKE บน bigint
  → PG ยังได้ `bigint ~~ text` และ `cast` ไม่มีใน Hibernate รุ่นนี้
  ใช้ `to_char(column, 'FM999999999999999999')` (มีทั้ง PG และ Oracle) แทน
- นับ `tr.ant-table-expanded-row` เป็น 0 หลัง collapse ไม่ได้: Ant Design เก็บแถวที่ยุบไว้ใน DOM
  (ซ่อน) → ต้องใช้ `toBeHidden()` ไม่ใช่ `toHaveCount(0)`
- `select.fill(label)` ใช้ไม่ได้กับ Select ที่ครอบด้วย `<div data-testid>` (ไม่ใช่ input)
  และ `#id` ของ Form.Item ก็ resolve เป็น input โดยตรง → helper ต้องเช็ค inner input ก่อน

## Watch out

- เลข Event ID filter ต้องเป็น substring search: อย่าเปลี่ยนเป็น equality เพราะ legacy ค้นแบบ contains
- `grid-total-text` ของ Event grid คือจำนวนแถวที่โหลดใน lot (250) ไม่ใช่ total ของ API;
  total จริงอยู่ใน panel meta (`… records match`)
- `integration schema` ถูกเพิ่มใน `spring.flyway.schemas` แล้ว — ถ้าเพิ่ม schema ใหม่ต้องแก้ทั้งสองที่
- SOAP payload ห้าม log หรือเก็บลง DB; `integration_attempts` เก็บเฉพาะ outcome/errorCode
- Playwright `webServer.reuseExistingServer` จะใช้ dev server ที่รันอยู่ — ต้องมี `WOM_API_BASE_URL/WOM_API_KEY`
  ใน environment ของ dev server นั้น ไม่งั้น BFF จะคืน 503
