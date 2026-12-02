# AURORA LEDGER — DATABASE DOCUMENTATION
## Automated Right to Be Forgotten Compliance Engine

This directory contains complete architectural, schema, relational, and quality assurance documentation for the Oracle database layer (`AURORA_APP` schema).

### Documentation Index

1. [**Task 2 Deployment & Verification Report**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/database/task-2-deployment-report.md) (`task-2-deployment-report.md`)
   - Complete live deployment audit for Oracle AI Database 26ai Free (`FREEPDB1`).
   - Object compilation validation, synthetic seed verification, and CP_PROJECT baseline isolation proof.
   - Comprehensive results of all 18 automated compliance test cases (100% pass rate).
   - Analysis of runtime defects discovered and remediated on live Oracle 26ai.

2. [**Task 1.5 Quality Review Report**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/database/task-1.5-quality-review.md) (`task-1.5-quality-review.md`)
   - Detailed inspection report of all SQL/PLSQL implementation files.
   - Analysis of defects identified and corrected prior to deployment.
   - Static validation audit results and safety boundary confirmations.

2. [**Data Dictionary**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/database/data-dictionary.md) (`data-dictionary.md`)
   - Detailed attribute-level specification for all 8 core tables:
     - `APP_USERS`
     - `DATA_CATEGORIES`
     - `USER_DATA`
     - `RETENTION_RULES`
     - `LEGAL_HOLDS`
     - `DELETION_REQUESTS`
     - `DELETION_REQUEST_ITEMS`
     - `AUDIT_LOGS`
   - Includes column data types, constraints, nullability, default-on-null identities, and business purposes.

3. [**Database Architecture & Design**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/database/database-design.md) (`database-design.md`)
   - Normalization verification (1NF, 2NF, 3NF).
   - Architectural resolution of legacy design flaws (e.g. ORA-02292 FK deletion blocker resolved via soft-purge field redaction).
   - Multi-gate compliance decision hierarchy.
   - Comprehensive package architecture (`PKG_COMPLIANCE_ENGINE`, `PKG_RULE_MANAGER`, `PKG_AUDIT`).
   - Trigger immutability, reporting view layers, and native Java 11 PBKDF2 authentication architecture.

4. [**Entity-Relationship Architecture**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/database/entity-relationship.md) (`entity-relationship.md`)
   - Complete Mermaid ER diagram illustrating all 8 entities, keys, and cardinality.
   - Relational cardinality and referential integrity matrix.
   - Business enforcement rules and indexing strategies.
