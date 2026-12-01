# Risk Register (Phase 2)

| Scale | Likelihood (L) | Impact (I) | Score = L×I |
|---|---|---|---|
| 1 = ต่ำมาก … 5 = สูงมาก | 1–5 | 1–5 | ≥15 Critical · 10–14 High · 5–9 Medium · ≤4 Low |

## A. Database & Migration Risks

| ID | Risk | L | I | Score | Mitigation | Owner | สถานะ |
|---|---|---|---|---|---|---|---|
| R-DB-01 | POC ผ่านแต่ Oracle ไม่ผ่าน (SQL/ชนิดข้อมูล/locking ต่างกัน) | 4 | 5 | **20** | compatibility test plan แยก + dual-run บน Oracle ก่อน cutover + ห้ามใช้ PostgreSQL-only syntax | DBA + Backend | OPEN |
| R-DB-02 | Schema จริงกว้างกว่า dump (view/trigger/procedure ไม่รู้) | 5 | 4 | **20** | ขอ metadata read-only จาก DBA (DB-1..DB-2) ก่อน Sprint 1 | DBA | OPEN |
| R-DB-03 | Legacy ยังเขียนตารางเดียวกับระบบใหม่ → data race | 4 | 5 | **20** | Table ownership matrix + no dual write + cutover ทีละ module | Architect | OPEN |
| R-DB-04 | แก้ object เดิมโดยไม่ตั้งใจ (ระหว่าง migration) | 3 | 5 | **15** | approval process + Flyway `validate` + read-only prod account + review gate | DevSecOps | OPEN |
| R-DB-05 | Sequence/identity ชนกัน (`SEQ` table vs Oracle SEQUENCE) | 4 | 4 | 16 | ใช้ Oracle SEQUENCE ใน prod profile; ห้าม generate id ฝั่ง app | Backend + DBA | OPEN |
| R-DB-06 | Performance ถอยหลัง (index ไม่พอ, plan เปลี่ยน) | 4 | 4 | 16 | baseline query + index strategy + load test บน Oracle-like data | Backend + DBA | OPEN |
| R-DB-07 | Datatype mismatch (NUMBER(11) vs int, DATE vs timestamp, VARCHAR2 byte/char) | 5 | 3 | 15 | data type mapping + contract tests + `NLS_LENGTH_SEMANTICS` review | Backend + DBA | OPEN |
| R-DB-08 | `GENERAL_*`/`COL_*` ถูกตีความผิด → ข้อมูลธุรกิจเสียหาย | 4 | 5 | **20** | CLR-010 ต้องตอบก่อน map; ห้ามเดา; field-by-field sign-off | Business Owner | OPEN |
| R-DB-09 | Migration locking (Oracle DDL lock) ทำให้ downtime | 3 | 3 | 9 | online DDL strategy + maintenance window + rollback script | DBA | OPEN |
| R-DB-10 | Connection pool ผิด → connection storm | 3 | 4 | 12 | pooling strategy + HikariCP tuning + max pool ต่อ replica | Backend | OPEN |

## B. Architecture & Delivery Risks

| ID | Risk | L | I | Score | Mitigation | Owner |
|---|---|---|---|---|---|---|
| R-AR-01 | God-logic (`FlowUtil` 18.8k LOC) ถอดออกไม่ได้ครบ → regression | 5 | 5 | **25** | SME + characterization tests + strangler ทีละ flow | Architect |
| R-AR-02 | API/Worker ใช้ shared module แล้วเกิด coupling รอบใหม่ | 3 | 4 | 12 | ArchUnit rules R1–R6 + review checklist | Backend |
| R-AR-03 | Broker ยังไม่เลือก → worker design ค้าง | 4 | 3 | 12 | ใช้ transactional outbox เป็น interim (DB-based) — ไม่ผูก vendor | Architect |
| R-AR-04 | Frontend ต้องรอ API contract → คอขวด | 3 | 3 | 9 | OpenAPI-first + mock server | Frontend |
| R-AR-05 | Obfuscated PHP ไม่มี source of truth ที่ตรง production | 4 | 4 | 16 | freeze legacy + behavior capture (record/replay) + SME | Legacy Analyst |

## C. Security Risks

| ID | Risk | L | I | Score | Mitigation | Owner |
|---|---|---|---|---|---|---|
| R-SE-01 | ช่องโหว่ Critical เดิม (SEC-001/002/010) ถูกใช้ระหว่างช่วง coexistence | 4 | 5 | **20** | hotfix/ WAF block ใน legacy + network restriction + monitoring | Security |
| R-SE-02 | Secret รั่วจาก legacy config (web root) | 4 | 4 | 16 | rotate ทั้งหมด + block path + secret scan | DevSecOps |
| R-SE-03 | Auth ใหม่ไม่ครอบคลุมทุก endpoint (broken access control ซ้ำรอย) | 3 | 5 | 15 | deny-by-default + 403 matrix test ทุก endpoint | Security |
| R-SE-04 | Supply chain (dependency เก่า/ compromised) | 3 | 4 | 12 | Trivy + SBOM + pinned versions + review | DevSecOps |
| R-SE-05 | PII รั่วผ่าน log/trace | 4 | 4 | 16 | log masking policy + review + sampling | Security |

## D. Operational Risks

| ID | Risk | L | I | Score | Mitigation | Owner |
|---|---|---|---|---|---|---|
| R-OP-01 | ไม่รู้ infra จริง (container, network, cron) | 5 | 4 | **20** | ISM-01..ISM-12 ต้องตอบก่อน deploy design final | Ops |
| R-OP-02 | HLR Telnet ไม่มี transaction → state เพี้ยนตอน error | 4 | 5 | **20** | saga/compensation + reconciliation job | Integration |
| R-OP-03 | Worker scale แล้ว duplicate processing | 4 | 4 | 16 | idempotency + claim/lock strategy (UNK-013) | Backend |
| R-OP-04 | ไม่มี observability → MTTR สูง | 4 | 3 | 12 | OTel + SLO + dashboards day 1 | DevSecOps |
| R-OP-05 | Rollback ไม่ได้ (migration/cutover) | 3 | 5 | 15 | rollback script + feature flags + canary | Architect |

## E. Governance Risks

| ID | Risk | L | I | Score | Mitigation |
|---|---|---|---|---|---|
| R-GV-01 | Decision เปลี่ยนโดยไม่มี ADR → เอกสารขัดกัน | 4 | 3 | 12 | baseline + ADR process + review |
| R-GV-02 | SME ไม่ว่าง → CLR ค้าง → บล็อก sprint | 5 | 4 | **20** | workshop ล่วงหน้า 2 ครั้ง + decision log รายสัปดาห์ |
| R-GV-03 | AI-generated code ไม่ผ่าน human review | 3 | 4 | 12 | mandatory review gate + definition of done |

## Top 5 (ต้องจัดการก่อน Sprint 1)

1. **R-AR-01** (25) — FlowUtil decomposition
2. **R-DB-01/D B-02/R-DB-03/R-DB-08** (20) — Oracle compatibility + schema completeness + ownership + column semantics
3. **R-SE-01** (20) — legacy ช่องโหว่ Critical ระหว่าง coexistence
4. **R-OP-01/R-OP-02** (20) — infra unknown + HLR non-transactional
5. **R-GV-02** (20) — SME availability
