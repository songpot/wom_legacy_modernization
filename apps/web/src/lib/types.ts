export type Role = "VIEWER" | "OPERATOR";

export interface User {
  id: number;
  username: string;
  displayName: string;
  role: Role;
}

export interface CreditRecord {
  id: number;
  primaryIdentity: string;
  customerName: string | null;
  creditLimitType: string | null;
  autoLimit: number | null;
  fixLimit: number | null;
  tempLimit: number | null;
  effectiveStart: string | null;
  effectiveEnd: string | null;
  status: "ACTIVE" | "INACTIVE";
  dataOrigin: "OBSERVED_SAMPLE" | "SYNTHETIC" | "USER";
  version: number;
  createdBy: string;
  createdAt: string;
  updatedBy: string | null;
  updatedAt: string | null;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface AuditEntry {
  auditId: number;
  action: "CREATE" | "UPDATE" | "DEACTIVATE";
  actorId: string;
  actorName: string;
  timestamp: string;
  correlationId: string | null;
  beforeValues: Record<string, unknown> | null;
  afterValues: Record<string, unknown> | null;
}

export interface CreditInput {
  primaryIdentity: string;
  customerName?: string | null;
  creditLimitType?: string | null;
  autoLimit?: number | null;
  fixLimit?: number | null;
  tempLimit?: number | null;
  effectiveStart?: string | null;
  effectiveEnd?: string | null;
}
