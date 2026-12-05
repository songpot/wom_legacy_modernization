import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";

import {
  apiGet,
  classLabel,
  eventClasses,
  eventWithHistory,
  eventTypes,
  firstEvent,
  formatted,
  typeLabel,
  type DashboardDto,
  type EventRowDto,
  type MenuDto,
  type PageDto,
  type ProfileLikeDto,
  type ReferenceCodeDto,
  type ReferenceTypeDto,
  type SummaryDto,
  type SystemDashboardDto,
  type UserDto,
} from "./support/api";

/**
 * End-to-end suite for the WOM UI against the real POC backend.
 *
 * Every expected value comes from the API (same-origin BFF): no fixed event id,
 * row count, menu count or dictionary label. Fixed values only appear where the
 * test creates or rejects data (a synthetic "not found" id, a validation error).
 */

const EVENT_PATH = "/event-info/event";
const SYNTHETIC_PARTY_ID = "NW-E2E-PARTY-0001";
const SYNTHETIC_NOT_FOUND_ID = "NW-E2E-NOT-FOUND";

function rows(page: Page): Locator {
  return page.locator("tr.ant-table-row");
}

function resultsPanel(page: Page): Locator {
  return page.getByTestId("event-results-panel");
}

function totalText(page: Page): Locator {
  return page.getByTestId("grid-total-text");
}

/** Clicks a control that triggers an API request and waits for that response. */
async function clickAndWait(page: Page, testId: string, pathname: string): Promise<URL> {
  const responsePromise = page.waitForResponse(
    (candidate) =>
      candidate.request().method() === "GET" && new URL(candidate.url()).pathname === pathname,
  );
  await page.getByTestId(testId).click();
  const response = await responsePromise;
  return new URL(response.url());
}

async function search(page: Page): Promise<URL> {
  return clickAndWait(page, "search-button", "/api/wom/events");
}

async function reset(page: Page): Promise<URL> {
  return clickAndWait(page, "reset-button", "/api/wom/events");
}

async function pickDate(page: Page, fieldId: "fromEventDate" | "toEventDate", date: string) {
  const input = page.locator(`#${fieldId}`);
  await input.click();
  const panel = page.locator(".ant-picker-dropdown:visible").last();
  await expect(panel).toBeVisible();

  const target = new Date(date);
  const now = new Date();
  const monthsBack =
    (now.getFullYear() - target.getFullYear()) * 12 + (now.getMonth() - target.getMonth());
  for (let step = 0; step < Math.max(0, monthsBack); step += 1) {
    await panel.locator(".ant-picker-header-prev-btn").click();
  }

  await panel.locator(`td[title="${date}"]`).click();
  const okButton = panel.locator(".ant-picker-ok");
  if ((await okButton.count()) > 0) {
    await expect(okButton.first()).toBeEnabled();
    await okButton.first().click();
  }
  await expect(panel).toBeHidden();
}

/** Selects an option in an Ant Design select by its visible label. */
/**
 * Selects an option by its visible label. `search` must be false for a select
 * that is not searchable (its input filters by option value, so typing a label
 * would hide the very option we need).
 */
async function selectOption(page: Page, selectId: string, label: string, search = true): Promise<void> {
  const select = page.locator(`#${selectId}, [data-testid="${selectId}"]`).first();
  await select.click();
  const dropdown = page.locator(".ant-select-dropdown:visible").last();
  await expect(dropdown).toBeVisible();
  if (search) {
    // `#id` may resolve to the <input> itself (a Form.Item select) or to the
    // wrapper <div data-testid=…> (a standalone select).
    const inner = select.locator("input").first();
    if ((await inner.count()) > 0) await inner.fill(label);
    else await select.fill(label);
  }
  const option = dropdown.locator(`.ant-select-item-option[title="${label}"]`).first();
  await expect(option).toBeVisible();
  await option.click();
}

/** The panel summary carries the real total (the grid itself only holds one lot of 250). */
function lotSize(apiTotal: number): number {
  return Math.min(250, apiTotal);
}

async function openEventById(page: Page, id: number, request: APIRequestContext): Promise<void> {
  if (!(await page.getByTestId(`edit-event-${id}`).count())) {
    await page.locator("#normalisedEventId").fill(String(id));
    await search(page);
  }
  await page.getByTestId(`edit-event-${id}`).click();
  await expect(page.getByTestId("event-detail")).toBeVisible();
  // The detail screen fetches the record and its history in parallel.
  await expect(page.getByTestId("event-history-table")).toBeVisible();
}

