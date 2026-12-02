# Integration Reliability Matrix

| | |
|---|---|
| **Status** | `EVIDENCE_BASED — recovery policy UNKNOWN ต่อระบบ` |
| **Scope** | ทุก integration ที่พบใน source: inbound, outbound, network element, internal |
| **Constraint** | **ห้ามใช้ retry policy เดียวกับทุกระบบ** (decision B3) |
| **วันที่** | 2026-12-02 |

> ทุก endpoint/IP ข้างล่างมาจาก **config จริงใน repository** — เป็น `Source-confirmed (config)` ไม่ใช่ production verification
> ❗ Production topology/credential ต้องยืนยันโดย Network/Ops (CLR-044)

---

## 1. Integration Register (14 รายการ)

| ID | System | Protocol | Endpoint (จาก config) | Timeout ที่พบ | Retry ที่พบ | หลักฐาน |
|---|---|---|---|---|---|---|
| INT-01 | **HLR / UDM** | Telnet (raw TCP) | `10.99.11.66:7776` (tst), `10.100.11.66:7776` (prd NTB), `10.99.5.235:7776` | `ConnectionTimeOut` 3 / 10 / 50 s | `retry=3` | `HLR*.properties` |
| INT-02 | **Huawei CBS (OCS)** | SOAP over HTTP | `http://10.100.72.37:8080/services/{Bc,Ar,Bb}Services`, `http://10.100.67.80:8080/...` | 20 s | ไม่พบ | `OCS.properties`, `OCS.2023-04-05.properties` |
| INT-03 | **SCG / SDP** | SOAP | `http://10.100.150.70:8666/services/BasicServices?wsdl`, `10.100.152.111:8666`, `10.100.204.111:8666` | 8 / 10 s | ไม่พบ | `SCG*.properties` |
| INT-04 | **IMS / SPG** | HTTP (XML) | `http://10.99.14.170:8080/spg` หรือ `ims_ws.php` | 8 s (รวมใน SCG timeout) | ไม่พบ | `SCG.2022-11-24.properties`, `SCG.server.BRK.properties` |
| INT-05 | **PCF** | HTTP | `http://10.99.11.68:8080`, `http://10.100.11.68:8080` | 8 s | ไม่พบ | `SCG*.properties` |
| INT-06 | **SMS Gateway** | SOAP over HTTPS | `https://10.99.210.48:18310/SendSmsService/services/SendSms`, `10.99.214.44:18310` | ไม่พบ | ไม่พบ | `WOM*.properties`, `sendsms_process.php` |
| INT-07 | **CRM (callback)** | SOAP | `http://10.36.1.48:8080/CallBackWebService/CallBackWebService`, `10.36.1.58:8080` | `ConnectionTimeOut` 4 / 400 s (worker) | ไม่พบ | `WOM*.properties` |
| INT-08 | **iSAg** | HTTP | `http://10.100.141.195/ocs/event.php`, `10.100.141.142`, `10.100.141.182` | 4 s (worker) | ไม่พบ | `WOM*.properties` |
| INT-09 | **WO-RTC** | HTTP | `http://10.100.75.32:9090/rwo_firstactivate`, `10.100.75.32:6590/reliability_ngm`, `10.100.75.4/rewo/woChangeOffering` | 4 s | ไม่พบ | `WOM.properties`, `WOM.server.properties` |
| INT-10 | **Comverse SubscriberService** | SOAP | `http://10.100.130.150:8001/services/SubscriberService` | ไม่พบ | ไม่พบ | `process_credit.php` |
| INT-11 | **UVC** | SOAP | `http://10.100.72.195:8181/services/UvcServices` | 20 s | ไม่พบ | `OCS*.properties` |
| INT-12 | **HSS9860 / SDPBasicServices / WoServicesPort** (self-hosted SOAP) | SOAP | `http://127.0.0.1:8000/cat_wom/services/...` | 10 / 30 s | ไม่พบ | `PROV.properties` |
| INT-13 | **Internal PHP** (`adjustment_sms.php`, `event_dummy.php`) | HTTP | `http://10.100.74.21/cat_rtc_om/...`, `http://127.0.0.1/...` | ไม่พบ | ไม่พบ | Java source + `WOM.properties` |
| INT-14 | **Oracle DB** | JDBC thin | `jdbc:oracle:thin:@10.100.74.71:1521/rtcdev.cattelecom.com` | `MaxQueryTimeout=5`, `GetConnectionTimeout=10`, pool 4–32 | — | `DB.properties` |

---

## 2. Operation Classification (สำคัญที่สุด — กำหนด retry ได้หรือไม่)

