# Spike 1 — Spring Boot / Java / SOAP Stack Compatibility

| | |
|---|---|
| **Purpose** | พิสูจน์ว่า Spring Boot + Java LTS + SOAP stack ที่เป็น candidate สามารถรัน legacy SOAP contract (Axis 1.x, `javax`-era types) ได้ก่อน finalize version |
| **Scope** | Java LTS × Spring Boot × Jakarta × SOAP stack × Oracle JDBC — **non-production เท่านั้น** |
| **Evidence / Source** | ADR-003 (U-1…U-7, S-1…S-8), `legacy/java/cat_wom/WEB-INF/server-config.wsdd` (43 `java:RPC` services), `web.xml` (Servlet 2.3 DTD), `axis.jar.old`, `WEB-INF/lib` |
| **Decision / Recommendation** | **ห้าม finalize Spring Boot/Java version** ก่อน spike นี้ผ่านครบ S-1…S-8 และมีผลทดสอบจริง |
| **Status** | **`NOT_EXECUTED`** — เอกสารนี้เป็น **แผน** ไม่ใช่ผลการทดสอบ |
| **วันที่** | 2026-12-02 |
| **Related** | ADR-003, ADR-013, `database/oracle-compatibility-test-plan.md`, `technical-spikes/spike-api-contract-test-harness.md`, `api/02-api-compatibility-strategy.md` |

> ❗ **ห้ามใส่ผลลัพธ์สมมติในเอกสารนี้** — ทุกช่องผลลัพธ์ต้องเป็น `PENDING` จนกว่าจะรันจริงและแนบ log

---

## 1. ปัญหาที่ต้องพิสูจน์

| # | ปัญหา | หลักฐาน | ความเสี่ยงถ้าไม่พิสูจน์ |
|---|---|---|---|
| P-1 | Axis 1.x ใช้ `javax.*` แต่ Spring Boot 3+/4 ใช้ `jakarta.*` | `web.xml` (Servlet 2.3), `axis.jar.old` | SOAP stack รันบน Boot ใหม่ไม่ได้ → ต้องมี sidecar |
| P-2 | legacy SOAP message ถูก generate จาก WSDL ของ Huawei (JAX-RPC) | `com/huawei/**` (generated types) | namespace/element order เปลี่ยน → consumer พัง |
| P-3 | Boot 4.2 ต้อง Java 17–27 | ADR-003 | เลือก Java ผิด → ต้องเริ่มใหม่ |
| P-4 | Oracle 12.2 + JDBC driver รุ่นใหม่ | `DB.properties` (`oracle.jdbc.driver.OracleDriver`) | driver ไม่รองรับ → ต้องใช้รุ่นเก่า/กลาง |
| P-5 | Boot 4.x = Spring Framework 7 / Jakarta EE 11 / Jackson 3 / JUnit 6 | ADR-003 | ecosystem/tooling ไม่พร้อม |

---

## 2. Candidate Matrix (ต้องทดลองจริงทุกช่องที่ทำได้)

### 2.1 Runtime candidate

| Candidate | Java | Spring Boot | Servlet API | เหตุผลที่เป็น candidate | สถานะทดสอบ |
|---|---|---|---|---|---|
| C-1 | 21 (LTS) | 3.5.x | `javax`→`jakarta` bridge ต้องประเมิน | LTS ที่ stable ที่สุด | `PENDING` |
| C-2 | 25 (LTS) | 4.2.x | Jakarta EE 11 | candidate หลักตาม ADR-003 | `PENDING` |
| C-3 | 21 | 4.2.x | Jakarta EE 11 | แยกผลของ Java vs Boot | `PENDING` |

> ❗ ห้ามตัด candidate ใดออกก่อนมีผลทดสอบ — และห้ามเพิ่ม candidate โดยไม่มีเหตุผลบันทึก

### 2.2 SOAP stack candidate

| Stack | ข้อดี | ข้อเสียที่ต้องทดสอบ | สถานะ |
|---|---|---|---|
| Apache CXF | รองรับ WS-* , JAX-WS, ทำงานบน Jakarta | ต้อง map WSDL เดิม, namespace fidelity | `PENDING` |
| Apache Axis2 | ใกล้เคียง Axis 1 มากที่สุด | Jakarta compatibility, maintenance | `PENDING` |
| Sidecar (legacy Axis รันแยก container) | contract fidelity สูงสุด (รันโค้ดเดิม) | เพิ่ม deployment, security boundary | `PENDING` |

**เกณฑ์เลือก:** contract fidelity > ความสดใหม่ของ stack — ถ้า CXF/Axis2 ทำให้ response ต่างจาก legacy แม้แต่นิดเดียว ต้องพิจารณา sidecar

---

## 3. Spike Items (S-1…S-8 จาก ADR-003) — แผนดำเนินการ

