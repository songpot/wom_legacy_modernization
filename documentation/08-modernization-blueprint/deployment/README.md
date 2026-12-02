# Deployment Deliverables

| ไฟล์ | เนื้อหา |
|---|---|
| [`environment-architecture.md`](environment-architecture.md) | สภาพแวดล้อม (local/POC/CI/UAT/staging/prod) + isolation |
| [`kubernetes-and-scaling.md`](kubernetes-and-scaling.md) | K8s topology, HA, HPA, probes, network policy, secrets |

## หลักการ

1. **POC/dev ต้องไม่แตะ Oracle legacy** (ADR-004)
2. **API และ Worker แยก deployment** (ADR-002) — scale อิสระ
3. **ไม่มี plaintext credential** ใน manifest/image (ADR-008)
4. **Immutable image** (digest) + Harbor scan gate
5. **Zero-downtime** deploy (rolling + readiness + graceful shutdown)

> ❌ เอกสารชุดนี้เป็น **ดีไซน์** — ไม่มีการ deploy ในงานนี้

## Phase 3 additions (2026-12-02)

| ไฟล์ | เนื้อหา |
|---|---|
| [`24x7-high-availability-and-disaster-recovery.md`](24x7-high-availability-and-disaster-recovery.md) | HA/DR, rolling-blue-green-canary, rollback, ops model |
