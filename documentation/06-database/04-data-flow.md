# 06.4 — Data Flow Diagram

## DFD Level 0 (Context)

```mermaid
flowchart TB
    OP([Operator / Call Center])
    CBS([Huawei CBS<br/>AR / BC / UVC / WO])
    CRM([CRM / WOM Callback])
    HLR([HLR / HSS / UDM])
    SCG([SCG / OCS / PCF])
    SMS([SMS Gateway])
    PART([Partner files<br/>OFFER_TO_SCG etc.])

    OP -->|HTTP| PHP[cat_rtc_om<br/>PHP UI]
    PHP --> DB[(Oracle<br/>CAT_RTC_OM)]
    DB --> JAVA[cat_wom<br/>Java Axis + Workers]
    JAVA --> HLR
    JAVA --> SCG
    JAVA --> SMS
    CBS -->|SOAP| JAVA
    JAVA -->|SOAP notify| CRM
    CRM -->|SOAP callback| JAVA
    JAVA -.->|"file exchange (UNKNOWN)"| PART
    PHP -->|SOAP clients| SCG
```

## DFD Level 1 — Credit / Customer data

```mermaid
flowchart LR
    U[Operator] -->|ฟอร์ม| P1[credit.php]
    P1 -->|"SQL (client-built)"| P2[execData.php]
    P2 --> C[(CUSTOMER)]
    P2 --> CH[(CREDIT_HISTORY)]
    P2 --> CS[(CREDIT_SEARCH)]
    P1 -->|ค้นหา| P3[getdata.php]
    P3 --> C
    C --> SCL[(SUB_CREDIT_LIMIT)]
    P4[process_credit.php] -->|SOAP| CBS[Huawei CBS AR]
    CBS -->|ผลลัพธ์| P4
```

## DFD Level 1 — Event pipeline

```mermaid
flowchart LR
    IN[SOAP inbound<br/>BcServices / WoServices / CallBack] --> IE[InsertEvent]
    IE --> NE[(NORMALISED_EVENT)]
    NE --> W[AsynchronousFlow workers]
    W --> FU[FlowUtil.process]
    FU -->|provisioning| HLR[HLR/HSS/UDM]
    FU -->|charging/AR| CBS[CBS/OCS/SCG]
    FU -->|อัปเดตสถานะ| NE
    FU --> NOT[NotifyFlow]
    NOT --> CRM[CRM/iSAg/SMS]
    NE --> DASH[PHP Dashboard<br/>normalised_event_v]
```

## Data classification (สำหรับ data governance)

| ข้อมูล | ตาราง/ไฟล์ | ชั้นความลับ |
|---|---|---|
| MSISDN / IMSI | `NORMALISED_EVENT.A/B_PARTY_*`, `HLR_VALIDITY.MSISDN` | **PII (สูง)** |
| ชื่อ/ที่อยู่ลูกค้า | `CUSTOMER.CUSTOMER_NAME/ACCOUNT_NAME` | **PII** |
| วงเงิน/ยอดบิล/การชำระ | `CUSTOMER`, `CREDIT_*`, `PAYMENT` | **การเงิน (สูง)** |
| รหัสผ่าน operator | `ATLANTA_OPERATOR.PASS_WORD` | **credential** |
| ไฟล์แนบ | `attached/*` | **ปนกัน (UNKNOWN)** |
| ไฟล์ส่ง SCG | `OFFER_TO_SCG*.tab` | **ข้อมูลผลิตภัณฑ์/ลูกค้า** |
| Log | `WEB-INF/logs/*`, `axis_log.txt` | อาจมี PII ใน payload |

> 📌 ระบบใหม่ต้องมี **data masking + retention policy** ต่อชั้นข้อมูลนี้ (ไม่ระบุใน legacy — ไม่พบการ mask ใด ๆ ใน source)
