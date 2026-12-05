# UI Mockup — Test Report

> ⚠️ **เอกสารนี้เป็นหลักฐานของช่วง mockup (UI-only)** — หลังผสาน backend แล้ว
> (ดู [`../10-wom-backend/`](../10-wom-backend/README.md)) จอ Event Info / Base Info /
> Security อ่าน/เขียนข้อมูลจริงผ่าน `/api/wom/*` และ build output ไม่ใช่ static ทั้งหมดอีก
> ตัวเลข 32 Playwright tests ด้านล่าง **ไม่ได้รันซ้ำ** หลังการเชื่อม backend — ห้ามใช้
> เป็นหลักฐานสถานะปัจจุบัน (สถานะล่าสุด: `npm run typecheck` + `npm run build` ผ่าน,
> backend 40 tests ผ่าน, docker compose healthy)

Executed on 2026-12-04 in `apps/web` (Windows, Git Bash) against
`http://127.0.0.1:3100`, after adding the login screen, the class-specific Event Detail
actions, the add/edit panels and the expandable menu tree.

## Environment

| Item | Version |
| --- | --- |
| Node.js | v22.23.3 |
| npm | 10.9.9 |
| Next.js | 16.5.0 (App Router, 16 static routes) |
| React | 19.3.1 |
| Ant Design | 6.7.2 |
| dayjs | 1.11.23 |
| Playwright | 1.65.2 (Chromium) |

## Commands and results

| Command | Result |
| --- | --- |
| `npx tsc --noEmit` | **Passed** (exit 0) |
| `npm run build` | **Passed** (exit 0, `/login` added, all routes static) |
| `npx playwright test` | **32 passed** (≈52 s, 1 worker) |
| `node scripts/capture-screenshots.mjs` | 19 screenshots written |

No test was skipped and no assertion was loosened to make the suite pass.

## Automated coverage

| Area | Test | Result |
| --- | --- | --- |
| Menu structure | `Main navigation › shows the legacy menu structure and submenus` | Passed |
| Search: Normalised Event Id | `Event search › filters by Normalised Event Id` | Passed |
| Search: A Party Id | `Event search › filters by A Party Id` | Passed |
| Search: date range | `Event search › filters by date range` | Passed |
| Search: class + type | `Event search › filters by Event Class and Event Type` | Passed |
| Empty state | `Event search › shows an empty result and disables export` | Passed |
| Reset | `Event search › resets fields and restores the full lot` | Passed |
| Date validation | `Event search › rejects a To Event Date earlier than From Event Date` | Passed |
| Paging, page size, quick search | `Results grid › pages, changes page size and uses the quick search` | Passed |
| Lot removal | `Results grid › has no lot navigation buttons and keeps the Lot 1 bar` | Passed |
| Sorting | `Results grid › sorts by charge` | Passed (asc + desc) |
| Export results | `Results grid › exports the filtered result set` | Passed (1,000 rows + headers) |
| Event Detail | `Event detail › opens the selected record with its history` | Passed |
| Mock editing | `Event detail › persists mock edits and keeps them after reopening` | Passed |
| Cancel/return | `Event detail › Cancel returns to the previous lot and search state` | Passed |
| Error actions | `Event detail › shows ReOrder and Go Next Step for Error events without Grep` | Passed |
| Success action | `Event detail › shows Recallback for Success events and no Grep on any class` | Passed |
| Export detail | `Event detail › exports the detail view` | Passed |
| Event Summary | `Event Summary aggregates events by class and type` | Passed |
| Event Dashboard | `Event Dashboard shows type totals and honours the System filter` | Passed |
| Dashboard by system | `Event Dashboard By System lists the system breakdown` | Passed (7 systems) |
| SY Info | `SY Info keeps FIX SY as a mock action` | Passed |
| Reference Type list | `Reference Type filters the type list` | Passed |
| Reference Type forms | `Reference Type Add and Edit open the legacy forms` | Passed |
| Reference Code list | `Reference Code shows the EVENT_CLASS codes` | Passed (4 codes) |
| Reference Code forms | `Reference Code requires a Reference Type before Add and opens Edit` | Passed |
| Profile / User list | `Profile and User screens list their records` | Passed |
| Profile forms | `Profile Add and Edit expose the role grid and the role form` | Passed (6 role rows) |
| Menu list | `Menu screen paginates and expands the legacy menu tree` | Passed (5 parent rows, 51 total) |
| Menu forms | `Menu Add and Edit open the legacy forms` | Passed |
| User forms | `User Add, Edit and Change Password open the legacy forms` | Passed |
| Login | `Login screen opens the Event Search screen` | Passed |

