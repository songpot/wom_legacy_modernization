# Spike 3 — POC Isolation

| | |
|---|---|
| **Purpose** | พิสูจน์ด้วยกลไกอัตโนมัติว่า POC ไม่มีทางเชื่อมต่อ Oracle legacy และใช้เฉพาะ synthetic data |
| **Scope** | POC profile (local + CI), dependency graph, network path, data |
| **Evidence / Source** | ADR-004 (P-04/P-8), baseline P-04/P-17, `credit-poc-specification.md`, `database/connection-and-pooling-strategy.md` |
| **Decision / Recommendation** | **POC isolation เป็น gate บังคับใน CI** — ถ้า check ไม่เขียว ห้าม merge |
| **Status** | **`NOT_EXECUTED`** (ยังไม่มี CI job) |
| **วันที่** | 2026-12-02 |
| **Related** | ADR-004, ADR-013, `technical-spikes/spike-poc-database.md`, `roadmap/sprint-readiness-checklist.md` (B-5), `database/oracle-dba-request-package.md` |

> ❗ เอกสารนี้กำหนด **วิธีพิสูจน์** ไม่ได้อ้างว่าพิสูจน์แล้ว

---

## 1. สิ่งที่ต้องพิสูจน์ (5 ข้อ)

| # | ต้องพิสูจน์ | วิธีพิสูจน์ | สถานะ |
|---|---|---|---|
| I-1 | POC ไม่มี Oracle credential | secret scan + config scan | `PENDING` |
| I-2 | POC ไม่มี network path ไป legacy Oracle | runtime check (DNS/route attempt ต้อง fail) | `PENDING` |
| I-3 | POC profile ไม่มี Oracle datasource/driver | dependency + config assertion | `PENDING` |
| I-4 | ใช้ synthetic data เท่านั้น | data provenance check + fixture review | `PENDING` |
| I-5 | มี CI isolation check ที่ fail ได้จริง | negative test (ทำให้ผิดแล้วต้อง fail) | `PENDING` |

---

## 2. กลไกที่เสนอ (ต้อง implement ใน Sprint 0)

### 2.1 Static checks (CI)

| ID | Check | กลไก | Fail เมื่อ |
|---|---|---|---|
| S-1 | ไม่มี Oracle JDBC driver ใน POC dependency | dependency tree scan (whitelist) | พบ `ojdbc*` ใน POC module |
| S-2 | ไม่มี Oracle URL ใน POC config | regex: `jdbc:oracle`, `:1521`, host legacy | พบ pattern |
| S-3 | ไม่มี credential คล้าย production | secret scan (gitleaks/trufflehog) | พบ secret |
| S-4 | POC profile ใช้ datasource ที่ประกาศไว้ | config schema validation | มี datasource นอก allowlist |

### 2.2 Runtime checks (CI)

| ID | Check | กลไก | Fail เมื่อ |
|---|---|---|---|
| R-1 | resolve legacy host ไม่ได้ | `nslookup`/`getent` ใน CI network | resolve สำเร็จ |
| R-2 | connect ไป legacy port ไม่ได้ | `nc -z -w2 <legacy-host> 1521` ต้อง fail | connect สำเร็จ |
| R-3 | app start ด้วย POC profile เท่านั้น | boot test + assert active profile | profile อื่น |

### 2.3 Data checks

| ID | Check | กลไก |
|---|---|---|
| D-1 | dataset เป็น synthetic | generator script เท่านั้นที่ใส่ข้อมูลได้ |
| D-2 | ไม่มี PII รูปแบบจริง (MSISDN จริง) | pattern check + ช่วงเลขที่กำหนดเป็น synthetic |
| D-3 | seed reproducible | seed คงที่ + version |

---

## 3. Negative Test (สำคัญที่สุด)

การพิสูจน์ว่า check "fail ได้จริง" — ถ้า check ไม่เคย fail แปลว่าไม่มีประโยชน์

| # | ทำอะไร | คาดหวัง |
|---|---|---|
| N-1 | ใส่ `ojdbc` เข้า POC module ชั่วคราว | CI fail ที่ S-1 |
| N-2 | ใส่ `jdbc:oracle:thin:@...` ใน config ทดสอบ | CI fail ที่ S-2 |
| N-3 | ใส่ secret ปลอมในไฟล์ | CI fail ที่ S-3 |
| N-4 | ตั้ง POC ให้ชี้ host legacy | boot test fail ที่ R-2/R-3 |
| N-5 | ใส่ข้อมูลที่มีรูปแบบ PII | data check fail |

> ผลของ N-1…N-5 ต้องถูกบันทึกพร้อม log — **ห้ามรายงานว่า "ออกแบบแล้ว" แล้วถือว่าผ่าน**

---

## 4. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | S-1…S-4, R-1…R-3, D-1…D-3 implement และรันใน CI |
| AC-2 | negative test N-1…N-5 แสดงว่า check fail ได้จริง (มี log) |
| AC-3 | check ถูกบังคับเป็น required status check |
| AC-4 | มีเอกสารวิธี bypass (ถ้าจำเป็น) + ผู้อนุมัติ |
| AC-5 | ไม่มี Oracle credential ใน repository (ตรวจด้วย secret scan) |

---

## 5. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| CLR-023 | CI runner อยู่ network ใด (ตรวจ R-1/R-2 ได้หรือไม่) | Platform | OPEN |
| CLR-031 | อนุญาต Oracle XE/Free เป็น compatibility sandbox แยกหรือไม่ | Architect + DBA | OPEN |
| — | ใครเป็นเจ้าของ CI job นี้ | Platform + Dev | **UNKNOWN** |

> หมายเหตุ: ถ้า CI runner ไม่มี network isolation จริง (เช่น รันใน office network ที่ถึง Oracle ได้) → R-2 จะเชื่อถือไม่ได้ และต้องใช้ network policy/egress deny แทน

---

## 6. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| CI runner อยู่ใน network ที่ถึง Oracle | **High** | egress deny + เอกสารยืนยัน |
| check เป็น "advisory" ไม่ block merge | **High** | required status check |
| ทีม bypass ด้วยการ comment check | High | CODEOWNERS + review |
| POC ใช้ข้อมูลจริงโดยไม่ตั้งใจ | **Critical** | D-1…D-3 + review |

---

## 7. Related Documents

- ADR-004 (P-04), `architecture-decision-baseline.md` P-04/P-17
- `technical-spikes/spike-poc-database.md`
- `credit-poc-specification.md` (synthetic data)
- `roadmap/sprint-readiness-checklist.md` Gate B-5
- `database/connection-and-pooling-strategy.md`
