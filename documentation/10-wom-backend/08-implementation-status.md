# 10.8 — Implementation Status

> **สถานะ: `BACKEND_MODULES_READY_FOR_REVIEW`; reliability sprint: local mock verified; security/evidence sprint: in progress**
> ผ่าน: build + 40 tests + web typecheck/build + docker compose (db/api/web healthy)
> ตารางผลด้านล่างเป็นหลักฐานเดิม Sprint 2; reliability sprint ผ่าน Maven/Compose/synthetic E2E
> ใน isolated test volume ณ 2026-12-05 → **ห้ามใช้คำว่า PRODUCTION_READY / ORACLE_COMPATIBLE**
>
> อัปเดตล่าสุด: **2026-12-05 (sprint 2)** — เพิ่ม Integration Foundation (order + outbox + SOAP boundary)
> ที่ [`../12-integration-foundation/`](../12-integration-foundation/README.md), แก้ defect ของ numeric id filter
> และทำให้ E2E ผ่านทั้งชุดที่ [`../13-e2e-stabilization/`](../13-e2e-stabilization/README.md)
> ก่อนหน้านี้: Docker stack เป็น compose-managed + เอกสารวิเคราะห์ API ที่ [`../11-api-documentation-analysis/`](../11-api-documentation-analysis/README.md)

## 1. ที่ทำเสร็จ (ตรวจกับ source แล้ว)

| ด้าน | รายการ |
|---|---|
| Backend scaffold | Maven 6 modules (`wom-domain`, `wom-application`, `wom-infrastructure`, `wom-api`, `wom-worker`, `wom-mock-soap`), Java 25, Spring Boot 4.2.0 |
| Event Info | search (8 เงื่อนไข + paging/sort), detail (read-only), history, summary, dashboard, dashboard-by-system, sy-info, event types |
| Event actions | ReOrder / Go Next Step / Recallback / SY Fix → audit + **501** (ไม่เปลี่ยน state) |
| Base Info | Reference Type CRUD (delete ถูกปฏิเสธถ้ายังมี code), Reference Code CRUD + disable (soft delete) |
| Security | Profile CRUD + role grid (4 ธง/เมนู), Menu CRUD (tree), User CRUD + change password (BCrypt) |
| Audit | `audit.audit_entry` เขียนใน transaction เดียวกับ mutation |
| Auth | OIDC resource-server issuer จาก `WOM_OIDC_ISSUER_URI`; dev API key เฉพาะ `local` ที่ไม่ใช่ `prod`/`production` และต้องกำหนด key เอง |
| Permission | deny-by-default ต่อเมนู (145–149, 201–202, 301–303) |
| Data | import SIT: `NORMALISED_EVENT` 1,585,969 / `REFERENCE_CODE` 254 / `SUB_CREDIT_LIMIT` 41,667, reconciliation PASS |
| Web integration | BFF `/api/wom/[...path]`, typed client, mappers, provider สำหรับ label; ทุกจอใน `apps/web` เรียก API จริงแล้ว |
| Docker | Compose stack เดียว: `db` + `api` + `web` + `worker` + internal `mock-soap`; latest reliability verification ผ่าน isolated local stack, ไม่ใช่ SIT/production |
| Docs | ชุดเอกสารนี้ + อัปเดต ADR-003 และเอกสาร architecture/api/auth ที่เกี่ยวข้อง |

## 2. สถานะต่อจอ (Web)

| จอ | Route | สถานะ |
|---|---|---|
| Event Search | `/event-info/event` | ข้อมูลจริง + lot 250 (ฝั่ง Web แบ่งหน้าใน lot) |
| Event Detail + History | เปิดจากผลค้นหา | read-only, Save ปิด, ปุ่ม action ยิง API → 501 |
| Event Summary | `/event-info/event-summary` | ข้อมูลจริง (aggregate จาก DB) |
| Event Dashboard | `/event-info/event-dashboard` | ข้อมูลจริง |
| Event Dashboard By System | `/event-info/event-dashboard-by-system` | ข้อมูลจริง (group by `event_source`) |
| SY Info | `/event-info/sy` | ข้อมูลจริง (event type 144 ล่าสุด) |
| Reference Type | `/base-info/reference-type` | CRUD จริง |
| Reference Code | `/base-info/reference-code` | CRUD จริง + disable |
| Profile | `/security/profile` | CRUD + role grid จริง |
| Menu | `/security/menu` | CRUD จริง |
| User | `/security/user` | CRUD + เปลี่ยนรหัสผ่านจริง |
| Login | `/login` | **ยังเป็น mock** (ไม่มี session/OIDC) — ไม่ได้ผูกกับ backend |

