# ADR-003 (REVISED) — Java & Spring Boot Compatibility (Version NOT Finalized)

| | |
|---|---|
| **Status** | **PROPOSED — version not finalized** (เปลี่ยนจาก "APPROVED (version proposed)")
| **POC evidence** | ใช้ **Java 25.0.4.1 + Spring Boot 4.2.0** สร้าง POC จริงแล้ว (ดู §9) — ยังไม่ถือว่า finalize สำหรับ production |
| **Date** | 2026-12-01 (revised) |
| **Supersedes** | ADR-003 ฉบับเดิม (ระบุ 4.2.x / Java 25 เป็นข้อสรุป) |
| **Related** | ADR-002, ADR-011, ADR-013, ADR-015 · `adr/ADR-015` (SOAP contract), `risk-register.md` |

---

## 1. Decision (ณ ระดับที่อนุมัติได้)

**อนุมัติ:**
- ใช้ **Spring Boot** เป็น backend framework
- ใช้ **Java LTS** เท่านั้น (ไม่ใช้ non-LTS ใน production)
- การเลือก **major/minor version ต้องมีหลักฐานจาก compatibility spike ก่อน** (ข้อ 6)
- ห้าม finalize version จาก "รุ่นล่าสุด" หรือ popularity

**ยังไม่ finalize:** คู่ (Java, Spring Boot) ที่จะใช้จริง

---

## 2. หลักฐานที่ตรวจสอบแล้ว (VERIFIED)

