/**
 * SYNTHETIC Event Info dataset shaped after the legacy Event screens.
 *
 * Values, formats and identifier shapes follow what the provided legacy
 * screenshots show (SR-prefixed external records, 10-digit normalised event ids,
 * 9-digit party ids, second-precision timestamps). The rows themselves are
 * generated and are NOT WOM production data.
 */

import type { EventRecord } from "@/types/event-info";

import { EVENT_CLASSES } from "./event-classes";
import { EVENT_TYPES } from "./event-types";

export const MOCK_DATA_ORIGIN = "SYNTHETIC" as const;
/** Matches the "จากทั้งหมด 1000 รายการ" total visible in the legacy screens. */
export const MOCK_EVENT_COUNT = 1000;
export const MOCK_DATA_NOTICE =
  "Synthetic mock data reconstructed from the legacy screens — not WOM production records.";

const BASE_INSTANT = Date.parse("2026-12-03T00:00:00+07:00");
const BANGKOK_OFFSET_MINUTES = 7 * 60;

function isoAt(secondsFromBase: number): string {
  const shifted = new Date(
    BASE_INSTANT + secondsFromBase * 1_000 + BANGKOK_OFFSET_MINUTES * 60_000,
  );
  return `${shifted.toISOString().slice(0, 19)}+07:00`;
}

function createRandom(seed: number): () => number {
  let state = seed >>> 0;
  return () => {
    state = (state * 1_664_525 + 1_013_904_223) >>> 0;
    return state / 4_294_967_296;
  };
}

function pick<T>(random: () => number, values: readonly T[]): T {
  return values[Math.floor(random() * values.length) % values.length] as T;
}

const PARTY_NAMES = [
  "บจก. เอสซีจี ดิสทริบิวชั่น",
  "บจก. ดับบลิวโอเอ็ม โมบาย",
  "บริษัท ไทยเทเลคอม จำกัด",
  "หจก. สงขลาค้าส่ง",
  "บจก. กรุงเทพคอนเนค",
] as const;

const SUB_TYPE_CODES = ["STD", "URG", "BULK"] as const;

const ERROR_MESSAGES = [
  "WOM SY : WOM SY HLR PO Bar 5G, HLR Allow Domestic Roam, Disable PCF SUBSCRIBE_SERVICE",
  "HLR Login : Operation failed, subscriber not provisioned",
  "OCS Subscriber Activate : Failed to reach OCS",
  "SCG SY : Product subscription rejected by SCG",
] as const;

const REPLY_MESSAGES = [
  "success on 2026-12-03 00:13:55",
  "Operation is successful",
  "Operation successfully.",
  "SUCCESS0001:Operation is successful",
] as const;

/** Legacy classes are queue/process/success/error. */
function classFor(index: number): string {
  if (index % 25 === 0) return "-2";
  if (index % 13 === 0) return "-1";
  if (index % 8 === 0) return "1";
  return "0";
}

function buildEvents(): EventRecord[] {
  const random = createRandom(20261203);
  const events: EventRecord[] = [];

  for (let index = 0; index < MOCK_EVENT_COUNT; index += 1) {
    const eventClassCode = classFor(index);
    const failed = eventClassCode === "1";
    const eventType = EVENT_TYPES[index % EVENT_TYPES.length]!;
    const normalisedEventId = String(1_316_637_500 + index);
    const processStart = index * 42 + 1 + Math.floor(random() * 3);
    const processEnd = processStart + 2 + Math.floor(random() * 6);
    const reprocessedCount = index % 29 === 0 ? 1 + (index % 3) : 0;
    const aPartyId = String(830_000_000 + ((index * 7919) % 60_000_000)).padStart(9, "0");
    const externalFileRecordNr =
      index % 5 === 0
        ? `SR26120300${String(134_620_000 + index).padStart(9, "0")}-00`
        : String(17_500_000_032_943_000 + index * 7);

    let charge: number | null;
    if (index % 23 === 0) {
      charge = null;
    } else if (index % 3 === 0) {
      charge = 0;
    } else {
      charge = Math.round(random() * 50_000) / 100;
    }

    events.push({
      normalisedEventId,
      parentNormalisedEventId:
        index > 9 && index % 10 === 0 ? String(1_316_637_500 + index - 10) : null,
      externalFileRecordNr,
      originalFileRecordNr: reprocessedCount > 0 ? String(reprocessedCount) : "1",
      fileRecordNr: `${(index % 9) + 1}.${String(index % 100).padStart(2, "0")}`,
      reprocessedCount,
      aPartyId,
      aPartyNetworkId: index % 4 === 0 ? null : String(668_300 + (index % 900)).padStart(9, "0"),
      aPartyName: index % 4 === 0 ? null : pick(random, PARTY_NAMES),
      bPartyId: index % 6 === 0 ? null : String(830_068_000 + (index % 3000)).padStart(9, "0"),
      cPartyId: index % 3 === 0 ? String(830_068_000 + (index % 4000)).padStart(9, "0") : null,
      eventStartDate: isoAt(index * 5 + Math.floor(random() * 4)),
      processStartDate: isoAt(processStart),
      processEndDate: isoAt(processEnd),
      replyDate: index % 11 === 0 ? null : isoAt(processEnd + 1),
      eventClassCode,
      eventTypeCode: eventType.code,
      eventSubTypeCode: index % 10 === 0 ? null : pick(random, SUB_TYPE_CODES),
      replyClassCode: index % 17 === 0 ? null : failed ? "1" : "0",
      replyMessage: failed ? null : pick(random, REPLY_MESSAGES),
      errorMessageId: failed ? "1" : "0",
      errorMessage: failed ? pick(random, ERROR_MESSAGES) : null,
      charge,
      status: failed ? "FAILED" : "SUCCESS",
      dataOrigin: MOCK_DATA_ORIGIN,
    });
  }

  return events;
}

export const MOCK_EVENTS: readonly EventRecord[] = buildEvents();
