# Table-to-Module Ownership Matrix (PRELIMINARY)

> ⚠️ **PRELIMINARY** — ต้องยืนยันกับ Business Owner และ DBA (CLR-015)
> ตารางทั้งหมดมาจาก dump (29 ตาราง) — ตารางที่ไม่มีหลักฐานถูกทำเครื่องหมาย

## 1. สถานะ Ownership (ADR-009)

| สถานะ | ความหมาย |
|---|---|
| `LEGACY` | legacy เขียนเท่านั้น; ระบบใหม่อ่านได้ (read-only) |
| `SHARED-READ` | legacy เขียน; ระบบใหม่อ่าน (มี read model) |
| `TRANSITION` | อยู่ระหว่าง cutover (timebox + mechanism อนุมัติ) |
| `NEW` | ระบบใหม่เขียน; legacy ห้ามเขียน |
| `REFERENCE` | ระบบใหม่ดูแลข้อมูลอ้างอิง, legacy อ่าน |

## 2. Matrix (โดย module เป้าหมาย)

| # | Table | Legacy writer (ปัจจุบัน) | Target owner (module) | สถานะ Phase 2 | หมายเหตุ |
|---|---|---|---|---|---|
| 1 | `ATLANTA_OPERATOR` | PHP (`user.php`) | `iam` | `LEGACY` → `TRANSITION` | ต้อง map `sub` → `ATLANTA_OPERATOR_ID` |
| 2 | `ATLANTA_PROFILE` | PHP | `iam` | `LEGACY` | |
| 3 | `ATLANTA_GROUP` | **ไม่มีใน dump** | `iam` | `UNKNOWN` | UNK-017 |
| 4 | `MENU` | PHP (`menu.php`) | `iam` | `LEGACY` → `REFERENCE` | |
| 5 | `PROFILE_MENU` | PHP | `iam` | `LEGACY` | |
| 6 | `EMP` | PHP | `customer` | `LEGACY` | |
| 7 | `CUSTOMER` | PHP (`credit.php` → `execData`) | `credit` + `customer` | **`TRANSITION`** | **ต้องแยกเจ้าของให้ชัด (credit เขียนวงเงิน, customer เขียนข้อมูล) → CLR-032** |
| 8 | `CUSTOMER_NODE_TYPE` | PHP | `customer` | `REFERENCE` | |
| 9 | `CREDIT_SEARCH` | PHP | `credit` | `LEGACY` → `TRANSITION` | |
| 10 | `CREDIT_HISTORY` | PHP (ไม่ยืนยัน writer) | `credit` | `LEGACY` → `TRANSITION` | REQ-CR-004 NC |
| 11 | `SUB_CREDIT_LIMIT` | PHP/Java (?) | `credit` | `LEGACY` | CLR-005 |
| 12 | `SERVICE_TYPE` | PHP | `customer` | `REFERENCE` | |
| 13 | `PRODUCT_HISTORY` | Java (`WoUtil`?) | `customer` | `LEGACY` | writer ไม่ยืนยัน |
| 14 | `PAYMENT` | PHP | `payment` | `LEGACY` | CLR-009 |
| 15 | `PAYMENT_BATCH` | PHP | `payment` | `LEGACY` | |
| 16 | `PAYMENT_TYPE` | PHP | `payment` | `REFERENCE` | |
| 17 | `REFERENCE_CODE` | PHP | `customer` | `REFERENCE` | |
| 18 | `REFERENCE_TYPE` | PHP | `customer` | `REFERENCE` | |
| 19 | `SEQ` | PHP (`getsequence.php`) | `LEGACY` (infra) | `LEGACY` (freeze) | ระบบใหม่ใช้ Oracle SEQUENCE ของตัวเอง |
| 20 | `NORMALISED_EVENT` | **Java** (`InsertEvent`) + PHP (?) | `order`/`event` | **`LEGACY`** | **ห้ามระบบใหม่เขียนจนกว่าจะ cutover worker** |
| 21 | `NORMALISED_EVENT_TEMP` | Java | `order` | `LEGACY` | |
| 22 | `NORMALISED_EVENT_1479` | Java (?) | `order` | `LEGACY` | partition-by-copy |
| 23 | `NORMALISED_EVENT_1481` | Java (?) | `order` | `LEGACY` | |
| 24 | `NORMALISED_EVENT_1481_2` | Java (?) | `order` | `LEGACY` | |
| 25 | `BULK_LOAD` | PHP | `customer` | `LEGACY` | CLR-011 |
| 26 | `BULK_LOAD_COLUMN` | PHP | `customer` | `LEGACY` | |
| 27 | `BULK_LOAD_FILE` | PHP | `customer` | `LEGACY` | |
| 28 | `ATTACH_HISTORY` | PHP | `attachment` | `LEGACY` → `TRANSITION` | polymorphic (ไม่มี FK) |
| 29 | `HLR_VALIDITY` | Java (?) | `integration` | `LEGACY` | |
| — | `TOAD_PLAN_TABLE` | (tool) | — | **ไม่ใช่ของแอป** | ควรแยกออกจาก scope |

## 3. ตารางใหม่ที่เสนอ (NEW — ต้องอนุมัติ C1)

| Table | Module | วัตถุประสงค์ | อ้างอิง |
|---|---|---|---|
| `INT_CONFIG`, `INT_CONFIG_VERSION`, `INT_CONFIG_APPROVAL`, `INT_CONFIG_ACTIVATION` | `integration` | integration config + version/approval | ADR-008 |
| `ORD_OUTBOX` | `order` | transactional outbox (interim ของ ADR-005) | ADR-005/009 |
| `AUD_BUSINESS_CHANGE` | cross-cutting | business audit L1 | ADR-006 |
| `SEC_EVENT` | `iam` | security events L4 | ADR-006 |
| `IAM_OPERATOR_MAP` | `iam` | OIDC `sub` ↔ operator | ADR-007 |
| `CRD_IDEMPOTENCY` | `credit` | idempotency keys | ADR-009 §5 |

> ทุกตารางใหม่ = **Class C1** → ต้องผ่าน `oracle-schema-change-approval-process.md`

## 4. Business-operation ownership

| Operation | Legacy owner | New owner (target) | Cutover strategy |
|---|---|---|---|
| Login / session | PHP | `iam` (IdP) | parallel identity, flag switch |
| Credit search | PHP | `credit` | shadow read → switch |
| Credit update | PHP (`execData`) | `credit` | **ห้าม dual write** — switch + lock legacy |
| Payment record | PHP | `payment` | switch ทีละ batch type |
| Event ingestion | Java (`Bpm`… ไม่ใช่) | `order` | new endpoint + legacy poller off |
| Event processing | Java (workers) | `order` worker | **owner เดียวต่อ type** (CLR-006) |
| Attachment | PHP | `attachment` | dual-read (ไฟล์เก่า+ใหม่) |
| Menu/permission | PHP | `iam` | switch |

## 5. กฎการอ่าน/เขียน (บังคับ)

| Rule | รายละเอียด |
|---|---|
| W-1 | ระบบใหม่ใช้ DB user แยก (`APP_WOM_NEW`) ที่มีสิทธิ์เฉพาะตาราง `NEW`/`REFERENCE` + SELECT บน `LEGACY` |
| W-2 | ห้ามเขียน `LEGACY` โดยตรง — ถ้าจำเป็นต้องเปลี่ยน legacy → ผ่าน API ของ legacy |
| W-3 | `TRANSITION` ต้องมี timebox + reconciliation รายวัน |
| W-4 | ทุกการเปลี่ยนสถานะใน matrix ต้องมี approval + อัปเดตเอกสาร |
