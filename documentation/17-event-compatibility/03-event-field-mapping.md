# 03 — Event field mapping

Mapping compares names and observed use, not proof of equal semantics. Legacy source table is `CAT_RTC_OM.NORMALISED_EVENT` (76 columns in DDL); modern POC entity is `event.normalised_event` (V2 migration) and REST DTOs in `EventController`. Oracle `NUMBER(11,0)` for the Legacy ID and Modern `BIGINT` are not interchangeable types; the fixture uses at most 11 digits. Exact scale, precision and null semantics for other fields remain unverified until Oracle metadata is provided.

| Legacy column/behavior | Modern API/column | Mapping status | Gap / validation |
|---|---|---|---|
| `NORMALISED_EVENT_ID` | `normalised_event_id` / `normalisedEventId` | Direct name/type concept | Oracle NUMBER precision vs BIGINT; partial text search |
| `PARENT_NORMALISED_EVENT_ID` | `parent_normalised_event_id` / `parentNormalisedEventId` | Direct name/type concept | Legacy history traversal and references outside export unresolved |
| `EXTERNAL_FILE_RECORD_NR` | `external_file_record_nr` / `externalFileRecordNr` | Direct name | Case/collation/partial matching and numeric/text formats |
| `FILE_RECORD_NR`, `ORIGINAL_FILE_RECORD_NR` | `file_record_nr`, `original_file_record_nr` | Direct concepts | Numeric scales differ; REST detail vs list projection |
| `REPROCESSED_COUNT` | `reprocessed_count` | Direct concept | Legacy mutation/replay behavior not implemented for event detail |
| `A_PARTY_ID`, `A_PARTY_NETWORK_ID`, `A_PARTY_NAME` | `a_party_id`, `a_party_network_id`, `a_party_name` | Direct concepts | Sensitive values; never use SIT values in public test fixtures |
| `B_PARTY_*`, `C_PARTY_*` | corresponding modern party fields | Partial projection | Some fields not returned in list/detail; null/empty behavior needs tests |
| `CHARGE_START_DATE` | modern `charge_start_date` → API `eventStartDate` | Existing backend design maps Event Start Date here | Confirm column choice and timezone/precision with Business Owner |
| `SWITCH_START_DATE` | persisted in entity but not primary Event Start Date | Partial | Need source definition for which timestamp UI and filters should use |
| `PERIOD_START_DATE`, `PERIOD_END_DATE` | modern period fields in detail | Direct concepts | UI display/semantic naming needs owner validation |
| `EVENT_CLASS_CODE` | `event_class_code` / class label | Codes `-2/-1/0/1` in POC seed | Confirm legacy class lookup and unknown/null class behavior |
| `EVENT_TYPE_CODE` | `event_type_code` / `eventTypeCode` | Direct code; label via `REFERENCE_CODE` type 60038 in modern service | Legacy label source/reference set not fully reconciled |
| `EVENT_SUB_TYPE_CODE` | `event_sub_type_code` | Direct concept | Label/catalog mapping not established |
| `EVENT_SOURCE` | `event_source`; candidate Dashboard By System grouping | Candidate mapping | Confirm legacy system derivation/normalization |
| `CHARGE` | `charge` numeric | Direct concept | Oracle NUMBER scale vs PostgreSQL NUMERIC; preserve null vs zero |
| `ERROR_MESSAGE_ID`, `ERROR_MESSAGE` | corresponding fields and detail DTO | Direct concept | Encoding/truncation/sensitive values and localization unknown |
| `REPLY_DATE` / reply fields | API `replyDate`, `replyClassCode`, `replyMessage` | **Unmapped**; controller returns null for unverified reply date/class/message | `BACKEND-CLR-05`; obtain approved source-column mapping before exposing values |
| `GENERAL_*`, `GENERAL_20` | only selected fields loaded in POC entity; `general_20` is BYTEA | Partial / unknown semantics | Do not expose or infer meaning; data classification and field owner required |
| Legacy event-history result | POC `EventHistoryRow` uses child list and leaves event type label null | Technical placeholder mapping | Legacy relationship, ordinal, fields, sorting and error handling need definition |
| Legacy event attachments | POC attachment flag is derived query; no attachment bytes exposed | Partial | Storage/access rules and mapping to `ATTACH_HISTORY` not implemented |
| Legacy export | No verified export endpoint/query/format evidence in this sprint | Not mapped | `NOT_IN_SCOPE` until source/API evidence and owner requirements are provided |

See `documentation/10-wom-backend/04-database-design.md` for import/reconciliation and `09-need-clarification.md` for existing `BACKEND-CLR-*` decisions. No mapping in this document claims Oracle schema compatibility.

