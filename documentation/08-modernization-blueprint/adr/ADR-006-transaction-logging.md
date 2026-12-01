# ADR-006 (REVISED) — Transaction Logging: Principles Approved, Storage NOT Committed

| | |
|---|---|
| **Status** | APPROVED (หลักการแยก 5 ประเภท) / **storage technology = OPTIONS ONLY, ยังไม่อนุมัติ** |
| **Date** | 2026-12-01 (revised) |
| **Supersedes** | ADR-006 ฉบับเดิม (ซึ่งระบุ Oracle `AUD_BUSINESS_CHANGE` เป็นข้อสรุป) |
| **Related** | ADR-004, ADR-007, ADR-012 · `security/transaction-logging-architecture.md` |

---

## 1. หลักการที่อนุมัติแล้ว

| # | หลักการ |
|---|---|
| L-1 | **แยก 5 ประเภทอย่างชัดเจน** — business audit / integration log / application log / security event / distributed trace |
| L-2 | Business audit ต้องตอบได้: ใคร (actor) ทำอะไร กับ entity ใด จากค่าใดเป็นค่าใด เมื่อไร จาก request ใด |
| L-3 | Application log ต้องเป็น structured และ **ห้ามมี credential/PII เต็ม** |
| L-4 | Security event ต้องแยกจาก application log และต้อง immutable ต่อผู้ใช้ทั่วไป |
| L-5 | Trace ต้องมี correlation id ที่ไหลจาก API → worker → external call |
| L-6 | Audit ของ business change ต้อง **ไม่ขึ้นกับความสำเร็จของ logging pipeline** (ถ้า sink ล่ม ต้องไม่ทำให้ transaction ธุรกิจล้มเหลวโดยไม่ตั้งใจ — ต้องเลือก pattern อย่างชัดเจน) |
| L-7 | **ยังไม่ล็อก storage technology** — ต้องเลือกจากหลักฐาน (ปริมาณ, query pattern, retention, ops) |

## 2. สิ่งที่ "ยังไม่ตัดสิน" (และห้ามอ้างว่าตัดสินแล้ว)

- ❌ ไม่ได้ตัดสินว่า business audit เก็บใน Oracle
- ❌ ไม่ได้ตัดสินว่า integration log เก็บใน object storage
- ❌ ไม่ได้ตัดสินว่าใช้ OpenSearch/Loki/อื่น ๆ
- ✅ ตัดสินแล้วว่า **ต้องแยกชั้น** และ **ต้องมี schema ของแต่ละชั้น**

## 3. ทางเลือก storage ต่อชั้น (comparison, ยังไม่เลือก)

### 3.1 Business Audit (ต้อง immutable, query ได้, ผูกกับ transaction)

| Option | ข้อดี | ข้อเสีย | เหมาะเมื่อ |
|---|---|---|---|
| **Oracle table** (schema ใหม่, approved) | transactional (strong), query ด้วย SQL เดิม, backup เดียวกับข้อมูล | โตใน DB หลัก, ต้อง partition, ต้อง DDL approval | ต้อง strong consistency + ปริมาณปานกลาง |
| Oracle + outbox → external | ลดภาระ DB หลัก, ยัง strong ที่ outbox | ซับซ้อน 2 ขั้น, eventual ที่ปลายทาง | ปริมาณสูง + ต้องการ strong ในระบบ |
| PostgreSQL (metadata store) | query ง่าย, JSONB, ถูก | **ไม่ใช่ production DB** → ต้องมี infra เพิ่มใน production (ขัดหลัก "Oracle เดียว" ถ้าใช้ production) | เฉพาะ POC/dev |
| OpenSearch/Elasticsearch | ค้นหาเต็มรูปแบบ, scale | ไม่ transactional, ops หนัก, ต้องมี cluster | ค้นหา/สืบสวน เป็นหลัก |
| Object storage (immutable/WORM) | ถูก, immutable, retention ง่าย | query ช้า, ต้องมี index แยก | archival / legal hold |

### 3.2 Integration Log (ปริมาณสูง, payload ใหญ่, retention สั้น-กลาง)

| Option | ข้อดี | ข้อเสีย |
|---|---|---|
| Object storage + index (metadata ใน DB) | ถูก, เก็บ payload ดิบได้ | ต้องจัดการ lifecycle |
| OpenSearch | ค้นเร็ว, debug ง่าย | ops/coût สูง, ต้อง masking ก่อนส่ง |
| Oracle table (metadata only) | ง่าย, join กับข้อมูลได้ | อย่าเก็บ payload เต็มใน DB หลัก |

### 3.3 Application Log

