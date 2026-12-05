# WOM Event Info — UI Mockup (Phase 09)

Interactive UI of the WOM legacy application, rebuilt against the screenshots in
`legacy/ui/*.png` (1–25 and 27–30).

> **อัปเดตล่าสุด:** UI ชุดนี้ **ต่อกับ WOM backend จริงแล้ว** (Spring Boot + PostgreSQL
> POC) ผ่าน Next.js BFF route `/api/wom/[...path]` — ไม่มีข้อมูล mock ค้างอยู่ในจอ
> Event Info / Base Info / Security อีกต่อไป (ดู
> [`../10-wom-backend/README.md`](../10-wom-backend/README.md))
> `/login` ยังเป็น mock (ยังไม่มี OIDC/session) และยังไม่มี production data
> หรือ Oracle เกี่ยวข้อง

- **Original branch context:** `feature/wom-ui-mockup`
- **Original base context:** `feature/phase-2-modernization-blueprint` (`8fe3ea8`); historical metadata, not the current review branch or deployment status
- **Application:** `apps/web` — Next.js 16 App Router, TypeScript, Ant Design 6, dayjs
- **Reference material:** `legacy/ui/`
- **Status:** `WOM_EVENT_INFO_UI_MOCKUP_READY_FOR_REVIEW` → ต่อ backend แล้ว
  (backend: `BACKEND_MODULES_READY_FOR_REVIEW`)

## Screens

| Screen | Route | Legacy reference |
| --- | --- | --- |
| Login (Realtime PROV) | `/login` (and `/`) | `27.png` |
| Event Search + results grid | `/event-info/event` | `2.png`, `3.png` |
| Event Detail + Event History (full page) | opened from a result row | `4.png`, `5.png`, `28.png` |
| Normalised Event Summary Search | `/event-info/event-summary` | `6.png` |
| Event Dashboard Search | `/event-info/event-dashboard` | `7.png` |
| Event Dashboard By System Search | `/event-info/event-dashboard-by-system` | `8.png` |
| SY Info | `/event-info/sy` | `9.png` |
| Reference Type Info (+ add/edit panel) | `/base-info/reference-type` | `10.png`, `16.png`, `17.png` |
| รหัสอ้างอิง (+ add/edit panel) | `/base-info/reference-code` | `11.png`, `12.png`, `18.png`, `19.png` |
| Profile Info (+ add/edit, role panel) | `/security/profile` | `13.png`, `20.png`, `21.png`, `22.png` |
| Menu (expandable tree, add/edit) | `/security/menu` | `14.png`, `29.png`, `30.png` |
| User Info (+ add/edit, change password) | `/security/user` | `15.png`, `23.png`, `24.png`, `25.png` |

`/event-info`, `/base-info` and `/security` redirect to their first screen.

## Run locally

```bash
# ทางที่แนะนำ: ทั้ง stack (db + api + web)
docker compose up -d --build     # web → http://127.0.0.1:13000
```

```bash
# พัฒนาแยกฝั่ง web (ต้องมี backend รันอยู่)
cd apps/web
npm install
npm run dev        # http://127.0.0.1:3100/login
```

Web ต้องมี env ฝั่ง server: `WOM_API_BASE_URL` (default `http://127.0.0.1:8080`)
และ `WOM_API_KEY` (default `wom-local-dev-key`) — browser ไม่เคยเห็นค่านี้

```bash
npm run typecheck  # tsc --noEmit
npm run build      # production build (all routes static)
npm run test:e2e   # Playwright, 32 tests
node scripts/capture-screenshots.mjs   # refresh documentation/screenshots
```

## What the mockup reproduces

- Login card (`Realtime PROV`) over the blue map-style background; Login opens Event Search,
  and the header's red-outlined `Logout` button returns to the login screen.
- Blue header with the WOM mark, `Event Info / Base Info / Security` menus and the `PROV`
  selector (inert).
- Cyan section bars, white work area, compact tables with cyan headers, alternating rows.
- Legacy button colours: green Search/Go Next Step/Recallback, orange Reset/Cancel/Add,
  blue export, red ReOrder/Close, cyan Save, light-blue Previous Lot.
- Event Search keeps the eight legacy filters and the `Lot 1` results bar; **Previous Lot
  and Next Lot were removed** per the latest request.
- Event Detail footer is class-specific: Save + Cancel + export for every record, plus
  `ReOrder` and `Go Next Step` for Error events, or `Recallback` for Success events.
  `Grep` was removed from every Event Detail.
- Base Info / Security screens open the legacy add/edit panels over a dark backdrop, and
  the Menu grid expands to show its child menus.
- Buddhist Era timestamps to the second, Asia/Bangkok presentation.

## Data (เดิม mock, ปัจจุบันจาก backend)

ทุกจอที่ผูก API แล้วอ่านข้อมูลจาก PostgreSQL POC (`wom_poc`) ผ่าน backend:
`NORMALISED_EVENT` 1,585,969 แถวจาก SIT export, `REFERENCE_CODE` 254 แถว,
reference type/profile/menu/user จาก seed ของ POC

ข้อมูลเป็น **SIT export ของ legacy ไม่ใช่ production** — `mock-data-dictionary.md`
ยังใช้อธิบายรูปร่างข้อมูล/รูปแบบการแสดงผลของ UI (สี, format, label) ได้

## Documentation map

| Document | Content |
| --- | --- |
| `event-info-screen-inventory.md` | Every screen and element vs. its screenshot |
| `event-info-field-inventory.md` | All fields, columns, forms and controls |
| `event-info-user-workflow.md` | Workflow, detail actions, CRUD panels |
| `ui-design-guidelines.md` | Tokens, typography, components, accessibility |
| `mock-data-dictionary.md` | Dataset, dictionaries, formats |
| `ui-mockup-test-report.md` | Executed checks, results, fixes, gaps |
| `open-questions.md` | Business questions still open |

## Known limitations (อัปเดตตาม integration)

- **CRUD จริงแล้ว** (Reference Type/Code, Profile + role grid, Menu, User + เปลี่ยนรหัสผ่าน)
  — เขียนลง PostgreSQL POC ผ่าน backend
- **Event Detail เป็น read-only** ตาม scope: ปุ่ม Save ถูกปิด และ `ReOrder`,
  `Go Next Step`, `Recallback`, `SY Fix` ยิง `POST /events/{id}/actions` แล้วได้ **501**
  (backend บันทึก audit ว่าเป็น placeholder) — legacy behaviour ยังไม่ยืนยัน
- Export ยังเป็น mock UTF-8 CSV (backend ยังไม่มี export)
- ข้อมูลที่แสดงเป็น **SIT export** ไม่ใช่ production; ไม่มี row-level scope
  (ผู้ใช้ที่มีสิทธิ์บนเมนูเห็นทุกแถว)
- **Login ยังเป็น mock** — ไม่มี OIDC/session; backend POC ใช้ dev API key ที่ BFF
  เติมให้ (`X-WOM-Dev-Key`, profile `local`) — ไม่ใช่ auth สำหรับใช้งานจริง
- Lot size 250 และกติกา aggregation ของ summary/dashboard ยังเป็น assumption
  (ดู `open-questions.md` + `../10-wom-backend/09-need-clarification.md`)
- Auto Refresh / FIX SY ยังเป็น UI placeholder

> Not production ready. UI + API ครอบคลุม layout/workflow และ read path ของ Event Info
> แต่ไม่ยืนยัน business rule ของ legacy (ดู `10-wom-backend/09-need-clarification.md`)
