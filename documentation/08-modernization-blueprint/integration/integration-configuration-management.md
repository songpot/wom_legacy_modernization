# Integration Configuration Management (Design)

> ใช้แทน `*.properties` + `*_switch.sh` ของ legacy (SEC-005/006/007, CFG-04)
> อ้าง ADR-008

## 1. ปัญหาเดิม → เป้าหมายใหม่

| Legacy | ปัญหา | เป้าหมาย |
|---|---|---|
| `HLR.properties`, `SCG.properties` ใน web root | รั่วได้ (SEC-006/007) | เก็บใน secret store, DB เก็บ reference |
| `cp` ไฟล์เพื่อสลับ env (`hlr_switch.sh`) | human error, ไม่มีประวัติ | เลือก env ใน UI, versioned |
| PHP เลือก env จาก IP | ย้ายเครื่อง = ผิด env | เลือกจาก config (profile) |
| ไม่มี rollback | กลับค่าเดิมไม่ได้ | rollback ไป version ที่ approved |
| ไม่มี connection test | รู้ปัญหาตอน production | ปุ่มทดสอบก่อน activate |

## 2. Data Model (ตารางใหม่ — C1 approval required)

```mermaid
erDiagram
    INT_CONFIG ||--o{ INT_CONFIG_VERSION : "has"
    INT_CONFIG ||--o{ INT_CONFIG_ACTIVATION : "activated"
    INT_CONFIG_VERSION ||--o{ INT_CONFIG_APPROVAL : "reviewed"
    INT_CONFIG_VERSION ||--o{ INT_CONFIG_ACTIVATION : "used_by"

    INT_CONFIG {
      number ID PK
      varchar SYSTEM_CODE
      varchar ENV_CODE
      varchar CONFIG_KEY
      varchar STATUS
    }
    INT_CONFIG_VERSION {
      number ID PK
      number CONFIG_ID FK
      number VERSION_NO
      varchar VALUE_PLAIN
      varchar SECRET_REF
      varchar CHECKSUM
      varchar CREATED_BY
    }
    INT_CONFIG_APPROVAL {
      number ID PK
      number VERSION_ID FK
      varchar APPROVER
      varchar DECISION
      varchar COMMENT_TXT
    }
    INT_CONFIG_ACTIVATION {
      number ID PK
      number VERSION_ID FK
      timestamp ACTIVATED_AT
      varchar ACTIVATED_BY
      boolean ROLLBACK_FLAG
    }
```

**กฎ:**
- `VALUE_PLAIN` ใช้เฉพาะค่าที่ไม่ลับ (host, port, timeout) — **ห้ามใส่ credential**
- ค่าลับ → `SECRET_REF` (เช่น `vault://kv/wom/cbs#password`)
- `CHECKSUM` = hash ของ effective value (ตรวจ tamper/เปรียบเทียบ env)

## 3. Lifecycle

```
DRAFT ──submit──▶ PENDING_APPROVAL ──approve──▶ APPROVED ──activate──▶ ACTIVE
   ▲                     │                                                  │
   └──── reject ─────────┘                            rollback ◀────────────┘
```

| กฎ | รายละเอียด |
|---|---|
| L-1 | ผู้สร้าง ≠ ผู้อนุมัติ (maker-checker บังคับ) |
| L-2 | Activate ต้องมี connection test ที่ผ่านภายใน 24 ชม. (หรือ explicit override + เหตุผล) |
| L-3 | 1 `(SYSTEM_CODE, ENV_CODE, CONFIG_KEY)` มี ACTIVE ได้ครั้งละ 1 version |
| L-4 | Rollback = activate version ก่อนหน้า (ไม่ลบประวัติ) |
| L-5 | PROD ต้องมี 2 ผู้อนุมัติ (four-eyes) |
| L-6 | Admin role: `INTEGRATION_ADMIN` + แยกสิทธิ์ต่อ env |

## 4. Runtime

| ประเด็น | ออกแบบ |
|---|---|
| การโหลด | cache ใน memory ต่อ pod, key = `(system, env, key)` → version+publish timestamp |
| การเปลี่ยน | publish event (outbox) → pod refresh (หรือ poll ทุก 60s เป็น fallback) |
| Secret resolve | ผ่าน `SecretResolver` port → Vault/K8s CSI; **cache แบบเข้ารหัสใน memory**, TTL สั้น |
| Fail closed | resolve ไม่ได้ → ปฏิเสธ operation (ห้าม fallback ค่า default) |
| Bootstrap | ค่าเริ่มต้นต้อง import ด้วยมือ + review (ห้าม auto จาก legacy properties) |
| Audit | ทุก create/approve/activate/rollback → L1 + L4 |

## 5. ตัวอย่างรายการ config (ต่อระบบ)

| System | Keys (ตัวอย่าง) | Secret? |
|---|---|---|
| HLR | `host`, `port`, `timeout`, `retry`, `udm.host` | `username`, `password` |
| CBS | `endpoint`, `namespace`, `connectTimeout` | `clientCert`, `clientKey` |
| SCG | `endpoint`, `fileDropPath` | `username`, `password` |
| SMS | `endpoint`, `sender` | `apiKey` |
| CRM | `notifyUrl`, `callbackAllowedIps` | `hmacSecret` |

## 6. Migration จาก legacy (manual, ตรวจสอบได้)

| ขั้น | รายละเอียด |
|---|---|
| 1 | DBA/ops export ค่า **ที่ไม่ลับ** จาก properties → CSV (ไม่รวม password) |
| 2 | Security สร้าง secret ใน vault ด้วยมือ |
| 3 | Admin สร้าง config เป็น DRAFT → PENDING → APPROVED → ACTIVE ต่อ env |
| 4 | Connection test ทุกตัว |
| 5 | เก็บ properties เดิมเป็น read-only archive (ไม่ลบจนจบ cutover) |
| 6 | ตรวจ checksum ว่า env ต่างกันตามที่ควร |

> ❗ห้าม auto-import credential จากไฟล์ legacy เข้าระบบใหม่ (ความเสี่ยงปนเปื้อน dev/prod)

## 7. Verification

- Test: สร้าง→อนุมัติ→activate→rollback ครบวงจร
- Test: ผู้สร้างอนุมัติเอง → 403
- Test: secret ไม่ปรากฏใน response/audit/log
- Test: connection test ล้มเหลว → activate ถูกบล็อก (หรือ override ต้องมีเหตุผล+audit)
- Test: PROD ต้องมี 2 approvers
