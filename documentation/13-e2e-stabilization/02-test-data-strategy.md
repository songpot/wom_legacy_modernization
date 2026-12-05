# 13.2 — E2E Test Data Strategy

## 1. หลักการ

1. **ค่าคาดหวังทุกค่ามาจาก API เดียวกับที่ UI ใช้** (`/api/wom/...` ผ่าน BFF)
   ไม่มี event id / จำนวนแถว / label ที่ hardcode
2. **ค่าคงที่ใช้เฉพาะข้อมูลที่ test สร้างเองหรือข้อมูลที่ไม่ควรมีอยู่**
   (`NW-E2E-NOT-FOUND`, `NW-E2E-PARTY-0001`)
3. **ไม่ใช้ข้อมูลจาก XLSX** — ไม่มี MSISDN/IMSI/password จาก `TESTCASE_MML_*.xlsx`
4. **ไม่ทำลายข้อมูลร่วม** — test ไม่อัปเดต/ลบ record ที่มีอยู่จริง
5. **รอผลที่สังเกตได้** — ใช้ `waitForResponse` / `expect` แทน `sleep`

## 2. Helper (`apps/web/e2e/support/api.ts`)

| helper | ใช้ทำอะไร |
|---|---|
| `apiGet(path, params)` | อ่านข้อมูลจริง (events, reference-codes, menus, profiles, users, …) |
| `firstEvent(class?)` | เลือก event แรกของ class ที่ต้องการ แทน id คงที่ |
| `eventWithHistory()` | หา event ที่มี history จริงก่อนทดสอบ detail |
| `eventClasses()` / `eventTypes()` | label จริงจาก reference data (ไม่ hardcode "Error"/"HLR Login") |
| `classLabel` / `typeLabel` | map code → label แบบเดียวกับ UI |
| `formatted(n)` | `toLocaleString("en-US")` แบบเดียวกับตัวนับในตาราง |
| `apiSend` / `deleteIfPresent` | เตรียม/เก็บกวาดข้อมูลเมื่อ endpoint รองรับ |

## 3. ตัวอย่างการเปลี่ยน

| เดิม | ใหม่ |
|---|---|
| `FIRST_EVENT_ID = "1316637500"` | `const event = await firstEvent(request)` |
| `expect(gridTotal).toContainText("250")` | `expect(panel).toContainText(formatted(api.total) + " records match")` และ lot = `min(250, total)` |
| `option[title="HLR Login"]` | `typeLabel(await eventTypes(request), event.eventTypeCode)` |
| `expect(menuTotal).toContainText("51")` | `formatted((await apiGet("menus/all")).length)` |
| `expect(users).toHaveCount(1)` หลังค้น `Patdanai` | ค้นด้วย `users.items[0].userName` จาก API |
| `expect(systems).toEqual(["WOM","HLR",…])` | `apiRows.map(row => row.system ?? "")` |

## 4. การเขียนข้อมูล (write flows)

ฐานข้อมูล POC เป็นข้อมูลร่วมที่ runner อื่นใช้ได้ จึงเลือกแบบนี้:

| การทำงาน | วิธี |
|---|---|
| Menu Add | เปิดฟอร์ม ตรวจ field แล้ว **Cancel** (ไม่สร้าง record) |
| Menu Edit | เปิด record จริงตาม `menuId` จาก API แล้ว Cancel |
| User Add/Edit | เปิดฟอร์ม/record จริง แล้ว Cancel; **ไม่เปลี่ยนรหัสผ่านจริง** (ทดสอบเฉพาะ validation mismatch) |
| Reference Type/Code | เปิดฟอร์มและ record จริง แล้ว Close |
| Profile + Role | เปิด profile `Super User` จริง, เปิด role form, แล้ว Cancel |
| Order/integration | ยังไม่มี UI จึงไม่มี E2E write ใด ๆ |

> เหตุผล: endpoint `DELETE` ไม่มีสำหรับ user/profile และ reference code เป็น soft delete
> การสร้าง record จะทิ้งขยะถาวรในฐานข้อมูลร่วม — coverage ของ CRUD ฝั่งเขียนจึงอยู่ที่
> backend integration test (`UiApiIntegrationTest`, `OrderFoundationIntegrationTest`)
> ไม่ใช่การสร้างข้อมูลผ่าน UI

## 5. Isolation และความเสถียร

- `fullyParallel: false`, `workers: 1` — หลีกเลี่ยงการชนกันบนข้อมูลร่วม
- แต่ละ test ได้ browser context ใหม่ (Playwright default)
- ทุก test ที่เปลี่ยนฟิลเตอร์จะรอ response ของ path ที่ตรง (`/api/wom/events`, `.../summary`, …)
- ใช้ `data-testid` ที่มีอยู่ในหน้าจอ ไม่พึ่ง class ของ Ant Design ยกเว้น dropdown ที่ไม่มี test id
- ไม่มี `page.waitForTimeout` ในชุดนี้

## 6. Artifacts

การรันกับ snapshot SIT อาจแสดงข้อมูลจริงจากระบบ จึงปิดการบันทึก trace และ
screenshot ใน `apps/web/playwright.config.ts` (`trace: "off"`,
`screenshot: "off"`). รายงาน JSON ยังอยู่ใน `build/e2e/results*.json`
และไม่ควร commit หากเปิด artifact ในสภาพแวดล้อมที่อนุมัติแล้ว ต้องตรวจและ
ปกปิดข้อมูลก่อนแชร์

## 7. ข้อจำกัด

- ยังไม่ได้แยกฐานข้อมูล/namespace สำหรับ E2E โดยเฉพาะ (ต้องมี environment ที่อนุมัติ)
- ข้อมูล SIT ถูกใช้แบบ read-only; ถ้าข้อมูลเปลี่ยน จำนวนที่ assert จะเปลี่ยนตาม — ซึ่งเป็นพฤติกรรมที่ต้องการ
- Login ยังเป็น mock (ไม่มี OIDC session) — test ตรวจเฉพาะการนำทาง