test.beforeEach(async ({ page }) => {
  await page.goto(EVENT_PATH);
  await page.waitForSelector('html[data-hydrated="true"]');
  await expect(page.getByTestId("event-search-panel")).toBeVisible();
  await expect(resultsPanel(page)).toBeVisible();
  await expect(rows(page).first()).toBeVisible();
});

test.describe("Main navigation", () => {
  test("shows the legacy menu structure and submenus", async ({ page }) => {
    const navigation = page.getByTestId("main-navigation");
    await expect(navigation).toContainText("Event Info");
    await expect(navigation).toContainText("Base Info");
    await expect(navigation).toContainText("Security");

    const visiblePopup = () => page.locator(".ant-menu-submenu-popup:visible").last();

    await navigation.getByText("Event Info", { exact: true }).hover();
    await expect(visiblePopup()).toContainText("Event Summary");
    await expect(visiblePopup()).toContainText("Event Dashboard By System");
    await expect(visiblePopup().getByText("SY", { exact: true })).toBeVisible();

    await navigation.getByText("Base Info", { exact: true }).hover();
    await expect(visiblePopup()).toContainText("Reference Type");
    await expect(visiblePopup()).toContainText("Reference Code");

    await navigation.getByText("Security", { exact: true }).hover();
    await expect(visiblePopup()).toContainText("Profile");
    await expect(visiblePopup()).toContainText("Menu");
    await expect(visiblePopup()).toContainText("User");
  });
});

