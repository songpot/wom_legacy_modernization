# 11.3 — API Contract Matrix

สัญญาทั้งหมดเป็น **SOAP/XML**. ตารางด้านล่างแยกเป็น (1) envelope กลางที่ทุก API
ใช้ร่วมกัน (2) contract ต่อ API (3) ตารางรหัสที่ใช้ซ้ำ

> แหล่งอ้างอิง: `WOMAPIspecificationTraining.v.0.1_30102020.pdf` หน้า p10–p154,
> และ envelope/response จริงจาก `TESTCASE_MML_CREATESUB_20260611_TB_WOM.xlsx`
> (แสดงเฉพาะโครงสร้าง ไม่คัดลอกค่าจริง)

## 1. Envelope กลาง (p11–p12, p20–p21, … ทุก API)

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:bcs="http://www.huawei.com/bme/cbsinterface/bcservices"
                  xmlns:cbs="http://www.huawei.com/bme/cbsinterface/cbscommon"
                  xmlns:bcc="http://www.huawei.com/bme/cbsinterface/bccommon">
  <soapenv:Header/>
  <soapenv:Body>
    <bcs:XxxExtRequestMsg>
      <RequestHeader>
        <cbs:Version>1</cbs:Version>
        <cbs:BusinessCode>…</cbs:BusinessCode>
        <cbs:MessageSeq>…</cbs:MessageSeq>
        <cbs:OwnershipInfo><cbs:BEID>…</cbs:BEID></cbs:OwnershipInfo>
        <cbs:AccessSecurity>
          <cbs:LoginSystemCode>…</cbs:LoginSystemCode>
          <cbs:Password>…</cbs:Password>
          <cbs:RemoteIP>…</cbs:RemoteIP>
        </cbs:AccessSecurity>
        <cbs:OperatorInfo>
          <cbs:OperatorID>…</cbs:OperatorID>
          <cbs:ChannelID>…</cbs:ChannelID>
        </cbs:OperatorInfo>
      </RequestHeader>
      <OrderRequest>
        <cbs:OrderId>…</cbs:OrderId>
        <cbs:Revision>0</cbs:Revision>
        <cbs:StartOrderItemId>1</cbs:StartOrderItemId>
        <cbs:OrderCallType>S</cbs:OrderCallType>
        <cbs:OrderItem>
          <cbs:OrderItemId>1</cbs:OrderItemId>
          <cbs:OrderItemType>…</cbs:OrderItemType>
        </cbs:OrderItem>
      </OrderRequest>
      <XxxRequest>…</XxxRequest>
    </bcs:XxxExtRequestMsg>
  </soapenv:Body>
