# 11.7 — NEED_CLARIFICATION (API documentation)

ใช้กับงานวิเคราะห์เอกสาร `legacy/document/` เท่านั้น (ไม่ซ้ำกับ `BACKEND-CLR-*`
ของ POC backend) — ทุกข้อยกเว้นถูกอ้างหน้าเอกสารต้นทาง

สถานะเริ่มต้นของทุกข้อ: **OPEN** (ยังไม่มีคำตอบจากเจ้าของระบบ)

## A. ขอบเขตและความถูกต้องของเอกสาร

| ID | ประเด็น | หลักฐาน | ผลกระท�ถ้าไม่มีคำตอบ |
|---|---|---|---|
| API-DOC-CLR-01 | เอกสารเป็น training document V.0.1 (2020) — **ยังใช้เป็นสัญญาปัจจุบันหรือไม่** และมี revision ใหม่กว่านี้หรือไม่ | p2 (version history), ชื่อไฟล์ | ออกแบบ adapter จากสัญญาเก่า อาจไม่ตรงระบบที่รันอยู่ |
| API-DOC-CLR-02 | วันที่ในชื่อไฟล์ (`30102020`) ไม่ตรงกับ version history (`25/05/2020`) | ไฟล์ vs p2 | อ้างอิงเวอร์ชันผิด |
| API-DOC-CLR-03 | ไม่มี WSDL/XSD แนบ และไม่ได้ยืนยันว่า `?wsdl` บนเครื่องจริงเปิดให้ดึงได้ | p10–p153 (ทุกหัวข้อ) | ออกแบบ JAXB/contract ไม่ได้ (ผูกกับ CLR-036 ของ blueprint) |
| API-DOC-CLR-04 | `WoService` (API 24) อธิบายไม่ครบ — มีเพียง `OrderObjCode`, `PrimaryIdentity` | p153–p154 | implement API นี้ไม่ได้ |
| API-DOC-CLR-05 | ไม่มีตาราง field ฝั่ง **response** (มีแต่ภาพหน้าจอ) | ทุกหัวข้อ | validate response ไม่ได้ |
| API-DOC-CLR-06 | ชื่อoperation/enum พิมพ์ผิดและไม่คงที่: `ChanngeMSISDN` (p59), `ChanngeOwner` (p70), `Topup`/`TopUp` (p15 vs p53 vs p89), `Varity` (p100) | ตามหน้า | map enum ผิด ระบบปลายทาง reject |
| API-DOC-CLR-07 | `OwnershipInfo.BEID` = `20101` (p11, p20) แต่ `101` (p14, p51, p78, p89) | ตามหน้า | ส่งค่า BEID ผิดระบบ |

## B. Authentication / Transport

| ID | ประเด็น | หลักฐาน | ผลกระทบ |
|---|---|---|---|
| API-DOC-CLR-08 | **ไม่มีข้อกำหนด auth ของตัว WOM เอง** (ผู้เรียก WOM authenticate อย่างไร, มี IP allowlist, mTLS, WS-Security หรือไม่) | ไม่มีในเอกสาร; p11 อธิบายเฉพาะ `AccessSecurity` ที่ WOM ใส่ไปให้ OCS | ออกแบบ security ของ SOAP endpoint ไม่ได้ |
| API-DOC-CLR-09 | ไม่มี timeout/SLA ต่อ dependency (OCS, Provisioning, HLR, SCG) และไม่มี HTTP status/ fault contract | ทั้งเล่ม | กำหนด retry/backoff/circuit breaker ไม่ได้ |
| API-DOC-CLR-10 | "retry 3 times" (p6) ไม่ระบุ interval, backoff, เงื่อนไข fail ที่นับ, และสิ่งที่ทำเมื่อครบ 3 ครั้ง | p6 annotation; XLSX `ReturnMessage` มี `Retry 1` | พฤติกรรม retry ขัดกับที่ระบบจริงทำ |
| API-DOC-CLR-11 | `OrderCallType = A` (asynchronous) มีอยู่ใน field table แต่ไม่มีการอธิบาย callback/ผลลัพธ์ทางกลับ | p11 | implement async path ไม่ได้ |
| API-DOC-CLR-12 | ไม่ระบุว่า `MessageSeq` ต้อง unique หรือไม่ และ WOM ใช้เป็น idempotency key หรือไม่ | p11 | duplicate order handling ไม่ชัด |

## C. Order semantics

