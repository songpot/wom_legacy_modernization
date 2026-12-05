/**
 * Maps backend DTOs onto the screen models the legacy UI already uses.
 */

import type {
  EventDetailDto,
  EventHistoryDto,
  EventRowDto,
} from "@/lib/wom-api";
import type { EventHistoryEntry, EventRecord } from "@/types/event-info";

export function toEventRecord(row: EventRowDto): EventRecord {
  return {
    normalisedEventId: String(row.normalisedEventId),
    parentNormalisedEventId: null,
    externalFileRecordNr: row.externalFileRecordNr,
    originalFileRecordNr: null,
    fileRecordNr: "",
    reprocessedCount: 0,
    aPartyId: row.aPartyId,
    aPartyNetworkId: null,
    aPartyName: null,
    bPartyId: row.bPartyId,
    cPartyId: row.cPartyId,
    eventStartDate: row.eventStartDate ?? "",
    processStartDate: null,
    processEndDate: null,
    replyDate: null,
    eventClassCode: row.eventClassCode === null ? "" : String(row.eventClassCode),
    eventTypeCode: row.eventTypeCode === null ? "" : String(row.eventTypeCode),
    eventSubTypeCode: null,
    replyClassCode: null,
    replyMessage: null,
    errorMessageId: null,
    errorMessage: null,
    charge: row.charge === null ? null : Number(row.charge),
    status: row.eventClassCode === 1 ? "FAILED" : "SUCCESS",
    dataOrigin: "SYNTHETIC",
  };
}

export function toEventRecordFromDetail(detail: EventDetailDto): EventRecord {
  return {
    normalisedEventId: String(detail.normalisedEventId),
    parentNormalisedEventId:
      detail.parentNormalisedEventId === null ? null : String(detail.parentNormalisedEventId),
    externalFileRecordNr: detail.externalFileRecordNr,
    originalFileRecordNr:
      detail.originalFileRecordNr === null ? null : String(detail.originalFileRecordNr),
    fileRecordNr: detail.fileRecordNr === null ? "" : String(detail.fileRecordNr),
    reprocessedCount: detail.reprocessedCount ?? 0,
    aPartyId: detail.aPartyId,
    aPartyNetworkId: detail.aPartyNetworkId,
    aPartyName: detail.aPartyName,
    bPartyId: detail.bPartyId,
    cPartyId: detail.cPartyId,
    eventStartDate: detail.eventStartDate ?? "",
    processStartDate: detail.processStartDate,
    processEndDate: detail.processEndDate,
    replyDate: detail.replyDate,
    eventClassCode: detail.eventClassCode === null ? "" : String(detail.eventClassCode),
    eventTypeCode: detail.eventTypeCode === null ? "" : String(detail.eventTypeCode),
    eventSubTypeCode:
      detail.eventSubTypeCode === null ? null : String(detail.eventSubTypeCode),
    replyClassCode: detail.replyClassCode === null ? null : String(detail.replyClassCode),
    replyMessage: detail.replyMessage,
    errorMessageId: detail.errorMessageId === null ? null : String(detail.errorMessageId),
    errorMessage: detail.errorMessage,
    charge: detail.charge === null ? null : Number(detail.charge),
    status: detail.eventClassCode === 1 ? "FAILED" : "SUCCESS",
    dataOrigin: "SYNTHETIC",
  };
}

export function toHistoryEntry(row: EventHistoryDto): EventHistoryEntry {
  return {
    id: String(row.id),
    eventStartDate: row.eventStartDate ?? "",
    eventClassCode: row.eventClassCode === null ? "" : String(row.eventClassCode),
    eventTypeCode: row.eventTypeCode === null ? "" : String(row.eventTypeCode),
    errorMessage: row.errorMessage,
  };
}
