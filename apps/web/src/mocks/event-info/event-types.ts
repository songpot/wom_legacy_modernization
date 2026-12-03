/**
 * Event Type dictionary used to label the Event Type Code filter and grid column.
 *
 * SYNTHETIC / PLACEHOLDER: the authoritative legacy code list has not been supplied.
 * Codes and labels here exist only to exercise the dropdown and grid.
 */

export interface EventTypeOption {
  code: string;
  name: string;
}

export const EVENT_TYPES: readonly EventTypeOption[] = [
  { code: "PAY", name: "Payment" },
  { code: "TRF", name: "Transfer" },
  { code: "RCP", name: "Receipt" },
  { code: "REV", name: "Reversal" },
  { code: "ADJ", name: "Adjustment" },
  { code: "STL", name: "Settlement" },
];

export function getEventTypeName(code: string | null | undefined): string {
  if (!code) {
    return "";
  }
  return EVENT_TYPES.find((item) => item.code === code)?.name ?? code;
}
