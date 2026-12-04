# Event Info — Field Inventory

Labels are reproduced verbatim from the legacy screens. Display format:
`DD/MM/BBBB HH:mm:ss` (Buddhist Era, 24-hour, Asia/Bangkok).

## 1. Login (`27.png`)

| Field | Control | Behaviour |
| --- | --- | --- |
| user | Text | Free text; not validated |
| password | Password | Masked; not validated |
| Login | Button | Navigates to `/event-info/event` |

## 2. Event Search fields

| # | Label | Control | Filter behaviour |
| --- | --- | --- | --- |
| 1 | Normalised Event Id | Text | Case-insensitive partial match |
| 2 | Parent Normalised Event Id | Text | Case-insensitive partial match |
| 3 | External File Record Nr | Text | Case-insensitive partial match (matches both `SR…` and numeric ids) |
| 4 | A Party Id | Text | Case-insensitive partial match |
| 5 | From Event Date | DateTime | `Event Start Date` ≥ value |
| 6 | To Event Date | DateTime | `Event Start Date` ≤ value; must be ≥ From |
| 7 | Event Class Code | Dropdown | Exact code: Queue `-2`, Process `-1`, Success `0`, Error `1` |
| 8 | Event Type Code | Searchable dropdown | Exact code, 20 legacy type names |

Action row: `Search`, `Reset`, `export to Excel`. Previous Lot / Next Lot are no longer
rendered.

## 3. Results grid

| # | Column | Source field | Format | Sort |
| --- | --- | --- | --- | --- |
| 1 | External File Record Nr | `externalFileRecordNr` | `SR…-00` or 17-digit numeric, monospace | Text |
| 2 | A Party Id | `aPartyId` | 9-digit numeric | Text |
| 3 | B Party Id | `bPartyId` | `—` when absent | Text |
| 4 | C Party Id | `cPartyId` | `—` when absent | Text |
| 5 | Event Start Date | `eventStartDate` | `DD/MM/BBBB HH:mm:ss` | Chronological |
| 6 | Event Class | `eventClassCode` | Queue / Process / Success / Error | Name |
| 7 | Event Type | `eventTypeCode` | Legacy type name | Name |
| 8 | Charge | `charge` | Plain number, right aligned; `—` when null; `0` preserved | Numeric |
| 9 | Edit | — | Icon button opening Event Detail | — |

## 4. Event Detail fields

| # | Label | Control | Mock-editable |
| --- | --- | --- | --- |
| 1 | Normalised Event Id | Read-only input | No |
| 2 | Parent Normalised Event Id | Read-only input | No |
| 3 | External File Record Nr | Read-only input | No |
| 4 | Original File Record Nr | Read-only input | No |
| 5 | File Record Nr | Read-only input | No |
| 6 | Reprocessed Count | Number input | **Yes** |
| 7 | A Party Id | Read-only input | No |
| 8 | A Party Network Id | Read-only input | No |
| 9 | A Party Name | Text input | **Yes** |
| 10 | Event Start Date | Read-only input | No |
| 11 | Process Start Date | Read-only input | No |
| 12 | Process End Date | Read-only input | No |
| 13 | Reply Date | Read-only input | No |
| 14 | Event Class Code | Disabled dropdown | No |
| 15 | Event Type Code | Disabled dropdown | No |
| 16 | Event Sub Type Code | Read-only input | No |
| 17 | Reply Class Code | Disabled dropdown | No |
| 18 | Reply Message | Text input | **Yes** |
| 19 | Error Message ID | Read-only input | No |
| 20 | Error Message | Text input | **Yes** |

Footer actions depend on the event class:

| Class | Buttons |
| --- | --- |
| Error (`1`) | Save, Cancel, ReOrder, Go Next Step, export to Excel |
| Success (`0`) | Save, Cancel, Recallback, export to Excel |
| Queue (`-2`) / Process (`-1`) | Save, Cancel, export to Excel |

`Grep` is not rendered anywhere.

## 5. Event History grid

