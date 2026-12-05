# 10.3 — UI API Specification (implemented)

> **Base path:** `/api/ui/v1` — API นี้มีไว้สำหรับ Web UI (ผ่าน Next.js BFF) เท่านั้น
> **ไม่ใช่** legacy SOAP/REST contract (ดู CLR-036 / ADR-015) และไม่ใช่ `/api/v1` ใน blueprint
> เอกสารนี้สะท้อน controller ที่มีอยู่จริงใน `apps/backend/wom-api` (ตรวจกับ source แล้ว)

## 1. กติกากลาง

| หัวข้อ | ค่า |
|---|---|
| Content-Type | `application/json` (ทุก endpoint) |
| Auth | bearer JWT (OIDC) หรือ — เฉพาะ profile `local` — header `X-WOM-Dev-Key` |
| Paging | `page` (0-based, default 0), `size` (default 10) → `{items,total,page,size}` |
| Sort | เฉพาะ `/events`: `sort`, `direction` (`asc`/`desc`) |
| Error | `ApiError` + `correlationId` (จาก `CorrelationIdFilter`, echo ใน response header) |
| Date/time | ISO-8601 (`2026-12-03T09:50:20`) เวลาไทยตามที่ legacy แสดง |

### Error shape

```json
{
  "code": "VALIDATION_FAILED",
  "message": "request validation failed",
  "status": 400,
  "correlationId": "8f1e…",
  "timestamp": "2026-12-05T03:10:22Z",
  "fieldErrors": [{ "field": "typeLabel", "message": "must not be blank" }]
}
```

| HTTP | code ที่พบ |
|---|---|
| 400 | `VALIDATION_FAILED`, `BAD_REQUEST` |
| 401 | (Spring Security entry point — body ว่าง) |
| 403 | `ACCESS_DENIED` (`AccessDeniedException`) |
| 404 | `NOT_FOUND` (`NotFoundException`) |
| 405 | `METHOD_NOT_ALLOWED` |
| 409 | `CONFLICT` |
| 501 | `PLACEHOLDER_ACTION` |
| 500 | `INTERNAL_ERROR` |

## 2. Event Info — `/events`

| Method | Path | Permission (menu) | คำอธิบาย |
|---|---|---|---|
| GET | `/events` | Event 145 VIEW | ค้นหา event (paged) |
| GET | `/events/{normalisedEventId}` | 145 VIEW | Event Detail (read-only) |
| GET | `/events/{normalisedEventId}/history` | 145 VIEW | child events |
| GET | `/events/summary` | 146 VIEW | group by class + type |
| GET | `/events/dashboard` | 147 VIEW | group by type + 4 counters |
| GET | `/events/dashboard-by-system` | 148 VIEW | group by `event_source` |
| GET | `/events/sy-info?aPartyId=` | 149 VIEW | event type 144 ล่าสุดของ party |
| GET | `/events/types` | 145 VIEW | dropdown ของ event type (type 60038) |
| POST | `/events/{normalisedEventId}/actions` | 145 UPDATE | placeholder → **501** |

**Query params ของ `/events`:** `normalisedEventId`, `parentNormalisedEventId`,
`externalFileRecordNr`, `aPartyId`, `fromEventDate`, `toEventDate`,
`eventClassCode`, `eventTypeCode`, `page`, `size`, `sort`, `direction`
(ทั้งหมด optional; ค่าว่าง = ไม่กรอง)

**`/events/summary`:** `externalFileRecordNr`, `aPartyId`, `fromEventDate`,
`toEventDate`, `eventSource`, `eventClassCode`, `eventTypeCode`

**`/events/dashboard`:** `fromEventDate`, `toEventDate`, `eventClassCode`, `system`

**`/events/dashboard-by-system`:** `fromEventDate`, `toEventDate`

**Body ของ actions:** `{ "action": "REORDER" | "GO_NEXT_STEP" | "RECALLBACK" | "SY_FIX" }`
(ชื่ออื่นถือเป็น `UNKNOWN` แต่ยังตอบ 501 และบันทึก audit)

ตัวอย่าง Event row:

```json
{
  "normalisedEventId": 12861882,
  "externalFileRecordNr": "hlr-20261203 095020 394251",
  "aPartyId": "66830130900",
  "bPartyId": null,
  "cPartyId": null,
  "eventStartDate": "2026-12-03T09:50:20",
  "eventClassCode": 0,
  "eventClass": "Success",
  "eventTypeCode": 178,
  "charge": null
}
```