| Integration | Operation | ประเภท | Auto-retry ปลอดภัย? | เหตุผล |
|---|---|---|---|---|
| INT-01 HLR | `LST …` (query) | Read-only | ✅ ได้ (มี retry=3 อยู่แล้ว) | ไม่เปลี่ยน state |
| INT-01 HLR | `MOD`/`ADD`/`ACT`/`DEA`/`SUSPEND`/`RESUME` | **Non-idempotent network mutation** | ❌ **ห้าม** | เปลี่ยน state เครือข่ายจริง, ไม่มี request-id |
| INT-01 HLR | `LST` หลัง `MOD` (verify) | Read-after-write | ✅ (เฉพาะ verify) | — |
| INT-02 CBS | `CreateSubscriber`, `CreateCustomer`, `CreateAccount` | Non-idempotent write | ❌ เว้นแต่มี dedup key (CLR-035) | duplicate subscriber |
| INT-02 CBS | `ChangeSubStatus`, `ChangeSubOffering`, `ChangeCreditLimit` | Idempotent write (โดยธรรมชาติ) | ⚠️ ต้องพิสูจน์ | ผลซ้ำอาจเท่าเดิม แต่ event ที่เกิดซ้ำไม่เท่า |
| INT-02 CBS | `Recharge`, `TransferBalance`, `FeeDeduction`, `Adjustment` | **Financial / charging** | ❌ **ห้าม** | เสียเงินซ้ำ |
| INT-02 CBS | `RechargeRollBack` | Compensation | ✅ (ออกแบบมาเพื่อชดเชย) | — |
| INT-03 SCG | `BasicServices` (SDP lookup/provision) | Mixed | ❌ ยังไม่พิสูจน์ | — |
| INT-04 IMS | SPG operation | Mixed | ❌ ยังไม่พิสูจน์ | — |
| INT-05 PCF | PCF operation (`AddSub`/`DelSub`) | Non-idempotent | ❌ | — |
| INT-06 SMS | `SendSms` | **Irreversible** (ส่งแล้วส่งเลย) | ❌ **ห้าม** | SMS ซ้ำ = รบกวนลูกค้า + มีค่าใช้จ่าย |
| INT-07 CRM callback | Notify order status | Idempotent (ถ้า consumer ทน duplicate) | ⚠️ ต้องยืนยันกับ CRM | — |
| INT-08 iSAg | event notify | Idempotent (?) | ⚠️ | — |
| INT-09 WO-RTC | activate / reliability | Non-idempotent | ❌ | — |
| INT-10 Comverse | `SubscriberUpdateBalanceInstance` | **Financial** | ❌ | ปรับยอดซ้ำ |
| INT-13 Internal PHP | `adjustment_sms` (สร้าง event + SMS) | Non-idempotent | ❌ | duplicate event |
| INT-14 Oracle | DML | ขึ้นกับ transaction | ✅ ถ้า transactional | — |

> 🚩 **สรุป:** มี **อย่างน้อย 6 integration** ที่มี operation แบบ financial/irreversible/non-idempotent → **ห้ามใช้ retry แบบ generic**

---

## 3. Reliability Matrix (ต่อ integration)

### INT-01 — HLR / UDM

| Field | ค่า | สถานะ |
|---|---|---|
| Business purpose | query validity/lock/barring; provisioning (activate/suspend/change) | Confirmed |
| Protocol | Telnet, port 7776 | Confirmed (config) |
| Request/Response | text command / text screen-scrape | Confirmed (source) |
| Authentication | `user`/`password` (ค่าใน properties — **ห้ามคัดลอกเข้าเอกสาร**) | Confirmed (وجود), ค่า = secret |
| Network dependency | route + firewall ไป 7776 | **Unverified** |
| Timeout | 3/10/50 s | Confirmed |
| Retry | 3 (มีอยู่) — ใช้ได้กับ read เท่านั้น | Confirmed (existing) |
| Idempotency | **ไม่มี key** | Confirmed gap |
| Duplicate handling | ไม่มี — command ซ้ำ ممکن | Confirmed gap |
| Error mapping | screen text → `ERROR_MESSAGE_ID` (`InsertEvent.LogHlrValidityWithVerify`) | Confirmed (บางส่วน) |
| Circuit breaker | ❌ ไม่มี | Proposed |
| Compensation | ไม่มี (network change ต้อง manual) | **Gap** |
| Reconciliation | `HLR_VALIDITY` table เก็บผลล่าสุด | Confirmed (มี mechanism) |
| Manual recovery | UNKNOWN (ไม่มี runbook) | **CLR-042** |
| Owner | Network Ops | UNKNOWN |

**Policy ที่เสนอ:** read = retry 3 + backoff; mutation = **ไม่ retry อัตโนมัติ**, timeout สั้น, fail → `MANUAL_REVIEW`, operator ยืนยันสถานะจริงก่อนทำซ้ำ (CLR-026)

