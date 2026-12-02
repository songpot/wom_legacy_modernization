# External API Security Boundary (Direct-to-WOM)

| | |
|---|---|
| **Status** | `ANALYSIS + PROPOSED` — ยังไม่มีข้อมูล network จริง |
| **Context** | Project Owner ยืนยัน (B1) ว่า External Systems เรียก WOM Server **โดยตรง** |
| **Scope** | inbound external REST/SOAP, bridge endpoints, admin surface, outbound trust |
| **วันที่** | 2026-12-02 |

> ❗ **หลักการของเอกสารนี้:** การไม่พบ control ใน source code **ไม่ใช่หลักฐานว่าไม่มี control**
> Source code เก็บ application logic เท่านั้น — firewall, WAF, allowlist, TLS อยู่ที่ network/proxy ซึ่งไม่มีใน repository

---

## 0. สรุปผู้บริหาร (อ่าน 10 บรรทัด)

1. External REST/SOAP endpoint ของ WOM **ไม่มี authentication ระดับ application เลย** (ยืนยันจาก source ทุกไฟล์ที่ตรวจ)
2. PHP และ Java ทั้งคู่ trust ทุก request ที่มาถึง — authorization ขึ้นกับ "สิ่งที่ caller ส่งมา"
3. Bridge endpoints (`getdata`/`execData`) รับ **ชื่อตาราง/คอลัมน์/criteria จาก request** → ถ้าถึงได้ = เขียน/อ่าน DB ได้ตามสั่ง
4. ไม่มี CSRF/Origin check, ไม่มี rate limit ในระดับแอป, ไม่มี request size limit ที่พบ
5. Axis เปิด `AdminServlet` และ `SOAPMonitor` (port 5001) → ต้องปิดในระบบใหม่
6. ไม่มีข้อมูล firewall/WAF/VIP/TLS → **ยังสรุปไม่ได้ว่าปัจจุบันปลอดภัยหรือไม่** (CLR-034/041/044)
7. ระบบใหม่ **ห้าม** เพิ่ม OIDC ให้ legacy consumer (ADR-007) → ต้องใช้ compensating controls
8. Compensating controls ที่ **ไม่เปลี่ยน contract**: network allowlist, mTLS ที่ ingress, rate limit, anomaly detection, audit
9. ทุก control ที่เสนอต้องพิสูจน์ว่า **ไม่ตัด consumer ที่ถูกต้องออก** ก่อนเปิดใช้
10. สถานะ: `SECURITY_BOUNDARY_INCOMPLETE — รอ Network/Security` (ห้าม declare ว่า secure)

---

## 1. Evidence — สิ่งที่ตรวจแล้วใน source

