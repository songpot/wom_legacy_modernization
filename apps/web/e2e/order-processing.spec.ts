import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";

test("synthetic order is delivered once through the local mock SOAP worker", async ({ request }) => {
  const idempotencyKey = `e2e-${randomUUID()}`;
  const submitted = await request.post("/api/wom/orders", {
    data: {
      sourceSystem: "E2E_SYNTHETIC",
      businessCode: "POC_ONLY",
      callType: "S",
      idempotencyKey,
      items: [{
        itemType: "SYNTHETIC_ACTIVATION",
        steps: [{ targetSystem: "OCS", operation: "SubActivation" }],
      }],
    },
  });
  expect(submitted.status(), "order submission should return 201").toBe(201);
  const accepted = await submitted.json() as {
    orderId: number;
    correlationId: string;
    duplicate: boolean;
  };
  expect(accepted.duplicate).toBe(false);

  await expect.poll(async () => {
    const response = await request.get(`/api/wom/orders/${accepted.orderId}`);
    if (!response.ok()) return "NOT_VISIBLE";
    const order = await response.json() as { status: string };
    return order.status;
  }, { timeout: 30_000 }).toBe("COMPLETED");

  const duplicate = await request.post("/api/wom/orders", {
    data: {
      sourceSystem: "E2E_SYNTHETIC",
      businessCode: "POC_ONLY",
      callType: "S",
      idempotencyKey,
      items: [{
        itemType: "SYNTHETIC_ACTIVATION",
        steps: [{ targetSystem: "OCS", operation: "SubActivation" }],
      }],
    },
  });
  expect(duplicate.status(), "duplicate submission should return 201").toBe(201);
  const duplicateOrder = await duplicate.json() as {
    orderId: number;
    correlationId: string;
    duplicate: boolean;
  };
  expect(duplicateOrder.orderId).toBe(accepted.orderId);
  expect(duplicateOrder.correlationId).toBe(accepted.correlationId);
  expect(duplicateOrder.duplicate).toBe(true);

  const attempts = await request.get(`/api/wom/orders/${accepted.orderId}/attempts`);
  expect(attempts.ok()).toBeTruthy();
  expect(await attempts.json()).toHaveLength(1);

  await expect.poll(async () => {
    const response = await request.get("/api/wom/orders/outbox/summary");
    if (!response.ok()) return 0;
    return (await response.json() as { published: number }).published;
  }, { timeout: 10_000 }).toBeGreaterThan(0);
});
