# technical-spikes/ — Technical Spike Plans

> แผนพิสูจน์เทคโนโลยี **ก่อน** เขียน application จริง
> ❗ ทุกไฟล์ในโฟลเดอร์นี้มีสถานะ **`NOT_EXECUTED`** — เป็นแผน ไม่ใช่ผลการทดสอบ
> ❗ **ห้ามใส่ผลลัพธ์ที่แต่งขึ้น** — ทุกช่องผลต้องเป็น `PENDING` จนกว่าจะรันจริงและแนบ log

| Spike | เรื่อง | Blocking สำหรับ |
|---|---|---|
| [`spike-boot-java-compat.md`](spike-boot-java-compat.md) | Spring Boot / Java LTS / SOAP stack (CXF, Axis2, sidecar) | finalize version (ADR-003), port SOAP |
| [`spike-poc-database.md`](spike-poc-database.md) | PostgreSQL candidate: data type, SQL, transaction, sequence, Flyway, Testcontainers | finalize POC engine (ADR-004) |
| [`spike-poc-isolation.md`](spike-poc-isolation.md) | พิสูจน์ POC ไม่แตะ Oracle legacy + synthetic data only | Sprint 0 (Gate B-5) |
| [`spike-api-contract-test-harness.md`](spike-api-contract-test-harness.md) | harness เทียบ byte/structure/header/status + negative test | compat layer |
| [`spike-worker-outbox.md`](spike-worker-outbox.md) | lease/claim/crash/idempotency/backpressure/reconciliation | worker implementation (ADR-017) |
| [`spike-cicd-security.md`](spike-cicd-security.md) | pipeline + SAST/scan/SBOM/sign + branch protection | Sprint 0 (Gate F) |

## กติกา

1. ทุก spike ต้องมี **acceptance criteria ที่วัดได้** และ **negative test** ที่พิสูจน์ว่า gate fail ได้จริง
2. ผลต้องเก็บเป็น artifact (log/report) พร้อม link — ห้ามสรุปด้วยคำบรรยาย
3. ห้ามใช้ production Oracle / production data / deploy จริง
4. ผลสรุปต้องอัปเดต ADR ที่เกี่ยวข้อง (ไม่แก้ ADR ที่ APPROVED แบบเปลี่ยนความหมาย — ให้ revise หรือ ADR ใหม่)
