# Data Migration 02 — Import Procedure (reproducible)

> ทำกับ container `legacy_modernization-db-1` (db `wom_poc`) เท่านั้น
> ไม่มีการเชื่อมต่อ Oracle และไม่ใช้ credential production

## 0. สิ่งที่ต้องมี

- Docker container `legacy_modernization-db-1` รันอยู่ (compose service `db`)
- Python 3 (สคริปต์ใช้ `psql` ผ่าน `docker exec`)
- ไฟล์ `legacy/sql/NORMALISED_EVENT.sql` (dump ที่อนุมัติ)

## 1. แปลง dump → TSV (ไม่แตะฐานข้อมูล)

```bash
python tools/wom-data-profiler/import_pg.py \
  --source legacy/sql/NORMALISED_EVENT.sql \
  --out build/wom-import
```

ผลลัพธ์ใน `build/wom-import/`:

| ไฟล์ | เนื้อหา |
|---|---|
| `normalised_event.tsv` | ข้อมูลพร้อม `COPY` (~1.1 GB) |
| `reference_code.tsv` | reference code 254 แถว |
| `sub_credit_limit.tsv` | 41,667 แถว ( quarantine) |
| `rejects-*.jsonl` | แถวที่แปลงไม่ได้ (รอบนี้ว่างทั้งหมด) |
| `import-summary.json` | สถิติการแปลง |

## 2. โหลดเข้า PostgreSQL + seed + reconcile

```bash
python tools/wom-data-profiler/load_poc.py            # ใช้ default ทั้งหมด
# ตัวเลือกที่มี: --container --database --user --password --import-dir
#               --migrations --profile --output --reset --reconcile-only
```

ขั้นตอนภายใน `load_poc.py`:

1. (ถ้า `--reset`) `DROP SCHEMA event, basedata, security, audit, legacy_import CASCADE`
2. apply Flyway migrations `apps/backend/wom-infrastructure/src/main/resources/db/migration/poc`
   (`V1`…`V5`) ผ่าน Flyway CLI ใน container
3. สร้าง staging table ใน `legacy_import` แล้ว `COPY` จากไฟล์ TSV
4. insert เข้าตารางจริง:
   - `NORMALISED_EVENT` → `event.normalised_event`
   - `REFERENCE_CODE` → `basedata.reference_code`
   - `SUB_CREDIT_LIMIT` → `legacy_import.sub_credit_limit_quarantine` (ไม่เข้า module ใด)
5. seed `EVENT_CLASS` 4 แถว (`-2 Queued`, `-1 Processing`, `0 Success`, `1 Error`)
   **หลัง** import เพื่อไม่ให้ปนกับการ reconcile ของข้อมูลต้นทาง
6. เขียน `documentation/10-wom-backend/data-migration/evidence/reconciliation.json`
7. บันทึกขั้นตอนลง `legacy_import.load_log`

## 3. ตรวจซ้ำอย่างเดียว (ไม่โหลดใหม่)

```bash
python tools/wom-data-profiler/load_poc.py --reconcile-only
```

## 4. หลัง import

```bash
docker compose up -d api        # Flyway validate + runtime
curl -s http://127.0.0.1:18082/actuator/health
curl -s "http://127.0.0.1:13000/api/wom/events?size=1"
```

`ddl-auto: validate` จะทำให้แอปไม่ start ถ้า schema ไม่ตรงกับ entity — เป็นการตรวจ
ว่า import + migration ตรงกันจริง

## 5. ข้อห้าม

- ห้ามชี้ `--container`/`--database` ไปที่ฐานข้อมูลที่แชร์กับทีมหรือ production
- ห้ามรัน `--reset` บนฐานข้อมูลที่มีข้อมูลที่ยังไม่ backup
- ห้าม commit `build/wom-import/` หรือไฟล์ dump ใด ๆ
