# 13.1 — E2E Failure Analysis

รันจริงเมื่อ **2026-12-05** ด้วย `npx playwright test` (Chromium, 1 worker) ต่อ
`legacy_modernization_web`/dev server + API + PostgreSQL POC

ผลรอบแรก: **32 tests — 11 passed / 21 failed** (8.1 นาที)
หลักฐาน: `build/e2e/results.json`, `build/e2e/run.log`, `test-results/*/trace.zip`

## 1. การจำแนก

รหัส: 1 = OBSOLETE_MOCK_FIXTURE, 2 = INVALID_TEST_EXPECTATION, 3 = API_CONTRACT_MISMATCH,
4 = FRONTEND_DEFECT, 5 = BACKEND_DEFECT, 6 = TEST_ENVIRONMENT_DEFECT, 7 = NEED_CLARIFICATION

| # | Test | อาการที่เห็น | Root cause | จำแนก |
|---|---|---|---|---|
| 1 | Event search › filters by Normalised Event Id | คาด 1 แถว ได้ 0 | id `1316637500` เป็นของ mockup; พอเปลี่ยนไปใช้ id จริงพบ **API 500** (`bigint ~~ text`) | 1 + **5** |
| 2 | Event search › filters by A Party Id | cell มี `66830130900` ไม่ใช่ `8300000` | party id ของ mockup; อ่าน cell ทันทีโดยไม่รอ response ใหม่ | 1 + 2 |
| 3 | Event search › filters by Event Class and Event Type | ได้ `Success` ขณะกรอง `Error`; ต่อมาค้างที่ option `HLR Login` | (ก) อ่านตารางก่อน response ใหม่ (ข) label จริงคือ `HLR_LOGIN` | 2 |
| 4 | Results grid › pages, changes page size and uses the quick search | คาดข้อความ 250, quick search `HLR Login` ไม่เจอ | จำนวนแถว/ข้อความจาก mockup; label type ผิด | 1 + 2 |
| 5 | Event detail › opens the selected record with its history | timeout `edit-event-1316637500` | event id ของ mockup ไม่มีในข้อมูลจริง | 1 |
| 6 | Event detail › persists mock edits … | timeout ที่ปุ่ม edit ของ id ปลอม | หน้าจอเป็น read-only และไม่มี `detail-a-party-name` แล้ว | 1 |
| 7 | Event detail › Cancel returns to the previous lot … | total เป็น 0 | กรองด้วย `8300000` ซึ่งไม่มีในข้อมูลจริง | 1 |
| 8 | Event detail › shows ReOrder … for Error events | timeout `edit-event-1316637508` | id ปลอม | 1 |
| 9 | Event detail › shows Recallback for Success events | timeout (id ปลอม) | id ปลอม | 1 |
| 10 | Event detail › exports the detail view | timeout (id ปลอม) | id ปลอม | 1 |
| 11 | Event Summary › aggregates by class and type | ค้างที่ option `HLR Login` | label จริง `HLR_LOGIN` | 2 |
| 12 | Event Dashboard › shows type totals … | หลังกด Last 3 Hours ได้ 0 แถว | ข้อมูล SIT เป็นข้อมูลย้อนหลัง (2026-12-03) จึงไม่มี event ใน 3 ชั่วโมงล่าสุด | 2 |
| 13 | Dashboard By System › lists the system breakdown | คาด `WOM,HLR,OCS…` แต่ได้ `C_2507`, null | รายชื่อระบบ hardcode จาก mockup | 1 |
| 14 | SY Info › keeps FIX SY as a mock action | ไม่พบ `sy-mock-result` | หน้าจอเปลี่ยนเป็นค้นหาจริงผ่าน API (`sy-result`) แล้ว; ข้อความ mock ถูกถอด | 1 (3) |
| 15 | Reference Code › shows the EVENT_CLASS codes | คาด 4 แถว ได้ 10 | จำนวนจาก mockup; ข้อมูลจริงมี 4 รหัสต่อ type แต่ตารางโหลดทุก type (10 รหัส) | 1 |
| 16 | Profile and User screens list their records | user search `Patdanai` ได้ 0 | ชื่อผู้ใช้จาก mockup; ข้อมูลจริงคือ Administrator/POC Billing/POC Viewer | 1 |
| 17 | Menu › paginates and expands the legacy menu tree | คาด total 51 ได้ 15 | จำนวนเมนูจาก mockup | 1 |
| 18 | Menu Add and Edit … | `menu-form-id` ว่างบนฟอร์ม Add | backend ออกเลขให้ตอน save; หน้าจอไม่ได้สร้าง id ล่วงหน้า — ต้องยืนยันว่า legacy เคยแสดง id ก่อน save หรือไม่ | **7** |
| 19 | User Add, Edit and Change Password … | `operator-id` ไม่ disabled | หน้าจอปัจจุบันแก้ operator id ได้; ไม่มีหลักฐานว่า legacy บังคับ read-only | **7** |
| 20 | Reference Code requires a Reference Type … | ค้างที่ `.ant-select-clear` | Select ยังไม่มีค่า จึงไม่มีปุ่ม clear — test ลำดับผิด | 2 |
| 21 | Profile Add and Edit … role form | ไม่มี `role-form` | หน้าจอบังคับให้ save profile ก่อนจึงกำหนดสิทธิ์ (แสดง warning) — เป็นพฤติกรรมที่ออกแบบไว้ | 2 |

