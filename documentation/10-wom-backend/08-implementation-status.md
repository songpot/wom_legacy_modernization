# 10.8 — Implementation Status

> **สถานะรอบนี้: `BACKEND_MODULES_READY_FOR_REVIEW`**
> ผ่าน: build + 40 tests + web typecheck/build + docker compose (db/api/web healthy)
> ยังไม่ผ่าน/ยังไม่มี: Oracle compatibility, IdP จริง, E2E อัตโนมัติ, load test,
> security scan → **ห้ามใช้คำว่า PRODUCTION_READY / ORACLE_COMPATIBLE**

## 1. ที่ทำเสร็จ (ตรวจกับ source แล้ว)

| ด้าน | รายการ |
|---|---|
| Backend scaffold | Maven 5 modules (`wom-domain`, `wom-application`, `wom-infrastructure`, `wom-api`, `wom-worker`), Java 25, Spring Boot 4.2.0 |
| Event Info | search (8 เงื่อนไข + paging/sort), detail (read-only), history, summary, dashboard, dashboard-by-system, sy-info, event types |
| Event actions | ReOrder / Go Next Step / Recallback / SY Fix → audit + **501** (ไม่เปลี่ยน state) |
| Base Info | Reference Type CRUD (delete ถูกปฏิเสธถ้ายังมี code), Reference Code CRUD + disable (soft delete) |
| Security | Profile CRUD + role grid (4 ธง/เมนู), Menu CRUD (tree), User CRUD + change password (BCrypt) |
| Audit | `audit.audit_entry` เขียนใน transaction เดียวกับ mutation |
| Auth | OIDC resource-server path (ยังไม่เปิดใช้) + dev API key เฉพาะ profile `local` |
| Permission | deny-by-default ต่อเมนู (145–149, 201–202, 301–303) |
| Data | import SIT: `NORMALISED_EVENT` 1,585,969 / `REFERENCE_CODE` 254 / `SUB_CREDIT_LIMIT` 41,667, reconciliation PASS |
| Web integration | BFF `/api/wom/[...path]`, typed client, mappers, provider สำหรับ label; ทุกจอใน `apps/web` เรียก API จริงแล้ว |
| Docker | compose stack เดียว: `db` + `api` + `web` (ดู [`01-architecture.md`](01-architecture.md)) |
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
| Credit / Payment / Customer / Order module | ยังไม่มีใน POC (blueprint เท่านั้น) |
| Worker jobs / outbox / broker | ยังเป็น placeholder (ADR-005 OPEN) |
| Report / Report Config menu | มีในเมนู seed แต่ยังไม่มีหน้าจอ/API |
| Login จริง + session + CSRF ที่ BFF | รอ IdP (ADR-007) |
| Oracle adapter + Flyway `oracle` profile | ต้องมี Oracle sandbox + DBA approval |
| CI/CD pipeline | ยังไม่มี workflow ใน repo |

## 4. ข้อจำกัดที่ต้องแจ้งผู้ตรวจ

1. ข้อมูลเป็น **SIT export** ไม่ใช่ production — ตัวเลขบนจอไม่ใช่ตัวเลขธุรกิจจริง
2. aggregation (dashboard/summary) คำนวณจาก `event_class_code` ตรง ๆ; ถ้า legacy
   ใช้ rule อื่น ต้องแก้ — ดู **BACKEND-CLR-10** (EVENT_CLASS ไม่มี code `-2`/`-1`
   ในข้อมูลที่ import → Queue/Process มักเป็น 0)
3. “Lot” 250 แถวเป็นข้อตกลงของ Web (legacy UI) ไม่ได้ถูกบังคับที่ backend
4. dev API key = shared secret ของเครื่องพัฒนา ไม่ใช่ authentication สำหรับผู้ใช้จริง
5. ไม่มี row-level scope: ผู้ใช้ที่ได้สิทธิ์บนเมนูเห็นข้อมูลทุกแถว
