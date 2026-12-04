/**
 * Event Class dictionary.
 *
 * Values reproduced from the legacy "รหัสอ้างอิง" (Reference Code) screen for
 * reference type EVENT_CLASS: Queue (-2), Process (-1), Success (0), Error (1).
 */

export interface EventClassOption {
  code: string;
  name: string;
  fullName: string;
}

export const EVENT_CLASSES: readonly EventClassOption[] = [
  { code: "-2", name: "Queue", fullName: "QUEUE_EVENT" },
  { code: "-1", name: "Process", fullName: "PROCESS_EVENT" },
  { code: "0", name: "Success", fullName: "SUCCESS_EVENT" },
  { code: "1", name: "Error", fullName: "ERROR_EVENT" },
];

export function getEventClassName(code: string | null | undefined): string {
  if (code === null || code === undefined || code === "") {
    return "";
  }
  return EVENT_CLASSES.find((item) => item.code === code)?.name ?? code;
}
