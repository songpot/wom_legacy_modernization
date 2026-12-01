# 05.4 — API Specification

> 🔴 **อัปเดต Phase 2 review:** legacy API contract ถูก **FREEZE** (ADR-015) — path/method/param/payload/status/error/auth ห้ามเปลี่ยน
> **Inventory เต็ม (มีหลักฐานระดับ endpoint):** [`../08-modernization-blueprint/api/01-legacy-api-contract-inventory.md`](../08-modernization-blueprint/api/01-legacy-api-contract-inventory.md)
> **REST API ใหม่ (`/api/v1`) ใช้กับ Web UI เท่านั้น** — ห้ามใช้ path เดิม

## 1. Legacy API surface (as-is, CONFIRMED)

| ประเภท | Endpoint | Contract | หมายเหตุ |
|---|---|---|---|
| SOAP (inbound) | `POST /services/BcServices*Port` (32) | Huawei CBS XSD | `allowedMethods=*` (SEC-015) |
| SOAP (inbound) | `/services/CallBackWebServicePort` | `Request{OrderItem[], Properties}` | WOM → CRM callback |
| SOAP (inbound) | `/services/WoServicesPort` | Huawei WO schema | — |
| SOAP (inbound) | `/services/SDPBasicServices`, `UvcServicesModifyVoucherLockPort`, `HSS9860` | vendor XSD | — |
| JWS | `*.jws` (`My`, `SAM`, `EchoHeaders`, `StockQuoteService`) | Axis JWS | demo/legacy |
| WSDL | `/services/*?wsdl` | generated | — |
| PHP "API" | `getdata.php`, `execData.php`, `showDropdown.php` | **ไม่เป็นทางการ** — รับ `table/column/criteria/values` | **ไม่ใช่ API ที่ปลอดภัย (SEC-001)** |

**สรุป:** legacy ไม่มี REST API; การ integrate ภายในทำผ่าน SQL bridge + SOAP แบบ vendor-specific

## 2. Target REST API (PROPOSED — OpenAPI 3.1)

### 2.1 Conventions

| ด้าน | กติกา |
|---|---|
| Base path | `/api/v1` |
| Auth | Bearer JWT (จาก BFF) |
| Content-Type | `application/json` |
| Errors | RFC 7807 `application/problem+json` + `traceId` |
| Pagination | `page`, `size`, `sort` (max size 100) |
| Idempotency | header `Idempotency-Key` บน POST/PUT ที่สร้างผลข้างเคียง |
| Versioning | path version (`/v1`) + deprecation header |
| Concurrency | `If-Match` (ETag/version) สำหรับ update |
| Date/time | ISO-8601 UTC |
| Money | string decimal + currency (ไม่มี currency ใน legacy → CLR-033) |

### 2.2 Endpoints (slice แรก + core)

| Method | Path | Permission | คำอธิบาย |
|---|---|---|---|
| GET | `/customers` | `customer:read` | ค้นหา (customerTypeId, productId, serviceTypeId, q) |
| GET | `/customers/{id}` | `customer:read` | รายละเอียด |
| GET | `/customers/{id}/credit-limits` | `credit:limit:read` | auto/fix/temp + ช่วงมีผล |
| PUT | `/customers/{id}/credit-limits` | `credit:limit:update` | อัปเดต (idempotent, version check) |
| GET | `/payments` | `payment:read` | list/filter |
| POST | `/payments` | `payment:write` | บันทึก |
| GET | `/events` | `event:read` | ค้นหา event |
| GET | `/events/summary` | `event:read` | summary/dashboard |
| POST | `/attachments` | `attachment:write` | อัปโหลด (multipart) |
| GET | `/attachments/{id}` | `attachment:read` | signed URL |
| GET | `/me/menus` | (authenticated) | เมนูตามสิทธิ์ |
| GET/POST/PUT | `/integration-configs` | `integration:config:*` | config management (ADR-008) |
| POST | `/integration-configs/{id}/versions/{v}/approve` | `integration:config:approve` | maker-checker |
| POST | `/integration-configs/{id}/versions/{v}/activate` | `integration:config:activate` | activate/rollback |

### 2.3 ตัวอย่าง schema (credit)

```yaml
openapi: 3.1.0
info: { title: WOM Credit API, version: 0.1.0-draft }
paths:
  /customers/{id}/credit-limits:
    get:
      parameters: [{ name: id, in: path, required: true, schema: { type: integer, format: int64 } }]
      responses:
        '200':
          content:
            application/json:
              schema: { $ref: '#/components/schemas/CreditLimits' }
        '401': { $ref: '#/components/responses/Unauthorized' }
        '403': { $ref: '#/components/responses/Forbidden' }
    put:
      parameters:
        - { name: id, in: path, required: true, schema: { type: integer, format: int64 } }
        - { name: Idempotency-Key, in: header, required: true, schema: { type: string } }
        - { name: If-Match, in: header, required: false, schema: { type: string } }
      requestBody:
        content:
          application/json:
            schema: { $ref: '#/components/schemas/CreditLimitsUpdate' }
      responses:
        '200': { description: updated }
        '409': { description: version conflict }
components:
  schemas:
    CreditLimits:
      type: object
      properties:
        customerId: { type: integer, format: int64 }
        autoLimit: { type: string, description: decimal(17,2) }
        fixLimit: { type: string }
        tempLimit: { type: string }
        limitType: { type: integer, description: "CLR-003 (ยังไม่ทราบความหมาย)" }
        effectiveStart: { type: string, format: date }
        effectiveEnd: { type: string, format: date }
        version: { type: integer }
```

> `limitType` ยัง map ไม่ได้จนกว่า CLR-003 จะปิด — schema ใช้ integer ดิบ

## 3. Legacy → New API mapping

| Legacy | New |
|---|---|
| `getdata.php` (SELECT) | `GET /api/v1/<resource>` (typed, allowlisted) |
| `execData.php` (INSERT) | `POST /api/v1/<resource>` |
| `execData.php` (UPDATE) | `PUT/PATCH /api/v1/<resource>/{id}` |
| `execData.php` (DELETE) | `DELETE` + soft-delete policy |
| `showDropdown.php` | `GET /api/v1/reference-options?type=` |
| `getsequence.php` | server-side only (ไม่มี endpoint) |
| SOAP Huawei | คงไว้ผ่าน adapter (ไม่เปลี่ยน contract) |

## 4. Contract governance

| ข้อ | กติกา |
|---|---|
| Source of truth | `openapi.yaml` ใน repo (versioned) |
| Breaking change | ต้องขึ้น version ใหม่ + deprecation ≥1 minor |
| Client generation | Next.js client generate จาก spec (ไม่เขียนมือ) |
| Contract tests | adapter ทดสอบกับ recorded fixtures (ห้ามยิง production) |
| Security | ทุก path ต้องมี security scheme + permission annotation |
