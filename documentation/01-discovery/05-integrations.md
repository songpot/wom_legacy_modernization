# 01.5 — External Integrations

## 1. Integration Inventory (11 ระบบ)

| ID | ระบบ | Protocol | ทิศทาง | หลักฐาน (source) | สถานะ |
|---|---|---|---|---|---|
| INT-01 | **HLR / HSS / UDM (Huawei)** | **Telnet (raw TCP socket, port 7776/ตาม config)** | outbound | `service/hlr/HSS9860.java` (5,315 LOC), `HLRServer.java`, `command.java`, `HLR.properties` | CONFIRMED |
| INT-02 | **Huawei CBS — ArServices** (Adjustment, Recharge, Payment, Balance, WriteOff, Installment, …) | SOAP/HTTP (Axis, document-literal) | both (server + client) | `com/huawei/www/bme/cbsinterface/arservices/*` | CONFIRMED |
| INT-03 | **Huawei CBS — BcServices** (CreateSubscriber, ChangeSubOffering, SubActivation, ChangeCreditLimit, …32 services) | SOAP/HTTP | server endpoint + client stub | `bcservices/*`, `server-config.wsdd` | CONFIRMED |
| INT-04 | **Huawei CBS — UvcServices** (voucher) | SOAP | both | `uvcservices/*` | CONFIRMED |
| INT-05 | **Huawei CBS — WoServices** (work order) | SOAP | both | `woservices/*`, `WoServicsBindingImpl.java` | CONFIRMED |
| INT-06 | **Huawei SDP / iSAg BasicServices** (Subscribe/Unsubscribe/Query/SyncUserData) | SOAP | client | `com/huawei/sdp/ib/basicservices/*`, `WOM.properties::iSAgNotifyURL` | CONFIRMED |
| INT-07 | **SCG** (Service Control Gateway / charging) | SOAP/HTTP + file exchange (`*_TO_SCG.tab`) | outbound | `SCG*.properties`, `scg_switch.sh`, 250+ `.tab` ไฟล์ | CONFIRMED |
| INT-08 | **OCS** (Online Charging System) | SOAP/HTTP | outbound | `OCS*.properties`, `WoUtil` ocs branch | CONFIRMED |
| INT-09 | **CRM / WOM callback** | SOAP (inbound callback) + HTTP notify | inbound + outbound | `CallBackWebServiceServiceSoapBindingImpl`, `CrmNotifyURL`, `WO-RTC*NotifyURL` | CONFIRMED |
| INT-10 | **SMS Gateway** | HTTP GET/POST | outbound | `SendSMS.java`, `SmsURL`, `adjustment_sms.php`, `sendsms_process.php` | CONFIRMED |
| INT-11 | **TOT/CAT reporting & partners** (CSV/tab exchange, PO_Tourist_SIM.csv) | File (SFTP/manual) | outbound | 200+ `OFFER_TO_SCG.*.tab`, `FU_TO_SCG.*.tab`, `WL_TO_SCG.tab`, `SCG_TO_PRIORITY.tab` | INFERRED (ไม่พบ uploader code) |

### เพิ่มเติมจากฝั่ง PHP (CONFIRMED endpoints, ต้องยืนยันเจ้าของระบบ)

| ID | ระบบ | หลักฐาน |
|---|---|---|
| INT-12 | **PCF / PCF-GW** (Policy Control) | `pcf_ws.php`, `pcfgw_by_rtc.php`, `pcfgw2site_by_rtc.php` |
| INT-13 | **IMS / ENS** | `ims_ws.php`, `WoUtil.Call_IMS_ENS_PCF()` |
| INT-14 | **SIM Activation (SimOTA)** | `simota_ws.php`, `check_change_sim_ws.php` |
| INT-15 | **Re-order / MSISDN reservation** | `reorder_ws.php`, `reorder_rtc.php`, `query_msim_ws.php` |
| INT-16 | **LINE Messaging API** | `https://api.line.me` (2 hits ใน decoded PHP) |
| INT-17 | **Huawei/Comverse schema namespaces** | `http://www.comverse.com`, `http://cbs.huawei.com` |

> รวม **17 integration endpoints** แต่จัดกลุ่มเป็น **11 ระบบปลายทาง** (นับตามระบบ ไม่ใช่ endpoint)

## 2. Protocol/semantic observations

1. **Telnet HLR** เป็น protocol ที่อันตรายที่สุด:
   - ส่ง command string ไปยัง HLR ตรง ๆ (`MOD_RSZI`, `MOD_APN_V2`, `H_SUB_MOD_APN_V2`, …)
   - **credential อยู่ใน properties ที่ web root** (SEC-007)
   - ไม่มี transaction/rollback — ถ้า command สำเร็จบางส่วนจะ remaในสถานะครึ่ง ๆ (ดู M-06)
2. **SOAP แบบ document-literal ที่ใช้ `allowedMethods="*"`** → เปิดทุก method ของ class
3. **ไม่มี WS-Security / mTLS ใน source** → การยืนยันตัวตนของ inbound SOAP อาศัย network trust เท่านั้น (SEC-015)
4. **Timeout/retry** กระจายอยู่หลายที่ (`ConnectionTimeOut`, `retry`, hardcoded) ไม่มี policy กลาง

## 3. Integration ที่ยังไม่ทราบสัญญา (UNKNOWN)

| # | คำถาม |
|---|---|
| UNK-008 | CBS (INT-02/03) เวอร์ชัน/UAT endpoint ปัจจุบัน และ SLA |
| UNK-009 | SCG `.tab` file ส่งด้วยกลไกใด (cron? manual? SFTP?) — ไม่พบ code |
| UNK-010 | CRM callback มี authentication อะไร |
| UNK-011 | OCS/PCF waveform contract ล่าสุด |
| UNK-012 | HLR มีหลาย node (BRK/NTB) — active-active หรือ active-standby |
