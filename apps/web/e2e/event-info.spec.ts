import { expect, test, type Locator, type Page } from "@playwright/test";

const EVENT_PATH = "/event-info/event";
const TOTAL_ALL = 243;

function resultRows(page: Page): Locator {
  return page.locator("tr.ant-table-row");
}

function totalMatching(page: Page): Locator {
  return page.getByTestId("total-records-header");
}

function columnCells(page: Page, columnIndex: number): Locator {
  return page.locator(`tr.ant-table-row td:nth-child(${columnIndex})`);
}

async function search(page: Page) {
  await page.getByTestId("search-button").click();
}

async function openEventClassDropdown(page: Page) {
  await page.locator("#eventClassCode").click();
  await expect(page.locator(".ant-select-dropdown:visible")).toBeVisible();
}

async function openEventTypeDropdown(page: Page) {
  await page.locator("#eventTypeCode").click();
  await expect(page.locator(".ant-select-dropdown:visible")).toBeVisible();
}

async function pickDropdownOption(page: Page, label: string) {
  await page.locator(`.ant-select-dropdown:visible .ant-select-item-option[title="${label}"]`).click();
}

/** Opens the AntD date/time panel and picks a Gregorian calendar date. */
async function pickDate(
  page: Page,
  fieldId: "fromEventDate" | "toEventDate",
  target: { year: number; month: number; day: number },
) {
  await page.locator(`#${fieldId}`).click();
  const panel = page.locator(".ant-picker-dropdown:visible").last();
  await expect(panel).toBeVisible();

  const now = new Date();
  const monthsBack =
    (now.getFullYear() - target.year) * 12 + (now.getMonth() - target.month);

  for (let step = 0; step < Math.max(0, monthsBack); step += 1) {
    await panel.locator(".ant-picker-header-prev-btn").click();
  }

  const isoDay = `${target.year}-${String(target.month + 1).padStart(2, "0")}-${String(
    target.day,
  ).padStart(2, "0")}`;
  await panel.locator(`td[title="${isoDay}"]`).click();

  // With showTime the panel needs confirming; Ant Design v6 puts the
  // .ant-picker-ok class on the OK button itself.
  const okButton = panel.locator(".ant-picker-ok");
  if ((await okButton.count()) > 0) {
    await expect(okButton.first()).toBeEnabled();
    await okButton.first().click();
  }
  await expect(panel).toBeHidden();
}

test.beforeEach(async ({ page }) => {
  await page.goto(EVENT_PATH);
  // The screens are statically prerendered; wait for React to attach handlers.
  await page.waitForSelector('html[data-hydrated="true"]');
  await expect(page.getByTestId("event-search-panel")).toBeVisible();
  await expect(totalMatching(page)).toHaveText(String(TOTAL_ALL));
});

test.describe("Main navigation", () => {
  test("shows the legacy top-level menus and opens the Event submenu", async ({ page }) => {
    const navigation = page.getByTestId("main-navigation");
    await expect(navigation).toContainText("Event Info");
    await expect(navigation).toContainText("Base Info");
    await expect(navigation).toContainText("Security");

    await navigation.getByText("Event Info", { exact: true }).hover();
    const popup = page.locator(".ant-menu-submenu-popup:visible");
    await expect(popup).toBeVisible();
    await expect(popup).toContainText("Event Summary");
    await expect(popup).toContainText("Event Dashboard");
    await expect(popup).toContainText("Event Dashboard By System");
    await expect(popup.getByText("SY", { exact: true })).toBeVisible();
  });

  test("opens a placeholder screen and returns to Event", async ({ page }) => {
    const navigation = page.getByTestId("main-navigation");
    await navigation.getByText("Event Info", { exact: true }).hover();
    await page
      .locator(".ant-menu-submenu-popup:visible")
      .getByText("Event Summary", { exact: true })
      .click();

    await expect(page.getByTestId("placeholder-screen")).toBeVisible();
    await expect(page.getByTestId("page-title")).toHaveText("Event Summary");

    await navigation.getByText("Event Info", { exact: true }).hover();
    await page
      .locator(".ant-menu-submenu-popup:visible")
      .getByText("Event", { exact: true })
      .click();

    await expect(page.getByTestId("event-search-panel")).toBeVisible();
  });
});

