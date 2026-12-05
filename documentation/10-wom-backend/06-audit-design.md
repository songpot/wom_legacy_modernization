# 10.6 — Audit Design (implemented)

## 1. หลักการ

- audit ถูกเขียน **ใน transaction เดียวกับ mutation** (`AuditService.record` เป็น
  `@Transactional` และถูกเรียกราว ๆ จาก service ที่เป็น transaction เดียวกัน)
  → ถ้า mutation rollback, audit ที่อ้างว่าสำเร็จจะไม่ถูกบันทึก
- เก็บ **before/after แบบข้อความสั้น** ไม่เก็บ JSON/secret/รหัสผ่าน
- `correlationId` มาจาก MDC ของ request (ถ้าไม่มีจะสร้าง UUID เพื่อไม่ให้ค่าว่าง)
- ตารางแยกจาก application log (ADR-006) และ portable ไป Oracle (ไม่มี JSONB)

## 2. ตาราง `audit.audit_entry`

| คอลัมน์ | ความหมาย |
|---|---|
| `audit_id` | identity PK |
| `occurred_at` | `TIMESTAMP(3) WITH TIME ZONE` |
| `actor_subject` | OIDC `sub` (ว่างใน POC dev key) |
| `actor_login` | login ของ actor (POC: `admin`) |
| `action` | `CREATE`, `UPDATE`, `SOFT_DELETE`, `PASSWORD_CHANGE`, `PLACEHOLDER_ACTION`, `IMPORT` |
| `module` | `basedata`, `security`, `event` |
| `resource_type` | `ReferenceType`, `ReferenceCode`, `Profile`, `ProfileMenuPermission`, `Menu`, `User`, `NormalisedEvent` |
| `resource_id` | id หรือ `<profileId>/<menuId>` |
| `outcome` | `SUCCESS`, `FAILURE`, `PLACEHOLDER` (CHECK constraint) |
| `correlation_id` | ใช้ตาม request |
| `before_value` / `after_value` | `VARCHAR(4000)` ข้อความ |

index: `occurred_at`, (`module`,`resource_type`,`resource_id`), (`actor_login`,`occurred_at`)

## 3. สิ่งที่ถูก audit ในปัจจุบัน

| Use case | action | module / resource | before → after |
|---|---|---|---|
| Reference Type create | `CREATE` | basedata / ReferenceType | null → `label=…, abbreviation=…` |
| Reference Type update | `UPDATE` | basedata / ReferenceType | ค่าเดิม → ค่าใหม่ |
| Reference Type delete (ลบจริงเมื่อไม่มี code อ้าง) | `SOFT_DELETE` | basedata / ReferenceType | ค่าเดิม → `deleted` |
| Reference Code create/update | `CREATE` / `UPDATE` | basedata / ReferenceCode | ค่าเดิม/ใหม่ |
| Reference Code delete (= disable `valid_ind_code=0`) | `SOFT_DELETE` | basedata / ReferenceCode | ค่าเดิม → `disabled` |
| Profile create/update | `CREATE` / `UPDATE` | security / Profile | ค่าเดิม/ใหม่ |
| Profile role assign | `UPDATE` | security / ProfileMenuPermission | null → `permissions=VIEW,UPDATE` |
| Profile role revoke | `SOFT_DELETE` | security / ProfileMenuPermission | `granted` → `revoked` |
| Menu create/update/delete | `CREATE` / `UPDATE` / `SOFT_DELETE` | security / Menu | ค่าเดิม/ใหม่ |
| User create/update | `CREATE` / `UPDATE` | security / User | ค่าเดิม/ใหม่ |
| User change password | `PASSWORD_CHANGE` | security / User | `login=…` → `passwordHash=BCrypt (value not recorded)` |
| Event placeholder action | `PLACEHOLDER_ACTION` | event / NormalisedEvent | `eventClass=…` → `action=… (placeholder, no state change)` |

> ชื่อ action `SOFT_DELETE` ถูกใช้กับทั้งกรณี soft (reference code) และ hard delete ที่
> ผ่านการตรวจ referential ก่อน (reference type, menu) — ดู **BACKEND-CLR-08**

## 4. สิ่งที่ **ยังไม่** ทำ

- ยังไม่มี audit viewer/endpoint (ตารางมีไว้ตรวจด้วย SQL)
- ยังไม่เก็บ `FAILURE` (เช่น validation error) — เก็บเฉพาะ placeholder ที่ถูกปฏิเสธ
  และ mutation ที่สำเร็จ
- ยังไม่มี retention/partition/export ไปยัง SIEM (ตาม ADR-006 ยังเป็นข้อเสนอ)
- ยังไม่มีการ audit การเปลี่ยนสิทธิ์ของผู้ใช้เอง (ผู้ใช้แก้ profile ของตัวเองได้ถ้ามีสิทธิ์
  บนเมนู User — ต้องยืนยัน business rule, BACKEND-CLR-09)

## 5. ตรวจสอบด้วย SQL (ตัวอย่าง)

```sql
SELECT occurred_at, actor_login, action, module, resource_type, resource_id, outcome
FROM audit.audit_entry
ORDER BY occurred_at DESC
LIMIT 20;

SELECT * FROM audit.audit_entry WHERE outcome = 'PLACEHOLDER' ORDER BY occurred_at DESC;
```
