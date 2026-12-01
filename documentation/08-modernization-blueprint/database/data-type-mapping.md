# Data Type Mapping (Legacy Oracle ↔ Domain ↔ PostgreSQL POC)

> ใช้ mapping นี้ตอนสร้าง entity/JPA และตอน validate schema
> **Legacy types อ้างจาก dump จริง** (`06-database/01`)

## 1. Legacy → Domain → POC → Oracle (new objects)

| Legacy (Oracle) | ตัวอย่างคอลัมน์ | Domain (Java) | PostgreSQL | Oracle (ใหม่) | หมายเหตุ |
|---|---|---|---|---|---|
| `NUMBER(11,0)` | `CUSTOMER.ID`, `*_ID` | `Long` (หรือ `int` ถ้าแน่ใจ) | `bigint` | `NUMBER(11,0)` | id จาก sequence; อย่าใช้ `int` (เพดาน 2.1e9) |
| `NUMBER(1,0)` | `SUPERUSER_IND_CODE`, `STATUS_CODE` | `boolean` / enum | `boolean` / `smallint` | `NUMBER(1,0)` | ต้องมี converter |
| `NUMBER(17,2)` | เงิน (`AMOUNT`, `CREDIT_LIMIT`) | `BigDecimal` | `numeric(17,2)` | `NUMBER(17,2)` | **ห้ามใช้ double** |
| `NUMBER(13,2)` | `FILE_RECORD_NR` | `BigDecimal`/`Long` | `numeric(13,2)` | `NUMBER(13,2)` | ตรวจ semantics (เป็นเลขลำดับ ไม่ใช่เงิน) |
| `NUMBER(18,2)` | `SUB_CREDIT_LIMIT.AMOUNT` | `BigDecimal` | `numeric(18,2)` | `NUMBER(18,2)` | — |
| `VARCHAR2(n BYTE)` | `OPERATOR_LOGIN_NAME(44)`, `ATTACH_NAME(255)` | `String` | `varchar(n)` | `VARCHAR2(n CHAR)` (ใหม่) | ⚠️ ข้อความไทย 3 bytes/char |
| `VARCHAR2(n CHAR)` | — | `String` | `varchar(n)` | `VARCHAR2(n CHAR)` | ปลอดภัยต่อภาษาไทย |
| `DATE` | `LAST_MODIFIED`, `BILLED_DATE` | `LocalDate` / `Instant` | `date`/`timestamptz` | `DATE` / `TIMESTAMP` | Oracle `DATE` มีเวลา! ต้องแยกความหมาย |
| `TIMESTAMP` | (ถ้ามี) | `Instant` | `timestamptz` | `TIMESTAMP WITH TIME ZONE` | เก็บ UTC |
| `CLOB` | — | `String` | `text` | `CLOB` | หลีกเลี่ยงใน list query |
| `BLOB` | (แนบไฟล์) | `byte[]`/`InputStream` | `bytea` | `BLOB` | ไฟล์ → object storage (ADR-009) |
| ไม่มี (legacy) | `boolean` | `Boolean` | `boolean` | `NUMBER(1,0)` | object ใหม่เท่านั้น |

## 2. กฎการแปลงที่สำคัญ

| # | กฎ | เหตุผล |
|---|---|---|
| DT-1 | เงินใช้ `BigDecimal` + `NUMBER(17,2)` | ตรง legacy; หลีกเลี่ยง floating error |
| DT-2 | วันที่: แยก `LocalDate` (ไม่มีเวลา) กับ `Instant` (มีเวลา) | Oracle `DATE` เก็บเวลาได้ → ตีความผิด = bug |
| DT-3 | ข้อความใหม่ใช้ `CHAR` semantics | ภาษาไทย 3 bytes/char |
| DT-4 | ห้าม `Boolean` ในตาราง legacy | legacy ใช้ `NUMBER(1)` |
| DT-5 | Timestamp ทั้งระบบเป็น UTC + แสดงผลตาม timezone ผู้ใช้ | legacy ใช้ server time (UNKNOWN) |
| DT-6 | `NUMBER` ที่ไม่ระบุ scale → ตรวจก่อน map | อาจเป็นเลขลำดับ/เงิน |
| DT-7 | ห้าม `TEXT`/`CLOB` ในคอลัมน์ที่ใช้ WHERE บ่อย | performance |
| DT-8 | Enum ในโค้ด map เป็น `VARCHAR2(20)` ใน object ใหม่ (ไม่ใช้ `NUMBER`) | อ่านง่าย, ไม่ต้อง lookup |

## 3. ตัวอย่าง Entity (เชิงออกแบบ — ยังไม่ implement)

```java
@Entity @Table(name = "CUSTOMER")      // legacy table: ห้าม rename
public class CustomerEntity {
    @Id @Column(name = "ID") private Long id;
    @Column(name = "CUSTOMER_NAME") private String customerName;
    @Column(name = "CURENT_BILL_AMOUNT", precision = 17, scale = 2) private BigDecimal currentBillAmount; // typo ตาม schema
    @Column(name = "AUTO_CREDIT_LIMIT", precision = 17, scale = 2) private BigDecimal autoCreditLimit;
    @Column(name = "CREDIT_LIMIT_TYPE") private Integer creditLimitType;   // ความหมาย = CLR-003
    @Column(name = "CREDIT_START_DATE") private LocalDate creditStartDate;
    @Column(name = "LAST_MODIFIED") private Instant lastModified;
}
```

> ⚠️ `CREDIT_LIMIT_TYPE` ยังไม่รู้ความหมาย → **ห้าม map เป็น enum** จนได้ CLR-003

## 4. Validation ที่ต้องมี (แทน client-side ของ legacy)

| Field | Rule (ข้อเสนอ — รออนุมัติ) | ที่มา |
|---|---|---|
| credit limits | `>= 0`, scale ≤ 2, ≤ ขีดจำกัดธุรกิจ (CLR-001) | schema + CLR |
| dates | `start <= end` | `CREDIT_START_DATE/END_DATE` |
| MSISDN | digits, length ตาม network (CLR) | `NORMALISED_EVENT` |
| attachment | allowlist MIME/extension + size limit | SEC-010 |

> ค่าเพดาน/รูปแบบที่แน่นอนต้องรอ Business Owner — ห้ามกำหนดเอง