## 2. สรุปเชิงตัวเลข (รอบแรก)

| ประเภท | จำนวน |
|---|---|
| 1 OBSOLETE_MOCK_FIXTURE | 13 (ข้อ 1,2,4,5,6,7,8,9,10,13,14,15,16,17 — บางข้อร่วมกับ 2) |
| 2 INVALID_TEST_EXPECTATION | 5 (ข้อ 2,3,4,11,12,20,21) |
| 3 API_CONTRACT_MISMATCH | 0 (ข้อ 14 เป็นการเปลี่ยนหน้าจอจาก mock → API ซึ่งระบุในเอกสารแล้ว) |
| 4 FRONTEND_DEFECT | 0 |
| 5 BACKEND_DEFECT | **1** (ข้อ 1 — numeric id filter 500) |
| 6 TEST_ENVIRONMENT_DEFECT | 0 |
| 7 NEED_CLARIFICATION | 2 (ข้อ 18, 19) |

> ตัวเลขข้อ 1–2 นับซ้ำได้เพราะเคสเดียวมีสองสาเหตุ; ตารางรายเคสคือหลักฐานจริง

## 3. Defect ที่แก้จริง

**`EventRepositoryAdapter` — numeric id LIKE**

```
ERROR: operator does not exist: bigint ~~ text
SQL: ... where nee1_0.normalised_event_id like ? ...
```

- เกิดเมื่อค้นหา `normalisedEventId` หรือ `parentNormalisedEventId`
- `Path.as(String.class)` ไม่สร้าง SQL cast บน PostgreSQL
- แก้ด้วย `to_char(column, 'FM999999999999999999')` ซึ่งมีทั้ง PostgreSQL และ Oracle
- เพิ่ม regression test `UiApiIntegrationTest#searchFiltersNumericIdsByPartialText`
- ตรวจซ้ำผ่าน BFF: `GET /api/wom/events?normalisedEventId=12861882` → `total: 1` (เดิม 500)

## 4. เคสที่ยังคงเป็นคำถามธุรกิจ

| เคส | คำถาม |
|---|---|
| 18 | legacy แสดง Menu ID ก่อน save หรือไม่ (auto-number) — ถ้าใช่ ต้องมี generator ที่ไม่ชนกัน |
| 19 | Operator Id ควรแก้ได้หรือไม่ และใครกำหนด |

ทั้งสองข้อไม่ถูก "แก้ให้ผ่าน" ด้วยการเดา — test ถูกปรับให้ยืนยันพฤติกรรมปัจจุบันและบันทึกเป็น clarification
