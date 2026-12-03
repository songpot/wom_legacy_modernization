import { expect, test } from "@playwright/test";

const OPERATOR_PASSWORD = process.env.E2E_OPERATOR_PASSWORD ?? "Operator#2026";
const VIEWER_PASSWORD = process.env.E2E_VIEWER_PASSWORD ?? "Viewer#2026";

test("operator credit lifecycle with audit, then viewer read-only access", async ({ page }) => {
  const identity = `66${Date.now()}`.slice(0, 20);
  const customerName = `E2E Customer ${identity}`;

  // 1-2. Open the application and log in as OPERATOR.
  await page.goto("/login");
  await page.getByTestId("login-username").fill("operator");
  await page.getByTestId("login-password").fill(OPERATOR_PASSWORD);
  await page.getByTestId("login-submit").click();
  await expect(page).toHaveURL(/\/credits$/);
  await expect(page.getByTestId("credit-create-button")).toBeVisible();

  // 3. Search credit records.
  await page.getByTestId("credits-search-identity").fill("66");
  await page.getByTestId("credits-search-submit").click();
  await expect(page.getByTestId("credits-table")).toBeVisible();

  // 4. Open a credit detail from the seeded data.
  await page.locator(".ant-table-tbody tr.ant-table-row").first().getByRole("button").first().click();
  await expect(page.getByTestId("credit-detail")).toBeVisible();
  await page.getByRole("button", { name: "Back" }).click();

  // 5. Create a credit record.
  await page.getByTestId("credit-create-button").click();
  await expect(page).toHaveURL(/\/credits\/new$/);
  await page.getByTestId("credit-identity").fill(identity);
  await page.getByTestId("credit-name").fill(customerName);
  await page.getByTestId("credit-type").fill("UNMAPPED_E2E_CODE");
  await page.getByTestId("credit-auto-limit").fill("1500");
  await page.getByTestId("credit-save").click();

  // 6. Verify it appears in the detail page and in the list.
  await expect(page).toHaveURL(/\/credits\/\d+$/);
  const creditId = page.url().match(/\/credits\/(\d+)$/)?.[1];
  expect(creditId).toBeTruthy();
  await expect(page.getByTestId("credit-detail")).toContainText(identity);
  await expect(page.getByTestId("credit-detail")).toContainText("UNMAPPED_E2E_CODE");

  await page.goto("/credits");
  await page.getByTestId("credits-search-identity").fill(identity);
  await page.getByTestId("credits-search-submit").click();
  await expect(page.locator(".ant-table-tbody")).toContainText(customerName);

  // 7-8. Edit the record and verify the updated value.
  await page.locator(".ant-table-tbody tr.ant-table-row").first().getByRole("button", { name: "Edit" }).click();
  await expect(page).toHaveURL(new RegExp(`/credits/${creditId}/edit$`));
  await page.getByTestId("credit-auto-limit").fill("2500");
  await page.getByTestId("credit-save").click();
  await expect(page).toHaveURL(new RegExp(`/credits/${creditId}$`));
  await expect(page.getByTestId("credit-detail")).toContainText("2,500.00");

  // 9-10. Open audit history and verify actor plus before/after values.
  await page.getByRole("button", { name: "Audit history" }).click();
  await expect(page).toHaveURL(new RegExp(`/credits/${creditId}/audit$`));
  await expect(page.getByTestId("audit-table")).toBeVisible();
  await expect(page.locator(".ant-table-tbody")).toContainText("CREATE");
  await expect(page.locator(".ant-table-tbody")).toContainText("UPDATE");
  await expect(page.locator(".ant-table-tbody")).toContainText("POC Operator");

  const updateRow = page.locator(".ant-table-tbody tr.ant-table-row").filter({ hasText: "UPDATE" }).first();
  await updateRow.locator(".ant-table-row-expand-icon").click();
  // Ant Design renders the expanded details in a sibling row, not inside the source row.
  const expandedRow = page.locator(".ant-table-expanded-row");
  await expect(expandedRow).toContainText("Before");
  await expect(expandedRow).toContainText("After");
  await expect(expandedRow).toContainText("1500");
  await expect(expandedRow).toContainText("2500");

  // 11-12. Deactivate and verify the documented soft-deactivation behaviour.
  await page.getByRole("button", { name: "Back to record" }).click();
  await page.getByTestId("credit-deactivate-button").click();
  await page.getByRole("button", { name: "OK" }).click();
  await expect(page.getByTestId("credit-status")).toHaveText("INACTIVE");

  // 13. Log out.
  await page.goto("/profile");
  await page.getByTestId("logout-button").click();
  await expect(page).toHaveURL(/\/login$/);

  // 14-15. Log in as VIEWER and confirm read access.
  await page.getByTestId("login-username").fill("viewer");
  await page.getByTestId("login-password").fill(VIEWER_PASSWORD);
  await page.getByTestId("login-submit").click();
  await expect(page).toHaveURL(/\/credits$/);
  await expect(page.getByTestId("read-only-badge")).toBeVisible();
  await expect(page.getByTestId("credit-create-button")).toHaveCount(0);

  await page.goto(`/credits/${creditId}`);
  await expect(page.getByTestId("credit-detail")).toContainText(identity);
  await expect(page.getByTestId("credit-edit-button")).toHaveCount(0);

  // 16. Verify write operations are denied on the server, not only hidden in the UI.
  const denied = await page.request.post("/api/credits", {
    data: { primaryIdentity: `DENIED${Date.now()}`.slice(0, 50) },
  });
  expect(denied.status()).toBe(403);
});
