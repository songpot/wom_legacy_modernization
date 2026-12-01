# Performance Deliverables

| ไฟล์ | เนื้อหา |
|---|---|
| [`performance-strategy.md`](performance-strategy.md) | กลยุทธ์วัด/เกณฑ์/SLO + แผน benchmark |

## หลักการ

1. **ไม่มี baseline = ไม่มีสิทธิ์อ้างว่าเร็วขึ้น** (ห้ามกล่าวอ้าง speedup โดยไม่มีตัวเลข)
2. วัดบน workload ตัวแทน (synthetic ที่มีลักษณะใกล้จริง)
3. วัดทั้ง POC (PG) และ Oracle sandbox แยกกัน — ห้ามสรุปรวม
4. Performance เป็น gate ก่อน cutover (ไม่ใช่ phase ท้าย)