| ID | สิ่งที่ทดสอบ | วิธี | ผลลัพธ์ที่ต้องได้ | ผลทดสอบ |
|---|---|---|---|---|
| S-1 | Java LTS + Boot bootstrapping | สร้าง minimal app ต่อ candidate, build + run | app เริ่มได้, version report | `PENDING` |
| S-2 | Jakarta Servlet / `javax` boundary | ลอง compile โค้ดที่อ้าง `javax.servlet` | ระบุจุดที่ต้องแก้ + ทางเลือก | `PENDING` |
| S-3 | SOAP stack: deploy WSDL เดิม | import WSDL ของ `BcServices*` 1–3 ตัวลงแต่ละ stack | WSDL deploy ได้/ไม่ได้ + error | `PENDING` |
| S-4 | SOAP response fidelity | เทียบ response ของ legacy vs stack ใหม่ (payload คงที่, synthetic) | diff report (namespace/order/encoding) | `PENDING` |
| S-5 | JAX-RPC generated types | ใช้ type จาก `com/huawei/**` กับ stack ใหม่ | compile/run ได้หรือต้อง regenerate | `PENDING` |
| S-6 | Oracle JDBC บน candidate | ต่อ Oracle **sandbox/non-prod** (ถ้ามี) ด้วย driver ที่องค์กรอนุมัติ | connect + query + `NUMBER(17,2)`/`DATE` behavior | `PENDING` (blocked ถ้าไม่มี sandbox) |
| S-7 | Container | build image, run ใน local K8s/kind (**ไม่ deploy จริง**) | image รันได้, memory baseline | `PENDING` |
| S-8 | Security/support lifecycle | ตรวจ OSS support window + CVE ของ stack/เวอร์ชัน | ตาราง support window | `PENDING` |

> S-6 ถูกบล็อกด้วย CLR-014 (Oracle version/sandbox) — **ห้ามใช้ production แทน**

---

## 4. Acceptance Criteria ของ Spike

| # | เกณฑ์ | ผ่านเมื่อ |
|---|---|---|
| AC-1 | ทุก candidate ที่ยังอยู่ใน consideration ถูกทดสอบ S-1…S-5 | มี log/screenshot/diff แนบ |
| AC-2 | SOAP fidelity: response ตรงกับ legacy (ยกเว้น field ที่ประกาศเป็น dynamic) | diff report = 0 |
| AC-3 | ระบุได้ว่าใช้ stack ใด (CXF/Axis2/sidecar) พร้อมเหตุผล | decision record |
| AC-4 | ระบุ version สุดท้าย + support window | ตาราง |
| AC-5 | ระบุ workaround ที่ต้องใช้ (ถ้ามี) + ผลต่อ timeline | list |
| AC-6 | ผลถูกบันทึกใน ADR-003 (revise) หรือ ADR ใหม่ | ADR updated |

> ถ้า AC-2 ไม่ผ่านทุก stack → **ข้อสรุปที่อนุญาต** คือ "ใช้ sidecar" หรือ "เลื่อนการ port SOAP" — **ห้ามสรุปว่า contract เปลี่ยนได้**

---

## 5. วิธีรายงานผล (บังคับ)

```
spikes/spike-1/
  candidates.md          # candidate + เหตุผล
  s1-bootstrap.log
  s2-javax-jakarta.md
  s3-wsdl-deploy/<stack>/
  s4-diff/<stack>/report.md
  s5-types.md
  s6-oracle.md           # หรือ BLOCKED + เหตุผล
  s7-container.md
  s8-support.md
  RESULT.md              # สรุป + recommendation
```

**RESULT.md ต้องมี:** ตาราง candidate × spike, ข้อสรุป, ข้อจำกัด, และสิ่งที่ **ยังไม่พิสูจน์**

---

## 6. Open Questions

| ID | คำถาม | Owner | สถานะ |
|---|---|---|---|
| ADR-003 U-1 | SOAP stack สุดท้าย | Architect | OPEN |
| CLR-014 | Oracle version/sandbox | DBA | OPEN |
| CLR-031 | ใช้ Oracle XE/Free เป็น compatibility sandbox ได้หรือไม่ | Architect + DBA | OPEN |
| CLR-012 (เดิม) | ทีมมีทักษะ Java 25/Boot 4 หรือไม่ (ISM-12) | Eng Mgmt | OPEN |
| — | ใครเป็นเจ้าของ spike นี้ | Eng Mgmt | **UNKNOWN** |

---

## 7. Risks

| Risk | ระดับ | การลด |
|---|---|---|
| ไม่มี Oracle sandbox → S-6 บล็อก | **High** | ทำ S-1…S-5 ก่อน; S-6 แยก |
| SOAP fidelity ทำไม่ได้บน stack ใหม่ | **High** | sidecar เป็น fallback ที่ถูกต้อง |
| Spike กลายเป็น prototype ที่ถูกนำไปใช้ production | Medium | ระบุชัดว่า spike code ทิ้งได้ |
| ใช้เวลานานโดยไม่มี timebox | Medium | timebox ต่อ candidate + รายงานกลางทาง |

---

## 8. Acceptance ของเอกสารนี้ (ใน Phase 3)

| # | เกณฑ์ |
|---|---|
| 1 | ระบุ candidate + spike items ครบ |
| 2 | ไม่มีผลทดสอบที่แต่งขึ้น (ทุกช่อง `PENDING`) |
| 3 | ระบุ acceptance criteria ที่วัดได้ |
| 4 | ระบุ owner + blocker |
| 5 | สอดคล้องกับ ADR-003 (ไม่เปลี่ยน decision) |

---

## 9. Related Documents

- `adr/ADR-003-spring-boot-and-java-version.md` — decision + U/S items
- `adr/ADR-013-database-compatibility.md` — Oracle compatibility levels
- `database/oracle-compatibility-test-plan.md` — OC tests
- `technical-spikes/spike-api-contract-test-harness.md` — harness ที่ใช้เทียบ SOAP
- `roadmap/sprint-readiness-checklist.md` — Gate B
