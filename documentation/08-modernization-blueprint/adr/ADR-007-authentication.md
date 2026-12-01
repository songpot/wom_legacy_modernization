# ADR-007 — Provider-Independent Authentication Architecture

| | |
|---|---|
| **Status** | APPROVED (architecture) · provider = OPEN |
| **Date** | 2026-12-01 |
| **Related** | ADR-008, ADR-012 · `security/authentication-architecture.md` |

## Context

Legacy auth: username/password + **MD5 ไม่มี salt** + session ใน PHP, และ **ไม่มีการบังคับสิทธิ์ที่ API** (SEC-002/003). Java ฝั่ง SOAP ไม่มี WS-Security (SEC-015). ไม่มี MFA, ไม่มี lockout, ไม่มี session hardening

การ modernization ต้องรองรับ:
- ผู้ใช้ภายใน (operator/call center) — อาจใช้ corporate IdP ในอนาคต
- ระบบภายนอก (CBS/CRM) — machine-to-machine
- การเปลี่ยน IdP ในอนาคตโดยไม่แก้ business code

## Decision

**Authentication แบบ provider-independent ผ่าน OIDC/OAuth2 + JWT** โดยแยกเป็น 3 ชั้น:

```
┌──────────────┐   1. OIDC (authorization code + PKCE)   ┌──────────────┐
│  Next.js BFF │ ──────────────────────────────────────▶ │  IdP (OIDC)  │
│  (server)    │ ◀────── ID token / access token ─────── │              │
└──────┬───────┘                                          └──────────────┘
       │ 2. Session cookie (HttpOnly/Secure/SameSite=Lax)  <-- browser ไม่ถือ token
       ▼
┌──────────────┐   3. Bearer JWT (short-lived) + audience │
│  Spring API  │ ──────▶ resource server validation ──────┤
└──────────────┘                                          │
       │ 4. Authorization (RBAC) ที่ API
       ▼
   domain/application
```

### ข้อกำหนด

| ด้าน | ข้อกำหนด |
|---|---|
| Protocol | OIDC authorization code + PKCE (browser) · client credentials (M2M) |
| Token | JWT, short-lived (≤15 นาที), refresh ผ่าน BFF, **ห้ามเก็บ token ใน localStorage** |
| Session | BFF session cookie: `HttpOnly`, `Secure`, `SameSite=Lax`, rotation on login |
| Provider abstraction | ใช้ `spring-boot-starter-oauth2-resource-server` + `issuer-uri` จาก config (ไม่ hardcode) |
| Claims mapping | `sub` → operator id mapping table (ไม่ผูกกับ username) |
| Authorization | RBAC ที่ API (`@PreAuthorize` / policy) + scope; **deny by default** |
| M2M | client credentials + mTLS สำหรับ SOAP inbound (แทน `allowedMethods=*`) |
| MFA | รองรับผ่าน IdP (ไม่ implement เอง) |
| Password | **ไม่เก็บ password ในระบบใหม่** — delegated to IdP |
| Migration | ผู้ใช้เดิม: force set password ผ่าน IdP ตอน cutover (ไม่ migrate MD5) |
| Audit | login/logout/failure → security event log (ADR-006 L4) |

## Consequences

**Positive**
- เปลี่ยน IdP ได้โดยไม่แก้ domain
- ปิด SEC-002/003/014/015 โดยการออกแบบ
- รองรับ SSO/MFA ในอนาคต

**Negative / Risks**
- ต้องมี IdP (CLR-021) — ถ้ายังไม่มี ต้องเลือก/ provision (บล็อก Sprint ที่ต้อง login)
- BFF เพิ่มความซับซ้อนของ Next.js (mitigate: ใช้ pattern มาตรฐาน)
- การ map operator เดิม → `sub` ต้องมี migration table + dual-lookup ช่วงเปลี่ยน

## Alternatives

| ทางเลือก | เหตุผล |
|---|---|
| คง session + password ในระบบใหม่ | ผิดหลัก; ต้องดูแล credential เอง; ปิดช่องโหว่เดิมไม่ได้ |
| ใช้ vendor SDK ตรง (Auth0 SDK ฯลฯ) | ผูก vendor; ขัดหลัก provider-independent |
| SAML เท่านั้น | OIDC ยืดหยุ่นกว่า для SPA/BFF; SAML เก็บเป็น integration option ผ่าน IdP broker |

## Verification

- Test matrix: token หมดอายุ, audience ผิด, issuer ผิด, role ไม่พอ → 401/403 ถูกต้อง
- Test: ไม่มี token ใน localStorage/URL
- Test: session fixation (rotate) + logout ทุก tab
- Pen test: OWASP ZAP auth flows

## References

`security/authentication-architecture.md`, `04-security/01-security-assessment.md` (SEC-002/003/014/015)
