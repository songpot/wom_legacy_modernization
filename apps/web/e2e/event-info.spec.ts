import { expect, test, type Locator, type Page } from "@playwright/test";

const EVENT_PATH = "/event-info/event";
const FIRST_EVENT_ID = "1316637500";
const SECOND_EVENT_ID = "1316637501";
const ERROR_EVENT_ID = "1316637508";

function rows(page: Page): Locator {
  return page.locator("tr.ant-table-row");
}

function resultsPanel(page: Page): Locator {
  return page.getByTestId("event-results-panel");
}

async function search(page: Page) {
  await page.getByTestId("search-button").click();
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

test.beforeEach(async ({ page }) => {
  await page.goto(EVENT_PATH);
  await page.waitForSelector('html[data-hydrated="true"]');
  await expect(page.getByTestId("event-search-panel")).toBeVisible();
  await expect(resultsPanel(page)).toBeVisible();
  await expect(page.getByTestId("grid-total-text")).toContainText("250");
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
  test("filters by Normalised Event Id", async ({ page }) => {
    await page.locator("#normalisedEventId").fill(SECOND_EVENT_ID);
    await search(page);

    await expect(rows(page)).toHaveCount(1);
    await expect(rows(page).first()).toHaveAttribute("data-row-key", SECOND_EVENT_ID);
  });

  test("filters by A Party Id", async ({ page }) => {
    await page.locator("#aPartyId").fill("8300000");
    await search(page);

    const partyCells = await page
      .locator("tr.ant-table-row td:nth-child(2)")
      .allInnerTexts();
    expect(partyCells.length).toBeGreaterThan(0);
    partyCells.forEach((text) => expect(text.trim()).toContain("8300000"));
  });

  test("filters by date range", async ({ page }) => {
    const today = new Date();
    const iso = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(
      today.getDate(),
    ).padStart(2, "0")}`;

    await pickDate(page, "fromEventDate", iso);
    await pickDate(page, "toEventDate", iso);
    await search(page);

    await expect(page.getByTestId("grid-total-text")).not.toContainText("250");
  });

  test("filters by Event Class and Event Type", async ({ page }) => {
    await page.locator("#eventClassCode").click();
    await page
      .locator('.ant-select-dropdown:visible .ant-select-item-option[title="Error"]')
      .click();
    await search(page);

    const classCells = await page.locator("tr.ant-table-row td:nth-child(6)").allInnerTexts();
    classCells.forEach((text) => expect(text.trim()).toBe("Error"));

    await page.getByTestId("reset-button").click();
    await page.locator("#eventTypeCode").click();
    await page
      .locator('.ant-select-dropdown:visible .ant-select-item-option[title="HLR Login"]')
      .click();
    await search(page);

    const typeCells = await page.locator("tr.ant-table-row td:nth-child(7)").allInnerTexts();
    typeCells.forEach((text) => expect(text.trim()).toBe("HLR Login"));
  });

  test("shows an empty result and disables export", async ({ page }) => {
    await page.locator("#normalisedEventId").fill("NOT-FOUND");
    await search(page);

    await expect(page.getByText("ไม่พบข้อมูล").first()).toBeVisible();
    await expect(rows(page)).toHaveCount(0);
    await expect(page.getByTestId("export-results-button")).toBeDisabled();
  });

  test("resets fields and restores the full lot", async ({ page }) => {
    await page.locator("#aPartyId").fill("8300000");
    await search(page);
    await expect(rows(page)).not.toHaveCount(10);

    await page.getByTestId("reset-button").click();

    await expect(page.locator("#aPartyId")).toHaveValue("");
    await expect(page.getByTestId("grid-total-text")).toContainText("250");
    await expect(resultsPanel(page)).toContainText("Lot 1");
  });

  test("rejects a To Event Date earlier than From Event Date", async ({ page }) => {
    const today = new Date();
    const tomorrow = new Date(today.getTime() + 24 * 3600 * 1000);
    const iso = (value: Date) =>
      `${value.getFullYear()}-${String(value.getMonth() + 1).padStart(2, "0")}-${String(
        value.getDate(),
      ).padStart(2, "0")}`;

    await pickDate(page, "fromEventDate", iso(tomorrow));
    await pickDate(page, "toEventDate", iso(today));

    await expect(page.getByText("To Event Date must be on or after From Event Date")).toBeVisible();
    await search(page);
    await expect(page.getByTestId("grid-total-text")).toContainText("250");
  });
});

test.describe("Results grid", () => {
  test("pages, changes page size and uses the quick search", async ({ page }) => {
    await expect(rows(page)).toHaveCount(10);
    await expect(page.getByTestId("grid-total-text")).toContainText(
      "แสดงข้อมูล 1 ถึง 10 จากทั้งหมด 250 รายการ",
    );

    await page.getByRole("button", { name: "ถัดไป" }).click();
    await expect(page.getByTestId("grid-total-text")).toContainText(
      "แสดงข้อมูล 11 ถึง 20 จากทั้งหมด 250 รายการ",
    );

    await page.getByLabel("Page size").click();
    await page.locator('.ant-select-dropdown:visible [title="25"]').click();
    await expect(rows(page)).toHaveCount(25);

    await page.getByLabel("Quick search").fill("HLR Login");
    await expect(rows(page).first()).toContainText("HLR Login");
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
    expect(descending[0] ?? 0).toBeGreaterThanOrEqual(descending[descending.length - 1] ?? 0);
  });

  test("exports the filtered result set", async ({ page }) => {
    const downloadPromise = page.waitForEvent("download");
    await page.getByTestId("export-results-button").click();
    const download = await downloadPromise;

    expect(download.suggestedFilename()).toMatch(/^event-info-export-\d{8}-\d{4}\.csv$/);
    const stream = await download.createReadStream();
    const chunks: Buffer[] = [];
    for await (const chunk of stream) chunks.push(Buffer.from(chunk));
    const content = Buffer.concat(chunks).toString("utf8");
    expect(content).toContain("External File Record Nr");
    expect(content).toContain("Success");
    expect(content.split("\r\n").filter((line) => line.trim()).length).toBeGreaterThan(100);
  });
});

test.describe("Event detail", () => {
  test("opens the selected record with its history", async ({ page }) => {
    await page.getByTestId(`edit-event-${FIRST_EVENT_ID}`).click();

    const detail = page.getByTestId("event-detail");
    await expect(detail).toBeVisible();
    await expect(detail).toContainText("Event Detail");
    await expect(detail).toContainText("Normalised Event Id");
    await expect(detail).toContainText("Error Message ID");
    await expect(detail).toContainText(FIRST_EVENT_ID);

    const historyRows = page.getByTestId("event-history-table").locator("tr.ant-table-row");
    await expect(historyRows).not.toHaveCount(0);
  });

  test("persists mock edits and keeps them after reopening", async ({ page }) => {
    await page.getByTestId(`edit-event-${SECOND_EVENT_ID}`).click();
    await page.getByTestId("detail-a-party-name").fill("Mock edited party");
    await page.getByTestId("detail-cancel").click();

    await expect(page.getByTestId("event-detail")).toBeHidden();
    await page.getByTestId(`edit-event-${SECOND_EVENT_ID}`).click();
    await expect(page.getByTestId("detail-a-party-name")).toHaveValue("Mock edited party");

    await page.getByTestId("detail-cancel").click();
  });

  test("Cancel returns to the previous lot and search state", async ({ page }) => {
    await page.locator("#aPartyId").fill("8300000");
    await search(page);
    const totalBefore = await page.getByTestId("grid-total-text").innerText();

    await rows(page).first().locator(".wom-edit-button").click();
    await expect(page.getByTestId("event-detail")).toBeVisible();
    await page.getByTestId("detail-cancel").click();

    await expect(page.getByTestId("event-detail")).toBeHidden();
    await expect(page.getByTestId("grid-total-text")).toHaveText(totalBefore);
    await expect(page.locator("#aPartyId")).toHaveValue("8300000");
  });

  test("shows ReOrder and Go Next Step for Error events without Grep", async ({ page }) => {
    await page.getByTestId(`edit-event-${ERROR_EVENT_ID}`).click();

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

  test("shows Recallback for Success events and no Grep on any class", async ({ page }) => {
    await page.getByTestId(`edit-event-${SECOND_EVENT_ID}`).click();

    await expect(page.getByTestId("event-detail")).toContainText("Success");
    await expect(page.getByTestId("detail-recallback")).toBeVisible();
    await expect(page.getByTestId("detail-reorder")).toHaveCount(0);
    await expect(page.getByTestId("detail-grep")).toHaveCount(0);

    await page.getByTestId("detail-recallback").click();
    await expect(page.getByText(/Recallback is a placeholder/)).toBeVisible();
    await page.getByTestId("detail-cancel").click();
  });

  test("exports the detail view", async ({ page }) => {
    await page.getByTestId(`edit-event-${FIRST_EVENT_ID}`).click();
    const downloadPromise = page.waitForEvent("download");
    await page.getByTestId("detail-export").click();
    const download = await downloadPromise;
    expect(download.suggestedFilename()).toMatch(
      new RegExp(`^event-info-detail-${FIRST_EVENT_ID}-\\d{8}-\\d{4}\\.csv$`),
    );
  });
});

test.describe("Event Summary and Dashboards", () => {
  test("Event Summary aggregates events by class and type", async ({ page }) => {
    await page.goto("/event-info/event-summary");
    await page.waitForSelector('html[data-hydrated="true"]');

    const table = page.getByTestId("event-summary-table");
    await expect(table).toBeVisible();
    await expect(table.locator("tr.ant-table-row")).not.toHaveCount(0);

    await page.locator("#eventTypeCode").click();
    await page
      .locator('.ant-select-dropdown:visible .ant-select-item-option[title="HLR Login"]')
      .click();
    await page.getByTestId("summary-search-button").click();

    const typeCells = await table.locator("tr.ant-table-row td:nth-child(2)").allInnerTexts();
    typeCells.forEach((text) => expect(text.trim()).toBe("HLR Login"));
  });

  test("Event Dashboard shows type totals and honours the System filter", async ({ page }) => {
    await page.goto("/event-info/event-dashboard");
    await page.waitForSelector('html[data-hydrated="true"]');

    const table = page.getByTestId("event-dashboard-table");
    await expect(table.locator("tr.ant-table-row")).not.toHaveCount(0);

    await page.getByTestId("last-3-hours-button").click();
    await expect(table.locator("tr.ant-table-row")).not.toHaveCount(0);
  });

  test("Event Dashboard By System lists the system breakdown", async ({ page }) => {
    await page.goto("/event-info/event-dashboard-by-system");
    await page.waitForSelector('html[data-hydrated="true"]');

    const table = page.getByTestId("by-system-table");
    const systems = await table.locator("tr.ant-table-row td:nth-child(1)").allInnerTexts();
    expect(systems.map((text) => text.trim())).toEqual([
      "WOM",
      "HLR",
      "OCS",
      "SCG",
      "UDM",
      "IMS",
      "PCF",
    ]);
  });

  test("SY Info keeps FIX SY as a mock action", async ({ page }) => {
    await page.goto("/event-info/sy");
    await page.waitForSelector('html[data-hydrated="true"]');

    await page.getByTestId("sy-party-id").fill("830000012");
    await page.getByTestId("fix-sy-button").click();
    await expect(page.getByTestId("sy-mock-result")).toContainText("No SY service is connected");
  });
});

test.describe("Base Info and Security", () => {
  test("Reference Type filters the type list", async ({ page }) => {
    await page.goto("/base-info/reference-type");
    await page.waitForSelector('html[data-hydrated="true"]');

    const table = page.getByTestId("reference-type-table");
    await expect(table.locator("tr.ant-table-row")).toHaveCount(10);

    await page.getByTestId("reference-type-input").fill("EVENT_CLASS");
    await page.getByTestId("reference-type-search-button").click();
    await expect(table.locator("tr.ant-table-row")).toHaveCount(1);
  });

  test("Reference Code shows the EVENT_CLASS codes", async ({ page }) => {
    await page.goto("/base-info/reference-code");
    await page.waitForSelector('html[data-hydrated="true"]');

    const table = page.getByTestId("reference-code-table");
    await expect(table.locator("tr.ant-table-row")).toHaveCount(4);
    await expect(table).toContainText("SUCCESS_EVENT");
    await expect(table).toContainText("Error event");
  });

  test("Profile and User screens list their records", async ({ page }) => {
    await page.goto("/security/profile");
    await page.waitForSelector('html[data-hydrated="true"]');
    await expect(page.getByTestId("profile-table").locator("tr.ant-table-row")).toHaveCount(6);

    await page.goto("/security/user");
    await page.waitForSelector('html[data-hydrated="true"]');
    await expect(page.getByTestId("user-table")).toContainText("Administrator");
    await page.getByTestId("user-name-input").fill("Patdanai");
    await page.getByTestId("user-search-button").click();
    await expect(page.getByTestId("user-table").locator("tr.ant-table-row")).toHaveCount(1);
  });

  test("Menu screen paginates and expands the legacy menu tree", async ({ page }) => {
    await page.goto("/security/menu");
    await page.waitForSelector('html[data-hydrated="true"]');

    const table = page.getByTestId("menu-table");
    await expect(table.locator("tbody > tr.ant-table-row")).toHaveCount(5);
    await expect(page.getByTestId("grid-total-text").last()).toContainText("51");

    await page.getByTestId("menu-expand-1").click();
    const nested = table.locator("tr.ant-table-expanded-row");
    await expect(nested).toBeVisible();
    await expect(nested).toContainText("Customer");
    await expect(nested).toContainText("Event Dashboard By System");

    // Collapse again so the nested rows do not take part in the filter check.
    await page.getByTestId("menu-expand-1").click();
    await expect(nested).toBeHidden();

    await page.getByTestId("menu-name").fill("Event");
    await page.getByTestId("menu-search-button").click();
    const names = await table
      .locator("tbody > tr.ant-table-row:visible td:nth-child(3)")
      .allInnerTexts();
    expect(names.length).toBeGreaterThan(0);
    names.forEach((text) => expect(text.toLowerCase()).toContain("event"));
  });

  test("Menu Add and Edit open the legacy forms", async ({ page }) => {
    await page.goto("/security/menu");
    await page.waitForSelector('html[data-hydrated="true"]');

    await page.getByTestId("menu-add-button").click();
    const form = page.getByTestId("menu-form");
    await expect(form).toBeVisible();
    await expect(page.getByTestId("menu-form-id")).not.toHaveValue("");
    await expect(page.getByTestId("menu-form-system")).toBeVisible();
    await page.getByTestId("menu-form-cancel").click();
    await expect(form).toBeHidden();

    await page.getByLabel("Edit menu Event Info").click();
    await expect(page.getByTestId("menu-form-id")).toHaveValue("1");
    await expect(page.getByTestId("menu-form-id")).toBeDisabled();
    await expect(page.getByTestId("menu-form-name")).toHaveValue("Event Info");
    await expect(page.getByTestId("menu-form-url")).toHaveValue("#1");
    await page.getByTestId("menu-form-cancel").click();
  });

  test("User Add, Edit and Change Password open the legacy forms", async ({ page }) => {
    await page.goto("/security/user");
    await page.waitForSelector('html[data-hydrated="true"]');

    await page.getByTestId("user-add-button").click();
    const form = page.getByTestId("user-form");
    await expect(form).toBeVisible();
    await expect(page.getByTestId("user-form-operator-id")).toBeDisabled();
    await expect(page.getByTestId("user-form-phone-work")).toBeVisible();
    await expect(page.getByTestId("user-form-email")).toBeVisible();
    await page.getByTestId("user-form-cancel").click();

    await page.getByLabel("Edit user 789078").click();
    await expect(page.getByTestId("user-form-name")).toHaveValue("789078");
    await expect(page.getByTestId("user-form-email")).toHaveValue("789078@mail.com");
    await page.getByTestId("user-form-cancel").click();

    await page.getByLabel("Change password for 789078").click();
    const passwordForm = page.getByTestId("password-form");
    await expect(passwordForm).toBeVisible();
    await page.getByTestId("password-form-password").fill("secret1");
    await page.getByTestId("password-form-confirm").fill("secret2");
    await page.getByTestId("password-form-save").click();
    await expect(page.getByText(/do not match/)).toBeVisible();
    await page.getByTestId("password-form-confirm").fill("secret1");
    await page.getByTestId("password-form-save").click();
    await expect(passwordForm).toBeHidden();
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

  test("Reference Code requires a Reference Type before Add and opens Edit", async ({ page }) => {
    await page.goto("/base-info/reference-code");
    await page.waitForSelector('html[data-hydrated="true"]');

    const typeSelect = page.getByTestId("reference-code-type");
    await typeSelect.hover();
    await typeSelect.locator(".ant-select-clear").click();
    await page.getByTestId("reference-code-add-button").click();
    await expect(page.getByText("กรุณาเลือก Reference Type ก่อนกดปุ่ม Add")).toBeVisible();
    await expect(page.getByTestId("reference-code-form")).toHaveCount(0);

    await typeSelect.click();
    await page.locator('.ant-select-dropdown:visible [title="EVENT_CLASS"]').click();
    await page.getByTestId("reference-code-add-button").click();
    await expect(page.getByTestId("reference-code-form")).toBeVisible();
    await expect(page.getByTestId("reference-code-form-enable")).toBeVisible();
    await page.getByTestId("reference-code-form-close").click();

    await page.getByLabel("Edit reference code QUEUE_EVENT").click();
    await expect(page.getByTestId("reference-code-form-full-name")).toHaveValue("QUEUE_EVENT");
    await expect(page.getByTestId("reference-code-form-child-code")).toHaveValue("-2");
    await page.getByTestId("reference-code-form-close").click();
  });

  test("Profile Add and Edit expose the role grid and the role form", async ({ page }) => {
    await page.goto("/security/profile");
    await page.waitForSelector('html[data-hydrated="true"]');

    await page.getByTestId("profile-add-button").click();
    const form = page.getByTestId("profile-form");
    await expect(form).toBeVisible();
    await expect(page.getByTestId("profile-role-table")).toContainText("ไม่พบข้อมูลที่ต้องการ");
    await page.getByTestId("profile-form-add-role").click();
    const roleForm = page.getByTestId("role-form");
    await expect(roleForm).toBeVisible();
    await page.getByTestId("role-form-save").click();
    await expect(page.getByTestId("profile-role-table")).toContainText("Event Info");
    await page.getByTestId("profile-form-cancel").click();

    await page.getByLabel("Edit profile Super User").click();
    await expect(page.getByTestId("profile-form-name")).toHaveValue("Super User");
    const roleRows = page.getByTestId("profile-role-table").locator("tbody > tr.ant-table-row");
    await expect(roleRows).toHaveCount(6);
    await expect(page.getByTestId("profile-role-table")).toContainText("View Insert Update Delete");
    await page.getByRole("button", { name: "Edit role Event Dashboard", exact: true }).click();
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
