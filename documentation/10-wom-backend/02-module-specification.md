# 10.2 — Module Specification (implemented)

ทุก use case ตรวจสิทธิ์ที่ชั้น application ผ่าน `PermissionService.require(menuId, permission)`
โดยอิง **menu id ของ POC seed** (`MenuIds`) ซึ่งตรงกับผังเมนูของ legacy
(`admin` seed อยู่ profile 5 = Super User → ได้ทุกสิทธิ์)

| Menu | id | ใช้กับ |
|---|---|---|
| Event | 145 | Event search/detail/history/types + placeholder action |
| Event Summary | 146 | `/events/summary` |
| Event Dashboard | 147 | `/events/dashboard` |
| Event Dashboard By System | 148 | `/events/dashboard-by-system` |
| SY Info | 149 | `/events/sy-info` |
| Reference Type | 201 | `/reference-types` |
| Reference Code | 202 | `/reference-codes` |
| Profile | 301 | `/profiles` |
| Menu | 302 | `/menus` |
| User | 303 | `/users` |

---

## 1. `event` — Event Info (read-only)

| Use case | กติกา |
|---|---|
| `search` | 8 เงื่อนไขแบบ legacy (event id, parent id, external file record nr, A-party, ช่วงวันที่, class, type) + paging/sort ฝั่ง server — Web ทำ "Lot" 250 แถวบนผลลัพธ์ชุดนี้ |
| `detail` | คืนทุก field ที่ map ได้; `readOnly=true` เสมอ (ปุ่ม Save ปิดที่ UI) |
| `history` | คืน child events (`parent_normalised_event_id` = id ที่ขอ) เรียงตาม id — legacy query เดิมไม่อยู่ใน source ที่อนุมัติ (**BACKEND-CLR-03**) |
| `summary` | group by (event class, event type) + join label จาก `REFERENCE_CODE` type 60038 |
| `dashboard` | group by event type พร้อมนับ Queue/Process/Success/Error จาก `event_class_code` (-2/-1/0/1) |
| `dashboardBySystem` | group by `event_source` (mapping "System" มาจาก event source ไม่ใช่ prefix ของ type — **BACKEND-CLR-04**) |
| `syInfo` | event type 144 ล่าสุดของ A-party (ตาม `check_change_sim_ws.php`); ไม่พบ = 404 |
| `eventTypes` | label ของ `REFERENCE_CODE` type 60038 (GSM_NE_TYPE) สำหรับ dropdown |
| `requestAction` | ReOrder / Go Next Step / Recallback / SY Fix → เขียน audit outcome `PLACEHOLDER` แล้วตอบ **501** ไม่เปลี่ยน state ใด ๆ |

ข้อเท็จจริงที่ยืนยันจาก source: ชื่อ field ที่ UI เรียกว่า *Event Start Date*
map ไปที่ `charge_start_date` (มี comment ใน Flyway V2 และหลักฐานจาก
`legacy/php/cat_rtc_om/check_change_sim_ws.php`)

Field ที่ **ไม่มีแหล่งยืนยัน** จึงคืน `null` ไม่เดา: Reply Date, Reply Class Code,
Reply Message, Event Type label ของ history row

## 2. `basedata` — Reference Type / Reference Code

| Use case | กติกา |
|---|---|
| `reference-types: search/get/create/update/delete` | label ไม่ซ้ำ (unique index), `version` optimistic; delete เป็น hard delete แต่ **ปฏิเสธด้วย 409** ถ้ายังมี `reference_code` อ้าง type นั้น |
| `reference-codes: search/list-by-type/get/create/update` | key = (`reference_type_id`, `reference_code`), `reference_code` ถูก allocate จาก max+1 ภายใน type |
| `reference-codes: delete` | **soft delete**: `valid_ind_code = 0` + audit `SOFT_DELETE` (ไม่ลบแถว) |
| `childAttributeTypeId` | เก็บตาม legacy แต่ไม่ผูก FK (ความหมายยังไม่ยืนยัน — **BACKEND-CLR-06**) |

## 3. `security` — Profile / Menu / User

| Use case | กติกา |
|---|---|
| `profiles: search/get/create/update` | ชื่อ profile unique; คืน role rows (menu + permission text) ไปด้วย |
| `profiles: assign/revoke permissions` | หนึ่งแถวต่อ (profile, menu) เก็บ 4 ธง view/insert/update/delete; `permission` ที่ส่งมาเป็นข้อความ เช่น `VIEW,UPDATE` |
| `menus: search/all/get/create/update/delete` | tree ผ่าน `parent_menu_id` (FK ไปตัวเอง), `show_flag` = visible |
| `menus: delete` | ลบแถวจริง (permission ถูกลบตามด้วย FK `ON DELETE CASCADE`); service ตรวจก่อนและตอบ **409** ถ้ายังมีเมนูลูก |
| `users: search/get/create/update` | `login_name` unique, `operator_id` unique, `external_subject` unique (OIDC `sub`), status `ACTIVE`/`INACTIVE` |
| `users: changePassword` | เก็บ BCrypt hash, ตรวจ `password == confirmPassword` (ไม่ตรง = 400), **ไม่เก็บ/ไม่ log/ไม่ audit ค่ารหัสผ่าน** |

หมายเหตุ: ไม่มี legacy password hash ถูก import — `admin` seed ใช้ BCrypt ของ POC

## 4. `audit`

ทุก mutation ของ `basedata`/`security` และทุก placeholder action เขียน
`audit.audit_entry` **ใน transaction เดียวกับสิ่งที่ถูกบันทึก** (rollback = ไม่มี audit
ที่อ้างสำเร็จ) — รายละเอียดที่ [`06-audit-design.md`](06-audit-design.md)

## 5. Dependency rule ที่บังคับด้วย ArchUnit

- `domain` ต้องไม่ import `org.springframework` / `jakarta.persistence`
- `application` import ได้เฉพาะ `domain`, `application.*`
- `infrastructure` ต้อง implement port ใน `application.port`
- `api` ห้าม import `infrastructure.persistence.entity` / `repo` (ต้องผ่าน service)
