# AURORA LEDGER — DATABASE TEST SUITE
## Automated Right to Be Forgotten Compliance Engine

This directory contains automated, repeatable verification test harnesses designed to validate the Oracle database schema, domain constraints, PL/SQL packages, legal hold gates, soft-purge anonymization, and audit log immutability triggers.

### Test Suites

1. [**Compliance Engine Test Harness**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/verification/01_test_compliance_engine.sql) (`01_test_compliance_engine.sql`)
   - **Phase 1: Environment & Seed Prerequisites** (validates admin and test subject personas).
   - **Phase 2: Domain & Check Constraints** (verifies rejection of invalid user roles, negative retention days, and malformed hold scopes).
   - **Phase 3: Retention & Hold Gates** (tests `IS_RETENTION_EXPIRED` and `IS_ITEM_ON_HOLD`).
   - **Phase 4: Workflow Lifecycle** (`SUBMIT_REQUEST` -> `EVALUATE_ITEMS` -> `EXECUTE_PROCESSING(DRY_RUN)` -> `EXECUTE_PROCESSING(LIVE)`).
     - Validates that dry run makes 0 modifications.
     - Validates that live execution replaces personal data with `[PURGED_RTBF_VERIFIED]` while preserving relational foreign keys and leaving retained records intact.
   - **Phase 5: Immutability & Audit Triggers** (verifies that `UPDATE` or `DELETE` on `AUDIT_LOGS` is rejected with `ORA-20050`, and policy changes generate automatic audit entries).

### Execution

To run this test suite in SQL*Plus, SQL Developer, or SQLcl:

```sql
CONNECT AURORA_APP/<password>@localhost:1521/FREEPDB1
@database/verification/01_test_compliance_engine.sql
```
