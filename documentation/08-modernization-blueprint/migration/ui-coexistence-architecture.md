# Legacy UI ↔ New UI Coexistence Architecture

| | |
|---|---|
| **Status** | `PROPOSED_ARCHITECTURE` — ต้องอนุมัติ (ดู ADR-016) |
| **Scope** | ช่วงที่ Legacy UI และ New UI ทำงานคู่กัน จน migrate ครบทุก module (decision A2) |
| **Constraints** | ห้ามแก้ legacy source · external API contract ไม่เปลี่ยน · OIDC+BFF เฉพาะ Web UI (ADR-007) |
| **วันที่** | 2026-12-02 |

---

## 1. หลักฐานจาก legacy ที่กำหนดข้อจำกัด (สำคัญก่อนออกแบบ)

| ข้อเท็จจริง | หลักฐาน | ผลต่อการออกแบบ |
|---|---|---|
| Legacy UI เป็น **PHP หลายหน้า + iframe** | `main.php`: `<a href='$childURL[$i]' target='mFrame'>` | ไม่ใช่ SPA → deep link คือ URL ของแต่ละ `.php` |
| Menu ถูกสร้างจาก DB ตามสิทธิ์ผู้ใช้ | `main.php`: `foreach($_SESSION["PERMISSION"] …)` ; `login.php`: `set_session_permission($operator_id)` | menu ของ legacy ≠ menu ของ new UI → ต้องมี mapping |
| Session = **PHP session ฝั่ง server** | `login.php`: `session_start()`, `$_SESSION['OPERATOR_ID'…]` | ❌ **แชร์กับ OIDC token ของ Next.js ไม่ได้** |
| Password = **MD5 ไม่มี salt** | `login.php`: `$password = MD5($password)` + query เทียบ `PASS_WORD` | ยืนยันว่า legacy auth ต้องถูกแทน ไม่ใช่ต่อยอด |
| Session timeout สั้น | `WEB-INF/web.xml`: Java `<session-timeout>10</session-timeout>` (นาที) — PHP ไม่พบการตั้งค่าที่ชัดเจน | UX ต่างกันระหว่างสองระบบ → ต้องแจ้งผู้ใช้ |
| ไม่มี authorization ระดับหน้าใน PHP UI | decoded `credit.php`/`customer.php`: ไม่พบการตรวจสิทธิ์ก่อน DML (พึ่ง menu visibility) | **Security gap**: การซ่อนเมนูไม่ใช่ authorization |
| Java ไม่มี UI (เฉพาะ SOAP) | `web.xml` มีเฉพาะ `AxisServlet`/`AdminServlet`/`SOAPMonitor` | "Legacy UI" = PHP เท่านั้น |

> 🔎 **ข้อสรุปที่สำคัญ:** "legacy UI" และ "new UI" ใช้ **identity mechanism ที่เข้ากันไม่ได้** (PHP session vs OIDC) และ **ห้ามแก้ legacy** ดังนั้นการ coexist ต้องยอมรับ "สองหน้าต่าง authentication" — ดู §4

---

## 2. Routing Architecture

### 2.1 หลักการ

| # | หลักการ |
|---|---|
| R-1 | **URL เดิมต้องตอบได้เสมอ** จนกว่าจะมี formal decommission ของ module นั้น |
| R-2 | New UI อยู่บน path ที่ไม่ชนกับ legacy (`/app/*`) — ห้ามใช้ path เดิมกับ contract ใหม่ |
| R-3 | Routing ตัดสินที่ **Ingress ตาม path** ไม่ใช่ตามผู้ใช้ |
| R-4 | การเปลี่ยน routing ของ module ต้องเป็น **config ที่ review ได้** ไม่ใช่ code deploy |
| R-5 | Legacy และ New **ห้ามประมวลผล business operation เดียวกันพร้อมกัน** (ADR-009, `integration/legacy-coexistence.md` I-3) |

### 2.2 Path Map

