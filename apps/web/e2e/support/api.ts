import { expect, type APIRequestContext, type Page } from "@playwright/test";

/**
 * E2E data access through the same-origin BFF.
 *
 * Every expectation in the suite is derived from these calls instead of a
 * hardcoded mock value, so the tests follow the real POC data set.
 */

export interface PageDto<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}

export interface EventRowDto {
  normalisedEventId: number;
  externalFileRecordNr: string | null;
  aPartyId: string | null;
  bPartyId: string | null;
  cPartyId: string | null;
  eventStartDate: string | null;
  eventClassCode: number | null;
  eventClass: string | null;
  eventTypeCode: number | null;
  charge: number | null;
}

export interface ReferenceCodeDto {
  referenceTypeId: number;
  referenceCode: number;
  fullName: string;
  shortName: string;
  detail: string;
  enabled: boolean;
  childAttributeTypeId: number | null;
}

export interface ReferenceTypeDto {
  typeId: number;
  typeLabel: string;
  abbreviation: string;
  description: string;
}

export interface TypeOptionDto {
  value: number;
  label: string;
}

export interface UserDto {
  userId: number;
  operatorId: number | null;
  userName: string;
  loginName: string;
  email: string | null;
  profileName: string | null;
}

export interface RoleDto {
  menuId: number;
  menuName: string;
  level: number;
  permission: string;
}

export interface ProfileLikeDto {
  profileId: number;
  profileName: string;
  description: string | null;
  roles: RoleDto[];
}

export interface MenuDto {
  menuId: number;
  menuName: string;
  url: string;
  level: number;
  system: string | null;
  parentMenuId: number | null;
}

export interface SummaryDto {
  eventClassCode: number | null;
  eventTypeCode: number | null;
  total: number;
}

export interface DashboardDto {
  eventTypeCode: number | null;
  queue: number;
  process: number;
  success: number;
  error: number;
}

export interface SystemDashboardDto {
  system: string | null;
  queue: number;
  process: number;
  success: number;
  error: number;
}

type Query = Record<string, string | number | null | undefined>;

function query(params?: Query): string {
  if (!params) return "";
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value === null || value === undefined || value === "") return;
    search.append(key, String(value));
  });
  const text = search.toString();
  return text ? `?${text}` : "";
}

export async function apiGet<T>(
  request: APIRequestContext,
  path: string,
  params?: Query,
): Promise<T> {
  const response = await request.get(`/api/wom/${path}${query(params)}`, {
    headers: { accept: "application/json" },
  });
  const body = await response.text();
  expect(response.ok(), `GET ${path} returned ${response.status()}: ${body.slice(0, 300)}`).toBeTruthy();
  return JSON.parse(body) as T;
}

export async function apiSend<T>(
  request: APIRequestContext,
  method: "POST" | "PUT" | "DELETE",
  path: string,
  body?: unknown,
): Promise<{ status: number; json: T | undefined }> {
  const response = await request.fetch(`/api/wom/${path}`, {
    method,
    headers: body === undefined ? undefined : { "content-type": "application/json" },
    data: body,
  });
  const text = await response.text();
  return {
    status: response.status(),
    json: text.length > 0 ? (JSON.parse(text) as T) : undefined,
  };
}

export async function deleteIfPresent(
  request: APIRequestContext,
  path: string,
): Promise<void> {
  const response = await request.delete(`/api/wom/${path}`);
  expect([200, 204, 404, 409]).toContain(response.status());
}

/** Waits for the grid search response that a click is expected to trigger. */
export async function waitForPageData(page: Page): Promise<() => Promise<void>> {
  const response = page.waitForResponse(
    (candidate) =>
      candidate.request().method() === "GET" &&
      new URL(candidate.url()).pathname === "/api/wom/events",
  );
  return async () => {
    await response;
  };
}

export function formatted(value: number): string {
  return value.toLocaleString("en-US");
}

/** First event of a class that the API returns, used instead of a fixed id. */
export async function firstEvent(
  request: APIRequestContext,
  eventClassCode?: number,
): Promise<EventRowDto> {
  const page = await apiGet<PageDto<EventRowDto>>(request, "events", {
    page: 0,
    size: 10,
    ...(eventClassCode === undefined ? {} : { eventClassCode }),
  });
  expect(page.items.length, `no event for class ${eventClassCode}`).toBeGreaterThan(0);
  return page.items[0]!;
}

/** An event whose history (children) is not empty. */
export async function eventWithHistory(request: APIRequestContext): Promise<EventRowDto> {
  const page = await apiGet<PageDto<EventRowDto>>(request, "events", { page: 0, size: 10 });
  for (const event of page.items) {
    const history = await apiGet<unknown[]>(request, `events/${event.normalisedEventId}/history`);
    if (history.length > 0) return event;
  }
  return page.items[0]!;
}

export async function eventTypes(request: APIRequestContext): Promise<TypeOptionDto[]> {
  return apiGet<TypeOptionDto[]>(request, "events/types");
}

export async function eventClasses(request: APIRequestContext): Promise<ReferenceCodeDto[]> {
  return apiGet<ReferenceCodeDto[]>(request, "reference-codes/by-type/65");
}

export function classLabel(classes: ReferenceCodeDto[], code: number | null): string {
  const found = classes.find((item) => item.referenceCode === code);
  return found ? found.shortName || found.fullName : String(code ?? "");
}

export function typeLabel(types: TypeOptionDto[], code: number | null): string {
  const found = types.find((item) => item.value === code);
  return found ? found.label : String(code ?? "");
}
