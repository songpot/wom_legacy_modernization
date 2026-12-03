# Event Info — Field Inventory

All labels below are preserved verbatim from the phase specification (legacy labels).
Types describe the mockup only. Formatting: `DD/MM/BBBB HH:mm`, Buddhist Era year,
24-hour clock, Asia/Bangkok presentation.

## 1. Search fields (Event Search panel)

| # | Label | Control | Filter behaviour | Empty value |
| --- | --- | --- | --- | --- |
| 1 | Normalised Event Id | Text input | Case-insensitive partial match | No filter |
| 2 | Parent Normalised Event Id | Text input | Case-insensitive partial match; events without a parent never match | No filter |
| 3 | External File Record Nr | Text input | Case-insensitive partial match | No filter |
| 4 | A Party Id | Text input | Case-insensitive partial match | No filter |
| 5 | From Event Date | DateTime picker | `Event Start Date` ≥ value (inclusive) | No lower bound |
| 6 | To Event Date | DateTime picker | `Event Start Date` ≤ value (inclusive); must be ≥ `From Event Date` | No upper bound |
| 7 | Event Class Code | Dropdown (`code — name`) | Exact code match | All classes |
| 8 | Event Type Code | Dropdown (`code — name`) | Exact code match | All types |

Search is applied only when `Search` is pressed. `Reset` clears all eight fields, removes
sorting and returns to lot 1 / page 1. No additional search conditions exist.

## 2. Results grid columns

| # | Column | Underlying field | Format | Sortable |
| --- | --- | --- | --- | --- |
| 1 | External File Record Nr | `externalFileRecordNr` | Monospace digits, not truncated | Yes |
| 2 | A Party Id | `aPartyId` | Monospace | Yes |
| 3 | B Party Id | `bPartyId` | Monospace; `—` when absent | Yes |
| 4 | C Party Id | `cPartyId` | Monospace; `—` when absent | Yes |
| 5 | Event Start Date | `eventStartDate` | `DD/MM/BBBB HH:mm` | Yes (chronological) |
| 6 | Event Class | `eventClassCode` | Dictionary name; code in tooltip | Yes |
| 7 | Event Type | `eventTypeCode` | Dictionary name; code in tooltip | Yes |
| 8 | Charge | `charge` | 2 decimals, right-aligned; `—` when null; `0.00` preserved | Yes (numeric) |
| 9 | Edit | — | Row action opening Event Detail | No |

`Normalised Event Id` is **not** a grid column (it is not in the legacy grid definition);
it remains searchable and is shown in the detail screen.

## 3. Event Detail fields

### Event Identity
| Label | Type | Mock-editable |
| --- | --- | --- |
| Normalised Event Id | string | No |
| Parent Normalised Event Id | string \| null | No |
| External File Record Nr | string | No |
| Original File Record Nr | string \| null | No |
| File Record Nr | string | No |
| Reprocessed Count | integer ≥ 0 | Yes |

### Party
| Label | Type | Mock-editable |
| --- | --- | --- |
| A Party Id | string | No |
| A Party Network Id | string \| null | No |
| A Party Name | string \| null | Yes |

### Event Dates
| Label | Type | Mock-editable |
| --- | --- | --- |
| Event Start Date | instant \| null | No |
| Process Start Date | instant \| null | No |
| Process End Date | instant \| null | No |
| Reply Date | instant \| null | No |

### Classification
| Label | Type | Mock-editable |
| --- | --- | --- |
| Event Class Code | string (dictionary) | No |
| Event Type Code | string (dictionary) | No |
| Event Sub Type Code | string \| null | No |
| Reply Class Code | string \| null | No |

### Reply and Error
| Label | Type | Mock-editable |
| --- | --- | --- |
| Reply Message | string \| null | Yes |
| Error Message ID | string \| null | No |
| Error Message | string \| null | Yes |

Absent values render as `—`. A zero `Reprocessed Count`/`Charge` is never rendered as `—`.

## 4. Event History columns

| # | Column | Notes |
| --- | --- | --- |
| 1 | Id | Synthetic history identifier `EH-<event>-<n>` |
| 2 | Event Start Date | Buddhist Era date/time |
| 3 | Event Class | Dictionary name |
| 4 | Event Type | Dictionary name |
| 5 | Error Message | Red text for failures, `—` otherwise |

## 5. Fields deliberately not added

No field was added beyond the lists above. Dashes, currency symbols, status badges inside
the grid and derived totals were left out because the legacy definitions were not supplied.