| # | ข้อค้นพบ | หลักฐาน (ไฟล์/บรรทัด) | ระดับ |
|---|---|---|---|
| S-01 | ไม่มี API key / Bearer / Basic auth ใน entry point PHP ที่ตรวจ | `query_validity_rs.php`, `simota_ws.php` (มีเพียง comment `//Authorization: Bearer {{token}}`), `getdata.php`, `execData.php`, `showDropdown.php`, `getsequence.php` | **Confirmed gap** |
| S-02 | ไม่พบ `HTTP_AUTHORIZATION` / `apache_request_headers` ที่ใช้ตรวจสิทธิ์ | grep ทั่ว `legacy/php` | Confirmed gap |
| S-03 | Axis service ทั้ง 43 ตัวไม่มี handler ผูก (`SimpleAuthenticationHandler` ประกาศแต่ไม่ใช้) | `WEB-INF/server-config.wsdd` | Confirmed gap |
| S-04 | `allowedMethods="*"` ทุก service | `server-config.wsdd` | Confirmed gap (over-exposure) |
| S-05 | `AdminServlet` + `SOAPMonitorService` (port 5001) เปิด | `WEB-INF/web.xml` | Confirmed gap |
| S-06 | `execData.php` รับ `table`, `column`, `values`, `criteria`, `execType` จาก request แล้วต่อสตริง SQL | decoded `execData.php`; `customer.php`/`credit.php` ส่งค่าเหล่านี้ | **Confirmed critical** |
| S-07 | `getdata.php` รับ `table`/`column`/`criteria` + `SELECT TOP 100` | decoded/`api/01` API-RS-008 | **Confirmed critical** |
| S-08 | `adjustment_sms.php` รับ `msisdn`, `type`, `parent_normalised_event_id` ทาง GET และ **ไม่มี auth** | decoded `adjustment_sms.php` | **Confirmed critical** |
| S-09 | `maintain_partition.php` รัน `ALTER TABLE … DROP PARTITION` | decoded `maintain_partition.php` | **Confirmed critical** |
| S-10 | `process_credit.php` ต่อสตริง SQL (`update customer set auto_credit_limit = <ค่า> where id = <id>`) | decoded `process_credit.php` | **Confirmed high** |
| S-11 | PHP login ใช้ MD5 ไม่มี salt และต่อสตริงใน query | decoded `login.php` | Confirmed high |
| S-12 | ไม่พบ Origin/Referer/CSRF token check ใน PHP UI | decoded `credit.php`, `customer.php`, `login.php` | Confirmed gap |
| S-13 | ไม่พบ rate limit / request size limit ในแอป | ทั้ง PHP และ Java | Confirmed (ระดับแอป) |
| S-14 | TLS ฝั่ง outbound ใช้ custom `TLSSocketFactory` และมี comment เรื่อง TLS1.2 บน Java เก่า | `com/png/TLSSocketFactory.java` | ต้องตรวจ trust store |
| S-15 | PHP `nusoap.php` เป็น bundled library เก่า | `legacy/php/cat_rtc_om/nusoap.php` | ต้องตรวจช่องโหว่ library |
| S-16 | `ims_ws.php`/`ocs_converter.php` เป็น proxy ที่ส่งต่อ raw body | decoded `ocs_converter.php` (curl pass-through) | Confirmed (SSRF surface ถ้า endpoint เปลี่ยนได้) |
| S-17 | `check_env.php` เปิดเผยข้อมูลสภาพแวดล้อมหรือไม่ | ยังไม่ตรวจละเอียด | **Unverified** |
| S-18 | **JSP ที่ web root** 7 ไฟล์: `util.jsp` มี DML (`insert into tm_document_numbers`, `insert/update account_history`) + สร้าง JDBC pool; `ThreadList.jsp` (thread dump), `fingerprint.jsp`, `happyaxis.jsp` (Axis internals), `SAM.jsp` | `legacy/java/cat_wom/*.jsp`; `util.jsp:287,457,475,489` | **Confirmed high** (ถ้า reachable) |
| S-19 | `util.jsp` ใช้ `getServletConfig()` ใน declaration block — ทำงานได้เฉพาะเมื่อถูกเรียกผ่าน request | `util.jsp` head | ต้องยืนยันว่าเข้าถึงได้จริง |

---

## 2. Network Flow (ตามข้อมูลที่มี — ยังไม่ยืนยัน)

```mermaid
flowchart LR
  subgraph External["External Systems (consumer)"]
    CBS[Huawei CBS]
    CRM[CRM]
    ISAG[iSAg]
    OCS[Comverse OCS]
    SDP[SCG / SDP]
    IMS[IMS / SPG]
    PCF[PCF]
    SMS[SMS Gateway]
    UNK[Unknown consumers]
  end

  subgraph DMZ["?"]
    FW{{Firewall / WAF / VIP<br/>UNVERIFIED}}
  end

  subgraph WOM["WOM Server"]
    NGINX[Reverse proxy<br/>UNVERIFIED]
    PHPAPP[PHP /cat_rtc_om/*.php]
    AXIS[Java Axis /cat_wom/services/*]
    MON[SOAPMonitor :5001]
  end

  ORA[(Oracle CAT_RTC_OM)]

  CBS -->|SOAP inbound| FW
  CRM -->|SOAP callback| FW
  UNK -->|?| FW
  FW --> NGINX
  NGINX --> PHPAPP
  NGINX --> AXIS
  NGINX -.->|อาจไม่ผ่าน proxy| MON
  PHPAPP --> ORA
  AXIS --> ORA

  CBS <-.->|outbound| AXIS
  AXIS -->|Telnet 7776| HLR[(HLR/UDM)]
  AXIS --> OCS
  AXIS --> SDP
  AXIS --> IMS
  AXIS --> PCF
  AXIS --> SMS
  AXIS --> ISAG
  PHPAPP -->|HTTP| CRM2[CRM notify]
```

