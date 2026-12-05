> **อัปเดต 2026-12-05:** clarification ของ order-flow integration แยกอยู่ใน
> [`../12-integration-foundation/06-integration-clarifications.md`](../12-integration-foundation/06-integration-clarifications.md)
> (`INT-CLR-01…20`) และยังมีผลกับ backend module นี้เมื่อเปิดใช้งานจริง

# 10.9 — NEED_CLARIFICATION (backend POC)

รายการนี้คือสิ่งที่ **ยืนยันจาก source/ข้อมูลที่อนุมัติไม่ได้** จึงเลือกทำแบบที่ปลอดภัย
(คืน `null`, ไม่เดา, ปฏิเสธ) และบันทึกไว้ให้ผู้มีอำนาจธุรกิจตอบ
รหัส `BACKEND-CLR-*` ใช้ใน code comment และเอกสารนี้เท่านั้น

> คำถามที่เกิดจาก **เอกสาร API ใหม่** (`legacy/document/`) ใช้รหัสแยก
> `API-DOC-CLR-*` อยู่ใน [`../11-api-documentation-analysis/need-clarification.md`](../11-api-documentation-analysis/need-clarification.md)
> (25 ข้อ) — โดยเฉพาะ **BACKEND-CLR-12 / CLR-036 (legacy contract)** ที่ยังปิดไม่ได้
> เพราะเอกสารที่ได้มาไม่มี WSDL/XSD และไม่ยืนยันเวอร์ชัน