| Path | Owner ปัจจุบัน | Owner เป้าหมาย | หมายเหตุ |
|---|---|---|---|
| `/cat_rtc_om/*.php` | Legacy PHP | Legacy → ค่อย ๆ ปิดเป็นรายไฟล์ | **ห้ามเปลี่ยน path** |
| `/cat_wom/services/*` | Legacy Java (Axis) | Compatibility layer | contract frozen (ADR-015) |
| `/cat_wom/*.jws` | Legacy Axis JWS | ❌ Retire (ต้องยืนยัน consumer) | 4 endpoints |
| `/app/*` | — | **New UI (Next.js)** | ใหม่, ไม่ชน |
| `/app/api/*` | — | **New API + BFF** | OIDC session (cookie) |
| `/api/v1/*` | — | New API (public contract ใหม่) | ไม่ใช้กับ legacy consumer |
| `/compat/*` (ภายใน) | — | Compatibility layer | ไม่ใช่ path ที่ consumer เห็น |

```mermaid
flowchart TB
  U[Browser ผู้ใช้] --> ING[Ingress / NGINX]
  ING -->|/app/*| NEXT[Next.js + BFF<br/>OIDC session]
  ING -->|/app/api/*| API[New API]
  ING -->|/cat_rtc_om/*.php| PHP[Legacy PHP UI<br/>PHP session]
  EXT[External Consumer] -->|path เดิม| ING
  ING -->|/cat_wom/services/*| COMPAT[Compatibility Layer<br/>no OIDC]
  COMPAT --> API
  NEXT --> API
  API --> DOM[Domain / Application]
  PHP --> ORA[(Oracle legacy)]
  DOM --> ORA
```

> ⚠️ ในช่วง coexist **ทั้ง PHP และ new API เขียน Oracle เดียวกัน** → ต้องมี write ownership ต่อตาราง (ADR-009) — ห้ามเปิด write ของ new module บนตารางที่ legacy ยังเป็นเจ้าของ

---

## 3. Module-by-Module Migration (UI)

### 3.1 สถานะต่อ module

| Module | Legacy UI | New UI | สถานะ | เกณฑ์เปลี่ยนสถานะ |
|---|---|---|---|---|
| Credit | `credit*.php` | `/app/credit/*` | `NOT_STARTED` | POC ผ่าน + owner ปิด (CLR-032) + parity test |
| Customer | `customer*.php` | `/app/customers/*` | `NOT_STARTED` | owner ของ `CUSTOMER` ชัด |
| Payment | `payment*.php`, `hotbill*.php` | `/app/payments/*` | `NOT_STARTED` | semantics ของ `payment_status_code` ได้รับการยืนยัน |
| Event | `normalised_event*.php` | `/app/events/*` | `NOT_STARTED` | read model + index พร้อม |
| Attachment | `map_*.php`, `attach*` | `/app/attachments/*` | `NOT_STARTED` | integrity job พร้อม |
| IAM / menu | `login.php`, `user*.php`, `profile*.php` | `/app/admin/*` | `NOT_STARTED` | role model อนุมัติ (CLR-013) |
| Reference data | `bf_reference_*.php` | `/app/reference/*` | `NOT_STARTED` | master data owner ยืนยัน |
| Product | `product*.php` | `/app/products/*` | `NOT_STARTED` | |

**สถานะที่อนุญาต:** `NOT_STARTED` → `IN_PROGRESS` → `SHADOW` → `CANARY` → `MIGRATED` → `LEGACY_RETIRED`

### 3.2 Flow การย้าย module หนึ่งตัว

```
1. Inventory  (module matrix + writer inventory)
2. Parity spec (behavior ที่ผู้ใช้สังเกตได้ + screenshot/flow)
3. Build new UI  (feature flag ปิดอยู่)
4. Shadow      (อ่านเท่านั้น — เทียบผลกับ legacy)
5. Canary      (ผู้ใช้กลุ่มเล็ก, write เปิดเฉพาะ test account)
6. Cutover     (write ownership ย้าย + legacy menu item ถูกซ่อน/redirect)
7. Soak        (N สัปดาห์ — ต้องมีเลขจาก Ops, CLR-043)
8. Retire      (ปิด legacy page + route 410/redirect)
```

> ทุกขั้นต้องมี **rollback = เปิด legacy menu item กลับ** (ทำได้เพราะ legacy ยังอยู่ครบ)

---

## 4. Session & Authentication Boundary (ข้อจำกัดที่ต้องยอมรับ)

### 4.1 ข้อเท็จจริง

| ประเด็น | Legacy | New |
|---|---|---|
| Identity | PHP session + `ATLANTA_OPERATOR` (MD5) | OIDC + BFF (ADR-007) |
| Token | PHP session id cookie | httpOnly session cookie ของ BFF |
| Authorization | menu visibility จาก `PROFILE_MENU` (ไม่บังคับที่ endpoint) | RBAC ที่ API (`credit:read` ฯลฯ) |
| Logout | `logout.php` | BFF logout + RP-initiated logout |

