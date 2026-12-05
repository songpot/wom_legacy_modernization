# 10.1 — WOM Backend Architecture (implemented)

## 1. ภาพรวม

Spring Boot **modular monolith** แยกเป็น Maven modules ตาม ADR-001/ADR-002
โดยบังคับทิศทาง dependency ด้วย ArchUnit (มี test จริง)

```
wom-domain          ← entity/value object/port-agnostic rule (ไม่พึ่ง Spring)
   ▲
wom-application     ← use case service + port (interface) + exception
   ▲
wom-infrastructure  ← JPA adapter, Flyway migration, BCrypt hasher
   ▲
wom-api             ← REST controller, security filter, error handler (Spring Boot app)
wom-worker          ← worker entry point (ยังเป็น placeholder)
```

| Module | Artifact | บทบาท |
|---|---|---|
| `wom-domain` | `com.cat.wom: wom-domain` | `NormalisedEvent`, `ReferenceType/Code`, `AppUser/Profile/Menu/Permission`, `AuditEntry`, paging |
| `wom-application` | `wom-application` | `EventQueryService`, `EventActionService`, `ReferenceTypeService`, `ReferenceCodeService`, `ProfileService`, `MenuService`, `UserService`, `AuditService`, `PermissionService` |
| `wom-infrastructure` | `wom-infrastructure` | `*Entity`, `*JpaRepository`, `*Adapter`, `BCryptPasswordHasher`, Flyway `db/migration/poc/V1…V5` |
| `wom-api` | `wom-api` (runnable jar) | controller `/api/ui/v1/**`, `ApiSecurityConfig`, `DevApiKeyFilter`, `CorrelationIdFilter`, `GlobalExceptionHandler` |
| `wom-worker` | `wom-worker` | `WomWorkerApplication` + `PlaceholderJob` (ยังไม่มี job จริง) |

Module boundary ที่บังคับ (ArchitectureTest): `domain` ห้ามอ้าง Spring/JPA,
`application` อ้างได้เฉพาะ `domain` + port, `infrastructure` implement port,
`api` เรียกผ่าน service เท่านั้น (ไม่แตะ repository/entity ตรง ๆ)

## 2. Runtime topology (POC)

```mermaid
flowchart LR
    B[Browser] -->|HTTPS same-origin| W["Next.js web (apps/web)<br/>/api/wom/[...path] BFF"]
    W -->|"X-WOM-Dev-Key + /api/ui/v1/*"| A["WOM API (apps/backend/wom-api)<br/>stateless, profile=local"]
    A -->|JPA| P[(PostgreSQL 17<br/>wom_poc)]
    A -.->|"OIDC bearer (ยังไม่เปิดใช้)"| I[IdP]
```

- **browser → web เท่านั้น** (same-origin) — base URL และ API key อยู่ฝั่ง server
- **web → api** ผ่าน network `legacy_modernization_poc` (compose service name `api`)
- **api → db** JDBC `jdbc:postgresql://db:5432/wom_poc`
- ไม่มีการเชื่อมต่อไปยัง legacy Oracle, CBS, HLR หรือระบบภายนอกใด ๆ

## 3. Docker Compose (`legacy_modernization`)

| service | image / build context | container name | host port | หมายเหตุ |
|---|---|---|---|---|
| `db` | build `apps/db/Dockerfile` (`FROM postgres:17.12-alpine`) → **`legacy_modernization-db`** | `legacy_modernization_db` | `127.0.0.1:25432` | named volume `pgdata` → `legacy_modernization_pgdata` (ข้อมูล import อยู่ที่นี่) |
| `api` | build `apps/backend/Dockerfile` → **`legacy_modernization-api`** | `legacy_modernization_api` | `127.0.0.1:18082` | `SPRING_PROFILES_ACTIVE=local`, healthcheck `/actuator/health` |
| `web` | build `apps/web/Dockerfile` → **`legacy_modernization-web`** | `legacy_modernization_web` | `127.0.0.1:13000` | `WOM_API_BASE_URL=http://api:8080` |

- Dockerfile เป็น multi-stage: maven 3.9 + temurin 25 → `eclipse-temurin:25-jre-alpine`
  (user `wom`, non-root); Next.js: node 22 alpine (`npm ci` → `next build` →
  `next start -p 3000 -H 0.0.0.0`, user `web`, non-root); db ใช้ user `postgres` ของ image ต้นทาง