| ID | คำถาม | สิ่งที่ทำไปก่อน (interim) | ผลถ้าไม่ตอบ |
|---|---|---|---|
| BACKEND-CLR-01 | `PARENT_NORMALISED_EVENT_ID` 141,644 ค่าชี้ไปนอกหน้าต่าง export — ต้องมี parent จริงหรือไม่ และ timeline ของ History ควรตัดอย่างไร | import ค่าเดิมทั้งหมด ไม่สร้าง FK | History อาจแสดงเฉพาะ child ที่อยู่ในชุดข้อมูล; parent ที่หายไปเปิด detail ไม่ได้ (404) |
| BACKEND-CLR-02 | `REFERENCE_CODE` บางแถวอ้าง `reference_type_id` ที่ไม่มีใน `REFERENCE_TYPE` — type ใดต้องมีจริงในระบบ | ไม่สร้าง FK; seed เฉพาะ 13 type ที่มีหลักฐาน | dropdown/label บาง type ว่าง; การเพิ่ม type ต้องทำผ่านหน้าจอ |
| BACKEND-CLR-03 | query ที่ legacy ใช้สร้าง Event History คืออะไร (source ที่อนุมัติไม่มี) | ใช้ child events (parent = id) เรียงตาม id | ลำดับ/ชุดแถวอาจไม่ตรง legacy |
| BACKEND-CLR-04 | “System” ใน Dashboard By System มาจากคอลัมน์ใด | ใช้ `EVENT_SOURCE` | ตัวเลขแยก system อาจไม่ตรงรายงานเดิม |
| BACKEND-CLR-05 | Reply Date / Reply Class / Reply Message มาจากคอลัมน์ใด | คืน `null` ไม่เดา | 3 field นี้ว่างบน Event Detail |
| BACKEND-CLR-06 | `CHILD_ATTRIBUTE_TYPE_ID` ของ Reference Code หมายถึงอะไร | เก็บ/แก้ไขได้ แต่ยังไม่ถูกใช้ใน business rule | ความสัมพันธ์ parent/child ของ reference data ไม่ถูกบังคับ |
| BACKEND-CLR-07 | การ map `null` บน JPQL (PostgreSQL ต้องใช้ sentinel `-999`/`''`) จะ port ไป Oracle ได้เหมือนกันหรือไม่ | ใช้ sentinel ใน adapter เดียว | ต้องแก้ query ก่อนใช้ Oracle |
| BACKEND-CLR-08 | การลบ Reference Type/Menu ที่ตรวจ referential แล้ว เป็น hard delete แต่ audit ใช้ action `SOFT_DELETE` — ต้องการชื่อ action แยกหรือไม่ | ใช้ `SOFT_DELETE` + `after="deleted"` | audit report อาจสับสนระหว่าง soft/hard delete |
| BACKEND-CLR-09 | ผู้ใช้ที่มีสิทธิ์เมนู User แก้ profile/รหัสผ่านของตัวเองได้หรือไม่ และต้องมี maker-checker หรือไม่ | ทำได้ถ้ามีสิทธิ์ UPDATE บนเมนู 303 | ความเสี่ยงด้านสิทธิ์ (ต้องยืนยันก่อน production) |
| BACKEND-CLR-10 | `EVENT_CLASS` ในข้อมูลที่ import มีเพียง `0` (Success) และ `1` (Error) ไม่มี `-2`/`-1` — Queue/Process ของ dashboard ควรมาจากอะไร | นับจาก `event_class_code` ตรง ๆ | คอลัมน์ Queue/Process อาจเป็น 0 เสมอ และรายงานไม่ตรงความหมายธุรกิจ |
| BACKEND-CLR-11 | “Lot” ของ legacy คือ 250 แถวคงที่หรือไม่ และ Previous/Next Lot ควรเลื่อนช่วงอย่างไร | Web ใช้ 250 แถว/lot แบ่งหน้าใน lot | พฤติกรรม paging อาจต่างจาก legacy |
| BACKEND-CLR-12 | legacy SOAP/REST contract (ADR-015) ต้อง compatibility ระดับใด | **ไม่ implement** contract เหล่านี้ในรอบนี้ | ระบบภายนอกที่เรียก legacy ยังไม่มีทางแทนที่ |
| BACKEND-CLR-13 | รูปแบบ export ของ Event Detail/Search (เดิม `.xlsx`?) | ยังไม่ทำ export จาก backend | ผู้ใช้ยังต้อง export จาก legacy |
| BACKEND-CLR-14 | นโยบาย retention ของ `audit.audit_entry` และต้องการ viewer/API หรือไม่ | เก็บใน DB ไม่มี retention | ตารางโตไม่มีขอบเขต |
| BACKEND-CLR-15 | OIDC audience claim ใดที่ API ต้องบังคับ และ Order API อนุญาตให้ principal/service ใด submit/read ได้ | issuer ผูกกับ `WOM_OIDC_ISSUER_URI`; audience validation และ Order API policy ยังไม่มี | token จาก issuer ที่ถูกต้องแต่ผิด audience หรือ principal กว้างเกินอาจเข้าถึง order POC |
| BACKEND-CLR-16 | Login/session ที่ BFF ต้องใช้ IdP ใด และมี CSRF/origin/cookie policy อย่างไร | login ปัจจุบันเป็น mock; API key ต้องกำหนดเองและใช้เฉพาะ local | ยังไม่มี user-authenticated browser session สำหรับ production |
| BACKEND-CLR-17 | Order submission/read ต้องเขียน user/security audit เพิ่มจาก status history และ integration attempt หรือไม่ | ไม่มี `PermissionService`/`audit_entry` call ใน order query/submission service | ปฏิเสธสิทธิ์/ตรวจสอบผู้เรียกและ incident response ไม่ครบ |

## สิ่งที่ **ไม่ใช่** คำถาม แต่เป็นข้อจำกัดที่ตั้งใจ

- `API-DOC-CLR-09` (timeout/SLA), `API-DOC-CLR-10` (retry policy), และ
  `INT-CLR-05/06` (resubmit/deduplication) ยังคง **OPEN** สำหรับระบบ legacy แม้ POC จะมี
  technical retry limit/backoff และ mock-only idempotency key แล้ว ค่าดังกล่าวเป็น
  **TECHNICAL_DESIGN** ไม่ใช่ **CONTRACT_VERIFIED** หรือ policy ที่อนุมัติทางธุรกิจ
- สถานะ reliability implementation และหลักฐานการทดสอบแยกไว้ที่
  [`../14-reliable-order-processing/`](../14-reliable-order-processing/README.md)

- `readOnly=true` ของ Event Detail และการตอบ 501 ของ action ทั้ง 4 เป็น **scope ที่อนุมัติ**
  ไม่ใช่ bug
- dev API key (`X-WOM-Dev-Key`) เป็นกลไกของ POC ไม่ใช่ production auth
- ไม่มีการเชื่อมต่อ Oracle/CBS/HLR และจะไม่ทำจนกว่าจะมี sandbox + approval
