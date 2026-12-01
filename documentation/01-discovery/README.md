# 01 — Source Code Discovery

ผลลัพธ์ของ **Phase 1: SOURCE CODE DISCOVERY**

| ไฟล์ | เนื้อหา |
|---|---|
| [`01-source-code-inventory.md`](01-source-code-inventory.md) | Inventory ทุกกลุ่มไฟล์ + ไฟล์ที่วิเคราะห์ไม่ได้ |
| [`02-entry-points.md`](02-entry-points.md) | Entry points: SOAP services, JWS, PHP endpoints, background threads |
| [`03-configuration.md`](03-configuration.md) | Configuration model (properties, env switching, secrets — values withheld) |
| [`04-dependencies-and-runtime.md`](04-dependencies-and-runtime.md) | Versions, frameworks, libraries, runtime assumptions |
| [`05-integrations.md`](05-integrations.md) | External systems & protocols |
| [`06-jobs-and-file-io.md`](06-jobs-and-file-io.md) | Scheduled/background processing, upload/download, file exchange |

## ข้อสรุปสำคัญของ Phase 1

1. ระบบเป็น **สองแอปพลิเคชันที่ใช้ DB เดียวกัน** (`CAT_RTC_OM`) — Java (SOAP + worker) และ PHP (UI + CRUD)
2. **ไม่มี authentication ระดับแอปใน PHP** — พึ่ง `$_SESSION` ที่ถูกตั้งใน `login.php` เท่านั้น และ endpoints ส่วนใหญ่ไม่ตรวจสอบ (ดู SEC-002)
3. **Java ทำงานเป็น event-driven worker** — 3 thread pools อ่านคิวจากตาราง `NORMALISED_EVENT`
4. **Obfuscation ใน PHP** เป็นอุปสรรคสำคัญที่สุดต่อ maintainability (SEC-009)
5. **ไม่มี build/package descriptor** — การ build ปัจจุบันคาดว่าเป็น manual (INFERRED, UNK-004)
