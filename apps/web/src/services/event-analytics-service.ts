/**
 * Aggregations behind the Event Summary and Event Dashboard screens.
 * They are computed from the same synthetic events, so date and code filters
 * actually change the totals instead of being decorative.
 */

import { getEventClassName } from "@/mocks/event-info/event-classes";
import { MOCK_EVENTS } from "@/mocks/event-info/events";
import { getEventTypeName } from "@/mocks/event-info/event-types";
import type { EventSearchCriteria } from "@/types/event-info";
import { matchesCriteria } from "./event-info-service";

export interface SummaryRow {
  key: string;
  eventClassCode: string;
  eventTypeCode: string;
  total: number;
}

export interface DashboardTypeRow {
  key: string;
  eventTypeCode: string;
  queue: number;
  process: number;
  success: number;
  error: number;
}

export interface DashboardSystemRow {
  key: string;
  system: string;
  queue: number;
  process: number;
  success: number;
  error: number;
}

/** Latest event instant in the mock dataset, used as the mock "now" for quick ranges. */
export function mockNowInstant(): string {
  return MOCK_EVENTS.reduce(
    (latest, event) =>
      Date.parse(event.eventStartDate) > Date.parse(latest) ? event.eventStartDate : latest,
    MOCK_EVENTS[0]?.eventStartDate ?? new Date().toISOString(),
  );
}

/** Legacy "System" is derived from the event type prefix (HLR / OCS / SCG / WOM). */
export function systemOf(eventTypeCode: string): string {
  const name = getEventTypeName(eventTypeCode);
  const prefix = name.split(" ")[0];
  return ["HLR", "OCS", "SCG", "WOM"].includes(prefix) ? prefix : "WOM";
}

function eventsMatching(
  criteria: EventSearchCriteria,
  system: string | null,
  eventSource: string,
): typeof MOCK_EVENTS {
  return MOCK_EVENTS.filter((event) => {
    if (!matchesCriteria(event, criteria)) return false;
    if (system && systemOf(event.eventTypeCode) !== system) return false;
    if (eventSource.trim()) {
      const needle = eventSource.trim().toLowerCase();
      const haystack = `${systemOf(event.eventTypeCode)} ${event.externalFileRecordNr}`.toLowerCase();
      if (!haystack.includes(needle)) return false;
    }
    return true;
  });
}

export function aggregateSummary(
  criteria: EventSearchCriteria,
  eventSource: string,
): SummaryRow[] {
  const buckets = new Map<string, SummaryRow>();

  eventsMatching(criteria, null, eventSource).forEach((event) => {
    const key = `${event.eventClassCode}-${event.eventTypeCode}`;
    const existing = buckets.get(key);
    if (existing) {
      existing.total += 1;
    } else {
      buckets.set(key, {
        key,
        eventClassCode: event.eventClassCode,
        eventTypeCode: event.eventTypeCode,
        total: 1,
      });
    }
  });

  return [...buckets.values()].sort((left, right) => right.total - left.total);
}

function emptyRow(codes: string[]): DashboardTypeRow {
  return { key: codes.join("-"), eventTypeCode: "", queue: 0, process: 0, success: 0, error: 0 };
}

export function aggregateDashboardByType(
  criteria: EventSearchCriteria,
  system: string | null,
): DashboardTypeRow[] {
  const buckets = new Map<string, DashboardTypeRow>();

  eventsMatching(criteria, system, "").forEach((event) => {
    let row = buckets.get(event.eventTypeCode);
    if (!row) {
      row = emptyRow([event.eventTypeCode]);
      row.eventTypeCode = event.eventTypeCode;
      buckets.set(event.eventTypeCode, row);
    }
    if (event.eventClassCode === "-2") row.queue += 1;
    else if (event.eventClassCode === "-1") row.process += 1;
    else if (event.eventClassCode === "1") row.error += 1;
    else row.success += 1;
  });

  return [...buckets.values()].sort((left, right) => right.success - left.success);
}

export function aggregateDashboardBySystem(criteria: EventSearchCriteria): DashboardSystemRow[] {
  const systems = ["WOM", "HLR", "OCS", "SCG", "UDM", "IMS", "PCF"];
  const buckets = new Map<string, DashboardSystemRow>(
    systems.map((system) => [
      system,
      { key: system, system, queue: 0, process: 0, success: 0, error: 0 },
    ]),
  );

  eventsMatching(criteria, null, "").forEach((event) => {
    const system = systemOf(event.eventTypeCode);
    const row = buckets.get(system);
    if (!row) return;
    if (event.eventClassCode === "-2") row.queue += 1;
    else if (event.eventClassCode === "-1") row.process += 1;
    else if (event.eventClassCode === "1") row.error += 1;
    else row.success += 1;
  });

  return [...buckets.values()];
}

export function summaryClassLabel(code: string): string {
  return getEventClassName(code);
}

export function summaryTypeLabel(code: string): string {
  return getEventTypeName(code);
}
