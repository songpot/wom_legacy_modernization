# 13 — E2E Stabilization (Playwright)

> เป้าหมาย: ให้ชุด E2E ตรวจ **พฤติกรรมจริง** ของ UI + API บนข้อมูล POC
> โดยไม่อ้างค่าจาก mockup เดิม และไม่ทำให้ assertion อ่อนลงเป็น "หน้านี้แสดง"

## 1. ปัญหาเริ่มต้น

| ตัวเลข | ก่อน (2026-12-05 รอบแรก) | หลัง stabilization |
|---|---|---|
| tests | 32 | 32 |
| passed | 11 | **32** |
| failed | 21 | **0** |
| เวลารัน | 8.1 นาที | **59.7 วินาที** |

รายละเอียดการจำแนกทั้ง 21 เคส: [`01-e2e-failure-analysis.md`](01-e2e-failure-analysis.md)

## 2. สิ่งที่เปลี่ยน

1. **ข้อมูลคาดหวังมาจาก API** — `e2e/support/api.ts` เรียก BFF (`/api/wom/...`) เพื่อหา
   event id, จำนวนแถว, label ของ class/type, menu tree, user, profile แทนการ hardcode
2. **รอผลที่สังเกตได้** — ทุกการกด Search/Reset ที่ทำให้เกิด request จะรอ response ของ path นั้น
   ก่อน assert (แก้เคสที่อ่านตารางเก่า)
3. **ทดสอบ read-only ตามพฤติกรรมจริง** — Event Detail เป็น read-only; เปลี่ยน test "persist mock edits"
   เป็นการยืนยันว่า Save ถูก disable และ field ทั้งหมด read-only (ไม่ทำให้ coverage หาย)
4. **ค่า synthetic สำหรับเคสลบ** — `NW-E2E-NOT-FOUND`, `NW-E2E-PARTY-0001` (ไม่ชนกับข้อมูลจริง)
5. **ไม่แตะข้อมูลร่วมแบบทำลาย** — ไม่เปลี่ยนรหัสผ่านผู้ใช้จริง, ฟอร์ม CRUD เปิดแล้ว Cancel;
   ไม่มี delete ของ record ที่ test ไม่ได้สร้าง
6. **เก็บหลักฐานอัตโนมัติ** — `trace: retain-on-failure`, `screenshot: only-on-failure`

## 3. Defect จริงที่พบระหว่างจัดระเบียบ test

| Defect | อาการ | หลักฐาน | สถานะ |
|---|---|---|---|
| ค้นหาด้วย Normalised Event Id / Parent Id → HTTP 500 | PostgreSQL `operator does not exist: bigint ~~ text` | `docker logs legacy_modernization_api` (correlation `463d110a…`), reproduction ด้วย `GET /api/wom/events?normalisedEventId=12861882` | **แก้แล้ว** — `EventRepositoryAdapter` ใช้ `to_char(...)` (portable กับ Oracle) + regression test `searchFiltersNumericIdsByPartialText` |

> นี่คือเหตุผลที่ห้ามสรุปว่า failure ทั้ง 21 มาจาก fixture: การเปลี่ยน test ให้ใช้ id จริง
> ทำให้ defect นี้ปรากฏชัดและถูกแก้ที่ต้นเหตุ

## 4. เอกสารในชุดนี้

| ไฟล์ | เนื้อหา |
|---|---|
| [01-e2e-failure-analysis.md](01-e2e-failure-analysis.md) | ทั้ง 21 เคส: root cause + การจำแนก |
| [02-test-data-strategy.md](02-test-data-strategy.md) | แหล่งข้อมูล, กฎ synthetic, cleanup, isolation |
| [03-test-coverage-matrix.md](03-test-coverage-matrix.md) | coverage ต่อพื้นที่ + ระดับ assertion |
| [04-e2e-test-report.md](04-e2e-test-report.md) | ผลรันจริงรอบสุดท้าย + คำสั่ง |

## 5. ข้อจำกัดที่ยังเหลือ

- รันกับ dev server (Next dev) + PostgreSQL POC บนเครื่องเดียว ไม่ใช่ CI
- ยังไม่มี test data namespace แยกฐานข้อมูล: ใช้ข้อมูล SIT ที่มีอยู่ + ค่า synthetic
- การเขียนข้อมูลผ่าน UI ถูกจำกัดโดยเจตนา (ดู `02-test-data-strategy.md` §4)
- ไม่ได้ทดสอบหลายเบราว์เซอร์ (Chromium เท่านั้น)