</soapenv:Envelope>
```

| Field | ชนิด/ค่าที่อนุญาต | หมายเหตุ | หน้า |
|---|---|---|---|
| `RequestHeader.Version` | คงที่ `1` | | p11 |
| `RequestHeader.BusinessCode` | ชื่อ operation เช่น `CreateSubscriber`, `SubActivation` | **มีใน XLSX แต่ไม่มีในตาราง field ของ PDF** | XLSX `R5` |
| `RequestHeader.MessageSeq` | string | ใช้เป็น unique id ของ request ได้ตามผู้ใช้ระบบกำหนด | p11 |
| `OwnershipInfo.BEID` | `20101` = TOT (p11) / `101` = TOT (p14) | **ขัดแย้งกันในเอกสาร** → CLR-02 | p11, p14 |
| `AccessSecurity.LoginSystemCode` | login ของระบบที่เรียก | WOM เป็นผู้ใส่ค่าไปให้ OCS | p11 |
| `AccessSecurity.Password` | ค่าที่ระบบใช้ authenticate กับ OCS | เก็บเป็น shared secret | p11 |
| `AccessSecurity.RemoteIP` | IP ที่ใช้ callback (`OMWeb`, `OMESB`) | | p11 |
| `OperatorInfo.OperatorID` | รหัส operator | | p11 |
| `OperatorInfo.ChannelID` | channel ที่เรียก (`OMWeb`, `OMESB`) | | p11 |
| `OrderRequest.OrderId` | OrderId จากระบบภายนอก | ใช้เป็น idempotency key ตามธรรมชาติ | p11 |
| `OrderRequest.Revision` | `0` = first run, `1,2,3…` = rerun | กติกา rerun/resubmit | p11 |
| `OrderRequest.StartOrderItemId` | OrderItemId ที่เริ่ม process | ใช้ resume กลางชุด item | p11 |
| `OrderRequest.OrderCallType` | `S` = synchronous, `A` = asynchronous | XLSX ใช้ `S` ทุกแถว | p11, XLSX |
| `OrderItem[].OrderItemId` | `1,2,3…` | ผูกกับ `OrderItemType` ต่อ API | p12 |
| `OrderItem[].OrderItemType` | ดูตารางต่อ API | | p12 |

**ไม่มี HTTP header พิเศษใด ๆ ในเอกสาร** (ไม่มี Authorization/WSDL-Security ระบุ)
— การ authenticate ของ *ตัว WOM* เองไม่ถูกอธิบาย (CLR-01)

## 2. Response กลาง

จาก XLSX (ทุก operation ที่ทดสอบ):

```xml
<soapenv:Envelope><soapenv:Body>
  <XxxExtResultMsg xmlns="…/bcservices">
    <OrderResult xmlns="">
      <ns1:OrderId xmlns:ns1="…/cbscommon">…</ns1:OrderId>
      <ns2:OrderItemId xmlns:ns2="…/cbscommon">1</ns2:OrderItemId>
      <ns3:ReturnCode xmlns:ns3="…/cbscommon">0</ns3:ReturnCode>
      <ns4:ReturnMessage xmlns:ns4="…/cbscommon">…</ns4:ReturnMessage>
    </OrderResult>
  </XxxExtResultMsg>
