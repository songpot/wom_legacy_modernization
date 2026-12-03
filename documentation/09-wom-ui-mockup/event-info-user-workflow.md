# Event Info — User Workflow

The required workflow and how the mockup implements it. All state is local React state
over an in-memory mock store.

| # | Step | Implementation |
| --- | --- | --- |
| 1 | Open Event Info | Top navigation **Event Info** → submenu → **Event**; `/` redirects here |
| 2 | Select Event | Menu selection loads `/event-info/event` with the search workspace |
| 3 | Enter search criteria | Eight fields; dates use the Buddhist Era picker |
| 4 | Click Search | Validates the date range, applies filters, resets to lot 1 / page 1 |
| 5 | View filtered results | Grid shows the filtered set with total count and lot summary |
| 6 | Change page size | Selector 10 / 25 / 50 / 100; page resets to 1 |
| 7 | Navigate result pages | Pagination inside the current lot; the lot stays selected |
| 8 | Navigate lots | **Previous Lot** / **Next Lot** move 100 records at a time; disabled at the ends |
| 9 | Sort columns | Click a sortable header; third state clears sorting; page resets to 1 |
| 10 | Export filtered results | `Export to Excel` downloads a mock CSV of **all** filtered rows |
| 11 | Click Edit on a row | Row action opens Event Detail for that exact record |
| 12 | View Event Detail | Modal shows the record's values grouped in five sections |
| 13 | Review Event History | History grid under the detail sections; empty state when none exist |
| 14 | Modify mock editable fields | `Reprocessed Count`, `A Party Name`, `Reply Message`, `Error Message` |
| 15 | Cancel and return | `Cancel` closes the modal; search criteria, lot, page, sorting and rows are unchanged |
| 16 | Reset search criteria | `Reset` clears fields and sorting, restores the full 243-record result set |

## State model

```
criteria (applied filters) ─┐
lot, page, pageSize ────────┼─→ searchEvents() ─→ result {rows, total, lotCount, …}
sortField, sortOrder ───────┘
detailEventId ──→ getEventById() + getEventHistory()
revision (bump after a mock edit) ──→ forces re-query
```

- Filters are only applied on **Search**, so typing does not disturb the current results.
- `Cancel` only closes the detail modal; everything else is preserved by design.
- Mock edits go through `updateMockEvent()` and bump `revision`, so the grid and the next
  detail opening show the new values. Reloading the page restores the seed data.
- Export uses `filterEvents(criteria, sortField, sortOrder)`, i.e. the full filtered set,
  not just the visible page. Documented assumption (`OQ-04`).

## Validation

- `To Event Date` earlier than `From Event Date` shows
  "To Event Date must be on or after From Event Date" and blocks nothing else.
- Changing `From Event Date` re-validates `To Event Date` immediately.
- No other validation exists: numeric formats, lengths and business rules are unconfirmed
  and therefore not enforced.

## Lots and pagination

The legacy lot size is unknown. The mockup uses **100 records per lot** and paginates
inside the current lot (`OQ-03`). With page sizes 10/25/50/100 the lot boundary is always
a page boundary, so navigation never splits a page across lots.

## Error and empty states

| Situation | Behaviour |
| --- | --- |
| No matching records | Empty-state text, total 0, export disabled |
| Event with no history | "No Event History records for this event." |
| Missing optional value | `—` placeholder, never a zero or empty string |
| Absent mock record | Detail modal does not render |
