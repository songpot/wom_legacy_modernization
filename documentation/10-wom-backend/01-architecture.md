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

| service | image/build | host port | หมายเหตุ |
|---|---|---|---|
| `db` | `postgres:17.12-alpine` | `127.0.0.1:25432` | volume `legacy_modernization_pgdata` (external) — ข้อมูล import อยู่ที่นี่ |
| `api` | build `apps/backend/Dockerfile` → `legacy_modernization-api` | `127.0.0.1:18082` | `SPRING_PROFILES_ACTIVE=local`, healthcheck `/actuator/health` |
| `web` | build `apps/web/Dockerfile` → `legacy_modernization-web` | `127.0.0.1:13000` | `WOM_API_BASE_URL=http://api:8080` |

- Dockerfile เป็น multi-stage: maven 3.9 + temurin 25 → `eclipse-temurin:25-jre-alpine`;
  Next.js: node 22 alpine (`npm ci` → `next build` → `next start -p 3000 -H 0.0.0.0`)
- m2 cache ใช้ BuildKit cache mount (`--mount=type=cache,target=/root/.m2`)
- network `legacy_modernization_poc` และ volume `legacy_modernization_pgdata` เป็น
  **external** (คงไว้เพื่อไม่ให้ข้อมูล import หาย) — เครื่องใหม่ต้องสร้างก่อนด้วย
  `docker network create legacy_modernization_poc` /
  `docker volume create legacy_modernization_pgdata`

## 4. Configuration

| Key | Default | ใช้ที่ |
|---|---|---|
| `WOM_DB_URL` | `jdbc:postgresql://127.0.0.1:25432/wom_poc` | datasource (compose: `jdbc:postgresql://db:5432/wom_poc`) |
| `WOM_DB_USER` / `WOM_DB_PASSWORD` | `wom` / `wom_poc_password` | datasource |
| `WOM_API_PORT` | `8080` | server port |
| `SPRING_PROFILES_ACTIVE` | — | `local` เปิด dev API key |
| `WOM_DEV_API_KEY` | `wom-local-dev-key` | header `X-WOM-Dev-Key` (profile `local` เท่านั้น) |
| `WOM_DEV_ACTOR` | `admin` | login ของ actor ที่ dev key สวมบทบาท |
| `WOM_OIDC_ISSUER_URI` / `WOM_OIDC_AUDIENCE` | ว่าง | OIDC resource server (ว่าง = ไม่เปิด bearer decoder) |
| `WOM_API_BASE_URL` (web) | `http://127.0.0.1:8080` | BFF upstream |
| `WOM_API_KEY` (web) | `wom-local-dev-key` | ค่าที่ BFF ส่งใน `X-WOM-Dev-Key` |

ไม่มี secret ใดถูก commit: ค่า default ทั้งหมดเป็นค่าของ POC local และ `.env*.local`
ถูก gitignore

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
