# POC Database Evaluation

> เป้าหมาย: เลือก DB สำหรับ **POC ที่ไม่เชื่อมต่อ Legacy Oracle** (ADR-004)
> เกณฑ์หลัก: **development simplicity** และ **migration feasibility ไป Oracle**

## 1. ข้อกำหนดของ POC DB (บังคับ)

| # | ข้อกำหนด |
|---|---|
| 1 | รันใน container ได้ 100% offline (local dev/CI) |
| 2 | ไม่ต้องพึ่ง license/credential ของ Oracle |
| 3 | รองรับ SQL standard ที่ใกล้ Oracle (transaction, constraint, sequence, view) |
| 4 | มี Spring Boot / JPA dialect ที่ mature |
| 5 | มี Testcontainers support |
| 6 | ไม่ดึงให้ใช้ feature ที่ไม่มีใน Oracle (ต้องมีวินัย + lint) |

## 2. ตัวเลือกที่ประเมิน

| DB | Dev simplicity | Oracle similarity | Ecosystem | Conclusion |
|---|---|---|---|---|
| **PostgreSQL 16/17** | ⭐⭐⭐⭐⭐ (container, Testcontainers, tooling) | ⭐⭐⭐⭐ (standard SQL, MVCC, `FOR UPDATE`, sequence, view, partial index) | ⭐⭐⭐⭐⭐ | **แนะนำ** |
| MySQL 8 / MariaDB | ⭐⭐⭐⭐⭐ | ⭐⭐⭐ (syntax/transaction ต่างกว่า, `LIMIT` เด่น) | ⭐⭐⭐⭐ | ทางเลือก |
| SQL Server | ⭐⭐⭐ | ⭐⭐⭐⭐ (T-SQL ใกล้ PL/SQL บางส่วน, MERGE) | ⭐⭐⭐ | license/complexity |
| H2 (in-memory) | ⭐⭐⭐⭐⭐ | ⭐⭐ (dialect ไม่ตรง, ใช้แทน production-like ไม่ได้) | ⭐⭐⭐ | **เฉพาะ unit test** |
| Oracle XE / Free (container) | ⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐ | ใช้เป็น **compatibility sandbox** เท่านั้น (ไม่ใช่ POC DB หลัก ตาม ADR-004) |

> หมายเหตุ: การใช้ Oracle container เป็น **sandbox สำหรับ compatibility test** ไม่ขัด ADR-004 (ซึ่งห้ามเชื่อมต่อ **Legacy Oracle** และกำหนดว่า POC หลักต้องใช้เทคโนโลยีอื่น) — แต่ต้องได้รับการยืนยันจาก Architecture (CLR-031 ที่เสนอ)

## 3. คะแนนถ่วงน้ำหนัก

| เกณฑ์ | น้ำหนัก | PG | MySQL | SQL Server |
|---|---|---|---|---|
| Development simplicity | 35% | 5 | 5 | 3 |
| Migration feasibility → Oracle | 35% | 4 | 3 | 4 |
| Ecosystem (Spring Boot 4.2/Testcontainers/tools) | 20% | 5 | 4 | 3 |
| Operational cost (dev/CI) | 10% | 5 | 5 | 2 |
| **รวม** | 100% | **4.65** | **4.15** | **3.15** |

## 4. ข้อเสนอ

**POC DB = PostgreSQL 16 หรือ 17** (ล็อก minor ใน `docker-compose`/Testcontainers image tag เพื่อ reproducibility)

### เหตุผล
1. container-first → ตรงข้อกำหนด POC isolation
2. SQL semantics ใกล้ Oracle มากกว่าอย่างมีนัยสำคัญ (transaction, constraint, `FOR UPDATE`, window function, sequence)
3. Testcontainers + Spring Boot integration ดีที่สุด → ลดเวลา setup
4. ไม่มี license risk

### ข้อควรระวัง (ต้องบังคับด้วย lint/review)

| ห้ามใช้ใน shared code | เหตุผล |
|---|---|
| `ON CONFLICT … DO UPDATE` | Oracle ใช้ `MERGE` |
| `RETURNING` | Oracle ต้อง `RETURNING INTO` (ต่างบริบท) |
| `SERIAL` / `IDENTITY` behavior | Oracle ใช้ `SEQUENCE` + trigger/identity (12c+) |
| `JSONB`, `ARRAY`, `ENUM` | ไม่มีใน Oracle (หรือต่างกันมาก) |
| `LIMIT/OFFSET` | Oracle 12c+ ใช้ `FETCH FIRST n ROWS` |
| `ILIKE`, `::` cast | ไม่มีใน Oracle |
| `BOOLEAN` column | Oracle ใช้ `NUMBER(1)` (ก่อน 23c) |

## 5. เกณฑ์ที่ต้องวัดจริงก่อน finalize (Sprint 0)

| # | การวัด | เกณฑ์ผ่าน |
|---|---|---|
| 1 | เวลา setup dev environment ใหม่ | ≤ 30 นาที (จาก clone → test ผ่าน) |
| 2 | Seed data ตัวแทน (synthetic) | ≥ 100k rows ในตารางหลัก |
| 3 | Query สำคัญ 10 รายการรันได้ทั้ง PG (ต้อง rewrite น้อย) | ≤ 2 รายการต้องใช้ native |
| 4 | Testcontainers startup | ≤ 15 วินาที |

## 6. ผลที่ต้องบันทึก

- เวอร์ชันที่ล็อก + image digest
- ผลทดลอง 3 ข้อใน §5
- ถ้าเปลี่ยนจาก PostgreSQL → **ต้องมี ADR ใหม่** (ห้ามเปลี่ยนเงียบ)