test.describe("Event search", () => {
  test("filters by Normalised Event Id", async ({ page, request }) => {
    const event = await firstEvent(request);
    await page.locator("#normalisedEventId").fill(String(event.normalisedEventId));
    await search(page);

    await expect(rows(page)).toHaveCount(1);
    await expect(rows(page).first()).toHaveAttribute("data-row-key", String(event.normalisedEventId));
  });

  test("filters by A Party Id", async ({ page, request }) => {
    const page0 = await apiGet<PageDto<EventRowDto>>(request, "events", { page: 0, size: 10 });
    const target = page0.items.find((item) => item.aPartyId);
    expect(target?.aPartyId, "seed data must contain at least one A Party Id").toBeTruthy();
    const partyId = target!.aPartyId!;

    const expected = await apiGet<PageDto<EventRowDto>>(request, "events", {
      aPartyId: partyId,
      page: 0,
      size: 1,
    });

    await page.locator("#aPartyId").fill(partyId);
    await search(page);

    await expect(resultsPanel(page)).toContainText(`${formatted(expected.total)} records match`);
    await expect(totalText(page)).toContainText(formatted(lotSize(expected.total)));
    const partyCells = await page.locator("tr.ant-table-row td:nth-child(2)").allInnerTexts();
    expect(partyCells.length).toBeGreaterThan(0);
    partyCells.forEach((text) => expect(text.trim()).toContain(partyId));
  });

  test("filters by date range", async ({ page, request }) => {
    const event = await firstEvent(request);
    const date = (event.eventStartDate ?? "").slice(0, 10);
    expect(date, "the first event must have an event start date").toMatch(/^\d{4}-\d{2}-\d{2}$/);

    // The legacy picker sends the selected day at 00:00:00 for both bounds.
    const expected = await apiGet<PageDto<EventRowDto>>(request, "events", {
      fromEventDate: `${date}T00:00:00`,
      toEventDate: `${date}T00:00:00`,
      page: 0,
      size: 1,
    });

    await pickDate(page, "fromEventDate", date);
    await pickDate(page, "toEventDate", date);
    await search(page);

    await expect(totalText(page)).toContainText(formatted(expected.total));
  });

  test("filters by Event Class and Event Type", async ({ page, request }) => {
    const classes = await eventClasses(request);
    const errorClass = classes.find((item) => item.referenceCode === 1);
    expect(errorClass, "EVENT_CLASS must contain the Error code").toBeTruthy();
    const errorLabel = errorClass!.shortName || errorClass!.fullName;

    const expectedErrors = await apiGet<PageDto<EventRowDto>>(request, "events", {
      eventClassCode: 1,
      page: 0,
      size: 1,
    });
    expect(expectedErrors.total).toBeGreaterThan(0);

    await selectOption(page, "eventClassCode", errorLabel, false);
    await search(page);

    await expect(resultsPanel(page)).toContainText(`${formatted(expectedErrors.total)} records match`);
    const classCells = await page.locator("tr.ant-table-row td:nth-child(6)").allInnerTexts();
    expect(classCells.length).toBeGreaterThan(0);
    classCells.forEach((text) => expect(text.trim()).toBe(errorLabel));

    await reset(page);

    const types = await eventTypes(request);
    const firstRow = (await apiGet<PageDto<EventRowDto>>(request, "events", { page: 0, size: 1 })).items[0]!;
    const label = typeLabel(types, firstRow.eventTypeCode);
    const expectedType = await apiGet<PageDto<EventRowDto>>(request, "events", {
      eventTypeCode: firstRow.eventTypeCode,
      page: 0,
      size: 1,
    });

    await selectOption(page, "eventTypeCode", label);
    await search(page);

    await expect(resultsPanel(page)).toContainText(`${formatted(expectedType.total)} records match`);
    const typeCells = await page.locator("tr.ant-table-row td:nth-child(7)").allInnerTexts();
    expect(typeCells.length).toBeGreaterThan(0);
    typeCells.forEach((text) => expect(text.trim()).toBe(label));
  });

  test("shows an empty result and disables export", async ({ page }) => {
    await page.locator("#normalisedEventId").fill(SYNTHETIC_NOT_FOUND_ID);
    await search(page);

    await expect(page.getByText("ไม่พบข้อมูล").first()).toBeVisible();
    await expect(rows(page)).toHaveCount(0);
    await expect(page.getByTestId("export-results-button")).toBeDisabled();
  });

  test("resets fields and restores the full lot", async ({ page, request }) => {
    const page0 = await apiGet<PageDto<EventRowDto>>(request, "events", { page: 0, size: 10 });
    const target = page0.items.find((item) => item.aPartyId);
    expect(target?.aPartyId).toBeTruthy();

    await page.locator("#aPartyId").fill(target!.aPartyId!);
    await search(page);
    await expect(page.locator("#aPartyId")).toHaveValue(target!.aPartyId!);

    await reset(page);

    await expect(page.locator("#aPartyId")).toHaveValue("");
    await expect(resultsPanel(page)).toContainText(`${formatted(page0.total)} records match`);
    await expect(totalText(page)).toContainText(formatted(lotSize(page0.total)));
    await expect(resultsPanel(page)).toContainText("Lot 1");
  });

  test("rejects a To Event Date earlier than From Event Date", async ({ page, request }) => {
    const page0 = await apiGet<PageDto<EventRowDto>>(request, "events", { page: 0, size: 1 });
    const today = new Date();
    const tomorrow = new Date(today.getTime() + 24 * 3600 * 1000);
    const iso = (value: Date) =>
      `${value.getFullYear()}-${String(value.getMonth() + 1).padStart(2, "0")}-${String(
        value.getDate(),
      ).padStart(2, "0")}`;

    await pickDate(page, "fromEventDate", iso(tomorrow));
    await pickDate(page, "toEventDate", iso(today));

    await expect(page.getByText("To Event Date must be on or after From Event Date")).toBeVisible();
    // A rejected form does not submit, so the grid keeps the current result.
    await page.getByTestId("search-button").click();
    await expect(resultsPanel(page)).toContainText(`${formatted(page0.total)} records match`);
  });
});

