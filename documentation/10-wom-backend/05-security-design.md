# 10.5 — Security Design (implemented)

> เอกสารนี้อธิบาย **สิ่งที่ implement จริง** — ส่วน *เป้าหมาย* ของ deployment จริงอยู่ใน
> [`../08-modernization-blueprint/security/authentication-architecture.md`](../08-modernization-blueprint/security/authentication-architecture.md)

## 1. หลักการ

1. **Deny by default** — `ApiSecurityConfig` เปิดเฉพาะ `/actuator/health/**` และ
   `/actuator/info`; path อื่นทั้งหมดต้อง `authenticated()`
2. **Stateless API** — ไม่มี cookie/session ฝั่ง backend (`SessionCreationPolicy.STATELESS`),
   ปิด form login/http basic, `csrf.disable()` เพราะไม่มี cookie จึงไม่มี CSRF surface
   (session/CSRF เป็นหน้าที่ของ BFF)
3. **Authorization ที่ชั้น application** — `PermissionService.require(menuId, permission)`
   ตรวจว่า actor map กับ `app_user` ที่ `ACTIVE` และ profile ของผู้นั้นมีสิทธิ์บนเมนู
   ที่ระบุ (VIEW/INSERT/UPDATE/DELETE) — ไม่ได้พึ่งการซ่อนเมนูที่ UI
4. **Browser ไม่ถือ credential ของ backend** — BFF เติม header ฝั่ง server เท่านั้น
5. **ไม่มี secret ใน repo** — ค่า default เป็นของ POC local, `.env*.local` gitignored

## 2. Authentication: สองเส้นทาง

| เส้นทาง | เงื่อนไข | ผล |
|---|---|---|
| OIDC bearer JWT | ตั้ง `WOM_OIDC_ISSUER_URI` (เช่นผ่าน `spring.security.oauth2.resourceserver.jwt.issuer-uri`) | เปิด `oauth2ResourceServer().jwt()`; token ไม่ผ่าน = 401 |
| Dev API key | Spring profile `local` + `app.security.dev-api-key` ไม่ว่าง | `DevApiKeyFilter` เทียบ `X-WOM-Dev-Key` แบบ exact match แล้วตั้ง `Authentication(actor, ROLE_USER)` |

**ถ้าไม่ตั้ง issuer และไม่ใช่ profile `local`** → ไม่มี authentication ใดถูกยอมรับ
ทุก request ตอบ 401 (ทดสอบแล้วใน `OidcResourceServerTest`)

ข้อจำกัดที่ต้องพูดให้ชัด:

- dev key เป็น **shared secret ตัวเดียว** ไม่ผูกกับผู้ใช้จริง, ไม่มี expiry/rotation,
  และสวมบทบาทเป็น `WOM_DEV_ACTOR` (default `admin`) — ใช้ได้เฉพาะเครื่องพัฒนา
- `DevApiKeyFilter` ถูก register เฉพาะเมื่อ bean มีอยู่ (`@Profile("local")`) และถูก
  ใส่ก่อน `AnonymousAuthenticationFilter`
- ยังไม่มีการทดสอบ sign-in flow กับ IdP จริง — OIDC path ผ่านแค่ unit/integration test
  ที่จำลอง issuer

## 3. Authorization model

- actor (login) → `security.app_user` (ต้อง `ACTIVE`) → `profile_id` →
  `profile_menu_permission` (4 ธงต่อเมนู)
- menu id ที่ผูกกับ use case อยู่ใน `MenuIds` (ดู [`02-module-specification.md`](02-module-specification.md))
- ไม่มีสิทธิ์ = 403 `ACCESS_DENIED` (ไม่เปิดเผยว่าข้อมูลมีอยู่หรือไม่)
- seed `admin` อยู่ profile 5 (Super User) จึงผ่านทุกการตรวจ — ใช้ demo ได้ทันที

## 4. Input/output safety

| ด้าน | มาตรการ |
|---|---|
| SQL | ใช้ JPA/JPQL และ parameter binding ทั้งหมด ไม่มี string concatenation จาก input |
| Validation | Bean Validation ที่ request record (`@NotBlank`, `@Size`, `@Min`) + ตรวจ business rule ใน service (`ValidationException`) |
| Error | `ApiError` มี `code/message/status/correlationId` — ไม่ส่ง stack trace; exception ที่ไม่คาดคิดตอบข้อความกลาง ๆ + log ฝั่ง server |
| Correlation | `CorrelationIdFilter` สร้าง/รับ `correlationId` ใส่ MDC และ response header ใช้ตาม audit |
| Password | BCrypt (`BCryptPasswordHasher`), ขั้นต่ำ 8 ตัว, ตรวจ confirm, ไม่บันทึก/ไม่ audit ค่า |
| Log | ไม่ log body ที่มีรหัสผ่าน; ไม่ log secret/token |

## 5. Secrets & configuration

| ค่า | ที่เก็บ | หมายเหตุ |
|---|---|---|
| `WOM_DB_PASSWORD` | compose env / env เครื่อง dev | ค่า POC `wom_poc_password` (ไม่ใช่ production) |
| `WOM_DEV_API_KEY` | compose env (default `wom-local-dev-key`) | ใช้ร่วมกับ BFF `WOM_API_KEY` |
| OIDC issuer/audience | env | ว่างใน POC |

ห้าม commit `.env.local`, `.env.*.local`, log, `target/` (`.gitignore` ครอบไว้แล้ว)

## 6. ช่องว่างที่รู้ตัว (ต้องปิดก่อนใช้งานจริง)

1. dev API key ต้องถูกถอดออกเมื่อมี IdP (ไม่ใช่ feature flag สำหรับ production)
2. ยังไม่มี rate limiting / audit ของ request ที่ถูกปฏิเสธที่ชั้น security
3. ยังไม่มี row-level scope (ผู้ใช้เห็นทุกแถวของเมนูที่ได้รับสิทธิ์)
4. ยังไม่มี CSRF/session concern เพราะ API ไม่มี cookie — เมื่อ BFF เก็บ session
   ต้องทำ CSRF protection ที่ BFF (ตาม ADR-007)
5. ไม่มีการสแกน dependency/container ใน CI ของ repo นี้ (ยังไม่มี pipeline)
