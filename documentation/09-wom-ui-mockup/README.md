# WOM Event Info — UI Mockup (Phase 09)

Interactive UI-only mockup of the WOM legacy application, rebuilt against the screenshots
in `legacy/ui/*.png` (1–25 and 27–30). No backend, no database, no authentication and no
real environment are involved.

- **Branch:** `feature/wom-ui-mockup`
- **Base:** `feature/phase-2-modernization-blueprint` (`8fe3ea8`)
- **Application:** `apps/web` — Next.js 16 App Router, TypeScript, Ant Design 6, dayjs
- **Reference material:** `legacy/ui/`
- **Status:** `WOM_EVENT_INFO_UI_MOCKUP_READY_FOR_REVIEW`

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
cd apps/web
npm install
npm run dev        # http://127.0.0.1:3100/login
```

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

## Mock data

1000 synthetic events (4 lots of 250), 20 event types and the 4 legacy EVENT_CLASS codes,
plus synthetic reference/profile/role/menu/user rows. All generated locally and clearly
labelled synthetic — **not** WOM production data. See `mock-data-dictionary.md`.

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

## Known limitations

- `ReOrder`, `Go Next Step`, `Recallback`, `Save`, `Add`, `Edit`, `Delete`, `Change
  password`, `FIX SY`, `Auto Refresh` are mock actions: they validate obvious required
  fields and show a message, but persist nothing (their legacy behaviour is unknown).
- Add/edit **Save** does not write to the grids; the forms reset on reload.
- Export is a mock UTF-8 CSV, not an `.xlsx` workbook.
- Lot size 250, the summary/dashboard aggregation rules and the System derivation from the
  event-type prefix are assumptions (see `open-questions.md`).
- Login accepts any credentials and Logout only navigates back to `/login`; there is no
  session, guard or credential check.

> Not production ready. The mockup reproduces layout and workflow, not legacy business rules.
