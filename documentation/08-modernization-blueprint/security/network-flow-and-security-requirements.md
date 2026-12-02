# Network Flow & Security Requirements (Direct-to-WOM)

| | |
|---|---|
| **Purpose** | กำหนดข้อมูล network flow ที่ต้องเก็บ และ security requirement ต่อโซน สำหรับสถาปัตยกรรม direct-to-WOM |
| **Scope** | inbound (external → WOM), outbound (WOM → network elements), internal (WOM ↔ Oracle, WOM ↔ broker) |
| **Evidence / Source** | `legacy/java/cat_wom/*.properties` (destinations), `OLR/SCG/OCS/PROV/WOM/DB.properties`, `WEB-INF/web.xml` (ports), `security/external-api-security-boundary.md` |
| **Decision / Recommendation** | **ห้ามออกแบบ ingress/firewall จากสมมติฐาน** — ต้องได้ flow inventory จาก Network ก่อน (CLR-044) |
| **Status** | `REQUIREMENTS_DEFINED — INVENTORY EMPTY (รอ Network/Security)` |
| **วันที่** | 2026-12-02 |
| **Related** | `security/external-api-security-boundary.md`, `api/api-deployment-routing-inventory.md`, `deployment/24x7-high-availability-and-disaster-recovery.md`, `api/api-consumer-inventory-template.md`, ADR-018 |

> 📌 **ไม่ซ้ำกับ `security/external-api-security-boundary.md`:**
> เอกสารนั้น = **วิเคราะห์ control/gap ที่มีอยู่** (ที่มีหลักฐานจาก source)
> เอกสารนี้ = **ข้อกำหนดข้อมูล network flow ที่ต้องเก็บ + security requirement ต่อโซน** เพื่อให้ Network/Security ตอบได้เป็นระบบ

---

## 1. ทำไมต้องมี (บริบทที่ยืนยันแล้ว)

| ข้อเท็จจริง | หลักฐาน | ผล |
|---|---|---|
| External systems เรียก WOM **โดยตรง** | Project Owner decision (B1) | WOM ต้องมี ingress ที่รับ traffic จากภายนอก |
| External API ไม่มี application-layer auth | `security/external-api-security-boundary.md` §1 (S-01…S-06) | control ต้องอยู่ที่ network — หรือไม่มีการป้องกันเลย |
| มี 65 endpoint ที่ต้องตอบ path เดิม | `api/api-deployment-routing-inventory.md` | ingress ต้อง route ได้ทั้ง PHP และ Axis |
| มี outbound ไป 14 ระบบ | `integration/integration-reliability-matrix.md` | ต้องมี egress control + allowlist |
| เปิด `SOAPMonitor` port **5001** | `web.xml` | ต้องยืนยันว่า expose ออกนอกหรือไม่ |
| Context path จริงไม่ยืนยัน | `PROV.properties` ชี้ `127.0.0.1:8000` | production path อาจต่างจาก source |

---

## 2. Flow Inventory Template (กรอกต่อ 1 flow)

```markdown
### FLOW-<ID> — <ชื่อ flow>

| Field | Value | Evidence | Status |
|---|---|---|---|
| Flow ID | FLOW-001 | | |
| ทิศทาง | inbound / outbound | | |
| Source system | | | VERIFIED / UNVERIFIED |
| Source IP / CIDR | | firewall rule | |
| Destination VIP / host | | DNS / LB config | |
| Destination port | | | |
| Protocol | HTTPS / HTTP / SOAP / Telnet / TCP | | |
| TLS | version, termination point, cert owner | | |
| Authentication (network) | mTLS / IP allowlist / none | | |
| Authentication (application) | none (legacy) / OIDC (new) | | |
| Firewall rule ID | | | |
| WAF | ใช้/ไม่ใช้ + policy mode (off/alert/block) | | |
| Network segmentation / zone | DMZ / internal / mgmt | | |
| Rate limit (ปัจจุบัน) | | | |
| DDoS protection | | | |
| Monitoring ที่มี | | | |
| Owner (Network) | | | |
| Owner (Application) | | | |
| หมายเหตุ | | | |
```

