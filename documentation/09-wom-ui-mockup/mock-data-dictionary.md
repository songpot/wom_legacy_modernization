# Mock Data Dictionary

> **All data is synthetic.** Identifiers, timestamps, party ids and messages are generated
> to match the *shape* of the values visible in `legacy/ui/*.png`. Nothing here is an
> extract from the WOM legacy database.

## Location

```
apps/web/src/mocks/
  event-info/events.ts         # 1000 events (generated, seeded)
  event-info/event-history.ts  # per-event history rows (generated)
  event-info/event-classes.ts  # EVENT_CLASS reference codes
  event-info/event-types.ts    # event type names observed in the screenshots
  reference-data.ts            # reference types/codes, profiles, menus, users
  profile-roles.ts             # profile → menu role rows for Security > Profile
apps/web/src/services/
  event-info-service.ts        # search / detail / edit / export adapter
  event-analytics-service.ts   # summary and dashboard aggregations
```

The service keeps a mutable copy of the events so mock edits work without persistence; a
reload restores the seed. Add/edit panels never persist (OQ-31). No API route, no storage,
no fake backend.

## Event dataset

| Property | Value |
| --- | --- |
| Records | 1000 |
| Lot size | 250 (only lot 1 is displayed; navigation was removed) |
| Default page size | 10 |
| Time span | 2026-12-03 00:00:00 +07:00, one event every ~5 s |
| Classes | Queue first, Error every 8th, Process every 13th, Success otherwise |
| Event types | 20 legacy names (see dictionary) |
| History rows | failed events 10, successful 0–12, queue/process 3 |
| Seed | deterministic LCG (`20261203`) |

### Event fields

| Field | Shape / rule |
| --- | --- |
| `normalisedEventId` | `1316637500 + index` |
| `parentNormalisedEventId` | index ≥ 10 and index % 10 = 0 → index − 10, else null |
| `externalFileRecordNr` | every 5th `SR26120300…-00`, otherwise `17500000032…` 17 digits |
| `originalFileRecordNr` | `1`, or the reprocess counter when reprocessed |
| `fileRecordNr` | `<n>.<nn>` e.g. `4.12` |
| `reprocessedCount` | 0, or 1–3 for every 29th event |
| `aPartyId` | 9-digit numeric (`8300xxxxx`) |
| `aPartyNetworkId` | 9-digit numeric, null every 4th |
| `aPartyName` | five sample Thai company names, null every 4th |
| `bPartyId` / `cPartyId` | 9-digit numeric, null every 6th / two out of three |
| `eventStartDate` | ISO instant, seconds precision |
| `processStartDate` / `processEndDate` | a few seconds after the start |
| `replyDate` | after the process end, null every 11th |
| `eventClassCode` | `-2` Queue, `-1` Process, `0` Success, `1` Error |
| `eventTypeCode` | numeric code from the type dictionary |
| `eventSubTypeCode` | STD / URG / BULK, null every 10th |
| `replyClassCode` | `0` success or `1` error, null every 17th |
| `replyMessage` | `SUCCESS0001:Operation is successful` etc. |
| `errorMessageId` | `0` or `1` |
| `errorMessage` | legacy-style failure text for Error events |
| `charge` | plain number (0–500), null every 23rd, zero every 3rd |
| `status` | `FAILED` for Error class, otherwise `SUCCESS` |
| `dataOrigin` | `SYNTHETIC` on every record |

## Dictionaries

**EVENT_CLASS** (from the Reference Code screenshot): Queue `-2`, Process `-1`, Success
`0`, Error `1`, with full names `QUEUE_EVENT`, `PROCESS_EVENT`, `SUCCESS_EVENT`,
`ERROR_EVENT`.

**Event types** (observed names only): SCG SY, SCG UnSubscribe Product, WOM SubActivation,
WOM Notify, HLR List, HLR Login, HLR Logout, HLR First Activation, HLR Activate, HLR Multi
Sim, HLR Change MSISDN, HLR Change IMSI, HLR Terminate By MSISDN, HLR Terminate By IMSI, HLR
Bar 3Province Southern, HLR Bar IR Voice SMS, HLR Suspend L1 -> Suspend L2, HLR Suspend L2 ->
Active, OCS Subscriber Activate, OCS ChangeSubInfo.

## Reference data (`reference-data.ts`)

| Set | Rows | Notes |
| --- | --- | --- |
| Reference types | 13 | Includes `EVENT_CLASS` (id 65, abbreviation `EVENT CLASS`) |
| Reference codes | 4 | The EVENT_CLASS codes from `11.png`/`12.png` |
| Profiles | 6 | Billing, Full Menu, Report, Report Config, Super User, User View Only |
| Menus | 51 | Five top-level rows (Event Info, Base Info, Security, Report, Report Config); Event Info owns the eight entries from `14.png`; filler rows hang under Base Info |
| Users | 48 | Operator Id = row index, first user `789078` with `789078@mail.com`; phones blank |

### User fields

| Field | Shape |
| --- | --- |
| `operatorId` | Row index as text (`0` for `789078`) |
| `userName` / `loginName` | From the screenshot list, then `userNNN` |
| `profile` | One of the six profiles |
| `phoneWork` / `phoneMobile` | Empty in the mock rows |
| `email` | Only the first user has `789078@mail.com` |
| `status` | `Active`, or `Inactive` every 17th row |

## Profile roles (`profile-roles.ts`)

`getProfileRoles(profile)` returns the six rows shown for **Super User** in `21.png`:

| Menu | Level | Permission |
| --- | --- | --- |
| Event Info | 1 | View Insert Update Delete |
| Event | 2 | View Insert Update Delete |
| Event Sumamry | 2 | View Insert Update Delete |
| Event Dashboard | 2 | View Insert Update Delete |
| Event Dashboard By System | 2 | View Insert Update Delete |
| SY | 2 | View Insert Update Delete |

The same shape is reused for every profile (only the Super User screenshot was supplied).
The role panel offers 13 menu options and the four permissions as checkboxes.

## Aggregations

- **Summary**: group filtered events by (class, type) → `Total`.
- **Dashboard**: group filtered events by type → queue/process/success/error counts.
- **By system**: system is derived from the event-type prefix (HLR / OCS / SCG / WOM,
  default WOM); UDM/IMS/PCF therefore stay at 0 (OQ-21).
- Quick ranges use the newest mock event as "now".

## Formats

- Dates are stored as ISO instants with `+07:00` and rendered with dayjs `buddhistEra`
  (`BBBB`), so 2026 shows as 2569, with seconds and 24-hour time.
- Exports are UTF-8 CSV with BOM and CRLF:
  `event-info-export-YYYYMMDD-HHmm.csv`, `event-info-detail-<id>-…csv`,
  `event-summary-…csv`, `event-dashboard-…csv`, `event-dashboard-by-system-…csv`,
  `user-info-…csv`.
