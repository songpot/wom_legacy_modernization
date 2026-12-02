# Integration Recovery Runbook

| | |
|---|---|
| **Purpose** | ขั้นตอนปฏิบัติเมื่อ integration ล้มเหลว — ใครทำอะไร เรียงลำดับใด และหยุดเมื่อไร |
| **Scope** | 14 integration ใน `integration/integration-reliability-matrix.md` |
| **Evidence / Source** | config จริง (`HLR*.properties`, `OCS*.properties`, `SCG*.properties`, `WOM*.properties`, `DB.properties`), `InsertEvent.java`, `process_credit.php`, `ocs_converter.php` |
| **Decision / Recommendation** | ใช้ **runbook ต่อ integration** — ห้ามใช้ขั้นตอนกลางตัวเดียว (decision B3) |
| **Status** | `DRAFT — MANUAL RECOVERY OWNER ยังไม่ระบุ` |
| **วันที่** | 2026-12-02 |
| **Related** | `integration/integration-reliability-matrix.md`, `integration/event-processing-state-machine.md`, `deployment/24x7-high-availability-and-disaster-recovery.md`, `operations/monitoring-and-incident-response.md` |

> ❗ runbook นี้เป็น **ข้อเสนอ** — ขั้นตอนที่ยังไม่มีผู้รับผิดชอบถูกทำเครื่องหมาย `OWNER: UNKNOWN` (CLR-042/054)
> **ห้ามใช้ runbook นี้แทนการยืนยันจากเจ้าของระบบปลายทาง**

---

## 1. หลักการ

| # | หลักการ |
|---|---|
| R-1 | **หยุดก่อนทำซ้ำ** ถ้า operation เป็น financial / irreversible / network mutation |
| R-2 | **ตรวจสถานะจริงที่ปลายทางก่อน** เสมอ (อย่าเชื่อว่า request ที่ fail ไม่ได้ผล) |
| R-3 | การ replay ต้องมี **actor + reason + audit** |
| R-4 | ห้าม replay ทั้ง batch — ระบุ id |
| R-5 | ถ้าไม่แน่ใจ → `MANUAL_REVIEW` ไม่ใช่ retry |
| R-6 | ทุกการกระทำต้องถูกบันทึกใน incident record |

---

## 2. Triage Decision Tree (ใช้ร่วมกันทุก integration)

```mermaid
flowchart TD
  A[Integration error] --> B{Operation class?}
  B -->|Read-only| C[Retry ตาม policy + backoff]
  B -->|Idempotent write| D{มี idempotency key?}
  D -->|yes| C
  D -->|no| E[MANUAL_REVIEW]
  B -->|Financial / Irreversible / Network mutation| F[STOP — ห้าม retry]
  C --> G{สำเร็จ?}
  G -->|yes| H[ปิด incident]
  G -->|no, ถึง max| E
  F --> I[ตรวจสถานะจริงที่ปลายทาง]
  I --> J{ปลายทางมีผลแล้ว?}
  J -->|yes| K[ทำเครื่องหมาย reconciled + ไม่ทำซ้ำ]
  J -->|no| L[ปรึกษาเจ้าของระบบ → ตัดสินทำ/ไม่ทำ]
  E --> L
```

---

## 3. Runbook ต่อ Integration

### RB-01 — HLR / UDM (Telnet :7776)

| หัวข้อ | รายละเอียด |
|---|---|
| อาการ | connect timeout, command ค้าง, response ไม่ตรงรูปแบบ |
| **ห้าม** | retry `MOD`/`ADD`/`ACT`/`DEA`/`SUSPEND`/`RESUME` อัตโนมัติ |
| ทำได้ | retry `LST …` (read) ตาม `retry=3` ที่มีอยู่ |
| ขั้นตอน (mutation fail) | 1) หยุด retry 2) รัน `LST` ที่เกี่ยวข้องเพื่อดูสถานะจริง 3) ถ้าตรงกับที่ต้องการ → ปิดงานแบบ reconciled 4) ถ้าไม่ตรง → escalate Network Ops |
| ต้องมีสิทธิ์ | Network Ops (command บางตัวต้องอนุมัติ — CLR-026) |
| หลักฐานที่เก็บ | command, response ดิบ,เวลา, operator |
| OWNER | **UNKNOWN** (Network Ops) |
| Escalation | **UNKNOWN** |

### RB-02 — Huawei CBS / OCS (SOAP)