---

## 3. Flow ที่ต้องเก็บข้อมูล (รายการขั้นต่ำ)

### 3.1 Inbound — external → WOM

| FLOW | จาก | ไป (path) | Protocol | สถานะ |
|---|---|---|---|---|
| FLOW-IN-01 | Huawei CBS | `/cat_wom/services/BcServices*Port` | SOAP/HTTP | `UNVERIFIED` |
| FLOW-IN-02 | CRM | `/cat_wom/services/CallBackWebServicePort` | SOAP | `UNVERIFIED` |
| FLOW-IN-03 | CRM/WO-RTC | `/cat_wom/services/WoServicesPort` | SOAP | `UNVERIFIED` |
| FLOW-IN-04 | OCS/Comverse | `/cat_wom/services/HSS9860`, `SDPBasicServices` | SOAP | `UNVERIFIED` |
| FLOW-IN-05 | Consumer ที่ไม่รู้ | `/cat_rtc_om/query_validity_rs.php` | REST | **`UNKNOWN` (CLR-036)** |
| FLOW-IN-06 | Consumer ที่ไม่รู้ | `/cat_rtc_om/simota_ws.php/api/...` | REST | `UNKNOWN` |
| FLOW-IN-07 | Consumer ที่ไม่รู้ | `/cat_rtc_om/*_ws.php` (PHP SOAP) | SOAP | `UNKNOWN` |
| FLOW-IN-08 | PHP UI users (operator) | `/cat_rtc_om/*.php` | HTTP(S) | `UNVERIFIED` |
| FLOW-IN-09 | Consumer ที่ไม่รู้ | `/cat_wom/*.jws` | HTTP | `UNKNOWN` (คาด dead) |
| FLOW-IN-10 | Consumer ที่ไม่รู้ | `/cat_rtc_om/getdata.php`, `execData.php` | HTTP | `UNKNOWN` (สำคัญมาก) |
| FLOW-IN-11 | ? | `/cat_wom/util.jsp`, `ThreadList.jsp`, `fingerprint.jsp` | HTTP | `UNKNOWN` (CLR-051) |
| FLOW-IN-12 | ? | `/SOAPMonitor` (port 5001) | HTTP | `UNKNOWN` |

### 3.2 Outbound — WOM → ระบบปลายทาง

| FLOW | ไป | Endpoint (จาก config) | Port | สถานะ |
|---|---|---|---|---|
| FLOW-OUT-01 | HLR/UDM | `10.99.11.66` / `10.100.11.66` | **7776 (Telnet)** | `CONFIRMED (config)` |
| FLOW-OUT-02 | CBS/OCS | `10.100.72.37:8080`, `10.100.67.80:8080` | 8080 | `CONFIRMED (config)` |
| FLOW-OUT-03 | SCG/SDP | `10.100.150.70:8666`, `10.100.152.111:8666`, `10.100.204.111:8666` | 8666 | `CONFIRMED (config)` |
| FLOW-OUT-04 | IMS/SPG | `10.99.14.170:8080/spg` | 8080 | `CONFIRMED (config)` |
| FLOW-OUT-05 | PCF | `10.99.11.68:8080`, `10.100.11.68:8080` | 8080 | `CONFIRMED (config)` |
| FLOW-OUT-06 | SMS Gateway | `10.99.210.48:18310`, `10.99.214.44:18310` | 18310 (HTTPS) | `CONFIRMED (config)` |
| FLOW-OUT-07 | CRM callback | `10.36.1.48:8080`, `10.36.1.58:8080` | 8080 | `CONFIRMED (config)` |
| FLOW-OUT-08 | iSAg | `10.100.141.195/142/182` | 80 | `CONFIRMED (config)` |
| FLOW-OUT-09 | WO-RTC | `10.100.75.32:9090`, `:6590`, `10.100.75.4` | 9090/6590/80 | `CONFIRMED (config)` |
| FLOW-OUT-10 | Comverse | `10.100.130.150:8001` | 8001 | `CONFIRMED (source)` |
| FLOW-OUT-11 | UVC | `10.100.72.195:8181` | 8181 | `CONFIRMED (config)` |
| FLOW-OUT-12 | Oracle | `10.100.74.71:1521` (dev host) | 1521 | `UNVERIFIED` (production ต้องยืนยัน) |

