# 11.6 — Error Code Catalog

> **สรุปสั้น: เอกสารไม่มี error-code catalog ที่สมบูรณ์**
> มีเพียง (1) `ReturnCode` ใน response ของทุก operation (2) `ERROR_CODE`/
> `ERROR_MESSAGE` ใน response ของ API ที่ query HLR 2 ตัว
> และ (3) ข้อความอิสระใน `ReturnMessage`
> ข้อที่ขาดถูกยกเป็น CLR-06 — **ห้ามเดารหัสเอง**

## 1. `ReturnCode` (ทุก API)

| ค่า | ความหมาย | หลักฐาน |
|---|---|---|
| `0` | สำเร็จ ("Operation successfully") | XLSX `R5`–`R27`; p154 |
| ค่าอื่น | error — **ไม่มีการระบุตัวเลขหรือความหมายในเอกสาร** | ไม่มีตาราง |

`ReturnMessage` เป็นข้อความจากระบบปลายทาง ไม่ใช่รหัส และในหลักฐานจริงมีรูปแบบ
ประกอบจากหลายระบบพร้อมกัน ตัวอย่างรูปแบบ (ไม่มีค่าจริงจาก SIT):

```
<ระบบ> : <ข้อความ> on <timestamp> [on <timestamp>]
```

พบ marker ที่บอกการ retry ภายใน เช่น `… Retry 1` และข้อความ
`…:Already existed, not changed` (แปลว่า idempotent repeat ถูกจัดการที่ปลายทาง)

## 2. `ERROR_CODE` / `ERROR_MESSAGE` (เฉพาะ QueryValidity, QueryMultiSim)

| API | Field | ค่า | หลักฐาน |
|---|---|---|---|
| QueryValidity (p101–p103) | `Validity[Code=ERROR_CODE].Value` | `0` = ไม่มี error, อื่น ๆ = error | p103 |
| QueryValidity | `Validity[Code=ERROR_MESSAGE].Value` | ข้อความจาก HLR | p103 |
| QueryMultiSim (p61–p62) | `Sim[Code=ERROR_CODE].Value` | `0` = ไม่มี error | p62 |
| QueryMultiSim | `Sim[Code=ERROR_MESSAGE].Value` | ข้อความจาก HLR | p62 |

## 3. Error ระดับ transport / integration ที่เอกสารไม่ได้ระบุ

| ประเด็น | สถานะในเอกสาร |
|---|---|
| SOAP Fault structure | **ไม่มี** — ไม่มีตัวอย่าง `<soapenv:Fault>` |
| HTTP status ที่ WOM คืน | **ไม่มี** |
| timeout ของการเรียก OCS/HLR/SCG | **ไม่มี** |
| พฤติกรรมเมื่อ retry ครบ 3 ครั้งแล้วยัง fail | **ไม่มี** (มีแค่ annotation "retry 3 times", p6) |
| partial success เมื่อ order มีหลาย `OrderItem` | **ไม่มี** |
| duplicate order (`OrderId` เดิม, `Revision` เดิม) | **ไม่มี** — ระบุแค่ความหมายของ `Revision` (p11) |
| mapping `ReturnCode` → ข้อความบน UI | **ไม่มี** |

## 4. สิ่งที่ทีมเรามีอยู่แล้ว (คนละชั้น ไม่ใช่ของ SOAP)

API ที่ implement ใน POC (`/api/ui/v1`) ใช้ error shape ของตัวเอง
(`ApiError` + `correlationId`) ซึ่ง **ไม่เกี่ยวกับ** `ReturnCode` ของ SOAP
→ ห้าม map สองชั้นนี้เข้าหากันโดยไม่มีข้อกำหนดจากเจ้าของระบบ (CLR-06)

## 5. สิ่งที่ต้องขอเพิ่มก่อน implement

1. ตาราง `ReturnCode` ฉบับเต็มของ OCS/CBS (หรือ WSDL/XSD ที่มี enumeration)
2. ตัวอย่าง SOAP Fault จาก environment ที่ได้รับอนุญาต
3. ตาราง error ของ Provisioning/HLR/SCG ที่ WOM ต้องแปลงต่อ
4. กติกา retry/backoff และ dead-letter เมื่อ retry ครบ
5. รูปแบบ `ReturnMessage` ที่ WOM สร้างเอง vs ที่ส่งต่อจากปลายทาง
