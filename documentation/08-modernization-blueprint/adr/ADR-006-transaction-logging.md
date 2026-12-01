# ADR-006 — Transaction Logging Architecture

| | |
|---|---|
| **Status** | APPROVED (architecture) · **PROPOSED** (storage technology) |
| **Date** | 2026-12-01 |
| **Related** | ADR-001, ADR-004, ADR-008 |

## Context

Legacy มีเพียง:
- `LAST_MODIFIED` ในตาราง (ไม่มีผู้แก้)
- log4j ไฟล์ + `printStackTrace()`
- `USE` ของ `GENERAL_2` เป็น last sign-in

ไม่มี audit trail ที่พิสูจน์ได้, ไม่มี integration log, ไม่มี security event log, ไม่มี trace — เป็นปัญหา compliance (TD-11) และทำให้ debug ไม่ได้

## Decision

แยก **5 ชั้นข้อมูล logging** อย่างชัดเจน (ห้ามรวมเป็นไฟล์เดียว):

| # | ชั้น | ตอบคำถาม | ตัวอย่างฟิลด์ | Retention (ข้อเสนอ) | Store |
|---|---|---|---|---|---|
| L1 | **Business Audit** | ใครเปลี่ยนอะไร จากอะไรเป็นอะไร | `actor, action, entity, entity_id, before, after, reason, ts, trace_id` | ตาม CLR-019 (เช่น 5–10 ปี) | append-only table (Oracle) หรือ WORM storage |
| L2 | **Integration Log** | คุยกับ CBS/HLR/SCG/CRM อะไร ส่งอะไร ได้อะไร | `system, operation, correlation_id, request_hash, response_code, latency, attempt` | 90–365 วัน | table + object storage (payload) |
| L3 | **Application Log** | ระบบทำงานอย่างไร (debug/ops) | structured JSON: `level, logger, msg, trace_id, span_id` | 7–30 วัน | log platform (Loki/ELK) |
| L4 | **Security Events** | login, authz failure, config change, secret access | `event_type, principal, source_ip, decision, ts` | 1 ปี+ | SIEM/แยก |
| L5 | **Distributed Trace** | เส้นทาง request ข้าม API→Worker→external | OTel spans | 7–14 วัน (sampling) | tracing backend |

### กฎการออกแบบ

1. **Audit ต้อง immutable** — insert-only, ห้าม update/delete (ยกเว้น retention job ที่อนุมัติ)
2. **Audit ต้องอยู่ใน transaction เดียวกับ business change** (หรือใช้ outbox เพื่อความสอดคล้องในที่สุด + reconciliation)
3. **PII masking** — MSISDN/IMSI ต้อง mask ใน L2/L3/L5 ตามนโยบาย (CLR-022)
4. **ห้าม log credential/token/PII เต็มรูป** — บังคับด้วย pattern-based redaction + review
5. **Correlation id** ต้อง propagate จาก API → outbox → worker → external call
6. **Legal hold** ต้องทำได้ (ห้าม purge audit ที่ถูก hold)

## Consequences

**Positive:** ตอบโจทย์ audit/compliance, debug ได้, แยกต้นทุน storage ตามชั้น
**Negative/Risks:**
- เขียน audit ทุก mutation = write amplification (ต้องวัด performance)
- ต้องมี retention/purge job ที่ปลอดภัย (ห้ามลบผิด)
- ต้องเลือก storage จริง (PROPOSED: audit ใน Oracle table + payload ใน object storage)

## Alternatives

| ทางเลือก | เหตุผล |
|---|---|
| ใช้ log ไฟล์เดียวทั้งหมด | ค้นหา/retention/compliance ไม่ได้ |
| CDC จาก Oracle redo log | น่าสนใจ แต่ผูก Oracle และไม่ครอบคลุม non-DB events (HLR call) |
| Event sourcing เต็มรูปแบบ | เปลี่ยน paradigm ใหญ่เกินไปสำหรับ Sprint 1 |

## Verification

- Test: ทุก mutation endpoint ต้องสร้าง audit record (coverage matrix)
- Test: audit record มี before/after + actor + trace
- Test: PII ไม่ปรากฏใน L3/L5 (regex scan ใน CI)
- Review: DBA ยืนยัน index/partition ของ audit table ไม่กระทบ OLTP

## References

`security/transaction-logging-architecture.md`, `06-database/03` §5
