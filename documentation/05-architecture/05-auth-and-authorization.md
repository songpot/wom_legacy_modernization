# 05.5 — Authentication & Authorization

## 1. As-is (CONFIRMED)

| ด้าน | สภาพจริง | Finding |
|---|---|---|
| Login | `login.php` username/password, MD5 ไม่มี salt | SEC-003 |
| Session | PHP `$_SESSION` (OPERATOR_ID, USER_LOGIN, USER_NAME, PROFILE_ID, PROFILE_NAME) | SEC-014 |
| Session timeout | Java: 10 นาที (`web.xml`); PHP: ไม่ระบุ | SEC-014 |
| Enforcement | **ไม่มี** — endpoints ส่วนใหญ่ไม่ตรวจ `$_SESSION`; การเห็นเมนู = สิทธิ์ | SEC-002 |
| Password storage | `ATLANTA_OPERATOR.PASS_WORD VARCHAR2(40)` | SEC-003 |
| SOAP inbound | Axis `SimpleAuthenticationHandler` ประกาศแต่ไม่ผูก; `allowedMethods=*` | SEC-015 |
| Admin | Axis `adminPassword` default + `users.lst` plaintext | SEC-008 |
| Multi-tenancy/scope | ไม่มี | — |
| Audit | ไม่มี (มีแค่ `GENERAL_2` = last sign-in) | TD-11 |

### Data model ปัจจุบัน

```
ATLANTA_OPERATOR ──(ATLANTA_PROFILE_ID)──▶ ATLANTA_PROFILE
        │                                        │
        │(ATLANTA_GROUP_ID)                      │
        ▼                                        ▼
   ATLANTA_GROUP (ไม่มีใน dump)            PROFILE_MENU ──▶ MENU (tree)
```

## 2. To-be (PROPOSED — ADR-007 revised)

> ⚠️ **ขอบเขต:** §2–§4 เป็นของ **Web UI เท่านั้น**
> **External REST/SOAP API** ต้องคง authentication/authorization เดิม (ที่ตรวจพบ: ไม่มีในระดับ app) — ห้ามบังคับ OIDC (ADR-015, `08/api/`)

### 2.0 สอง boundary

| Boundary | Auth | ใคร |
|---|---|---|
| Web UI | OIDC + BFF session | operator/admin |
| External API | คงเดิมทุก API (CLR-034 สำหรับกลไกจริง) | หน่วยงานภายนอก/ระบบอื่น |

| ด้าน | ออกแบบ |
|---|---|
| Protocol | OIDC (authorization code + PKCE) ผ่าน Next.js BFF |
| Token | access token ≤15 นาที; refresh ฝั่ง BFF; **ไม่เก็บใน browser storage** |
| Session | HttpOnly/Secure/SameSite=Lax, rotate on login |
| Password | **ไม่เก็บในระบบใหม่** (delegated to IdP) |
| Authorization | RBAC ที่ API, deny-by-default, permission `<module>:<resource>:<action>` |
| Mapping | `IAM_OPERATOR_MAP(SUB, OPERATOR_ID)` จาก OIDC `sub` |
| M2M | client credentials + mTLS (inbound SOAP แทน `allowedMethods=*`) |
| MFA | ผ่าน IdP |
| Audit | security events (L4) + business audit (L1) |

### Role model (ข้อเสนอ)

| Role | สิทธิ์ |
|---|---|
| `VIEWER` | read ทุก module ที่อนุญาต |
| `OPERATOR` | + `credit:limit:update`, `payment:write` |
| `SUPERVISOR` | + approve/override (ถ้าธุรกิจต้องการ) |
| `INTEGRATION_ADMIN` | `integration:config:*` (per env) |
| `ADMIN` | `iam:*` |
| `SUPERUSER` | **รอ CLR-013** — ห้ามกำหนดเอง |

### Enforcement layers

```
Next.js UI  → ซ่อน/disable (UX)
   ▼
Spring API  → @PreAuthorize + policy (บังคับจริง)
   ▼
Application → scope: เฉพาะข้อมูลที่ผู้ใช้มีสิทธิ์
   ▼
Database    → DB user แยก (least privilege) + row scope
```

## 3. Migration plan (auth)

| ขั้น | รายละเอียด |
|---|---|
| A-1 | สร้าง IdP client + roles (ตาม CLR-021) |
| A-2 | สร้าง `IAM_OPERATOR_MAP` (C1) + นำเข้า mapping ด้วยมือ + ตรวจ |
| A-3 | Pilot group ใช้ระบบใหม่ (flag) |
| A-4 | Force password set ผ่าน IdP ตอน cutover (ไม่ migrate MD5) |
| A-5 | ปิด legacy login path + audit |

## 4. Test matrix

| Test | ผลที่ต้องได้ |
|---|---|
| ไม่มี token ทุก endpoint | 401 |
| token หมดอายุ/ผิด signature/audience/issuer | 401 |
| role ไม่พอ | 403 (ไม่ leak) |
| เข้าถึงข้อมูลข้าม scope | 403 |
| session fixation | rotate สำเร็จ |
| logout | session ใช้ไม่ได้ |
| M2M cert ผิด | 403 |

> รายละเอียดเต็ม: [`../08-modernization-blueprint/security/authentication-architecture.md`](../08-modernization-blueprint/security/authentication-architecture.md)

## 5. สถานะ implementation (POC)

| ข้อเสนอใน §2 | สถานะจริง |
|---|---|
| OIDC resource server | มี code path แล้ว (`ApiSecurityConfig`) แต่ยังไม่มี IdP ให้ทดสอบ; ถ้าไม่ตั้ง issuer จะไม่มี decoder และทุก request = 401 |
| BFF ถือ token | ยังไม่ทำ session/OIDC ที่ BFF — `/login` ของ Web ยังเป็น mock |
| dev authentication | **มีจริง**: profile `local` + header `X-WOM-Dev-Key` → actor `WOM_DEV_ACTOR` (default `admin`) |
| RBAC deny-by-default | มีจริงต่อ **menu id** (`security.profile_menu_permission`: VIEW/INSERT/UPDATE/DELETE) |
| mapping `sub` → operator | มีคอลัมน์ `app_user.external_subject` แต่ยังไม่มี flow ผูกบัญชี |
| row-level scope / MFA / M2M | ยังไม่มี |

> dev API key เป็น shared secret ตัวเดียวของเครื่องพัฒนา **ห้ามใช้ใน deployment จริง**
> รายละเอียด: [`../10-wom-backend/05-security-design.md`](../10-wom-backend/05-security-design.md)
