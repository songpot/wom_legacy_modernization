# WOM Legacy Modernization

โครงการนี้รวบรวมการวิเคราะห์ระบบ WOM/RTC-OM เดิม และ POC สำหรับปรับปรุงระบบ โดยแยกส่วน legacy ออกจาก POC ชัดเจน

> **สถานะ:** มี POC ที่รันได้บน PostgreSQL ด้วย Spring Boot, Next.js และ Docker Compose; ส่วน order processing ใช้ worker กับ Mock SOAP ภายในเครื่องเท่านั้น ยังไม่ใช่การเชื่อมต่อระบบจริงหรือพร้อมใช้งาน production

## ภาพรวม

- `legacy/` — source ระบบเดิมที่ใช้ประกอบการวิเคราะห์
- `documentation/` — ผล reverse engineering, blueprint, ข้อจำกัด และสถานะ implementation
- `apps/backend/` — Spring Boot modular monolith: API, worker, Mock SOAP และ Maven modules
- `apps/web/` — Next.js UI และ Backend for Frontend (BFF)
- `apps/db/` — PostgreSQL image และ schema/migration สำหรับ POC
- `docker-compose.yml` — stack สำหรับรันระบบ POC ทั้งชุด

ดู [สารบัญเอกสาร](documentation/README.md), [สถานะ backend](documentation/10-wom-backend/README.md) และ [Reliable Order Processing](documentation/14-reliable-order-processing/README.md) เพิ่มเติม

## ข้อกำหนด

- Docker Desktop หรือ Docker Engine ที่รองรับ Docker Compose
- สำหรับพัฒนาและทดสอบโดยตรงบนเครื่อง: JDK 25, Maven, Node.js/npm

## เริ่มระบบด้วย Docker Compose

สร้างไฟล์ `.env` จากตัวอย่าง แล้วกำหนดค่าลับเฉพาะเครื่อง:

```powershell
Copy-Item .env.example .env
```

ตั้งค่า `WOM_DB_PASSWORD` และ `WOM_DEV_API_KEY` ใน `.env` ก่อนเริ่ม (ห้ามนำค่าเหล่านี้ไปใช้ซ้ำใน production) จากนั้นรัน:

```powershell
docker compose up -d --build
docker compose ps
```

เมื่อบริการพร้อมใช้งาน:

- Web UI: <http://127.0.0.1:13000>
- API health: <http://127.0.0.1:18082/actuator/health>
- Worker health: <http://127.0.0.1:18083/actuator/health>
- PostgreSQL: `127.0.0.1:25432` (สำหรับ debug ในเครื่อง)
- Mock SOAP เปิดให้บริการเฉพาะภายใน Compose network

ดู log ด้วย `docker compose logs -f` และหยุดบริการด้วย `docker compose down` การใช้ `docker compose down -v` จะลบ volume ฐานข้อมูล POC รวมถึงข้อมูลที่ import ไว้

## Build และตรวจสอบ

รัน backend tests จาก `apps/backend` ด้วย JDK 25 และ Maven:

```powershell
cd apps/backend
mvn -B clean verify
```

ตรวจ Web ด้วย:

```powershell
cd apps/web
npm ci
npm run typecheck
npm run build
```

สำหรับ synthetic order E2E ต้องเปิด Compose stack ก่อน แล้วรันใน `apps/web`:

```powershell
npx playwright install chromium
npm run test:e2e -- e2e/order-processing.spec.ts
```

ผลตรวจล่าสุดที่บันทึกไว้: Maven **116 tests ผ่าน**, Web typecheck และ production build ผ่าน, Compose image builds ผ่าน และ synthetic Chromium order E2E ผ่าน **1/1** ใน isolated test stack/volume การตรวจครั้งนั้นไม่ได้รัน UI E2E ชุดเก่าที่พึ่งพาข้อมูล SIT 32 cases หรือ CI workflow จริง ดูขอบเขตและหลักฐานที่ [เอกสาร sprint](documentation/14-reliable-order-processing/README.md)

## ขอบเขตและข้อควรทราบ

- Compose ใช้ PostgreSQL POC และ Mock SOAP; worker ถูกตั้งให้เรียก mock ภายในเท่านั้น
- ห้ามตั้งค่าให้ POC เชื่อมต่อ Oracle, SOAP endpoint จริง หรือ credential จริง; business contract และ response shape ยังต้องได้รับการยืนยัน
- กลไก `WOM_DEV_API_KEY` มีไว้สำหรับ local POC ไม่ใช่การยืนยันตัวตนสำหรับ production
- การตรวจที่ผ่านเป็นหลักฐานระดับ local/mock เท่านั้น ไม่ได้ยืนยัน SIT, Oracle compatibility, production approval หรือการ deploy
- อย่าแก้ไขหรือ deploy legacy source โดยถือว่าเอกสาร POC เป็นการอนุมัติ ดูข้อจำกัดและคำถามค้างใน [เอกสาร backend](documentation/10-wom-backend/08-implementation-status.md)
