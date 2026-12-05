# 11.5 — Business Rules (ยืนยันจากเอกสารเท่านั้น)

กติกาทั้งหมดด้านล่าง **มีแหล่งอ้างอิงในเอกสาร** — ข้อที่เอกสารไม่ได้ระบุจะไม่ถูก
เติมเอง แต่ไปอยู่ใน [`need-clarification.md`](need-clarification.md)

## 1. กติกาเกี่ยวกับ Order (ใช้ทุก API)

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-01 | request ทุกตัวต้องมี `RequestHeader.Version = 1` | p11 |
| BR-02 | `OrderRequest.Revision` = `0` สำหรับการรันครั้งแรก และเพิ่มเป็น `1,2,3…` เมื่อ rerun | p11 |
| BR-03 | `StartOrderItemId` ระบุ item ที่เริ่ม process → order หนึ่งชุดมีหลาย item และ rerun ต่อจาก item ได้ | p11 |
| BR-04 | `OrderCallType` มี 2 ค่า: `S` synchronous, `A` asynchronous | p11 |
| BR-05 | `OrderItemId` เริ่มที่ `1,2,3…` และ `OrderItemType` เป็นตัวกำหนดชนิดงาน | p12 |
| BR-06 | response ทุกตัวต้องมี `OrderResult` ที่มี `OrderId`, `OrderItemId`, `ReturnCode`, `ReturnMessage` | XLSX `R5`–`R27`, p154 |
| BR-07 | `ReturnCode = 0` หมายถึงสำเร็จ | XLSX ทุกแถว |
| BR-08 | `MessageSeq` ใช้เป็น unique id ของ request ได้ตามที่ผู้ใช้ระบบกำหนด (ไม่บังคับว่าต้อง unique) | p11 |

## 2. กติกา Provisioning / Profile (จาก flow)

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-09 | Prepaid Blank SIM ใช้ HLR profile 3G TPLID = 35, 4G TPLID = 45 | p6, p8 |
| BR-10 | Postpaid Blank SIM ใช้ 3G TPLID = 39, 4G TPLID = 49 | p7 |
| BR-11 | Pre-Provisioning SIM ใช้ Profile TPLID = 30 และสร้างเป็น subscriber สถานะ idle พร้อม primary offer | p9 |
| BR-12 | Tourist SIM ใช้ 4G Tourist SIM profile TPLID = 44 | p18 |
| BR-13 | WOM ต้องตรวจ 3G/4G profile ของ offer ในตาราง **SCG Product Mapping** ก่อนส่ง provisioning | p6, p66, p73 |
| BR-14 | หลัง OCS เปลี่ยน offer ต้อง query FU และ map bandwidth profile จากตาราง SCG Product ก่อนสั่ง SCG | p40–p48, p109 |
| BR-15 | ถ้า SCG มี product เดียวกับ OCS แล้ว → ไม่ต้องทำอะไร; ถ้าไม่ตรง → subscriber product ใน SCG | p6 (diagram) |
| BR-16 | ถ้า provisioning ล้มเหลว ระบบ retry **3 ครั้ง** (ระบุใน diagram ของ flow) | p6 annotation |
| BR-17 | การ terminate multi SIM ต้อง query service และ delete multi SIM ที่ HLR ก่อน unsubscribe | p35 |

> BR-16 เป็นข้อความในภาพ ไม่มีตารางยืนยันค่า backoff/interval → CLR-08

