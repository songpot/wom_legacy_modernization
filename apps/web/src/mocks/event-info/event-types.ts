/**
 * Event Type names observed in the legacy screenshots (Event, Event Summary,
 * Event Dashboard and Event Detail). The authoritative table is the
 * NORMALISED_EVENT_TYPE_ID reference type, which was not exported, so this list is
 * only what could be read from the provided screens.
 */

export interface EventTypeOption {
  code: string;
  name: string;
}

export const EVENT_TYPES: readonly EventTypeOption[] = [
  { code: "1001", name: "SCG SY" },
  { code: "1002", name: "SCG UnSubscribe Product" },
  { code: "1003", name: "WOM SubActivation" },
  { code: "1004", name: "WOM Notify" },
  { code: "1005", name: "HLR List" },
  { code: "1006", name: "HLR Login" },
  { code: "1007", name: "HLR Logout" },
  { code: "1008", name: "HLR First Activation" },
  { code: "1009", name: "HLR Activate" },
  { code: "1010", name: "HLR Multi Sim" },
  { code: "1011", name: "HLR Change MSISDN" },
  { code: "1012", name: "HLR Change IMSI" },
  { code: "1013", name: "HLR Terminate By MSISDN" },
  { code: "1014", name: "HLR Terminate By IMSI" },
  { code: "1015", name: "HLR Bar 3Province Southern" },
  { code: "1016", name: "HLR Bar IR Voice SMS" },
  { code: "1017", name: "HLR Suspend L1 -> Suspend L2" },
  { code: "1018", name: "HLR Suspend L2 -> Active" },
  { code: "1019", name: "OCS Subscriber Activate" },
  { code: "1020", name: "OCS ChangeSubInfo" },
];

export function getEventTypeName(code: string | null | undefined): string {
  if (!code) {
    return "";
  }
  return EVENT_TYPES.find((item) => item.code === code)?.name ?? code;
}