### 4.2 ตัวเลือกที่พิจารณา

| Option | วิธี | ผล | ข้อสรุป |
|---|---|---|---|
| **A. Two independent sessions** | legacy session สำหรับ `.php`, OIDC สำหรับ `/app` | ไม่ต้องแก้ legacy; ผู้ใช้ login 2 ครั้งเมื่อข้ามระบบ | ✅ **แนะนำ** (สอดคล้องข้อห้ามแก้ legacy) |
| B. Shared session ผ่าน DB/cookie bridge | เขียน session adapter | **ต้องแก้ legacy** → ผิดข้อห้าม | ❌ |
| C. บังคับ OIDC ทั้งระบบ | ใส่ reverse-proxy auth หน้า `.php` | เปลี่ยน authentication ของ legacy UI = เปลี่ยน UX + อาจตัดผู้ใช้ออก | ❌ ไม่ทำใน Phase นี้ |
| D. SSO ด้วย header injection จาก Ingress | Ingress ตรวจ OIDC แล้วส่ง header ให้ PHP | PHP ไม่ได้อ่าน header นั้นอยู่แล้ว → ต้องแก้ legacy | ❌ |

**Decision: Option A** — สอง session แยกกัน โดยมี **launcher + explicit hand-off**

### 4.3 ประสบการณ์ผู้ใช้เมื่อข้ามระบบ

| สถานการณ์ | พฤติกรรม |
|---|---|
| ผู้ใช้อยู่ใน legacy แล้วคลิกเมนูที่ย้ายแล้ว | ระบบแสดงหน้า "module นี้ย้ายไประบบใหม่" + ปุ่มไป `/app/...` + ต้อง login OIDC ครั้งแรก |
| ผู้ใช้อยู่ใน new UI แล้วต้องใช้ module ที่ยังไม่ย้าย | ลิงก์ไป legacy page เดิม (เปิดแท็บใหม่) + ต้อง login legacy |
| Session หมดอายุฝั่งหนึ่ง | แจ้งชัดว่า "เซสชันของระบบเดิม/ใหม่หมดอายุ" — ห้าม silently redirect ไปหน้าอื่น |
| Single Logout | ❌ ทำแบบสมบูรณ์ไม่ได้โดยไม่แก้ legacy — ต้องแจ้งใน UI และมี TTL สั้น |

> ❗ **ห้ามสัญญาว่า "login ครั้งเดียวใช้ได้ทั้งระบบ"** จนกว่าจะมี stateless session strategy ที่อนุมัติ

---

## 5. Role & Permission Mapping

| Legacy artifact | หลักฐาน | New model (เสนอ) | สถานะ |
|---|---|---|---|
| `ATLANTA_PROFILE` | `login.php` join `ATLANTA_OPERATOR`/`ATLANTA_PROFILE` | OIDC group/role | ต้องได้รายชื่อ profile จริง (CLR-013) |
| `PROFILE_MENU` → `MENU` | `main.php` loop `$_SESSION["PERMISSION"]` | permission set ต่อ route | ต้อง export ตารางจริง (sanitized) |
| `SUPERUSER_IND_CODE` | ไม่พบ logic ใน source | role `SUPER_ADMIN`? | **CLR-013 OPEN — ห้ามเดา** |
| Menu URL | `$value[URL]` = path ของ `.php` | route registry | ต้อง map ทีละรายการ |

**กติกา:** การ map role ต้องมาจาก **export ของ `PROFILE`/`MENU`/`PROFILE_MENU` จริง** ไม่ใช่การเดาจากชื่อ profile — และต้องมี business sign-off

---

## 6. Shared Database Access

| ประเด็น | กติกา |
|---|---|
| ทั้งสอง UI เห็น DB เดียวกัน | ใช่ (Oracle `CAT_RTC_OM`) — แต่ **สิทธิ์เขียนแยกตาม ownership** |
| Legacy ยังเป็น writer | ตราบใดที่ module ยังไม่ cutover |
| New module อ่านตาราง legacy | อนุญาต (read-only) — ต้องผ่าน repository adapter + ไม่ใช้ native SQL นอก infrastructure |
| New module เขียนตาราง legacy | ❌ ห้าม จนกว่าจะ transfer ownership ตาม `database/table-to-module-ownership-matrix.md` §4 |
| Connection | **ห้ามใช้ DB credential เดียวกัน** ระหว่าง legacy และ new (least privilege, audit แยก) |
| Column-level | ถ้าจำเป็นต้องแยกสิทธิ์ระดับคอลัมน์ → DBA ต้องอนุมัติ (Option D ใน ADR-009) |

