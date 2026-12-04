# Event Info — Screen Inventory

Reference key: `legacy/ui/<n>.png` are the screenshots supplied for this phase.

## 1. Login (`27.png`)

| Element | Implementation |
| --- | --- |
| White page, centred card near the top | 448px card, 60px top padding |
| `Realtime PROV` cyan title bar | `#00a1cf`, white semibold text |
| Blue map-style background | CSS radial/linear gradients (no supplied image asset) |
| `user` / `password` inputs | Full-width white inputs, `password` masked |
| `Login` button | Light-blue `#5bc0de`; opens `/event-info/event` (no validation, no session) |

`/` now redirects to `/login`.

## 2. Application shell (all screens after login)

| Element | Implementation | Reference |
| --- | --- | --- |
| Blue gradient header with white **WOM** mark | CSS gradient `#1a72c9 → #1257a8`, italic bold mark | 2, 6–25, 28–30 |
| Menus `Event Info ▾ Base Info ▾ Security ▾` | Ant Design horizontal menu with dropdown submenus | 2, 6–25 |
| `PROV ▾` selector, right aligned | Inert selector (PROV/SIT/UAT/DEV), white text | 2, 6–25 |
| `Logout` red-outlined button | Next to the selector; navigates to `/login` (no session to clear) | — |
| Cyan section bar per panel | `#00a1cf`, white semibold title | all |
| Breadcrumb + footer note | Small breadcrumb, footer marks the mockup as synthetic | — |

## 3. Event Info > Event — Event Search (`2.png`, `3.png`)

| Element | Implementation |
| --- | --- |
| Panel `Event Search` | Cyan header, white body |
| 8 fields in a 4-column grid | Normalised Event Id, Parent Normalised Event Id, External File Record Nr, A Party Id, From Event Date, To Event Date, Event Class Code, Event Type Code |
| Date/time pickers | `DD/MM/BBBB HH:mm:ss`, 24-hour, Buddhist Era |
| Class/Type dropdowns | Event Class = Queue/Process/Success/Error; Event Type = 20 legacy names |
| Action row | `Search` (green), `Reset` (orange), `export to Excel` (blue) — **no Previous/Next Lot** |
| `Lot 1` bar | Cyan bar above the grid, with a synthetic-data note on the right |
| Grid toolbar | `แสดงข้อมูล [10] ต่อหน้า จากทั้งหมด 250 รายการ` + right-aligned `ค้นหา:` box |
| 9-column grid | External File Record Nr, A Party Id, B Party Id, C Party Id, Event Start Date, Event Class, Event Type, Charge, Edit |
| Header | Cyan, bold, white, sortable columns with sort carets |
| Rows | Compact, alternating `#eaf7fd`, icon-only edit button |
| Pager | `แสดงข้อมูล 1 ถึง 10 จากทั้งหมด 250 รายการ` with หน้าแรก / ก่อนหน้า / 1 2 3 4 5 / ถัดไป / หน้าสุดท้าย |

Lot navigation is gone from the panel; the screen keeps the legacy `Lot 1` results bar and
only loads the first 250 matching records.

## 4. Event Detail (`4.png`, `5.png`, `28.png`) — full page

| Element | Implementation |
| --- | --- |
| Cyan bar `Event Detail` | With the normalised event id on the right |
| 20 label/input rows | Labels left (bold), legacy-style text boxes right |
| Event Class / Event Type / Reply Class | Disabled dropdowns (values read from the record) |
| Event History grid | Toolbar (page size, counter, quick search), cyan header, Thai pager |
| Footer — every class | `Save` (cyan), `Cancel` (orange), `export to Excel` (blue) |
| Footer — Error class (`28.png`) | adds `ReOrder` (red) and `Go Next Step` (green) |
| Footer — Success class | adds `Recallback` (green) |
| Grep | **Removed** from all Event Detail pages |
| Editable fields | Reprocessed Count, A Party Name, Reply Message, Error Message (mock only) |

`ReOrder`, `Go Next Step` and `Recallback` are placeholders that state their behaviour is
undocumented (OQ-28, OQ-29).

## 5. Event Summary (`6.png`)

- Panel `Normalised Event Summary Search`: External File Record Nr, A Party Id, From/To
  Event Date, Event Source, Event Class Code, Event Type Code; `Search`, `Reset`,
  `export to Excel`.
- Grid `Event Class | Event Type | Total`, sortable, aggregated from the same mock events.

## 6. Event Dashboard (`7.png`)

- Panel `Event Dashboard Search`: From/To Event Date, Event Class Code, System.
- Actions: `Search`, `Last 3 Hours`, `Previous Day`, `Last Week`, `Reset`, `Auto Refresh`,
  `export to Excel`.
