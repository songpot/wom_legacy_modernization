# 10.7 — Test Strategy & Results

## 1. ชุดทดสอบที่รันจริง

```bash
cd apps/backend
mvn -B clean package        # unit + integration + architecture + OIDC
cd apps/web
npm run typecheck && npm run build
```

ผลล่าสุด (รอบที่ผสาน Docker Compose): **40 tests ผ่านทั้งหมด** (16 application, 24 api),
`BUILD SUCCESS`; web `tsc --noEmit` และ `next build` ผ่าน

| Test class | จำนวน | ครอบอะไร |
|---|---|---|
| `UiApiIntegrationTest` | 13 | MockMvc ทุก endpoint หลัก: paging, validation, 404/409/501, permission, placeholder |
| `EventQueryServiceTest` | 6 | summary/dashboard/by-system/sy/types + permission guard |
| `DomainModelTest` | 5 | invariant ของ `NormalisedEvent`, `AppUser`, `Profile.allows`, paging |
| `ReferenceDataServiceTest` | 4 | create/update/disable + conflict (type ที่ยังมี code) |
| `UserServiceTest` | 4 | create/update/change password (ความยาว, confirm, ไม่เก็บ plaintext) |
| `ArchitectureTest` (api + domain rules) | 4 | module dependency rules |
| `EventActionServiceTest` | 2 | placeholder → exception + audit |
| `OidcResourceServerTest` | 2 | ไม่มี token = 401; issuer ว่าง = ไม่มี decoder |

integration test ต่อ PostgreSQL จริง (`wom_poc_test`) ผ่าน env
`WOM_TEST_DB_URL` / `WOM_TEST_DB_USER` / `WOM_TEST_DB_PASSWORD`
(ดูคำสั่ง Docker ที่ [`README.md`](README.md))

## 2. การทดสอบด้วยมือที่ทำแล้ว (ไม่ใช่ automated)

| รายการ | ผล |
|---|---|
| `docker compose up -d --build` → db/api/web healthy | ผ่าน (api healthy ใน ~11s) |
| `GET /actuator/health` | 200 |
| BFF `GET /api/wom/events?limit=2` (ผ่าน web container) | 200 + ข้อมูลจริง (`normalisedEventId` 12861882 …) |
| หน้า `/event-info/event` | 200 และแสดง “1,585,969 records match · lot 1 (250 loaded)” |
| Event Detail + History | เปิดได้, parent id + history 2 แถว |
| Summary / Dashboard / Dashboard By System / SY / Reference Type / Reference Code / Profile / User / Menu | ตรวจถึงระดับ HTTP 200 + ข้อมูลถูก shape (ไม่ได้คลิกตรวจทุก element) |

## 3. สิ่งที่ยัง **ไม่** ทดสอบ (ต้องยอมรับก่อนใช้งานจริง)

1. **ไม่มี E2E อัตโนมัติ** (Playwright ของ mockup ยังชี้ที่ UI เดิมและไม่ได้ผูกกับ API)
2. **ไม่มี load/performance test** — lot 250 แถว, aggregation บน 1.58M แถว ยังไม่วัดเวลา
   ภายใต้ concurrency จริง
3. **ไม่มี Oracle compatibility test** — ทุก query รันบน PostgreSQL เท่านั้น
4. **ไม่มี auth test กับ IdP จริง** — bearer path ทดสอบด้วย mock issuer เท่านั้น
5. **ไม่มี security scan** (SAST/dependency/container) ใน repo นี้
6. ไม่ได้ทดสอบ two-user data isolation เพราะ POC ยังไม่มี row-level scope
7. ไม่ได้ทดสอบ browser ทุกจอแบบ end-to-end (ดูข้อ 2)

## 4. เกณฑ์ที่ใช้ตัดสินว่า "พร้อม review"

- build + test เขียวทั้ง backend และ web
- endpoint ที่ Web เรียกทุกตัวตอบ 200 ด้วยข้อมูลจาก DB จริง (ผ่าน BFF)
- endpoint ที่อยู่นอก scope ตอบ 501 อย่างชัดเจนและไม่เปลี่ยน state
- ไม่มี secret/credential production ใน repo หรือใน image
