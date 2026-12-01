# Authentication & Authorization Architecture

> อ้าง ADR-007 · วัตถุประสงค์: provider-independent, deny-by-default, audit-ready

## 0. สอง boundary ที่แยกจากกัน (ADR-007 revised)

| Boundary | ผู้ใช้ | กลไก | ห้าม |
|---|---|---|---|
| **Web UI** | operator/admin (มนุษย์) | OIDC authorization code + PKCE → BFF session cookie | ห้ามให้ external consumer ต้องทำ browser login |
| **External API** | หน่วยงานภายนอก / ระบบอื่น | **คงเดิมของแต่ละ API** (ที่ตรวจพบ: ไม่มี auth ใน level app → พึ่ง network) | ห้ามบังคับ OIDC/session/CSRF |

> §2–§8 ด้านล่างนี้เป็นของ **Web UI เท่านั้น** — external API อยู่ใน `api/` + ADR-015

## 1. Actors

| Actor | ตัวอย่าง | Auth method |
|---|---|---|
| Human operator | call center, supervisor, integration admin | OIDC (authorization code + PKCE) ผ่าน BFF |
| Internal service | API → Worker | mTLS / service token (internal) |
| External partner | CBS, CRM | mTLS + (WS-Security ถ้ารองรับ) |
| Batch job | scheduled worker | service identity (K8s SA + short-lived token) |

## 2. Flow (browser — Web UI เท่านั้น)

```mermaid
sequenceDiagram
    actor U as Operator
    participant W as Next.js (BFF)
    participant I as IdP (OIDC)
    participant A as Spring API

    U->>W: GET /credit
    W->>W: no session → redirect
    W->>I: /authorize (code + PKCE)
    U->>I: login (+MFA ถ้าเปิด)
    I-->>W: code
    W->>I: /token (code_verifier)
    I-->>W: id_token, access_token, refresh
    W->>W: สร้าง session cookie (HttpOnly, Secure, SameSite=Lax)
    W->>A: GET /api/v1/credit (Bearer access_token)
    A->>A: validate (issuer, audience, exp, signature)
    A->>A: authorize (RBAC + resource scope)
    A-->>W: 200 JSON
    W-->>U: หน้าเว็บ
```

**ห้าม:** เก็บ token ใน `localStorage`/`sessionStorage`/URL

## 3. Token & Session

| ประเด็น | ค่า |
|---|---|
| Access token lifetime | ≤ 15 นาที |
| Refresh | ฝั่ง BFF เท่านั้น (rotating refresh token) |
| Session cookie | `HttpOnly; Secure; SameSite=Lax; Path=/` |
| Session lifetime | idle 30 นาที / absolute 8 ชม. (ข้อเสนอ — CLR-017) |
| Regeneration | on login + on privilege change |
| Logout | revoke refresh + clear cookie + (ถ้า IdP รองรับ) back-channel logout |
| Clock skew | ≤ 60s |

## 4. Authorization Model (RBAC + scopes)

| Role | สิทธิ์ (ตัวอย่าง) |
|---|---|
| `VIEWER` | read customer/credit/payment/events |
| `OPERATOR` | viewer + แก้ credit (ภายในขอบเขต) |
| `SUPERVISOR` | operator + approve/override (ถ้ามี) |
| `INTEGRATION_ADMIN` | จัดการ integration config (per env) |
| `ADMIN` | จัดการ user/role mapping |
| `SUPERUSER` | **นิยามรอ CLR-013** — ห้าม implement ก่อนได้คำตอบ |

### Enforcement points

| ชั้น | การบังคับ |
|---|---|
| UI | ซ่อน/disable (UX เท่านั้น — ไม่ใช่ security) |
| API | `@PreAuthorize` / policy ที่ทุก endpoint (**deny by default**) |
| Service | domain invariant (เช่น ผู้ใช้แก้ได้เฉพาะลูกค้าในขอบเขต) |
| Data | query scope: เพิ่มเงื่อนไขตามสิทธิ์ (ไม่พึ่ง client filter) |

### Permission naming

`<module>:<resource>:<action>` เช่น `credit:limit:read`, `credit:limit:update`, `integration:config:approve`

## 5. Identity mapping (legacy coexistence)

| Legacy | New |
|---|---|
| `ATLANTA_OPERATOR.ATLANTA_OPERATOR_ID` | `IAM_OPERATOR_MAP(SUB, OPERATOR_ID, MAPPED_AT)` |
| profile/menu | role + permission |
| `SUPERUSER_IND_CODE` | role `SUPERUSER` (รอ CLR-013) |

**ช่วงเปลี่ยนผ่าน:** dual-lookup (`sub` → map; ถ้าไม่มี → deny) + migration report

## 6. Machine-to-Machine

| ด้าน | ข้อกำหนด |
|---|---|
| Client credentials | token อายุสั้น, audience เฉพาะ |
| mTLS | certificate rotation, allowlist CN |
| Scope | จำกัด operation ต่อ partner |
| Rate limit | ต่อ partner/operation |
| Audit | ทุก call → L4 + L2 |

## 7. Threat model (ย่อ)

| Threat | Control |
|---|---|
| Credential stuffing | IdP rate limit + MFA + anomaly alert |
| Session hijack | HttpOnly/Secure + rotation + idle timeout |
| Privilege escalation | deny-by-default + 403 matrix test |
| Token replay | short TTL + audience + nonce (M2M) |
| Open redirect | allowlist redirect_uri ที่ IdP |
| CSRF | same-origin BFF + SameSite + CSRF token สำหรับ form mutation |

## 8. Test matrix (บังคับ)

| Test | ผลที่ต้องได้ |
|---|---|
| ไม่มี token → ทุก endpoint | 401 |
| token หมดอายุ | 401 + refresh flow |
| role ไม่พอ | 403 (ไม่ leak existence) |
| audience ผิด | 401 |
| issuer ผิด | 401 |
| signature ผิด | 401 |
| สิทธิ์ข้าม tenant/scope | 403 |
| logout | session ใช้ไม่ได้ทั้ง tab |
| M2M cert ผิด | 403 |
