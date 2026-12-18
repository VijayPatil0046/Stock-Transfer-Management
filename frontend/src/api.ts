export type TransferStatus = "PENDING" | "APPROVED" | "IN_TRANSIT" | "COMPLETED" | "REJECTED" | "CANCELLED";
export type TransferAction = "APPROVE" | "REJECT" | "DISPATCH" | "COMPLETE" | "CANCEL";
export type UserRole = "ADMIN" | "WAREHOUSE_MANAGER";

export interface AuthUser {
  id: string;
  name: string;
  email: string;
  role: UserRole;
  warehouseId: string | null;
  warehouseCode: string | null;
  warehouseName: string | null;
  active: boolean;
}

export interface LoginResponse {
  token: string;
  expiresAt: string;
  user: AuthUser;
}

export type ManagerUser = AuthUser;

export interface AuditEvent {
  id: string;
  actorUserId: string | null;
  actorName: string | null;
  actorEmail: string | null;
  action: string;
  entityType: string;
  entityId: string | null;
  details: string | null;
  createdAt: string;
}

export interface WarehouseDashboard {
  warehouse: Warehouse;
  totalProducts: number;
  totalUnitsOnHand: number;
  totalUnitsReserved: number;
  totalUnitsAvailable: number;
  lowStockThreshold: number;
  lowStockItems: Dashboard["lowStockItems"];
  recentMovements: StockMovement[];
  incomingTransfers: TransferSummary[];
  outgoingTransfers: TransferSummary[];
}

export interface Warehouse {
  id: string;
  code: string;
  name: string;
  address: string | null;
  active: boolean;
}

export interface Product {
  id: string;
  sku: string;
  name: string;
  unit: string;
}

export interface StockRow {
  warehouseId: string;
  productId: string;
  sku: string;
  productName: string;
  unit: string;
  quantity: number;
  reserved: number;
  available: number;
  updatedAt: string | null;
}

export interface StockMovement {
  id: string;
  warehouseCode: string;
  sku: string;
  productName: string;
  type: string;
  quantityChange: number;
  quantityBefore: number;
  quantityAfter: number;
  reason: string | null;
  createdAt: string;
}

export interface WarehouseSummary {
  id: string;
  code: string;
  name: string;
  active: boolean;
}

export interface TransferSummary {
  id: string;
  transferNumber: string;
  sourceWarehouse: WarehouseSummary;
  destinationWarehouse: WarehouseSummary;
  status: TransferStatus;
  lineCount: number;
  totalUnits: number;
  notes: string | null;
  requestedBy: string | null;
  createdAt: string;
  updatedAt: string | null;
  completedAt: string | null;
}

export interface TransferDetail extends TransferSummary {
  version: number;
  lines: Array<{
    id: string;
    productId: string;
    sku: string;
    productName: string;
    unit: string;
    quantity: number;
  }>;
  history: Array<{
    id: string;
    fromStatus: TransferStatus | null;
    toStatus: TransferStatus;
    comment: string | null;
    changedAt: string;
  }>;
  movements: StockMovement[];
  allowedActions: TransferAction[];
}

export interface Page<T> {
  content: T[];
  totalPages: number;
  totalElements: number;
  number: number;
  size: number;
}

export interface Dashboard {
  activeWarehouses: number;
  totalWarehouses: number;
  totalProducts: number;
  totalUnitsOnHand: number;
  totalUnitsReserved: number;
  totalUnitsAvailable: number;
  transferCountsByStatus: Record<TransferStatus, number>;
  lowStockThreshold: number;
  lowStockItems: Array<{
    warehouseId: string;
    warehouseCode: string;
    warehouseName: string;
    productId: string;
    sku: string;
    productName: string;
    unit: string;
    quantity: number;
    reserved: number;
    available: number;
  }>;
  recentTransfers: TransferSummary[];
}

