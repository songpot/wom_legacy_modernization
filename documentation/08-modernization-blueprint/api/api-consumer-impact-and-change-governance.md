# API Consumer Impact Assessment & Change Governance

| | |
|---|---|
| **Status** | `PROCESS_DEFINED — consumer list UNKNOWN` |
| **Authority** | Project Owner decision D3: ทุก API/Integration change ต้องได้อนุมัติจาก **API Owner + Consumer** |
| **Constraint** | ห้ามถือว่า consumer เปลี่ยนตาม WOM ได้ · ห้ามเปลี่ยน contract เงียบ |
| **วันที่** | 2026-12-02 |

---

## 1. หลักการ

| # | หลักการ |
|---|---|
| G-1 | **Contract owner ≠ implementation owner** — ทีมเทคนิคเปลี่ยน implementation ได้ แต่เปลี่ยน contract ไม่ได้โดยลำพัง |
| G-2 | **Consumer เป็นผู้ตัดสินผลกระทบ** ไม่ใช่ WOM — WOM จัดเตรียมหลักฐานให้ |
| G-3 | **ไม่มี consumer approval = ไม่มี change** (ยกเว้น security emergency ตาม §7) |
| G-4 | **Silent change = incident** ไม่ใช่เรื่องปกติ |
| G-5 | ทุก change ต้องมี rollback ที่ทดสอบแล้ว |
| G-6 | "ไม่พบ consumer" ≠ "ไม่มี consumer" (CLR-036) |

---

## 2. Consumer Register (ยังว่างโดยชอบธรรม)

| Interface | Consumer ที่ **ยืนยันได้จาก source/config** | Consumer ที่อาจมี (UNKNOWN) | Owner |
|---|---|---|---|
| CBS inbound SOAP (32 `BcServices*Port`) | Huawei CBS (ยืนยันจากชื่อ service + `OCS*.properties` ชี้ `BcDataSource`) | — | UNKNOWN |
| `CallBackWebServicePort` | CRM (ยืนยันจาก `WOM.properties`: `AsynchronousResponseURL=http://10.36.1.48:8080/CallBackWebService/...`) | — | UNKNOWN |
| `WoServicesPort` / `woChangeOffering` | CRM/WO-RTC (`CrmNotifyURL`, `WO-RTCchangeSubOfferingNotifyURL`) | — | UNKNOWN |
| `adjustment_sms.php` | **Java (`cat_wom`)** — URL ฝังในโค้ด | external caller | UNKNOWN |
| `event_dummy.php` | Java config (`WO-RTCchangeSubOfferingNotifyURL`) | — | UNKNOWN (CLR-046) |
| `query_custinfo_ws.php` | ไม่ยืนยัน | external CRM/OSS | UNKNOWN |
| `query_validity_rs.php` | ไม่ยืนยัน | external | UNKNOWN |
| `simota_ws.php` | ไม่ยืนยัน | OCSI/MOTA system | UNKNOWN |
| `pcf_ws.php` / `reorder_ws.php` | PCF/order systems | external | UNKNOWN |
| `getdata`/`execData`/`showDropdown`/`getsequence` | PHP UI (ยืนยัน) | external (ต้องตรวจ log) | UNKNOWN |
| Outbound: HLR, SCG, IMS, PCF, SMS, iSAg, OCS, Comverse | WOM เป็น consumer → **WOM ต้องขออนุมัติจากเจ้าของปลายทาง** | — | UNKNOWN |

> 📌 Consumer register นี้ **ยังใช้ตัดสินใจ change ไม่ได้** จนกว่าจะมีชื่อ + contact + traffic profile (CLR-036/045)

---

## 3. Change Classification (ตัดสินก่อนเริ่มทำ)

