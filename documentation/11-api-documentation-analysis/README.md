# 11 — API Documentation Analysis (`legacy/document/`)

> **สถานะ: `API_DOCUMENTATION_INSPECTED` / `IMPLEMENTATION_NOT_STARTED`**
> เอกสารชุดนี้วิเคราะห์เอกสาร API ที่ได้รับใหม่ใน `legacy/document/` เท่านั้น
> ยัง **ไม่มีการ implement** endpoint หรือ integration ใด ๆ จากเอกสารชุดนี้
>
> - ไม่ได้เชื่อมต่อ Oracle / CBS / HLR / SCG / provisioning จริง
> - ไม่ได้ยืนยันว่า endpoint ในเอกสารยังใช้งานจริงในระบบปัจจุบัน
> - ห้ามใช้คำว่า PRODUCTION_READY หรือ ORACLE_COMPATIBLE กับงานชุดนี้

## 1. เอกสารต้นทางที่ตรวจ

| ไฟล์ | ขนาด | รูปแบบ | ขอบเขต |
|---|---|---|---|
| `legacy/document/WOMAPIspecificationTraining.v.0.1_30102020.pdf` | 13,388,399 bytes | PDF (154 หน้า) | **ตรวจครบ 154/154 หน้า** |
| `legacy/document/TESTCASE_MML_CREATESUB_20260611_TB_WOM.xlsx` | 21,568 bytes | XLSX (1 sheet, A1:I27) | **ตรวจครบทั้ง sheet** |

รายละเอียดวิธีอ่าน/ครอบคลุมอยู่ใน [`document-inventory.md`](document-inventory.md)

## 2. ข้อสรุปหลัก (อ่านก่อนใช้ตัดสินใจ)

1. **WOM ในเอกสารนี้คือ outbound API gateway/adapter ไม่ใช่ระบบ UI**
   OM ส่งงานเข้ามาที่ WOM → WOM แปลงเป็นฟอร์แมต OCS/Huawei CBS แล้วยิงต่อไป
   OCS/Provisioning/HLR/SCG (ดู [`integration-flow.md`](integration-flow.md))
2. เอกสารระบุ **24 API** ภายใต้ SOAP path `/cat_wom/services/*Port` บน host
   `10.100.74.21:8000` และอีก **2 API** ที่เป็น PHP SOAP ของ RTC-OM
   (`/cat_rtc_om/query_msim_ws.php`, `/cat_rtc_om/query_validity_ws.php`)
   → ดู [`api-catalog.md`](api-catalog.md)
3. **Payload ทั้งหมดเป็น SOAP/XML ตามสัญญา Huawei CBS** (`bcs:`/`cbs:`/`bcc:`
   namespace) ไม่ใช่ REST และไม่เกี่ยวกับ `/api/ui/v1` ที่ POC implement อยู่
4. PDF เป็น **training document V.0.1 (2020)** — ไม่มี WSDL/XSD แนบ,
   ไม่มี error-code catalog, ไม่มี timeout/SLA อย่างเป็นทางการ. พบ WSDL bundle
   แยกอยู่ที่ `legacy/document/wsdl/` และวิเคราะห์ไว้ใน
   [`../18-wsdl-contract-analysis/`](../18-wsdl-contract-analysis/README.md);
   ไม่ได้ยืนยันว่าเป็น contract รุ่นปัจจุบันหรือ active deployment
   → ทุกข้อที่ขาดถูกบันทึกใน [`need-clarification.md`](need-clarification.md)
5. **ผลกระทบต่อ backend ปัจจุบัน: ไม่มี endpoint ใดต้องแก้**
   เพราะ POC ทำเฉพาะ UI API (`/api/ui/v1`) และ read-only event view
   ส่วนที่ยังขาดคือ *order/integration layer* ทั้งชั้น → ดู
   [`implementation-impact.md`](implementation-impact.md)

## 3. สารบัญ

| ไฟล์ | เนื้อหา |
|---|---|
| [`document-inventory.md`](document-inventory.md) | รายการไฟล์ทั้งหมด, รูปแบบ, วิธีตรวจ, coverage ต่อหน้า/sheet, ปัญหาเรื่องเวอร์ชัน |
| [`api-catalog.md`](api-catalog.md) | catalog 26 endpoint (24 + 2 PHP SOAP), transport, วัตถุประสงค์, หน้าเอกสาร |
| [`api-contract-matrix.md`](api-contract-matrix.md) | envelope กลาง, header/auth, request/response ต่อ API, `OrderItemType`, `OrderItemId` |
| [`integration-flow.md`](integration-flow.md) | 19 flow ที่เอกสารอธิบาย (พร้อมลำดับขั้นและหน้า) + retry/ordering |
| [`business-rules.md`](business-rules.md) | กฎที่ยืนยันได้จากเอกสารเท่านั้น (รหัส, mapping, เงื่อนไข) |
| [`error-code-catalog.md`](error-code-catalog.md) | `ReturnCode`, `ERROR_CODE`/`ERROR_MESSAGE`, สิ่งที่เอกสาร **ไม่มี** |
| [`need-clarification.md`](need-clarification.md) | `API-DOC-CLR-01…25` + ข้อขัดแย้งระหว่างเอกสาร |
| [`implementation-impact.md`](implementation-impact.md) | ช่องว่างเทียบกับ `apps/backend` ปัจจุบัน + sprint ที่แนะนำ |

## 4. หลักฐานและข้อจำกัด

- ทุกข้อความอ้างอิงระบุ **หน้า PDF** (เช่น `p11`) หรือ **row ของ sheet** (เช่น `R5`)
- ตาราง field ทั้งหมดถูกดึงจาก text layer ของ PDF (คุณภาพดี)
- ตัวอย่าง XML ใน PDF เป็น **ภาพหน้าจอ** ไม่ใช่ text (ตรวจด้วยการ render หน้า 10, 61)
  → envelope ที่สมบูรณ์จึงอ้างจากไฟล์ XLSX แทน
- **ไฟล์ XLSX มีข้อมูล environment SIT จริง** (MSISDN/IMSI/OrderId และค่า
  `AccessSecurity.Password` แบบ shared secret) — ห้ามคัดลอกค่าดังกล่าวลงเอกสาร,
  issue tracker หรือ commit ใด ๆ; ในเอกสารนี้แสดงเฉพาะโครงสร้าง field
