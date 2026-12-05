import { chromium } from "@playwright/test";

const browser = await chromium.launch();
const page = await browser.newPage();
await page.goto("http://127.0.0.1:3100/security/menu");
await page.waitForSelector('html[data-hydrated="true"]');
await page.waitForTimeout(800);
const table = page.getByTestId("menu-table");
const expanded = () => table.locator("tr.ant-table-expanded-row").count();

await page.getByTestId("menu-expand-1").click();
await page.waitForTimeout(600);
console.log("after playwright click 1:", await expanded());

await page.getByTestId("menu-expand-1").click();
await page.waitForTimeout(600);
console.log("after playwright click 2:", await expanded());

await page.evaluate(() => document.querySelector('[data-testid="menu-expand-1"]')?.click());
await page.waitForTimeout(600);
console.log("after DOM click:", await expanded());

await page.evaluate(() => document.querySelector('[data-testid="menu-expand-1"]')?.closest("button")?.click());
await page.waitForTimeout(600);
console.log("after closest button click:", await expanded());

await browser.close();
