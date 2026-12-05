# 11.1 — Document Inventory & Inspection Coverage

ตรวจเมื่อ 2026-12-05 จาก working tree จริง (`ls -la legacy/document`)

## 1. รายการไฟล์ทั้งหมด (ครบทุกไฟล์ ไม่มีการกรอง)

`legacy/document/` มี **2 ไฟล์** ไม่มีโฟลเดอร์ย่อย

| # | ไฟล์ | ขนาด (bytes) | นามสกุลจริง | รูปแบบ | จำนวนหน้า/sheet | สถานะการตรวจ |
|---|---|---|---|---|---|---|
| 1 | `WOMAPIspecificationTraining.v.0.1_30102020.pdf` | 13,388,399 | PDF 1.x | PDF (mixed: text + screenshot + vector diagrams) | 154 หน้า | **ตรวจครบ 154/154** |
| 2 | `TESTCASE_MML_CREATESUB_20260611_TB_WOM.xlsx` | 21,568 | ZIP/OOXML | XLSX, 1 sheet `After_20260611` (A1:I27) | 27 rows × 9 cols | **ตรวจครบทั้ง sheet** |

ไม่มีไฟล์ชนิด DOCX, PPTX, XLS, XML, WSDL, XSD, JSON, TXT ในโฟลเดอร์นี้
(ตรวจด้วย `ls` แล้ว — ไม่มีการเดา)

## 2. วิธีตรวจ (local tools เท่านั้น ไม่มีการอัปโหลดออกนอกเครื่อง)

| ขั้นตอน | เครื่องมือ | ผลลัพธ์ |
|---|---|---|
| text layer ทั้งเอกสาร | `pdftotext -layout -enc UTF-8` | 3,518 บรรทัด |
| text ต่อหน้า + จำนวนภาพ/drawing ต่อหน้า | PyMuPDF (`page.get_text`, `get_images`, `get_drawings`) | 154 ไฟล์หน้า, ทราบหน้าที่เป็นภาพล้วน |
| ตรวจหน้าภาพ (sequence diagram + ตัวอย่าง XML) | PyMuPDF render 110 dpi → ตรวจด้วยตา | p6, p10, p19, p30, p61, p101, p153 |
| XLSX | `openpyxl` (data_only) | dump ทุก cell ของ sheet เดียว |

ไฟล์ที่สกัดได้คือ scratch (`build/doc-extract/`, git-ignored) — **ไม่ commit**
เพราะมีข้อมูล SIT และเป็น derived artifact

## 3. โครงสร้างเอกสาร PDF (สารบัญจาก p3–p4)

| ช่วงหน้า | เนื้อหา |
|---|---|
| p1–p4 | ปก, version history, สารบัญ |
| p5 | WOM High Level Diagram + คำอธิบาย 3 channel |
| p6–p9 | Create Subscriber flows (prepaid / postpaid / hybrid / pre-provisioning) |
| p10–p14 | API 1 CreateSubscriberBinding (field tables ครบ) |
| p15–p17 | Activate Pre-Provisioning flows (NEW CA / existing CA / tourist) |
| p18–p24 | API 2 SubActivation |
| p25–p29 | Change Subscriber Status flows (cust/CAT/debt/fraud, reconnect, MSISDN status) |
| p30–p32 | API 3 ChangeSubStatus (รวม OpType 26 ค่า) |
| p33–p36 | UnSubscribe flows (terminate, transfer balance, multi SIM, un-preprovisioning) |
| p37–p39 | API 4 SubDeactivation |
| p40–p48 | Change Package flows (PO/SO prepaid/postpaid/hybrid) |
| p49–p53 | API 5 ChangeSubOffering |
| p54–p56 | Change Subscriber Identity flows (MSISDN / SIM / multi SIM) |
| p57–p60 | API 6 ChangeSubIdentity |
| p61–p62 | API 6.1 QueryMultiSim (PHP SOAP) |
| p63–p65 | API 6.2 FeeDeduction |
| p66–p67 | Change Owner flows |
| p68–p72 | API 7 ChangeSubOwnership |
| p73–p74 | SWAP Payment Mode flows |
| p75–p80 | API 8 ChangeSubPaymentMode |
| p81 | Change CreditLimit flow |
| p82–p85 | API 9 ChangeCreditLimit (+ MeasureID table) |
| p86 | Recharge flow |
| p87–p89 | API 10 Recharge |
| p90 | Balance to Valid flow |
| p91–p93 | API 11 BalancetoValid |
| p94–p96 | Balance Transfer flows |
| p97–p99 | API 12 TransferBalance |
| p100 | Varity Service flows (on/off, southern region) |
| p101–p103 | API 13 QueryValidity (PHP SOAP) + HLR right-code table |
| p104 | Change Subscriber Information flows (edit CA / language) |
| p105–p108 | API 14 ChangeSubInfo + HLR right-code table (ชุดใหญ่) |
| p109–p110 | Adjustment flows |
| p111–p116 | API 15 Adjustment + BalanceType / FreeUnitType / FreeUnit-by-service tables |
| p117 | Extend Expire Date flow |
| p118–p120 | API 16 ChangeSubValidity |
| p121 | FN flows |
| p122–p124 | API 17 ChangeOfferingProperty |
| p125 | CUG / Pool create flows |
| p126–p130 | API 18 CreateGroup |
| p131–p134 | API 19 ChangeGroupOffering |
| p134–p135 | Group Deactivation flow |
| p135–p139 | API 20 GroupDeactivation |
| p139 | Add Group Member flows |
| p140–p144 | API 21 AddGroupMember |
| p145–p148 | API 22 ChangeRscRelation |
| p149 | Delete Group Member flows |
| p150–p152 | API 23 DelGroupMember |
| p153–p154 | API 24 WoService (field table **ไม่ครบ** — จบที่ `OrderObjCode`/`PrimaryIdentity`) |