> ✅ outbound IP/port ยืนยันได้จาก config — แต่ **firewall rule ที่อนุญาตจริงยังไม่ยืนยัน**

### 3.3 Internal

| FLOW | ระหว่าง | หมายเหตุ |
|---|---|---|
| FLOW-INT-01 | PHP → Oracle | ใช้ `DB.properties` (account เดียว?) |
| FLOW-INT-02 | Java → Oracle | pool 4–32 |
| FLOW-INT-03 | Java → PHP (`adjustment_sms.php`) | HTTP ภายใน |
| FLOW-INT-04 | New API → Oracle | **ยังไม่มี** (จะเกิดหลัง cutover) |
| FLOW-INT-05 | New API ↔ Broker | **ยังไม่มี** (ADR-005 OPEN) |

---

## 4. Security Requirements ต่อโซน

### 4.1 Zone model (ข้อเสนอ)

```
[External consumers] → [Edge: VIP/WAF] → [DMZ: ingress] → [App: API/UI/worker] → [Data: Oracle]
                                              ↑
                                     [Mgmt: admin/monitoring]
```

| Zone | อนุญาต inbound จาก | ต้องมี control |
|---|---|---|
| Edge | Internet / partner network | WAF, DDoS, TLS termination, IP allowlist |
| DMZ (ingress) | Edge เท่านั้น | TLS re-encrypt หรือ passthrough, rate limit |
| App | DMZ เท่านั้น | network policy (K8s), no egress ยกเว้นที่อนุญาต |
| Data | App เท่านั้น | DB firewall, service account least privilege |
| Mgmt | bastion เท่านั้น | MFA, audit, **ห้าม expose SOAPMonitor** |

### 4.2 Requirements (จัดลำดับตามความเสี่ยง)

| ID | Requirement | เหตุผล | สถานะ |
|---|---|---|---|
| NR-01 | **ห้าม expose `SOAPMonitor` (5001) และ `AdminServlet`** ออกนอก mgmt zone | debug surface | proposed |
| NR-02 | legacy inbound ต้องผ่าน **IP allowlist** ต่อ consumer | ไม่มี app auth | proposed (ต้อง IP จริง) |
| NR-03 | mTLS สำหรับ partner ที่รองรับ (พร้อม transition period) | ลดความเสี่ยง spoofing | proposed |
| NR-04 | rate limit ต่อ source IP + endpoint ที่ edge | ไม่มี rate limit ในแอป | proposed |
| NR-05 | **egress allowlist** ต่อ destination (12 flows) | legacy ออกได้ทุกที่ | proposed |
| NR-06 | App pods ห้ามออก internet โดยตรง | supply chain / exfil | proposed |
| NR-07 | TLS ≥ 1.2, ห้าม cipher weak, ต้องมี cert rotation process | `TLSSocketFactory` custom | proposed |
| NR-08 | DB connection เฉพาะจาก app zone + service account แยก legacy/new | ownership (ADR-020) | proposed |
| NR-09 | ทุก flow ต้องมี owner ทั้ง Network และ Application | ไม่มีเจ้าของ = ไม่มีใครแก้ | required |
| NR-10 | log ที่ edge (source IP, path, status) ต้องเก็บ ≥ 30 วัน และ sanitize | ยืนยัน consumer (CLR-036) | required |

> ❗ NR-01/NR-02/NR-04 เป็น **การเปลี่ยนแปลงที่ไม่แตะ contract** (network layer) แต่ต้องทดสอบว่าไม่ตัด consumer

