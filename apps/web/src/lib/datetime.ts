/**
 * Date presentation helpers.
 *
 * Rules taken from the reference screenshots:
 *  - Thai locale display.
 *  - Buddhist Era (พ.ศ.) year, i.e. Gregorian + 543.
 *  - 24-hour time.
 *  - Asia/Bangkok presentation.
 *
 * Stored values are ISO-8601 instants with an explicit offset. Nothing is
 * re-interpreted as a different calendar; only the display representation changes.
 */

import dayjs, { type Dayjs } from "dayjs";
import buddhistEra from "dayjs/plugin/buddhistEra";
import timezone from "dayjs/plugin/timezone";
import utc from "dayjs/plugin/utc";

dayjs.extend(utc);
dayjs.extend(timezone);
dayjs.extend(buddhistEra);
dayjs.locale("th");

export const DISPLAY_TIME_ZONE = "Asia/Bangkok";

/** DD/MM/BBBB HH:mm:ss — BBBB renders the Buddhist Era year (legacy shows seconds). */
export const DISPLAY_DATE_TIME_FORMAT = "DD/MM/BBBB HH:mm:ss";
export const DISPLAY_DATE_FORMAT = "DD/MM/BBBB";
export const DATE_PICKER_FORMAT = "DD/MM/BBBB HH:mm:ss";

/** Placeholder for an absent legacy value. Never used to mask a zero. */
export const MISSING_VALUE = "—";

export function toBangkok(value: string | number | Date): Dayjs {
  return dayjs(value).tz(DISPLAY_TIME_ZONE);
}

export function formatBuddhistDate(value: string | null | undefined): string {
  if (!value) {
    return MISSING_VALUE;
  }
  const parsed = dayjs(value);
  if (!parsed.isValid()) {
    // Preserve an unparsable legacy value instead of silently dropping it.
    return value;
  }
  return parsed.tz(DISPLAY_TIME_ZONE).format(DISPLAY_DATE_FORMAT);
}

export function formatBuddhistDateTime(value: string | null | undefined): string {
  if (!value) {
    return MISSING_VALUE;
  }
  const parsed = dayjs(value);
  if (!parsed.isValid()) {
    return value;
  }
  return parsed.tz(DISPLAY_TIME_ZONE).format(DISPLAY_DATE_TIME_FORMAT);
}

/** Converts a DatePicker value (Bangkok wall clock) back to a stored instant. */
export function pickerValueToIso(value: Dayjs | null | undefined): string | null {
  if (!value) {
    return null;
  }
  return value.tz(DISPLAY_TIME_ZONE).second(0).millisecond(0).format("YYYY-MM-DDTHH:mm:ssZ");
}

/** Converts a stored instant to a DatePicker value. */
export function isoToPickerValue(value: string | null | undefined): Dayjs | null {
  if (!value) {
    return null;
  }
  const parsed = dayjs(value);
  return parsed.isValid() ? parsed.tz(DISPLAY_TIME_ZONE) : null;
}
