# Event Info — Screen Inventory

Provenance key:

- **S** — element named in the supplied phase specification / reference screenshots description.
- **L** — legacy naming preserved verbatim (menu names, field labels).
- **A** — assumption made for the mockup (recorded in `open-questions.md`).

## 1. Application shell (all screens)

| Element | Description | Source |
| --- | --- | --- |
| Blue header bar with WOM mark | Identity block, deep-blue gradient `#0b3a6f → #082b54`, 3px accent border | S, A (exact colours) |
| Brand text "Event Info" + "Legacy Modernization · UI Mockup" | Context label | A |
| Main navigation: **Event Info / Base Info / Security** | Horizontal menu with dropdown submenus | S, L |
| Event Info submenu: Event, Event Summary, Event Dashboard, Event Dashboard By System, SY | Preserved menu names and order | S, L |
| Environment selector (`PROV`) | Mock selector; options PROV / SIT / UAT / DEV, none connected | S, A (option list) |
| User chip `MOCK operator` | Static mock identity — no authentication exists | S, A |
| Breadcrumb `Event Info / Event` | Navigation context | A |
| Page title | Blue page heading per screen | S |
| Footer note | States that only synthetic data is used | A |

`Base Info` and `Security` are top-level navigation entries that lead to clearly marked
placeholder screens; no business behaviour is invented for them.

## 2. Event Info > Event — Event Search (`/event-info/event`)

### 2.1 Event Search panel

| Element | Description | Source |
| --- | --- | --- |
| Panel with blue section header "Event Search" | Legacy-style panel header | S |
| Eight search fields | Labels exactly as specified (see field inventory) | S, L |
| 4-column responsive grid | 4 / 2 / 1 columns at ≥1180 / ≥720 / smaller widths | S |
| Labels above fields | Ant Design vertical form layout | S |
| DateTime pickers for `From Event Date` / `To Event Date` | 24-hour time, Buddhist Era display | S |
| Dropdowns for `Event Class Code` / `Event Type Code` | Populated from local dictionaries | S |
| Buttons `Reset`, `Search` | Right-aligned panel footer | S |
| Inline validation | `To Event Date` must be on or after `From Event Date` | S |

### 2.2 Event Search Results panel

| Element | Description | Source |
| --- | --- | --- |
| Section header "Event Search Results" | Blue header | S |
| Synthetic-data note and total record count | "Synthetic mock data · Total records: 243" | S |
| `Previous Lot` / `Next Lot` | Lot navigation with disabled bounds | S |
| Lot summary | `Lot 1 of 3 · records 1–25 · 100 in this lot · 243 matching` | S, A (wording) |
| `Export to Excel` | Mock CSV download of the whole filtered set | S, A (file format) |
| Data grid, 9 columns | See field inventory | S, L |
| Sortable columns | Click header to sort asc/desc; unsorted on load | S |
| Page size selector | 10 / 25 / 50 / 100 | S |
| Pagination | Scoped to the current lot; page resets on new search or sort | S, A |
| Alternating row backgrounds | `#f5f8fc` on even rows | S |
| Horizontal scroll | Table scrolls below ~1130px of column width | S |
| Row `Edit` action | Opens Event Detail for that record | S |
| Empty state | "No events match the search criteria." and disabled export | S |

Deleted / not implemented on purpose: any additional search field, bulk action,
column chooser, saved searches, drill-down links or charts.

## 3. Event Detail (modal over the results)

| Element | Description | Source |
| --- | --- | --- |
| Modal title `Event Detail — <Normalised Event Id>` with status tag | FAILED / SUCCESS tag | S, A (tag) |
| Info banner | Mock editing is session-only | A |
| Section **Event Identity** | 6 fields | S (fields), A (grouping) |
| Section **Party** | 3 fields | S, A |
| Section **Event Dates** | 4 fields | S, A |
| Section **Classification** | 4 fields | S, A |
| Section **Reply and Error** | 3 fields | S, A |
| Section **Event History** | 5-column grid | S, L |
| Footer `Cancel` | Closes the modal, returns to the previous result state | S |
| Footer `Export to Excel` | Mock CSV of the detail + history | S, A (format) |
| Footer `Apply mock edits` | Applies session-only edits | A |
| Footer green `Action (label TBC)` | Undocumented green button, marked as placeholder | S, A (label) |

Four fields are mock-editable: `Reprocessed Count`, `A Party Name`, `Reply Message`,
`Error Message`. Every other detail field is read-only, because no update rules were
confirmed (`OQ-07`).

## 4. Placeholder screens

| Route | Title | Note shown |
| --- | --- | --- |
| `/event-info/event-summary` | Event Summary | No behaviour supplied for this phase |
| `/event-info/event-dashboard` | Event Dashboard | No behaviour supplied |
| `/event-info/event-dashboard-by-system` | Event Dashboard By System | No behaviour supplied |
| `/event-info/sy` | SY | Menu meaning unknown (`OQ-05`) |
| `/base-info` | Base Info | Top-level placeholder only |
| `/security` | Security | Top-level placeholder only |

Placeholders use the same shell, a blue header with a `PLACEHOLDER` tag and an Ant Design
warning alert. They contain no invented data or controls.

## 5. Screens not in scope

Credit Management, Event Summary/Dashboard content, Base Info and Security screens,
authentication, and any real environment switch.
