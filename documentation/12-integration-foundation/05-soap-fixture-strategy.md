# 12.5 — SOAP Fixture Strategy

> หลัก: fixture ทุกไฟล์เป็น **synthetic** และติดป้ายชัดว่า "NOT A VERIFIED LEGACY CONTRACT"
> ใช้เพื่อทดสอบโค้ดของเรา ไม่ใช่เพื่ออ้างว่าเป็นสัญญาจริงของ OCS/CBS

## 1. แหล่งที่มาและการตรวจสิทธิ์

| แหล่ง | ใช้หรือไม่ | เหตุผล |
|---|---|---|
| `WOMAPIspecificationTraining.v.0.1_30102020.pdf` | ใช้เฉพาะ **โครงสร้าง** (Envelope, namespace, ชื่อ operation, `<Operation>ExtResultMsg`) | เป็น training doc ปี 2020; response field ไม่มีตาราง (CLR-05) |
| `TESTCASE_MML_CREATESUB_20260611_TB_WOM.xlsx` | **ไม่คัดลอกค่าใด ๆ** | มี MSISDN/IMSI/`OrderId`/`AccessSecurity.Password` ของ SIT (API-DOC-CLR-23) |
| WSDL/XSD | ไม่มี | ยังขอไม่ได้ (CLR-03) |
| ตัวอย่าง response จริง | ไม่มี | ยังไม่ได้รับอนุมัติให้ใช้ |

## 2. กฎของ fixture

1. ไม่มี MSISDN/IMSI/เบอร์จริง — ใช้ `SYNTHETIC-0001` และ `SYNTHETIC_*` เท่านั้น
2. ไม่มี credential/password/token ทุกชนิด
3. ชื่อ operation/namespace ตรงกับที่เอกสารระบุ แต่ **field ที่เอกสารไม่ยืนยันจะถูกทำเครื่องหมายใน comment**
4. fault/error code ที่ใส่เป็นค่าที่แต่งขึ้น (`SYNTHETIC_ERROR`, `SYNTHETIC_FAULT`) ไม่ใช่รหัสจริง
5. ไม่มีไฟล์ใดถูกใช้ยิงไปยัง host จริง — mock server อยู่ใน test process (loopback, port สุ่ม)

## 3. ไฟล์ที่เพิ่ม

| ไฟล์ | ใช้ทดสอบ | สิ่งที่ยืนยันได้ | สิ่งที่ยังยืนยันไม่ได้ |
|---|---|---|---|
| `src/test/resources/soap/sub-activation-success.xml` | `SoapFixturesTest` | parse result code 0, namespace, prefix | ว่า response field ครบ/ถูกต้องจริง |
| `.../sub-activation-business-error.xml` | `SoapFixturesTest` | HTTP 200 + code ≠ 0 ต้องไม่ถูกตีเป็น success | ความหมายของ error code |
| `.../sub-activation-fault.xml` | `SoapFixturesTest` | อ่าน SOAP 1.1 Fault ได้ | fault catalog จริง |

นอกจากไฟล์แล้ว `SoapMessageTest` ยังมี fixture แบบ inline สำหรับ SOAP 1.2 fault, malformed XML,
XXE และ response ที่ไม่มี result code

## 4. Mock SOAP server

`MockSoapServerTest` ใช้ `com.sun.net.httpserver.HttpServer` (JDK, ไม่เพิ่ม dependency):

| endpoint | ตอบ | test |
|---|---|---|
| `/cat_wom/services/ok` | 200 + ReturnCode 0 | transport ส่ง envelope ถูกและอ่านผลได้ |
| `/cat_wom/services/fault` | 500 + SOAP Fault | fault ถูกแมปเป็น `SOAP_FAULT` ไม่ใช่ transport error |
| `127.0.0.1:1` | ไม่มีอะไรฟัง | คืน `TRANSPORT_ERROR` |

ตรวจเพิ่มว่า request body ที่ server ได้รับมี `<bcs:SubActivation>` และค่าที่ส่งไป —
ยืนยันว่า serializer ทำงานจริงบนสาย ไม่ใช่แค่ string compare ใน memory

## 5. Missing required field / unexpected structure

- `SoapEnvelopeWriter` ปฏิเสธ operation/field name ที่ไม่ใช่ XML name (test: `rejectsAnInvalidOperationName`)
- `SoapResponseParser` คืน `UNEXPECTED_STRUCTURE` เมื่อไม่มี result code (test: `doesNotTreatAnUnverifiedShapeAsSuccess`)
- `SoapCallResult` มี outcome `CONTRACT_NOT_VERIFIED` สำหรับกรณีนี้โดยเฉพาะ — ไม่กลืนเป็น success

## 6. สิ่งที่ห้ามทำ

- ห้ามเอาไฟล์จาก XLSX หรือ log ของ SIT มาเป็น fixture โดยไม่ผ่านการตรวจและอนุมัติ
- ห้าม hardcode host `10.100.74.21` ใน test หรือ config ที่ commit
- ห้ามเพิ่ม field ใน fixture แล้วอ้างว่าเป็นสัญญา — ต้องมี WSDL/XSD หรือหลักฐานที่อนุมัติ

## 7. สิ่งที่ต้องขอเพื่อเลื่อน fixture เป็น "verified"

| ต้องได้ | ปลดล็อก |
|---|---|
| WSDL/XSD ที่ลงนามแล้ว | schema validation ของ request/response |
| ตัวอย่าง response จริง (sanitized) จาก SIT | field ที่ถูกต้อง + error shape |
| error catalog | `ReturnCode` mapping |
| auth spec | header/credential ที่ต้องใส่ |

ทั้งหมดอยู่ใน `06-integration-clarifications.md`