### INT-02 — Huawei CBS / OCS

| Field | ค่า | สถานะ |
|---|---|---|
| Business purpose | subscriber lifecycle, balance, offering, credit limit | Confirmed |
| Protocol | SOAP (JAX-RPC client, `com/huawei/**`) | Confirmed |
| Auth | `User`/`Password` ใน properties + SOAP header? | ต้องยืนยัน (WS-Security?) |
| Timeout | 20 s | Confirmed |
| Retry | ไม่พบ | Confirmed gap |
| Idempotency | มี `EXTERNAL_FILE_RECORD_NR` (ใช้ dedup ภายใน) | Confirmed (มี field), กฎ = **CLR-035** |
| Duplicate handling | dedup ด้วย `EXTERNAL_FILE_RECORD_NR` prefix `WS`/`OTA` (ใน `InsertEvent.FilterAndNotifyEvent`) | Confirmed (มี logic) |
| Error mapping | SOAP fault → event error (`EVENT_CLASS_CODE=1`) | Confirmed |
| Compensation | `RechargeRollBack` มีเฉพาะ recharge | Confirmed (จำกัด) |
| Reconciliation | ไม่พบ job | **Gap** |
| Manual recovery | UNKNOWN | CLR-042 |

**Policy ที่เสนอ:** financial ops (`Recharge`/`TransferBalance`/`FeeDeduction`/`Adjustment`) = **no retry**, ต้องมี idempotency key จาก business ก่อน; non-financial change = retry แบบจำกัด เฉพาะเมื่อได้ dedup key

### INT-03/04/05 — SCG(SDP) / IMS(SPG) / PCF

| Field | ค่า |
|---|---|
| Business purpose | provisioning service data (SDP), IP session (SPG), policy (PCF) |
| Timeout | 8–10 s |
| Retry | ไม่พบ |
| Idempotency | ไม่ยืนยัน |
| Duplicate handling | ไม่ยืนยัน |
| Error mapping | ไม่ยืนยัน |
| Compensation | ไม่ยืนยัน |
| Reconciliation | ไม่ยืนยัน |
| Manual recovery | UNKNOWN |
| Owner | Network Ops |
| หมายเหตุ | `Simulator=y` ใน dev config → มี simulator mode (ดีต่อ test) |

**Policy:** ยังกำหนดไม่ได้ — ต้องได้ operation semantics จากเจ้าของระบบ (CLR-042)

### INT-06 — SMS Gateway

| Field | ค่า |
|---|---|
| Business purpose | แจ้งลูกค้า (ทุก event type 500 ที่ route = SMS) |
| Auth | SOAP header (`com:Authorization`?) — ต้องยืนยัน |
| Timeout | ไม่พบ (default) |
| Retry | ไม่พบ |
| Idempotency | ไม่มี |
| **Irreversible** | ✅ ส่งแล้วส่งเลย |
| Compensation | ไม่ได้ (ได้แต่ยอมรับ) |
| Reconciliation | ไม่มี |
| Manual recovery | UNKNOWN |

**Policy:** at-most-once ต่อ message id ภายใน; failure → log + queue สำหรับ **operator ตัดสินใจ** ไม่ retry อัตโนมัติ; ต้อง dedup ที่ระดับ business (`msisdn + event_id`)

### INT-07/08/09 — CRM callback / iSAg / WO-RTC (notification)

| Field | ค่า |
|---|---|
| Business purpose | แจ้งผล operation ให้ระบบปลายทาง |
| Protocol | SOAP (CRM) / HTTP (iSAg, WO-RTC) |
| Retry | ไม่พบ |
| Idempotency | ขึ้นกับปลายทาง — **ต้องยืนยัน** |
| Error mapping | event `CASCADE_CARRIER_CODE` |
| Reconciliation | ไม่มี |
| Manual recovery | UNKNOWN |

**Policy:** notification = **at-least-once + idempotency ที่ปลายทาง** ถ้าปลายทางยืนยันได้; ถ้ายืนยันไม่ได้ → at-most-once + dead-letter สำหรับ manual replay

### INT-10 — Comverse SubscriberService (credit balance)

| Field | ค่า |
|---|---|
| Business purpose | ปรับ balance instance เมื่อ credit limit เปลี่ยน |
| Protocol | SOAP (`com:SubscriberUpdateBalanceInstance`) |
| **Financial** | ✅ |
| Retry | ❌ ห้าม |
| Compensation | ต้องออกแบบ (CLR-042) |
| Note | `process_credit.php` **update `CUSTOMER` ก่อน** แล้วจึงเรียก Comverse → ถ้า Comverse fail ข้อมูลไม่ตรงกัน (dual-state) |