**สิ่งที่ยืนยันได้:** outbound destinations (จาก properties — ดู `integration/integration-reliability-matrix.md`)
**สิ่งที่ยังไม่ยืนยัน:** inbound path, firewall, WAF, VIP, TLS termination

---

## 3. Control Assessment (4 หมวดตามที่โจทย์กำหนด)

### 3.1 Existing Controls — **Verified** (เห็นใน source)

| Control | สถานะ | หลักฐาน | หมายเหตุ |
|---|---|---|---|
| Session-based auth สำหรับ PHP UI | ✅ มี | `login.php` → `$_SESSION`, `set_session_permission()` | ใช้กับ UI เท่านั้น ไม่ครอบ API |
| Menu permission (`PROFILE_MENU`) | ✅ มี (ระดับ UI) | `main.php` | **ไม่ใช่ authorization ที่ endpoint** |
| Prepared statement บางจุด | ✅ มีบางส่วน | `adjustment_sms.php` (`$stmt->execute(array($msisdn))`), `process_credit.php` (`$db->prepare`) | ปะปนกับ string concat |
| TLS สำหรับ outbound SMS | ✅ มี | `https://10.99.210.48:18310/...` | trust/validation ไม่ยืนยัน |
| Custom TLS socket | ✅ มี | `TLSSocketFactory.java` | ต้องตรวจ protocol/cipher |

### 3.2 Existing Controls — **Unverified**

| Control | ทำไมยังสรุปไม่ได้ | ต้องได้จาก |
|---|---|---|
| Firewall ระหว่าง consumer → WOM | ไม่อยู่ใน repo | Network |
| IP allowlist | ไม่อยู่ใน repo | Network |
| WAF | ไม่อยู่ใน repo | Security |
| TLS termination ที่ ingress | ไม่อยู่ใน repo | Network/Security |
| Reverse proxy ที่อาจเพิ่ม auth | ไม่อยู่ใน repo | Infra |
| DDoS protection | ไม่อยู่ใน repo | Network |
| DB-level grant separation | ต้องดู `DBA_*` views | DBA |
| Egress control (WOM → network elements) | ไม่อยู่ใน repo | Network |
| Log/monitoring ที่ตรวจ API call | log อยู่ในเครื่องหรือไม่ ไม่ยืนยัน | Ops |

### 3.3 Security Gaps — **Confirmed**

| ID | Gap | ผลกระทบ | ระดับ |
|---|---|---|---|
| GAP-01 | ไม่มี authentication ที่ external API | ใครที่เข้าถึง network ได้ = เรียกได้ | **Critical** |
| GAP-02 | `execData.php` = generic DML จาก request | เขียน/ลบข้อมูลใดก็ได้ใน schema | **Critical** |
| GAP-03 | `getdata.php` = generic SELECT | อ่านข้อมูลใดก็ได้ (PII) | **Critical** |
| GAP-04 | `adjustment_sms.php` ไม่มี auth + เปลี่ยน event/SMS | ปลอม event, ส่ง SMS, ปรับยอด | **Critical** |
| GAP-05 | `maintain_partition.php` DDL จาก web | ทำข้อมูลหาย / DDL โดยไม่ผ่าน change control | **Critical** |
| GAP-06 | SQL injection จาก string concat | RCE ระดับ DB privilege | **Critical** |
| GAP-07 | MD5 password ไม่มี salt | credential compromise | High |
| GAP-08 | ไม่มี CSRF protection ใน UI | operator ถูกหลอกให้ทำรายการ | High |
| GAP-09 | Axis admin + SOAPMonitor เปิด | debug/RCE surface | High |
| GAP-10 | `allowedMethods="*"` | เรียก operation ที่ไม่ตั้งใจ | Medium |
| GAP-11 | ไม่มี rate limit ระดับแอป | abuse/DoS | Medium |
| GAP-12 | ไม่มี authorization ต่อ operation (operator ใดก็ทำได้ถ้าเข้าถึงได้) | insider risk | High |
| GAP-13 | ไม่มี audit ที่ผูก actor (PHP ไม่มี `MODIFIED_BY`) | ตรวจย้อนหลังไม่ได้ | High |
| GAP-14 | PII (MSISDN) ใน log/echo (`simota_ws` echo param) | data leakage | Medium |
| GAP-15 | JSP ที่ web root (`util.jsp`) มี DML + debug pages (`ThreadList`, `fingerprint`, `happyaxis`) | เขียน DB / เห็น internals โดยไม่ต้อง auth | **High** |