| หัวข้อ | รายละเอียด |
|---|---|
| อาการ | SOAP fault, timeout 20s, connection refused |
| **ห้าม** | retry `Recharge`/`TransferBalance`/`FeeDeduction`/`Adjustment`/`CreateSubscriber` |
| ทำได้ | retry change-type operation เฉพาะเมื่อมี `EXTERNAL_FILE_RECORD_NR` ที่ใช้ dedup ได้ |
| ขั้นตอน (financial fail) | 1) หยุด 2) ตรวจ transaction ที่ CBS ด้วย reference ที่มี 3) ถ้าพบว่าสำเร็จ → mark reconciled 4) ถ้าไม่พบ → `MANUAL_REVIEW` + ติดต่อ CBS owner |
| Compensation | `RechargeRollBack` (เฉพาะ recharge) |
| OWNER | **UNKNOWN** (CBS owner) |
| หมายเหตุ | ต้องยืนยัน dedup field (CLR-035) |

### RB-03 — Credit update + Comverse (INT-10)

| หัวข้อ | รายละเอียด |
|---|---|
| สถานการณ์พิเศษ | `process_credit.php` **update `CUSTOMER` ก่อน** แล้วเรียก `SubscriberUpdateBalanceInstance` → ถ้า SOAP fail ข้อมูลสองฝั่งไม่ตรง |
| ขั้นตอน | 1) ห้าม retry อัตโนมัติ 2) ตรวจ `CUSTOMER.auto_credit_limit` ว่าถูกเขียนแล้วหรือไม่ 3) ตรวจ balance instance ที่ Comverse 4) ถ้าไม่ตรง → `MANUAL_REVIEW` + ตัดสินว่าจะ rollback ค่าใน DB หรือ call ซ้ำ (ต้องมีผู้อนุมัติ) |
| ข้อห้าม | ห้าม call ซ้ำเพื่อ "ให้ตรง" ก่อนพิสูจน์ idempotency (CLR-053) |
| OWNER | **UNKNOWN** (OCS/Comverse owner) |

### RB-04 — SCG / SDP / IMS / PCF

| หัวข้อ | รายละเอียด |
|---|---|
| อาการ | timeout 8–10s, HTTP error, SOAP fault |
| **ห้าม** | retry operation ที่เปลี่ยน state จนกว่าจะพิสูจน์ idempotency |
| ทำได้ | retry read/lookup |
| ขั้นตอน | 1) ตรวจสถานะ subscriber ที่ปลายทาง 2) ถ้าตรง → reconciled 3) ถ้าไม่ตรง → escalate Network Ops |
| OWNER | **UNKNOWN** |

### RB-05 — SMS Gateway

| หัวข้อ | รายละเอียด |
|---|---|
| ลักษณะ | **irreversible** — ส่งแล้วส่งเลย |
| **ห้าม** | retry อัตโนมัติ |
| ขั้นตอน | 1) บันทึก failure 2) ใส่ dead letter 3) operator ตัดสินใจว่าต้องส่งอีกหรือไม่ (โดยดูว่าลูกค้าได้รับหรือยัง ถ้ามี delivery report) |
| ข้อควรระวัง | SMS ซ้ำ = รบกวนลูกค้า + มีค่าใช้จ่าย |
| OWNER | **UNKNOWN** |

### RB-06 — CRM callback / iSAg / WO-RTC (notification)

| หัวข้อ | รายละเอียด |
|---|---|
| ลักษณะ | notification — ปลายทางอาจ tolerate duplicate |
| ทำได้ | retry แบบจำกัด **เฉพาะเมื่อปลายทางยืนยัน idempotency** |
| ขั้นตอน | 1) retry ตาม policy 2) ถ้าหมด → dead letter 3) operator replay จาก dead letter (ระบุ id) |
| ต้องยืนยัน | ปลายทาง dedup ด้วย key ใด (CLR-042) |
| OWNER | **UNKNOWN** |

### RB-07 — Internal PHP (`adjustment_sms.php`, `event_dummy.php`)

| หัวข้อ | รายละเอียด |
|---|---|
| ลักษณะ | WOM เรียกตัวเอง — ไม่มี auth |
| ความเสี่ยง | retry อาจสร้าง event ซ้ำ + SMS ซ้ำ |
| ขั้นตอน | 1) ห้าม retry อัตโนมัติ 2) ตรวจ `NORMALISED_EVENT` ว่ามี event ถูกสร้างหรือยัง 3) ถ้ามี → reconciled |
| OWNER | **UNKNOWN** |

### RB-08 — Oracle (DB)