---

## 5. TLS / Certificate

| หัวข้อ | ต้องได้ข้อมูล | สถานะ |
|---|---|---|
| Termination point (LB/WAF/ingress) | ใคร terminate | `UNKNOWN` |
| Certificate owner | ทีมใด | `UNKNOWN` |
| Certificate lifetime + rotation | ขั้นตอน | `UNKNOWN` |
| Internal TLS (WOM → CBS/SMS) | ใช้ cert อะไร, truststore ไหน | `UNKNOWN` (`TLSSocketFactory` custom) |
| Legacy TLS version | อาจต่ำกว่า 1.2 ในบาง flow | `UNKNOWN` — **ห้ามปิด TLS เก่าก่อนยืนยัน** |

---

## 6. สิ่งที่ต้องขอจาก Network / Security (เป็นทางการ)

| # | ข้อมูล | จากใคร | ใช้ทำอะไร | CLR |
|---|---|---|---|---|
| 1 | Flow diagram: consumer → VIP → server | Network | ingress design | CLR-044 |
| 2 | Firewall rule set (source CIDR → dest:port) | Network | allowlist + verify | CLR-034/041 |
| 3 | WAF policy + mode | Security | รู้ว่ามี control อะไร | CLR-041 |
| 4 | Reverse proxy config | Infra | path rewrite/timeout | CLR-044 |
| 5 | TLS/cert inventory + owner | Security | rotation | CLR-041 |
| 6 | Network segmentation/zone | Network | zone model | CLR-044 |
| 7 | DDoS protection ที่มี | Network | gap | CLR-041 |
| 8 | Egress policy ปัจจุบัน | Network | NR-05 | CLR-044 |
| 9 | Access log 30–90 วัน | Ops | consumer inventory | CLR-036 |

---

## 7. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| CLR-034 | ใครป้องกัน external API | Network + Security | **BLOCKING** |
| CLR-041 | security boundary ของ direct-to-WOM | Network + Security + Ops | **BLOCKING** |
| CLR-044 | network flow inventory | Network + API Owner | OPEN |
| CLR-051 | debug/utility endpoint ที่ expose | Ops + Security | OPEN |
| CLR-060 | consumer ที่ POST เข้า `.php` ตรง | Ops | OPEN |
| CLR-061 | TLS/cert ownership + rotation (**ใหม่**) | Security | OPEN |

---

## 8. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| ไม่มี firewall เลย → DB เขียนได้จากภายนอก | **Critical** | ยืนยันก่อน go-live; ถ้าไม่มีให้ block ที่ ingress ใหม่ |
| ปิด debug port แล้วมีคนใช้ | Medium | access log ก่อน |
| WAF block ตัด consumer | High | alert-only → tune → block |
| Egress ไม่จำกัด → exfil | High | NR-05/NR-06 |
| TLS เก่าถูกปิดก่อน migrate | High | inventory ก่อน |

---

## 9. Acceptance Criteria

| # | เกณฑ์ |
|---|---|
| AC-1 | ทุก flow ใน §3 มีข้อมูลครบตาม template หรือระบุ `UNKNOWN` + owner |
| AC-2 | NR-01…NR-10 มีสถานะ (implemented/planned/rejected + เหตุผล) |
| AC-3 | Zone model ได้รับการยืนยันจาก Network |
| AC-4 | ไม่มี control ใดถูกเปิดแบบ block ก่อนผ่านการทดสอบกับ consumer จริง |
| AC-5 | เอกสารนี้ถูก review ร่วมกับ `security/external-api-security-boundary.md` |

---

## 10. Related Documents

- `security/external-api-security-boundary.md` — gap/control analysis
- `api/api-deployment-routing-inventory.md` — path/context/port
- `api/api-consumer-inventory-template.md` — consumer ต่อ flow
- `deployment/24x7-high-availability-and-disaster-recovery.md` — ingress/VIP HA
- ADR-018 — security boundary decision
