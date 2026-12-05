/**
 * Typed client for the WOM backend UI API.
 *
 * Every call goes through the same-origin BFF proxy (`/api/wom/...`); this module
 * runs in the browser and never sees the API base URL or credentials.
 */

export interface Page<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}

export interface EventRowDto {
  normalisedEventId: number;
  externalFileRecordNr: string;
  aPartyId: string;
  bPartyId: string | null;
  cPartyId: string | null;
  eventStartDate: string | null;
  eventClassCode: number | null;
  eventClass: string | null;
  eventTypeCode: number | null;
  charge: number | null;
}

export interface EventDetailDto {
  normalisedEventId: number;
  parentNormalisedEventId: number | null;
  externalFileRecordNr: string;
  originalFileRecordNr: number | null;
  fileRecordNr: string | null;
  reprocessedCount: number | null;
  aPartyId: string;
  aPartyNetworkId: string | null;
  aPartyName: string | null;
  bPartyId: string | null;
  bPartyNetworkId: string | null;
  cPartyId: string | null;
  eventStartDate: string | null;
  processStartDate: string | null;
  processEndDate: string | null;
  replyDate: string | null;
  eventClassCode: number | null;
  eventClass: string | null;
  eventTypeCode: number | null;
  eventSubTypeCode: number | null;
  replyClassCode: number | null;
  replyMessage: string | null;
  errorMessageId: number | null;
  errorMessage: string | null;
  eventSource: string | null;
  charge: number | null;
  readOnly: boolean;
  attachmentPresent: boolean;
}

export interface EventHistoryDto {
  id: number;
  eventStartDate: string | null;
  eventClassCode: number | null;
  eventClass: string | null;
  eventTypeCode: number | null;
  eventType: string | null;
  errorMessage: string | null;
}

export interface SummaryDto {
  eventClassCode: number | null;
  eventClassLabel: string | null;
  eventTypeCode: number | null;
  eventTypeLabel: string | null;
  total: number;
}

export interface DashboardDto {
  eventTypeCode: number | null;
  eventTypeLabel: string | null;
  queue: number;
  process: number;
  success: number;
  error: number;
}

export interface SystemDashboardDto {
  system: string;
  queue: number;
  process: number;
  success: number;
  error: number;
}

export interface TypeOptionDto {
  value: number;
  label: string;
}

export interface ReferenceTypeDto {
  typeId: number;
  typeLabel: string;
  abbreviation: string;
  description: string;
  lastModified: string | null;
}

export interface ReferenceCodeDto {
  referenceTypeId: number;
  referenceCode: number;
  fullName: string;
  shortName: string;
  detail: string;
  enabled: boolean;
  childAttributeTypeId: number | null;
  lastModified: string | null;
}

export interface UserDto {
  userId: number;
  operatorId: number | null;
  userName: string;
  loginName: string;
  profileId: number | null;
  profileName: string | null;
  phoneWork: string | null;
  phoneMobile: string | null;
  email: string | null;
  status: string;
  lastModified: string | null;
}

export interface RoleRowDto {
  menuId: number;
  menuName: string;
  level: number;
  permission: string;
}

export interface ProfileDto {
  profileId: number;
  profileName: string;
  description: string | null;
  lastModified: string | null;
  roles: RoleRowDto[];
}

export interface MenuDto {
  menuId: number;
  menuName: string;
  description: string | null;
  url: string;
  level: number;
  order: number | null;
  system: string | null;
  parentMenuId: number | null;
  visible: boolean;
  lastModified: string | null;
}

export interface ApiErrorBody {
  code?: string;
  message?: string;
  details?: string[];
  correlationId?: string;
}

export class WomApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly details: string[];

  constructor(status: number, body: ApiErrorBody) {
    super(body.message ?? `WOM API error ${status}`);
    this.name = "WomApiError";
    this.status = status;
    this.code = body.code ?? "UNKNOWN";
    this.details = body.details ?? [];
  }
}

type QueryValue = string | number | boolean | null | undefined;

function buildQuery(params?: Record<string, QueryValue>): string {
  if (!params) return "";
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value === null || value === undefined || value === "") return;
    search.append(key, String(value));
  });
  const text = search.toString();
  return text ? `?${text}` : "";
}

async function request<T>(
  method: "GET" | "POST" | "PUT" | "DELETE",
  path: string,
  params?: Record<string, QueryValue>,
  body?: unknown,
): Promise<T> {
  const response = await fetch(`/api/wom/${path}${buildQuery(params)}`, {
    method,
    headers: body === undefined ? undefined : { "content-type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
    cache: "no-store",
  });

  if (response.status === 204) return undefined as T;

  const text = await response.text();
  const payload: unknown = text.length > 0 ? JSON.parse(text) : undefined;
  if (!response.ok) {
    throw new WomApiError(response.status, (payload ?? {}) as ApiErrorBody);
  }
  return payload as T;
}

export function womGet<T>(path: string, params?: Record<string, QueryValue>): Promise<T> {
  return request<T>("GET", path, params);
}

export function womPost<T>(path: string, body?: unknown): Promise<T> {
  return request<T>("POST", path, undefined, body);
}

export function womPut<T>(path: string, body?: unknown): Promise<T> {
  return request<T>("PUT", path, undefined, body);
}

export function womDelete<T>(path: string): Promise<T> {
  return request<T>("DELETE", path);
}

export function errorMessage(error: unknown): string {
  if (error instanceof WomApiError) {
    return error.details.length > 0 ? `${error.message}: ${error.details.join("; ")}` : error.message;
  }
  if (error instanceof Error) return error.message;
  return "Unexpected error";
}
