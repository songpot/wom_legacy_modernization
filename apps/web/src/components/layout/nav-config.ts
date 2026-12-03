/** Navigation structure copied from the legacy top-level menu. */

export interface NavLeaf {
  /** Route used as the Ant Design menu key. */
  key: string;
  label: string;
}

export interface NavGroup {
  key: string;
  label: string;
  children: NavLeaf[];
}

export const EVENT_INFO_ITEMS: NavLeaf[] = [
  { key: "/event-info/event", label: "Event" },
  { key: "/event-info/event-summary", label: "Event Summary" },
  { key: "/event-info/event-dashboard", label: "Event Dashboard" },
  {
    key: "/event-info/event-dashboard-by-system",
    label: "Event Dashboard By System",
  },
  { key: "/event-info/sy", label: "SY" },
];

export const MAIN_NAV_GROUPS: NavGroup[] = [
  { key: "event-info", label: "Event Info", children: EVENT_INFO_ITEMS },
  { key: "base-info", label: "Base Info", children: [{ key: "/base-info", label: "Base Info" }] },
  { key: "security", label: "Security", children: [{ key: "/security", label: "Security" }] },
];

/** Pages that exist as clearly marked placeholders in this phase. */
export const PLACEHOLDER_ROUTES: Record<string, { title: string; note: string }> = {
  "/event-info/event-summary": {
    title: "Event Summary",
    note: "Menu entry preserved from the legacy application. Business behaviour has not been provided for this phase, so the screen is a placeholder.",
  },
  "/event-info/event-dashboard": {
    title: "Event Dashboard",
    note: "Menu entry preserved from the legacy application. Dashboard metrics and layout have not been provided for this phase, so the screen is a placeholder.",
  },
  "/event-info/event-dashboard-by-system": {
    title: "Event Dashboard By System",
    note: "Menu entry preserved from the legacy application. System breakdown rules have not been provided for this phase, so the screen is a placeholder.",
  },
  "/event-info/sy": {
    title: "SY",
    note: "Menu entry preserved from the legacy application. The meaning of this menu item is unknown, so the screen is a placeholder pending clarification (OQ-05).",
  },
  "/base-info": {
    title: "Base Info",
    note: "Top-level navigation placeholder only. No Base Info screens were supplied for this phase.",
  },
  "/security": {
    title: "Security",
    note: "Top-level navigation placeholder only. No Security screens were supplied for this phase.",
  },
};