test.describe("Results grid", () => {
  test("pages, changes page size and uses the quick search", async ({ page, request }) => {
    const page0 = await apiGet<PageDto<EventRowDto>>(request, "events", { page: 0, size: 250 });

    await expect(rows(page)).toHaveCount(10);
    await expect(totalText(page)).toContainText("แสดงข้อมูล 1 ถึง 10");
    await expect(totalText(page)).toContainText(formatted(lotSize(page0.total)));
    await expect(resultsPanel(page)).toContainText(`${formatted(page0.total)} records match`);

    await page.getByRole("button", { name: "ถัดไป" }).click();
    await expect(totalText(page)).toContainText("แสดงข้อมูล 11 ถึง 20");

    await page.getByLabel("Page size").click();
    await page.locator('.ant-select-dropdown:visible [title="25"]').click();
    await expect(rows(page)).toHaveCount(25);

    const classes = await eventClasses(request);
    const label = classLabel(classes, page0.items[0]!.eventClassCode);
    await page.getByLabel("Quick search").fill(label);
    await expect(rows(page).first()).toContainText(label);
  });

  test("has no lot navigation buttons and keeps the Lot 1 bar", async ({ page }) => {
    await expect(resultsPanel(page)).toContainText("Lot 1");
    await expect(page.getByTestId("previous-lot-button")).toHaveCount(0);
    await expect(page.getByTestId("next-lot-button")).toHaveCount(0);
  });

  test("sorts by charge", async ({ page }) => {
    await page.getByRole("columnheader", { name: /Charge/ }).first().click();

    const values = (await page.locator("tr.ant-table-row td:nth-child(8)").allInnerTexts())
      .map((text) => text.trim())
      .map((text) => (text === "—" ? -1 : Number(text)));
    expect([...values].sort((left, right) => left - right)).toEqual(values);

    await page.getByRole("columnheader", { name: /Charge/ }).first().click();
    const descending = (await page.locator("tr.ant-table-row td:nth-child(8)").allInnerTexts())
      .map((text) => text.trim())
      .filter((text) => text !== "—")
      .map(Number);
    if (descending.length > 1) {
      expect(descending[0] ?? 0).toBeGreaterThanOrEqual(descending[descending.length - 1] ?? 0);
    }
  });

  test("exports the filtered result set", async ({ page, request }) => {
    const page0 = await apiGet<PageDto<EventRowDto>>(request, "events", { page: 0, size: 250 });
    const downloadPromise = page.waitForEvent("download");
    await page.getByTestId("export-results-button").click();
    const download = await downloadPromise;

    expect(download.suggestedFilename()).toMatch(/^event-info-export-\d{8}-\d{4}\.csv$/);
    const stream = await download.createReadStream();
    const chunks: Buffer[] = [];
    for await (const chunk of stream) chunks.push(Buffer.from(chunk));
    const content = Buffer.concat(chunks).toString("utf8");
    expect(content).toContain("External File Record Nr");
    // One header line plus one line per exported (lot) row.
    const lines = content.split("\r\n").filter((line) => line.trim());
    expect(lines.length).toBe(page0.items.length + 1);
  });
});

test.describe("Event detail", () => {
  test("opens the selected record with its history", async ({ page, request }) => {
    const event = await eventWithHistory(request);
    const history = await apiGet<unknown[]>(request, `events/${event.normalisedEventId}/history`);

    await openEventById(page, event.normalisedEventId, request);

    const detail = page.getByTestId("event-detail");
    await expect(detail).toContainText("Event Detail");
    await expect(detail).toContainText("Normalised Event Id");
    await expect(detail).toContainText("Error Message ID");
    await expect(detail).toContainText(String(event.normalisedEventId));

    const historyRows = page.getByTestId("event-history-table").locator("tr.ant-table-row");
    await expect(historyRows).toHaveCount(history.length);
  });

  test("is read-only: Save is disabled and fields cannot be edited", async ({ page, request }) => {
    const event = await firstEvent(request);
    await openEventById(page, event.normalisedEventId, request);

    await expect(page.getByTestId("detail-save")).toBeDisabled();
    await expect(page.getByTestId("event-detail")).toContainText("read-only");

    // Only the detail fields: the quick-search box lives inside the history grid.
    const inputs = page.locator('[data-testid="event-detail"] .wom-detail-row input');
    const count = await inputs.count();
    expect(count).toBeGreaterThan(5);
    for (let index = 0; index < count; index += 1) {
      const input = inputs.nth(index);
      const readOnly = await input.getAttribute("readonly");
      expect(readOnly !== null || (await input.isDisabled())).toBeTruthy();
    }
  });

  test("Cancel returns to the previous search state", async ({ page, request }) => {
    const page0 = await apiGet<PageDto<EventRowDto>>(request, "events", { page: 0, size: 10 });
    const target = page0.items.find((item) => item.aPartyId);
    const partyId = target!.aPartyId!;

    await page.locator("#aPartyId").fill(partyId);
    await search(page);
    const totalBefore = await totalText(page).innerText();

    await rows(page).first().locator(".wom-edit-button").click();
    await expect(page.getByTestId("event-detail")).toBeVisible();
    await page.getByTestId("detail-cancel").click();

    await expect(page.getByTestId("event-detail")).toBeHidden();
    await expect(totalText(page)).toHaveText(totalBefore);
    await expect(page.locator("#aPartyId")).toHaveValue(partyId);
  });

  test("shows ReOrder and Go Next Step for Error events without Grep", async ({ page, request }) => {
    const event = await firstEvent(request, 1);
    await openEventById(page, event.normalisedEventId, request);

    const detail = page.getByTestId("event-detail");
    await expect(detail).toContainText("Error");
    await expect(page.getByTestId("detail-save")).toBeVisible();
    await expect(page.getByTestId("detail-reorder")).toBeVisible();
    await expect(page.getByTestId("detail-go-next-step")).toBeVisible();
    await expect(page.getByTestId("detail-recallback")).toHaveCount(0);
    await expect(page.getByTestId("detail-grep")).toHaveCount(0);

    await page.getByTestId("detail-reorder").click();
    await expect(page.getByText(/ReOrder is a placeholder/)).toBeVisible();
    await page.getByTestId("detail-cancel").click();
  });

  test("shows Recallback for Success events and no Grep on any class", async ({ page, request }) => {
    const event = await firstEvent(request, 0);
    await openEventById(page, event.normalisedEventId, request);

    await expect(page.getByTestId("event-detail")).toContainText("Success");
    await expect(page.getByTestId("detail-recallback")).toBeVisible();
    await expect(page.getByTestId("detail-reorder")).toHaveCount(0);
    await expect(page.getByTestId("detail-grep")).toHaveCount(0);

    await page.getByTestId("detail-recallback").click();
    await expect(page.getByText(/Recallback is a placeholder/)).toBeVisible();
    await page.getByTestId("detail-cancel").click();
  });

  test("exports the detail view", async ({ page, request }) => {
    const event = await firstEvent(request);
    await openEventById(page, event.normalisedEventId, request);
    const downloadPromise = page.waitForEvent("download");
    await page.getByTestId("detail-export").click();
    const download = await downloadPromise;
    expect(download.suggestedFilename()).toMatch(
      new RegExp(`^event-info-detail-${event.normalisedEventId}-\\d{8}-\\d{4}\\.csv$`),
    );
  });
});

