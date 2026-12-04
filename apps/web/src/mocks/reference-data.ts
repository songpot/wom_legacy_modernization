/**
 * SYNTHETIC rows for Base Info (Reference Type / Reference Code) and
 * Security (Profile / Menu / User).
 *
 * Row values are copied where the screenshots show them (EVENT_CLASS codes,
 * profile names, the top of the menu tree, sample user rows); the rest is
 * generated to fill the grids. Nothing here is a real WOM export.
 */

export interface ReferenceTypeRow {
  key: string;
  typeId: string;
  typeLabel: string;
  abbreviation: string;
  description: string;
  lastModified: string;
}

export interface ReferenceCodeRow {
  key: string;
  fullName: string;
  shortName: string;
  detail: string;
  referenceType: string;
  referenceCode: string;
  lastModified: string;
  enabled: boolean;
}

export interface ProfileRow {
  key: string;
  profile: string;
  description: string;
  lastModified: string;
}

export interface MenuRow {
  key: string;
  menuId: string;
  menuName: string;
  description: string;
  url: string;
  level: number;
  order: number;
  system: string;
  parentMenu: string;
  lastModified: string;
}

export interface UserRow {
  key: string;
  operatorId: string;
  userName: string;
  loginName: string;
  profile: string;
  phoneWork: string;
  phoneMobile: string;
  email: string;
  status: string;
}

export const REFERENCE_TYPES: readonly ReferenceTypeRow[] = [
  { key: "44", typeId: "44", typeLabel: "BULK_LOAD_STATUS", abbreviation: "BULK_LOAD_STATUS", description: "BULK_LOAD_STATUS", lastModified: "07/05/2561 11:36:53" },
  { key: "41", typeId: "41", typeLabel: "BULK_LOAD_TYPE", abbreviation: "BULK_LOAD_TYPE", description: "BULK_LOAD_TYPE", lastModified: "07/05/2561 11:36:53" },
  { key: "2000", typeId: "2000", typeLabel: "CREDIT_LIMTT_TYPE", abbreviation: "CREDIT_LIMTT_TYPE", description: "CREDIT_LIMTT_TYPE", lastModified: "06/07/2563 12:06:35" },
  { key: "2002", typeId: "2002", typeLabel: "CREDIT_UNIT", abbreviation: "CREDIT_UNIT", description: "CREDIT_UNIT", lastModified: "14/05/2561 09:18:04" },
  { key: "65", typeId: "65", typeLabel: "EVENT_CLASS", abbreviation: "EVENT CLASS", description: "A general classification of the event that is used for reporting purposes.", lastModified: "29/07/2540 11:40:03" },
  { key: "60038", typeId: "60038", typeLabel: "GSM_NE_TYPE", abbreviation: "GSM NE TYPE", description: "The type of the GSM event for charging purposes \\n\\n$Revision: 4.0 $", lastModified: "01/11/2556 10:26:56" },
  { key: "24", typeId: "24", typeLabel: "MENU_SHOW", abbreviation: "MENU_SHOW", description: "MENU_SHOW", lastModified: "12/01/2558 15:07:32" },
  { key: "20034", typeId: "20034", typeLabel: "NORMALISED_EVENT_TYPE_ID", abbreviation: "NORMALISED_EVENT_TYPE_ID", description: "The type of the NORMALISED_EVENT_TYPE_ID charging purposes \\n\\n$Revision: 4.0 $", lastModified: "01/11/2556 10:26:56" },
  { key: "66", typeId: "66", typeLabel: "PARTY_TYPE", abbreviation: "PARTY TYPE", description: "Type of party", lastModified: "29/07/2540 11:40:03" },
  { key: "67", typeId: "67", typeLabel: "PAYMENT_TYPE", abbreviation: "PAYMENT TYPE", description: "Payment channel type", lastModified: "03/02/2562 09:11:20" },
  { key: "68", typeId: "68", typeLabel: "REPLY_CLASS", abbreviation: "REPLY CLASS", description: "Reply classification", lastModified: "03/02/2562 09:11:20" },
  { key: "69", typeId: "69", typeLabel: "SERVICE_TYPE", abbreviation: "SERVICE TYPE", description: "Service type reference", lastModified: "11/09/2563 16:45:02" },
  { key: "70", typeId: "70", typeLabel: "SYSTEM_TYPE", abbreviation: "SYSTEM TYPE", description: "Downstream system reference", lastModified: "11/09/2563 16:45:02" },
];

export const REFERENCE_CODES: readonly ReferenceCodeRow[] = [
  { key: "QUEUE_EVENT", fullName: "QUEUE_EVENT", shortName: "Queue", detail: "Queue event", referenceType: "EVENT_CLASS", referenceCode: "-2", lastModified: "06/07/2563 12:07:15", enabled: true },
  { key: "PROCESS_EVENT", fullName: "PROCESS_EVENT", shortName: "Process", detail: "Process event", referenceType: "EVENT_CLASS", referenceCode: "-1", lastModified: "29/07/2540 11:40:03", enabled: true },
  { key: "SUCCESS_EVENT", fullName: "SUCCESS_EVENT", shortName: "Success", detail: "Success event", referenceType: "EVENT_CLASS", referenceCode: "0", lastModified: "29/07/2540 11:40:03", enabled: true },
  { key: "ERROR_EVENT", fullName: "ERROR_EVENT", shortName: "Error", detail: "Error event", referenceType: "EVENT_CLASS", referenceCode: "1", lastModified: "29/07/2540 11:40:03", enabled: true },
];

