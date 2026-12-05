# 05 — API authorization matrix

All non-health API routes are behind the `authenticated()` rule in `ApiSecurityConfig`. That is authentication, not by itself menu/action authorization. `PermissionService` maps the authenticated actor login to an active `security.app_user` and requires profile permission at application-service methods.

| Method/path | Authenticated? | Server-side permission/scope | Audit | Review status |
|---|---|---|---|---|
| `GET /actuator/health/**`, `/actuator/info` | No | Public health/info only | No | `IMPLEMENTED`; confirm deployment exposes no other actuator endpoints |
| `GET /api/ui/v1/events`, `/{id}`, `/{id}/history`, `/types` | Yes | Event Info `VIEW` | Read audit not recorded | `IMPLEMENTED`; no per-record row scope |
| `GET /api/ui/v1/events/summary` | Yes | Event Summary `VIEW` | No | `IMPLEMENTED` |
| `GET /api/ui/v1/events/dashboard` | Yes | Event Dashboard `VIEW` | No | `IMPLEMENTED` |
| `GET /api/ui/v1/events/dashboard-by-system` | Yes | Dashboard By System `VIEW` | No | `IMPLEMENTED` |
| `GET /api/ui/v1/events/sy-info` | Yes | SY Info `VIEW` | No | `IMPLEMENTED`; party-level scope not defined |
| `POST /api/ui/v1/events/{id}/actions` | Yes | Event Info `UPDATE` | Placeholder attempt recorded | `IMPLEMENTED` as deny/501 placeholder; does not perform legacy action |
| `GET /api/ui/v1/reference-types`, `/{id}` | Yes | Reference Type `VIEW` | No | `IMPLEMENTED` |
| `POST /api/ui/v1/reference-types` | Yes | Reference Type `INSERT` | Create audit | `IMPLEMENTED` |
| `PUT /api/ui/v1/reference-types/{id}` | Yes | Reference Type `UPDATE` | Update audit | `IMPLEMENTED` |
| `DELETE /api/ui/v1/reference-types/{id}` | Yes | Reference Type `DELETE` | Soft-delete audit | `IMPLEMENTED` |
| `GET /api/ui/v1/reference-codes*` | Yes | Reference Code `VIEW` | No | `IMPLEMENTED` |
| `POST /api/ui/v1/reference-codes` | Yes | Reference Code `INSERT` | Create audit | `IMPLEMENTED` |
| `PUT /api/ui/v1/reference-codes/{type}/{code}` | Yes | Reference Code `UPDATE` | Update audit | `IMPLEMENTED` |
| `DELETE /api/ui/v1/reference-codes/{type}/{code}` | Yes | Reference Code `DELETE` | Soft-delete audit | `IMPLEMENTED` |
| `GET /api/ui/v1/profiles*` | Yes | Profile `VIEW`; `/options` uses User `VIEW` | No | `IMPLEMENTED` |
| `POST /api/ui/v1/profiles` | Yes | Profile `INSERT` | Create audit | `IMPLEMENTED` |
| `PUT /api/ui/v1/profiles/{id}` | Yes | Profile `UPDATE` | Update audit | `IMPLEMENTED` |
| `PUT /api/ui/v1/profiles/{id}/permissions/{menu}` | Yes | Profile `UPDATE` | Permission change audit | `IMPLEMENTED`; self-escalation policy needs Security Owner sign-off |
| `DELETE /api/ui/v1/profiles/{id}/permissions/{menu}` | Yes | Profile `DELETE` | Permission removal audit | `IMPLEMENTED`; segregation-of-duties policy open |
| `GET /api/ui/v1/menus*` | Yes | Menu `VIEW` | No | `IMPLEMENTED` |
| `POST /api/ui/v1/menus` | Yes | Menu `INSERT` | Create audit | `IMPLEMENTED` |
| `PUT /api/ui/v1/menus/{id}` | Yes | Menu `UPDATE` | Update audit | `IMPLEMENTED` |
| `DELETE /api/ui/v1/menus/{id}` | Yes | Menu `DELETE` | Soft-delete audit | `IMPLEMENTED` |
| `GET /api/ui/v1/users*` | Yes | User `VIEW` | No | `IMPLEMENTED`; broad personal data visibility within role |
| `POST /api/ui/v1/users` | Yes | User `INSERT` | Create audit | `IMPLEMENTED` |
| `PUT /api/ui/v1/users/{id}` | Yes | User `UPDATE` | Update audit | `IMPLEMENTED`; target-user scope/role escalation policy needs approval |
| `PUT /api/ui/v1/users/{id}/password` | Yes | User `UPDATE` | Password-change audit; no password value | `IMPLEMENTED`; credential admin/reset policy open |
| `GET /api/ui/v1/orders*` (orders, items, steps, attempts, outbox summary) | Yes | No menu/profile/object scope in `OrderQueryService` | Technical state/attempt records, not access audit | `NEED_CLARIFICATION`; no external exposure |
| `POST /api/ui/v1/orders` | Yes | No menu/profile/service identity policy in `OrderSubmissionService` | No `audit_entry` for submission | `NEED_CLARIFICATION`; consumer identity and submit authorization required |

Tests: `apps/backend/wom-api/src/test/java/com/cat/wom/api/UiApiIntegrationTest.java` covers unauthenticated rejection and profile permission allow/deny for tested modules; it does not prove every endpoint in this table. `OidcResourceServerTest` verifies local test issuer/signature/expiry behavior. Order authorization needs explicit policy and regression tests before exposure.