## 3. กติกาข้อมูล Subscriber/Account

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-18 | `SubscriberInfo.Status`: `1` idle, `2` active, `3` Call Barring, `4` Suspend, `6` tested | p13 |
| BR-19 | `Offering.Status` (instance): `1` idle, `2` active, `4` suspend | p15, p22 |
| BR-20 | `PaymentType` ของ account: `0` prepaid, `1` postpaid; `SubPaymentMode.PaymentMode`: `0` prepaid, `1` postpaid, `2` hybrid | p12, p13 |
| BR-21 | `AcctType`: `1` payment account, `2` billing account | p12 |
| BR-22 | `SubClass`: `1` formal, `2` test, `3` inter-network, `4` IOT formal, `5` IOT test | p13 |
| BR-23 | `NetworkType`: `1` GSM, `2` CDMA, `3` ADSL, `4` fixed-line | p13 |
| BR-24 | `CustType`: `1` individual, `2` corporate, `3` family; `CustNodeType`: `1` registrant, `2` org/dept user, `3` individual user; `CustClass`: `1` formal, `2` test | p12 |
| BR-25 | `RegisterCustomer.OpType`: `1` = New CA, `2` = Old CA | p12 |
| BR-26 | `SubIdentityType`: `1` MSISDN, `2` IMSI; subscriber มี primary identity ได้เพียงตัวเดียว (มือถือ = MSISDN) | p14 |
| BR-27 | วันที่ทั้งหมดใช้รูปแบบ `yyyyMMddHHmmss` | p12, p14, p22 |
| BR-28 | `CurrencyID = 1141` = Thai Baht | p12 |
| BR-29 | `CreditLimit.LimitValue = -1` = ไม่จำกัดวงเงิน | p13 |
| BR-30 | `LimitPlanCode`: `F` fix, `D` dynamic | p13 |
| BR-31 | `AcctPayMethod`: `1` active payment, `2` automatic payment (ใช้เมื่อ PaymentMode = 2) | p12 |
| BR-32 | Hybrid subscriber ใช้ `SubPaymentMode.AcctList` + `PayRelation` แทน `AcctKey` เดี่ยว | p13 |
| BR-33 | `SubDFTAcct.PayRelationKey` = `1` สำหรับ prepaid/postpaid | p22 |

## 4. กติกา Effective Time / Validity

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-34 | `EffectiveTime.Mode`: `I` = ทำงานทันที, `N` = รอบบิลถัดไป, `S` = เวลาที่กำหนด | p15, p23 |
| BR-35 | `ChangeSubValidity.OpType`: `1` ต่อจาก validity เดิม, `2` ต่อจากวันที่ปัจจุบัน, `3` เลือกค่าที่มากกว่าระหว่างสองแบบ | p120 |
| BR-36 | `ValidityIncrement` เป็นจำนวนวัน | p120 |
| BR-37 | `BalancetoValid`: `ExchangeAmt > 0` และ `ExtendDays > 0` | p93 |
| BR-38 | `TransferBalance.TransferAmount` ต้องมากกว่า 0 | p39, p99 |

## 5. กติกาสถานะ (ChangeSubStatus)

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-39 | `OpType` ของ `ChangeSubStatus` มี 26 ค่า แยกตามผู้สั่ง (customer/CAT/arrears/credit control/operator/fraud/extortion/bypass) และ `00` = set SIM เป็น idle | p31–p32 |
| BR-40 | `OrderItemType` ของ API นี้มีเฉพาะ `Suspend` และ `Reconnect` | p31 |

## 6. กติกา Deregistration

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-41 | `SubDeactivation.OpType`: `1` pre-deregistration, `2` deregistration, `3` deregister + ลบ account/customer data | p39 |
| BR-42 | `SubProperty.C_DEREG_REASON`: `0` normal, `1` MultiSIM | p39 |

## 7. กติกาการเงิน

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-43 | `RechargeChannelID`: `0` IVR, `1` USSD, `2` SMS, `3` WebService, `4` GUI, `5` task, `6` automatic, `7` reserved | p14, p89 |
| BR-44 | `CashPayment.PaymentMethod`: `1001` cash, `2001` credit card, `3001` check, `4001` debit card | p89 |
| BR-45 | `ChargeAmt` รวม VAT แล้ว | p23 |
| BR-46 | `Adjustment.OpType = 1` บังคับ `AdjustmentType` + `AdjustmentAmt`; `OpType = 2` บังคับ `FreeUnitInstanceID` หรือ `BalanceID` | p113 |
| BR-47 | `AdjustmentType`: `1` CR, `2` DR, `3` CR to billing, `4` DR to billing (`FreeUnit` ใช้เฉพาะ `1`/`2`) | p113 |
| BR-48 | `TmpCreditLimit.OpType = 2 or 3` ต้องส่ง `CreditInstID`; `= 1 or 3` ต้องส่ง `NewTmpLimitAmount`, `ExpirationTime`, `NewTmpLimitAmountType` | p84 |
| BR-49 | `NewTmpLimitAmountType`: `1` fixed value, `2` permillage ของ initial credit | p84 |
| BR-50 | `MesureType`: `1` duration (sec), `2` traffic (bytes), `3` others (item); `MeasureID` `1003` Second, `1006` Times, `1101` Item, `1106` Bytes | p85 |

