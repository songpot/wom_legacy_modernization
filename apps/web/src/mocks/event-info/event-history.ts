/**
 * SYNTHETIC Event History rows linked to each mock event.
 *
 * The legacy Event Detail screen shows a paged Event History grid with
 * Id, Event Start Date, Event Class, Event Type and Error Message.
 */

import type { EventHistoryEntry } from "@/types/event-info";

import { EVENT_TYPES } from "./event-types";
import { MOCK_EVENTS } from "./events";

const HISTORY_MESSAGES = [
  "WOM SY : WOM SY HLR PO Bar 5G, HLR Allow Domestic Roam, Disable PCF SUBSCRIBE_SERVICE",
  "Operation is successful",
  "SUCCESS0001:Operation is successful",
  "Operation successfully.",
  "WOM Notify WO-RTC http://10.100.75.32:9090/rwo_firstactivate : Success Operation successfully.",
] as const;

function buildHistory(): Record<string, EventHistoryEntry[]> {
  const history: Record<string, EventHistoryEntry[]> = {};

  MOCK_EVENTS.forEach((event, index) => {
    // Failed events always show a full trail; successful ones show 0–12 rows.
    const entryCount =
      event.eventClassCode === "1" ? 10 : event.eventClassCode === "0" ? index % 13 : 3;
    const entries: EventHistoryEntry[] = [];

    for (let step = 0; step < entryCount; step += 1) {
      const type = EVENT_TYPES[(index + step * 3) % EVENT_TYPES.length]!;
      const failedRow = event.eventClassCode === "1" && step === entryCount - 1;
      const startedAt = new Date(
        Date.parse(event.eventStartDate) + step * 2_000,
      ).toISOString().replace(".000Z", "+00:00");

      entries.push({
        id: String(step),
        eventStartDate: startedAt,
        eventClassCode: event.eventClassCode,
        eventTypeCode: type.code,
        errorMessage: failedRow
          ? event.errorMessage
          : HISTORY_MESSAGES[(index + step) % HISTORY_MESSAGES.length]!,
      });
    }

    history[event.normalisedEventId] = entries;
  });

  return history;
}

export const MOCK_EVENT_HISTORY: Readonly<Record<string, EventHistoryEntry[]>> =
  buildHistory();
