# ADR-018 — Direct-to-WOM External API Security Boundary

**Status:** PROPOSED
**Date:** 2026-12-02
**Deciders:** Security Architect, Network, API Owner (pending), Project Owner (routing confirmed)
**Related:** ADR-007, ADR-015, `security/external-api-security-boundary.md`

---

## Context

Project Owner ยืนยัน (B1): External Systems เรียก WOM Server **โดยตรง**

หลักฐานจาก Phase 3 inspection:
- External REST/SOAP **ไม่มี authentication ระดับ application** (ยืนยันทุก entry point ที่ตรวจ)
- Axis: `allowedMethods="*"`, ไม่มี handler ผูก, `AdminServlet` + `SOAPMonitor:5001` เปิด
- Bridge endpoints (`getdata.php`/`execData.php`) รับ `table`/`column`/`criteria` จาก request
- `adjustment_sms.php` ไม่มี auth, เปลี่ยน event + ส่ง SMS
- `maintain_partition.php` รัน DDL จาก web
- **ไม่พบ** firewall/WAF/IP allowlist/VIP/TLS ใน repository — และนี่**ไม่ใช่หลักฐานว่าไม่มี**

ข้อขัดแย้งที่ต้องแก้:
- ADR-007 ห้ามบังคับ OIDC กับ legacy consumer
- แต่ต้องยืนยันว่า endpoint ที่ไม่มี auth ถูกป้องกันอยู่ (CLR-034)

---

## Decision

1. **ยอมรับว่า application-layer authentication ของ legacy API = ไม่มี** — และ **ห้ามเพิ่ม** จนกว่าจะมี API Owner + Consumer อนุมัติ (ADR-007/015)
2. **Compensating controls ต้องอยู่ที่ network/ingress** ไม่ใช่ใน contract:
   - IP allowlist ต่อ consumer (ต้องได้ IP จริงก่อน)
   - mTLS เฉพาะ partner ที่รองรับ + transition period
   - rate limit ต่อ source/endpoint (ตั้งจาก baseline จริง ไม่ใช่ค่าที่เดา)
   - audit log ทุก call (IP, operation, outcome) พร้อม mask PII
   - anomaly detection (alert-only ก่อน)
3. **แยก security posture เป็น 2 ชั้นอย่างชัดเจน:**
   - `/cat_rtc_om/*.php`, `/cat_wom/services/*` → legacy posture (network trust)
   - `/app/*`, `/app/api/*`, `/api/v1/*` → modern posture (OIDC/OAuth2)
4. **ห้ามทำ breaking security hardening บน legacy contract ใน Phase นี้** — การปิด `AdminServlet`/`SOAPMonitor`/`*.jws`/debug echo เป็น change ที่ต้องอนุมัติและมีหลักฐาน traffic
5. **Network flow inventory เป็น prerequisite** ของการออกแบบ ingress (CLR-044)
6. **ห้ามประกาศว่าระบบปลอดภัย** จนกว่าจะได้ control inventory จาก Network/Security (CLR-034/041)

---

## Consequences

### Positive
- ไม่ตัด consumer เดิม (ธุรกิจไม่หยุด)
- Security ดีขึ้นโดยไม่แตะ contract
- มี baseline สำหรับ modern endpoints ที่แข็งแรงกว่า

### Negative
- legacy surface ยังเสี่ยงจนกว่าจะ migrate — เป็นความเสี่ยงที่ **ยอมรับอย่างมีสติ**
- ต้องพึ่ง network control ที่ยังไม่ยืนยันว่ามี
- ต้องมี compensating monitoring (ต้นทุน)

### Risks
| Risk | ระดับ | การลด |
|---|---|---|
| ไม่มี firewall จริง → DB เขียนได้จากภายนอก | **Critical** | ยืนยันก่อน go-live; ถ้าไม่มีให้ block ที่ ingress ใหม่ |
| WAF block mode ตัด consumer | High | alert-only → tuned → block |
| Audit log มี PII | Medium | masking (CLR-022) |
| AdminServlet ถูกใช้อยู่จริง | Medium | access log ก่อนปิด |

---

## Alternatives Considered

| Option | ทำไมไม่เลือก |
|---|---|
| เพิ่ม API key ให้ legacy consumer | breaking (ต้องแก้ consumer) — ขัด ADR-007/015 |
| บังคับ OIDC ทั้งหมด | ตัด consumer + ผิด ADR-007 |
| ปิด bridge endpoints ทันที | legacy UI ทั้งหมดหยุด (120 ไฟล์พึ่ง `execData`/`getdata`) |
| ปล่อยไว้ไม่ทำอะไร | ยอมรับความเสี่ยงโดยไม่มีเจ้าของ — ไม่ยอมรับ |

---

## Compliance & Verification

| # | ตรวจอย่างไร |
|---|---|
| 1 | contract test: legacy consumer เรียกได้โดยไม่ต้อง auth |
| 2 | ไม่มี OIDC redirect บน legacy path (test) |
| 3 | audit log มีทุก call + ไม่มี PII (grep/review) |
| 4 | allowlist/rate limit ผ่าน load test ที่ไม่ตัด traffic ปกติ |
| 5 | `AdminServlet`/`SOAPMonitor` ไม่ถูก expose บนระบบใหม่ (config review) |
| 6 | Network flow diagram ได้รับการยืนยันจาก Network team |

---

## Open Items

CLR-034 (BLOCKING), CLR-041 (BLOCKING), CLR-044, CLR-022, CLR-051 (debug endpoints)
