# 11.4 — Integration Flows (ตามที่เอกสารระบุ)

ทุก flow มาจาก sequence diagram + "Step list" ในเอกสาร PDF (p5–p153)
ผู้ร่วมระบบที่ปรากฏซ้ำ: **OM → WOM → {OCS, Provisioning System, HLR, SCG} → OM**

> ไม่มี timeout, SLA, หรือ retry policy ที่เป็นตาราง — สิ่งเดียวที่ระบุคือ
> annotation ใน diagram p6 ("If result = Fail System will retry 3 times")
> จึงถูกบันทึกเป็น CLR-08 ไม่ใช่ข้อกำหนดที่ยืนยันแล้ว

## 0. High-level (p5)

| ขั้น | เนื้อหา |
|---|---|
| 1 | OM รับ requirement จากผู้ใช้ แล้วส่ง order ไป OCS ผ่าน 3 channel (ตรง / API Converter / WOM) |
| 2 | API Converter และ WOM ส่ง group API request ไป OCS |
| 3 | WOM ส่ง request ไป Provisioning System เพื่อ activate/deactivate network profile |
| 4 | Provisioning System ส่งต่อไป HLR และ SCG |
| 5 | API Converter/WOM ส่งผลกลับ OM |

## 1. Create Subscriber (p6–p9)

โครงร่วมของทุก variant: `OM → WOM (queue + convert) → ตรวจ 3G/4G profile ในตาราง
SCG Product Mapping → Provisioning/HLR → OCS (CreateSubscriber) → OCS
(SubActivation) → SCG (subscriber product) → ตอบ OM`

| Variant | หน้า | TPLID ที่ระบุ | ความต่าง |
|---|---|---|---|
| New Sub Blank SIM Prepaid | p6 | 3G = 35, 4G = 45 | ไม่มี credit limit |
| New Sub Blank SIM Postpaid | p7 | 3G = 39, 4G = 49 | คำนวณ account credit limit ก่อนส่ง OCS |
| New Sub Blank SIM Hybrid | p8 | 3G = 35, 4G = 45 | คำนวณ credit limit |
| Pre-Provisioning SIM | p9 | Profile TPLID = 30 | สร้างด้วย idle + primary offer, ไม่มี SubActivation |

Diagram p6 ระบุ optional หลังสร้างสำเร็จ: `Add PO`, `Recharge`, `Add SO`,
`Set Language`, `Set BirthDay`, `Set Southern Region`

## 2. Activate Pre-Provisioning SIM (p15–p18)

| Variant | หน้า | ขั้น |
|---|---|---|
| New CA | p16 | WOM → Provisioning/HLR (35/45) → OCS `SubActivation` → OM |
| Existing CA | p17 | เพิ่มขั้น `ChangeSubOwnership` ก่อน `SubActivation` และตามด้วย SCG |
| Tourist SIM | p18 | HLR profile 4G Tourist = **44**; เริ่มจาก USSD และ order `FirstAct_Tourist_SIM` |

## 3. Change Subscriber Status (p25–p29)

ทุก variant ใช้ `ChangeSubStatus` เป็นหลัก; บาง variant เพิ่ม HLR

| Variant | หน้า | HLR/provisioning |
|---|---|---|
| Suspend by customer | p25 | HLR barring incoming |
| Suspend by CAT | p25 | ไม่มี |
| Suspend by debt | p26 | ไม่มี |
| Suspend by fraud | p26 | HLR barring incoming |
| Reconnect by customer | p27 | HLR resume |
| Reconnect by CAT | p27 | ไม่มี |
| Reconnect by debt | p28 | ไม่มี |
| Reconnect by fraud | p28 | HLR resume |
| Update MSISDN status | p29 | ไม่มี |

## 4. UnSubscribe / Terminate (p33–p36)

| Variant | หน้า | ลำดับ |
|---|---|---|
| Terminate | p33 | query FU → SCG unsubscribe → HLR unsub → OCS `SubDeactivation` → OM |
| Terminate + transfer balance | p34 | `TransferBalance` **ก่อน** query FU/SCG/HLR |
| Terminate with Multi SIM | p35 | query FU → SCG → HLR query service → HLR delete multi SIM → HLR unsub → OCS |
| Un Pre-Provisioning | p36 | OCS `SubDeactivation` **ก่อน** query FU → SCG → HLR |

> ลำดับ HLR/OCS ไม่เหมือนกันระหว่าง variant — เป็นข้อที่ต้องยืนยันก่อน implement (CLR-07)

## 5. Change Package (p40–p48)

ทุก variant: `ChangeSubOffering` → query FU + mapping bandwidth profile (SCG Product)
→ provisioning → SCG subscriber/unsubscriber product → OM

| Variant | หน้า |
|---|---|
| Change Prepaid / Postpaid / Hybrid Primary Offer | p40 / p41 / p42 |
| Add Prepaid / Postpaid / Hybrid Supplementary Offer | p43 / p44 / p45 |
| Delete Prepaid / Postpaid / Hybrid Supplementary Offer | p46 / p47 / p48 |