- m2 cache ใช้ BuildKit cache mount (`--mount=type=cache,target=/root/.m2`)
- **network และ volume เป็นของ compose** (`legacy_modernization_app`, `pgdata`) —
  เครื่องใหม่ไม่ต้อง `docker network create` / `docker volume create` ก่อน
  (ตรวจแล้ว: volume ชื่อ `legacy_modernization_pgdata` ถูก adopt ต่อ ข้อมูล import
  จึงไม่หาย)
- ค่า credential/port/คีย์มาจาก `.env` (git-ignored) — ดู [`.env.example`](../../.env.example);
  compose ใช้ `${VAR:?}` จึง **ไม่ start** ถ้าค่า required ว่าง
- `docker compose down -v` จะลบ volume POC (ข้อมูล import หาย) — ห้ามใช้พร่ำเพรื่อ

## 4. Configuration

| Key | Default (profile `local`) | Default (profile อื่น) | ใช้ที่ |
|---|---|---|---|
| `WOM_DB_URL` | `jdbc:postgresql://127.0.0.1:25432/wom_poc` | **ไม่มี — fail fast** | datasource (compose: `jdbc:postgresql://db:5432/<WOM_DB_NAME>`) |
| `WOM_DB_USER` / `WOM_DB_PASSWORD` | `wom` / `wom_poc_password` | **ไม่มี — fail fast** | datasource |
| `WOM_API_PORT` | `8080` | `8080` | server port |
| `SPRING_PROFILES_ACTIVE` | — | — | `local` เปิด dev API key |
| `WOM_DEV_API_KEY` | ไม่มี default แล้ว (compose บังคับ) | ไม่ใช้ | header `X-WOM-Dev-Key`; ว่าง = แอปไม่ start (fail fast) |
| `WOM_DEV_ACTOR` | `admin` | ไม่ใช้ | login ของ actor ที่ dev key สวมบทบาท |
| `WOM_OIDC_ISSUER_URI` / `WOM_OIDC_AUDIENCE` | ว่าง | ว่าง | OIDC resource server (ว่าง = ไม่เปิด bearer decoder) |
| `WOM_API_BASE_URL` (web) | `http://127.0.0.1:8080` เฉพาะ dev | **ไม่มี — BFF คืน 503 `CONFIGURATION_ERROR`** | BFF upstream |
| `WOM_API_KEY` (web) | `wom-local-dev-key` เฉพาะ dev | **ไม่มี — BFF คืน 503** | ค่าที่ BFF ส่งใน `X-WOM-Dev-Key` |

- `application.yml` (base) ไม่มี default ของ datasource อีกต่อไป → deployment ที่ไม่ได้
  ตั้งค่า **fail fast**; ค่า default สำหรับเครื่องพัฒนาถูกย้ายไป `application-local.yml`
- compose ใช้ `${WOM_DB_PASSWORD:?...}` / `${WOM_DEV_API_KEY:?...}` → `docker compose up`
  หยุดทันทีถ้า `.env` ไม่ครบ
- `.env` (มีค่าจริง) ถูก gitignore; `.env.example` มีเฉพาะชื่อ key
- ไม่มี secret ใดถูก commit และ dev key ไม่ปรากฏใน HTML/bundle/logs (ตรวจแล้ว)

## 5. Request pipeline

```
Client → CorrelationIdFilter (MDC correlationId, echo กลับใน header/error)
       → Spring Security (deny by default; actuator health/info เท่านั้นที่ permitAll)
       → [profile=local] DevApiKeyFilter: X-WOM-Dev-Key ถูก → Authentication(actor, ROLE_USER)
       → Controller → Application service (PermissionService.require(menuId, permission))
       → Adapter → JPA → PostgreSQL
       → GlobalExceptionHandler (ApiError + correlationId)
```

## 6. สิ่งที่ยังไม่ implement (ตั้งใจ)

- Kafka/message broker, outbox publisher, จริง ๆ (ADR-005 ยัง OPEN) — worker ยังเป็น placeholder
- integration adapter ไป CBS/HLR/SCG/CRM
- attachment/object storage, payment, credit
- OpenAPI generation อัตโนมัติ (spec ใน [`openapi.yaml`](openapi.yaml) เขียนมือและตรวจกับ controller แล้ว)