## 8. กติกา Payment Mode / Ownership

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-51 | `ChangeSubPaymentMode.OpType`: `1` pre→post, `2` post→pre, `3` pre→hybrid, `4` post→hybrid, `5` hybrid→pre, `6` hybrid→post | p77 |
| BR-52 | `ControlProperty.Code = BalanceTransferFlag`, `Value = Y` เมื่อต้องโอน balance ตอนสลับ payment mode | p78 |
| BR-53 | SWAP ไป postpaid ต้องตามด้วย `ChangeConsumptionLimit`; SWAP ไป prepaid ไม่ต้อง | p73–p74 |
| BR-54 | `TransferType`: `0` external→CBS, `1` CBS→external, `2` ภายใน CBS | p39, p99 |

## 9. กติกา Group / FN

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-55 | `OfferingClass`: `I` individual, `G` group, `M` group member; `BundledFlag`: `S` simple, `B` bundled | p129 |
| BR-56 | `OfferingOwner.OwnerType`: `C` customer, `A` account, `S` subscriber, `G` subscriber group | p129 |
| BR-57 | `ActivationTime.Mode`: `U` first-use, `M` manual, `A` automatic | p130 |
| BR-58 | `RscRelation.RelationObjType`: `S` subscriber (ค่าเดียวที่ใช้ได้ตอนนี้), `C` customer | p142, p147 |
| BR-59 | `ShareLimit.LimitCycleType`: `B` bill cycle, `D` day, `M` month; `PaymentLimit` เพิ่ม `W` week | p143 |
| BR-60 | FN ใช้ `PropCode = C_FNINFO`, `PropType = 2`, `SubPropCode = C_FN_NUMBER` | p124 |
| BR-61 | เพิ่ม/ลบ FN number ทำผ่าน `ChangeOfferingProperty` (ไม่ใช่ API แยก) | p121–p124 |

## 10. กติกา HLR rights (จากตารางรหัส)

| # | กติกา | หลักฐาน |
|---|---|---|
| BR-62 | ค่า right `1` = restricted, `0` = not restrict สำหรับ `H_SUB_*` ส่วนใหญ่ | p103, p108 |
| BR-63 | `WOM_Bar_Outgoing` ต้องตั้งทั้ง `C_SUB_NOROAM_CALL_RIGHT = 2` และ `H_SUB_VOICE_OUTGOING_RIGHT = 1` | p108 |
| BR-64 | `WOM_Bar_IR` ต้องตั้งหลายรหัสพร้อมกัน (`C_SUB_INTERROAM_CALL_RIGHT`, `C_SUB_VOICE_ROAM_RIGHT`, `C_SUB_SMS_ROMING_RIGHT`, `C_SUB_GPRS_ROAM_RIGHT`, `H_SUB_INTERROAM_CALL_RIGHT`) | p108 |
| BR-65 | `ERROR_CODE = 0` = ไม่มี error ในการ query HLR (QueryValidity/QueryMultiSim) | p62, p103 |

## 11. สิ่งที่เอกสาร **ไม่ได้** ระบุ (ห้ามเติมเอง)

- กติกาการคำนวณ credit limit ของ postpaid/hybrid (flow บอกแค่ว่า "คำนวณ")
- กติกา reconciliation ระหว่าง OCS กับ SCG
- เงื่อนไขทางธุรกิจที่ทำให้ order ถูก reject
- mapping ระหว่าง `event_type`/`event_class` ของ RTC-OM กับ order ประเภทนี้
- สิทธิ์ผู้ใช้ (ใครสั่ง order ใดได้) — เอกสารมีแต่ `OperatorInfo.OperatorID`
- การจัดการกรณี partial success หลาย item ใน order เดียว