</soapenv:Body></soapenv:Envelope>
```

| Field | ความหมาย | หลักฐาน |
|---|---|---|
| `OrderId` / `OrderItemId` | echo กลับตาม request | XLSX `R5`–`R27` |
| `ReturnCode` | `0` = สำเร็จ; ค่าอื่น = error (ไม่มีตารางรหัส) | p154 (WoService), XLSX |
| `ReturnMessage` | ข้อความจากระบบปลายทาง (OCS/HLR/SCG) รวมหลายระบบต่อกันได้ | XLSX `R6`, `R7` |

`ReturnMessage` ในหลักฐานจริงมีรูปแบบ **ผลรวมจากหลายระบบ** เช่น
`"<ระบบ> : <ข้อความ> on <timestamp> on <timestamp>"` และมี retry marker
(`Success CON Retry 1`) — ยืนยันว่า WOM/OCS มีการ retry ภายใน (ดู CLR-08)

## 3. Contract ต่อ API

### 3.1 API 1 — CreateSubscriberBinding (p10–p15)

- request body: `CreateSubscriberRequest`
- blocks: `RegisterCustomer`, `Account[]`, `Subscriber`, `PrimaryOffering`
- (`ModifyVoucherExtLockRequest`, `RechargeRequest`, `ChangeSubOfferingRequest`
  ถูกระบุว่าใช้ได้ใน operation เดียวกัน — p11 "Top Level")

| Object | Field | ค่า/ข้อจำกัด | หน้า |
|---|---|---|---|
| RegisterCustomer | `OpType` | `1` new CA, `2` old CA | p12 |
| RegisterCustomer | `CustKey` | key ของ customer ภายนอก | p12 |
| CustInfo | `CustType` | `1` individual, `2` corporate, `3` family | p12 |
| CustInfo | `CustNodeType` | `1` registrant, `2` org/dept user, `3` individual user | p12 |
| CustInfo | `CustClass` | `1` formal, `2` test | p12 |
| CustBasicInfo | `DFTWrittenLang`, `DFTIVRLang` | Thai/English (รหัสภาษาของ CBS) | p12 |
| IndividualInfo | `Birthday` | `yyyyMMddHHmmss` | p12 |
| Account | `AcctKey` | account key ภายนอก | p12 |
| AcctInfo | `BillCycleType`, `AcctType` | AcctType `1` payment, `2` billing | p12 |
| AcctInfo | `PaymentType` | `0` prepaid, `1` postpaid | p12 |
| AcctInfo | `AcctClass` | `1` formal, `2` test | p12 |
| AcctInfo | `CurrencyID` | `1141` = THB | p12 |
| AcctInfo | `AcctPayMethod` | `1` active payment, `2` automatic (PaymentMode=2) | p12 |
| CreditLimit | `LimitType` | `C_INITIAL_CREDIT_LIMIT`, `C_OCS_POS_CREDIT_LIMIT` | p12–p13 |
| CreditLimit | `LimitValue` | `-1` = ไม่จำกัด | p13 |
| CreditLimit | `LimitPlanCode` | `F` fix, `D` dynamic | p13 |
| Subscriber | `subscriberKey` | key ภายนอก | p13 |
| SubscriberInfo | `SubClass` | `1` formal, `2` test, `3` inter-network, `4` IOT formal, `5` IOT test | p13 |
| SubscriberInfo | `NetworkType` | `1` GSM, `2` CDMA, `3` ADSL, `4` fixed-line | p13 |
| SubscriberInfo | `Status` | `1` idle, `2` active, `3` call barring, `4` suspend, `6` tested | p13 |
| ConsumptionLimit | `LimitType` | `C_BILL_CYCLE_LIMIT`, `W_DYNAMIC_LIMIT`, `W_NON_FIX_LIMIT` | p13 |
| ConsumptionLimit | `UnitType` | `M` money, `U` usage | p13 |
| SubBasicInfo | `SubLevel` | `1` normal | p14 |
| SubProperty | `Code` / `Value` | ดูตาราง HLR right codes (p108) | p14 |
| SubIdentity | `SubIdentityType` | `1` MSISDN, `2` IMSI | p14 |
| SubIdentity | `PrimaryFlag` | sub มี primary ได้ตัวเดียว (มือถือ = MSISDN) | p14 |
| PrimaryOffering | `OfferingKey.OfferingID` | offering spec id | p14 |
| EffectiveTime | วันที่ | `yyyyMMddHHmmss` | p14 |

`OrderItemType` (p12): `NewSub_Preprovisioning`, `NewSub_BlankSIM_Prepaid`,
`NewSub_BlankSIM_Postpaid`, `NewSub_BlankSIM_Hybrid`, `NewSub_IOT_Prepaid`,
`NewSub_IOT_Postpaid`, `AddPO`, `TopUp`, `AddSO`, `MultiSIM`, `Unlock_Southern`

`OrderItemId` (p15): NewSub_* = 100, AddPO = 200, TopUp = 300/310/320…,
AddSO = 400/410/420…, MultiSIM = 500, Unlock_Southern = 600

### 3.2 API 2 — SubActivation (p18–p24)

- body: `SubActivationRequest` (`SubAccessCode.PrimaryIdentity` = MSISDN)
- operation เดียวกันรองรับ: `ChangeSubOwnershipRequest`, `ChangeSubInfoRequest`,
  `ChangeSubOfferingRequest`, `FeeDeductionRequest`, `ModifyVoucherExtLockRequest`,
  `RechargeRequest`, `ChangeConsumptionLimitRequest` (p20)
- `OrderItemType` (p21): `FirstAct_Prepaid_NewCA`, `FirstAct_Prepaid_ExistingCA`,
  `FirstAct_Tourist_SIM`, `ChangeSubOwnership`, `ChangeSubInfo`, `ChangePO`,
  `AddSO`, `DeleteSO`, `Topup`, `ChangeSubCredit`, `Unlock_Southern`
- `OldOwnership.subscriberKey`, `NewOwnership` = `RegisterCustomer` + `Account[]` +
  `Subscriber` + `PrimaryOffering` + `SupplementaryOffering` (p21–p22)
- `SubDFTAcct.PayRelationKey` = `1` สำหรับ prepaid/postpaid (p22)

### 3.3 API 3 — ChangeSubStatus (p30–p32)

- body: `ChangeSubStatusRequest` → `OpType` + `SubAccessCode.PrimaryIdentity`
- `OrderItemType`: `Suspend`, `Reconnect`
- `OpType` 26 ค่า (p31–p32): `10` unbar/resume (customer), `11` barring (customer),
  `12` suspension (customer), `20` missing disclaiming, `22` missing claiming,
  `30` resume (arrears), `31` barring (arrears), `32` suspension (arrears),
  `40` resume (credit control), `41` barring (credit control), `42` suspension
  (credit control), `60` unbar (operator), `61` barring (operator), `62` suspension
  (operator), `70`/`71`/`72` fraud revocation/barring/suspend, `80`/`81`/`82`
  extortion, `90`/`91`/`92` bypass, `00` set SIM to idle

### 3.4 API 4 — SubDeactivation (p37–p39)

- body: `SubDeactivationRequest` (`OpType`, `SubAccessCode`, `SubProperty`)
- `OpType`: `1` pre-deregistration, `2` deregistration, `3` deregister + ลบ
  account/customer data
- `SubProperty`: `C_DEREG_REASON` = `0` normal / `1` multiSIM
- `OrderItemType`: `Terminate`, `TerminateMultiSIM`, `BalanceTransfer`
- `OrderItemId` (p39): 100 / 200 / 300
- `TransferBalanceRequest` ฝังได้: `TransferType`, `TransferorAcct`,
  `TransfereeAcct`, `TransferAmount`, `SrcBalanceType`, `DestBalanceType`

### 3.5 API 5 — ChangeSubOffering (p49–p53)

- body: `ChangeSubOfferingRequest` → `SubAccessCode`, `PrimaryOffering`
  (`NewPrimaryOffering.OfferingKey.OfferingID`, `EffectiveTime.Mode/Time`),
  `SupplementaryOffering` (`AddOffering[]`, `DelOffering[]`)
- `OfferingKey.PurchaseSeq`, `Status` (`1` idle, `2` active, `4` suspend)
- `EffectiveTime.Mode`: `I` immediately, `N` next bill cycle, `S` specified time
- `OrderItemType` (p51): `ChangePO`, `DeleteSO`, `AddSO`, `FeeDeduction`,
  `ModifyVoucherLock`, `TopUp`, `ChangeSubCredit`
- `OrderItemId` (p53): TopUp 100/110/120…, ChangeSubCredit 200,
  DeleteSO 300/310/320…, ChangePO 400, AddSO 500/510/520…, FeeDeduction 600

### 3.6 API 6 — ChangeSubIdentity (p57–p60) + 6.1 QueryMultiSim (p61) + 6.2 FeeDeduction (p63)

- body: `ChangeSubIdentityRequest` → `ModifySubIdentity`, `AddSubIdentity`,
  `DelSubIdentity`, `HandlingChargeFlag` (`2`,`3` = IMSI order สำหรับ multi SIM)
- `ModifySubIdentity`: `OldSubIdentity`, `OldSubIdentityType` (`1` MSISDN/`2` IMSI),
  `NewSubIdentity`
- `OrderItemType` (p59): `ChanngeMSISDN` (sic), `ChangeSIM`, `AddSIM`, `DeleteSIM`,
  `SwapMasterSIM`, `ChangeMSISDNMultiSIM`, `FeeDeduction`, `ChangePO`,
  `DeleteSO`, `AddSO`
- **6.1 QueryMultiSim** (p61–p62): request `PrimaryIdentity`; response
  `SimArray/Sim{Code,Value}` โดย `Code` = `IMSI` หรือ `ERROR_CODE`/
  `ERROR_MESSAGE`; `ERROR_CODE` = `0` ไม่มี error, อื่น ๆ = error
- **6.2 FeeDeduction** (p63–p65): `DeductSerialNo`, `DeductObj.SubAccessCode`,
  `DeductInfo.ChargeCode` (`C_FEE_DEDUCTION_CHARGE_CODE`),
  `DeductInfo.ChargeAmt` (รวม VAT), `DeductInfo.CurrencyID` (`1141`)

### 3.7 API 7 — ChangeSubOwnership (p68–p72)

- body: `ChangeSubOwnershipRequest` → `OldOwnership.subscriberKey`, `NewOwnership`
  (RegisterCustomer/Account/Subscriber/PrimaryOffering/SupplementaryOffering/
  `ChangeConsumptionLimitRequest` (`AddLimit`/`ModifyLimit`/`DelLimit`))
- `OrderItemType` (p70): `ChanngeOwner` (sic), `ChangePO`, `ChangeSubCredit`,
  `ChangeSubInfo`
- `OrderItemId` (p72): ChanngeOwner 100, ChangePO 100, ChangeSubCredit 200,
  ChangeSubInfo 300 → **ซ้ำกันที่ 100** (CLR-04)

### 3.8 API 8 — ChangeSubPaymentMode (p75–p80)

- body: `ChangeSubPaymentModeRequest` → `OpType` (`1` pre→post, `2` post→pre,
  `3` pre→hybrid, `4` post→hybrid, `5` hybrid→pre, `6` hybrid→post),
  `PaymentModeChange{PirmaryOffering/SubDFTAccount/Account/DFTPayRelation/
  EffectiveTime}`, `SupplementaryOffering`, `ControlProperty{Code,Value}`
- `ControlProperty.Code` = `BalanceTransferFlag`, `Value` = `Y` (p78)
- `SubDFTAccount.OldDFTAcct` / `NewDFTAcct` มี `PrePaidAcctKey`, `PostPaidAcctKey`,
  `DFTAcctKey` (p77)
- `OrderItemType` (p77): `SwapPreToPost`, `SwapPreToHyb`, `SwapPostToPre`,
  `SwapPostToHyb`, `SwapHybToPre`, `SwapHybToPost`, `BalanceTransferFlag`,
  `Topup`, `ChangeSubCredit`, `ChangePO`, `DeleteSO`, `AddSO`
- `OrderItemId` (p80): DeleteSO 100…, ChangeSubCredit 200, Swap* = 300,
  ChangePO 300, Topup 400…, AddSO 500…

### 3.9 API 9 — ChangeCreditLimit (p82–p85)

- body: `ChangeAcctCreditLimitRequest` + `ChangeConsumptionLimitRequest`
- `AccountCredit.CreditLimitType`: `C_INITIAL_CREDIT_LIMIT`, `C_INIT_SUB_CREDIT_LIMIT`
- `CommonCreditLimit`: `NewLimitAmount`, `EffectiveTime.Mode/Time`
- `TmpCreditLimit`: `OpType` (`1` add, `2` delete, `3` change), `CreditInstID`
  (บังคับเมื่อ OpType 2/3), `NewTmpLimitAmount` (บังคับเมื่อ 1/3),
  `ExpirationTime`, `NewTmpLimitAmountType` (`1` fixed, `2` permillage ของ initial)
- `AddLimit.OpType`: `1` initial, `2` temporary; `MesureType` (`1` duration sec,
  `2` traffic bytes, `3` others), `MesureID` (p85: `1003` Second, `1006` Times,
  `1101` Item, `1106` Bytes)
- `OrderItemType` (p84): `ChangeAccCredit`, `ChangeAccTempCreditLimit`, `ChangeSubCredit`

### 3.10 API 10 — Recharge (p87–p89)

- `RechargeRequest`: `RechargeChannelID` (`0` IVR, `1` USSD, `2` SMS,
  `3` WebService, `4` GUI, `5` task, `6` automatic, `7` reserved),
  `RechargeSerialNo`, `RechargeObj.SubAccessCode.PrimaryIdentity`,
  `RechargeInfo.CardPayment{CardPinNumber, CardSequence}` หรือ
  `RechargeInfo.CashPayment{PaymentMethod, Amount}`
- `PaymentMethod`: `1001` cash, `2001` credit card, `3001` check, `4001` debit card
- `OrderItemType`: `Topup` (`OrderItemId` 100/110/120…)

### 3.11 API 11 — BalancetoValid (p91–p93)

- `SubAccessCode.PrimaryIdentity`, `ExchangeAmt` (> 0), `ExtendDays` (> 0)
- `OrderItemType`: `BalanceToValid`
- หมายเหตุ: ตาราง p93 ใส่คำอธิบาย `ExtendDays` ผิดเป็น "ExchangeAmt" (CLR-03)

### 3.12 API 12 — TransferBalance (p97–p99)

- `TransferType`: `0` external→CBS, `1` CBS→external, `2` ภายใน CBS
- `TransferorAcct.PrimaryIdentity`, `TransfereeAcct.PrimaryIdentity`,
  `TransferAmount` (> 0), `SrcBalanceType`, `DestBalanceType`,
  `FreeUnitTransferorInfo{FreeUnitType, TransferAmount, DestFreeUnitType}`,
  `TransferHandleFee`, `TransfeeHandleFee`
- `OrderItemType`: `BalanceTransfer`, `FeeDeduction`

### 3.13 API 13 — QueryValidity (p101–p103)

- request: `QueryValidity{PrimaryIdentity}`
- response: `ValidityArray/Validity{Code,Value}` + `ERROR_CODE` (`0` = ok) +
  `ERROR_MESSAGE`
- ตารางรหัส HLR (p103): `H_SUB_3G_RIGHT`, `H_SUB_4G_RIGHT`,
  `H_SUB_VOICE_INCOMMING_RIGHT`, `H_SUB_VOICE_OUTGOING_RIGHT`,
  `H_SUB_SMS_INCOMMING_RIGHT`, `H_SUB_SMS_OUTGOING_RIGHT`,
  `H_SUB_INTERROAM_CALL_RIGHT`, `H_SUB_INTER_CALL_RIGHT`,
  `H_SUB_3PROVINCE_SOUTHERN_RIGHT` (ค่า `1` = restricted, `0` = not restrict)

### 3.14 API 14 — ChangeSubInfo (p105–p108)

- `SubAccessCode.PrimaryIdentity`, `SubBasicInfo{WrittenLang, IVRLang,
  SubProperty[]}`, `UserCustomer{CustKey, IndividualInfo.Birthday,
  CustInfo.CustBasicInfo.DFTWrittenLang/DFTIVRLang}`
- ตารางรหัส HLR ที่ใหญ่ที่สุด (p108) — ครอบ `C_SUB_*` และ `H_SUB_*`:
  `WOM_Bar_Outgoing` = `C_SUB_NOROAM_CALL_RIGHT=2` + `H_SUB_VOICE_OUTGOING_RIGHT=1`,
  `WOM_Bar_IR` = `C_SUB_INTERROAM_CALL_RIGHT=1`, `C_SUB_VOICE_ROAM_RIGHT=0`,
  `C_SUB_SMS_ROMING_RIGHT=3`, `C_SUB_GPRS_ROAM_RIGHT=0`,
  `H_SUB_INTERROAM_CALL_RIGHT=1`, ฯลฯ
- `OrderItemType`: `ChangeSubInfo`

### 3.15 API 15 — Adjustment (p111–p116)

- `AdjustmentRequest`: `AdjustmentSerialNo`, `OpType` (`1` adjust free unit/balance
  → บังคับ `AdjustmentType` + `AdjustmentAmt`; `2` reset → บังคับ
  `FreeUnitInstanceID` หรือ `BalanceID`), `AdjustmentObj.SubAccessCode`,
  `AdjustmentInfo{BalanceType, AdjustmentType, AdjustmentAmt}`,
  `FreeUnitAdjustmentInfo{FreeUnitType, AdjustmentType, AdjustmentAmt}`
- `AdjustmentType`: `1` CR, `2` DR, `3` CR to billing, `4` DR to billing
- `BalanceType` 11 ค่า (p114): `C_ONNET_OFFNET_BONUS_FUND`,
  `C_INTERNATIONAL_ROAM_FUND`, `C_USAGE_BONUS_FUND`, `C_DEMO_USD_FUND`,
  `C_MAIN_ACCOUNT`, `C_ONNET_BONUS_FUND`, `C_OFFNET_BONUS_FUND`,
  `C_INTERNATIONAL_TOLL_BONUS_FUND`, `C_BONUS_FUND`, `C_MAIN_BILLING_ACCOUNT`,
  `C_DEPOSIT_ACCOUNT`
- `FreeUnitType` ~34 ค่า (p115) + ตาราง Free Unit by Service `C_5000`–`C_5015` (p116)
- `OrderItemType`: `Adjustment`, `FeeDeduction`, `ActivatePackage`

### 3.16 API 16 — ChangeSubValidity (p118–p120)

- `OpType`: `1` ต่อจาก validity เดิม, `2` ต่อจากวันที่ปัจจุบัน, `3` เลือกค่าที่มากกว่า
- `ValidityIncrement` = จำนวนวัน

### 3.17 API 17 — ChangeOfferingProperty (p122–p124)

- `OfferingInst{OfferingOwner.SubAccessCode, OfferingKey.OfferingID,
  ProductInst.ProductID}`, `AddProperty[]`/`DelProperty[]`
- `PropCode` = `C_FNINFO`, `PropType` = `2`,
  `SubPropInst{SubPropCode=C_FN_NUMBER, Value=<หมายเลข FN>}`
- `ExpirationTime.Mode` (`I`/`N`/`S`), `ExpirationTime.Time`

### 3.18 API 18 — CreateGroup (p126–p130)

- `CreateGroupRequest`: `RegisterCustomer`, `Account{AcctKey, PayRelationKey}`,
  `Group{SubGroupKey, SubGroupInfo.SubGroupCode}`, `PrimaryOffering`,
  `SupplementaryOffering[]`
- `BundledFlag` (`S` simple, `B` bundled), `OfferingClass` (`I` individual,
  `G` group, `M` group member), `Status` (`1`/`2`/`4`),
  `OfferingOwner.OwnerType` (`C` customer, `A` account, `S` subscriber,
  `G` subscriber group), `ActivationTime.Mode` (`U` first-use, `M` manual,
  `A` automatic)

### 3.19 API 19 — ChangeGroupOffering (p131–p134)

- `SubGroupAccessCode.SubGroupKey`, `PrimaryOffering.{OldPrimaryOffering,
  NewPrimaryOffering}.OfferingID`, `AddOffering[]`, `DelOffering[]`

### 3.20 API 20 — GroupDeactivation (p135–p138)

- `GroupDeactivationRequest.SubGroupAccessCode.SubGroupKey`

### 3.21 API 21 — AddGroupMember (p140–p144)

- `GroupMember.SubAccessCode.PrimaryIdentity`, `EffectiveTime`,
  `RscRelation{RelationObjType (`S` subscriber, `C` customer),
  RelationDestIdentify.SubAccessCode.PrimaryIdentity, OfferingKey, FreeUnitType,
  ShareLimit{OfferingKey, PurchaseSeq, ShareLimit{LimitCycleType `B`/`D`/`M`,
  LimitValue, MeasureUnit}}}`, `GroupMemberOffering[]`, `PaymentRelation`
  (`AddPayRelation`, `PaymentLimit{PaymentLimitKey, PaymentLimitInfo{LimitCycleType,
  Limit, CBonusFlag, CurrencyID, Limit{LimitType, LimitValueType `A`/`P`,
  LimitValue}}}`)
- หน้าเดียวกันอธิบาย `DelGroupMemberRequest` ด้วย (p143–p144)

### 3.22 API 22 — ChangeRscRelation (p145–p148)

- `SubAccessCode.PrimaryIdentity`, `RscRelation{AddRelation[], DelRelation[]}`
  โครงเดียวกับ `RscRelation` ของ API 21

### 3.23 API 23 — DelGroupMember (p150–p152)

- `SubGroupAccessCode.SubGroupKey`, `GroupMember.PrimaryIdentity`,
  `EffectiveTime`, `DelGroupMemberOffering[]`

### 3.24 API 24 — WoService (p153–p154)

- URL: `http://10.100.74.21:8000/cat_wom/services/WoServicesPort` (ไม่มี `?wsdl`)
- เอกสารแสดงเฉพาะ `FIX Service: Request` ที่มี `OrderObjCode` และ
  `PrimaryIdentity` — **ตารางไม่ครบ** (CLR-05)

## 4. ตารางรหัสที่ใช้ซ้ำ

| ตาราง | ใช้ที่ | หน้า |
|---|---|---|
| HLR right codes (`H_SUB_*`, `C_SUB_*`) | API 1, 5, 6, 14 | p14, p108 |
| ConsumptionLimit type (`C_BILL_CYCLE_*`, `W_DYNAMIC_LIMIT`, `W_NON_FIX_LIMIT`) | API 1, 2, 5, 7, 9 | p13, p15, p53 |
| `OrderItemType → OrderItemId` | ทุก API | p15, p39, p53, p72, p80 |
| `MeasureID` (1003/1006/1101/1106) | API 9 | p85 |
| `BalanceType` (11 ค่า) | API 15 | p114 |
| `FreeUnitType` (~34 ค่า) + `C_5000`–`C_5015` | API 15 | p115–p116 |
