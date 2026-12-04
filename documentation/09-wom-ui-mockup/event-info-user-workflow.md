# Event Info — User Workflow

## Login → event search → detail → back

| # | Step | Behaviour |
| --- | --- | --- |
| 1 | Open the application | `/` redirects to `/login` (Realtime PROV) |
| 2 | Sign in | Any user/password; `Login` opens `/event-info/event` (no session, no guard) |
| 3 | Enter criteria | Eight legacy fields; dates in Buddhist Era |
| 4 | Press Search | Validates the date range, filters the local dataset |
| 5 | Read results | `Lot 1` bar, `แสดงข้อมูล` counter, cyan grid, 10 rows per page |
| 6 | Change page size | 10 / 25 / 50 / 100 in the grid toolbar |
| 7 | Page inside the lot | หน้าแรก / ก่อนหน้า / page numbers / ถัดไป / หน้าสุดท้าย |
| 8 | Filter the visible grid | `ค้นหา:` box above the grid filters the loaded lot instantly |
| 9 | Sort | Click a sortable header; click again reverses; the comparator includes derived labels |
| 10 | Export | `export to Excel` downloads a mock CSV of **all** filtered events |
| 11 | Open a record | Icon **Edit** in the row → full-page **Event Detail** |
| 12 | Review the record | 20 fields in the legacy order, plus the Event History grid |
| 13 | Edit mock fields | Reprocessed Count, A Party Name, Reply Message, Error Message persist for the session |
| 14 | Use the class actions | Error: `ReOrder`, `Go Next Step`; Success: `Recallback` (placeholders) |
| 15 | Save | `Save` acknowledges the mock edits; `Cancel` returns to the list |
| 16 | Export the record | `export to Excel` downloads the detail + history as CSV |
| 17 | Reset | Clears all filters and returns the full 1000-record set |

There is no lot navigation any more: the search panel shows Search / Reset / export only and
the grid always displays the first lot (250 records).

## State model

```
criteria ──────────┐
revision (edits) ──┴─→ filterEvents() → first 250 rows → LegacyTable (paging/sort/quick search)

detailEventId ─→ getEventById() + getEventHistory() → EventDetailView (footer by class)
```

- Filters apply only on **Search**; typing does not disturb loaded results.
- `Cancel` on the detail page only clears `detailEventId`.
- Mock edits call `updateMockEvent()` and bump `revision`; reload restores the seed.

## Base Info / Security add and edit

| Screen | Flow |
| --- | --- |
| Reference Type | `Add` → empty panel (Type Label, Abbreviation, Description) → Save/Cancel. `Edit` → same panel prefilled |
| Reference Code | Choose a `Reference Type` (required) → `Add` → panel (Full Name, Short Name, Detail, Child Attribute Code, Enable?) → Save/Close. `Edit` → prefilled panel. Without a Reference Type, Add shows a warning instead of the panel |
| Profile | `Add` → profile panel with Profile Name, Description and an empty role grid → `Add` opens the role panel (Menu + View/Insert/Update/Delete checkboxes) → Save adds the row to the grid. `Edit` → profile prefilled with six role rows; each row's Edit reopens the role panel; Delete removes the row locally |
| Menu | `Add` → panel with the next Menu ID, Menu Name, Description, URL, Level, Order, System, Show Flag, Parent Menu → `บันทึก`/`ยกเลิก`. `Edit` → Menu ID disabled, values prefilled. A green ⊕ on a top-level row expands its child menus in a nested grid; ⊖ collapses |
| User | `Add` → panel with Operator Id (disabled), User Name, Login Name, Profile, phones, e-mail, Status → Save/Cancel. `Edit` → prefilled. `Change Password` → password + confirm panel; mismatched values are rejected |

All Save buttons validate only the visible required fields and then show a mock notice —
nothing is written and the grids do not change (OQ-31).

## Validation performed by the mockup

- `To Event Date` < `From Event Date` → inline message and no search.
- Reference Type required before Reference Code `Add`.
- Reference Type form: Type Label and Abbreviation required.
- Reference Code form: Full Name and Short Name required.
- Profile form: Profile Name required.
- Menu form: Menu Name, URL and Level required.
- User form: User Name and Login Name required.
- Change Password: both fields required and must match.

## Empty and loading states

| Situation | Behaviour |
| --- | --- |
| No matching records | `ไม่พบข้อมูล` inside the grid, export disabled |
| Event without history | `ไม่พบข้อมูล Event History` |
| Empty profile role grid | `ไม่พบข้อมูลที่ต้องการ` |
| Missing optional value | `—` in muted grey; zeros are preserved |

## Lots

The legacy lot size is unknown (OQ-03). The mock dataset keeps 250 records per lot, but the
navigation buttons were removed from the screen, so only lot 1 is ever shown. Sorting and
quick search apply to the loaded lot only.
