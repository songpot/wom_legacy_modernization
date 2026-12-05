# 11.2 — API Catalog

ทุกแถวมาจากหัวข้อในเอกสาร `WOMAPIspecificationTraining.v.0.1` (อ้างหน้า) และ
ยืนยันด้วยไฟล์ `TESTCASE_MML_CREATESUB_20260611_TB_WOM.xlsx`
**สถานะ implementation ใน repo นี้: ยังไม่มีตัวใดถูก implement** (ดู §4)

## 1. กลุ่มที่ 1 — WOM → OCS/CBS (SOAP, `/cat_wom/services/…`)

Base: `http://10.100.74.21:8000/cat_wom/services/<port>` — เอกสารระบุ "Convert to OCS Format"
คือ WOM รับ request จาก OM แล้วแปลง/ส่งต่อเป็นรูปแบบ Huawei CBS

| # | ชื่อ API ในเอกสาร | SOAP port | หน้าที่ตามเอกสาร | หน้า | หลักฐาน XLSX |
|---|---|---|---|---|---|
| 1 | CreateSubscriberBinding | `BcServicesCreateSubscriberPort?wsdl` | สร้าง subscriber/account/customer ใหม่บน OCS | p10 | `R5`, `R7`, `R8`, `R9` |
| 2 | SubActivation | `BcServicesSubActivationPort?wsdl` | เปิดใช้งาน (first activation) ให้ subscriber | p18 | `R6` |
| 3 | ChangeSubStatus | `BcServicesChangeSubStatusPort` | เปลี่ยนสถานะ sub (suspend/barring/reconnect) | p30 | — |
| 4 | SubDeactivation | `BcServicesSubDeactivationPort` | ยกเลิก/ปิด subscriber (terminate) | p37 | `R25` |
| 5 | ChangeSubOffering | `BcServicesChangeSubOfferingPort?wsdl` | เปลี่ยน PO / เพิ่ม-ลบ SO | p49 | `R20`–`R22` |
| 6 | ChangeSubIdentity | `BcServicesChangeSubIdentityPort` | เปลี่ยน MSISDN/IMSI, จัดการ multi SIM | p57 | — |
| 6.1 | QueryMultiSim | *PHP SOAP* `http://10.100.74.21/cat_rtc_om/query_msim_ws.php` | query IMSI บน OCS และ HLR | p61 | — |
| 6.2 | FeeDeduction | `BcServicesFeeDeductionPort?wsdl` | หักค่าบริการ | p63 | — |
| 7 | ChangeSubOwnership | `BcServicesChangeSubOwnershipPort?wsdl` | โอนเจ้าของ (change owner) | p68 | — |
| 8 | ChangeSubPaymentMode | `BcServicesChangeSubPaymentModePort?wsdl` | สลับ prepaid/postpaid/hybrid | p75 | — |
| 9 | ChangeCreditLimit | `BcServicesChangeCreditLimitPort?wsdl` | ปรับ credit limit / consumption limit | p82 | — |
| 10 | Recharge | `BcServicesRechargePort?wsdl` | เติมเงิน (voucher/cash) | p87 | — |
| 11 | BalancetoValid | `BcServicesBalancetoValidPort?wsdl` | แลก balance เป็นวันใช้งาน | p91 | `R26` |
| 12 | TransferBalance | `BcServicesTransferBalancePort?wsdl` | โอน balance ระหว่าง subscriber | p97 | — |
| 13 | QueryValidity | *PHP SOAP* `http://10.100.74.21/cat_rtc_om/query_validity_ws.php` | query บริการเสริม (variety service) บน HLR | p101 | `R27` |
| 14 | ChangeSubInfo | `BcServicesChangeSubInfoPort?wsdl` | แก้ข้อมูล sub (ภาษา, CA, birth date) | p105 | `R23`, `R24` |
| 15 | Adjustment | `BcServicesAdjustmentPort?wsdl` | ปรับ balance/free unit (CR/DR) | p111 | — |
| 16 | ChangeSubValidity | `BcServicesChangeSubValidityPort?wsdl` | ต่ออายุ (extend expire date) | p118 | — |
| 17 | ChangeOfferingProperty | `BcServicesChangeOfferingPropertyPort?wsdl` | เพิ่ม/ลบ FN (family number) property | p122 | — |
| 18 | CreateGroup | `BcServicesCreateGroupPort?wsdl` | สร้าง CUG / pool | p126 | — |
| 19 | ChangeGroupOffering | `BcServicesChangeGroupOfferingPort?wsdl` | เปลี่ยน offering ของ group | p131 | — |
| 20 | GroupDeactivation | `BcServicesGroupDeactivationPort?wsdl` | ลบ CUG / pool | p135 | — |
| 21 | AddGroupMember | `BcServicesAddGroupMemberPort?wsdl` | เพิ่มสมาชิกเข้า group | p140 | — |
| 22 | ChangeRscRelation | `BcServicesChangeRscRelationPort?wsdl` | เปลี่ยนความสัมพันธ์การใช้ free unit ร่วมกัน | p145 | — |
| 23 | DelGroupMember | `BcServicesDelGroupMemberPort?wsdl` | ลบสมาชิกออกจาก group | p150 | — |
| 24 | WoService | `WoServicesPort` | service รวม (เอกสารไม่ครบ) | p153 | — |

