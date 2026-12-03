/**
 * Event Class dictionary used to label the Event Class Code filter and grid column.
 *
 * SYNTHETIC / PLACEHOLDER: the authoritative legacy code list has not been supplied.
 * Codes and labels here exist only to exercise the dropdown and grid.
 */

export interface EventClassOption {
  code: string;
  name: string;
}

export const EVENT_CLASSES: readonly EventClassOption[] = [
  { code: "CRD", name: "Credit" },
  { code: "DBT", name: "Debit" },
  { code: "RVS", name: "Reversal" },
  { code: "ADJ", name: "Adjustment" },
  { code: "ENQ", name: "Enquiry" },
];

export function getEventClassName(code: string | null | undefined): string {
  if (!code) {
    return "";
  }
  return EVENT_CLASSES.find((item) => item.code === code)?.name ?? code;
}