### Harness notes

- Tests wait for `html[data-hydrated="true"]`; the routes are statically prerendered and
  early clicks would otherwise land on HTML without React handlers.
- Date pickers are driven through the real Ant Design panel (month navigation → day cell →
  OK) in Buddhist Era display.
- Exports are asserted from the actual browser download (filename + CSV content).
- The menu tree test collapses the expansion before asserting the filter, so nested rows do
  not leak into the filtered-row assertion.

## Defects found while adding these screens (and fixed)

| Symptom | Cause | Fix |
| --- | --- | --- |
| `tsc` failed in the Profile screen | `DeleteOutlined` / `EditOutlined` / `Checkbox` imported from `antd` | Icons from `@ant-design/icons`, `Checkbox` from `antd`; check-group handler typed |
| Console error on the Menu screen | Ant Design 6 deprecates `expandable.expandIcon` | Moved the custom ⊕/⊖ to `components.ExpandIcon` (LegacyTable gained a `components` passthrough) |
| Menu filter assertion failed with "summary" | The expanded child grid stayed in the DOM and matched the row selector | Collapse before filtering and read `:visible` rows |
| Profile role test hit two buttons | `getByLabel("Edit role Event Dashboard")` also matched "Event Dashboard By System" | Exact role-name match in the test |
| Menu grid showed every menu twice | Flat rows plus nested expansion | Only top-level rows render; children live in the expanded row and the counter keeps the flat total (51) |
| Menu page showed a dev "1 Issue" badge | The deprecation above is logged as a console error | Fixed by the `components.ExpandIcon` change |

## Manual checks

- Event Search rendered at 1600×1000 against `legacy/ui/2.png` and `3.png`: cyan bars,
  green/orange/blue button row, `Lot 1` bar, cyan sortable header, alternating rows, Thai
  pager and quick search match; Previous/Next Lot are gone.
- Event Detail against `4.png`/`5.png`/`28.png`: 20 fields in legacy order, Event History
  grid, Save/Cancel/export plus ReOrder and Go Next Step on Error events; no Grep.
- Reference Type (`10.png`, `16.png`, `17.png`), Reference Code (`11.png`, `12.png`,
  `18.png`, `19.png`), Profile (`13.png`, `20.png`, `21.png`, `22.png`), Menu (`14.png`,
  `29.png`, `30.png`), User (`15.png`, `23.png`, `24.png`, `25.png`) and Login (`27.png`)
  compared side by side with the screenshots.
- Console checked after the menu fix: no errors.

## Not verified

- Chromium only; Firefox/WebKit were not run. No mobile/touch testing (desktop-first).
- CSV exports were inspected as text, not opened in Microsoft Excel.
- No automated accessibility audit; landmark/label review only.
- Pixel-diff against the screenshots was not attempted (manual side-by-side only).
- Save in the add/edit panels only shows a mock message; persistence and real validation
  rules are unknown (OQ-31), so they are not tested.
- Login accepts any credentials and has no session, guard or logout (OQ-30).

## Conclusion

Every screen visible in `legacy/ui` (1–25, 27–30) has a working mockup, the Event Detail
footer follows the event class, the search screen no longer offers lot navigation, and all
32 automated tests pass.

**Status: `WOM_EVENT_INFO_UI_MOCKUP_READY_FOR_REVIEW`**
