# 05.2 — Legacy (As-Is) Application Architecture

## 1. Deployment view (INFERRED — ไม่พบ deployment descriptor)

```mermaid
flowchart TB
    subgraph DMZ["Network (ไม่มี segmentation ใน source)"]
      WEB1["Web/App Server<br/>Servlet 2.3 container<br/>(Tomcat/JBoss?)"]
      WEB2["Web Server + PHP<br/>(Apache mod_php?)"]
    end
    subgraph DB["Database tier"]
      ORA[("Oracle 12.2<br/>CAT_RTC_OM")]
    end
    subgraph NET["Network elements"]
      HLR1[HLR BRK]
      HLR2[HLR NTB]
      UDM[UDM]
    end
    subgraph BSS["BSS"]
      CBS[Huawei CBS]
      OCS[OCS]
      SCG[SCG]
      PCF[PCF/IMS]
    end
    WEB1 --> ORA
    WEB2 --> ORA
    WEB1 -->|Telnet 7776| HLR1
    WEB1 -->|Telnet| HLR2
    WEB1 -->|Telnet| UDM
    WEB1 -->|SOAP| CBS
    WEB1 -->|SOAP| OCS
    WEB1 -->|SOAP| SCG
    WEB2 -->|SOAP| PCF
    CRM[CRM] -->|SOAP callback| WEB1
    WEB1 -->|HTTP| CRM
```

> **UNK-005/007:** ไม่ทราบ web/app server จริง, ไม่ทราบ topologia, ไม่ทราบว่าจะมี load balancer หรือไม่

## 2. Component view

```mermaid
flowchart LR
  subgraph Java["cat_wom (WAR)"]
    AX[Axis Servlet<br/>44 SOAP services]
    CTX[ContextManager<br/>listener]
    AF[AsynchronousFlow]
    ARF[AsynchronousResponseFlow]
    NF[NotifyFlow]
    FU[FlowUtil<br/>18.8k LOC]
    WU[WoUtil 5.1k]
    IE[InsertEvent]
    HSS[HSS9860<br/>Telnet client]
    NU[NotifyUtil]
    CP[ConnectionPool]
  end
  subgraph PHP["cat_rtc_om (docroot)"]
    L[run.php eval loader]
    UI[~120 endpoints]
    BR[getdata / execData<br/>SQL bridge]
    LIB[PHPExcel / TCPDF / pChart / nusoap]
  end
  AX --> IE --> CP
  CTX --> AF --> FU
  CTX --> ARF
  CTX --> NF --> NU
  FU --> WU --> HSS
  FU --> IE
  UI --> BR --> CP2[(PDO)]
  L --> UI
```

## 3. Architectural anti-patterns (ใช้เป็น input ของ modernization)

| # | Anti-pattern | ผลกระทบ |
|---|---|---|
| A1 | **Shared database integration** ระหว่าง Java และ PHP | coupling สูง, เปลี่ยน schema = กระทบทั้งสอง |
| A2 | **God class** (`FlowUtil`, `HSS9860`) | test/แก้ไข/deploy ยาก |
| A3 | **Client-authoritative SQL** (`getdata`/`execData`) | ช่องโหว่ + ผูก UI กับ schema |
| A4 | **Code obfuscation ด้วย eval** | ตรวจสอบไม่ได้ |
| A5 | **Config-in-files + copy switch script** | human error, ผูก environment |
| A6 | **Home-made connection pool + autocommit** | integrity/concurrency เสี่ยง |
| A7 | **DB-as-queue** ไม่มี locking | duplicate processing |
| A8 | **No API contract versioning** (SOAP `allowedMethods=*`) | เปลี่ยน internals = breaking |
| A9 | **Polymorphic association** (`ATTACH_HISTORY`) ไม่มี FK | orphan data |
| A10 | **Catch-all `catch(Exception){printStackTrace()}`** | กลืน error, debug ยาก |

## 4. Integration patterns ที่มีอยู่

| Pattern | ที่ใช้ | หมายเหตุ |
|---|---|---|
| Synchronous request/response | SOAP to CBS, Telnet to HLR | ไม่มี circuit breaker |
| Async via DB queue | `NORMALISED_EVENT` + poll | ไม่มี ack/nack |
| Fire-and-forget notify | `NotifyFlow` | ไม่มี retry policy ชัดเจน |
| File exchange | `*_TO_SCG.tab` | กลไกไม่ทราบ (UNK-015) |

## 5. หนี้ทางเทคนิค (Technical Debt) — สรุประดับ

| ID | Debt | ผลกระทบ | Effort |
|---|---|---|---|
| TD-01 | `FlowUtil` 18,796 LOC | ไม่สามารถทดสอบ/แก้ได้อย่างปลอดภัย | XL |
| TD-02 | PHP obfuscation (191 ไฟล์) | ไม่มี source of truth ที่อ่านได้ | L (แก้แล้วในเชิงวิเคราะห์) |
| TD-03 | ไม่มี automated test ทั้งระบบ | regression risk สูงสุด | XL |
| TD-04 | ไม่มี dependency management (Java/PHP) | อัปเกรด/สแกนไม่ได้ | M |
| TD-05 | Duplicated DTO stubs (~2,200 ไฟล์) | build ช้า, สับสน | M |
| TD-06 | Backup files ใน source tree (1,000+) | สับสน, ความเสี่ยง deploy ผิด | S |
| TD-07 | ไม่มี API contract/REST | ต่อ age ได้ยาก | L |
| TD-08 | Home-made pool + `SEQ` table | concurrency bugs | M |
| TD-09 | 3 worker pools ที่ไม่ coordinate | duplicate/ordering issues | M |
| TD-10 | ไม่มี observability | MTTR สูง | M |
| TD-11 | ไม่มี audit trail (ผู้แก้) | compliance risk | M |
| TD-12 | Config/secret ใน web root | security | S |
