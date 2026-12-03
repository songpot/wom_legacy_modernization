# UI Mockup — Test Report

Executed on 2026-12-03 in `apps/web` on Windows (Git Bash), against the local dev server
`http://127.0.0.1:3100`.

## Environment

| Item | Version |
| --- | --- |
| Node.js | v22.23.3 |
| npm | 10.9.9 |
| Next.js | 16.5.0 (App Router, static prerender) |
| React | 19.3.1 |
| Ant Design | 6.7.2 |
| dayjs | 1.11.23 |
| Playwright | 1.65.2 (Chromium) |

## Commands and results

| Command | Result |
| --- | --- |
| `npm install` | Passed (101 packages, no audit failures reported) |
| `npx tsc --noEmit` | **Passed**, exit 0 |
| `npm run build` | **Passed**, exit 0 — 10 static routes (`/`, `/base-info`, `/security`, 6 event routes, `_not-found`) |
| `npx playwright test` | **19 passed**, exit 0 (≈39 s, 1 worker) |

No test was skipped and no assertion was weakened to make the suite pass.

## Automated coverage

| Requirement (phase §13) | Test | Result |
| --- | --- | --- |
| Main navigation | `Main navigation › shows the legacy top-level menus and opens the Event submenu` | Passed |
| Dropdown menus / routing | `Main navigation › opens a placeholder screen and returns to Event` | Passed |
| Search by Normalised Event Id | `Event search › filters by Normalised Event Id` | Passed |
| Search by A Party Id | `Event search › filters by A Party Id` | Passed |
| Search by date range | `Event search › filters by date range` | Passed |
| Search by Event Class | `Event search › filters by Event Class` | Passed |
| Search by Event Type | `Event search › filters by Event Type` | Passed |
| Empty search result | `Event search › shows an empty result and disables export` | Passed |
| Reset | `Event search › resets every search field and restores the full result set` | Passed |
| Date validation | `Event search › rejects a To Event Date earlier than From Event Date` | Passed |
| Pagination + page size | `Results grid › paginates within a lot and changes page size` | Passed |
| Previous / Next Lot | `Results grid › navigates between lots` | Passed |
| Sorting | `Results grid › sorts by Charge ascending and descending` | Passed |
| Export (results) | `Results grid › exports the filtered result set` | Passed (download, filename, content, row count) |
| Open Event Detail | `Event detail › opens the selected record with its Event History` | Passed |
| Event History | same test (2 history rows, error message visible) | Passed |
| Edit mock field | `Event detail › applies mock edits and keeps them for the session` | Passed |
| Cancel and return | `Event detail › Cancel returns to the previous search state` | Passed (total, row count, selected class preserved) |
| Placeholder action | `Event detail › marks the undocumented green action as a placeholder` | Passed |
| Export (detail) | `Event detail › exports the detail view` | Passed |

### Notes on the test harness

- Screens are statically prerendered, so tests wait for `html[data-hydrated="true"]`
  before interacting; otherwise early clicks land on server HTML without React handlers.
- Date pickers are exercised through the real Ant Design panel (month navigation → day
  cell → `OK`), in the Buddhist Era display, not by setting state directly.
- Exports are asserted from the actual browser download (`suggestedFilename` + CSV content).

## Defects found during verification (and fixed)

| Symptom | Cause | Fix |
| --- | --- | --- |
| Event History grid always empty | `dataSource` prop was missing on the history `Table` | Passed `dataSource={history}` |
| Date filters had no effect, panel stayed open | Test used `.ant-picker-ok button`; Ant Design v6 puts the class on the button itself | Click the `.ant-picker-ok` button and assert the panel closes |
| Half of the interactions were ignored in the first test run | Clicks before hydration on a static page | Hydration marker + wait in `beforeEach` |
| Lot / pagination / sort did not change the view in tests | Same hydration race | Same fix |
| Console deprecation warnings | `Tag bordered`, `Modal maskClosable`, `Alert message`, `Descriptions` span sums | Migrated to `variant="filled"`, `mask={{closable:false}}`, `title`, corrected spans |

## Manual checks

- Rendered at 1440×900 and 1600×1000: four-column search grid, 25-row compact grid,
  alternating rows, lot toolbar, pagination, footer.
- Event Detail modal: five sections, mock-editable fields, Event History rows and the
  green placeholder action; body scrolls with the footer pinned.
- Dev console clean when opening the detail screen after the deprecation fixes.

## Not verified / out of scope

- No backend, database, authentication, real environment or API contract is involved, so
  none of those integration paths were tested.
- Chromium only; Firefox and WebKit were not run.
- No mobile/touch testing; the app is desktop-first.
- The exported CSV was validated as text with the expected headers and row counts, but it
  was **not** opened in Microsoft Excel.
- No accessibility audit tool was run (manual landmark/label review only) and no
  cross-browser or performance budgets were measured.
- No pixel comparison against the legacy screenshots was possible: the screenshot files
  were not supplied with this phase (`OQ-09`).

## Conclusion

The mockup starts locally, the whole 16-step workflow works against local mock data, and
every requirement in phase §13 has an automated test that passes. Remaining uncertainty is
business/visual (see `open-questions.md`), not functional.

**Status: `WOM_EVENT_INFO_UI_MOCKUP_READY_FOR_REVIEW`**