---

## 7. Cross-Module Navigation

| ต้นทาง → ปลายทาง | วิธี |
|---|---|
| New → New | Next.js routing ภายใน |
| New → Legacy | ลิงก์ตรงไป `.php` เดิม (target=_blank) + เตือน context จะหาย |
| Legacy → New | เพิ่ม **launcher page** (hosted โดย new system) ที่รับ `?module=credit` แล้ว redirect ไป `/app/credit` — legacy menu ยังชี้ `.php` เดิมไม่ได้ เว้นแต่จะมี redirect rule ที่ Ingress |
| Deep link จากอีเมล/บุ๊กมาร์ก | URL เดิมต้องยังทำงาน (R-1) — ถ้า module ย้ายแล้ว ให้ Ingress redirect 301 ไป `/app/...` **หลัง** module นั้น `MIGRATED` |

> ⚠️ Redirect 301 จาก `.php` → `/app` เป็น **breaking UX** ถ้าผู้ใช้ยังไม่ login OIDC → ต้องมีหน้า intermediate ไม่ใช่ redirect ตรง

---

## 8. Backward Compatibility ของ UI

| ด้าน | ข้อกำหนด |
|---|---|
| URL | คงเดิมจนถึง decommission |
| Bookmark | ต้องใช้ได้ (หรือ redirect ที่อธิบายได้) |
| Form field name | ไม่เกี่ยวกับ contract ภายนอก — แต่ถ้ามี integration ที่ post เข้า `.php` ตรง ๆ ถือเป็น contract (CLR-036) |
| iframe embedding | legacy ใช้ `target='mFrame'` — new UI ไม่ต้องรองรับ iframe ของ legacy |
| Browser | legacy ใช้ jQuery/bootstrap เก่า — new UI ไม่ต้องรองรับ browser เก่ากว่าที่องค์กรกำหนด (CLR-049) |
| Thai encoding | legacy ใช้ Thai/TIS-620 บางจุด → new UI ต้อง UTF-8 และตรวจการแสดงผลชื่อไทย |

---

## 9. Rollback Strategy

| ระดับ | กลไก | เวลาที่คาด |
|---|---|---|
| UI module | ซ่อน/แสดง legacy menu item + ปิด route `/app/<module>` (feature flag) | ทันที (config) |
| Route | Ingress config ย้อนกลับ (legacy path กลับมาเป็น owner) | นาที |
| Data | **ไม่ rollback ข้อมูล** — ใช้ compensating action + reconciliation | ตาม `migration/cutover-and-reconciliation.md` |
| Deployment | rollback image (Harbor immutable tag) | นาที |
| Identity | ไม่มี rollback ที่ต้องทำ (สอง session แยก) | — |

**เงื่อนไข rollback ที่ต้องทดสอบก่อน canary:**
1. ปิด `/app/credit` → legacy `credit.php` ยังทำงานครบ
2. ข้อมูลที่ new เขียนไปแล้ว → legacy อ่านเห็น (หรือมีคำอธิบาย)
3. ผู้ใช้ที่ login OIDC อยู่ → ถูกพาไป legacy อย่างมีข้อความอธิบาย

---

## 10. User Training & Support

| กลุ่ม | สิ่งที่ต้องเตรียม |
|---|---|
| Operator | คู่มือ "สองระบบ" + ความต่างของ login + วิธีกลับไป legacy |
| Helpdesk | script แยกปัญหา: session หมดอายุ / สิทธิ์ไม่พอ / module ยังไม่ย้าย |
| Business Owner | dashboard ว่า module ไหนอยู่ระบบไหน |
| ผู้อนุมัติ | change record ต่อการย้าย module |

> ❗ ไม่มีข้อมูลทีม support จริง → **CLR-050**

---

## 11. Legacy UI Retirement Criteria (ต่อ module)