ตัวอย่าง Event Detail (ย่อ): `parentNormalisedEventId`, `fileRecordNr`,
`reprocessedCount`, `aPartyId`/`aPartyNetworkId`/`aPartyName`, `bPartyId`,
`eventStartDate`, `processStartDate`, `processEndDate`, `replyDate` (null — **BACKEND-CLR-05**),
`eventClassCode`, `eventClass`, `eventTypeCode`, `eventSubTypeCode`,
`replyClassCode` (null), `replyMessage` (null), `errorMessageId`, `errorMessage`,
`eventSource`, `charge`, `readOnly` (true), `attachmentPresent`

## 3. Base Info

| Method | Path | Permission (menu) |
|---|---|---|
| GET | `/reference-types?typeLabel=&page=&size=` | 201 VIEW |
| GET | `/reference-types/{typeId}` | 201 VIEW |
| POST | `/reference-types` | 201 INSERT |
| PUT | `/reference-types/{typeId}` | 201 UPDATE |
| DELETE | `/reference-types/{typeId}` | 201 DELETE (409 ถ้ายังมี code) |
| GET | `/reference-codes?referenceTypeId=&codeLabel=&page=&size=` | 202 VIEW |
| GET | `/reference-codes/by-type/{referenceTypeId}` | 202 VIEW |
| GET | `/reference-codes/{referenceTypeId}/{referenceCode}` | 202 VIEW |
| POST | `/reference-codes` | 202 INSERT |
| PUT | `/reference-codes/{referenceTypeId}/{referenceCode}` | 202 UPDATE |
| DELETE | `/reference-codes/{referenceTypeId}/{referenceCode}` | 202 DELETE (soft: `valid_ind_code=0`) |

Body: reference type = `{typeLabel, abbreviation, description}` (ทั้งหมด required, max 255/255/510)
Body: reference code = `{referenceTypeId, fullName, shortName, detail?, childAttributeTypeId?, enabled?}`
Response: `{referenceTypeId, referenceCode, fullName, shortName, detail, enabled, childAttributeTypeId, lastModified}`

## 4. Security

| Method | Path | Permission (menu) |
|---|---|---|
| GET | `/profiles?profileName=&page=&size=` | 301 VIEW |
| GET | `/profiles/options` | 301 VIEW |
| GET | `/profiles/{profileId}` | 301 VIEW |
| POST | `/profiles` | 301 INSERT |
| PUT | `/profiles/{profileId}` | 301 UPDATE |
| PUT | `/profiles/{profileId}/permissions/{menuId}` | 301 UPDATE |
| DELETE | `/profiles/{profileId}/permissions/{menuId}` | 301 DELETE |
| GET | `/menus?system=&level=&menuName=&page=&size=` | 302 VIEW |
| GET | `/menus/all` | 302 VIEW |
| GET | `/menus/{menuId}` | 302 VIEW |
| POST | `/menus` | 302 INSERT |
| PUT | `/menus/{menuId}` | 302 UPDATE |
| DELETE | `/menus/{menuId}` | 302 DELETE (409 ถ้ายังมีเมนูลูก) |
| GET | `/users?userName=&profileId=&page=&size=` | 303 VIEW |
| GET | `/users/{userId}` | 303 VIEW |
| POST | `/users` | 303 INSERT |
| PUT | `/users/{userId}` | 303 UPDATE |
| PUT | `/users/{userId}/password` | 303 UPDATE |

Body: profile = `{profileName, description?}`; role = `{permissions: ["VIEW","UPDATE"]}`;
menu = `{menuName, description?, url, level, order?, system?, parentMenuId?, visible?}`;
user = `{operatorId?, userName, loginName, profileId?, phoneWork?, phoneMobile?, email?, status?}`;
password = `{password, confirmPassword}` (ไม่ตรงกัน = 400 `VALIDATION_FAILED`)

`DELETE /menus/{menuId}` ตอบ `204`; `PUT /users/{userId}/password` ตอบ `204`

## 5. Health

| Method | Path | Auth |
|---|---|---|
| GET | `/actuator/health`, `/actuator/health/**`, `/actuator/info` | ไม่ต้อง auth (permitAll) |

## 6. Contract กับ Web

- Web เรียกผ่าน `/api/wom/<path>` → BFF map ไป `WOM_API_BASE_URL + /api/ui/v1/<path>`
- BFF เติม `X-WOM-Dev-Key` และ `content-type` เอง; ฝั่ง browser ไม่มี credential
- ถ้า upstream ล่ม BFF ตอบ `502 {code: "UPSTREAM_UNAVAILABLE"}` (ไม่ใช่ shape ของ backend)
- Web ใช้ 4 method: GET/POST/PUT/DELETE เท่านั้น (ไม่มี PATCH)

> `openapi.yaml` ในโฟลเดอร์นี้เป็น spec ฉบับเต็มของ endpoint ข้างต้น
