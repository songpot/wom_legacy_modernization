// Captures the documentation screenshots from the running dev server.
// Usage: node scripts/capture-screenshots.mjs (server expected on 127.0.0.1:3100)

import { mkdir } from "node:fs/promises";
import path from "node:path";

import { chromium } from "@playwright/test";

const BASE_URL = process.env.BASE_URL ?? "http://127.0.0.1:3100";
const OUT_DIR = path.resolve(
  process.cwd(),
  "../../documentation/09-wom-ui-mockup/screenshots",
);

await mkdir(OUT_DIR, { recursive: true });

const browser = await chromium.launch();
const page = await browser.newPage({
  viewport: { width: 1600, height: 1000 },
  locale: "th-TH",
  timezoneId: "Asia/Bangkok",
});

async function open(url) {
  await page.goto(`${BASE_URL}${url}`);
  await page.waitForSelector('html[data-hydrated="true"]');
  await page.waitForTimeout(300);
}

async function shoot(name) {
  await page.screenshot({ path: path.join(OUT_DIR, `${name}.png`) });
}

await open("/event-info/event");
await shoot("01-event-search-results");

// Event 1316637508 is an Error event, so the detail shows ReOrder + Go Next Step.
await page.getByTestId("edit-event-1316637508").click();
await page.getByTestId("event-detail").waitFor();
await shoot("02-event-detail-error");
await page.getByTestId("detail-cancel").click();

// Event 1316637501 is a Success event, so the detail shows Recallback.
await page.getByTestId("edit-event-1316637501").click();
await page.getByTestId("event-detail").waitFor();
await shoot("03-event-detail-success");
await page.getByTestId("detail-cancel").click();

await open("/event-info/event-summary");
await shoot("04-event-summary");

await open("/event-info/event-dashboard-by-system");
await shoot("05-event-dashboard-by-system");

await open("/base-info/reference-type");
await page.getByTestId("reference-type-add-button").click();
await page.getByTestId("reference-type-form").waitFor();
await shoot("06-reference-type-add");
await page.getByTestId("reference-type-form-cancel").click();

await page.getByLabel("Edit reference type EVENT_CLASS").click();
await page.getByTestId("reference-type-form").waitFor();
await shoot("07-reference-type-edit");
await page.getByTestId("reference-type-form-cancel").click();

await open("/base-info/reference-code");
await page.getByTestId("reference-code-add-button").click();
await page.getByTestId("reference-code-form").waitFor();
await shoot("08-reference-code-add");
await page.getByTestId("reference-code-form-close").click();

await page.getByLabel("Edit reference code QUEUE_EVENT").click();
await page.getByTestId("reference-code-form").waitFor();
await shoot("09-reference-code-edit");
await page.getByTestId("reference-code-form-close").click();

await open("/security/profile");
await page.getByTestId("profile-add-button").click();
await page.getByTestId("profile-form").waitFor();
await shoot("10-profile-add");
await page.getByTestId("profile-form-cancel").click();

await page.getByLabel("Edit profile Super User").click();
await page.getByTestId("profile-form").waitFor();
await shoot("11-profile-edit");
await page.getByRole("button", { name: "Edit role Event Info", exact: true }).click();
await page.getByTestId("role-form").waitFor();
await shoot("12-profile-role-edit");
await page.getByTestId("role-form-cancel").click();
await page.getByTestId("profile-form-cancel").click();

await open("/security/menu");
await page.getByTestId("menu-expand-1").click();
await page.getByTestId("menu-table").locator("tr.ant-table-expanded-row").waitFor();
await shoot("13-menu-expanded");
await page.getByTestId("menu-add-button").click();
await page.getByTestId("menu-form").waitFor();
await shoot("14-menu-add");
await page.getByTestId("menu-form-cancel").click();

await page.getByLabel("Edit menu Event Info").click();
await page.getByTestId("menu-form").waitFor();
await shoot("15-menu-edit");
await page.getByTestId("menu-form-cancel").click();

await open("/security/user");
await page.getByTestId("user-add-button").click();
await page.getByTestId("user-form").waitFor();
await shoot("16-user-add");
await page.getByTestId("user-form-cancel").click();

await page.getByLabel("Edit user 789078").click();
await page.getByTestId("user-form").waitFor();
await shoot("17-user-edit");
await page.getByTestId("user-form-cancel").click();

await page.getByLabel("Change password for 789078").click();
await page.getByTestId("password-form").waitFor();
await shoot("18-user-change-password");
await page.getByTestId("password-form-cancel").click();

await open("/login");
await shoot("19-login");

await browser.close();
console.log(`Screenshots written to ${OUT_DIR}`);