export const PROFILES: readonly ProfileRow[] = [
  { key: "Billing", profile: "Billing", description: "Run Report For Billing", lastModified: "2020-07-06 12:04:55" },
  { key: "Full Menu", profile: "Full Menu", description: "Access all menu", lastModified: "" },
  { key: "Report", profile: "Report", description: "Run, Schedule and View Report", lastModified: "" },
  { key: "Report Config", profile: "Report Config", description: "Report setup and configuration", lastModified: "" },
  { key: "Super User", profile: "Super User", description: "Super User", lastModified: "2020-11-03 14:37:52" },
  { key: "User View Only", profile: "User View Only", description: "User View Only", lastModified: "2020-05-11 11:50:30" },
];

const MENU_CHILDREN: Array<[string, string, string]> = [
  ["Customer", "Manage Customer", "customer.php"],
  ["Event", "Event", "normalised_event.php"],
  ["Event Summary", "Summary", "normalised_event_summary.php"],
  ["Payment", "Manage Payment", "payment.php"],
  ["Event Dashboard", "Dashboard", "normalised_event_dashboard.php"],
  ["Event Dashboard By System", "Dashboard By System", "normalised_event_dashboard_by_system.php"],
  ["SY Info", "SY Info", "sy_info.php"],
  ["SY Fix", "Fix SY", "sy_fix.php"],
];

const MENU_EXTRA: Array<[string, string, string]> = [
  ["Base Info", "Reference data", "reference_type.php"],
  ["Reference Type", "Reference type maintenance", "reference_type.php"],
  ["Reference Code", "Reference code maintenance", "reference_code.php"],
  ["Security", "Security maintenance", "profile.php"],
  ["Profile", "Profile maintenance", "profile.php"],
  ["User", "User maintenance", "user.php"],
  ["Report", "Report menu", "report.php"],
  ["Report Config", "Report configuration", "report_config.php"],
];

function buildMenus(): MenuRow[] {
  const rows: MenuRow[] = [
    {
      key: "1",
      menuId: "1",
      menuName: "Event Info",
      description: "Event Info",
      url: "#1",
      level: 1,
      order: 1,
      system: "RTC WOM",
      parentMenu: "",
      lastModified: "2020-07-06 12:05:56",
    },
  ];

  MENU_CHILDREN.forEach(([name, description, url], index) => {
    rows.push({
      key: String(145 + index),
      menuId: String(145 + index),
      menuName: name,
      description,
      url,
      level: 2,
      order: index + 1,
      system: "RTC WOM",
      parentMenu: "1",
      lastModified: index % 3 === 0 ? "" : "2020-05-11 21:39:17",
    });
  });

  MENU_EXTRA.forEach(([name, description, url], index) => {
    rows.push({
      key: String(200 + index),
      menuId: String(200 + index),
      menuName: name,
      description,
      url,
      level: index < 4 ? 1 : 2,
      order: index + 1,
      system: "RTC WOM",
      parentMenu: index < 4 ? "" : "200",
      lastModified: index % 2 === 0 ? "2020-05-11 21:39:17" : "",
    });
  });

  // Fill up to the 51 rows shown by the legacy Menu screen. The filler rows hang
  // under Base Info so the Event Info tree keeps the entries from the screenshot.
  let next = rows.length;
  while (rows.length < 51) {
    rows.push({
      key: String(400 + next),
      menuId: String(400 + next),
      menuName: `Menu ${next + 1}`,
      description: "Legacy menu entry",
      url: `menu_${next + 1}.php`,
      level: 2,
      order: next,
      system: "RTC WOM",
      parentMenu: "200",
      lastModified: "",
    });
    next += 1;
  }

  return rows;
}

const USER_NAMES: Array<[string, string, string]> = [
  ["789078", "89789", "Full Menu"],
  ["Administrator", "Administrator", "Full Menu"],
  ["Developer", "Developer", "Report Config"],
  ["Napason Jirapornpanich", "napason.j", "Super User"],
  ["New User", "New User", "Report"],
  ["Parin.k", "Parin.k", "Full Menu"],
  ["Patdanai", "Patdanai", "Super User"],
  ["SOC_Billone", "SOC_Billone", "Full Menu"],
];

function buildUsers(): UserRow[] {
  const rows: UserRow[] = USER_NAMES.map(([userName, loginName, profile], index) => ({
    key: `${userName}-${index}`,
    operatorId: String(index),
    userName,
    loginName,
    profile,
    phoneWork: "",
    phoneMobile: "",
    email: index === 0 ? "789078@mail.com" : "",
    status: "Active",
  }));

  for (let index = rows.length; index < 48; index += 1) {
    rows.push({
      key: `user-${index}`,
      operatorId: String(index),
      userName: `user${String(index + 1).padStart(3, "0")}`,
      loginName: `user${String(index + 1).padStart(3, "0")}`,
      profile: PROFILES[index % PROFILES.length]!.profile,
      phoneWork: "",
      phoneMobile: "",
      email: "",
      status: index % 17 === 0 ? "Inactive" : "Active",
    });
  }

  return rows;
}

export const MENUS: readonly MenuRow[] = buildMenus();
export const USERS: readonly UserRow[] = buildUsers();
