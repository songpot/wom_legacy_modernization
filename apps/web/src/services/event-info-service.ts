/**
 * Local, in-memory adapter over the synthetic Event Info dataset.
 *
 * This is the only place that "queries" mock data. It is intentionally not an
 * API route and there is no persistence: a browser reload restores the seed.
 */

import { formatBuddhistDateTime, MISSING_VALUE } from "@/lib/datetime";
import { getEventClassName } from "@/mocks/event-info/event-classes";
import { MOCK_EVENT_HISTORY } from "@/mocks/event-info/event-history";
import { MOCK_DATA_NOTICE, MOCK_EVENTS } from "@/mocks/event-info/events";
import { getEventTypeName } from "@/mocks/event-info/event-types";
import type {
  EventExportFile,
  EventHistoryEntry,
  EventRecord,
  EventSearchCriteria,
  EventSearchOptions,
  EventSearchResult,
  EventSortField,
  MockEditableEventFields,
} from "@/types/event-info";

/** Legacy lot size is undocumented; see OQ-03. */
export const LOT_SIZE = 250;

const PAGE_SIZE_OPTIONS = [10, 25, 50, 100] as const;
export { PAGE_SIZE_OPTIONS };

/** Mutable copy so on-screen edits stay client-side only. */
const eventStore: EventRecord[] = MOCK_EVENTS.map((event) => ({ ...event }));

function contains(haystack: string | null | undefined, needle: string): boolean {
  if (!needle) return true;
  if (!haystack) return false;
  return haystack.toLowerCase().includes(needle.toLowerCase());
}

export function matchesCriteria(event: EventRecord, criteria: EventSearchCriteria): boolean {
  if (!contains(event.normalisedEventId, criteria.normalisedEventId)) return false;
  if (!contains(event.parentNormalisedEventId, criteria.parentNormalisedEventId)) return false;
  if (!contains(event.externalFileRecordNr, criteria.externalFileRecordNr)) return false;
  if (!contains(event.aPartyId, criteria.aPartyId)) return false;

  if (criteria.eventClassCode && event.eventClassCode !== criteria.eventClassCode) return false;
  if (criteria.eventTypeCode && event.eventTypeCode !== criteria.eventTypeCode) return false;

  const eventStart = Date.parse(event.eventStartDate);
  if (criteria.fromEventDate && eventStart < Date.parse(criteria.fromEventDate)) return false;
  if (criteria.toEventDate && eventStart > Date.parse(criteria.toEventDate)) return false;

  return true;
}

function compareValues(left: EventRecord, right: EventRecord, field: EventSortField): number {
  const leftValue = left[field];
  const rightValue = right[field];

  if (leftValue === null || leftValue === "") {
    return rightValue === null || rightValue === "" ? 0 : 1;
  }
  if (rightValue === null || rightValue === "") return -1;

  if (field === "charge") return Number(leftValue) - Number(rightValue);
  if (field === "eventStartDate") {
    return Date.parse(String(leftValue)) - Date.parse(String(rightValue));
  }

  const leftText = String(leftValue);
  const rightText = String(rightValue);
  if (/^-?\d+$/.test(leftText) && /^-?\d+$/.test(rightText)) {
    return Number(leftText) - Number(rightText);
  }
  return leftText.localeCompare(rightText, "th");
}

function sortEvents(
  rows: EventRecord[],
  field: EventSortField | null | undefined,
  order: EventSearchOptions["sortOrder"],
): EventRecord[] {
  if (!field || !order) return rows;
  const direction = order === "ascend" ? 1 : -1;
  return [...rows].sort((left, right) => direction * compareValues(left, right, field));
}

function clamp(value: number, min: number, max: number): number {
  return Math.min(Math.max(value, min), max);
}

/** All filtered and sorted rows, used by the mock export and lot calculation. */
export function filterEvents(
  criteria: EventSearchCriteria,
  sortField?: EventSortField | null,
  sortOrder?: EventSearchOptions["sortOrder"],
): EventRecord[] {
  const filtered = eventStore.filter((event) => matchesCriteria(event, criteria));
  return sortEvents(filtered, sortField, sortOrder);
}

export function searchEvents(
  criteria: EventSearchCriteria,
  options: EventSearchOptions,
): EventSearchResult {
  const sorted = filterEvents(criteria, options.sortField, options.sortOrder);
  const total = sorted.length;
  const lotCount = Math.max(1, Math.ceil(total / LOT_SIZE));
  const lot = clamp(options.lot, 1, lotCount);
  const lotStart = (lot - 1) * LOT_SIZE;
  const lotRows = sorted.slice(lotStart, lotStart + LOT_SIZE);

  const pageCount = Math.max(1, Math.ceil(lotRows.length / options.pageSize));
  const page = clamp(options.page, 1, pageCount);
  const pageStart = (page - 1) * options.pageSize;
  const rows = lotRows.slice(pageStart, pageStart + options.pageSize);

  return {
    rows,
    total,
    lot,
    lotCount,
    lotSize: LOT_SIZE,
    firstIndex: rows.length === 0 ? 0 : lotStart + pageStart + 1,
    lastIndex: rows.length === 0 ? 0 : lotStart + pageStart + rows.length,
  };
}

