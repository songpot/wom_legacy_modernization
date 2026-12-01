# Performance Strategy

> สถานะ: **แผน** — ยังไม่มีการวัดใด ๆ (ห้ามอ้างผลลัพธ์)

## 1. SLO เบื้องต้น (ข้อเสนอ — รออนุมัติ CLR-017)

| ประเภท | SLO |
|---|---|
| Read API (customer/credit) | p95 < 500 ms, p99 < 1 s |
| Write API (credit update) | p95 < 800 ms |
| Event ingestion | p95 < 300 ms (รับเข้า queue) |
| Worker processing | 95% ภายใน 2 นาที (p95 lag) |
| Availability | 99.5% (ข้อเสนอ) |

## 2. Baseline ที่ต้องเก็บก่อนเริ่ม (Sprint 0)

| # | Baseline | วิธี |
|---|---|---|
| B-1 | Legacy response time ต่อหน้าจอหลัก (credit search, customer, payment list, event dashboard) | APM/proxy timing หรือวัดจาก log (ถ้าไม่มี APM → UNKNOWN) |
| B-2 | Legacy throughput (events/day, orders/day, users concurrent) | จาก ops/log (CLR-018) |
| B-3 | Legacy DB plan ของ query สำคัญ | DBA (`DBMS_XPLAN`) |
| B-4 | ขนาดข้อมูลต่อตาราง | DBA (row count/size) |

> ถ้าได้ baseline ไม่ครบ → ต้องระบุเป็น UNKNOWN และหลีกเลี่ยงการอ้างว่า "ดีกว่าเดิม"

## 3. Test types

| Test | เครื่องมือ | ขอบเขต | เกณฑ์ |
|---|---|---|---|
| Micro (query) | JDBC harness/JMH | 10 hot path | p95 ≤ baseline (หรือ SLO) |
| API load | k6/Gatling | endpoint หลัก | ตาม SLO ที่ target RPS |
| Worker throughput | harness + synthetic events | provisioning/notify | ≥ 3× peak |
| Soak | 24 ชม. | ทั้งระบบ | ไม่มี leak, memory stable |
| Spike | 10× เป็นเวลา 5 นาที | API + worker | ไม่ล้ม, recover < 2 นาที |
| Oracle plan | `EXPLAIN PLAN` | query หลัก | ไม่มี full scan ตารางใหญ่ |

## 4. Workload model (synthetic)

| พารามิเตอร์ | ค่า (placeholder — ต้องแทนด้วย CLR-018) |
|---|---|
| Users concurrent | `<pending>` |
| Read:Write ratio | `<pending>` (แนะนำ 80:20 สำหรับ OM) |
| Events/min peak | `<pending>` |
| Data size | ≥100k customers, ≥1M events |
| Distribution | realistic skew (บาง MSISDN ถี่กว่า) |

## 5. Bottleneck ที่คาดไว้ (ต้องพิสูจน์)

| # | คาดว่าเป็นคอขวด | เหตุผล | มาตรการ |
|---|---|---|---|
| 1 | `NORMALISED_EVENT` (76 cols) aggregate | dashboard query | read model / index (อนุมัติ) |
| 2 | HLR Telnet latency | network + sequential commands | async + timeout + saga |
| 3 | Connection pool | Oracle dedicated process | pool sizing (CLR-017) |
| 4 | Sequence contention | legacy `SEQ` table | Oracle SEQUENCE |
| 5 | Audit write amplification | L1 ทุก mutation | diff-only + partition |
| 6 | SOAP payload size | CBS schemas ใหญ่ | compression/gzip (มี `GzipUtil` เดิม) |

## 6. Performance gates

| Gate | เมื่อ | เกณฑ์ |
|---|---|---|
| PG-1 | ทุก PR | ไม่มี regression > 10% บน micro benchmark |
| PG-2 | ก่อน merge feature | API load test ผ่าน SLO ที่ target |
| PG-3 | ก่อน cutover module | ผ่านบน Oracle sandbox + plan check |
| PG-4 | ก่อน go-live | soak + spike ผ่าน |

## 7. การรายงาน

- รายงานแยก **POC (PG)** และ **Oracle sandbox** เสมอ
- ระบุ hardware/cluster ที่ใช้วัด (ผลการเปรียบเทียบต้องเทียบกันได้)
- ถ้าไม่มี baseline → เขียนว่า "no baseline available" ไม่ใช่ "improved"