| ID | ประเด็น | หลักฐาน | ผลกระทบ |
|---|---|---|---|
| API-DOC-CLR-13 | `OrderItemType → OrderItemId` **ไม่คงที่ระหว่าง API** (เช่น `TopUp` = 300 ที่ p15 แต่ 100 ที่ p53; `ChanngeOwner` กับ `ChangePO` = 100 ทั้งคู่ที่ p72) | p15, p39, p53, p72, p80 | ตรวจ/สร้าง order item ผิด |
| API-DOC-CLR-14 | ไม่มีกติกา partial success เมื่อ order มีหลาย item และไม่ระบุว่า `StartOrderItemId` ใช้ resume อัตโนมัติหรือ manual | p11 | recovery หลัง fail ครึ่งทางไม่ชัด |
| API-DOC-CLR-15 | `Revision` ใช้แทนการ resubmit ทั้ง order หรือเฉพาะ item และปลายทาง dedupe ด้วยอะไร | p11 | เสี่ยงทำรายการซ้ำ (การเงิน/สถานะ) |
| API-DOC-CLR-16 | ลำดับขั้นระหว่าง OCS กับ HLR/Provisioning **ต่างกันในแต่ละ flow** (เช่น Terminate ปกติ = HLR ก่อน OCS แต่ Un Pre-Provisioning = OCS ก่อน) — อันไหนคือกติกาจริง | p33 vs p36 | ทำ rollback/compensation ผิดลำดับ |
| API-DOC-CLR-17 | เอกสารไม่ได้ระบุว่า operation ใดต้องผ่าน WOM (channel 3) และ operation ใดไปทาง API Converter (channel 2) | p5 | ขอบเขต WOM กว้างเกิน/แคบเกิน |

## D. ข้อมูลอ้างอิงที่ต้องขอจากเจ้าของระบบ

| ID | ประเด็น | หลักฐาน | ผลกระทบ |
|---|---|---|---|
| API-DOC-CLR-18 | **ตาราง `SCG Product Mapping`** (offer → 3G/4G profile TPLID, bandwidth profile) ไม่มีเนื้อหาในเอกสาร | p6, p40, p66, p73 | ทำ provisioning/SCG step ไม่ได้ (BR-13, BR-14) |
| API-DOC-CLR-19 | สูตรคำนวณ account credit limit ของ postpaid/hybrid (flow บอกแค่ "Calculate Account Credit Limit") | p7, p8, p81 | ส่ง credit limit ผิดเข้าระบบการเงิน |
| API-DOC-CLR-20 | ตาราง `ReturnCode` ฉบับเต็มของ OCS/CBS + ตัวอย่าง SOAP Fault | ไม่มีในเอกสาร | map error ไม่ได้ (ดู `error-code-catalog.md`) |
| API-DOC-CLR-21 | `QueryValidity`/`QueryMultiSim` อยู่บน `cat_rtc_om` (PHP) ไม่ใช่ `cat_wom` — ใครเป็นเจ้าของ/ผู้เรียกในสถาปัตยกรรมใหม่ | p61, p101 | วาง service boundary ผิด |
| API-DOC-CLR-22 | `BusinessCode` ปรากฏใน envelope จริง (XLSX) แต่ไม่มีในตาราง field — ค่าที่อนุญาตมีอะไรบ้าง | XLSX vs p11 | header ไม่ครบ |
| API-DOC-CLR-23 | ไฟล์ XLSX มี MSISDN/IMSI/OrderId และค่า `AccessSecurity.Password` ของ SIT — อนุญาตให้เก็บใน repo หรือต้องย้ายออก/ปิดสิทธิ์ | `TESTCASE_MML_CREATESUB_20260611_TB_WOM.xlsx` | ความเสี่ยงข้อมูลรั่ว (แม้เป็น SIT) |

## E. ความเชื่อมโยงกับงานที่มีอยู่

| ID | ประเด็น | หลักฐาน | ผลกระทบ |
|---|---|---|---|
| API-DOC-CLR-24 | เอกสารนี้เป็นหลักฐานปิด **CLR-036 (legacy contract freeze)** ได้หรือไม่ ในเมื่อไม่มี WSDL/XSD และไม่ยืนยันเวอร์ชัน | เทียบ `08-modernization-blueprint/need-clarification.md`, ADR-015 | ตีความว่า contract ครบทั้งที่ยังไม่ครบ |
| API-DOC-CLR-25 | หน้าจอของ order เหล่านี้ (ถ้าต้องมีใน UI ใหม่) อยู่นอกเอกสารทั้งหมด — ต้องมี screen spec แยกหรือไม่ | ไม่มีในเอกสาร/`09-wom-ui-mockup` | ออกแบบ UI ไม่ได้ |

## สรุปเชิงตัวเลข

- OPEN: **25 ข้อ** (CLR-01…25)
- ข้อที่เป็น **blocker ต่อการ implement** จริง: 01, 03, 04, 08, 09, 13, 16, 18, 19, 20
- ข้อที่เป็น **blocker ต่อการปิด CLR-036**: 01, 03, 24