| Option | หมายเหตุ |
|---|---|
| Loki | เบา, label-based, เหมาะ K8s, ราคาต่ำ |
| OpenSearch | query ยืดหยุ่นกว่า, หนักกว่า |
| SaaS log platform | ต้องตรวจ data residency/PDPA ก่อน |

### 3.4 Security Events

| Option | หมายเหตุ |
|---|---|
| SIEM องค์กร (ถ้ามี — ISM) | แนะนำถ้ามีอยู่แล้ว |
| OpenSearch แยก index + immutable policy | ทางเลือก |
| Oracle table แยก + append-only grant | ทางเลือกเมื่อไม่มี SIEM |

### 3.5 Distributed Trace

| Option | หมายเหตุ |
|---|---|
| OTel → Tempo/Jaeger | มาตรฐาน, sampling |
| OTel → SaaS APM | ต้องตรวจ policy |

## 4. เกณฑ์การตัดสิน (Decision Criteria)

| เกณฑ์ | น้ำหนัก |
|---|---|
| Throughput ที่ต้องรองรับ (events/day) | สูง — ต้องวัดก่อน (CLR-018) |
| Query pattern (ตาม entity / ตาม actor / full-text) | สูง |
| Retention + legal hold | สูง |
| Storage growth (คำนวณจาก payload size จริง) | สูง |
| Masking/PII | สูง (PDPA) |
| Access control / immutability | สูง |
| HA + backup/restore | กลาง |
| Operational complexity (ทีม ops มีคนดูแลหรือไม่) | สูง |
| Cost (3 ปี) | กลาง |

> **ห้ามเลือกก่อนมีตัวเลข** — benchmark/ประมาณการ ต้องอยู่ใน Phase 0–1 และบันทึกเป็น ADR ใหม่ (หรือ revise ADR-006) พร้อมหลักฐาน

## 4.1 Scoring matrix (เกณฑ์ × ทางเลือก)

> ให้คะแนน 1–5 (5 = ดีที่สุด) — **เป็น preliminary** ต้องยืนยันด้วยตัวเลขจริง (CLR-018/019)

| เกณฑ์ | Oracle table | Oracle+outbox | PostgreSQL | OpenSearch | Loki | Object storage |
|---|---|---|---|---|---|---|
| Throughput | 3 | 4 | 4 | 5 | 4 | 5 |
| Query (ตาม entity/actor) | 5 | 4 | 5 | 5 | 2 | 1 |
| Query (full-text) | 1 | 1 | 2 | 5 | 3 | 1 |
| Retention/archival | 3 | 3 | 3 | 3 | 2 | 5 |
| Storage growth (ต้นทุน) | 2 | 2 | 4 | 2 | 4 | 5 |
| Masking/PII | 4 | 4 | 4 | 3 | 4 | 4 |
| Access control | 5 | 5 | 4 | 3 | 3 | 4 |
| Audit immutability | 3 | 3 | 2 | 3 | 1 | 5 |
| HA | 4 | 4 | 3 | 3 | 3 | 5 |
| Operational complexity | 4 | 3 | 3 | 1 | 3 | 4 |
| Cost (3 ปี) | 2 | 2 | 3 | 2 | 4 | 5 |

**ข้อสังเกต:** ไม่มีทางเลือกใดชนะทุกเกณฑ์ — จึงต้องแยกการตัดสินต่อชั้น
(เช่น business audit อาจเป็น Oracle table + partition, application log เป็น Loki, trace เป็น Tempo/SaaS)

> **ห้ามใช้ตารางนี้แทน benchmark** — ใช้เป็นกรอบคำถามและบันทึกเหตุผล

## 5. Interim pattern ที่อนุญาตให้ใช้ระหว่างยังไม่ตัดสิน

| Pattern | ใช้ได้กับ | หมายเหตุ |
|---|---|---|
| Append-only table (POC DB) | POC | เก็บ schema กลาง ๆ ที่ map ได้ทั้ง PG/Oracle |
| Structured JSON log | app log | มาตรฐานเดียวกันทุก env |
| OTel SDK | trace | ไม่ผูก vendor |

**ห้าม:** ผูก schema ของ audit กับ feature เฉพาะของ engine ใดengine หนึ่ง โดยไม่มี adapter

## 6. Consequences

- POC ต้อง implement **audit port** (`AuditSink`) ที่สลับ implementation ได้
- ต้องมี retention/masking policy ก่อน go-live (CLR-019/022)
- การเลือก storage จะกลายเป็น ADR ใหม่ (ADR-016 เป็นต้นไป) — ไม่ใช่การแก้ ADR นี้เงียบ ๆ
