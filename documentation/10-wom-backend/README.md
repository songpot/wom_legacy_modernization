# 10 — WOM Backend (POC Implementation)

เอกสารชุดนี้บันทึก **สิ่งที่สร้างจริง** ใน `apps/backend` (Spring Boot modular monolith)
และการเชื่อม Web (`apps/web`) เข้ากับ backend นั้น ต่างจาก `08-modernization-blueprint/`
ที่เป็น *ข้อเสนอ* — ที่นี่คือ **implementation status ของ POC**

> **สถานะปัจจุบัน: `BACKEND_MODULES_READY_FOR_REVIEW`**
> ใช้ได้กับ POC บน PostgreSQL เท่านั้น **ยังไม่ผ่านการทดสอบกับ Oracle หรือ IdP จริง**
> ห้ามอ้างว่า PRODUCTION_READY หรือ ORACLE_COMPATIBLE

## สารบัญ

| ไฟล์ | เนื้อหา |
|---|---|
| [`01-architecture.md`](01-architecture.md) | โครงสร้าง Maven modules, dependency rules, runtime topology, Docker Compose |
| [`02-module-specification.md`](02-module-specification.md) | module ที่ implement แล้ว (event, basedata, security, audit), กติกา, สิทธิ์ต่อเมนู |
| [`03-api-specification.md`](03-api-specification.md) | UI API จริง `/api/ui/v1/**` + error shape + ตัวอย่าง |
| [`openapi.yaml`](openapi.yaml) | OpenAPI 3.1 ของ API ที่ implement แล้ว |
| [`04-database-design.md`](04-database-design.md) | schema/table ที่สร้างด้วย Flyway, เหตุผลของ FK/index, นโยบาย seed |
| [`05-security-design.md`](05-security-design.md) | API security, dev API key (profile `local`), permission model, ข้อจำกัด |
| [`06-audit-design.md`](06-audit-design.md) | `audit.audit_entry`, outcome, placeholder action |
| [`07-test-strategy.md`](07-test-strategy.md) | ชุดทดสอบที่รันจริง (40 tests) + สิ่งที่ยังไม่ครอบคลุม |
| [`08-implementation-status.md`](08-implementation-status.md) | ทำเสร็จ/ยังไม่ทำ/ข้อจำกัด ต่อจอ |
| [`09-need-clarification.md`](09-need-clarification.md) | `BACKEND-CLR-*` ที่ต้องคำตอบก่อนทำต่อ |
| [`data-migration/`](data-migration/) | กระบวนการ import ข้อมูล SIT → PostgreSQL + หลักฐาน reconciliation |

> เอกสาร API ที่ได้รับใหม่ (`legacy/document/`) ถูกวิเคราะห์แยกที่
> [`../11-api-documentation-analysis/`](../11-api-documentation-analysis/README.md) —
> เป็น SOAP order flow ที่ **ยังไม่ implement** และไม่กระทบ `/api/ui/v1`

## เริ่มใช้งาน (Docker Compose, stack เดียวกับ legacy_modernization)

```bash
# ครั้งแรกเท่านั้น: สร้าง .env จาก template แล้วใส่ค่า (compose ไม่ start ถ้าค่า required ว่าง)
cp .env.example .env

# ทั้ง stack: db + api + web (network/volume สร้างโดย compose เอง)
docker compose up -d --build

# web (BFF + UI)  http://127.0.0.1:13000
# api (debug)     http://127.0.0.1:18082/actuator/health
# db  (debug)     127.0.0.1:25432 (ตาม WOM_DB_* ใน .env)
docker compose ps
docker compose logs -f
```

คำเตือน: `docker compose down -v` จะลบ volume ฐานข้อมูล POC (ข้อมูล import หายทั้งหมด)

บราวเซอร์คุยกับ `web` เท่านั้น: Next.js route handler `/api/wom/[...path]` จะเติม
`X-WOM-Dev-Key` ฝั่ง server แล้ว forward ไป `http://api:8080/api/ui/v1/...`
(จึงไม่ต้องเปิด CORS และ browser ไม่เคยเห็น base URL/credential)

สำหรับการพัฒนาแบบไม่ใช้ container:

```bash
cd apps/backend && mvn -B package            # ต้องมี JDK 25 + Maven
java -jar wom-api/target/wom-api-0.1.0-SNAPSHOT.jar --spring.profiles.active=local
cd apps/web && npm install && npm run dev    # http://127.0.0.1:3100
```

## ขอบเขตที่อนุมัติแล้ว (และไม่ถูกขยายในรอบนี้)

| หัวข้อ | สถานะ |
|---|---|
| Event Info: Search / Detail / History / Summary / Dashboard / Dashboard By System / SY | อ่านอย่างเดียว (read-only) — ตรงตาม scope |
| Event Detail action (ReOrder / Go Next Step / Recallback / SY Fix) | **501 placeholder** + audit attempt ทุกครั้ง |
| Base Info: Reference Type / Reference Code | CRUD จริงบน POC DB (delete = disable) |
| Security: Profile (+ permission รายเมนู), Menu, User (+ เปลี่ยนรหัสผ่าน) | CRUD จริงบน POC DB |
| Legacy SOAP / legacy REST contract | **ไม่ทำในรอบนี้** — ติด CLR-036 (ADR-015) |
| Oracle production, credential จริง, DDL จริง | **ไม่แตะ** ทั้งหมด |

## สิ่งที่ **ไม่** ยืนยัน (ห้ามตีความว่าเสร็จ)

- ไม่มีข้อมูล production และไม่ได้เทียบผลกับ production Oracle
- ไม่ได้ทดสอบกับ identity provider จริง (OIDC ยังเป็น code path ที่ยังไม่ถูกใช้จริง)
- dev API key เป็นกลไกของ POC ไม่ใช่ production auth
- business rule หลายข้อไม่มีใน source ที่อนุมัติ → ดู [`09-need-clarification.md`](09-need-clarification.md)