| # | เกณฑ์ | หลักฐาน |
|---|---|---|
| 1 | Module สถานะ `MIGRATED` + soak ครบตามที่ Ops กำหนด | change record |
| 2 | ไม่มี traffic เข้า `.php` ของ module นั้น (ยกเว้น bot) เป็นเวลา N วัน | access log |
| 3 | ไม่มี consumer ภายนอกที่ post เข้า `.php` | CLR-036 ปิด |
| 4 | ข้อมูลครบและ reconcile = 0 diff | reconciliation report |
| 5 | Users ถูกย้าย (ไม่มี login ที่ใช้เฉพาะ module นั้น) | usage log |
| 6 | Rollback plan ถูกยกเลิกอย่างเป็นทางการ + อนุมัติ | approval record |
| 7 | หน้า legacy ถูกแทนด้วยหน้า "ย้ายแล้ว" + ลิงก์ไป new UI | UI review |

> การ retire ทั้งชุด (ปิด PHP ทั้งระบบ) = **Phase หลัง** ไม่ใช่ Phase นี้

---

## 12. คำตอบตรงต่อคำถามที่โจทย์กำหนด

| คำถาม | คำตอบ |
|---|---|
| ผู้ใช้เข้า URL เดิมจะถูกส่งไปที่ใด? | ยังไปที่ legacy `.php` เดิม จนกว่า module นั้นจะเป็น `MIGRATED` — หลังจากนั้น Ingress ตอบหน้า intermediate ที่พาไป `/app/...` (ไม่ใช่ redirect เงียบ) |
| รู้ได้อย่างไรว่า module ไหนย้ายแล้ว? | **Module Routing Registry** (ไฟล์ config ที่ version control) ระบุ `module → owner(legacy\|new) → effective date` + แสดงใน UI Help |
| Module ที่ยังไม่ย้ายใช้ Legacy UI อย่างไร? | ใช้เหมือนเดิมทุกประการ (ไม่มีการเปลี่ยนแปลงพฤติกรรม) — นี่คือเหตุผลที่ห้ามแก้ legacy source |
| New UI เรียก Legacy functionality ได้อย่างไร? | ผ่าน **legacy HTTP/SOAP API เดิม** (ห้ามเรียกผ่าน DB) หรือผ่าน compatibility layer ถ้าเป็น endpoint ที่จะย้าย |
| Session ของ Legacy และ New UI ทำงานร่วมกันอย่างไร? | **ไม่ร่วมกัน** — สอง session แยก (Option A) พร้อม hand-off ที่อธิบายได้ |
| เมื่อ module ใหม่มีปัญหาจะกลับไป Legacy ได้อย่างไร? | ปิด feature flag + คืน routing → legacy ยังทำงานครบ; ข้อมูลใช้ compensating + reconciliation |
| ป้องกันการเขียนข้อมูลเดียวกันโดยไม่ตั้งใจได้อย่างไร? | write ownership ต่อตาราง + DB privilege จริง + feature flag default = legacy + reconciliation job |

---

## 13. Open Items ที่บล็อกการออกแบบนี้

| ID | เรื่อง | บล็อกอะไร |
|---|---|---|
| CLR-016 | ลำดับ module ที่จะย้าย | ลำดับ canary และ registry |
| CLR-036 | consumer จริงของ `.php` endpoint | การ retire และ redirect |
| CLR-043 | operational model (soak duration, maintenance) | เกณฑ์ retire ข้อ 1 |
| CLR-049 | browser baseline ขององค์กร | frontend support matrix |
| CLR-050 | support model/ทีม helpdesk | training plan |
| CLR-013 | role/permission ของ legacy profile | role mapping |

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | กำหนดวิธีให้ legacy UI และ new UI ทำงานร่วมกันได้จน migrate ครบ |
| **Scope** | routing, auth/session, ownership ของข้อมูล, rollback, retirement criteria |
| **Evidence / Source** | `login.php` (MD5 + `$_SESSION`), `main.php`, menu structure, ADR-007 |
| **Decision / Recommendation** | สอง session แยก (PHP session + OIDC/BFF) — ไม่แชร์ session; route ด้วย prefix |
| **Open Questions** | CLR-013 (ผู้ใช้), CLR-060 (POST เข้า .php) |
| **Risks** | ผู้ใช้สับสน/deep link ผิดระบบ; dual write ถ้า ownership ไม่ชัด |
| **Acceptance Criteria** | ทุกหน้าจอมีเจ้าของ; ไม่มี dual write; rollback ทำได้ต่อ module |
| **Related Documents** | ADR-016, ADR-009, `legacy-module-migration-matrix.md`, `../security/authentication-architecture.md` |
