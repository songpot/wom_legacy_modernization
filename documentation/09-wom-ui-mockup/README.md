# WOM Event Info — UI Mockup (Phase 09)

Interactive UI-only mockup of the legacy **WOM Event Info** application, built on the
Phase 2 modernization blueprint. It is a review artefact: no backend, no database, no
real environment and no production data.

- **Branch:** `feature/wom-ui-mockup`
- **Base:** `feature/phase-2-modernization-blueprint` (commit `8fe3ea8`)
- **Application:** `apps/web` (Next.js App Router, TypeScript, Ant Design, dayjs)
- **Status:** `WOM_EVENT_INFO_UI_MOCKUP_READY_FOR_REVIEW` (see `ui-mockup-test-report.md`)

## What is implemented

| Screen | Route | State |
| --- | --- | --- |
| Event Search + Results (main workflow) | `/event-info/event` | Implemented |
| Event Detail (modal) + Event History | opened from a result row | Implemented |
| Event Summary | `/event-info/event-summary` | Placeholder |
| Event Dashboard | `/event-info/event-dashboard` | Placeholder |
| Event Dashboard By System | `/event-info/event-dashboard-by-system` | Placeholder |
| SY | `/event-info/sy` | Placeholder (menu meaning unknown) |
| Base Info | `/base-info` | Placeholder |
| Security | `/security` | Placeholder |

`/` and `/event-info` redirect to `/event-info/event`.

## Run locally

Prerequisites: Node.js 22+, npm 10+.

```bash
cd apps/web
npm install
npm run dev          # http://127.0.0.1:3100/event-info/event
```

Other commands:

```bash
npm run typecheck    # tsc --noEmit
npm run build        # production build (static prerender, no server data)
npm run test:e2e     # Playwright UI tests (starts the dev server on 3100)
```

The app is a static client-side mockup: there is nothing to configure, no `.env`,
no database and no external service.

## Mock data

All rows are **synthetic** and generated deterministically at module load:

- 243 events, 3 lots of 100, default page size 25.
- Mixed classes/types, successful and failed events, empty optional fields,
  zero charges and non-zero charges.
- 2 Event History rows for every failed event, 0–2 for successful events.

See `mock-data-dictionary.md` for the generation rules and field meanings.

## Documentation map

| Document | Content |
| --- | --- |
| `event-info-screen-inventory.md` | Every screen, element and where it came from |
| `event-info-field-inventory.md` | All field labels, order and behaviour |
| `event-info-user-workflow.md` | The 16-step workflow and how each step works |
| `ui-design-guidelines.md` | Visual language, tokens, components, accessibility |
| `mock-data-dictionary.md` | Mock dataset, dictionaries and constraints |
| `ui-mockup-test-report.md` | What was executed, results and gaps |
| `open-questions.md` | Unknowns that need business clarification |

## Known limitations

- No screenshots were supplied as files with this phase request; labels, menus and
  layout were reconstructed from the written specification and the legacy naming.
- Export is a mock UTF-8 CSV download, not a real Excel workbook.
- Mock edits live in the browser session and disappear on reload.
- Lot size (100) and lot-scoped pagination are assumptions (`OQ-03`).
- Event Class / Event Type dictionaries are placeholder values (`OQ-06`).

> This is not production ready and must not be used as a specification of legacy
> business rules by itself.
