# Oracle Object Naming Convention (New Objects Only)

> ใช้กับ **object ใหม่** เท่านั้น — object เดิม (`CUSTOMER`, `PAYMENT`, `NORMALISED_EVENT`, …) **ห้าม rename**

## 1. ข้อจำกัดของ Oracle

| ข้อจำกัด | ค่า |
|---|---|
| ความยาวชื่อ object (12.2 โดยทั่วไป) | 128 bytes (extended names) — แต่ **legacy ใช้ 30** → ใช้ ≤30 เพื่อความเข้ากันได้ |
| Reserved words | `SIZE`, `LEVEL`, `DATE`, `NUMBER`, `COMMENT`, `ACCESS`, `AUDIT`, `RESOURCE`, `SESSION`, … |
| Case | unquoted → UPPERCASE |
| ตัวอักษร | `A-Z`, `0-9`, `_` (ห้ามขึ้นต้นด้วยตัวเลข) |

## 2. Prefix ตาม Module

| Module | Prefix | ตัวอย่าง |
|---|---|---|
| Credit | `CRD_` | `CRD_LIMIT_AUDIT` |
| Customer | `CUS_` | `CUS_PROFILE_EXT` |
| Payment | `PAY_` | `PAY_RECON_LOG` |
| Order/Event | `ORD_` | `ORD_OUTBOX` |
| Attachment | `ATT_` | `ATT_OBJECT_REF` |
| Integration | `INT_` | `INT_CONFIG`, `INT_CONFIG_VERSION` |
| IAM | `IAM_` | `IAM_OPERATOR_MAP` |
| Audit (L1) | `AUD_` | `AUD_BUSINESS_CHANGE` |
| Security events (L4) | `SEC_` | `SEC_EVENT` |
| Trace/metadata | `SYSX_` | `SYSX_SCHEMA_VERSION` |

## 3. รูปแบบชื่อ

| ชนิด object | รูปแบบ | ตัวอย่าง |
|---|---|---|
| Table | `<PREFIX>_<ENTITY>` | `INT_CONFIG_VERSION` |
| Column (new) | `<snake_case>` ไม่ต้องมี prefix | `config_key`, `activated_at` |
| Primary key | `PK_<TABLE>` | `PK_INT_CONFIG` |
| Unique | `UK_<TABLE>_<COLS>` | `UK_INT_CONFIG_ENV_KEY` |
| Foreign key | `FK_<CHILD>_<PARENT>` | `FK_INT_CONFIG_VER_CONFIG` |
| Check | `CK_<TABLE>_<RULE>` | `CK_INT_CONFIG_STATUS` |
| Index | `IX_<TABLE>_<COLS>` | `IX_ORD_OUTBOX_STATUS_TS` |
| Sequence | `SQ_<TABLE>` | `SQ_ORD_OUTBOX` |
| View | `V_<MODULE>_<PURPOSE>` | `V_CRD_LIMIT_ACTIVE` |
| Trigger | `TRG_<TABLE>_<ACTION>` | `TRG_AUD_BUSINESS_CHANGE_BI` |
| Package/Procedure | `PKG_<MODULE>`, `PRC_<ACTION>` | `PRC_ORD_RELAY` |

> ⚠️ ชื่อ constraint ที่ตั้งเองต้อง ≤30 ตัวอักษร เพื่อไม่ชนกับ limit ของ legacy tooling

## 4. คอลัมน์มาตรฐาน (ทุกตารางใหม่)

| Column | Type | กฎ |
|---|---|---|
| `ID` | `NUMBER(19,0)` | PK, จาก `SQ_<TABLE>` |
| `CREATED_AT` | `TIMESTAMP WITH TIME ZONE` | NOT NULL, UTC |
| `CREATED_BY` | `VARCHAR2(64 CHAR)` | operator/subject id |
| `UPDATED_AT` | `TIMESTAMP WITH TIME ZONE` | nullable |
| `UPDATED_BY` | `VARCHAR2(64 CHAR)` | nullable |
| `VERSION` | `NUMBER(11,0)` | optimistic lock (default 0) |
| `STATUS` | `VARCHAR2(20 CHAR)` | enum-as-string |

## 5. กฎเพิ่มเติม

| # | กฎ |
|---|---|
| N-1 | ใช้ `VARCHAR2(n CHAR)` สำหรับข้อความ (ภาษาไทย) |
| N-2 | ห้ามใช้ `DATE` สำหรับ timestamp ใหม่ → ใช้ `TIMESTAMP WITH TIME ZONE` |
| N-3 | เงินใช้ `NUMBER(17,2)` |
| N-4 | ทุกตารางใหม่ต้องมี `COMMENT ON TABLE/COLUMN` |
| N-5 | ห้ามใช้ชื่อที่ชนกับ reserved word |
| N-6 | ห้ามใช้ quoted identifier ที่มี case ผสม |
| N-7 | ทุก FK ใหม่ต้องมี index บนคอลัมน์ FK |
| N-8 | ชื่อต้องสื่อความหมาย ไม่ใช้ตัวย่อที่อ่านไม่ออก |

## 6. ตัวอย่าง DDL (เชิงออกแบบ — รออนุมัติ)

```sql
-- หมายเหตุ: ตัวอย่างสำหรับ review เท่านั้น ยังไม่รัน
CREATE TABLE "INT_CONFIG" (
  "ID"          NUMBER(19,0)            NOT NULL,
  "SYSTEM_CODE" VARCHAR2(40 CHAR)       NOT NULL,
  "ENV_CODE"    VARCHAR2(10 CHAR)       NOT NULL,
  "CONFIG_KEY"  VARCHAR2(120 CHAR)      NOT NULL,
  "STATUS"      VARCHAR2(20 CHAR)       NOT NULL,
  "CREATED_AT"  TIMESTAMP WITH TIME ZONE NOT NULL,
  "CREATED_BY"  VARCHAR2(64 CHAR)       NOT NULL,
  "VERSION"     NUMBER(11,0) DEFAULT 0  NOT NULL,
  CONSTRAINT "PK_INT_CONFIG" PRIMARY KEY ("ID"),
  CONSTRAINT "UK_INT_CONFIG_ENV_KEY" UNIQUE ("SYSTEM_CODE","ENV_CODE","CONFIG_KEY"),
  CONSTRAINT "CK_INT_CONFIG_STATUS" CHECK ("STATUS" IN ('DRAFT','PENDING','APPROVED','ACTIVE','RETIRED'))
);
CREATE SEQUENCE "SQ_INT_CONFIG" START WITH 1 INCREMENT BY 1 NOCACHE;
COMMENT ON TABLE "INT_CONFIG" IS 'Integration configuration identity (Phase 2)';
```