test.describe("Event search", () => {
  test("filters by Normalised Event Id", async ({ page }) => {
    await page.locator("#normalisedEventId").fill("410000000123");
    await search(page);

    await expect(totalMatching(page)).toHaveText("1");
    await expect(resultRows(page)).toHaveCount(1);
    await expect(resultRows(page).first()).toHaveAttribute("data-row-key", "410000000123");
  });

  test("filters by A Party Id", async ({ page }) => {
    await page.locator("#aPartyId").fill("A3000000001");
    await search(page);

    await expect(totalMatching(page)).toHaveText("7");
    const rows = resultRows(page);
    await expect(rows).toHaveCount(7);
    await expect(rows.first()).toContainText("A3000000001");
  });

  test("filters by date range", async ({ page }) => {
    await pickDate(page, "fromEventDate", { year: 2026, month: 9, day: 1 });
    await pickDate(page, "toEventDate", { year: 2026, month: 9, day: 5 });
    await search(page);

    const total = Number(await totalMatching(page).innerText());
    expect(total).toBeGreaterThan(0);
    expect(total).toBeLessThan(TOTAL_ALL);
    await expect(resultRows(page).first()).toContainText("/10/2569");
  });

  test("filters by Event Class", async ({ page }) => {
    await openEventClassDropdown(page);
    await pickDropdownOption(page, "RVS — Reversal");
    await search(page);

    const total = Number(await totalMatching(page).innerText());
    expect(total).toBeGreaterThan(0);
    expect(total).toBeLessThan(TOTAL_ALL);
    for (const text of await columnCells(page, 6).allInnerTexts()) {
      expect(text.trim()).toBe("Reversal");
    }
  });

  test("filters by Event Type", async ({ page }) => {
    await openEventTypeDropdown(page);
    await pickDropdownOption(page, "STL — Settlement");
    await search(page);

    const total = Number(await totalMatching(page).innerText());
    expect(total).toBeGreaterThan(0);
    expect(total).toBeLessThan(TOTAL_ALL);
    for (const text of await columnCells(page, 7).allInnerTexts()) {
      expect(text.trim()).toBe("Settlement");
    }
  });

  test("shows an empty result and disables export", async ({ page }) => {
    await page.locator("#normalisedEventId").fill("ZZZ-NOT-FOUND");
    await search(page);

    await expect(totalMatching(page)).toHaveText("0");
    await expect(resultRows(page)).toHaveCount(0);
    await expect(page.getByText("No events match the search criteria.")).toBeVisible();
    await expect(page.getByTestId("export-results-button")).toBeDisabled();
  });

  test("resets every search field and restores the full result set", async ({ page }) => {
    await page.locator("#aPartyId").fill("A3000000001");
    await openEventClassDropdown(page);
    await pickDropdownOption(page, "CRD — Credit");
    await search(page);
    await expect(totalMatching(page)).not.toHaveText(String(TOTAL_ALL));

    await page.getByTestId("reset-button").click();

    await expect(page.locator("#aPartyId")).toHaveValue("");
    await expect(totalMatching(page)).toHaveText(String(TOTAL_ALL));
    await expect(resultRows(page)).toHaveCount(25);
    await expect(page.getByTestId("lot-summary")).toContainText("Lot 1 of 3");
  });

  test("rejects a To Event Date earlier than From Event Date", async ({ page }) => {
    await pickDate(page, "fromEventDate", { year: 2026, month: 9, day: 31 });
    await pickDate(page, "toEventDate", { year: 2026, month: 9, day: 1 });

    await expect(
      page.getByText("To Event Date must be on or after From Event Date"),
    ).toBeVisible();

    await search(page);
    await expect(totalMatching(page)).toHaveText(String(TOTAL_ALL));
  });
});

test.describe("Results grid", () => {
  test("paginates within a lot and changes page size", async ({ page }) => {
    await expect(page.getByTestId("lot-summary")).toContainText("Lot 1 of 3");
    await expect(resultRows(page)).toHaveCount(25);

    await page.locator(".ant-pagination-item-2").click();
    await expect(page.locator(".ant-pagination-item-2")).toHaveClass(/ant-pagination-item-active/);
    await expect(resultRows(page)).toHaveCount(25);

    await page.locator(".ant-pagination-options .ant-select").click();
    await page
      .locator(".ant-select-dropdown:visible .ant-select-item-option")
      .filter({ hasText: "50" })
      .first()
      .click();

    await expect(resultRows(page)).toHaveCount(50);
    await expect(page.locator(".ant-pagination-item-1")).toHaveClass(/ant-pagination-item-active/);
  });

  test("navigates between lots", async ({ page }) => {
    await expect(page.getByTestId("previous-lot-button")).toBeDisabled();

    await page.getByTestId("next-lot-button").click();
    await expect(page.getByTestId("lot-summary")).toContainText("Lot 2 of 3");
    await expect(page.getByTestId("previous-lot-button")).toBeEnabled();
    await expect(resultRows(page)).toHaveCount(25);

    await page.getByTestId("next-lot-button").click();
    await expect(page.getByTestId("lot-summary")).toContainText("Lot 3 of 3");
    await expect(page.getByTestId("next-lot-button")).toBeDisabled();
    await expect(resultRows(page)).toHaveCount(25);

    await page.getByTestId("previous-lot-button").click();
    await expect(page.getByTestId("lot-summary")).toContainText("Lot 2 of 3");
  });

  test("sorts by Charge ascending and descending", async ({ page }) => {
    const chargeHeader = page.getByRole("columnheader", { name: /Charge/ }).first();
    await chargeHeader.click();

    const ascending = (await columnCells(page, 8).allInnerTexts())
      .map((text) => text.trim())
      .filter((text) => text !== "—")
      .map(Number);
    expect(ascending.length).toBeGreaterThan(5);
    expect([...ascending].sort((left, right) => left - right)).toEqual(ascending);

    await chargeHeader.click();
    const descending = (await columnCells(page, 8).allInnerTexts())
      .map((text) => text.trim())
      .filter((text) => text !== "—")
      .map(Number);
    expect(descending[0]).toBeGreaterThan(400);
  });

  test("exports the filtered result set", async ({ page }) => {
    await page.locator("#eventClassCode").click();
    await pickDropdownOption(page, "RVS — Reversal");
    await search(page);

    const downloadPromise = page.waitForEvent("download");
    await page.getByTestId("export-results-button").click();
    const download = await downloadPromise;

    expect(download.suggestedFilename()).toMatch(/^event-info-export-\d{8}-\d{4}\.csv$/);
    const stream = await download.createReadStream();
    const chunks: Buffer[] = [];
    for await (const chunk of stream) {
      chunks.push(Buffer.from(chunk));
    }
    const content = Buffer.concat(chunks).toString("utf8");
    expect(content).toContain("External File Record Nr,A Party Id");
    expect(content).toContain("Reversal");
    expect(content.split("\r\n").filter((line) => line.trim().length > 0).length).toBeGreaterThan(20);
  });
});