| ข้อ | หลักฐาน | แหล่ง |
|---|---|---|
| Boot 4.2.0 ต้อง Java ≥17 และรองรับถึง Java 27, ต้อง Spring Framework 7.1+ | ยืนยัน | docs.spring.io/spring-boot/system-requirements |
| Spring Framework 7 = Jakarta EE 11 (Servlet 6.1, JPA 3.2, Bean Validation 3.1), Jackson 3 (2.x deprecated), JUnit 6.0 | ยืนยัน | spring.io blog Spring Framework 7.0 GA |
| Spring Framework 7.x รองรับ JDK 17–25+; 6.2 = JDK 17–25 (OSS ถึง มิ.ย. 2026) | ยืนยัน | Spring Framework Versions wiki |
| Oracle JDBC `ojdbc17.jar` (23.x, 23.6+) certified JDK17/19/21/**25**, JDBC 4.3, Jakarta APIs | ยืนยัน | oracle.com JDBC FAQ + downloads |
| Boot 3.5 OSS support สิ้นสุด 30 มิ.ย. 2026 | ยืนยัน | spring.io support policy (ตรวจในรอบก่อน) |
| Boot 4.0 OSS ถึง 31 ธ.ค. 2026; 4.1 → 31 ก.ค. 2027; 4.2 → 31 ธ.ค. 2027 | ยืนยัน | spring.io support policy |

## 3. หลักฐานที่ **ยังไม่ยืนยัน** (ต้องพิสูจน์ด้วย spike)

| # | ประเด็น | ทำไมสำคัญ | สถานะ |
|---|---|---|---|
| U-1 | **Apache Axis 1.4 (legacy SOAP) ทำงานบน Jakarta EE 11 ได้หรือไม่** — Axis 1.x ใช้ `javax.*` (javax.xml.rpc, javax.servlet) ขณะที่ Boot 4 ใช้ `jakarta.*` | ถ้าไม่ได้ → ต้องใช้ CXF 4.x (Jakarta-native) หรือ Axis2 และ **ต้องพิสูจน์ว่า SOAP contract ไม่เปลี่ยน** (ADR-015) | **UNVERIFIED** |
| U-2 | JAXB / XML binding (jakarta.xml.bind 4.x) กับ payload ของ Huawei CBS ที่ legacy ใช้ | field ordering, namespace, `xsi:nil` อาจเปลี่ยน | UNVERIFIED |
| U-3 | Oracle JDBC 23.x กับ **Oracle server version จริง** (ยังไม่ทราบ — CLR-014) | driver/server compatibility matrix | UNVERIFIED (รอ DBA) |
| U-4 | Third-party libs ที่ legacy พึ่งพา (Axis 1.4, commons-*, log4j 1.x) มี Jakarta-compatible รุ่นหรือไม่ | อาจต้องเขียน adapter ใหม่ | UNVERIFIED |
| U-5 | Java 25 + virtual threads กับ HikariCP/Oracle driver ภายใต้ load จริง | performance/locking | UNVERIFIED |
| U-6 | Testcontainers + Oracle (ถ้าจะใช้) หรือ external sandbox เท่านั้น | test strategy | UNVERIFIED |
| U-7 | Spring Boot 4 modular starters กระทบ dependency management ของทีมหรือไม่ | build complexity | UNVERIFIED |

---

## 4. Compatibility Matrix (ตัวเลือกที่พิจารณา)

| Option | Java | Boot | Jakarta EE | ข้อดี | ข้อเสีย / ความเสี่ยง | สถานะ |
|---|---|---|---|---|---|---|
| **A (candidate)** | 25 LTS | **4.2.x** | 11 | lifecycle ยาวสุด (ถึง 31 ธ.ค. 2027), Java 25 LTS, ojdbc17 certified JDK25 | ต้อง Jakarta migration เต็มรูปแบบ (U-1…U-4), Jackson 3, JUnit 6 | **แนะนำให้ spike** |
| B | 21 LTS | 4.1.x | 11 | เสถียรกว่า (อายุมากกว่า) | OSS ถึง 31 ก.ค. 2027 → ต้อง upgrade ภายใน ~1.5 ปี | ทางเลือก |
| C | 21 LTS | 4.0.x | 11 | — | OSS ถึง 31 ธ.ค. 2026 → **สั้นเกินไป** | ❌ ไม่แนะนำ |
| D | 17/21 | 3.5.x | 9/10 | Axis/javax ใกล้ legacy ที่สุด | OSS **สิ้นสุดแล้ว** (30 มิ.ย. 2026) → security risk | ❌ |
| E | 25 | Quarkus/Micronaut | 11 | native/perf | ไม่ตรง approved decision (Spring Boot) | ❌ |

> ⚠️ ไม่มี option ใด "ปลอดภัยฟรี" — ทุก option ที่ยังมี OSS support ต้องผ่าน Jakarta migration เพราะ legacy เป็น `javax` era

## 5. Legacy-era constraints ที่ต้องจัดการ

| Legacy (ตรวจจาก source) | ผลต่อ version |
|---|---|
| Axis 1.x SOAP (`server-config.wsdd`, 44 `<service>`) | ต้องมี SOAP runtime ที่ Jakarta-compatible หรือ sidecar |
| Bytecode `major=46` (JDK 1.2) | ไม่สามารถรัน legacy class ใน JVM ใหม่ได้ตรง ๆ — ต้อง rewrite/port |
| log4j 1.x, commons-lang 2.x | ต้องแทน (security) — ห้ามพึ่ง legacy jar |
| `XMLDecoder` usage (`ObjectToXml.java:68`) | ต้องไม่อยู่ในโค้ดใหม่ (SEC-019) |
| Xerces/Xalan bundled | ขัดกับ JDK module system — ต้องเอา SOAP stack ใหม่ |

## 6. Compatibility Spike Specification (non-production, ไม่แตะ production)

**ชื่อ:** `spike-boot-java-compat` (throwaway branch/repo, ไม่ merge เข้า main)

| # | การทดลอง | เกณฑ์ผ่าน | หลักฐานที่เก็บ |
|---|---|---|---|
| S-1 | สร้าง Boot 4.2 + Java 25 app (web + actuator) รันบน container | start < 30s, health OK | build log, java -version, image digest |
| S-2 | เปิด SOAP endpoint 1 ตัว (`CheckChangSim` จาก `check_change_sim_ws.php` contract) ด้วย CXF 4.x | response ตรงกับ legacy **ระดับ byte/normalized XML** | diff report |
| S-3 | ลอง Axis 1.4 บน Boot 4 | ผลลัพธ์: ทำงาน/ไม่ทำงาน + error | error trace (บันทึกเป็นหลักฐาน) |
| S-4 | JAXB unmarshal ตัวอย่าง payload CBS จริง (จาก fixture ที่ sanitize) | field ครบ, ไม่มี namespace drift | golden file diff |
| S-5 | ต่อ **Oracle sandbox เท่านั้น** ด้วย ojdbc17 ผ่าน HikariCP | connect + `SELECT 1` + metadata อ่านได้ | driver/server version log |
| S-6 | Testcontainers PostgreSQL 16/17 | test suite ผ่าน | CI log |
| S-7 | Virtual threads + 1,000 concurrent mock calls | ไม่มี starvation/deadlock | latency report |
| S-8 | Boot 4.1 (Option B) ทำ S-1…S-6 ซ้ำ | เปรียบเทียบ effort | comparison table |

**ห้ามใน spike:** ต่อ production Oracle, ใช้ production credential, deploy ขึ้น cluster จริง

**Output:** `spike-report.md` + decision ใหม่ (ADR-003 finalized) ที่อ้างหลักฐาน S-1…S-8

## 7. Consequences

- **บวก:** ตัดสินใจบนหลักฐานจริง ลดความเสี่ยง "Jakarta migration ระเบิดกลาง Sprint 3"
- **ลบ:** ต้องเสียเวลา ~1–2 สัปดาห์ใน Phase 0 สำหรับ spike
- **ถ้า spike ล้มเหลวทั้งหมด:** ต้องกลับมาทบทวนว่า SOAP compatibility ต้องทำผ่าน **separate legacy-compatible service** (sidecar) หรือไม่ — เป็นการเปลี่ยนสถาปัตยกรรม ต้องมี ADR ใหม่ ห้ามเปลี่ยนเงียบ ๆ

## 8. สถานะการอนุมัติ

| รายการ | สถานะ |
|---|---|
| ใช้ Spring Boot | ✅ APPROVED |
| ใช้ Java LTS | ✅ APPROVED |
| Boot 4.2.x + Java 25 | 🟡 **CANDIDATE — รอ spike** (มี POC evidence บางส่วน ดู §9) |
| Jakarta migration approach (CXF vs Axis2 vs sidecar) | 🟡 **OPEN** (U-1) |

## 9. POC evidence (เพิ่มเมื่อ 2026-12)

POC ที่ `apps/backend` ถูกสร้างด้วย **Java 25.0.4.1 (LTS) + Spring Boot 4.2.0** และรันจริง
บน PostgreSQL 17 ผ่าน Docker Compose — ครอบคลุมเฉพาะข้อที่ spike ทำได้โดยไม่ต้องมี
Oracle หรือ SOAP endpoint

| # | การทดลอง | ผลจริง |
|---|---|---|
| S-1 | Boot 4.2 + Java 25 app (web + actuator) บน container | ✅ start/healthy (healthcheck ผ่านใน ~11s), jar รันด้วย `eclipse-temurin:25-jre-alpine` |
| S-3 | Axis 1.4 บน Boot 4 | ❌ ยังไม่ทดสอบ (ไม่มี SOAP endpoint ใน POC) |
| S-5 | Oracle sandbox ด้วย ojdbc17 | ❌ ไม่ได้ทำ — ไม่มี sandbox/credential (ห้ามแตะ production) |
| S-6 | PostgreSQL 16/17 สำหรับ test suite | ✅ integration test ต่อ `wom_poc_test` (PostgreSQL 17) ผ่าน |
| S-7 | Virtual threads + load จริง | ❌ ยังไม่ทดสอบ |
| S-2 / S-4 | SOAP contract + JAXB payload | ❌ ยังไม่ทดสอบ (ติด CLR-036 / ADR-015) |
| S-8 | Boot 4.1 เปรียบเทียบ | ❌ ไม่ได้ทำ |

**สิ่งที่ POC ยืนยันได้:** Jakarta EE 11 + Jackson 3 + Spring Framework 7 ทำงานได้กับ
โมดูล CRUD/JPA ของเรา และ Java 25 + Boot 4.2 build/run/test ได้จริงบนเครื่องพัฒนา

**สิ่งที่ยังยืนยันไม่ได้:** SOAP legacy (Axis/CXF), Oracle JDBC, virtual-thread
performance, และ third-party legacy libraries — **ห้ามสรุปว่า version นี้ finalize แล้ว**
จนกว่าข้อ U-1…U-7 จะมีหลักฐาน
