# 04 — Security Assessment

ผลลัพธ์ของ **Phase 4: SECURITY ASSESSMENT**

| ไฟล์ | เนื้อหา |
|---|---|
| [`01-security-assessment.md`](01-security-assessment.md) | 26 findings (Critical/High/Medium/Low) + remediation + verification |

## ข้อจำกัดสำคัญ (ต้องอ่าน)

> ❗ **การประเมินนี้เป็น Static Analysis จาก source code เท่านั้น**
> - ❌ ไม่มีการยิง attack ไปที่ระบบ Production
> - ❌ ไม่มีการเชื่อมต่อ database จริง
> - ❌ ไม่มีการ execute legacy code (รวมถึง PHP ที่ obfuscate)
> - ⚠️ Dynamic confirmation ต้องทำใน isolated environment (Phase 0 ของ roadmap)

## สรุปตามความรุนแรง

| Severity | จำนวน | ID |
|---|---|---|
| 🔴 Critical | **4** | SEC-001, SEC-002, SEC-008, SEC-010 |
| 🟠 High | **10** | SEC-003, SEC-004, SEC-005, SEC-006, SEC-007, SEC-009, SEC-013, SEC-015, SEC-017, SEC-019 |
| 🟡 Medium | **9** | SEC-011, SEC-012, SEC-014, SEC-016, SEC-018, SEC-020, SEC-021, SEC-022, SEC-024 |
| 🔵 Low | **3** | SEC-023, SEC-025, SEC-026 |
| **รวม** | **26** | |

## Top 5 ที่ต้องแก้ทันทีแม้ยังไม่ Modernize

1. **SEC-001** — `execData.php`/`getdata.php` ยอมให้ client ส่ง SQL เข้ามา → ระบบทั้งหมดถูกยึดได้
2. **SEC-002** — endpoints PHP ส่วนใหญ่ไม่ตรวจ session → เข้าถึงข้อมูลโดยไม่ต้อง login
3. **SEC-010** — file upload validation บกพร่อง → อัปโหลดไฟล์ executable ได้
4. **SEC-006/007** — credential อยู่ใน web root
5. **SEC-008** — Axis admin password เป็นค่า default + users.lst plaintext
