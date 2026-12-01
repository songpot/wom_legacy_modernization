# 02 — Reverse Engineering

ผลลัพธ์ของ **Phase 2: REVERSE ENGINEERING**

| ไฟล์ | เนื้อหา |
|---|---|
| [`01-module-specification.md`](01-module-specification.md) | 14 modules พร้อม field ครบตามข้อกำหนด |
| [`02-business-logic-specification.md`](02-business-logic-specification.md) | Business logic ที่ยืนยันได้ (พร้อมหลักฐาน) |
| [`03-process-flows.md`](03-process-flows.md) | Process flow / sequence ของงานหลัก |

## หลักการจำแนกหลักฐาน

| Tag | ความหมาย |
|---|---|
| **CONFIRMED** | มีหลักฐานตรงจาก source code / schema (อ้างไฟล์:บรรทัดได้) |
| **INFERRED** | วิเคราะห์ได้จากบริบท แต่ไม่มีหลักฐานครบ (เช่น ไม่มี runtime doc, ไม่มี DB จริง) |
| **UNKNOWN** | ระบุไม่ได้จากชุด source นี้ → บันทึกใน `03-requirements/02-unknowns-and-clarifications.md` |

> ⚠️ **ไม่มี Business Rule ใดในเอกสารนี้ที่ถูก "แต่งขึ้น"** — ทุกข้อความธุรกิจอ้าง source หรือถูกทำเครื่องหมาย INFERRED/UNKNOWN

## Module Map โดยสรุป

```
┌──────────────────────────── CAT_RTC_OM (Oracle) ────────────────────────────┐
│                                                                              │
│  ┌── PHP: RTC Order Management (UI) ──┐   ┌── Java: WOM (services+worker) ──┐│
│  │ M-07 Authentication & Operator     │   │ M-01 Event Ingestion            ││
│  │ M-08 Credit Limit Management       │   │ M-02 Flow/Order Processing      ││
│  │ M-09 Customer & Product Reference  │──▶│ M-03 Provisioning (HLR/HSS/UDM) ││
│  │ M-10 Payment & Billing Reference   │   │ M-04 CBS/OCS/SCG Integration    ││
│  │ M-11 Event Monitoring (NORMALISED) │   │ M-05 Notification (CRM/iSAg/SMS)││
│  │ M-12 Bulk Upload / Map Upload      │   │ M-06 Callback (WOM ⇄ CRM)       ││
│  │ M-13 Attachment Management         │   │                                 ││
│  │ M-14 Generic SQL Bridge ⚠️          │   │                                 ││
│  └────────────────────────────────────┘   └─────────────────────────────────┘│
└──────────────────────────────────────────────────────────────────────────────┘
```