export function getEventById(normalisedEventId: string): EventRecord | null {
  const found = eventStore.find((event) => event.normalisedEventId === normalisedEventId);
  return found ? { ...found } : null;
}

export function getEventHistory(normalisedEventId: string): EventHistoryEntry[] {
  return (MOCK_EVENT_HISTORY[normalisedEventId] ?? []).map((entry) => ({ ...entry }));
}

export function updateMockEvent(
  normalisedEventId: string,
  patch: Partial<MockEditableEventFields>,
): EventRecord | null {
  const index = eventStore.findIndex((event) => event.normalisedEventId === normalisedEventId);
  if (index < 0) return null;

  const current = eventStore[index]!;
  const updated: EventRecord = {
    ...current,
    ...patch,
    // Status is a legacy derived value; editing messages does not recompute it.
    status: current.status,
  };
  eventStore[index] = updated;
  return { ...updated };
}

function csvCell(value: string | number | null | undefined): string {
  const text = value === null || value === undefined ? "" : String(value);
  if (/[",\n;]/.test(text)) return `"${text.replace(/"/g, '""')}"`;
  return text;
}

function toCsv(headers: string[], rows: (string | number | null)[][]): string {
  const lines = [headers.map(csvCell).join(",")];
  rows.forEach((row) => lines.push(row.map(csvCell).join(",")));
  return `\uFEFF${lines.join("\r\n")}\r\n`;
}

function exportTimestamp(): string {
  const now = new Date();
  const pad = (value: number) => String(value).padStart(2, "0");
  return `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}-${pad(now.getHours())}${pad(now.getMinutes())}`;
}

/** Mock "export to Excel": a UTF-8 CSV download of the given rows. */
export function exportEvents(rows: EventRecord[]): EventExportFile {
  const headers = [
    "External File Record Nr",
    "A Party Id",
    "B Party Id",
    "C Party Id",
    "Event Start Date",
    "Event Class",
    "Event Type",
    "Charge",
  ];
  const body = rows.map((event) => [
    event.externalFileRecordNr,
    event.aPartyId,
    event.bPartyId ?? "",
    event.cPartyId ?? "",
    formatBuddhistDateTime(event.eventStartDate),
    getEventClassName(event.eventClassCode),
    getEventTypeName(event.eventTypeCode),
    event.charge === null ? "" : event.charge,
  ]);

  return {
    filename: `event-info-export-${exportTimestamp()}.csv`,
    content: toCsv(headers, body),
    mimeType: "text/csv;charset=utf-8",
  };
}

/** Generic mock export used by the summary/dashboard/security grids. */
export function exportRows(
  filenamePrefix: string,
  headers: string[],
  rows: (string | number | null)[][],
): EventExportFile {
  return {
    filename: `${filenamePrefix}-${exportTimestamp()}.csv`,
    content: toCsv(headers, rows),
    mimeType: "text/csv;charset=utf-8",
  };
}

/** Mock export of a single event's detail fields plus its history. */
export function exportEventDetail(
  event: EventRecord,
  history: EventHistoryEntry[],
): EventExportFile {
  const rows: (string | number | null)[][] = [
    ["Normalised Event Id", event.normalisedEventId],
    ["Parent Normalised Event Id", event.parentNormalisedEventId ?? ""],
    ["External File Record Nr", event.externalFileRecordNr],
    ["Original File Record Nr", event.originalFileRecordNr ?? ""],
    ["File Record Nr", event.fileRecordNr],
    ["Reprocessed Count", event.reprocessedCount],
    ["A Party Id", event.aPartyId],
    ["A Party Network Id", event.aPartyNetworkId ?? ""],
    ["A Party Name", event.aPartyName ?? ""],
    ["Event Start Date", formatBuddhistDateTime(event.eventStartDate)],
    ["Process Start Date", formatBuddhistDateTime(event.processStartDate)],
    ["Process End Date", formatBuddhistDateTime(event.processEndDate)],
    ["Reply Date", formatBuddhistDateTime(event.replyDate)],
    ["Event Class Code", getEventClassName(event.eventClassCode)],
    ["Event Type Code", getEventTypeName(event.eventTypeCode)],
    ["Event Sub Type Code", event.eventSubTypeCode ?? ""],
    ["Reply Class Code", getEventClassName(event.replyClassCode)],
    ["Reply Message", event.replyMessage ?? ""],
    ["Error Message ID", event.errorMessageId ?? ""],
    ["Error Message", event.errorMessage ?? ""],
  ];

  history.forEach((entry) => {
    rows.push([
      `History ${entry.id}`,
      `${formatBuddhistDateTime(entry.eventStartDate)} / ${getEventClassName(entry.eventClassCode)} / ${getEventTypeName(entry.eventTypeCode)} / ${entry.errorMessage ?? MISSING_VALUE}`,
    ]);
  });

  return {
    filename: `event-info-detail-${event.normalisedEventId}-${exportTimestamp()}.csv`,
    content: toCsv(["Field", "Value"], rows),
    mimeType: "text/csv;charset=utf-8",
  };
}

export const MOCK_DATA_DISCLAIMER = MOCK_DATA_NOTICE;
