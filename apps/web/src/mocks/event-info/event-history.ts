/**
 * SYNTHETIC Event History records linked to the mock events.
 *
 * The legacy Event History grid shows: Id, Event Start Date, Event Class,
 * Event Type, Error Message. History rows are generated per event so the
 * detail screen always reflects the selected record.
 */

import type { EventHistoryEntry } from "@/types/event-info";

import { EVENT_CLASSES } from "./event-classes";
import { MOCK_EVENTS } from "./events";
import { EVENT_TYPES } from "./event-types";

function buildHistory(): Record<string, EventHistoryEntry[]> {
  const history: Record<string, EventHistoryEntry[]> = {};

  MOCK_EVENTS.forEach((event, index) => {
    // Failed events always carry history so the failure trail is demonstrable.
    const entryCount = event.status === "FAILED" ? 2 + (index % 2) : index % 3;
    const entries: EventHistoryEntry[] = [];

    for (let step = 0; step < entryCount; step += 1) {
      const eventClass = EVENT_CLASSES[(index + step) % EVENT_CLASSES.length]!;
      const eventType = EVENT_TYPES[(index + step * 2) % EVENT_TYPES.length]!;
      const hasError = event.status === "FAILED" && step === entryCount - 1;
      const startedAt = new Date(Date.parse(event.eventStartDate) - (step + 1) * 3_600_000);

      entries.push({
        id: `EH-${event.normalisedEventId}-${step + 1}`,
        eventStartDate: startedAt.toISOString().replace(".000Z", "+00:00"),
        eventClassCode: eventClass.code,
        eventTypeCode: eventType.code,
        errorMessage: hasError ? event.errorMessage : null,
      });
    }

    history[event.normalisedEventId] = entries;
  });

  return history;
}

export const MOCK_EVENT_HISTORY: Readonly<Record<string, EventHistoryEntry[]>> =
  buildHistory();