รวม: **24 หัวข้อ / 26 endpoint** (นับ 6.1, 6.2 และนับ PHP SOAP 2 ตัวแยกจาก `/cat_wom`)

## 2. Top-level diagram (p5)

เอกสารแบ่งช่องทางรับงานของ OM เป็น 3 แบบ:

1. **Channel 1** — Non-Order Flow: OM ยิง API ตรงไป OCS
2. **Channel 2** — Non-Order Flow ที่ OCS ไม่รองรับ: OM → **API Converter** → OCS
3. **Channel 3** — Order Flow: OM → **WOM** → OCS (group API request)

ขั้นตอนรวม (p5): OM รับ requirement → ส่ง order ไป OCS ผ่าน 3 ช่องทาง →
WOM/Converter ส่ง provisioning command ไป Provisioning System → HLR/SCG →
ส่งผลกลับ OM

> **ข้อสังเกตสำคัญ:** เอกสารนี้วางตำแหน่ง WOM เป็น "order flow adapter" ที่ต้อง
> คุยกับ Provisioning/HLR/SCG ด้วย ไม่ใช่แค่ SOAP proxy ไป OCS
> (ดู `integration-flow.md` ซึ่งทุก flow มีขั้น provisioning/HLR/SCG)

## 3. รูปแบบสัญญา

- SOAP 1.1 (`soapenv:Envelope`, `soapenv:Header` ว่าง) over HTTP POST
- namespace: `bcs` = `http://www.huawei.com/bme/cbsinterface/bcservices`,
  `cbs` = `.../cbscommon`, `bcc` = `.../bccommon`,
  `ars`/`arc` = arservices/arcommon (สำหรับ recharge/balance)
- response element ตั้งชื่อ `<Operation>ExtResultMsg` (มีข้อยกเว้น `WoServicesPort`)
- ไม่มี REST/JSON endpoint ใดในเอกสาร

## 4. สถานะใน repository นี้

| ชั้น | สถานะ |
|---|---|
| SOAP endpoint `/cat_wom/services/*` | **ไม่มี** — `apps/backend` ปัจจุบันเสิร์ฟเฉพาะ `/api/ui/v1/**` (REST/JSON) |
| SOAP client ไป OCS/CBS | **ไม่มี** |
| Provisioning / HLR / SCG client | **ไม่มี** |
| Queue/order model (`OrderRequest`, `OrderItem`, revision) | **ไม่มี** ใน schema POC |
| UI สำหรับ order เหล่านี้ | **ไม่มี** (WOM UI ที่ทำแล้วคือ Event Info/Base Info/Security) |

เหตุผลที่ยังไม่ implement: ต้องมี contract freeze + คำตอบ `API-DOC-CLR-*`
ก่อน (ดู [`implementation-impact.md`](implementation-impact.md))