## 3. ที่ยังไม่ทำ / ทำไม่ได้ในรอบนี้

| รายการ | เหตุผล |
|---|---|
| Event action จริง (ReOrder/Go Next/Becallback/SY Fix) | นอก scope ที่อนุมัติ; legacy behaviour ยังไม่ยืนยัน |
| legacy SOAP / REST contract | ติดคำตอบ CLR-036 (ADR-015) — ต้องมี contract freeze ก่อน |
| Attachment / export เป็น `.xlsx` | ยังไม่มี object storage และ legacy export format ไม่ชัด |
| Credit / Payment / Customer modules | ยังไม่มีใน POC (blueprint เท่านั้น); Order มีเฉพาะ technical POC flow ใน sprint 14 |
| Worker / outbox recovery | V7 lease/fencing, bounded retry, Worker, Mock SOAP — Maven ผ่านและ Compose health ผ่านใน isolated stack; ไม่มี broker |
| Report / Report Config menu | มีในเมนู seed แต่ยังไม่มีหน้าจอ/API |
| Login จริง + session + CSRF ที่ BFF | รอ IdP (ADR-007) |
| Oracle adapter + Flyway `oracle` profile | ต้องมี Oracle sandbox + DBA approval |
| CI/CD pipeline | เพิ่ม workflow สำหรับ Maven/PostgreSQL และ synthetic order E2E; workflow จริงยังไม่ได้รัน |

## 3.1 หลักฐานการตรวจรอบล่าสุด (2026-12-05)

ทุกบรรทัดรันจริงบนเครื่องพัฒนา (Windows + Docker Desktop/WSL2) — คำสั่งอยู่ท้ายตาราง

| ตรวจ | ผลลัพธ์ | หลักฐาน |
|---|---|---|
| `docker compose config` | ผ่าน | compose ใหม่ (db/api/web, network+volume ของ compose) |
| build ทั้ง 3 image | ผ่าน | `legacy_modernization-db`, `-api`, `-web` |
| start จากสภาพว่าง (หลัง down) | ผ่าน | `legacy_modernization_db` healthy → `_api` healthy → `_web` Up |
| DB health + ข้อมูล | ผ่าน | `event.normalised_event` = **1,585,969** แถว (ข้อมูลเดิมไม่หาย) |
| Flyway | ผ่าน | `event.flyway_schema_history` V1…V5 `success = t` |
| API health | ผ่าน | `GET /actuator/health` → 200 |
| API auth boundary | ผ่าน | มี dev key → 200; ไม่มี key → **401** |
| API → DB | ผ่าน | `GET /api/ui/v1/events?size=1` คืนข้อมูลจริง |
| Web → BFF → API | ผ่าน | `GET :13000/api/wom/events?size=1` คืน payload เดียวกับ API |
| Web page | ผ่าน | `GET :13000/event-info/event` → 200 |
| dev key ไม่รั่ว | ผ่าน | 0 ครั้งใน `.next`, HTML และ `docker compose logs` |
| Backend build + tests | ผ่าน | `mvn -B clean package` BUILD SUCCESS, **40 tests / 8 classes, 0 failure** (4 + 2 + 13 + 5 + 4 + 2 + 6 + 4) |
| Web typecheck | ผ่าน | `npm run typecheck` exit 0 |
| Web build | ผ่าน | `next build` exit 0 (17 routes) |
| Playwright E2E | **ไม่ผ่านทั้งชุด** | **11 passed / 21 failed (32 tests, 8.1 นาที)** — spec ยังยึด fixture ของ mockup (event id ปลอม `1316637500`…, 250 แถว, 51 เมนู, 1 user) จึงไม่ตรงกับข้อมูล SIT จริง (1,585,969 แถว, 15 เมนู, 3 users) ดู §4 ข้อ 6 |

คำสั่งที่ใช้:

```bash
docker compose up -d --build && docker compose ps
cd apps/backend && mvn -B clean package          # ต้องมี WOM_TEST_DB_URL ชี้ไป DB ทดสอบ
cd apps/web && npm run typecheck && npm run build
cd apps/web && WOM_API_BASE_URL=http://127.0.0.1:18082 WOM_API_KEY=… npx playwright test
```