**Policy:** ต้องเปลี่ยนลำดับเป็น "prepare → call → commit" หรือออกแบบ compensation; **ห้าม retry** จนกว่าจะพิสูจน์ idempotency ของ Comverse (CLR-053 ใหม่)

### INT-14 — Oracle

| Field | ค่า |
|---|---|
| Timeout | query 5 s, get connection 10 s, pool 4–32 |
| Retry | connection retry ไม่พบ |
| Transaction | ขึ้นกับโค้ด (PHP ไม่พบ explicit transaction ใน `process_credit.php`) |
| **ความเสี่ยง** | PHP หลาย statement โดยไม่มี transaction → partial write |

---

## 4. ตารางสรุป Recovery Policy (ข้อเสนอ — ยังไม่ใช่ decision)

| Integration | Read retry | Write retry | Duplicate strategy | Failure → | ต้องได้อะไรก่อน finalize |
|---|---|---|---|---|---|
| HLR | 3 + backoff | ❌ | verify ก่อนทำซ้ำ | MANUAL_REVIEW | CLR-026 |
| CBS (non-financial) | 2 | 2 (ถ้ามี dedup) | `EXTERNAL_FILE_RECORD_NR` | RETRY_PENDING → DEAD_LETTER | CLR-035 |
| CBS (financial) | 2 | ❌ | idempotency key (ต้องการ) | MANUAL_REVIEW | CLR-035 + owner |
| SCG/IMS/PCF | 2 | ❌ | UNKNOWN | MANUAL_REVIEW | CLR-042 |
| SMS | n/a | ❌ | msg id | DEAD_LETTER + operator | CLR-042 |
| CRM/iSAg/WO-RTC | 2 | 2 (ถ้าปลายทาง idempotent) | event id | DEAD_LETTER | CLR-042 |
| Comverse | 2 | ❌ | UNKNOWN | MANUAL_REVIEW | CLR-053 |
| Internal PHP | 2 | ❌ | event id | DEAD_LETTER | CLR-046 |
| Oracle | 3 (connect) | ตาม transaction | idempotency key (new system) | FAILED | — |

---

## 5. Observability ที่ต้องมีต่อ integration

| สิ่งที่วัด | ทำไม |
|---|---|
| success/failure rate ต่อ operation | รู้ว่าปัญหาอยู่ที่ระบบไหน |
| latency p50/p95/p99 ต่อ operation | เทียบ timeout |
| timeout count | ปรับ timeout อย่างมีหลักฐาน |
| retry count + final outcome | ตรวจว่า retry ไม่ทำให้แย่ลง |
| duplicate detected count | วัดคุณภาพ idempotency |
| circuit breaker state | รู้ว่าเปิด/ปิด |
| queue depth / dead letter size | backpressure |
| correlation id ต่อ business operation | trace ข้ามระบบ |

---

## 6. สิ่งที่ห้าม

| ❌ | เหตุผล |
|---|---|
| Retry policy กลางตัวเดียว | B3: recovery ต่างกันต่อระบบ |
| Auto-retry financial operation | เสียเงินซ้ำ |
| Auto-retry HLR mutation | state เครือข่ายผิดโดยไม่มีใครรู้ |
| ประกาศ "exactly-once" | ไม่มีหลักฐาน (constraint 14) |
| ตั้ง timeout สั้นกว่า legacy โดยไม่วัด | consumer พึ่ง timeout เดิม |

---

## 7. Open Items

| ID | เรื่อง | Owner |
|---|---|---|
| CLR-026 | HLR/UDM command ที่ห้าม automate | Network Ops |
| CLR-035 | dedup key ของ CBS inbound | CBS owner |
| CLR-042 | failure/recovery policy ต่อ integration | Integration Owner + Ops |
| CLR-044 | network flow/port/TLS | Network |
| CLR-053 | Comverse idempotency + compensation (**ใหม่**) | OCS/Comverse owner |
| CLR-054 | runbook/manual recovery ที่มีอยู่จริง (**ใหม่**) | Ops |

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | กำหนด reliability profile ต่อ integration (timeout/retry/idempotency/compensation) |
| **Scope** | 14 integration ที่พบใน config + source |
| **Evidence / Source** | config properties (host/port), call sites, `WorkerChild`, `WOM*.properties` |
| **Decision / Recommendation** | retry ตาม operation class (อ่านซ้ำได้/เขียนซ้ำไม่ได้); financial = no auto-retry |
| **Open Questions** | CLR-042 (owner), CLR-048 (WO/SCG), CLR-053 (Comverse), CLR-055 (event ค้าง) |
| **Risks** | retry ผิดประเภท → double charge/double provision |
| **Acceptance Criteria** | ทุก integration มี owner + timeout + retry + failure handling + reconciliation |
| **Related Documents** | `event-processing-state-machine.md`, `integration-recovery-runbook.md`, ADR-017 |