| # | Column | Notes |
| --- | --- | --- |
| 1 | Id | Sequence within the event (`0..n`) |
| 2 | Event Start Date | `DD/MM/BBBB HH:mm:ss` |
| 3 | Event Class | Class of the parent event |
| 4 | Event Type | Rotating legacy type |
| 5 | Error Message | Message text, `—` when empty |

## 6. Summary and dashboard fields

| Screen | Fields | Grid |
| --- | --- | --- |
| Event Summary | External File Record Nr, A Party Id, From/To Event Date, Event Source, Event Class Code, Event Type Code | Event Class, Event Type, Total |
| Event Dashboard | From/To Event Date, Event Class Code, System | Event Type, Queue, Process, Success, Error |
| Event Dashboard By System | From/To Event Date | System, Queue, Process, Success, Error |
| SY Info | A Party Id | — (action only) |

## 7. Reference Type form fields (`16.png`, `17.png`)

| Label | Control | Required |
| --- | --- | --- |
| Type Label | Text | Yes |
| Abbreviation | Text | Yes |
| Description | Text | Yes |

Type Id and Last Modified are assigned by the (non-existent) backend and are not editable.

## 8. Reference Code form fields (`18.png`, `19.png`)

| Label | Control | Required |
| --- | --- | --- |
| Full Name | Text | Yes |
| Short Name | Text | Yes |
| Detail | Textarea | No |
| Child Attribute Code | Text | No |
| Enable? | Select Enable / Disable | No (defaults to `Disable`) |

Reference Type is inherited from the screen filter and must be chosen before `Add`.

## 9. Profile form fields (`20.png`, `21.png`, `22.png`)

| Field | Control | Notes |
| --- | --- | --- |
| Profile Name | Text (required) | — |
| Description | Text | — |
| Role grid | Menu, Level, Permission, Edit, Delete | Empty for Add; six rows for Edit |
| Role form — Menu | Select (13 menus) | Defaults to `Event Info` |
| Role form — Permission | Checkboxes View / Insert / Update / Delete | All checked by default |

## 10. Menu form fields (`29.png`, `30.png`)

| Label | Control | Notes |
| --- | --- | --- |
| Menu ID | Text | Prefilled with the next id for Add; disabled for Edit |
| Menu Name | Text (required) | — |
| Description | Text | — |
| URL | Text (required) | — |
| Level | Text (required) | — |
| Order | Text | — |
| System | Select RTC WOM / RTC Credit | `-- เลือก --` placeholder |
| Show Flag | Select Show / Hide | `-- เลือก --` placeholder |
| Parent Menu | Select of top-level menus | `-- เลือก --` placeholder |

## 11. User form fields (`23.png`, `24.png`, `25.png`)

| Label | Control | Notes |
| --- | --- | --- |
| Operator Id | Text | Disabled, empty for Add |
| User Name | Text (required) | — |
| Login Name | Text (required) | — |
| Profile | Select (mock profiles) | — |
| โทรศัพท์ (ที่ทำงาน) | Text | — |
| โทรศัพท์ (มือถือ) | Text | — |
| e-mail | Text | — |
| Status | Select ใช้งาน / ไม่ใช้งาน | `-- เลือก --` placeholder |
| password | Password | Required on Change Password |
| comfirm password | Password | Required; must equal password (legacy spelling kept) |

## 12. Base Info / Security grids

| Screen | Filters | Grid columns |
| --- | --- | --- |
| Reference Type | Reference Type | No, Type Id, Type Label, Abbreviation, Description, Last Modified, Edit |
| Reference Code | Reference Type, Reference Code | No, Full Name, Short Name, Detail, Reference Type, Reference Code, Last Modified, Enable?, Edit |
| Profile | Profile | Profile, Description, Last Modified, Edit |
| Menu | System, Level, Menu | Menu ID, Menu Name, Description, URL, Level, Order, System, Parent Menu, Last Modified, แก้ไข, ลบ |
| User | User Name, Profile | User Name, Login Name, Profile, Status, Edit, Change Password |

No field was added beyond the screenshot material.
