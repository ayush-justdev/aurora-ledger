# AURORA LEDGER — STORED PROCEDURES & PACKAGES
## Automated Right to Be Forgotten Compliance Engine

This directory contains the authoritative PL/SQL logic implementing business rules, multi-gate compliance evaluation, and atomic audit logging.

### Modules

1. [**`01_compliance_packages.sql`**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/packages/01_compliance_packages.sql)
   - **`PKG_AUDIT`**: Centralized, parameterized compliance event logger writing to `AUDIT_LOGS`.
   - **`PKG_RULE_MANAGER`**: Policy governance package for configuring retention durations (`SET_RETENTION_RULE`), enacting legal holds (`CREATE_LEGAL_HOLD`), and releasing holds (`RELEASE_LEGAL_HOLD`).
   - **`PKG_COMPLIANCE_ENGINE`**: Core decision engine providing:
     - `IS_ITEM_ON_HOLD`: Hierarchical check (user, category, item).
     - `IS_RETENTION_EXPIRED`: Time-based eligibility check against anchor dates.
     - `SUBMIT_REQUEST`: Request submission and active item snapshotting.
     - `EVALUATE_ITEMS`: Decision classification (`APPROVED` vs `RETAINED`).
     - `EXECUTE_PROCESSING`: Dual-mode processor supporting dry-run simulation (`P_DRY_RUN => 'TRUE'`) and live soft-purge anonymization (`P_DRY_RUN => 'FALSE'`).
