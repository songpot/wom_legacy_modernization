/**
 * SYNTHETIC Event Info dataset for the UI mockup.
 *
 * Every record is generated deterministically at module load. No production,
 * legacy or extracted WOM data is used here, and nothing is persisted.
 *
 * The dataset deliberately contains: several lots, multiple pages, successful
 * and failed events, several event classes/types, empty optional fields, zero
 * charges and non-zero charges.
 */

import type { EventRecord } from "@/types/event-info";

import { EVENT_CLASSES } from "./event-classes";
import { EVENT_TYPES } from "./event-types";

export const MOCK_DATA_ORIGIN = "SYNTHETIC" as const;
export const MOCK_EVENT_COUNT = 243;
export const MOCK_DATA_NOTICE =
  "Synthetic mock data for UI review only — not WOM production records.";

const BASE_INSTANT = Date.parse("2026-10-01T08:00:00+07:00");
const BANGKOK_OFFSET_MINUTES = 7 * 60;

/**
 * Builds an ISO instant from a minute offset of the dataset base instant and
 * renders it in Bangkok wall-clock form with an explicit +07:00 offset.
 */
function isoAt(minutesFromBase: number): string {
  const shifted = new Date(
    BASE_INSTANT + minutesFromBase * 60_000 + BANGKOK_OFFSET_MINUTES * 60_000,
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
  "บริษัท กรุงเทพการค้า จำกัด",
  "บริษัท สยามโลจิสติกส์ จำกัด (มหาชน)",
  "ห้างหุ้นส่วนจำกัด เชียงใหม่ดิสทริบิวชั่น",
  "บริษัท เอเชียเพย์เมนต์ จำกัด",
  "บริษัท ไทยธุรกิจดิจิทัล จำกัด",
  "บริษัท ภาคใต้ซัพพลาย จำกัด",
] as const;

const SUB_TYPE_CODES = ["STD", "URG", "BULK"] as const;
const REPLY_CLASS_CODES = ["ACK", "PEND", "NACK"] as const;

const ERROR_MESSAGES = [
  "Party account not found in the receiving system",
  "Duplicate external file record reference",
  "Event rejected by downstream validation",
  "Timeout while waiting for the reply message",
] as const;

const REPLY_MESSAGES = [
  "Processed successfully",
  "Accepted and queued for settlement",
  "Waiting for the counterparty reply",
  "Rejected: invalid party identifier",
] as const;

function buildEvents(): EventRecord[] {
  const random = createRandom(20261203);
  const events: EventRecord[] = [];

  for (let index = 0; index < MOCK_EVENT_COUNT; index += 1) {
    const failed = index % 4 === 0;
    const startMinutes = index * 173;
    const processStart = startMinutes + 1 + Math.floor(random() * 3);
    const processEnd = processStart + 2 + Math.floor(random() * 10);
    const reprocessedCount = index % 13 === 0 ? 1 + (index % 3) : 0;
    const eventClass = EVENT_CLASSES[index % EVENT_CLASSES.length]!;
    const eventType = EVENT_TYPES[index % EVENT_TYPES.length]!;
    const externalFileRecordNr = String(880_000_000_000 + index);
    const normalisedEventId = String(410_000_000_000 + index);

    let charge: number | null;
    if (index % 11 === 0) {
      charge = null;
    } else if (index % 7 === 0) {
      charge = 0;
    } else {
      charge = Math.round(random() * 50_000) / 100;
    }

    const record: EventRecord = {
      normalisedEventId,
      parentNormalisedEventId:
        index > 4 && index % 5 === 0 ? String(410_000_000_000 + (index - 5)) : null,
      externalFileRecordNr,
      originalFileRecordNr:
        reprocessedCount > 0 ? String(880_000_000_000 + index - 1) : externalFileRecordNr,
      fileRecordNr: String(770_000_000_000 + index),
      reprocessedCount,
      aPartyId: `A${String(3_000_000_000 + (index % 37))}`,
      aPartyNetworkId: index % 8 === 0 ? null : `NET${String(100 + (index % 12)).padStart(3, "0")}`,
      aPartyName: index % 9 === 0 ? null : pick(random, PARTY_NAMES),
      bPartyId: index % 6 === 0 ? null : `B${String(5_000_000_000 + (index % 21))}`,
      cPartyId: index % 3 === 0 ? `C${String(6_000_000_000 + (index % 17))}` : null,
      eventStartDate: isoAt(startMinutes),
      processStartDate: isoAt(processStart),
      processEndDate: failed && index % 8 === 0 ? null : isoAt(processEnd),
      replyDate: index % 5 === 0 ? null : isoAt(processEnd + 1 + Math.floor(random() * 5)),
      eventClassCode: eventClass.code,
      eventTypeCode: eventType.code,
      eventSubTypeCode: index % 10 === 0 ? null : pick(random, SUB_TYPE_CODES),
      replyClassCode: index % 6 === 0 ? null : pick(random, REPLY_CLASS_CODES),
      replyMessage: index % 7 === 0 ? null : pick(random, REPLY_MESSAGES),
      errorMessageId: failed ? `ERR-${1000 + (index % 9)}` : null,
      errorMessage: failed ? pick(random, ERROR_MESSAGES) : null,
      charge,
      status: failed ? "FAILED" : "SUCCESS",
      dataOrigin: MOCK_DATA_ORIGIN,
    };

    events.push(record);
  }

  return events;
}

export const MOCK_EVENTS: readonly EventRecord[] = buildEvents();
