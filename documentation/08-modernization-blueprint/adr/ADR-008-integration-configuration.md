# ADR-008 — Integration Configuration Management

| | |
|---|---|
| **Status** | APPROVED |
| **Date** | 2026-12-01 |
| **Related** | ADR-004, ADR-006, ADR-007 · `integration/integration-configuration-management.md` |

## Context

Legacy เก็บ config เป็น **ไฟล์ properties ใน web root** แล้วสลับ environment ด้วย `cp` script (`hlr_switch.sh`, `scg_switch.sh`) และ PHP เลือก env จาก IP address ของ server (SEC-005/006/007, CFG-04)

ผลคือ: credential รั่วได้, สลับ env ผิดได้, ไม่มีประวัติว่าใครเปลี่ยนอะไร, ไม่มี rollback, ไม่มี connection test

## Decision

ทำ **Integration Configuration Management ผ่าน UI** ที่มีคุณสมบัติครบ 8 ข้อ:

| # | ความสามารถ | ข้อกำหนด |
|---|---|---|
| 1 | UI-based management | CRUD ผ่าน Next.js (RBAC: เฉพาะ role `INTEGRATION_ADMIN`) |
| 2 | Configuration versioning | ทุกการบันทึกสร้าง version ใหม่ (immutable), เก็บ diff |
| 3 | Audit history | ใคร/เมื่อไร/เปลี่ยนอะไร/ทำไม (เชื่อม ADR-006 L1) |
| 4 | Approval workflow | `DRAFT → PENDING_APPROVAL → APPROVED → ACTIVE`; ผู้สร้าง ≠ ผู้อนุมัติ (maker-checker) |
| 5 | Environment-specific | `DEV/UAT/PROD` แยก record; ห้ามใช้ค่า PROD ใน DEV |
| 6 | Secret references | เก็บ **reference** (`vault://path#key`) ไม่เก็บ plaintext; resolve ที่ runtime |
| 7 | Connection testing | ปุ่มทดสอบ: DNS/TCP/TLS/handshake/auth (dry-run, read-only) |
| 8 | Rollback | activate version ก่อนหน้าได้ทันที; บันทึกว่าใคร rollback |

### Data model (ตารางใหม่ — ต้องอนุมัติ)

| Table | หมายเหตุ |
|---|---|
| `INTEGRATION_CONFIG` | identity: system, env, key, status |
| `INTEGRATION_CONFIG_VERSION` | version, value (non-secret), `secret_ref`, checksum, created_by/at |
| `INTEGRATION_CONFIG_APPROVAL` | approver, decision, comment, ts |
| `INTEGRATION_CONFIG_ACTIVATION` | env, version_id, activated_by/at, rollback_of |

> ทุกตารางเป็น **new objects ใน Oracle production** → ต้องผ่าน `database/oracle-schema-change-approval-process.md` (CLR-027)

### Runtime behavior

1. Worker/API โหลด config จาก cache ที่ผูกกับ `active version`
2. เปลี่ยน config → publish event → ทุก pod refresh (ไม่ต้อง restart)
3. ถ้า resolve secret ไม่ได้ → **fail closed** (ห้าม fallback ไปค่า default)
4. Connection test ต้องไม่เขียนข้อมูลปลายทาง

## Consequences

**Positive**
- ปิดช่องโหว่ secret ในไฟล์; มีประวัติ/อนุมัติ/rollback
- ลด human error จากการ `cp` ไฟล์ (CFG-04)
- ตรวจสอบได้ว่า PROD ใช้ config version ใด

**Negative / Risks**
- เพิ่มความซับซ้อน (workflow + cache invalidation)
- ถ้า secret store ล่ม → ระบบหยุด (mitigate: cache แบบเข้ารหัสใน memory + alert)
- ต้อง bootstrap: ค่าเริ่มต้นต้อง migrate จาก properties เดิม **ด้วยมือและตรวจสอบ** (ห้าม auto-import credential)

## Alternatives

| ทางเลือก | เหตุผล |
|---|---|
| คง properties ต่อ environment | ผิดข้อกำหนดเรื่อง secret/versioning |
| ใช้ Spring Cloud Config + Git | versioning ดี แต่ไม่มี approval workflow/connection test ในตัว; ใช้ Git เป็น backend ของ version ได้ภายหลัง |
| Config ใน DB แบบ plaintext | ขัดข้อกำหนด secret reference |

## Verification

- Test: maker-checker บังคับ (ผู้สร้างอนุมัติเองไม่ได้)
- Test: rollback คืนค่า active version ก่อนหน้า
- Test: secret ไม่ปรากฏใน API response/audit (mask)
- Test: connection test ล้มเหลว → ไม่เปลี่ยน active version