export interface TransferFilters {
  status?: TransferStatus;
  sourceId?: string;
  destinationId?: string;
  q?: string;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export interface StockShortage {
  productId: string;
  sku: string;
  productName: string;
  requested: number;
  available: number;
}

export class ApiError extends Error {
  constructor(message: string, readonly code: string | undefined, readonly details: unknown[]) {
    super(message);
    this.name = "ApiError";
  }
}

const apiBase = import.meta.env.VITE_API_BASE_URL ?? "/api/v1";
const tokenKey = "stm-token";

export function getAuthToken(): string | null {
  return sessionStorage.getItem(tokenKey);
}

export function setAuthToken(token: string): void {
  sessionStorage.setItem(tokenKey, token);
}

export function clearAuthToken(): void {
  sessionStorage.removeItem(tokenKey);
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const token = getAuthToken();
  const response = await fetch(`${apiBase}${path}`, {
    ...init,
    headers: {
      ...(init?.body ? { "Content-Type": "application/json" } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...init?.headers,
    },
  });
  if (!response.ok) {
    if (response.status === 401 && token) {
      clearAuthToken();
      window.dispatchEvent(new Event("stm:auth-expired"));
    }
    const body = await response.json().catch(() => null) as { message?: string; code?: string; details?: unknown[] } | null;
    throw new ApiError(
      body?.message ?? `Request failed (${response.status})`,
      body?.code,
      Array.isArray(body?.details) ? body.details : [],
    );
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}

async function requestBlob(path: string): Promise<Blob> {
  const token = getAuthToken();
  const response = await fetch(`${apiBase}${path}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (!response.ok) {
    if (response.status === 401 && token) {
      clearAuthToken();
      window.dispatchEvent(new Event("stm:auth-expired"));
    }
    const body = await response.json().catch(() => null) as { message?: string } | null;
    throw new ApiError(body?.message ?? `Request failed (${response.status})`, undefined, []);
  }
  return response.blob();
}

function queryString(values: object): string {
  const params = new URLSearchParams();
  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined && value !== "") params.set(key, String(value));
  });
  const query = params.toString();
  return query ? `?${query}` : "";
}

export const api = {
  login: (body: { email: string; password: string }) =>
    request<LoginResponse>("/auth/login", { method: "POST", body: JSON.stringify(body) }),
  currentUser: () => request<AuthUser>("/auth/me"),
  logout: () => request<void>("/auth/logout", { method: "POST" }),
  dashboard: (threshold = 10) => request<Dashboard>(`/dashboard?lowStockThreshold=${threshold}`),
  warehouseDashboard: (threshold = 10) =>
    request<WarehouseDashboard>(`/dashboard/warehouse?lowStockThreshold=${threshold}`),
  warehouses: (active?: boolean) => request<Warehouse[]>(`/warehouses${queryString({ active: active === undefined ? undefined : String(active) })}`),
  transferWarehouseOptions: () => request<Array<Pick<Warehouse, "id" | "code" | "name" | "active">>>("/warehouses/transfer-options"),
  warehouse: (id: string) => request<Warehouse>(`/warehouses/${id}`),
  createWarehouse: (body: { code: string; name: string; address: string }) =>
    request<Warehouse>("/warehouses", { method: "POST", body: JSON.stringify(body) }),
  updateWarehouse: (id: string, body: { code: string; name: string; address: string }) =>
    request<Warehouse>(`/warehouses/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  setWarehouseActive: (id: string, active: boolean) =>
    request<Warehouse>(`/warehouses/${id}/active`, { method: "PATCH", body: JSON.stringify({ active }) }),
  warehouseStock: (id: string) => request<StockRow[]>(`/warehouses/${id}/stock`),
  warehouseMovements: (id: string) =>
    request<Page<StockMovement>>(`/warehouses/${id}/movements?size=20`),
  adjustStock: (warehouseId: string, body: { productId: string; delta?: number; newQuantity?: number; reason: string }) =>
    request<StockRow>(`/warehouses/${warehouseId}/stock-adjustments`, { method: "POST", body: JSON.stringify(body) }),
  products: (q?: string) => request<Product[]>(`/products${queryString({ q })}`),
  createProduct: (body: { sku: string; name: string; unit: string }) =>
    request<Product>("/products", { method: "POST", body: JSON.stringify(body) }),
  updateProduct: (id: string, body: { sku: string; name: string; unit: string }) =>
    request<Product>(`/products/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  managers: () => request<ManagerUser[]>("/admin/users"),
  createManager: (body: { name: string; email: string; password: string; warehouseId: string }) =>
    request<ManagerUser>("/admin/users", { method: "POST", body: JSON.stringify(body) }),
  updateManager: (id: string, body: { name: string; email: string; warehouseId: string }) =>
    request<ManagerUser>(`/admin/users/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  setManagerActive: (id: string, active: boolean) =>
    request<ManagerUser>(`/admin/users/${id}/active`, { method: "PATCH", body: JSON.stringify({ active }) }),
  auditEvents: (page = 0) => request<Page<AuditEvent>>(`/admin/audit-events?page=${page}&size=50`),
  transfers: (filters: TransferFilters = {}) =>
    request<Page<TransferSummary>>(`/transfers${queryString(filters)}`),
  transfer: (id: string) => request<TransferDetail>(`/transfers/${id}`),
  createTransfer: (body: {
    sourceWarehouseId: string;
    destinationWarehouseId: string;
    lines: Array<{ productId: string; quantity: number }>;
    notes?: string;
    requestedBy?: string;
  }) => request<TransferDetail>("/transfers", { method: "POST", body: JSON.stringify(body) }),
  transitionTransfer: (id: string, action: TransferAction, comment: string) =>
    request<TransferDetail>(`/transfers/${id}/${action.toLowerCase()}`, {
      method: "POST",
      body: JSON.stringify({ comment }),
    }),
  transferExportUrl: (filters: Omit<TransferFilters, "page" | "size"> = {}) =>
    `${apiBase}/transfers/export${queryString(filters)}`,
  downloadTransferExport: (filters: Omit<TransferFilters, "page" | "size"> = {}) =>
    requestBlob(`/transfers/export${queryString(filters)}`),
};
