# ADR-003 — Spring Boot & Java Version

| | |
|---|---|
| **Status** | APPROVED (framework) · **PROPOSED** (version numbers) |
| **Date** | 2026-12-01 |
| **Related** | ADR-001, ADR-011, ADR-012 |

## Context

Legacy Java เป็น bytecode `major 46` (JDK 1.2), Servlet 2.3, Spring ไม่มี — การเลือกเวอร์ชันจึงเริ่มจากศูนย์ และต้องพิจารณา **supported lifecycle**, ecosystem compatibility, security patches และ maintainability ระยะยาว

## Decision

1. **Framework: Spring Boot** (อนุมัติแล้ว)
2. **Java: 25 LTS** (ข้อเสนอ) — หรือ 21 LTS หากมีข้อจำกัดของ vendor/library
3. **Spring Boot: 4.2.x** (ข้อเสนอ — GA 19 พ.ย. 2026)

### หลักฐานประกอบการเลือกเวอร์ชัน (ตรวจ ณ 30 พ.ย. 2026)

| Branch | First GA | OSS support ends | Java range | สถานะ |
|---|---|---|---|---|
| **4.2.x** | 19 พ.ย. 2026 | **31 ธ.ค. 2027** | 17–27 | ✅ แนะนำ (runway ยาวสุดในตระกูล 4.x) |
| 4.1.x | 10 มิ.ย. 2026 | 31 ก.ค. 2027 | 17–26 | ใช้ได้ (runway สั้นกว่า) |
| 4.0.x | 20 พ.ย. 2025 | **31 ธ.ค. 2026** | 17–25 | ❌ ใกล้หมด OSS (≈1 เดือน) |
| 3.5.x | 22 พ.ค. 2025 | 30 มิ.ย. 2026 (ended) | 17–25 | ❌ OSS หมดแล้ว (เหลือ commercial) |
| 3.4.x และต่ำกว่า | — | หมดแล้ว | — | ❌ |

**ข้อกำหนดขั้นต่ำของ Spring Boot 4.2:** Java 17+ (สูงสุด 27), Spring Framework 7.1+, Maven 3.6.3+ / Gradle 8.14+ หรือ 9.x, Servlet 6.1+ (Tomcat 11)

## Consequences

**Positive**
- อยู่ในช่วง OSS support เต็มตลอดแผน modernization (~14 เดือน)
- Java 25 LTS ได้ security update ระยะยาว; รองรับ virtual threads (มีประโยชน์กับ worker I/O-bound เช่น Telnet/SOAP)
- Spring Boot 4.x มี API versioning และ HTTP Service Client (ใช้กับ integration adapters)

**Negative / Risks**
- Spring Boot 4 เป็น major release → ต้องอ่าน migration guide แม้เป็น greenfield (บาง library ยังไม่รองรับ)
- Ecosystem บางตัว (เช่น บาง SOAP stack, Oracle driver integration) ต้องตรวจ compatibility → **R-AR-02 / R-SE-04**
- Java 25 ใหม่อาจมี library ที่ยังไม่รับรอง → fallback = Java 21 LTS (Boot 4.2 รองรับ)
- **ห้ามถือว่าเวอร์ชันที่เสนอนี้ verified** — ต้อง reconfirm ตอน Sprint 0 (CLR-020/ISM-12)

## Alternatives

| ทางเลือก | เหตุผล |
|---|---|
| Spring Boot 3.5 (LTS เชิงพาณิชย์ถึง 2032) | OSS หมดแล้ว; ต้องจ่าย commercial support; ไม่ได้ประโยชน์ระยะยาว |
| Spring Boot 4.0 | OSS หมด 31 ธ.ค. 2026 — ไม่ควรเริ่มใหม่ |
| Quarkus/Micronaut | ไม่ใช่ทิศทางองค์กร; ecosystem ทีมไม่มี |
| คง Java 8/11 | ไม่รองรับ Boot 4; ไม่มี security patch ที่ยอมรับได้ |

## Verification

- `mvn dependency:tree` + Trivy ผ่านเกณฑ์
- Build บน JDK 25 ใน CI matrix (และ JDK 21 เพื่อ fallback)
- ตรวจ `spring-boot-dependencies` BOM version lock (ไม่ override Spring Framework เอง)

## References

- https://endoflife.date/spring-boot (ตาราง lifecycle)
- https://docs.spring.io/spring-boot/system-requirements.html (Java 17–27, Maven/Gradle)
- Spring Boot 4.0 release announcement (first-class Java 25 support)

> ⚠️ ตัวเลข lifecycle ข้างต้นเป็นข้อมูล ณ 30 พ.ย. 2026 — ต้องทบทวนทุก sprint (baseline §8)