### 3.4 Security Improvements — **Proposed** (ต้องอนุมัติ + พิสูจน์ว่าไม่ตัด consumer)

| ID | ข้อเสนอ | เปลี่ยน contract? | ต้องอนุมัติจาก | หมายเหตุ |
|---|---|---|---|---|
| IMP-01 | Network allowlist (source IP) ที่ ingress สำหรับ legacy endpoint | ❌ ไม่เปลี่ยน (network layer) | Network + API Owner | ต้องได้ IP จริงก่อน |
| IMP-02 | mTLS ที่ ingress สำหรับ partner ที่รองรับ | ⚠️ อาจต้องขอ cert จาก partner | API Owner + Consumer | ต้องมี transition period |
| IMP-03 | Rate limit ต่อ source IP/endpoint ที่ ingress | ❌ (ถ้าตั้งสูงกว่า baseline จริง) | API Owner | ต้องวัด traffic ก่อน |
| IMP-04 | ปิด `AdminServlet`, `SOAPMonitor`, `*.jws` บนระบบใหม่ | ⚠️ ถ้ามี consumer ใช้ = breaking | API Owner | ยืนยันด้วย access log |
| IMP-05 | Audit log ทุก legacy API call (WHO=IP, WHAT=operation) | ❌ | Security | ไม่แตะ response |
| IMP-06 | anomaly detection (จำนวน request, pattern) | ❌ | Security/Ops | alert only |
| IMP-07 | ลบ debug echo (`simota_ws`) **หลัง** ยืนยัน consumer | ✅ เปลี่ยน body | API Owner (breaking) | **ห้ามทำก่อนอนุมัติ** |
| IMP-08 | แทน `execData`/`getdata` ด้วย endpoint เฉพาะกิจ เมื่อ UI migrate | ✅ (ปิด endpoint) | API Owner | ต้องรอ consumer = 0 |
| IMP-09 | Parameterized query ทุกจุดใน implementation ใหม่ | ❌ (พฤติกรรมเดิมคงไว้) | — | ต้องรักษา behavior เดิม (เช่น `TOP 100` ซึ่งไม่ใช่ Oracle) |
| IMP-10 | Secret management สำหรับ outbound credential | ❌ | Security | ADR-008 |
| IMP-11 | Log masking ของ MSISDN/IMSI | ❌ | Compliance | CLR-022 |

> ❗ IMP-07 และ IMP-08 เป็น **breaking** — ห้ามทำใน Phase นี้ และห้ามทำก่อนได้ consumer sign-off

---

## 4. Authorization Model ที่เสนอ (ไม่แตะ legacy contract)

```
Layer 0  Network    : allowlist / segmentation / DDoS        (Network)
Layer 1  Transport  : TLS (+ mTLS ถ้า partner รองรับ)         (Ingress)
Layer 2  Request    : rate limit, size limit, schema check    (Ingress/App)
Layer 3  Identity   : ไม่มี OIDC สำหรับ legacy consumer       (ADR-007)
Layer 4  Operation  : allowlist ของ operation ต่อ partner     (App — proposed)
Layer 5  Data       : least-privilege DB account              (DBA)
Layer 6  Audit      : ทุก call → security event               (App)
```