## 6. Change Subscriber Identity (p54–p56)

| Variant | หน้า | ลำดับ |
|---|---|---|
| Change MSISDN | p54 | HLR change MSISDN → OCS `ChangeSubIdentity` → query FU → SCG query/subscriber product |
| Change SIM | p55 | HLR change IMSI → OCS |
| Add Multi SIM | p55 | HLR add multi SIM → OCS (`AddSubIdentity`) |
| Manage Multi SIM | p56 | HLR delete/change → OCS (delete secondary / swap primary) |

## 7. Change Owner (p66–p67)

Prepaid / Postpaid / Hybrid: `ตรวจ 3G/4G profile` → provisioning → OCS
`ChangeSubOwnership` → OM (ต่างกันแค่ไม่มี/มีขั้น HLR)

## 8. SWAP Payment Mode (p73–p74)

| Variant | หน้า | ลำดับ |
|---|---|---|
| Prepaid → Postpaid | p73 | HLR change type MSISDN → `ChangeSubPaymentMode` → `ChangeConsumptionLimit` → query FU → SCG query/subscriber product |
| Postpaid → Prepaid | p74 | เหมือนกันแต่ไม่มี `ChangeConsumptionLimit` |

## 9. Change Credit Limit (p81)

`OM → WOM (queue) → คำนวณ account credit limit → OCS (ChangeConsumptionLimit +
ChangeAcctCreditLimit) → OM`

## 10. Recharge (p86)

`OM → WOM (queue) → OCS Recharge → OM` — flow ที่สั้นที่สุด ไม่แตะ provisioning

## 11. Balance to Valid (p90) / Balance Transfer (p94–p96)

- Balance to Valid: `OM → WOM → OCS BalancetoValid → OM`
- Balance Transfer: 4 คู่ (pre→pre, post→pre, post→post, pre→post) ใช้ flow เดียวกัน:
  `OM → WOM → OCS TransferBalance → OM`

## 12. Varity Service / Southern Region (p100)

| Variant | ขั้น |
|---|---|
| On/Off variety service | query สถานะจาก HLR → ตอบ OM → action ผ่าน provisioning/HLR |
| Register Southern Region | WOM → Provisioning/HLR activate 3-province service → OM |

## 13. Change Subscriber Information (p104)

`Edit CA` และ `Edit Language`: `OM → WOM → OCS ChangeSubInfo → OM`

## 14. Adjustment (p109–p110)

| Variant | หน้า | ขั้นเพิ่ม |
|---|---|---|
| SWAP usage Voice→Data | p109 | OCS Adjustment → query FU/mapping bandwidth → SCG query/subscriber product |
| SWAP usage Data→Voice | p110 | เหมือนกัน + queue/convert |
| Adjust balance | p110 | OCS Adjustment เท่านั้น |

## 15. Extend Expire Date (p117)

`OM → WOM → OCS ChangeSubValidity → OM`

## 16. FN (p121)

`Add/Remove MSISDN to FN Group`: `OM → WOM → OCS ChangeOfferingProperty → OM`

## 17. CUG / Pool (p125–p148)

| Flow | หน้า | API ที่ใช้ |
|---|---|---|
| Create CUG / Create Pool | p125 | `CreateGroup` + `ChangeGroupOffering` |
| Change group offering | p131 | `ChangeGroupOffering` |
| Group deactivation (delete CUG/pool) | p134–p135 | `GroupDeactivation` |
| Add MSISDN to CUG | p139 | `AddGroupMember` |
| Add MSISDN to Pool | p139 | `AddGroupMember` + `ChangeRscRelation` |
| Remove MSISDN from CUG / Pool | p149 | `DelGroupMember` |

## 18. สรุป dependency ภายนอกที่ flow ต้องใช้

| ระบบ | ใช้ทำอะไร | มีใน POC หรือไม่ |
|---|---|---|
| OCS / Huawei CBS | ทุก API 1–24 (ยกเว้น 6.1/13 ที่เป็น HLR query) | ❌ |
| Provisioning System | activate/deactivate network profile | ❌ |
| HLR | profile/right/MSISDN/IMSI/multi SIM/unsub | ❌ |
| SCG | subscriber product (bandwidth profile mapping) | ❌ |
| OM (ต้นทาง) | ผู้เรียก WOM | ❌ (POC มีแต่ UI ของตัวเอง) |
| ตาราง `SCG Product Mapping` | map offer → 3G/4G profile & bandwidth | ❌ (ไม่มีใน schema POC) |

> ทั้ง 6 dependency นี้อยู่นอก scope ที่อนุมัติของ POC (ห้ามเชื่อมระบบจริง)
> จึงไม่มีการเรียกออกนอกระบบใด ๆ ในการ implement รอบนี้
