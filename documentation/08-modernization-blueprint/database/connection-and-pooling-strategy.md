# Database Connection & Pooling Strategy

> Legacy: home-made `ConnectionPool` (list + `Math.random()`, ไม่ synchronized ครบ) — SEC-024
> ระบบใหม่: ใช้ connection pool ที่ mature (HikariCP) + แยก pool ต่อ deployment/role

## 1. หลักการ

| # | หลักการ |
|---|---|
| C-1 | ใช้ **HikariCP** (default ของ Spring Boot) — ไม่เขียน pool เอง |
| C-2 | **แยก pool** ต่อ process: `api` pool และ `worker` pool (ขนาดต่างกัน) |
| C-3 | จำนวน connection ทั้งหมด = ผลรวมทุก replica **ต้อง** ≤ Oracle `processes`/license ที่มี |
| C-4 | Transaction สั้น — ห้ามถือ connection ระหว่างเรียก external (HLR/SOAP) |
| C-5 | Read-only queries (dashboard) ใช้ connection/`@Transactional(readOnly=true)` |
| C-6 | ไม่มี `Statement`/`ResultSet` leak — ปิดด้วย try-with-resources เท่านั้น |
| C-7 | Fail fast: `connectionTimeout` สั้น + health check |

## 2. ค่าเริ่มต้น (ต้องปรับตาม CLR-017/018)

| Setting | API | Worker | เหตุผล |
|---|---|---|---|
| `maximumPoolSize` | 10 | 8 | API ต้อง responsive; worker ทำงานยาวกว่า |
| `minimumIdle` | 2 | 2 | ลด connection storm ตอน scale |
| `connectionTimeout` | 3s | 5s | fail fast |
| `idleTimeout` | 10m | 10m | — |
| `maxLifetime` | 30m | 30m | ต่ำกว่า DB/firewall idle timeout |
| `validationTimeout` | 2s | 2s | — |
| `leakDetectionThreshold` | 20s | 60s | ตรวจจับ connection leak (สำคัญเพราะ legacy มี leak) |
| `autoCommit` | false (Spring จัดการ) | false | หลีกเลี่ยง partial write |
| `transactionIsolation` | READ_COMMITTED | READ_COMMITTED | ระบุที่ use case |

### สูตร capacity

```
max_connections_required = (api_replicas_max × api_pool) + (worker_replicas_max × worker_pool) + ops_reserved
```
> ตัวอย่าง: (10×10) + (10×8) + 5 = 185 → ต้องยืนยันกับ DBA ว่า Oracle รองรับ (CLR-014/017)
> ถ้าเกิน → ลด pool หรือใช้ connection proxy (nous: PgBouncer ไม่ใช้กับ Oracle; Oracle มี DRCP/Connection Manager)

## 3. Deployment-specific

| Deployment | Pool behavior |
|---|---|
| `api` | pool เล็ก, timeout สั้น, read-heavy |
| `worker` | pool กลาง, transaction ยาวกว่า, ต้องมี `SKIP LOCKED` claim |
| migration job (Flyway) | pool = 1, รันแยก (init container/Job) |
| reporting (อนาคต) | read-only replica/connection แยก |

## 4. Health & observability

| Metric | ทำไม |
|---|---|
| `hikaricp_connections_active/idle/pending` | ตรวจ saturation |
| `hikaricp_connections_timeout_total` | ตรวจ pool เล็กเกิน |
| Query latency p95/p99 | SLO |
| Failover events | HA |

Alert: `pending > 0` ต่อเนื่อง 5 นาที, `timeout_total` เพิ่มขึ้น

## 5. POC vs Oracle differences

| ประเด็น | PostgreSQL | Oracle | การจัดการ |
|---|---|---|---|
| Connection cost | สูง (process/thread) | สูง (dedicated server process) | pool เท่านั้น |
| Idle timeout (server) | `idle_session_timeout` | `IDLE_TIME` profile | `maxLifetime` < ค่า server |
| Statement cache | driver-managed | implicit cursor cache | ตรวจ `OPEN_CURSORS` |
| Read-only transaction | `SET TRANSACTION READ ONLY` | `SET TRANSACTION READ ONLY` | ใช้ได้ทั้งคู่ |

## 6. ข้อห้าม

- ❌ เขียน connection pool เอง
- ❌ ใช้ `DriverManager.getConnection()` ใน business code
- ❌ ใช้ DB user เดียวที่มีสิทธิ์ DBA
- ❌ ถือ connection ข้าม external call (Telnet/SOAP)
- ❌ ตั้ง pool ให้รวมทุก replica เกิน capacity ของ DB