- Grid `Event Type | Queue | Process | Success | Error`, counts derived from event classes.
- Quick ranges are relative to the latest mock event, so they always show data.

## 7. Event Dashboard By System (`8.png`)

- Same date filters and quick ranges (no System filter, no Auto Refresh).
- Grid `System | Queue | Process | Success | Error` for WOM, HLR, OCS, SCG, UDM, IMS, PCF.

## 8. SY Info (`9.png`)

- `A Party Id` field and `FIX SY` (green) button; the result line states that no SY service
  is connected.

## 9. Base Info > Reference Type (`10.png`, `16.png`, `17.png`)

| Element | Implementation |
| --- | --- |
| Search panel | `Reference Type` input, `Search`, `Add` |
| Grid | No, Type Id, Type Label, Abbreviation, Description, Last Modified, Edit (13 rows) |
| Add panel (`16.png`) | Cyan `Reference Type` bar over a dark backdrop; Type Label*, Abbreviation*, Description*; `Save` (cyan) / `Cancel` (red) |
| Edit panel (`17.png`) | Same panel prefilled from the selected row; saving shows a mock notice |

## 10. Base Info > Reference Code (`11.png`, `12.png`, `18.png`, `19.png`)

| Element | Implementation |
| --- | --- |
| Search panel | `Reference Type` dropdown (EVENT_CLASS default), `Reference Code` input, `Search`, `Add` |
| Grid | No, Full Name, Short Name, Detail, Reference Type, Reference Code, Last Modified, Enable?, Edit |
| Add prerequisite | Pressing `Add` with no Reference Type shows `กรุณาเลือก Reference Type ก่อนกดปุ่ม Add` and opens nothing |
| Add panel (`18.png`) | Full Name*, Short Name*, Detail (textarea), Child Attribute Code, Enable? (`Disable` default); `Save` (cyan) / `Close` (red) |
| Edit panel (`19.png`) | Prefilled panel; `Save` / `Close` |

## 11. Security > Profile Info (`13.png`, `20.png`, `21.png`, `22.png`)

| Element | Implementation |
| --- | --- |
| Search + grid | `Profile` filter, `Search`, `Add`; Profile, Description, Last Modified, Edit |
| Add panel (`20.png`) | Profile Name*, Description, empty role grid, `Save` / `Add` / `Cancel` |
| Edit panel (`21.png`) | Prefilled profile plus the role grid (Event Info level 1 and its five children level 2, permission `View Insert Update Delete`) with Edit/Delete per row |
| Role panel (`22.png`) | Nested panel without a cyan bar: `Menu` dropdown, `Permission` checkboxes (View/Insert/Update/Delete), `Save` / `Cancel` |

## 12. Security > Menu (`14.png`, `29.png`, `30.png`)

| Element | Implementation |
| --- | --- |
| Search panel | System, Level, Menu; `Search`, `Add` |
| Grid | Menu ID, Menu Name, Description, URL, Level, Order, System, Parent Menu, Last Modified, แก้ไข, ลบ; 51 menus |
| Tree expansion (`14.png`) | Top-level rows carry a green ⊕ / red ⊖ toggle; expanding shows the child menus in a nested grid with the same columns |
| Add panel (`29.png`) | Prefilled next Menu ID, Menu Name*, Description, URL*, Level*, Order, System, Show Flag, Parent Menu; `บันทึก` (cyan) / `ยกเลิก` (red) |
| Edit panel (`30.png`) | Menu ID disabled, all other fields prefilled; `บันทึก` / `ยกเลิก` |

## 13. Security > User Info (`15.png`, `23.png`, `24.png`, `25.png`)

| Element | Implementation |
| --- | --- |
| Search panel | `User Name`, `Profile`, `Search`, `Add`, `export to Excel` |
| Grid | User Name, Login Name, Profile, Status, Edit, Change Password |
| Add panel (`23.png`) | Operator Id (disabled), User Name*, Login Name*, Profile, โทรศัพท์ (ที่ทำงาน), โทรศัพท์ (มือถือ), e-mail, Status (`-- เลือก --`); `Save` / `Cancel` |
| Edit panel (`24.png`) | Prefilled with the user's values and `ใช้งาน` status |
| Change Password (`25.png`) | Operator Id (disabled), User Name, Login Name, password*, comfirm password*; `Save` / `Cancel`; mismatch is rejected |

## 14. Out of scope

Credit Management, legacy "Customer" and "Payment" menu entries (visible in the Menu screen
but not part of the supplied Event Info screens), real authentication/session, real SY, and
any backend or database integration.
