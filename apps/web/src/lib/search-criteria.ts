import type { Dayjs } from "dayjs";

import {
  EMPTY_SEARCH_CRITERIA,
  type EventSearchCriteria,
} from "@/types/event-info";
import { pickerValueToIso } from "./datetime";

export interface FilterFormValues {
  normalisedEventId?: string;
  parentNormalisedEventId?: string;
  externalFileRecordNr?: string;
  aPartyId?: string;
  fromEventDate?: Dayjs | null;
  toEventDate?: Dayjs | null;
  eventClassCode?: string | null;
  eventTypeCode?: string | null;
}

/** Builds search criteria from the shared legacy filter fields. */
export function toCriteria(values: FilterFormValues): EventSearchCriteria {
  return {
    ...EMPTY_SEARCH_CRITERIA,
    normalisedEventId: values.normalisedEventId?.trim() ?? "",
    parentNormalisedEventId: values.parentNormalisedEventId?.trim() ?? "",
    externalFileRecordNr: values.externalFileRecordNr?.trim() ?? "",
    aPartyId: values.aPartyId?.trim() ?? "",
    fromEventDate: pickerValueToIso(values.fromEventDate),
    toEventDate: pickerValueToIso(values.toEventDate),
    eventClassCode: values.eventClassCode ?? null,
    eventTypeCode: values.eventTypeCode ?? null,
  };
}
