# 13.3 — E2E Test Coverage Matrix

ชุด: `apps/web/e2e/event-info.spec.ts` — **32 tests** (Chromium, 1 worker)

## 1. Coverage ต่อพื้นที่

| พื้นที่ | Tests | สิ่งที่ยืนยัน | แหล่งข้อมูลคาดหวัง |
|---|---|---|---|
| Main navigation | 1 | เมนูหลัก 3 กลุ่ม + submenu ของแต่ละกลุ่ม | ข้อความใน UI (โครงสร้าง legacy) |
| Event Search | 7 | กรองด้วย Normalised Id, A Party Id, ช่วงวันที่, Event Class, Event Type; ผลว่าง + export disabled; Reset; validation วันที่ | `/events`, `/reference-codes/by-type/65`, `/events/types` |
| Results grid | 4 | แบ่งหน้า 10→25, ตัวนับ, quick search, ไม่มีปุ่ม lot, sort ตาม charge, export CSV | `/events?size=250` |
| Event Detail | 6 | เปิด record + history, read-only (Save disabled/field read-only), Cancel คงสภาพค้นหา, ปุ่มตาม class, placeholder 501, export detail | `/events/{id}/history`, `/events?eventClassCode=…` |
| Summary / Dashboard | 4 | Summary กรองตาม type, Dashboard ตามช่วงเวลา, By System ตามข้อมูลจริง, SY แจ้งไม่พบสำหรับ id สังเคราะห์ + ข้อความ placeholder | `/events/summary`, `/events/dashboard`, `/events/dashboard-by-system` |
| Base Info | 4 | Reference Type list/filter/ฟอร์ม, Reference Code ตาม type/ฟอร์ม, การบังคับเลือก type ก่อน Add | `/reference-types`, `/reference-codes/by-type/65` |
| Security | 5 | Profile list + role grid + role form, User list/search/edit/password validation, Menu tree + expand/collapse + ฟอร์ม, Login navigation | `/profiles`, `/users`, `/menus/all` |

รวม 31 test ที่มี assertion เชิงข้อมูล + 1 test โครงสร้างเมนู = 32

## 2. ระดับของ assertion

| ระดับ | ตัวอย่าง | ใช้ที่ |
|---|---|---|
| ค่าเจาะจงจาก API | `total = 206,883`, ชื่อ user, label type | search, summary, dashboard, security |
| ความสัมพันธ์ของข้อมูล | ทุก cell ที่กรองต้องมีค่าเดียวกัน, history count = API count | filter, detail |
| สถานะของ UI | Save disabled, field read-only, ปุ่มตาม class, placeholder | detail, search |
| ไฟล์ที่ดาวน์โหลด | ชื่อไฟล์ + header + จำนวนบรรทัด = แถวที่โหลด | export |

ไม่มี test ที่ยืนยันเพียง "หน้านี้แสดง" — อย่างน้อยต้องมีค่าหรือสถานะที่ตรวจได้

## 3. สิ่งที่ไม่ครอบคลุม (โดยเจตนา)

| ไม่มี | เหตุผล |
|---|---|
| การสร้าง/ลบ user จริงผ่าน UI | ไม่มี DELETE endpoint; จะทิ้งข้อมูลถาวรใน DB ร่วม |
| เปลี่ยนรหัสผ่านจริง | จะเปลี่ยน credential ของผู้ใช้ร่วม |
| การสร้าง Reference Code/Type ถาวร | reference code เป็น soft delete; type ลบไม่ได้ถ้ายังมี code |
| SOAP/order UI | ยังไม่มีหน้าจอหรือ contract ที่ยืนยัน (INT-CLR-19) |
| หลายเบราว์เซอร์ / มือถือ | นอกขอบเขต sprint |
| Login จริง (OIDC) | ยังเป็น mock (ADR-007) |

CRUD ฝั่งเขียนถูกตรวจที่ backend integration test:
`UiApiIntegrationTest` (reference type/code, user, profile, menu, password hashing)
และ `OrderFoundationIntegrationTest` (order, outbox, history)
