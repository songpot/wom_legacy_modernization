# Open Questions — Event Info UI Mockup

> **อัปเดตหลังผสาน backend:** บางข้อถูกตอบโดยการ implement จริงแล้ว (เช่น OQ-06 ยืนยัน
> `EVENT_CLASS` `-2/-1/0/1`, OQ-10 class มาจาก `event_class_code`) — คำถามที่ยังไม่มี
> คำตอบด้านล่างถูกยกไปบันทึกเป็น `BACKEND-CLR-*` ที่
> [`../10-wom-backend/09-need-clarification.md`](../10-wom-backend/09-need-clarification.md)

Updated after the latest batch of screenshots (`16`–`25`, `27`–`30`) and the change request.
Resolved items are kept for traceability.

## Resolved by the screenshots / latest request

| ID | Question | Answer |
| --- | --- | --- |
| OQ-01 | What is the green button on Event Detail? | It was **Grep**; the button is now removed from every Event Detail. |
| OQ-06 | What are the Event Class codes? | `EVENT_CLASS`: Queue `-2`, Process `-1`, Success `0`, Error `1`. |
| OQ-09 | Missing reference screenshots | 29 screenshots exist in `legacy/ui` (1–25, 27–30; 26 absent). |
| OQ-13 | Is the detail a page or a modal? | A full page (`Event Detail`). |
| OQ-02 | Lot navigation buttons | Removed from the search screen; only the `Lot 1` bar remains. |

## Still open

| ID | Area | Question | Current mockup behaviour |
| --- | --- | --- | --- |
| OQ-03 | Lots | Real lot size; what `Lot 1` means now that the buttons are gone. | 250 records per lot, only lot 1 displayed |
| OQ-04 | Export | Real `.xlsx`? Page, lot or all filtered rows? | UTF-8 CSV of all filtered rows |
| OQ-05 | SY | What do `SY Info` / `FIX SY` actually do? | Mock screen + mock action message |
| OQ-07 | Editing | Which detail fields are editable and what rules apply? | Reprocessed Count, A Party Name, Reply Message, Error Message |
| OQ-08 | Environment | What does PROV/SIT/UAT/DEV switch, and what is the real list? | Inert selector |
| OQ-10 | Status | Is success/failure stored or derived from class/error? | Derived from Event Class (`1` = Error) |
| OQ-11 | Charge | Currency, decimals, negative values. | Plain number, 2-decimal maximum, no negatives |
| OQ-12 | Dates | Storage timezone and whether seconds are always shown. | Instants with +07:00, seconds displayed |
| OQ-14 | Paging default | Default page size and whether it persists per user. | 10 rows, resets on reload |
| OQ-15 | Search semantics | Exact, wildcard or partial text match; case sensitivity. | Case-insensitive partial |
| OQ-16 | Sorting | Which columns are sortable in the legacy app and the default order. | All data columns, unsorted initially |
| OQ-17 | Event history | Source of history rows and typical volume. | Synthetic 0–12 rows tied to the event |
| OQ-18 | Parent relationship | What defines a parent event, and should the UI drill into it? | Parent id displayed only |
| OQ-20 | Dashboard ranges | Do Last 3 Hours / Previous Day / Last Week use the server clock and which timezone? | Ranges relative to the newest mock event |
| OQ-21 | Systems | How is a "System" derived — event type, downstream queue or config? | Event-type prefix; UDM/IMS/PCF stay zero |
| OQ-22 | Summary grouping | Is `Total` a count of events or an aggregate of another measure? | Count of matching events per class × type |
| OQ-23 | Event Source | What values does the Event Source filter accept? | Free text against system + external record id |
| OQ-25 | Auto Refresh | Real refresh interval and whether it keeps paging/sorting. | 10 s re-query, paging reset |
| OQ-26 | Menus | Are Customer and Payment still part of this application? | Not implemented; only Event Info / Base Info / Security |
| OQ-27 | Enable? column | Meaning of `Enable?` in Reference Code (ทำงาน / ไม่ทำงาน). | Thai status text only |
| OQ-28 | ReOrder / Go Next Step | What do the two Error-only buttons do (reprocess? move the event to the next step?) and who may use them? | Placeholder buttons with an explanatory message |
| OQ-29 | Recallback | What does the Success-only `Recallback` button do? Confirmation, target system, result handling? | Placeholder button with an explanatory message |
| OQ-30 | Login / session | Real authentication source, password policy, session timeout, logout behaviour and role-based menu visibility. | Any credentials open Event Search; the header `Logout` button returns to `/login`; no session or guard |
| OQ-31 | Add / Edit / Delete | Real persistence, validation rules, duplicate checks, audit trail and permission checks for the new panels. | Save validates obvious required fields then shows a mock notice; grids unchanged |
| OQ-32 | Menu tree | Allowed depth, how Parent Menu restricts Level, and what Show Flag/Order control. | Two levels shown; Parent Menu lists top-level menus only |
| OQ-33 | Profile roles | Whether Level and Permission come from the menu tree, and the exact permission set. | Six role rows per profile, Menu + View/Insert/Update/Delete |
| OQ-34 | Change Password | Current-password verification, complexity rules and forced rotation. | Both fields required; mismatch rejected; nothing stored |
| OQ-35 | Login background | The legacy login uses a world-map image; no asset was supplied. | CSS gradient approximation |
