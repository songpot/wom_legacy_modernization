/**
 * Event Info domain types used by the UI mockup.
 *
 * All records in this phase are SYNTHETIC. They do not represent WOM production data.
 * Field names are taken from the supplied legacy screenshots (see
 * documentation/09-wom-ui-mockup/event-info-field-inventory.md).
 */

export type EventStatus = "SUCCESS" | "FAILED";

export type MockDataOrigin = "SYNTHETIC";

/** A single normalised event row as shown in the Event Search results grid. */
export interface EventRecord {
  normalisedEventId: string;
  parentNormalisedEventId: string | null;
  externalFileRecordNr: string;
  originalFileRecordNr: string | null;
  fileRecordNr: string;
  reprocessedCount: number;
  aPartyId: string;
  aPartyNetworkId: string | null;
  aPartyName: string | null;
  bPartyId: string | null;
  cPartyId: string | null;
  /** ISO-8601 instant with an explicit +07:00 offset (Bangkok presentation). */
  eventStartDate: string;
  processStartDate: string | null;
  processEndDate: string | null;
  replyDate: string | null;
  eventClassCode: string;
  eventTypeCode: string;
  eventSubTypeCode: string | null;
  replyClassCode: string | null;
  replyMessage: string | null;
  errorMessageId: string | null;
  errorMessage: string | null;
  /** Charge amount; null means the legacy value is unknown/absent. Zero is a real value. */
  charge: number | null;
  status: EventStatus;
  dataOrigin: MockDataOrigin;
}

/** One row of the Event History grid on the Event Detail screen. */
export interface EventHistoryEntry {
  id: string;
  eventStartDate: string;
  eventClassCode: string;
  eventTypeCode: string;
  errorMessage: string | null;
}

/** Search criteria exactly matching the eight legacy search fields. */
export interface EventSearchCriteria {
  normalisedEventId: string;
  parentNormalisedEventId: string;
  externalFileRecordNr: string;
  aPartyId: string;
  /** ISO-8601 instant or null when the user leaves the filter empty. */
  fromEventDate: string | null;
  toEventDate: string | null;
  eventClassCode: string | null;
  eventTypeCode: string | null;
}

export const EMPTY_SEARCH_CRITERIA: EventSearchCriteria = {
  normalisedEventId: "",
  parentNormalisedEventId: "",
  externalFileRecordNr: "",
  aPartyId: "",
  fromEventDate: null,
  toEventDate: null,
  eventClassCode: null,
  eventTypeCode: null,
};

export type EventSortField =
  | "externalFileRecordNr"
  | "aPartyId"
  | "bPartyId"
  | "cPartyId"
  | "eventStartDate"
  | "eventClassCode"
  | "eventTypeCode"
  | "charge";

export type EventSortOrder = "ascend" | "descend";

export interface EventSearchOptions {
  /** 1-based lot index over the filtered result set. */
  lot: number;
  /** 1-based page index inside the current lot. */
  page: number;
  pageSize: number;
  sortField?: EventSortField | null;
  sortOrder?: EventSortOrder | null;
}

export interface EventSearchResult {
  rows: EventRecord[];
  /** Total rows matching the criteria (all lots). */
  total: number;
  lot: number;
  lotCount: number;
  lotSize: number;
  /** 1-based index of the first row on the current page within the filtered set. */
  firstIndex: number;
  /** 1-based index of the last row on the current page within the filtered set. */
  lastIndex: number;
}

/** Fields the mockup allows the user to change locally. */
export type MockEditableEventFields = Pick<
  EventRecord,
  "reprocessedCount" | "aPartyName" | "replyMessage" | "errorMessage"
>;

export interface EventExportFile {
  filename: string;
  content: string;
  mimeType: string;
}