test.describe("Event Summary and Dashboards", () => {
  test("Event Summary aggregates events by class and type", async ({ page, request }) => {
    await page.goto("/event-info/event-summary");
    await page.waitForSelector('html[data-hydrated="true"]');

    const table = page.getByTestId("event-summary-table");
    await expect(table).toBeVisible();
    await expect(table.locator("tr.ant-table-row")).not.toHaveCount(0);

    const summary = await apiGet<SummaryDto[]>(request, "events/summary");
    const types = await eventTypes(request);
    const label = typeLabel(types, summary[0]!.eventTypeCode);

    await selectOption(page, "eventTypeCode", label);
    await clickAndWait(page, "summary-search-button", "/api/wom/events/summary");

    const typeCells = await table.locator("tr.ant-table-row td:nth-child(2)").allInnerTexts();
    expect(typeCells.length).toBeGreaterThan(0);
    typeCells.forEach((text) => expect(text.trim()).toBe(label));
  });

  test("Event Dashboard shows type totals and honours the time range", async ({ page, request }) => {
    await page.goto("/event-info/event-dashboard");
    await page.waitForSelector('html[data-hydrated="true"]');

    const table = page.getByTestId("event-dashboard-table");
    const apiRows = await apiGet<DashboardDto[]>(request, "events/dashboard");
    await expect(table.locator("tr.ant-table-row")).toHaveCount(Math.min(10, apiRows.length));

    // The SIT export is historical, so "Last 3 Hours" is expected to be empty:
    // the assertion compares the UI with the API for the exact window requested.
    const requestPromise = page.waitForRequest(
      (candidate) => new URL(candidate.url()).pathname === "/api/wom/events/dashboard",
    );
    await page.getByTestId("last-3-hours-button").click();
    const sent = new URL((await requestPromise).url());
    const windowRows = await apiGet<DashboardDto[]>(request, "events/dashboard", {
      fromEventDate: sent.searchParams.get("fromEventDate"),
      toEventDate: sent.searchParams.get("toEventDate"),
    });

    await expect(table.locator("tr.ant-table-row")).toHaveCount(Math.min(10, windowRows.length));
  });

  test("Event Dashboard By System lists the system breakdown", async ({ page, request }) => {
    await page.goto("/event-info/event-dashboard-by-system");
    await page.waitForSelector('html[data-hydrated="true"]');

    const table = page.getByTestId("by-system-table");
    const apiRows = await apiGet<SystemDashboardDto[]>(request, "events/dashboard-by-system");
    const systems = await table.locator("tr.ant-table-row td:nth-child(1)").allInnerTexts();
    expect(systems.map((text) => text.trim())).toEqual(apiRows.map((row) => row.system ?? ""));
  });

  test("SY Info reports a missing synthetic party and keeps FIX SY a placeholder", async ({ page }) => {
    await page.goto("/event-info/sy");
    await page.waitForSelector('html[data-hydrated="true"]');

    await page.getByTestId("sy-party-id").fill(SYNTHETIC_PARTY_ID);
    await page.getByTestId("fix-sy-button").click();
    await expect(page.getByTestId("sy-result")).toContainText(
      `ไม่พบข้อมูล SY สำหรับ A Party Id ${SYNTHETIC_PARTY_ID}`,
    );
    await expect(page.getByText("FIX SY remains a placeholder")).toBeVisible();
  });
});

