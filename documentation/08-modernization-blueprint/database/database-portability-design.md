# Database Portability Design

> ออกแบบให้ business logic ไม่ผูกกับ database (ADR-011) เพื่อรองรับ POC = PostgreSQL / Production = Oracle

## 1. Architecture

```
┌────────────────────────────────────────────────────────────┐
│ domain (pure)                                              │
│   CreditLimit, CustomerId, Money, DomainEvent              │
└───────────────▲────────────────────────────────────────────┘
                │
┌───────────────┴────────────────────────────────────────────┐
│ application                                                │
│   CreditLimitService (use case)                            │
│   port: CreditLimitRepository, IdGenerator, Clock          │
│   port: UnitOfWork                                         │
└───────────────▲────────────────────────────────────────────┘
                │ implements
┌───────────────┴────────────────────────────────────────────┐
│ infrastructure                                             │
│   JpaCreditLimitRepository (Spring Data)                   │
│   ├─ SQL portable subset (default)                         │
│   └─ dialect adapters: PostgresDialect / OracleDialect     │
│   Flyway: db/migration/poc | db/migration/oracle           │
└────────────────────────────────────────────────────────────┘
```

## 2. Ports & Adapters (รายการ port ขั้นต่ำ)

| Port | หน้าที่ | Adapter ที่ต่างกันจริง |
|---|---|---|
| `Repository` ต่อ aggregate | CRUD/query | ปกติใช้ร่วม; ที่ต่าง: pagination, locking, upsert |
| `IdGenerator` | id ใหม่ | PG: sequence; Oracle: `SEQ.NEXTVAL` |
| `PageQuery` | pagination | `LIMIT/OFFSET` vs `OFFSET…FETCH` |
| `LockingRepository` | claim งาน | `SKIP LOCKED` vs fallback `NOWAIT` |
| `BatchWriter` | bulk insert | JDBC batch ทั้งคู่ |
| `SqlDialect` | ความต่างเล็กน้อย (boolean, empty string) | converter/`AttributeConverter` |

## 3. กฎการเขียนโค้ด

| กฎ | รายละเอียด |
|---|---|
| P1 | domain/application **ห้าม** import `java.sql`, `jakarta.persistence`, `org.hibernate` |
| P2 | ห้ามประกอบ SQL จาก input ผู้ใช้ (แก้ SEC-001/004 โดยราก) |
| P3 | native SQL ต้องอยู่ใน `infrastructure/**/native` + annotation `@Portable` หรือ `@OracleOnly` |
| P4 | `@OracleOnly` ต้องมี test ใน `oracle` profile และ fallback ที่ระบุ |
| P5 | ห้ามใช้ `''` เป็นค่าแทน null |
| P6 | เงินใช้ `BigDecimal` + `NUMBER(17,2)` (ตรง legacy) |
| P7 | เวลาเก็บ UTC + มี `Clock` port (ไม่เรียก `now()` ตรงใน domain) |
| P8 | ข้อความที่ผู้ใช้เห็นเก็บเป็น Unicode (`VARCHAR2(n CHAR)` ใน object ใหม่) |
| P9 | ห้าม `SELECT *` (RB-3) |
| P10 | ทุก query ที่มี `ORDER BY` ต้องระบุ `NULLS` behavior |

## 4. Dialect-specific adapters (ตัวอย่างเชิงออกแบบ — ยังไม่ implement)

| งาน | PostgreSQL | Oracle |
|---|---|---|
| Next id | `nextval('seq_x')` | `seq_x.NEXTVAL` |
| Page | `LIMIT ? OFFSET ?` | `OFFSET ? ROWS FETCH NEXT ? ROWS ONLY` |
| Claim job | `FOR UPDATE SKIP LOCKED` | `FOR UPDATE SKIP LOCKED` (12c+) / `FOR UPDATE NOWAIT` |
| Upsert | `INSERT … ON CONFLICT …` | `MERGE INTO … USING …` |
| Case-insensitive | `ILIKE` | `LOWER(col) LIKE LOWER(?)` |
| Boolean | `boolean` | `NUMBER(1)` + `AttributeConverter` |

> ทุก adapter ต้องมี test คู่กัน: `poc` profile (PG) และ `oracle` profile (sandbox)

## 5. Schema ownership & naming

| ประเด็น | กติกา |
|---|---|
| ตารางใหม่ | prefix ตาม module (ดู naming convention) เช่น `CRD_CREDIT_LIMIT` |
| ตาราง legacy | **ห้าม rename** — map ใน `@Table(name="CUSTOMER")` |
| คอลัมน์ legacy | map ตรงชื่อ (รวม typo `CURENT_BILL_AMOUNT`) — **ห้ามแก้ชื่อ** |
| View | ถ้าต้องมี view ใหม่ ใช้ prefix `V_` + อนุมัติ |

## 6. Testing strategy (portability)

| ระดับ | เครื่องมือ | รันบน |
|---|---|---|
| Unit | JUnit 5 + mocks | ไม่มี DB |
| Repository slice | `@DataJpaTest` + Testcontainers | **PG (ทุก PR)**, Oracle (nightly) |
| Integration | Testcontainers + Flyway | PG ทุก PR, Oracle nightly/sandbox |
| Compatibility | `oracle-compatibility-test-plan.md` | Oracle sandbox |
| Reconciliation | SQL diff script | หลัง cutover |

## 7. ตัวชี้วัดความสำเร็จ

| Metric | เป้า |
|---|---|
| จำนวน native query ที่ `@OracleOnly` | ≤ 5% ของ query ทั้งหมด |
| เวลาที่ใช้ migrate ไป Oracle (ต่อ module) | ≤ 3 วันทำการ |
| จำนวน bug ที่เกิดจาก dialect หลัง cutover | 0 Critical / ≤2 Major |
| SQL lint violations | 0 |
