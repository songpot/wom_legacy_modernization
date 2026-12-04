/**
 * SYNTHETIC profile → menu role rows for Security > Profile.
 *
 * The legacy screenshot for "Super User" shows Event Info at level 1 and its
 * five children at level 2, each with "View Insert Update Delete". The same
 * shape is reused for the other profiles because no other role screenshot was
 * supplied.
 */

export interface ProfileRoleRow {
  key: string;
  menu: string;
  level: number;
  permission: string;
}

export const PROFILE_MENU_OPTIONS = [
  "Event Info",
  "Event",
  "Event Sumamry",
  "Event Dashboard",
  "Event Dashboard By System",
  "SY",
  "Base Info",
  "Reference Type",
  "Reference Code",
  "Security",
  "Profile",
  "Menu",
  "User",
] as const;

const ROLE_MENUS: Array<[string, number]> = [
  ["Event Info", 1],
  ["Event", 2],
  ["Event Sumamry", 2],
  ["Event Dashboard", 2],
  ["Event Dashboard By System", 2],
  ["SY", 2],
];

export const PERMISSIONS = ["View", "Insert", "Update", "Delete"] as const;

export function getProfileRoles(profile: string | null | undefined): ProfileRoleRow[] {
  if (!profile) return [];
  return ROLE_MENUS.map(([menu, level]) => ({
    key: `${profile}-${menu}`,
    menu,
    level,
    permission: PERMISSIONS.join(" "),
  }));
}
