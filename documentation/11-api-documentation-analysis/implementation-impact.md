# 11.8 — Implementation Impact (เทียบกับ backend ปัจจุบัน)

## 1. สรุปคำตัดสิน

**ไม่มีการแก้ไขโค้ดใด ๆ ในรอบนี้** เพราะ:

1. เอกสารทั้งชุดเป็น **SOAP/XML สำหรับ order flow ไป OCS/CBS/HLR/SCG**
   ซึ่งเป็น *คนละชั้น* กับ UI API (`/api/ui/v1`, REST/JSON) ที่ POC implement
2. การ implement ต้องเรียก **ระบบภายนอกจริง** (OCS, Provisioning, HLR, SCG)
   ซึ่งถูกห้ามใน scope ที่อนุมัติ
3. ยังขาด WSDL/XSD, error catalog, ตาราง `SCG Product Mapping`, และกติกา
   retry/timeout → ถ้าเขียนตอนนี้ต้องเดา behaviour (ห้ามตามกติกาโครงการ)

## 2. ช่องว่างเทียบกับ module ที่มีอยู่

| Module ปัจจุบัน | สิ่งที่มี | สิ่งที่เอกสารต้องใช้ | ช่องว่าง |
|---|---|---|---|
| `wom-domain` | `NormalisedEvent`, `ReferenceType/Code`, `AppUser/Profile/Menu/Permission`, `AuditEntry`, paging | `Order`, `OrderItem`, `Revision`, `OrderCallType`, CBS value objects (`OfferingKey`, `SubAccessCode`, `BEID`) | ❌ ไม่มี |
| `wom-application` | `EventQueryService`, `EventActionService` (501), `Reference*Service`, `Profile/Menu/UserService`, `AuditService`, `PermissionService` | use case ส่ง order, แปลงเป็น OCS format, จัดการ retry/revision | ❌ ไม่มี |
| `wom-infrastructure` | JPA adapters (PostgreSQL), Flyway `poc/V1…V5`, BCrypt | SOAP client (CXF/JAXB), ตาราง order/outbox, ตาราง `SCG_PRODUCT_MAPPING`, adapter ไป Provisioning/HLR/SCG | ❌ ไม่มี |
| `wom-api` | REST controller `/api/ui/v1/**`, `ApiSecurityConfig`, `DevApiKeyFilter`, `GlobalExceptionHandler` | SOAP endpoint `/cat_wom/services/*` (contract เดิม) | ❌ ไม่มี — และ **ต้องไม่ปนกับ** `/api/ui/v1` |
| `wom-worker` | `PlaceholderJob` | worker สำหรับ retry/queue ของ order (3 ครั้งตาม BR-16) | ❌ ยังเป็น placeholder |
| Database (POC) | `event`, `basedata`, `security`, `audit`, `legacy_import` | ตาราง order/order_item/order_event, ตาราง mapping SCG | ❌ ไม่มี |
| Web UI (`apps/web`) | Event Info / Base Info / Security ต่อ backend จริง | ยังไม่มีหน้าจอ order เหล่านี้ในเอกสาร | ไม่ใช่ช่องว่างของรอบนี้ (CLR-25) |

## 3. สิ่งที่ **ไม่** กระทบ (ยืนยันแล้ว)

- `/api/ui/v1/**` ทั้งหมดยังคงเดิม — เอกสารไม่ได้กล่าวถึง REST เลย
- `openapi.yaml` ของ POC ไม่ต้องแก้
- Docker stack (`db`/`api`/`web`) ไม่ต้องเพิ่ม service ใด ๆ ในรอบนี้
- ไม่มีการเปลี่ยน schema หรือ migration (ไม่มีตารางใหม่)
- Web BFF `/api/wom/[...path]` ไม่ต้องแก้

## 4. ผลต่อการปิด CLR-036 (legacy contract freeze)

| ต้องมี | สถานะหลังตรวจเอกสาร |
|---|---|
| รายการ operation + URL | ✅ ได้ 26 รายการ (`api-catalog.md`) |
| field definitions | ⚠️ ได้บางส่วน (request ครบเกือบทั้งหมด, response ไม่มีตาราง) |
| WSDL/XSD | ❌ ไม่มี |
| error contract | ❌ ไม่มี (มีแต่ `ReturnCode=0`) |
| auth ของ endpoint | ❌ ไม่มี |
| ยืนยันว่าเป็นสัญญาปัจจุบัน | ❌ ไม่มี (เอกสารปี 2020) |

→ **ยังปิด CLR-036 ไม่ได้** (API-DOC-CLR-24)

## 5. ลำดับงานที่แนะนำ (sprint ถัดไป)

| ลำดับ | งาน | ต้องมีก่อน | ผลลัพธ์ |
|---|---|---|---|
| 1 | ขอคำตอบ CLR-01, 03, 08, 09, 18, 19, 20 จากเจ้าของระบบ + WSDL/XSD จาก environment ที่อนุญาต | — | contract ที่ลงนามแล้ว |
| 2 | จัดทำ **legacy SOAP contract inventory** (field-level) จาก WSDL + เอกสารนี้ | 1 | เอกสารกลางที่ ADR-015 ใช้อ้างได้ |
| 3 | ออกแบบ `order` schema (order, order_item, order_event) + outbox | 1 | migration ใหม่ (`V6…`) — ยังไม่ผูกกับระบบจริง |
| 4 | SOAP adapter skeleton ด้วย **recorded XML fixtures** (ไม่เรียก outbound จริง) | 1, 2 | unit/integration test ที่ไม่แตะระบบภายนอก |
| 5 | worker retry/backoff ตามกติกาที่ได้จาก CLR-10 | 1, 4 | worker จริงแทน `PlaceholderJob` |
| 6 | เปิด integration เฉพาะ environment ที่ได้รับอนุญาต (SIT) พร้อม evidence | 1–5 | ผลทดสอบที่อ้างได้ |

> ข้อ 1 เป็นเงื่อนไขของทุกข้อถัดไป — การเริ่มเขียน adapter ก่อนได้สัญญา
> จะขัดกับกติกา "ห้าม invent business logic" ของโครงการ

## 6. ความเสี่ยงถ้าเริ่ม implement ทันที

| ความเสี่ยง | ผล |
|---|---|
| เดา `OrderItemId` จากตารางที่ไม่คงที่ (CLR-13) | order ถูก reject ที่ OCS หรือทำงานผิด item |
| เดา retry/timeout (CLR-09, CLR-10) | ทำรายการซ้ำ (เติมเงิน/เปลี่ยน offer ซ้ำ) |
| เดา error mapping (CLR-20) | UI แสดงสถานะผิด และ audit ไม่ตรงความจริง |
| เดา `BEID` (CLR-07) | ส่ง order เข้า BE ผิด |
| implement SOAP ที่ path `/cat_wom/services/*` โดยไม่มี auth spec (CLR-08) | เปิด endpoint ที่ไม่มี security requirement รองรับ |
