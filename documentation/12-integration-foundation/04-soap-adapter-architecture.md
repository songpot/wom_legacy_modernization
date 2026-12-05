# 12.4 — SOAP Adapter Architecture

> เป้าหมาย: แยก SOAP/XML ออกจาก business logic ทั้งหมด และทำให้ "ยังไม่พร้อมเรียกจริง"
> เป็นสถานะที่ระบบแสดงออกได้ ไม่ใช่ exception ที่ไม่รู้ที่มา

## 1. Layering

```
wom-api            (REST /api/ui/v1 — ไม่มี SOAP)
   │
wom-application    OrderSubmissionService, OrderLifecycleService
   │               port: SoapOperationClient, SoapCallRequest, SoapCallResult
   │
wom-infrastructure integration/soap
   │               SoapEnvelopeWriter  → XML (namespace/prefix ชัดเจน)
   │               SoapResponseParser  → ParsedSoapResponse (fault/business/unverified)
   │               SoapHttpTransport   → HTTP POST (timeout, SOAPAction)
   │               RefusingSoapOperationClient (ค่าเริ่มต้น)
   │
wom-domain         Order, OrderItem, OrderStep … (ไม่รู้จัก XML/SOAP/HTTP)
```

`ArchitectureTest.soapIsolationIsEnforced` บังคับ:
- domain ห้ามอ้าง `infrastructure.integration.soap..`, `org.w3c.dom..`, `javax.xml.parsers..`, `java.net.http..`
- api ห้ามอ้าง `infrastructure.integration.soap..`

## 2. Package layout ที่ใช้จริง

```
apps/backend/wom-application/src/main/java/com/cat/wom/application/integration/
    SoapCallRequest.java        (operation, endpointPort, correlationId, fields[])
    SoapCallResult.java         (outcome, httpStatus, businessCode, faultCode, faultMessage)
    SoapOperationClient.java    (port)

apps/backend/wom-infrastructure/src/main/java/com/cat/wom/infrastructure/integration/soap/
    SoapEnvelopeStyle.java      (namespace + prefix ที่ประกาศชัด)
    SoapEnvelopeWriter.java
    ParsedSoapResponse.java
    SoapResponseParser.java
    SoapHttpTransport.java      (เปิดเฉพาะเมื่อ enabled=true)
    RefusingSoapOperationClient.java  (ค่าเริ่มต้น)
    SoapIntegrationProperties.java
    SoapIntegrationConfiguration.java
```

## 3. Namespace และ prefix

- ประกาศบน `Envelope` ทุกครั้ง: `xmlns:soapenv`, `xmlns:<operationPrefix>` และ namespace ของ field อื่น ๆ
  ที่ไม่ซ้ำจะได้ `ns1…` ตามลำดับ
- ค่าเริ่มต้นมาจากการอ่านเอกสาร: `soapenv` = `http://schemas.xmlsoap.org/soap/envelope/`,
  `bcs` = `http://www.huawei.com/bme/cbsinterface/bcservices`
- **ยังไม่ยืนยันว่า WSDL ต้องการ prefix เหล่านี้หรือไม่** — เป็น configuration
  (`app.integration.soap.*-prefix`) ไม่ใช่ค่าคงที่ในโค้ดธุรกิจ
- ชื่อ operation/field ถูก validate เป็น XML name และค่าถูก escape → ไม่มีทาง inject markup

## 4. Authentication

- **ยังไม่มี** auth spec ของ WOM endpoint (API-DOC-CLR-08) จึงไม่ implement กลไกใด ๆ
- ไม่มี credential ฝังในโค้ด, ไม่มี header พิเศษที่เดาขึ้นมา, ไม่มี `AccessSecurity.Password` จาก XLSX
- `SoapHttpTransport` ส่งเฉพาะ `Content-Type`, `SOAPAction` และ body — เมื่อได้ spec แล้ว
  การเพิ่ม auth (WS-Security/mTLS/IP allowlist) ทำที่ transport เดียว

