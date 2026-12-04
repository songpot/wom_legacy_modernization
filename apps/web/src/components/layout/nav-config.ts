/** Navigation structure reproduced from the legacy screenshots (legacy/ui/*.png). */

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

export const BASE_INFO_ITEMS: NavLeaf[] = [
  { key: "/base-info/reference-type", label: "Reference Type" },
  { key: "/base-info/reference-code", label: "Reference Code" },
];

export const SECURITY_ITEMS: NavLeaf[] = [
  { key: "/security/profile", label: "Profile" },
  { key: "/security/menu", label: "Menu" },
  { key: "/security/user", label: "User" },
];

export const MAIN_NAV_GROUPS: NavGroup[] = [
  { key: "event-info", label: "Event Info", children: EVENT_INFO_ITEMS },
  { key: "base-info", label: "Base Info", children: BASE_INFO_ITEMS },
  { key: "security", label: "Security", children: SECURITY_ITEMS },
];

export const PAGE_TITLES: Record<string, { title: string; breadcrumb: string; section: string }> = {
  "/event-info/event": {
    title: "Event Search",
    breadcrumb: "Event Info / Event",
    section: "Event Info",
  },
  "/event-info/event-summary": {
    title: "Normalised Event Summary Search",
    breadcrumb: "Event Info / Event Summary",
    section: "Event Info",
  },
  "/event-info/event-dashboard": {
    title: "Event Dashboard Search",
    breadcrumb: "Event Info / Event Dashboard",
    section: "Event Info",
  },
  "/event-info/event-dashboard-by-system": {
    title: "Event Dashboard By System Search",
    breadcrumb: "Event Info / Event Dashboard By System",
    section: "Event Info",
  },
  "/event-info/sy": {
    title: "SY Info",
    breadcrumb: "Event Info / SY",
    section: "Event Info",
  },
  "/base-info/reference-type": {
    title: "Reference Type Info",
    breadcrumb: "Base Info / Reference Type",
    section: "Base Info",
  },
  "/base-info/reference-code": {
    title: "รหัสอ้างอิง",
    breadcrumb: "Base Info / Reference Code",
    section: "Base Info",
  },
  "/security/profile": {
    title: "Profile Info",
    breadcrumb: "Security / Profile",
    section: "Security",
  },
  "/security/menu": {
    title: "Menu",
    breadcrumb: "Security / Menu",
    section: "Security",
  },
  "/security/user": {
    title: "User Info",
    breadcrumb: "Security / User",
    section: "Security",
  },
};
