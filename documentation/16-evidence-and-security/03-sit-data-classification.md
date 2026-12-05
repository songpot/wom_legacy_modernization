# 03 — SIT workbook data classification

Source artifact: `legacy/document/TESTCASE_MML_CREATESUB_20260611_TB_WOM.xlsx`. This file is preserved in place. This review uses existing header/structure analysis only; no raw cell values are reproduced here or used as POC fixture data.

## Column classification

| Workbook column/header | Classification | Safe use in this repository | Automated-test handling |
|---|---|---|---|
| IMSI / FREQ | Restricted subscriber/network identifier | Do not copy, log, display or place in new fixtures | Replace with synthetic labels such as `SYNTH-IMSI-001`; never source from workbook |
| Payment Type | Internal business attribute; can reveal product/account context | Use only if the owner approves business meaning | Use synthetic enum values from approved contract, otherwise unknown |
| API WOM | Internal integration metadata | May reference operation name if already public in the training catalog | Use operation identifiers only; no row payload |
| PROFILE | Internal configuration/business classification | Keep out of public examples until owner approves | Use synthetic profile key |
| Order ID | Restricted business transaction identifier | Do not reproduce in docs, code, test names or logs | Generate a fresh `SYNTH-ORDER-*` identifier |
| Request | Restricted composite payload; may include MSISDN/IMSI/account IDs/passwords | Do not copy or attach to CI, issue, trace or screenshot | Build new synthetic requests from an approved current schema only; schema is not yet approved |
| Response | Restricted composite payload; may contain identifiers and account outcome | Do not copy or publish | Synthetic response fixture only after contract owner approval; current mock fixtures remain explicitly synthetic |
| MML | Restricted provisioning command and subscriber data | Do not reproduce or execute | Do not use as a test command; model abstract expected behavior only |
| TESTCASE SUMMARY | Internal test outcome metadata | Summarize only with owner-approved, aggregate evidence | Use newly generated test labels, not raw rows |

## Usage decision and controls

- **Approved scope:** not confirmed. Current handling is limited to static structure review already represented in `documentation/11-api-documentation-analysis/`; no SIT row is imported into automated tests.
- The workbook is not a production data source and is not a source of modern test values.
- Preserve the original artifact until its owner and Security Owner decide retention/removal; this sprint makes no deletion or rewrite.
- Playwright now disables trace and screenshot capture (`apps/web/playwright.config.ts`) because existing Event E2E may run against imported SIT snapshots. Do not re-enable artifacts until the test environment is synthetic or an approved redaction process exists.
- New automated examples use synthetic IDs/data. Any synthetic fixture remains `PROPOSED` until the Business Owner approves expected behavior; that approval is not inferred from the workbook.
- Review repository access/retention for the existing workbook with the Security Owner. This report does not certify that its current Git storage is authorized.