## 5. Timeouts

- external configuration: `app.integration.soap.connect-timeout` (ค่าเริ่มต้น 3s),
  `read-timeout` (10s) — ค่าเหล่านี้เป็น **ค่าตั้งต้นของเรา** ไม่ใช่ SLA ของ legacy (CLR-09)
- timeout ที่ HttpClient ต่อ request; ไม่มี retry ใน transport
- transport คืน `Outcome.TRANSPORT_ERROR` (`TIMEOUT` / `TRANSPORT_FAILURE` / `INTERRUPTED`)

## 6. Error translation

| สิ่งที่เห็น | ผลลัพธ์ | ไม่ทำ |
|---|---|---|
| SOAP Fault (1.1/1.2) | `SOAP_FAULT` + `faultCode`/`faultMessage` | ไม่ retry เอง |
| `ReturnCode` ≠ 0 | `BUSINESS_ERROR` + code | ไม่ตีความว่าเป็น error ชนิดใด (CLR-20) |
| HTTP 200 แต่ไม่มี result code | `CONTRACT_NOT_VERIFIED` | **ไม่ถือว่าสำเร็จ** |
| HTTP error + fault body | `SOAP_FAULT` (ใช้ fault ไม่ใช่ status) | |
| malformed XML / XXE | `MALFORMED` → `TRANSPORT_ERROR` | ไม่ parse DTD/external entity |
| `enabled=false` | `CONTRACT_NOT_VERIFIED` จาก refusing client | ไม่พยายามต่อเครือข่าย |

## 7. Correlation id

- `SoapCallRequest.correlationId` มาจาก order (`Order.correlationId`)
- transport ไม่สร้าง correlation ใหม่และไม่ใส่ header ที่ยังไม่ยืนยัน — เมื่อได้ spec
  การ map ลง SOAP header ทำที่ writer/transport
- application log ใช้ MDC `correlationId` ที่มีอยู่ (`CorrelationIdFilter`)

## 8. Logging policy

- **ห้าม log** body ของ request/response, credential, MSISDN หรือข้อมูลผู้ใช้
- log ได้: operation, endpoint port, outcome, http status, duration, correlationId
- ไม่มี raw response เก็บใน DB: `integration_attempts` เก็บเฉพาะ outcome/errorCode
- ถ้าต้องเก็บ raw evidence ต้องอนุมัติและมีที่เก็บที่ปลอดภัย (INT-CLR-08)

## 9. Test implementation

| test | ตรวจ |
|---|---|
| `SoapMessageTest` (9) | namespace/prefix, escaping, invalid name, ReturnCode 0/≠0, SOAP 1.1 fault, SOAP 1.2 fault, malformed/XXE, unverified shape |
| `MockSoapServerTest` (3) | HTTP POST จริงไป `HttpServer` บน loopback: success, fault (HTTP 500), transport error |
| `ArchitectureTest` | domain/api ไม่แตะ SOAP package |

**ไม่มี test ใดเรียก OCS/CBS/HLR/SCG จริง** และไม่มี endpoint จริงถูก hardcode

## 10. สิ่งที่ต้องได้ก่อนต่อระบบจริง

| ID | ต้องได้ |
|---|---|
| INT-CLR-01 | WSDL/XSD ที่อนุมัติ + namespace/prefix ที่ถูกต้อง |
| INT-CLR-02 | auth ของ WOM endpoint (WS-Security/mTLS/IP allowlist) |
| INT-CLR-03 | timeout/SLA ต่อ dependency + retry policy |
| INT-CLR-04 | error catalog ของ OCS/CBS + ตัวอย่าง fault จริง |
| INT-CLR-05 | environment ที่อนุญาต (SIT) และหลักฐานการทดสอบ |
| INT-CLR-06 | นโยบายเก็บ raw evidence |