## 3.2 หลักฐานการตรวจ sprint 2 (2026-12-05)

| ตรวจ | ผลลัพธ์ | หลักฐาน |
|---|---|---|
| `mvn -B clean package` | BUILD SUCCESS — **76 tests / 0 failure** (domain 7, application 21, infrastructure 16, api 32) | Docker + `wom_poc_test` |
| Flyway V6 | apply สำเร็จบน `wom_poc` และ `wom_poc_test` | `event.flyway_schema_history` version 6 `success=t` |
| Order/outbox integration | 6 tests ผ่าน | `OrderFoundationIntegrationTest` |
| SOAP serialization/fault/fixtures/mock server | 16 tests ผ่าน | `SoapMessageTest`, `SoapFixturesTest`, `MockSoapServerTest` |
| Numeric id filter defect | **แก้แล้ว** (เดิม HTTP 500 `bigint ~~ text`) | `EventRepositoryAdapter` + regression test |
| Web typecheck | ผ่าน | `npm run typecheck` exit 0 |
| Playwright E2E | **32 passed / 0 failed** | `../13-e2e-stabilization/04-e2e-test-report.md` |
| Docker stack | api rebuild + healthy, web/db healthy, BFF flow ใช้ได้ | `docker compose ps` |

> **ยังไม่ทดสอบ:** การเรียก OCS/CBS/HLR/SCG จริง (ไม่มี WSDL/auth/error catalog),
> Oracle, load/stress, security scan → ห้ามใช้คำว่า PRODUCTION_READY หรือ ORACLE_COMPATIBLE

## 3.3 Reliability sprint — verification evidence (2026-12-05)

ผลตรวจรอบนี้ใน project/volume แยกจาก POC เดิม:

| ตรวจ | ผล | หลักฐาน |
|---|---|---|
| `mvn -B clean verify` | **BUILD SUCCESS**, 116 tests / 0 failure / 0 error | Maven container บน Java 25, PostgreSQL 17 isolated volume |
| Compose build | ผ่านครบ db/api/web/worker/mock-soap | `docker compose up -d --build` ใน `legacy_modernization_verify` |
| Flyway | V1–V7 ผ่าน | API health healthy บนฐานทดสอบใหม่ |
| Worker + Mock SOAP | healthy | Compose health checks ผ่าน |
| Web typecheck + build | ผ่าน | `npm run typecheck`; Next.js build ใน Docker image |
| Chromium order E2E | **1 passed / 0 failed** | `e2e/order-processing.spec.ts`: submit, delivery, duplicate idempotency, attempt, outbox published |

หยุดเฉพาะ verification containers/network โดยเก็บ volume `legacy_modernization_verify_pgdata` ไว้
และไม่แตะ volume POC เดิม. ชุด E2E 32 เคสเดิมไม่ได้รันกับฐานสะอาดนี้เพราะต้องใช้ SIT event dataset;
ผล 32/32 ในเอกสาร §3.2 เป็นผลรอบ Sprint 2. GitHub Actions workflow ถูกเพิ่มแต่ยังไม่มีผลรันจริง.

## 3.4 Sprint 16 security/evidence review

Static review พบและแก้ OIDC issuer environment binding ที่ไม่ตรง property path, เอา default Dev API Key ออกจาก API/BFF, จำกัด profile ของ dev filter ไม่ให้ทำงานร่วมกับ `prod`/`production`, และปิด Playwright trace/screenshot เพื่อกันบันทึกข้อมูลจาก SIT snapshot. เพิ่ม regression tests สำหรับ issuer flow, blank dev key และ profile expression; ผลรันให้ดูใน [Sprint 16 parity report](../17-event-compatibility/04-event-parity-report.md).

ข้อจำกัดที่ยังเปิด: Login/BFF ไม่มี user session จริง, `WOM_OIDC_AUDIENCE` ยังไม่ถูก validate, Order API ไม่มี per-menu/consumer authorization หรือ user audit, CORS allowlist และ production CSRF/session policy ยังไม่มี owner approval. ดู [`../16-evidence-and-security/04-modern-security-review.md`](../16-evidence-and-security/04-modern-security-review.md) และ `BACKEND-CLR-15…17`.

การยืนยัน Sprint 16 เพิ่มเติม (ฐานข้อมูล/volume แยกชื่อ `legacy_modernization_sprint16`):

