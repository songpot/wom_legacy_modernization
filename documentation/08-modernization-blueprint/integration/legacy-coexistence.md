# Legacy Coexistence — Integration View

> เสริม ADR-009 และ `database/table-to-module-ownership-matrix.md` ในมุม **endpoint/routing**

## 1. หลักการ

| # | หลักการ |
|---|---|
| I-1 | endpoint หนึ่งมีเจ้าของเดียว (legacy หรือ new) ณ เวลาใด ๆ |
| I-2 | ระหว่างเปลี่ยนผ่าน ใช้ **routing layer** (Ingress path/host หรือ API gateway) เพื่อชี้ทราฟฟิก |
| I-3 | ห้ามให้ทั้งสองระบบประมวลผล business operation เดียวกันพร้อมกัน |
| I-4 | inbound SOAP จาก CBS ต้องถูก route ไปเจ้าของเดียว (ไม่ fan-out) |
| I-5 | ระบบใหม่ห้ามส่งข้อมูลเข้า legacy ผ่าน DB — ต้องผ่าน API/SOAP ของ legacy |

## 2. Endpoint Ownership Matrix

| Endpoint / Operation | Protocol | Legacy owner | New owner | Cutover |
|---|---|---|---|---|
| `POST /services/BcServicesCreateSubscriberPort` | SOAP | Java (`cat_wom`) | `integration` (inbound) | phase 3+ |
| `POST /services/CallBackWebServicePort` | SOAP | Java | `integration` | phase 3+ |
| `POST /services/WoServicesPort` | SOAP | Java | `order` | phase 3+ |
| HLR provisioning | Telnet | Java (`HSS9860`) | `integration` | phase 4 |
| Notify CRM/iSAg/SMS | HTTP | Java (`NotifyFlow`) | `integration` | phase 3 |
| Credit update (operator) | HTTP form | PHP (`execData`) | `credit` REST | phase 1–2 |
| Customer search | HTTP | PHP (`getdata`) | `customer` REST | phase 1–2 |
| Payment record | HTTP | PHP | `payment` REST | phase 2–3 |
| Attachment upload | HTTP | PHP | `attachment` REST | phase 2 |
| Event dashboard | HTTP | PHP | `event` REST (read model) | phase 2 |

## 3. Routing Patterns

### 3.1 Strangler ที่ Ingress (แนะนำ)

```nginx
# ตัวอย่างเชิงแนวคิด — ยังไม่ deploy
location /api/v1/credit/ { proxy_pass http://wom-api; }
location /legacy/       { proxy_pass http://legacy-php; }   # UI เดิมช่วงเปลี่ยนผ่าน
```

### 3.2 Feature flag (ระดับ operation)

| Flag | ค่า | ผล |
|---|---|---|
| `credit.write.v2` | on/off | ถ้า on → ระบบใหม่; off → legacy |
| `event.ingest.v2` | on/off | ชี้ SOAP inbound |
| `notify.v2` | on/off | ใช้ adapter ใหม่ |

> flag ต้องมี audit + ค่าเริ่มต้น = legacy (safe default)

## 4. Inbound Integration Security (แทน `allowedMethods=*`)

| ด้าน | ข้อกำหนด |
|---|---|
| Transport | mTLS (client cert) หรือ allowlist IP + TLS |
| Message | WS-Security / signature (ถ้าปลายทางรองรับ) |
| Authorization | ผูก partner → operation ที่อนุญาต |
| Rate limit | ต่อ partner |
| Idempotency | ใช้ `EXTERNAL_FILE_RECORD_NR` / business key |
| Replay protection | timestamp + nonce |
| Audit | ทุก inbound → L2 + L4 |

## 5. Reconciliation & Monitoring (ช่วง coexistence)

| รายการ | ความถี่ | เกณฑ์ |
|---|---|---|
| row count diff ต่อตาราง `TRANSITION` | รายวัน | 0 |
| event ค้างสถานะ > N นาที | ทุก 15 นาที | alert |
| duplicate detection (idempotency key) | real-time | 0 duplicate |
| legacy vs new read comparison (shadow) | ระหว่าง canary | 100% ตรง |
| orphan attachment | รายวัน | 0 ใหม่ |

## 6. Rollback

| ระดับ | วิธี |
|---|---|
| Operation | ปิด feature flag → กลับไป legacy |
| Data | ระงับ write ของ new + reconciliation + compensating action (ไม่ลบข้อมูล) |
| Deployment | rollback image (Harbor immutable tag) |

## 7. ข้อห้าม

- ❌ dual write ทั้งสองระบบ
- ❌ ให้ legacy และ new poll ตารางคิวเดียวกัน
- ❌ แชร์ DB credential เดียวกันระหว่าง legacy และ new
- ❌ route inbound SOAP ไปทั้งสองที่ (fan-out)
