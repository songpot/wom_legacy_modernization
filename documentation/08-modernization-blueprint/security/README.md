# Security Deliverables (Phase 2)

| ไฟล์ | เนื้อหา |
|---|---|
| [`authentication-architecture.md`](authentication-architecture.md) | สถาปัตยกรรม auth แบบ provider-independent + RBAC + M2M |
| [`transaction-logging-architecture.md`](transaction-logging-architecture.md) | 5 ชั้น logging (audit/integration/app/security/trace) |

## สิ่งที่เอกสารชุดนี้แก้ (จาก `04-security`)

| Finding เดิม | วิธีปิดโดยการออกแบบ |
|---|---|
| SEC-001 (arbitrary SQL) | ไม่มี generic SQL bridge; REST + repository |
| SEC-002 (broken access control) | deny-by-default + RBAC ที่ API + 403 matrix test |
| SEC-003 (MD5 password) | ไม่เก็บ password (IdP) |
| SEC-004 (SQL injection) | parameterized only + lint |
| SEC-005/006/007 (secret ในไฟล์) | secret store + reference (ADR-008) |
| SEC-009 (eval obfuscation) | ห้าม obfuscation/eval ใน codebase ใหม่ |
| SEC-010/017 (upload) | MIME allowlist + object storage + signed URL + authz |
| SEC-013 (TLS off) | default truststore + pinning |
| SEC-015 (open SOAP) | mTLS/OAuth2 + operation allowlist |
| SEC-019 (XMLDecoder) | ห้าม; ใช้ typed deserialization |
| SEC-021 (CSRF) | same-origin BFF + SameSite + token |

## Security gates ใน CI

| Gate | เครื่องมือ | เกณฑ์ |
|---|---|---|
| SAST | SonarQube | 0 Blocker/Critical บน new code; coverage ≥ เกณฑ์ |
| Dependency/image | Trivy (fs + image) | 0 CRITICAL, 0 HIGH ที่ยังไม่แก้ (มี VEX/exception process) |
| Secret scan | gitleaks/TruffleHog | 0 |
| DAST | OWASP ZAP (baseline+auth) | 0 High บน staging |
| IaC | kube-linter/Checkov | 0 high |
| SQL lint | custom rules | 0 |

## Phase 3 additions (2026-12-02)

| ไฟล์ | เนื้อหา |
|---|---|
| [`external-api-security-boundary.md`](external-api-security-boundary.md) | direct-to-WOM boundary, 15 gaps, compensating controls |

| [`network-flow-and-security-requirements.md`](network-flow-and-security-requirements.md) | flow inventory (IN/OUT/INT) + requirement NR-01…NR-10 + zone model |

> ยังไม่มีข้อมูล firewall/proxy/allowlist จริง (CLR-034/041/044) — เอกสารนี้เป็น **requirement + template** ไม่ใช่ config ที่ยืนยันแล้ว
