# 13.4 — E2E Test Report (final)

## 1. ผลรันจริง

| รายการ | ค่า |
|---|---|
| วันที่ | 2026-12-05 |
| คำสั่ง | `cd apps/web && npx playwright test` (env: `WOM_API_BASE_URL`, `WOM_API_KEY` จาก `.env`) |
| Browser | Chromium (Playwright 1.65.2), viewport 1600×1000 |
| Workers | 1 (`fullyParallel: false`) |
| Tests | **32** |
| Passed | **32** |
| Failed | **0** |
| เวลา | **59.7 วินาที** |
| Exit code | 0 |
| Report | `build/e2e/results5.json`, `build/e2e/run5.log` (ไม่ commit) |

## 2. วิวัฒนาการของผลรัน

| รอบ | เปลี่ยนแปลง | ผล |
|---|---|---|
| ก่อน sprint | spec ยึด fixture ของ mockup | 11 passed / 21 failed (8.1 นาที) |
| รอบ 2 | เปลี่ยนมาใช้ API + ค่าจริง | 21 passed / 11 failed |
| รอบ 3 | แก้ numeric id 500, lot counter, label | 29 passed / 3 failed |
| รอบ 4 | แก้ select helper, read-only scope | 28 passed / 4 failed |
| **รอบ 5 (สุดท้าย)** | แก้ selection fallback, menu row text, filter ก่อน edit | **32 passed / 0 failed (59.7 วินาที)** |

## 3. Defect ที่แก้ใน sprint นี้

| # | ระดับ | อาการ | การแก้ |
|---|---|---|---|
| 1 | **Backend** | `GET /api/ui/v1/events?normalisedEventId=…` → 500 (`operator does not exist: bigint ~~ text`) | `EventRepositoryAdapter` แปลง id เป็นข้อความด้วย `to_char(..., 'FM999…')` (ใช้ได้ทั้ง PostgreSQL/Oracle) + regression test |
| 2 | Frontend (robustness) | ปุ่ม expand/collapse ของ Menu ใช้ `onClick` ของ header icon แทน `onExpand` ของ row icon | รองรับทั้งสองแบบ + `aria-expanded` + `stopPropagation` |
| — | Test | ปุ่ม clear ของ Reference Type ถูกกดตอนยังไม่มีค่า | เลือก type ก่อนแล้วจึง clear |

> ข้อ 1 คือ defect จริงที่ test แบบใช้ข้อมูลจริงเปิดเผย — ไม่ใช่ปัญหาของ fixture

## 4. สิ่งที่ test ยืนยัน (ไม่ใช่แค่หน้านี้แสดง)

- ตัวเลข/แถวที่กรองตรงกับ `/api/wom/events` (รวม filter ผสม class/type/date/party)
- ตัวนับ lot = 250 แถวที่โหลด และ panel แสดง total จริงจาก API
- Event Detail read-only: Save disabled, ทุก field ใน `.wom-detail-row` read-only/disabled, history count = API
- ปุ่ม action ตาม class (Error → ReOrder/Go Next, Success → Recallback) และข้อความ placeholder
- Dashboard/Summary/By System ตรงกับ endpoint ของตัวเอง (รวมช่วงเวลาที่ส่งจริง)
- Reference data/security grids ตรงกับ API (type/code/menu/profile/user)
- Navigation หลักและ login flow (mock)

## 5. ข้อจำกัด

- รันกับ dev server และ PostgreSQL POC บนเครื่องเดียว ไม่ใช่ CI
- ข้อมูลที่ assert มาจาก SIT export: ถ้าข้อมูลเปลี่ยน ตัวเลขจะเปลี่ยนตาม (ตามที่ออกแบบ)
- ไม่ได้ทดสอบ write flow ที่ทำให้ข้อมูลร่วมเปลี่ยน (ดู `03-test-coverage-matrix.md` §3)
- Login ยังเป็น mock; ยังไม่มี OIDC session ให้ทดสอบ
- ไม่ได้รัน Firefox/WebKit

## 6. วิธีรันซ้ำ

```bash
# stack + API
docker compose up -d --build
# E2E (ต้องมี WOM_API_BASE_URL/WOM_API_KEY ใน .env)
cd apps/web
set -a && . ../../.env && set +a
WOM_API_BASE_URL=http://127.0.0.1:18082 WOM_API_KEY="$WOM_DEV_API_KEY" npx playwright test
```

trace ของ test ที่ fail จะอยู่ที่ `apps/web/test-results/<test>/trace.zip`
(`npx playwright show-trace …`) พร้อม screenshot (`test-failed-1.png`)