| หัวข้อ | รายละเอียด |
|---|---|
| อาการ | connection timeout (10s), query timeout (5s), pool หมด |
| ทำได้ | retry connection; query retry เฉพาะ read |
| ขั้นตอน | 1) ตรวจ pool state 2) ตรวจว่า transaction ค้างหรือไม่ 3) ถ้า commit ไม่ชัด → ตรวจข้อมูลจริงก่อนตอบผู้ใช้ |
| ห้าม | retry write ที่ไม่ทราบผลการ commit |
| OWNER | **UNKNOWN** (DBA + Ops) |

---

## 4. ตารางสรุป: ทำซ้ำได้หรือไม่

| Integration | Read retry | Write retry | ต้องตรวจสถานะก่อน | ต้องมีคนอนุมัติ |
|---|---|---|---|---|
| HLR/UDM | ✅ 3 | ❌ | ✅ | ✅ (mutation) |
| CBS (non-financial) | ✅ 2 | ⚠️ ถ้ามี dedup | ✅ | ⚠️ |
| CBS (financial) | ✅ 2 | ❌ | ✅ | ✅ |
| Comverse | ✅ 2 | ❌ | ✅ | ✅ |
| SCG/IMS/PCF | ✅ 2 | ❌ | ✅ | ✅ |
| SMS | n/a | ❌ | ⚠️ | ✅ |
| CRM/iSAg/WO-RTC | ✅ 2 | ⚠️ ถ้าปลายทาง idempotent | ✅ | ⚠️ |
| Internal PHP | ✅ 2 | ❌ | ✅ | ❌ |
| Oracle | ✅ 3 (connect) | ตาม transaction | ✅ | ❌ |

> ตัวเลข retry เป็น **PROPOSED** — ต้องยืนยันกับ CLR-042

---

## 5. สิ่งที่ต้องมีก่อน runbook นี้ใช้งานได้จริง

| # | ต้องมี | สถานะ |
|---|---|---|
| 1 | ชื่อผู้รับผิดชอบต่อ integration + escalation path | ⛔ UNKNOWN |
| 2 | ช่องทางติดต่อเจ้าของระบบปลายทาง | ⛔ UNKNOWN |
| 3 | วิธีดูสถานะจริงที่ปลายทาง (console/report) | ⛔ UNKNOWN |
| 4 | สิทธิ์เข้าถึงเครื่องมือ (HLR console, CBS portal) | ⛔ UNKNOWN |
| 5 | incident severity + on-call | ⛔ CLR-043 |
| 6 | ที่เก็บ audit ของ manual action | 🟡 ออกแบบได้ (ADR-006) |
| 7 | ผลทดสอบ runbook บน non-prod | ⛔ ยังไม่ได้ทดสอบ |

> ❗ **ห้ามอ้างว่า runbook นี้ "พร้อมใช้"** จนกว่าข้อ 1–5 จะมีคำตอบ

---

## 6. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| CLR-026 | HLR command ที่ห้าม automate | Network Ops | OPEN |
| CLR-035 | dedup key ของ CBS | CBS owner | OPEN |
| CLR-042 | recovery policy + owner ต่อ integration | Integration Owner | PARTIALLY ANSWERED |
| CLR-043 | operational model (on-call, severity) | Business + Ops | OPEN |
| CLR-053 | Comverse idempotency/compensation | OCS owner | OPEN |
| CLR-054 | runbook เดิมที่มีอยู่ | Ops | OPEN |

---

## 7. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| Operator ทำซ้ำ financial operation | **Critical** | R-1/R-2 + approval |
| ไม่มีใครรู้ว่าใครรับผิดชอบตอนตี 3 | **High** | on-call + owner (CLR-043) |
| ตรวจสถานะปลายทางไม่ได้ (ไม่มีสิทธิ์) | **High** | ขอสิทธิ์ read-only ล่วงหน้า |
| Runbook ไม่ถูกทดสอบ → ใช้จริงไม่ได้ | **High** | drill บน non-prod ก่อน go-live |

---

## 8. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | ทุก integration มี runbook (RB-01…RB-08 ครอบ 14 รายการ) |
| AC-2 | ทุกขั้นตอนที่ทำซ้ำได้/ไม่ได้ ระบุชัด |
| AC-3 | มี owner + escalation ต่อ integration |
| AC-4 | มีผลทดสอบ runbook บน non-prod |
| AC-5 | manual action ทุกครั้งถูกบันทึกใน audit |

---

## 9. Related Documents

- `integration/integration-reliability-matrix.md` — policy ต้นทาง
- `integration/event-processing-state-machine.md` — state/dead letter/replay
- `operations/monitoring-and-incident-response.md` — incident process
- `deployment/24x7-high-availability-and-disaster-recovery.md` — ops model