## 4. Coverage ระดับเนื้อหา

| ประเภทเนื้อหา | ครอบคลุม | หมายเหตุ |
|---|---|---|
| ชื่อ API + TOC | 24/24 | p3–p4 |
| API URL / transport | 26/26 (รวม PHP SOAP 2 ตัว) | ทุก API มี URL ในหน้าแรกของหัวข้อ |
| Request field tables | 22/24 ครบ, 2 ตัวบางส่วน | `QueryMultiSim`/`QueryValidity` เป็นตารางสั้น (Code/Value), `WoService` table ไม่ครบ (p154) |
| Response field tables | **ไม่ครบ** | เอกสารแสดง response เป็นภาพหน้าจอ + คำอธิบายสั้น; รายละเอียด `OrderResult` ยืนยันได้จาก XLSX |
| ตัวอย่าง XML request/response | เป็น **ภาพหน้าจอ** (ไม่ใช่ text) | ตรวจด้วยตา p10, p19, p30, p61, p101, p153; envelope ที่สมบูรณ์มาจาก XLSX |
| Error codes | **บางส่วน** | เฉพาะ `ReturnCode` และ `ERROR_CODE`/`ERROR_MESSAGE` — ไม่มี catalog |
| Flow / integration sequence | 19 flow | ครบตามสารบัญ (ดู `integration-flow.md`) |
| Timeout / retry / SLA | **ไม่มีตาราง** | มีเพียง annotation ใน diagram p6 ("retry 3 times") |
| Authentication ของตัว WOM เอง | **ไม่มี** | เอกสารอธิบายเฉพาะ `AccessSecurity` ที่ WOM ใส่ไปให้ OCS |
| WSDL / XSD | **ไม่มีไฟล์แนบ** | เอกสารอ้าง `?wsdl` ของระบบจริงเท่านั้น |

## 5. ข้อขัดแย้ง/ความไม่สอดคล้องของ "ตัวเอกสาร" เอง

| # | ประเด็น | หลักฐาน |
|---|---|---|
| D-1 | ชื่อไฟล์ลงท้าย `30102020` (30/10/2020) แต่ version history ระบุ `25/05/2020` | ไฟล์ vs p2 |
| D-2 | `OwnershipInfo.BEID` = `20101: TOT` (p11, p20) แต่ `101: TOT` (p14, p51, p78, p89) | p11 vs p14 |
| D-3 | ชื่อ operation บางตัวพิมพ์ผิดและใช้ต่างกัน: `ChanngeMSISDN` (p59), `ChanngeOwner` (p70), `Varity Service` (p100–p101) | ตามหน้า |
| D-4 | `OrderItemId` ของ `OrderItemType` เดียวกันให้ค่าต่างกันในแต่ละ API (เช่น `TopUp` = 300 ที่ p15 แต่ 100 ที่ p53) | p15, p39, p53, p72, p80 |
| D-5 | API 3 และ API 24 ไม่มี `?wsdl` ต่อท้าย URL ขณะที่ตัวอื่นมี | p30, p153 |
| D-6 | ตาราง field ฝั่ง response ไม่มีในเอกสาร (มีแต่ภาพ) แต่ TOC ยังนับเป็นส่วนหนึ่งของหัวข้อ | ทุกหัวข้อ API |

ข้อขัดแย้งเหล่านี้ **ไม่ถูก reconcile เงียบ ๆ** — ถูกยกเป็น `API-DOC-CLR-*`
ใน [`need-clarification.md`](need-clarification.md)

## 6. ไฟล์ XLSX — สิ่งที่พบ

- Sheet เดียว `After_20260611`, หัวตารางที่ `R4`:
  `IMSI / FREQ | Payment Type | API WOM | PROFILE | Order ID | Request | Response | MML | TESTCASE SUMMARY`
- แถวข้อมูล `R5–R27`: ชุด test ของ environment **"Testbed MY"** วันที่ 2026-06-11/12
- ทุกแถวที่ตรวจมี `TESTCASE SUMMARY = Y`
- ให้หลักฐานที่มีค่าที่สุด 3 อย่าง:
  1. **envelope จริง** (`soapenv:Envelope` → `RequestHeader` + `OrderRequest` + request body)
  2. **response จริง** (`…ExtResultMsg/OrderResult/ReturnCode/ReturnMessage`)
  3. ชุด `OrderItemType` ที่ใช้จริง (เช่น `NewSub_Preprovisioning`,
     `FirstAct_Prepaid_ExistingCA`, `NewSub_BlankSIM_Postpaid`, `ChangeSO`, `Terminate`,
     `BalanceToValid`, `ChangeSubInfo`)
- ข้อควรระวัง: ไฟล์นี้มี MSISDN/IMSI/OrderId จริง และค่า `AccessSecurity.Password`
  (shared secret ของ SIT) → **ห้าม redistribute, ห้ามคัดลอกค่าลงเอกสาร/commit**
