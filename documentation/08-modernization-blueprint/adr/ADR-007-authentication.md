# ADR-007 (REVISED) — Authentication: OIDC+BFF for Web UI ONLY / External API Auth Preserved

| | |
|---|---|
| **Status** | APPROVED (ขอบเขตชัดเจน) |
| **Date** | 2026-12-01 (revised) |
| **Supersedes** | ADR-007 ฉบับเดิม (ใช้ OIDC กับทุกช่องทาง) |
| **Related** | ADR-015 (API contract), ADR-008 · `security/authentication-architecture.md` |

---

## 1. Decision — สอง boundary แยกกันเด็ดขาด

```mermaid
flowchart TB
    subgraph WEB["Web UI boundary (ใหม่)"]
      B[Browser] --> N[Next.js BFF] --> I[OIDC IdP] --> S[Secure session cookie] --> A[WOM Next API]
    end
    subgraph EXT["External API boundary (ต้องคงเดิม)"]
      C[External consumer] --> L[Legacy REST/SOAP endpoint] --> CL[Compatibility Layer] --> A2[Application services]
    end
```

| ขอบเขต | Authentication | ห้าม |
|---|---|---|
| **Web UI** | OIDC authorization code + PKCE ผ่าน BFF, session cookie (HttpOnly/Secure/SameSite) | ห้ามให้ external consumer ต้องทำ browser login |
| **External REST/SOAP API** | **คงกลไกเดิมของแต่ละ API ตามที่ตรวจพบ** (ดู §3) | ห้ามบังคับ OIDC/session/CSRF token กับ consumer เดิม |

## 2. Web UI flow (สรุป)

1. Browser → BFF (`/login`) → IdP `/authorize` (code + PKCE)
2. BFF → `/token` → ได้ id/access/refresh
3. BFF สร้าง session cookie (ไม่เก็บ token ใน browser storage)
4. BFF → API ด้วย Bearer (internal)
5. API ตรวจ signature/issuer/audience/exp + authorize (RBAC)

**Session security:** idle timeout, absolute timeout, rotation on privilege change, logout revoke
**CSRF:** SameSite=Lax + CSRF token สำหรับ state-changing request จากฟอร์ม; API ภายในใช้ same-origin + header requirement

## 3. External API authentication — สภาพจริงที่ตรวจพบ (VERIFIED)

| หลักฐาน | ผล |
|---|---|
| ไม่พบการใช้ `HTTP_AUTHORIZATION`, `HTTP_X_API_KEY`, `apikey`, `Bearer` ใน entry point PHP (`query_validity_rs.php`, `simota_ws.php`, `query_custinfo_ws.php`, `pcf_ws.php`, `check_change_sim_ws.php`, ฯลฯ) | **ไม่มี authentication ในระดับ application** |
| `simota_ws.php` มีเพียง comment `//Authorization: Bearer {{token}}` (ไม่ถูกใช้งาน) | เป็น intention ที่ยังไม่ implement |
| Java Axis: `SimpleAuthenticationHandler` ประกาศใน `server-config.wsdd` แต่ไม่ผูกกับ service; `allowedMethods="*"` | **ไม่มี WS-Security จริง** (SEC-015) |
| PHP UI ใช้ `$_SESSION['OPERATOR_ID']` แต่ entry ส่วนใหญ่ไม่ตรวจ (0 `isset` guards / 87 ไฟล์) | UI ไม่มี authz จริง (SEC-002) |

**ข้อสรุปที่ต้องบันทึกอย่างตรงไปตรงมา:**
> "Existing authentication mechanism" ของ external API **ส่วนใหญ่คือ ไม่มี (พึ่ง network/firewall เท่านั้น)** — การ "รักษา contract เดิม" จึงหมายถึง **ห้ามเพิ่ม login requirement ที่ทำให้ consumer เดิมพัง** และต้องยืนยันกับเจ้าของ API ว่าใครป้องกันชั้น network อยู่ (CLR-034)

**ห้าม:** ตีความว่า "ต้อง preserve = ปล่อยไม่มี auth ตลอดไป" — ต้องมีแผนเพิ่ม security **โดยความยินยอมของเจ้าของ API และ consumer** (breaking change ต้องมี formal change request)

## 4. Authorization model (Web UI)

| Role | สิทธิ์ |
|---|---|
| `VIEWER` | read |
| `OPERATOR` | + credit/payment write |
| `SUPERVISOR` | + approval/override (ถ้ามี) |
| `INTEGRATION_ADMIN` | integration config |
| `ADMIN` | iam |
| `SUPERUSER` | **รอ CLR-013** |

Enforcement: UI (UX) → API (`@PreAuthorize`, deny-by-default) → application scope → DB least privilege

## 5. Authorization (External API)

| ด้าน | แนวทาง |
|---|---|
| สิทธิ์ระดับ operation | คงพฤติกรรมเดิม (คือ เปิดทั้งหมด) **จนกว่าจะมี change request** — บันทึกเป็น risk |
| IP allowlist | ตรวจว่า firewall ทำอยู่หรือไม่ (CLR-034) — ถ้าไม่มี = ช่องโหว่ที่ต้องรายงาน |
| Rate limit | เพิ่มได้ **เฉพาะเมื่อไม่กระทบ consumer** (ต้องวัด traffic เดิมก่อน) |
| Audit | ทุก call → integration log + security event (ไม่กระทบ contract) |

## 6. Provider migration strategy

| ขั้น | รายละเอียด |
|---|---|
| 1 | ยืนยัน IdP ที่ใช้ (CLR-021): Keycloak / Entra ID / Okta / อื่น |
| 2 | กำหนด role mapping + claim ที่ใช้ (`sub`) |
| 3 | นำเข้า operator mapping (`IAM_OPERATOR_MAP`) |
| 4 | Pilot group |
| 5 | Force password ตั้งใหม่ผ่าน IdP (ไม่ migrate MD5) |
| 6 | **ไม่แตะ** auth ของ external API ในขั้นนี้ |

**Provider independence:** ใช้ discovery (`/.well-known/openid-configuration`), ห้าม hardcode endpoint/claim นอก config

## 7. Consequences

- ต้องมี 2 security test suites แยกกัน (web session vs external API contract)
- External API ต้องมี regression test ที่ **ไม่ต้อง login** (พิสูจน์ว่าไม่พัง)
- ถ้าองค์กรต้องการเพิ่ม auth ให้ external API → ต้องเป็น ADR ใหม่ + change request ถึง consumer
