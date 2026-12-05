# 07.3 — First Vertical Slice

> ⚠️ **สถานะ (อัปเดต):** slice ที่ **implement จริงใน POC** คือ **WOM Event Info
> (read-only) + Base Info/Security CRUD** ไม่ใช่ Credit slice ที่อธิบายในไฟล์นี้
> ดู [`../10-wom-backend/08-implementation-status.md`](../10-wom-backend/08-implementation-status.md)
> — Credit slice ยังเป็น **ข้อเสนอ** ที่ติด CLR-001…015 ตามตารางด้านล่าง

## ✅ เลือก: Credit Limit Search & Maintenance (Module `credit`)

### ทำไมเลือก slice นี้

| เกณฑ์ | ผล |
|---|---|
| คุณค่าธุรกิจ | สูง — ใช้งานทุกวันโดย call center |
| ความเสี่ยงต่ำ-กลาง | ไม่แตะ provisioning (HLR) หรือการเงินโดยตรง (payment) ในขั้นแรก |
| ขอบเขตชัด | 3 ตาราง (`CUSTOMER`, `CREDIT_SEARCH`, `CREDIT_HISTORY`) |
| พิสูจน์สถาปัตยกรรมได้ครบ | API + Worker (audit/outbox) + UI + auth + audit + idempotency + portability |
| Legacy pattern แย่ที่สุด | ใช้ `execData.php` (SEC-001) → แสดงคุณค่าความปลอดภัยได้ชัด |

> 📄 **Spec ฉบับเต็ม (Phase 2 review):** [`../08-modernization-blueprint/credit-poc-specification.md`](../08-modernization-blueprint/credit-poc-specification.md) — full CRUD บน POC DB + synthetic data
> ⚠️ slice นี้ **ไม่ใช่** permission ที่จะเขียน Production Oracle

### ขอบเขต (In scope)

| ด้าน | รายการ |
|---|---|
| Backend | `GET /api/v1/customers`, `GET /api/v1/customers/{id}/credit-limits`, `PUT /api/v1/customers/{id}/credit-limits` |
| Frontend | `/credit/search`, `/credit/{id}`, `/credit/{id}/edit` |
| Domain | `CreditLimit` (auto/fix/temp), `CreditLimitType`, ช่วงวันที่ |
| Data | อ่าน `CUSTOMER`, `CREDIT_SEARCH`, `CREDIT_HISTORY` — เขียนเฉพาะเมื่อ ownership เปลี่ยน (ต้องอนุมัติ) |
| Security | OIDC + RBAC (`credit:limit:read/update`) + validation ฝั่ง server |
| Audit | L1 ทุก mutation |
| Tests | unit + integration (PG) + E2E + Oracle spike |

### นอกขอบเขต (Out of scope)

- การเรียก CBS เพื่อเปลี่ยนวงเงินจริง (integration) — Phase 3
- Payment, attachment, event
- HLR provisioning
- การ migrate ข้อมูล

### ⛔ BLOCKED จนกว่าจะได้คำตอบ

| ID | เหตุผล |
|---|---|
| CLR-001 | สูตรคำนวณวงเงินอัตโนมัติ |
| CLR-002 | ลำดับความสำคัญ auto/fix/temp |
| CLR-003/004/005 | ความหมาย type/unit และความสัมพันธ์ |
| CLR-010 | `GENERAL_*` ที่อาจเกี่ยวกับวงเงิน |
| CLR-015 | เจ้าของตาราง `CUSTOMER` (credit vs customer module) |

> ถ้า CLR เหล่านี้ยังไม่ปิด → ทำได้เพียง **read-only slice** (search/view) + spike สถาปัตยกรรม

### Acceptance criteria

| # | เกณฑ์ |
|---|---|
| 1 | ผู้ใช้ login ผ่าน OIDC และเห็นเฉพาะเมนูที่มีสิทธิ์ |
| 2 | ค้นหาลูกค้าตาม 3 เงื่อนไขได้ ผลตรงกับ legacy (shadow compare) |
| 3 | แสดง auto/fix/temp + ช่วงวันที่ถูกต้อง |
| 4 | อัปเดตวงเงินสำเร็จ + มี audit (ก่อน/หลัง/ผู้ทำ) |
| 5 | คำขอซ้ำ (idempotency key เดิม) ไม่สร้างผลซ้ำ |
| 6 | ไม่มี SQL ที่ประกอบจาก input; SAST/lint ผ่าน |
| 7 | E2E ผ่านทั้ง happy/invalid/forbidden |
| 8 | Oracle compatibility spike รายงานผล (ผ่าน/บล็อก พร้อมหลักฐาน) |

### ลำดับงาน

```mermaid
flowchart LR
    A[domain + ports] --> B[PG adapter + read model]
    B --> C[REST API + validation]
    C --> D[auth + RBAC]
    D --> E[audit + idempotency]
    E --> F[Next.js UI]
    F --> G[E2E + UAT]
    G --> H[Oracle spike report]
```
