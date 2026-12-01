# ADR-011 — Persistence Portability (Repository Abstraction + Flyway Profiles)

| | |
|---|---|
| **Status** | APPROVED |
| **Date** | 2026-12-01 |
| **Related** | ADR-001, ADR-004 · `database/database-portability-design.md` |

## Context

POC ใช้ PostgreSQL (ข้อเสนอ), Production ใช้ Oracle (ADR-004). ถ้า business logic ผูกกับ SQL/dialect จะทำให้:
- migrate ไม่ได้ หรือ migrate แล้วพัง
- ทดสอบบน POC ไม่มีค่าอะไร

## Decision

### 1. Layer separation

| Layer | อนุญาต | ห้าม |
|---|---|---|
| `domain` | pure Java, domain model, domain service | JPA, JDBC, SQL, Spring annotations ทาง persistence |
| `application` | use case orchestration, port interface (`Repository`, `UnitOfWork`) | SQL, dialect-specific code |
| `infrastructure` | JPA entity, Spring Data repository, native query, dialect adapter | business rules |
| `apps/*` | wiring, controller, consumer | query logic |

### 2. Repository abstraction

```java
// application port
public interface CreditLimitRepository {
    Optional<CreditLimit> findByCustomerId(CustomerId id);
    CreditLimit save(CreditLimit limit);
}
```
- implementation ต่อ database ถ้าจำเป็น (`PostgresCreditLimitRepository`, `OracleCreditLimitRepository`) **หรือ** ใช้ implementation เดียวที่ SQL เป็น portable subset
- **ห้าม** ให้ domain เห็น `Page`, `EntityManager`, `JdbcTemplate`

### 3. SQL policy

- ใช้ JPQL/Criteria เป็นหลัก
- native SQL อนุญาตเฉพาะใน `infrastructure` + ต้องมี:
  1. เหตุผลที่ documented (comment + ADR/PR)
  2. test ทั้งสอง profile หรือ explicit "Oracle-only" annotation + compatibility test
- **ห้าม** vendor-specific syntax ใน shared path: `ON CONFLICT`, `RETURNING` (PG), `SERIAL`, `JSONB`, `LIMIT/OFFSET` แบบดิบ, `::` cast, `ILIKE`

### 4. Pagination / Locking / Sequences abstractions

| Concern | Abstraction | PG | Oracle |
|---|---|---|---|
| Pagination | `PageRequest` → dialect | `LIMIT/OFFSET` | `OFFSET … FETCH` (12c+) |
| Locking | `LockMode` port | `FOR UPDATE SKIP LOCKED` | `FOR UPDATE SKIP LOCKED` (11g+ มีใน 12c) — ต้องทดสอบ |
| Sequence | `IdGenerator` port | sequence/identity | `SEQUENCE.NEXTVAL` |
| Upsert | `saveOrUpdate` port | `ON CONFLICT` (internal) | `MERGE` (internal) |
| Boolean | `boolean` mapping | native | `NUMBER(1)` conversion |

### 5. Migrations

| Profile | Location | ใช้เมื่อ |
|---|---|---|
| `poc` | `db/migration/poc` | dev/CI (PostgreSQL) |
| `oracle` | `db/migration/oracle` | production/Oracle sandbox |

- **ห้าม** `spring.jpa.hibernate.ddl-auto` เป็น `update/create` ในทุก environment ที่ไม่ใช่ test ชั่วคราว (`validate` ใน POC/prod)
- migration ทุกไฟล์ต้องมี rollback note
- Oracle migration ต้องผ่าน approval (ADR-004 §4)

### 6. Oracle compatibility testing early

สร้าง **SPIKE ใน Sprint 1** (ไม่รอท้ายโครงการ): query สำคัญ 10 รายการรันบน PG + Oracle sandbox เทียบค่า

## Consequences

**Positive:** ลด R-DB-01; POC มีความหมาย; เปลี่ยน DB ได้ในอนาคต
**Negative:** overhead ของ abstraction; performance อาจต่ำกว่า native (mitigate: benchmark + native ใน infrastructure เมื่อจำเป็น)

## Alternatives

| ทางเลือก | เหตุผล |
|---|---|
| ใช้ Oracle-only ตั้งแต่ต้น | ขัด ADR-004 (POC ต้องไม่แตะ Oracle) |
| ใช้ ORM เต็มรูปแบบไม่แตะ SQL | ทำไม่ได้ทุกกรณี (report/dashboard) |
| Query builder (jOOQ) | พิจารณาได้ แต่เพิ่ม dependency; ยังต้องมี dialect awareness |

## Verification

- ArchUnit: domain/application ไม่ import `jakarta.persistence`/`java.sql`
- CI: รัน integration test ทั้ง `poc` profile (และ `oracle` profile ใน nightly/sandbox)
- SQL lint: grep vendor-specific keywords ใน shared module