| Class | นิยาม | ตัวอย่าง | ต้องมี |
|---|---|---|---|
| **C0 — Internal** | ไม่เปลี่ยน observable behavior | refactor, เพิ่ม index, log | code review |
| **C1 — Compatible** | เพิ่ม field/operation ที่ไม่กระทบของเดิม | เพิ่ม optional param ที่ไม่เปลี่ยน default | API Owner + แจ้ง consumer |
| **C2 — Behavioral** | ผลลัพธ์เปลี่ยนสำหรับ input บางค่า | แก้ quirk, เปลี่ยน error message, เปลี่ยน timeout | **API Owner + Consumer + regression evidence** |
| **C3 — Breaking** | path/method/schema/status/auth เปลี่ยน | ลบ field, เปลี่ยน 200→400, เพิ่ม auth | **ห้ามใน Phase นี้** + ต้องมี major version/transition plan |
| **C4 — Decommission** | ปิด endpoint | ปิด `execData.php` | Consumer sign-off + notice period + หลักฐาน traffic = 0 |

> ทุกอย่างที่แตะ `compatibility/` ในระบบใหม่ต้องจัดชั้นก่อนเขียนโค้ด

---

## 4. Impact Assessment Template (ต้องกรอกทุก change)

```markdown
## Change: <ID> — <ชื่อ>
- Class: C0 | C1 | C2 | C3 | C4
- Interface(s): <API-ID จาก api/01 หรือ api-deployment-routing-inventory>
- Current behavior (evidence): <golden master fixture / source path>
- Proposed behavior:
- Diff ที่ consumer จะเห็น: <status/header/body/ordering/encoding>
- Consumer ที่กระทบ (ชื่อ+contact): 
- ถ้า consumer ไม่แก้: เกิดอะไร
- Regression evidence: <fixture run / diff report link>
- Rollback: <flag / config / image>
- Notice period: <วัน — ต้องตกลงกับ consumer>
- Approvals: API Owner ☐  Consumer ☐  Security ☐ (ถ้าเกี่ยวกับ auth/data)
- Change record: <link>
```

---

## 5. Approval Workflow

```mermaid
flowchart TD
  A[Change request] --> B{จัดชั้น C0-C4}
  B -->|C0| C[Code review + merge]
  B -->|C1/C2| D[Impact assessment]
  D --> E[API Owner review]
  E -->|reject| F[ตีกลับ + เหตุผล]
  E -->|approve| G[Consumer notification + evidence]
  G --> H{Consumer ตอบรับ?}
  H -->|ไม่ตอบ/ค้าน| F
  H -->|ยอมรับ| I[Security review ถ้าเกี่ยวกับ auth/PII]
  I --> J[Implement + contract test]
  J --> K[Canary / shadow]
  K --> L[Change record ปิด]
  B -->|C3/C4| M[**BLOCKED ใน Phase นี้**]
```

| บทบาท | หน้าที่ | ยังไม่มีชื่อ? |
|---|---|---|
| API Owner | อนุมัติ contract change | ✅ UNKNOWN (CLR-045) |
| Consumer representative | ยืนยันผลกระทบ/ทดสอบ | ✅ UNKNOWN |
| Security | ตรวจ auth/PII/logging | ✅ UNKNOWN |
| Change Manager | บันทึก + ประสาน notice | ✅ UNKNOWN |
| WOM Tech Lead | จัดเตรียม evidence | ✅ UNKNOWN |

---

## 6. Versioning Strategy

| Interface | กลไก | หมายเหตุ |
|---|---|---|
| Legacy REST/SOAP (frozen) | **ไม่มี version ใหม่บน path เดิม** — เปลี่ยนไม่ได้ | ADR-015 |
| New UI API (`/api/v1`) | URL version + additive change | ไม่กระทบ legacy |
| Compatibility layer | flag ต่อ endpoint (ไม่ใช่ version) | rollback = ปิด flag |
| SOAP WSDL | คง namespace/operation เดิม | การเพิ่ม operation = C1 (ต้องแจ้ง) |
| Event schema (internal) | version ใน payload + backward-compatible reader | ไม่ใช่ external contract |

**ห้าม:** ใช้ header-based versioning (`Accept: application/vnd.wom.v2`) กับ legacy consumer ที่ไม่เคยส่ง header นั้น

---

## 7. Emergency Change (security)

