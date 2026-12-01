# 05 — System Documentation & Architecture

ผลลัพธ์ของ **Phase 5 (System Documentation)** และ **Phase 6 (Modernization Recommendation)**

| ไฟล์ | เนื้อหา |
|---|---|
| [`01-system-overview.md`](01-system-overview.md) | System Overview |
| [`02-legacy-architecture.md`](02-legacy-architecture.md) | Application Architecture (as-is) |
| [`03-target-architecture.md`](03-target-architecture.md) | Architecture ใหม่ (to-be) — **อัปเดตตาม Phase 2 baseline** |
| [`04-api-specification.md`](04-api-specification.md) | API Specification (legacy SOAP + proposed REST/OpenAPI) |
| [`05-auth-and-authorization.md`](05-auth-and-authorization.md) | Authentication & Authorization (as-is → to-be) |
| [`06-adr.md`](06-adr.md) | ADR index (pointer → `08-modernization-blueprint/adr/`) |

> 🔴 **สถานะ: PROPOSED** — Target architecture ยัง **ไม่ได้รับอนุมัติครบ** และ **ยังไม่มีการเขียนโค้ด**
> **Baseline ที่เป็น source of truth:** [`../08-modernization-blueprint/architecture-decision-baseline.md`](../08-modernization-blueprint/architecture-decision-baseline.md)
>
> ⚠️ เอกสารในโฟลเดอร์นี้ถูก **supersede บางส่วน** โดย Phase 2 (โดยเฉพาะ database strategy และ deployment topology) — ดู [`../08-modernization-blueprint/conflicts-and-resolutions.md`](../08-modernization-blueprint/conflicts-and-resolutions.md)