| ตรวจ | ผล | หมายเหตุ |
|---|---|---|
| Compose image build และ health | ผ่าน; db/api/web/worker/mock-soap healthy | Docker Compose isolated stack |
| `mvn -B clean verify` | **BUILD SUCCESS**, 118 tests / 0 failure / 0 error / 0 skipped | Java 25, PostgreSQL 17 |
| Web typecheck + production build | ผ่าน | รันใน Playwright container |
| Playwright E2E | **1 passed / 32 failed (33 tests)** | Order Processing synthetic test ผ่าน; Event Info tests 32 เคสไม่มีแถวข้อมูลในฐานใหม่ที่ไม่มี SIT snapshot จึงยังยืนยัน SIT compatibility ไม่ได้ |
| `npm run lint` | รันไม่ได้บน host | ไม่มี Node version ที่ตั้งค่าไว้ และ package ไม่มี lint script |

หยุดเฉพาะ Sprint 16 verification stack โดยเก็บ volume เฉพาะของการตรวจไว้; volume POC เดิมไม่ถูกแตะ. ไม่สร้าง screenshot/trace ระหว่าง E2E.

## 4. ข้อจำกัดที่ต้องแจ้งผู้ตรวจ

1. ข้อมูลเป็น **SIT export** ไม่ใช่ production — ตัวเลขบนจอไม่ใช่ตัวเลขธุรกิจจริง
2. aggregation (dashboard/summary) คำนวณจาก `event_class_code` ตรง ๆ; ถ้า legacy
   ใช้ rule อื่น ต้องแก้ — ดู **BACKEND-CLR-10** (EVENT_CLASS ไม่มี code `-2`/`-1`
   ในข้อมูลที่ import → Queue/Process มักเป็น 0)
3. “Lot” 250 แถวเป็นข้อตกลงของ Web (legacy UI) ไม่ได้ถูกบังคับที่ backend
4. dev API key = shared secret ของเครื่องพัฒนา ไม่ใช่ authentication สำหรับผู้ใช้จริง
5. ไม่มี row-level scope: ผู้ใช้ที่ได้สิทธิ์บนเมนูเห็นข้อมูลทุกแถว
6. **Playwright E2E ยังไม่ตรงกับข้อมูลจริง — 11 passed / 21 failed:**
   spec ใน `apps/web/e2e` ถูกเขียนตอนเป็น mockup จึง hardcode event id
   (`1316637500`…) และคาดหวังจำนวน/ข้อความของข้อมูล mock (250 แถว, 51 เมนู,
   1 user, ป้าย “HLR Login”) — ตัวอย่างผลที่ยืนยันว่าเป็น fixture ไม่ใช่ API:
   `A Party Id` คาด `8300000` แต่ได้ `66830130900`; Reference Code คาด 4 แถว
   แต่ได้ 10; Menu คาด 51 แต่ได้ 15
   - ตรวจ API ที่เกี่ยวข้องแล้วคืนข้อมูลจริงทุกตัว (`/events/dashboard`,
     `/events/dashboard-by-system`, `/events/summary`, `/users`, `/profiles/options` → 200)
   - 4 เคส (จำนวนแถว user, `menu-form-id`, `operator-id` disabled,
     `role-form`) ยัง **ต้อง triage** ว่าเป็น spec เก่าหรือ UI gap จริง
   - ต้องมีงาน “ย้าย E2E ไปใช้ข้อมูล SIT จริง” แยก — ไม่ใช่การแก้ backend
7. **Integration foundation ยังไม่เชื่อมระบบจริง:** order/outbox/SOAP boundary ถูก implement และทดสอบ
   บน POC แล้ว แต่ `app.integration.soap.enabled=false` เป็นค่าเริ่มต้น; bean ที่ลงทะเบียนคือ
   `RefusingSoapOperationClient` → ไม่มีการเรียก OCS/CBS/Provisioning/HLR/SCG แม้แต่ครั้งเดียว
   (ดู [`../12-integration-foundation/`](../12-integration-foundation/README.md) และ `INT-CLR-*` 20 ข้อ)
8. **เอกสาร API ใหม่ (`legacy/document/`) ยังไม่ถูก implement:** ทั้งชุดเป็น SOAP
   order flow ไป OCS/CBS/HLR/SCG — ดู [`../11-api-documentation-analysis/implementation-impact.md`](../11-api-documentation-analysis/implementation-impact.md)
   และ `API-DOC-CLR-*` 25 ข้อ
