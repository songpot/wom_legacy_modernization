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

## F. API Contract & Compatibility Risks (ADR-015)

| ID | Risk | L | I | Score | Mitigation | Owner |
|---|---|---|---|---|---|---|
| R-API-01 | เปลี่ยน behavior ของ legacy API โดยไม่ตั้งใจ (เช่น คืน 4xx แทน 200) → consumer ภายนอกพัง | 4 | 5 | **20** | contract freeze + golden master test + comparison gate ต่อ endpoint | Architect + QA |
| R-API-02 | ไม่รู้ว่าใครเรียก endpoint ใด → ตัดสินใจผิด (ลบ/แก้/ปิด) | 5 | 4 | **20** | access log + CLR-036 + ห้าม decommission โดยไม่มีหลักฐาน | Ops + API owner |
| R-API-03 | ตีความ “API เหมือนกัน” จากชื่อ field → ผ่านการตรวจแต่พังจริง | 4 | 5 | **20** | ห้าม declare COMPATIBLE โดยไม่มี test evidence (ADR-015 A-5) | QA |
| R-API-04 | เพิ่ม OIDC/session ให้ external API → breaking change ครั้งใหญ่ | 3 | 5 | 15 | ADR-007 boundary + change request process | Security |
| R-API-05 | SOAP (Axis/NuSOAP) หายไปเพราะ Jakarta migration (ADR-003 U-1) | 4 | 5 | **20** | spike S-2/S-3 + SOAP compatibility suite + แผน sidecar | Backend |
| R-API-06 | output ที่ไม่ใช่ JSON (`getdata.php` JS source) ถูก “ปรับ” เป็น JSON | 3 | 4 | 12 | `LegacyJsArrayWriter` + fixture bytes ดิบ | Backend |
| R-API-07 | endpoint ที่ไม่มี auth ถูก expose สู่ internet โดยไม่ตั้งใจ | 3 | 5 | 15 | CLR-034 + network review + security event logging | Security |
| R-API-08 | dead code ถูก port ไปทั้งที่ไม่ได้ใช้ (หรือกลับกัน — ลบของที่ใช้อยู่) | 4 | 3 | 12 | traffic evidence ก่อนตัดสิน + approval | Architect |

## G. Technology Decision Risks (ADR-003/004/006)

| ID | Risk | L | I | Score | Mitigation |
|---|---|---|---|---|---|
| R-TD-01 | เลือก Boot/Java ก่อนมีหลักฐาน → เจอ Jakarta/SOAP blocker กลาง Sprint | 4 | 5 | **20** | compatibility spike ก่อน finalize (S-1…S-8) |
| R-TD-02 | PostgreSQL เป็น candidate แต่ทีมเริ่มเขียน SQL ที่ผูกกับ PG | 4 | 4 | 16 | SQL lint + dialect test ตั้งแต่ Sprint 1 |
| R-TD-03 | เลือก logging storage ก่อนรู้ปริมาณ → ต้องรื้อ | 3 | 4 | 12 | รอ CLR-018/019 + benchmark |
| R-TD-04 | Oracle sandbox ไม่มา → Phase 1/4 ทั้งหมดเลื่อน | 4 | 5 | **20** | DBA package ส่งทันที + escalate + ระบุเป็น gate |
| R-TD-05 | เลือก JDBC driver ที่ไม่รองรับ server 12.2 | 3 | 4 | 12 | ยืนยัน JDBC-1/JDBC-2 กับ DBA ก่อน |

## Top 5 (ต้องจัดการก่อน Sprint 1)

1. **R-AR-01** (25) — FlowUtil decomposition
2. **R-DB-01/D B-02/R-DB-03/R-DB-08** (20) — Oracle compatibility + schema completeness + ownership + column semantics
3. **R-SE-01** (20) — legacy ช่องโหว่ Critical ระหว่าง coexistence
4. **R-OP-01/R-OP-02** (20) — infra unknown + HLR non-transactional
5. **R-GV-02** (20) — SME availability