| เงื่อนไข | ทำได้ | ต้องทำตามหลัง |
|---|---|---|
| มีช่องโหว่ที่ถูกใช้จริง และการรออนุมัติทำให้เสี่ยงสูงขึ้น | ใช้ compensating control ที่ **ไม่เปลี่ยน contract** ก่อน (block IP, rate limit, ปิด endpoint ที่ไม่ใช้) | แจ้ง API Owner + Consumer ภายใน 24 ชม. + change record ย้อนหลัง |
| จำเป็นต้องเปลี่ยน contract เพื่อหยุดการโจมตี | ต้องมีผู้อนุมัติอย่างน้อย API Owner (หรือผู้รักษาการ) | post-incident review + transition plan |

> ❗ Emergency ไม่ใช่ทางลัดสำหรับงานปกติ

---

## 8. Evidence ที่ต้องเก็บต่อ change

| หลักฐาน | เก็บที่ | ตรวจโดย |
|---|---|---|
| Golden master fixture (ก่อน/หลัง) | `fixtures/<API-ID>/` | CI |
| Diff report (bytes/structure) | CI artifact | reviewer |
| Consumer sign-off (email/ticket) | change record | Change Manager |
| Rollback test log | CI artifact | reviewer |
| Security review (ถ้ามี) | change record | Security |
| Post-change monitoring (error rate/latency) | dashboard | Ops |

---

## 9. Communication Plan

| กลุ่ม | ข้อความ | ช่องทาง | ความถี่ |
|---|---|---|---|
| Consumer | "จะมีการเปลี่ยนแปลง X ที่กระทบคุณ ณ วันที่ Y" | ตามที่ consumer กำหนด (ต้องถาม) | ก่อน change ตาม notice period |
| API Owner | impact + evidence | change record | ต่อ change |
| Ops/on-call | สิ่งที่เปลี่ยน + วิธี rollback | runbook | ต่อ change |
| Business Owner | สรุปว่า module ไหนเปลี่ยน | monthly | รายเดือน |

> ⚠️ ช่องทางสื่อสารจริง (อีเมล/ticket/meeting) ยังไม่ยืนยัน → CLR-045

---

## 10. สิ่งที่ต้องห้าม

| ❌ | ผล |
|---|---|
| เปลี่ยน behavior แล้วบอกทีหลัง | ผิด G-1/G-4 |
| ให้ทีมเทคโนัดสินว่า "consumer คงไม่สน" | ผิด G-2 |
| ใช้ "ไม่มี log = ไม่มี consumer" เป็นข้อสรุป | ผิด G-6 |
| รวมหลาย change ที่ไม่เกี่ยวกันในรอบเดียว | rollback ยาก |
| ใช้ feature flag เพื่อเปลี่ยน contract แบบถาวร | flag ไม่ใช่ versioning |

---

## 11. Open Items

| ID | เรื่อง | Owner |
|---|---|---|
| CLR-036 | รายชื่อ consumer + traffic profile | API Owner |
| CLR-045 | approval workflow + named approver + notice period | API Owner + Consumer |
| CLR-043 | operational model (change window) | Business + Ops |
| CLR-052 | ช่องทางสื่อสาร/ระบบ ticket ที่ใช้จริง (ใหม่) | PMO |

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | กำหนดชั้นการเปลี่ยนแปลง API และกระบวนการอนุมัติ |
| **Scope** | ทุก API ที่ external consumer ใช้ |
| **Evidence / Source** | contract freeze (ADR-015), consumer register |
| **Decision / Recommendation** | C0–C4 change class; C2+ ต้องมี consumer approval + regression test |
| **Open Questions** | CLR-036 (consumer list), CLR-039 (ผู้มีอำนาจอนุมัติ) |
| **Risks** | อนุมัติโดยไม่มี consumer ยืนยัน → ระบบภายนอกพังโดยไม่รู้ |
| **Acceptance Criteria** | ทุก change มี class + ผู้อนุมัติ + test evidence ก่อน merge |
| **Related Documents** | `api-consumer-inventory-template.md`, `api-contract-regression-plan.md`, ADR-015 |