**Layer 4 เป็นข้อเสนอที่ต้องระวัง:** การจำกัด operation ต่อ partner = การเปลี่ยน authorization → **ต้องมี API Owner อนุมัติและต้องไม่ตัด consumer ที่ใช้อยู่**

---

## 5. Threat Model (STRIDE ย่อ)

| Threat | ตัวอย่างในบริบทนี้ | Control ที่มี | Control ที่ขาด |
|---|---|---|---|
| **S**poofing | ปลอมเป็น CBS แล้วเรียก `BcServicesAdjustmentPort` | ไม่มี | allowlist/mTLS (IMP-01/02) |
| **T**ampering | แก้ `msisdn` ใน `adjustment_sms` | ไม่มี | integrity + allowlist |
| **R**epudiation | ไม่รู้ใครสั่งปรับ credit | app log บางส่วน | audit ที่ผูก actor/IP (IMP-05) |
| **I**nformation disclosure | `getdata.php` อ่านตารางใดก็ได้ | ไม่มี | endpoint เฉพาะกิจ (IMP-08) |
| **D**enial of service | ยิง query หนักผ่าน `getdata` | ไม่มี | rate limit (IMP-03) |
| **E**levation | `execData` เขียนตารางที่ไม่มีสิทธิ์ | DB privilege (ไม่ยืนยัน) | least privilege + review |

---

## 6. สิ่งที่ต้องห้ามทำใน Phase นี้

| ❌ | เหตุผล |
|---|---|
| เพิ่ม OIDC/JWT ให้ legacy consumer | ผิด ADR-007 + ตัด consumer |
| เปิด WAF block mode โดยไม่ทดสอบ | ตัด traffic ที่ถูกต้อง |
| ลบ debug echo/เปลี่ยน status code | breaking contract (ADR-015) |
| ปิด `AdminServlet` บน legacy production | นอกขอบเขต Phase นี้ (ห้าม deploy) |
| อ้างว่าระบบปลอดภัยเพราะ "มี firewall" | ยังไม่มีหลักฐาน |

---

## 7. Open Items

| ID | เรื่อง | Owner | สถานะ |
|---|---|---|---|
| CLR-034 | ใครป้องกัน external API (firewall/WAF/allowlist/gateway) | Network + Security | **OPEN (BLOCKING)** |
| CLR-041 | Network security boundary ของ direct-to-WOM | Network + Security + Ops | **OPEN (BLOCKING)** |
| CLR-044 | Network flow inventory (VIP/port/TLS/DNS) | Network + API Owner | **OPEN** |
| CLR-022 | PDPA/GDPR requirement ต่อ MSISDN/IMSI | Compliance | OPEN |
| CLR-051 | `check_env.php` / debug endpoint ที่เปิดอยู่จริง | Ops | OPEN (ใหม่) |

---

## Document Contract

| หัวข้อ | เนื้อหา |
|---|---|
| **Purpose** | กำหนดขอบเขตความปลอดภัยของ external API ที่ระบบภายนอกเรียก WOM โดยตรง |
| **Scope** | REST, bridge, SOAP (NuSOAP/Axis), JSP utilities ที่ reachable |
| **Evidence / Source** | ไม่มี application-layer auth ใน source; path-based dispatch; CLR-034/041 |
| **Decision / Recommendation** | network compensating controls (allowlist/mTLS/VPN) + operation allowlist — ADR-018 |
| **Open Questions** | CLR-034 (control ที่มีจริง), CLR-041 (owner), CLR-044 (IP list) |
| **Risks** | ถ้า network control ไม่มีจริง = ช่องโหว่ระดับ critical |
| **Acceptance Criteria** | ทุก endpoint มี control + เจ้าของ; ไม่มี endpoint ที่ไม่มีทั้ง control และเจ้าของ |
| **Related Documents** | `network-flow-and-security-requirements.md`, ADR-018, `authentication-architecture.md` |
