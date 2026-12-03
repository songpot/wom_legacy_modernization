# Mock Data Dictionary

> **All data in this phase is synthetic.** It is generated deterministically at module
> load and does not represent WOM production records, nor any extract from the legacy
> database. Fields were named after the legacy screens only.

## Location

```
apps/web/src/mocks/event-info/
  events.ts          # 243 synthetic events (generated)
  event-history.ts   # Event History per event (generated)
  event-classes.ts   # placeholder Event Class dictionary
  event-types.ts     # placeholder Event Type dictionary
apps/web/src/services/event-info-service.ts   # search / detail / update / export adapter
```

The dataset is a module-level array; the service keeps a mutable copy so mock edits work
without persistence. A reload restores the seed. There is no API route and no storage.

## Dataset shape

| Property | Value |
| --- | --- |
| Records | 243 |
| Lot size | 100 (3 lots) |
| Page size default | 25 |
| Time span | 2026-10-01 08:00 +07:00, one event every 173 minutes |
| Failed events | every 4th record (61) |
| Events with parent | every 5th record after the fifth |
| Empty B Party Id | every 6th record |
| Empty C Party Id | two out of three records |
| Empty A Party Name | every 9th record |
| Null Charge | every 11th record |
| Zero Charge | every 7th record (not overlapping nulls) |
| Reprocessed events | every 13th record (1–3 reprocesses) |
| Event History rows | failed events 2–3, successful 0–2 |

Generated with a fixed linear-congruential seed (`20261203`), therefore identical on every
load and on every machine.

## Event record

| Field | Type | Generation rule |
| --- | --- | --- |
| `normalisedEventId` | string | `410000000000 + index` |
| `parentNormalisedEventId` | string \| null | index ≥ 5 and index % 5 = 0 → index − 5 |
| `externalFileRecordNr` | string | `880000000000 + index` |
| `originalFileRecordNr` | string \| null | same as external, or index − 1 when reprocessed |
| `fileRecordNr` | string | `770000000000 + index` |
| `reprocessedCount` | number | 0, or 1–3 for every 13th record |
| `aPartyId` | string | `A3000000000 + (index % 37)` → 37 distinct parties |
| `aPartyNetworkId` | string \| null | `NET001…NET012`, null every 8th |
| `aPartyName` | string \| null | Thai company names, null every 9th |
| `bPartyId` | string \| null | `B5000000000 + (index % 21)`, null every 6th |
| `cPartyId` | string \| null | `C6000000000 + (index % 17)`, only every 3rd |
| `eventStartDate` | ISO instant (+07:00) | base + 173 min × index |
| `processStartDate` | ISO instant | start + 1–3 min |
| `processEndDate` | ISO instant \| null | start + 3–13 min; null for some failed events |
| `replyDate` | ISO instant \| null | after process end; null every 5th |
| `eventClassCode` | string | rotates CRD / DBT / RVS / ADJ / ENQ |
| `eventTypeCode` | string | rotates PAY / TRF / RCP / REV / ADJ / STL |
| `eventSubTypeCode` | string \| null | STD / URG / BULK, null every 10th |
| `replyClassCode` | string \| null | ACK / PEND / NACK, null every 6th |
| `replyMessage` | string \| null | four sample replies, null every 7th |
| `errorMessageId` | string \| null | `ERR-1000…ERR-1008` for failed events |
| `errorMessage` | string \| null | four sample errors for failed events |
| `charge` | number \| null | 0–500.00, 2 decimals; null and 0 patterns above |
| `status` | `SUCCESS` \| `FAILED` | derived from the failure pattern |
| `dataOrigin` | `SYNTHETIC` | provenance marker on every record |

## Event History record

| Field | Type | Notes |
| --- | --- | --- |
| `id` | string | `EH-<normalisedEventId>-<n>` |
| `eventStartDate` | ISO instant | 1–3 hours before the event's start |
| `eventClassCode` | string | rotates the dictionary |
| `eventTypeCode` | string | rotates the dictionary |
| `errorMessage` | string \| null | only on the last history row of a failed event |

## Dictionaries

**Event Class (placeholder):** `CRD` Credit, `DBT` Debit, `RVS` Reversal, `ADJ`
Adjustment, `ENQ` Enquiry.

**Event Type (placeholder):** `PAY` Payment, `TRF` Transfer, `RCP` Receipt, `REV`
Reversal, `ADJ` Adjustment, `STL` Settlement.

Both lists are inventions used to exercise dropdowns and grid rendering. The real legacy
code tables are not known (`OQ-06`); unknown codes would still render as their raw code
because the lookup falls back to the code itself.

## Dates

Stored as ISO-8601 instants with `+07:00`. Displayed through dayjs in `Asia/Bangkok` with
the `buddhistEra` format token `BBBB`, so 2026 renders as **2569**. No value is converted
to a different instant; only the representation changes. Unparsable raw values would be
shown verbatim rather than dropped.

## Export format

Mock exports are UTF-8 CSV with a BOM (Excel-friendly), CRLF line endings and quoted cells
when needed:

- Results export: the nine grid columns plus `Status`, all filtered rows, filename
  `event-info-export-YYYYMMDD-HHmm.csv`.
- Detail export: `Field,Value` rows for the 20 detail fields plus history lines,
  filename `event-info-detail-<id>-YYYYMMDD-HHmm.csv`.

This is not a real `.xlsx` workbook (`OQ-04`).
