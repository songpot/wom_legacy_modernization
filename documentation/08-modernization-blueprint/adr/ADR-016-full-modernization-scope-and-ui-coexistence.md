# ADR-016 — Full Modernization Scope & UI Coexistence

**Status:** PROPOSED
**Date:** 2026-12-02
**Deciders:** Project Owner (scope), Architect, Frontend Lead, Business Owner (pending)
**Related:** ADR-001, ADR-007, ADR-009, ADR-015, `migration/ui-coexistence-architecture.md`

---

## Context

Project Owner ยืนยัน (A1/A2) ว่า:
- Modernize **ทั้งระบบ**: Java, PHP, Web UI, External REST, SOAP, Background Worker, Batch/Scheduled Job, External Integration
- Legacy UI และ New UI ต้องใช้งานคู่กันได้จนกว่า migrate ครบทุก Module
- **ไม่ใช่ Big Bang**

หลักฐานที่กระทบการออกแบบ (Phase 3 inspection):
- Legacy UI = PHP หลายหน้า + iframe (`main.php` → `target='mFrame'`), menu จาก `$_SESSION["PERMISSION"]`
- Legacy auth = PHP session + MD5 (`login.php`) — **แชร์กับ OIDC ไม่ได้**
- Legacy Java ไม่มี UI (มีเฉพาะ `AxisServlet`, `AdminServlet`, `SOAPMonitor`)
- PHP เขียน Oracle โดยตรง (ไม่ผ่าน API ของ Java) — ทั้งสอง runtime ใช้ DB เดียวกัน
- มี 31 module (19 PHP + 10 Java + 2 dead) — ดู `migration/legacy-module-migration-matrix.md`

ADR-001 (Modular Monolith) และ ADR-009 (coexistence/ownership) กำหนด boundary ระดับ module/ตาราง แต่ **ยังไม่มี decision เรื่อง UI coexistence และ session boundary**

---

## Decision

1. **Scope = full replacement** ของ legacy capability ทั้งหมด (Java + PHP + UI + integration + batch) โดยมี **compatibility layer** รักษา external contract เดิม (ADR-015)
2. **UI coexistence model = Two Independent Sessions** (Option A)
   - Legacy `.php` ใช้ PHP session เดิม — **ไม่แตะ**
   - New UI (`/app/*`) ใช้ OIDC + BFF (ADR-007)
   - **ห้าม** ทำ session bridge ที่ต้องแก้ legacy source (ขัดข้อห้าม)
   - ผู้ใช้ login 2 ครั้งเมื่อข้ามระบบ — ยอมรับได้ในช่วงเปลี่ยนผ่าน
3. **Routing = path-based ที่ Ingress** — legacy path คงเดิม, new UI อยู่ `/app/*`, new API อยู่ `/app/api/*` + `/api/v1/*`
4. **Module Routing Registry** เป็น artifact ที่ version control: `module → owner(legacy|new) → effective date`
5. **Retirement ต่อ module** ตาม 7 เกณฑ์ใน `ui-coexistence-architecture.md` §11 — ไม่ retire ทั้งชุดใน Phase นี้

---

## Consequences

### Positive
- ไม่ต้องแก้ legacy source (เคารพข้อห้ามข้อ 1)
- Rollback ต่อ module = config change (เร็ว, ปลอดภัย)
- Legacy UI ของ module ที่ยังไม่ย้ายทำงานเหมือนเดิม 100%
- Security posture ดีขึ้นแบบค่อยเป็นค่อยไป (OIDC เฉพาะส่วนใหม่)

### Negative
- **UX: ผู้ใช้ต้อง login 2 ครั้ง** เมื่อข้ามระบบ — ต้องมี training/support
- Single Logout ทำไม่ได้สมบูรณ์ → session ค้างได้ฝั่งหนึ่ง
- ต้องดูแล 2 stack (PHP + Java/Spring) ตลอดช่วง coexist — ต้นทุน operational สูง
- Menu/role ต้อง map สองระบบ (CLR-013)

### Risks
| Risk | ระดับ | การลด |
|---|---|---|
| ผู้ใช้สับสนสองระบบ | Medium | launcher + ข้อความอธิบาย + training |
| Session ค้างฝั่ง legacy หลัง cutover | Medium | TTL สั้น + block write path |
| Legacy UI ยังเขียนตารางที่ new module เป็นเจ้าของ | **High** | ownership + DB privilege (ADR-009/020) |
| Role mapping ผิด → operator เห็นข้อมูลเกินสิทธิ์ | **High** | ต้อง export `PROFILE_MENU` จริง + business sign-off |

---

## Alternatives Considered

| Option | ทำไมไม่เลือก |
|---|---|
| Shared session (DB/cookie bridge) | ต้องแก้ legacy source |
| บังคับ OIDC ทั้งระบบผ่าน reverse proxy | เปลี่ยน authentication ของ UI เดิม = เปลี่ยน UX + เสี่ยงตัดผู้ใช้ออก |
| Big bang replacement | ขัด A2 + ความเสี่ยงสูงกับระบบ 24x7 |
| iframe ใหม่ครอบ legacy | เปราะ, ไม่แก้ปัญหา auth, ซ้ำซ้อน |

---

## Compliance & Verification

| # | ตรวจอย่างไร |
|---|---|
| 1 | ไม่มีไฟล์ใน `legacy/` ถูกแก้ (git status) |
| 2 | `/cat_rtc_om/*.php` ยังตอบได้ระหว่าง coexist (smoke test) |
| 3 | `/app/*` ไม่รั่วไป legacy path |
| 4 | legacy consumer ไม่ต้อง OIDC (contract test) |
| 5 | Module Routing Registry ตรงกับสภาพจริง (audit รายเดือน) |
| 6 | Rollback test ต่อ module ผ่าน |

---

## Open Items

CLR-013 (role), CLR-016 (ลำดับ module), CLR-036 (consumer), CLR-043 (operational), CLR-049 (browser), CLR-050 (support)