test.describe("Base Info and Security", () => {
  test("Reference Type filters the type list", async ({ page, request }) => {
    await page.goto("/base-info/reference-type");
    await page.waitForSelector('html[data-hydrated="true"]');

    const types = await apiGet<PageDto<ReferenceTypeDto>>(request, "reference-types", {
      page: 0,
      size: 100,
    });
    const table = page.getByTestId("reference-type-table");
    await expect(table.locator("tr.ant-table-row")).toHaveCount(Math.min(10, types.total));

    await page.getByTestId("reference-type-input").fill("EVENT_CLASS");
    await page.getByTestId("reference-type-search-button").click();
    await expect(table.locator("tr.ant-table-row")).toHaveCount(1);
    await expect(table).toContainText("EVENT_CLASS");
  });

  test("Reference Code shows the EVENT_CLASS codes", async ({ page, request }) => {
    await page.goto("/base-info/reference-code");
    await page.waitForSelector('html[data-hydrated="true"]');

    const codes = await apiGet<ReferenceCodeDto[]>(request, "reference-codes/by-type/65");
    await selectOption(page, "reference-code-type", "EVENT_CLASS");
    await clickAndWait(page, "reference-code-search-button", "/api/wom/reference-codes");

    const table = page.getByTestId("reference-code-table");
    await expect(table.locator("tr.ant-table-row")).toHaveCount(codes.length);

    const fullNames = codes.map((code) => code.fullName);
    for (const name of fullNames) {
      await expect(table).toContainText(name);
    }
  });

  test("Profile and User screens list their records", async ({ page, request }) => {
    const profiles = await apiGet<PageDto<ProfileLikeDto>>(request, "profiles", {
      page: 0,
      size: 100,
    });
    await page.goto("/security/profile");
    await page.waitForSelector('html[data-hydrated="true"]');
    await expect(page.getByTestId("profile-table").locator("tr.ant-table-row")).toHaveCount(
      Math.min(10, profiles.total),
    );

    const users = await apiGet<PageDto<UserDto>>(request, "users", { page: 0, size: 100 });
    await page.goto("/security/user");
    await page.waitForSelector('html[data-hydrated="true"]');
    await expect(page.getByTestId("user-table")).toContainText("Administrator");

    const target = users.items[0]!;
    await page.getByTestId("user-name-input").fill(target.userName);
    await clickAndWait(page, "user-search-button", "/api/wom/users");
    await expect(page.getByTestId("user-table").locator("tr.ant-table-row")).toHaveCount(1);
    await expect(page.getByTestId("user-table")).toContainText(target.loginName);
  });

  test("Menu screen paginates and expands the menu tree", async ({ page, request }) => {
    await page.goto("/security/menu");
    await page.waitForSelector('html[data-hydrated="true"]');

    const menus = await apiGet<MenuDto[]>(request, "menus/all");
    const parents = menus.filter((menu) => menu.parentMenuId === null);
    const parent = parents.find((menu) => menus.some((child) => child.parentMenuId === menu.menuId))!;

    const table = page.getByTestId("menu-table");
    await expect(table.locator("tbody > tr.ant-table-row")).toHaveCount(Math.min(10, parents.length));
    await expect(totalText(page).last()).toContainText(formatted(menus.length));

    await page.getByTestId(`menu-expand-${parent.menuId}`).click();
    const nested = table.locator("tr.ant-table-expanded-row");
    await expect(nested).toBeVisible();
    const firstChild = menus.find((menu) => menu.parentMenuId === parent.menuId)!;
    await expect(nested).toContainText(firstChild.menuName);

    await page.getByTestId(`menu-expand-${parent.menuId}`).click();
    // Ant Design keeps the collapsed row in the DOM but hidden.
    await expect(nested).toBeHidden();

    await page.getByTestId("menu-name").fill(parent.menuName);
    await page.getByTestId("menu-search-button").click();
    // Read the whole row: the first cell is the expand-icon column.
    const filteredRows = await table.locator("tbody > tr.ant-table-row:visible").allInnerTexts();
    expect(filteredRows.length).toBeGreaterThan(0);
    filteredRows.forEach((text) =>
      expect(text.toLowerCase()).toContain(parent.menuName.toLowerCase()),
    );
  });

  test("Menu Add and Edit open the legacy forms", async ({ page, request }) => {
    await page.goto("/security/menu");
    await page.waitForSelector('html[data-hydrated="true"]');

    await page.getByTestId("menu-add-button").click();
    const form = page.getByTestId("menu-form");
    await expect(form).toBeVisible();
    // Menu IDs are assigned by the backend on save; the Add form has no value yet.
    await expect(page.getByTestId("menu-form-id")).toHaveValue("");
    await expect(page.getByTestId("menu-form-system")).toBeVisible();
    await page.getByTestId("menu-form-cancel").click();
    await expect(form).toBeHidden();

    const menus = await apiGet<MenuDto[]>(request, "menus/all");
    const eventInfo = menus.find((menu) => menu.menuName === "Event Info")!;
    await page.getByLabel(`Edit menu ${eventInfo.menuName}`).click();
    await expect(page.getByTestId("menu-form-id")).toHaveValue(String(eventInfo.menuId));
    await expect(page.getByTestId("menu-form-id")).toBeDisabled();
    await expect(page.getByTestId("menu-form-name")).toHaveValue(eventInfo.menuName);
    await expect(page.getByTestId("menu-form-url")).toHaveValue(eventInfo.url);
    await page.getByTestId("menu-form-cancel").click();
  });

  test("User Add, Edit and Change Password open the legacy forms", async ({ page, request }) => {
    const users = await apiGet<PageDto<UserDto>>(request, "users", { page: 0, size: 100 });
    const user = users.items[0]!;

    await page.goto("/security/user");
    await page.waitForSelector('html[data-hydrated="true"]');

    await page.getByTestId("user-add-button").click();
    const form = page.getByTestId("user-form");
    await expect(form).toBeVisible();
    await expect(page.getByTestId("user-form-operator-id")).toBeVisible();
    await expect(page.getByTestId("user-form-phone-work")).toBeVisible();
    await expect(page.getByTestId("user-form-email")).toBeVisible();
    await page.getByTestId("user-form-cancel").click();

    await page.getByLabel(`Edit user ${user.userName}`).click();
    await expect(page.getByTestId("user-form-name")).toHaveValue(user.userName);
    await expect(page.getByTestId("user-form-login")).toHaveValue(user.loginName);
    await expect(page.getByTestId("user-form-email")).toHaveValue(user.email ?? "");
    await page.getByTestId("user-form-cancel").click();

    await page.getByLabel(`Change password for ${user.userName}`).click();
    const passwordForm = page.getByTestId("password-form");
    await expect(passwordForm).toBeVisible();
    await page.getByTestId("password-form-password").fill("secret1");
    await page.getByTestId("password-form-confirm").fill("secret2");
    await page.getByTestId("password-form-save").click();
    await expect(page.getByText(/do not match/)).toBeVisible();
    // Cancel rather than save: the shared POC user's password is never changed by a test.
    await page.getByTestId("password-form-cancel").click();
  });

  test("Reference Type Add and Edit open the legacy forms", async ({ page }) => {
    await page.goto("/base-info/reference-type");
    await page.waitForSelector('html[data-hydrated="true"]');

    await page.getByTestId("reference-type-add-button").click();
    const form = page.getByTestId("reference-type-form");
    await expect(form).toBeVisible();
    await expect(page.getByTestId("reference-type-form-type-label")).toHaveValue("");
    await page.getByTestId("reference-type-form-cancel").click();

    await page.getByLabel("Edit reference type EVENT_CLASS").click();
    await expect(page.getByTestId("reference-type-form-type-label")).toHaveValue("EVENT_CLASS");
    await expect(page.getByTestId("reference-type-form-abbreviation")).toHaveValue("EVENT CLASS");
    await page.getByTestId("reference-type-form-cancel").click();
  });

  test("Reference Code requires a Reference Type before Add and opens Edit", async ({ page, request }) => {
    await page.goto("/base-info/reference-code");
    await page.waitForSelector('html[data-hydrated="true"]');

    const codes = await apiGet<ReferenceCodeDto[]>(request, "reference-codes/by-type/65");
    const queue = codes.find((code) => code.fullName === "QUEUE_EVENT");
    expect(queue, "EVENT_CLASS must contain QUEUE_EVENT").toBeTruthy();

    await selectOption(page, "reference-code-type", "EVENT_CLASS");
    const clear = page.getByTestId("reference-code-type").locator(".ant-select-clear");
    await page.getByTestId("reference-code-type").hover();
    await clear.click();
    await page.getByTestId("reference-code-add-button").click();
    await expect(page.getByText("กรุณาเลือก Reference Type ก่อนกดปุ่ม Add")).toBeVisible();
    await expect(page.getByTestId("reference-code-form")).toHaveCount(0);

    await selectOption(page, "reference-code-type", "EVENT_CLASS");
    await page.getByTestId("reference-code-add-button").click();
    await expect(page.getByTestId("reference-code-form")).toBeVisible();
    await expect(page.getByTestId("reference-code-form-enable")).toBeVisible();
    await page.getByTestId("reference-code-form-close").click();

    // Narrow the grid to EVENT_CLASS so the row is inside the first page.
    await clickAndWait(page, "reference-code-search-button", "/api/wom/reference-codes");
    await page.getByLabel(`Edit reference code ${queue!.fullName}`).click();
    await expect(page.getByTestId("reference-code-form-full-name")).toHaveValue(queue!.fullName);
    await expect(page.getByTestId("reference-code-form-child-code")).toHaveValue(
      queue!.childAttributeTypeId === null ? "" : String(queue!.childAttributeTypeId),
    );
    await page.getByTestId("reference-code-form-close").click();
  });

  test("Profile Add and Edit expose the role grid and the role form", async ({ page, request }) => {
    await page.goto("/security/profile");
    await page.waitForSelector('html[data-hydrated="true"]');

    await page.getByTestId("profile-add-button").click();
    await expect(page.getByTestId("profile-form")).toBeVisible();
    await expect(page.getByTestId("profile-role-table")).toContainText("ไม่พบข้อมูลที่ต้องการ");
    // A role can only be assigned once the profile has an id, so the screen asks
    // for the profile to be saved first instead of opening the role form.
    await page.getByTestId("profile-form-add-role").click();
    await expect(page.getByText("บันทึก Profile ก่อน จึงจะกำหนดสิทธิ์เมนูได้")).toBeVisible();
    await page.getByTestId("profile-form-cancel").click();

    const superUser = (await apiGet<PageDto<ProfileLikeDto>>(request, "profiles", {
      page: 0,
      size: 100,
    })).items.find((profile) => profile.profileName === "Super User")!;
    const detail = await apiGet<ProfileLikeDto>(request, `profiles/${superUser.profileId}`);

    await page.getByLabel(`Edit profile ${superUser.profileName}`).click();
    await expect(page.getByTestId("profile-form-name")).toHaveValue(superUser.profileName);
    const roleRows = page.getByTestId("profile-role-table").locator("tbody > tr.ant-table-row");
    await expect(roleRows).toHaveCount(detail.roles.length);
    await expect(page.getByTestId("profile-role-table")).toContainText("View Insert Update Delete");

    const firstRole = detail.roles[0]!;
    await page.getByLabel(`Edit role ${firstRole.menuName}`).click();
    await expect(page.getByTestId("role-form")).toBeVisible();
    await expect(page.getByTestId("role-form-menu")).toBeVisible();
    await page.getByTestId("role-form-cancel").click();
    await page.getByTestId("profile-form-cancel").click();
  });

  test("Login screen opens the Event Search screen", async ({ page }) => {
    await page.goto("/login");
    await page.waitForSelector('html[data-hydrated="true"]');

    const login = page.getByTestId("login-page");
    await expect(login).toContainText("Realtime PROV");
    await page.getByTestId("login-user").fill("user");
    await page.getByTestId("login-password").fill("password");
    await page.getByTestId("login-submit").click();

    await expect(page).toHaveURL(/\/event-info\/event$/);
    await expect(page.getByTestId("event-search-panel")).toBeVisible();

    await page.getByTestId("logout-button").click();
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByTestId("login-page")).toBeVisible();
  });
});