test.describe("Event detail", () => {
  test("opens the selected record with its Event History", async ({ page }) => {
    await page.locator("#normalisedEventId").fill("410000000000");
    await search(page);
    await page.getByTestId("edit-event-410000000000").click();

    const dialog = page.getByRole("dialog");
    await expect(dialog).toBeVisible();
    await expect(dialog).toContainText("410000000000");
    await expect(dialog).toContainText("Normalised Event Id");
    await expect(dialog).toContainText("Parent Normalised Event Id");
    await expect(dialog).toContainText("External File Record Nr");
    await expect(dialog).toContainText("Event History");

    const historyTable = page.getByTestId("event-history-table");
    await expect(historyTable.locator("tr.ant-table-row")).toHaveCount(2);
    await expect(historyTable).toContainText("EH-410000000000-1");
    await expect(historyTable).not.toContainText("No Event History records");
  });

  test("applies mock edits and keeps them for the session", async ({ page }) => {
    await page.locator("#normalisedEventId").fill("410000000042");
    await search(page);
    await page.getByTestId("edit-event-410000000042").click();

    const dialog = page.getByRole("dialog");
    await expect(dialog).toBeVisible();
    await page.getByTestId("detail-a-party-name").fill("Mock edited party");
    await page.getByTestId("detail-apply-mock").click();
    await expect(page.getByText("Mock changes applied to this browser session only.")).toBeVisible();
    await page.getByTestId("detail-cancel").click();
    await expect(dialog).toBeHidden();

    await page.getByTestId("edit-event-410000000042").click();
    await expect(page.getByTestId("detail-a-party-name")).toHaveValue("Mock edited party");
    await page.getByTestId("detail-cancel").click();
  });

  test("Cancel returns to the previous search state", async ({ page }) => {
    await openEventClassDropdown(page);
    await pickDropdownOption(page, "DBT — Debit");
    await search(page);
    const totalBefore = await totalMatching(page).innerText();
    const rowsBefore = await resultRows(page).count();

    await resultRows(page).first().locator("button", { hasText: "Edit" }).first().click();
    await expect(page.getByRole("dialog")).toBeVisible();
    await page.getByTestId("detail-cancel").click();

    await expect(page.getByRole("dialog")).toBeHidden();
    await expect(totalMatching(page)).toHaveText(totalBefore);
    await expect(resultRows(page)).toHaveCount(rowsBefore);
    await expect(page.locator(".ant-select-content").filter({ hasText: "DBT" })).toHaveCount(1);
  });

  test("marks the undocumented green action as a placeholder", async ({ page }) => {
    await page.getByTestId("edit-event-410000000000").click();
    await expect(page.getByRole("dialog")).toBeVisible();
    await expect(page.getByTestId("detail-placeholder-action")).toBeVisible();
    await expect(page.getByTestId("detail-placeholder-action")).toBeEnabled();
    await page.getByTestId("detail-cancel").click();
  });

  test("exports the detail view", async ({ page }) => {
    await page.getByTestId("edit-event-410000000000").click();
    await expect(page.getByRole("dialog")).toBeVisible();

    const downloadPromise = page.waitForEvent("download");
    await page.getByTestId("detail-export").click();
    const download = await downloadPromise;

    expect(download.suggestedFilename()).toMatch(/^event-info-detail-410000000000-\d{8}-\d{4}\.csv$/);
  });
});
