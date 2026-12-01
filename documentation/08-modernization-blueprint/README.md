# 08 — WOM Next Phase 2 Modernization Blueprint

> **สถานะ: BLUEPRINT ONLY — ยังไม่มีการเขียน production code, ไม่มีการ migrate, ไม่มีการ deploy**
> เอกสารชุดนี้เป็น "Architecture Decision Baseline" ที่อัปเดตตาม **การตัดสินใจล่าสุดที่ได้รับอนุมัติ** และ **supersede** ข้อความที่ขัดแย้งในเอกสาร 01–07

| รายการ | ค่า |
|---|---|
| Repository | `songpot/wom_legacy_modernization` |
| Branch | `feature/phase-2-modernization-blueprint` |
| ขอบเขต | เอกสาร/ดีไซน์เท่านั้น (no implementation) |
| Legacy source | **read-only — ไม่ถูกแก้ไขแม้แต่ไฟล์เดียว** |
| Production Oracle | **ไม่เชื่อมต่อ / ไม่แก้ไข** |

---

## 1. สารบัญ

| โฟลเดอร์/ไฟล์ | เนื้อหา |
|---|---|
| [`architecture-decision-baseline.md`](architecture-decision-baseline.md) | **Baseline** ของการตัดสินใจทั้งหมด (source of truth) |
| [`conflicts-and-resolutions.md`](conflicts-and-resolutions.md) | ความขัดแย้งระหว่างเอกสารเดิม ↔ การตัดสินใจใหม่ + วิธีแก้ |
| [`adr/`](adr/README.md) | ADR-001…ADR-015 (revised: 003/004/006/007/009 · ใหม่: 013/015) |
| [`api/`](api/README.md) | **Legacy API contract inventory**, compatibility layer design, contract test strategy |
| [`credit-poc-specification.md`](credit-poc-specification.md) | **Credit full-CRUD POC spec** + synthetic data + test scenarios |
| [`consistency-report.md`](consistency-report.md) | รายงานตรวจความสอดคล้อง (Phase 2 review) |
| [`database/`](database/README.md) | POC DB evaluation, portability, compatibility, naming, approval, ownership matrix, pooling, index, test plan |
| [`integration/`](integration/README.md) | Integration configuration management, message broker, legacy coexistence (integration view) |
| [`security/`](security/README.md) | Authentication architecture, transaction/audit logging architecture |
| [`deployment/`](deployment/README.md) | Environment architecture, K8s/HA/scaling |
| [`performance/`](performance/README.md) | Performance & benchmark strategy |
| [`migration/`](migration/README.md) | Migration risks, coexistence & cutover/reconciliation |
| [`roadmap/`](roadmap/README.md) | Roadmap + Sprint plan |
| [`risk-register.md`](risk-register.md) | ความเสี่ยงระดับโครงการ |
| [`need-clarification.md`](need-clarification.md) | CLR-013…CLR-040 + ISM-01…12 (infrastructure assumptions) |

## 2. การตัดสินใจที่ถือเป็น baseline (สรุป)

| # | Decision | ADR | สถานะ |
|---|---|---|---|
| 1 | Modular Monolith | ADR-001 | ✅ Approved |
| 2 | แยก API และ Worker deployment แต่ใช้ Domain/Application module ร่วมกัน | ADR-002 | ✅ Approved |
| 3 | Spring Boot + Java LTS — **version ยังไม่ finalize** (4.2.x/Java 25 = candidate) | ADR-003 (revised) | ✅ Framework / 🟡 version |
| 4 | **POC ใช้ DB อื่น (PostgreSQL = candidate) / Production = Oracle schema เดิม** | ADR-004 (revised 2) | ✅ หลักการ / 🟡 engine |
| 5 | Message broker = ต้องประเมินด้วยหลักฐาน (ยังไม่เลือก) | ADR-005 | 🟡 Open |
| 6 | Transaction logging แยก 5 ชั้น — **storage ยังไม่ commit** | ADR-006 (revised) | ✅ หลักการ / 🟡 storage |
| 7 | **OIDC+BFF สำหรับ Web UI เท่านั้น**; external API คง auth เดิม | ADR-007 (revised) | ✅ Approved |
| 8 | Integration config ผ่าน UI + versioning + approval + secret reference | ADR-008 | ✅ Approved |
| 9 | Legacy coexistence: table-level write ownership, no uncontrolled dual write | ADR-009 | ✅ Approved |
| 10 | Frontend Next.js + TypeScript + Ant Design | ADR-010 | ✅ Approved |
| 11 | Persistence portability (repository abstraction + Flyway profiles) | ADR-011 | ✅ Approved |
| 12 | Docker → Harbor → Kubernetes + NGINX Ingress, HA + horizontal scaling | ADR-012 | ✅ Approved |
| 13 | Database compatibility เป็นสิ่งที่ต้องพิสูจน์ (C0–C4) | ADR-013 | ✅ หลักการ |
| 15 | **Legacy REST API contract = FROZEN** + compatibility layer | ADR-015 | ✅ Approved (inventory ยังไม่ครบ) |

## 3. กฎที่บังคับใช้กับทุก deliverable

1. **POC isolation** — POC ต้องรันได้โดยไม่มี network path ไป Oracle legacy (บังคับด้วย CI)
2. **Oracle = production target เท่านั้น** — ไม่มีใครแตะ Oracle จนถึงขั้น cutover ที่อนุมัติ
3. **Schema change = approval required** — ทุก DDL ใหม่ต้องผ่าน `database/oracle-schema-change-approval-process.md`
4. **Legacy write ownership** — ต้องมีเจ้าของเดียวต่อตาราง ณ เวลาใด ๆ (`database/table-to-module-ownership-matrix.md`)
5. **No silent decision change** — การเปลี่ยน baseline ต้องมี ADR ใหม่ + อนุมัติ
6. **Assumption ≠ fact** — สมมติฐานทั้งหมดอยู่ใน `need-clarification.md` (ISM-xx)

## 4. สิ่งที่ยัง **ไม่** ทำ (และจะไม่ทำจนได้อนุมัติ)

- ❌ เขียน production code
- ❌ สร้าง/แก้ database object
- ❌ รัน migration
- ❌ deploy ไป K8s/Harbor
- ❌ เชื่อมต่อ Production Oracle
- ❌ แก้ไข legacy source

**Gate ถัดไป:** Human approval ของ Blueprint นี้ → Sprint 0 (harness + isolation) → Sprint 1 (Credit slice บน POC DB)
