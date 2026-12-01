# ADR-010 — Frontend Stack

| | |
|---|---|
| **Status** | APPROVED |
| **Date** | 2026-12-01 |
| **Related** | ADR-007, ADR-002 |

## Context

Legacy UI เป็น PHP + jQuery 1.x + Bootstrap 3.1.1 + DataTables + jsDatePick โดยสร้าง JavaScript จาก server (echo `var table = new Array()`) และ**ส่ง SQL ผ่าน HTTP** (SEC-001) → ไม่สามารถยกมาใช้ต่อได้

## Decision

**Next.js + TypeScript + Ant Design** โดยมีรูปแบบดังนี้:

| ด้าน | ข้อกำหนด |
|---|---|
| Framework | Next.js (App Router) + TypeScript strict |
| UI | Ant Design (Table/Form/DatePicker) — แทน DataTables/jsDatePick |
| Data layer | Server Components สำหรับ read, Server Actions/route handlers สำหรับ mutation |
| API access | ผ่าน **BFF** (same-origin) เท่านั้น — browser ไม่ถือ token (ADR-007) |
| Validation | Zod (shared schema) ทั้ง client/server + server เป็น source of truth |
| State | Server state ผ่าน cache layer (TanStack Query หรือ built-in) — ไม่มี global mutable store |
| Styling | AntD tokens + CSS Modules; ไม่ใช้ Bootstrap |
| a11y | WCAG 2.1 AA เป็นเป้าหมาย (label, keyboard, contrast) |
| i18n | ไทย/อังกฤษ (legacy มีข้อความไทยปนอังกฤษ) |
| Security | CSP, no `dangerouslySetInnerHTML`, output encoding by default |

### ห้าม (inherited anti-patterns)

- ❌ ส่ง table/column/SQL จาก client
- ❌ `eval`/`new Function` บน response
- ❌ เก็บ token ใน localStorage
- ❌ สร้าง HTML จาก server string

## Consequences

**Positive:** ปิดช่องโหว่ SEC-001/012/021 โดยธรรมชาติ; UX ดีขึ้น; type safety ข้าม frontend/backend (OpenAPI → client)
**Negative:** ต้องมี Node runtime หรือ static export + BFF; ทีมต้องมีทักษะ React/Next (ISM-12)

## Alternatives

| ทางเลือก | เหตุผล |
|---|---|
| คง jQuery/Bootstrap | หนี้ความปลอดภัย + maintainability |
| Vue/Nuxt | ไม่ใช่ทิศทางที่กำหนด |
| Ant Design Pro (scaffold) | ใช้ pattern ได้ แต่คง custom เพื่อคุม dependency |

## Verification

- `tsc --noEmit` + ESLint ผ่าน
- Playwright E2E ครอบ flow หลัก
- CSP header test (ZAP)
- ไม่มี `localStorage` เก็บ token (grep gate)
