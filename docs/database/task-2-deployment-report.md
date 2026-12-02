# AURORA LEDGER — TASK 2 DEPLOYMENT & VERIFICATION REPORT
## Live Oracle Schema Deployment, Synthetic Seed Verification & Automated Test Harness Execution

**Project Identity:** Automated Right to Be Forgotten Compliance Engine (**AURORA LEDGER**)  
**Academic Reference:** B.Tech Major Project | Department of Computer Engineering | Vishwakarma Institute of Technology (VIT), Pune  
**Target Engine:** Oracle AI Database 26ai Free Release 23.26.3.0.0 (`FREEPDB1`) | **Schema:** `AURORA_APP`  
**Legacy Schema Status:** `CP_PROJECT` (Strictly preserved, isolated, 100% untouched)  
**Execution Date:** 2026-11-05  
**Author:** Antigravity Autonomous Engineering Agent  
**Lifecycle Status:** `DEPLOYED` | `COMPILED` | `SEEDED` | `EXECUTED` | `VERIFIED`  

---

### Executive Summary

Task 2 marks the completion of the live deployment phase for **AURORA LEDGER**. Moving from design and static review to physical database execution, the reviewed Task 1 and Task 1.5 artifacts were deployed into a brand-new, dedicated application schema named `AURORA_APP` hosted on Oracle AI Database 26ai Free (`FREEPDB1`).

All deployment phases were completed with zero manual shortcuts, rigorous least-privilege security controls, and strict preservation of the historical `CP_PROJECT` schema. The comprehensive automated compliance test suite (`tests/database/01_test_compliance_engine.sql`) was executed against the live schema and achieved a **100% pass rate across all 18 test cases**. Idempotency was subsequently proven by running the suite consecutively without error or state drift.

---

### 1. Pre-Deployment Baseline & Legacy Schema Isolation

Prior to provisioning `AURORA_APP`, safety checks and baseline recordings were conducted on `FREEPDB1`:

1. **Database Container Verification:** Confirmed Oracle AI Database 26ai Free is running and `FREEPDB1` is open in `READ WRITE` mode.
2. **Absence Verification:** Confirmed schema `AURORA_APP` did not exist prior to Phase 2.
3. **Legacy `CP_PROJECT` Audit:** A comprehensive baseline of the historical schema was recorded to guarantee strict isolation.

#### Baseline vs. Post-Deployment Verification (`CP_PROJECT`):

| Metric | Pre-Deployment Baseline | Post-Deployment Verification | Status |
| :--- | :---: | :---: | :---: |
| `APP_USERS` Row Count | 8 | 8 | **MATCH / UNTOUCHED** |
| `USER_DATA` Row Count | 63 | 63 | **MATCH / UNTOUCHED** |
| `RETENTION_RULES` Row Count | 9 | 9 | **MATCH / UNTOUCHED** |
| `LEGAL_HOLDS` Row Count | 0 | 0 | **MATCH / UNTOUCHED** |
| `DELETION_REQUESTS` Row Count | 1 | 1 | **MATCH / UNTOUCHED** |
| `DELETION_REQUEST_ITEMS` Row Count | 9 | 9 | **MATCH / UNTOUCHED** |
| `AUDIT_LOGS` Row Count | 12 | 12 | **MATCH / UNTOUCHED** |
| **Total `CP_PROJECT` Records** | **102** | **102** | **MATCH / UNTOUCHED** |
| **Total `CP_PROJECT` Objects** | **49** | **49** | **ALL VALID / UNTOUCHED** |

> [!IMPORTANT]  
> **Zero Legacy Disruption:** The legacy schema `CP_PROJECT` remained completely isolated throughout all provisioning, compilation, seeding, testing, and rollback operations. No DDL, DML, grant, or quota change was executed against `CP_PROJECT`.

---

### 2. Phase 2: Schema Provisioning (`AURORA_APP`)

The application schema was provisioned via [`database/schema/00_create_schema.sql`](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/schema/00_create_schema.sql) connected as `SYSDBA`:

1. **User Creation:** `CREATE USER AURORA_APP IDENTIFIED BY <secure_generated_token>;`
2. **Tablespace & Quota:** Default tablespace `USERS`, temporary tablespace `TEMP`, with a bounded quota:
   ```sql
   ALTER USER AURORA_APP QUOTA 200M ON USERS;
   ```
3. **Least-Privilege Security Model:** Explicitly granted only required developer/application system privileges:
   - `CREATE SESSION`
   - `CREATE TABLE`
   - `CREATE VIEW`
   - `CREATE SEQUENCE`
   - `CREATE PROCEDURE`
   - `CREATE TRIGGER`
4. **Credential Security:** A cryptographically secure 32-character alphanumeric password was generated in PowerShell and written directly to a local, `.gitignore`-protected environment file (`backend/.env`). No plaintext passwords were leaked to console output, transcripts, or git version control.

---

### 3. Phase 3: Database Object Deployment & Compilation Audit

All modular SQL scripts were executed sequentially under the direct connection `AURORA_APP/<password>@localhost:1521/FREEPDB1`:

#### 3.1 Object Inventory

| Script | Object Category | Count | Status | Notes |
| :--- | :--- | :---: | :---: | :--- |
| [`01_tables.sql`](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/schema/01_tables.sql) | Relational Tables | 8 | `VALID` | `APP_USERS`, `DATA_CATEGORIES`, `USER_DATA`, `RETENTION_RULES`, `LEGAL_HOLDS`, `DELETION_REQUESTS`, `DELETION_REQUEST_ITEMS`, `AUDIT_LOGS`. |
| [`02_constraints.sql`](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/schema/02_constraints.sql) | Integrity Constraints | 92 | `ENABLED` | 62 Check (`C`), 8 Primary Key (`P`), 19 Foreign Key (`R`), 3 Unique (`U`). |
| [`03_indexes.sql`](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/schema/03_indexes.sql) | Performance & FK Indexes | 32 | `VALID` | 13 explicit performance indexes + 19 unique/PK index structures. |
| [`01_reporting_views.sql`](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/views/01_reporting_views.sql) | Reporting & Audit Views | 6 | `VALID` | `VW_USER_DATA_SUMMARY`, `VW_LEGAL_HOLDS_ACTIVE`, `VW_DELETION_REQUEST_SUMMARY`, `VW_ITEM_DECISION_REPORT`, `VW_COMPLIANCE_AUDIT_TRAIL`, `VW_RETENTION_RULE_OVERVIEW`. |
| [`01_compliance_packages.sql`](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/procedures/01_compliance_packages.sql) | PL/SQL Packages | 3 Specs + 3 Bodies | `VALID` | `PKG_AUDIT`, `PKG_RULE_MANAGER`, `PKG_COMPLIANCE_ENGINE`. |
| [`01_audit_triggers.sql`](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/triggers/01_audit_triggers.sql) | Database Triggers | 3 | `ENABLED` | `TRG_AUDIT_LOGS_IMMUTABLE`, `TRG_RETENTION_RULES_AUDIT`, `TRG_LEGAL_HOLDS_AUDIT`. |

#### 3.2 Compilation Error Verification

A full query against Oracle's data dictionary confirmed zero compilation defects across the schema:

```sql
SELECT name, type, line, position, text FROM user_errors;
-- Result: no rows selected (0 compilation errors)
```

---

### 4. Phase 4: Synthetic Seed Population & Referential Verification

The synthetic seed dataset was loaded using [`database/seed/01_synthetic_seed_data.sql`](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/seed/01_synthetic_seed_data.sql):

#### 4.1 Seeded Entity Inventory

| Table Name | Seed Rows | Description / Content Profile |
| :--- | :---: | :--- |
| `APP_USERS` | **10** | 8 diverse test personas (Alice, Bob, Charlie, Diana, Evan, Fiona, George, Hannah) + 2 compliance administrators (Marcus Vance, Elena Rostova). |
| `DATA_CATEGORIES` | **9** | Standardized categories (`PHONE`, `ADDRESS`, `DATE_OF_BIRTH`, `PURCHASE_HISTORY`, `BROWSING_HISTORY`, `SEARCH_HISTORY`, `WISHLIST`, `SESSION_HISTORY`, `NOTIFICATION_PREFERENCES`). |
| `USER_DATA` | **18** | Granular personal data items calibrated with anchor dates to simulate expired, unexpired, and held statuses. |
| `RETENTION_RULES` | **9** | Statutory policies configured per category (durations from 3 days for wishlist to 730 days for commercial invoices). |
| `LEGAL_HOLDS` | **3** | Targeted holds: User-level active hold (Charlie), Category-level active hold (George), and Category-level released hold (Hannah). |
| `DELETION_REQUESTS` | **1** | Demonstration deletion request (Request #1 for User 5, Evan Mixed) in `PROCESSING` status. |
| `DELETION_REQUEST_ITEMS` | **6** | Pre-evaluated request items: 3 approved for erasure (ephemeral categories), 3 retained for statutory obligations (invoicing & customer service). |
| `AUDIT_LOGS` | **14** | 12 trigger-captured logs on initial rule/hold inserts + 2 initial workflow logs for Request #1. |
| **Total Seed Records** | **70** | **100% synthetically generated, privacy-compliant seed records.** |

#### 4.2 Relational Integrity & Orphan Auditing

Post-seed integrity assertions verified zero data quality defects:
- `orphan_user_data_count = 0` (All user data maps to valid users).
- `misaligned_request_items_count = 0` (All request items map to data items owned by the requesting user).
- `duplicate_emails = 0` (All emails adhere to unique constraint).
- `duplicate_categories = 0` (All category codes adhere to unique constraint).

---

### 5. Phase 5: Automated Test Harness Execution

The compliance engine test harness ([`tests/database/01_test_compliance_engine.sql`](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/tests/database/01_test_compliance_engine.sql)) was executed against the live database via SQL*Plus:

```text
====================================================================
AURORA LEDGER: STARTING COMPLIANCE ENGINE TEST SUITE
====================================================================
--------------------------------------------------------------------
PHASE 1: ENVIRONMENT & SEED PREREQUISITES VERIFICATION
--------------------------------------------------------------------
[PASS] Test 01: Admin Persona Verification (Marcus Vance)
[PASS] Test 02: Standard Test Subject Verification (Alice Ephemeral)
[PASS] Test 03: Legal Hold Subject Verification (Charlie Disputed)
--------------------------------------------------------------------
PHASE 2: DOMAIN & CHECK CONSTRAINT VALIDATION
--------------------------------------------------------------------
[PASS] Test 04: CHK_APP_USERS_ROLE (Reject invalid role like SUPERUSER)
[PASS] Test 05: CHK_RETRULES_DAYS (Reject negative retention days)
[PASS] Test 06: CHK_HOLD_TARGET_ALIGNMENT (USER_LEVEL hold must have NULL category/item)
--------------------------------------------------------------------
PHASE 3: RETENTION ENGINE & LEGAL HOLD GATES
--------------------------------------------------------------------
[PASS] Test 07: Gate Check: IS_RETENTION_EXPIRED (Expired record returns 1)
[PASS] Test 08: Gate Check: IS_RETENTION_EXPIRED (Active retention returns 0)
[PASS] Test 09: Gate Check: IS_ITEM_ON_HOLD (USER_LEVEL hold returns 1)
[PASS] Test 10: Gate Check: IS_ITEM_ON_HOLD (CATEGORY_LEVEL hold returns 1)
--------------------------------------------------------------------
PHASE 4: WORKFLOW LIFECYCLE (SUBMIT -> EVALUATE -> SIMULATE -> PURGE)
--------------------------------------------------------------------
[PASS] Test 11: Workflow Step 1: SUBMIT_REQUEST (Status PENDING, items snapshotted)
[PASS] Test 12: Workflow Step 2: EVALUATE_ITEMS (1 Approved, 2 Retained, Status PROCESSING)
[PASS] Test 13: Workflow Step 3: DRY RUN Simulation (USER_DATA unaltered, audit logged)
[PASS] Test 14: Workflow Step 4A: Soft-Purge (Eligible DATA_VALUE redacted, IS_PURGED=1)
[PASS] Test 15: Workflow Step 4B: Statutory Preservation (Retained data untouched)
[PASS] Test 16: Workflow Step 4C: Request Completion (COMPLETED status, repeated run blocked)
--------------------------------------------------------------------
PHASE 5: IMMUTABILITY & AUDIT TRIGGER VERIFICATION
--------------------------------------------------------------------
[PASS] Test 17: TRG_AUDIT_LOGS_IMMUTABLE (Prohibits UPDATE & DELETE via ORA-20050)
[PASS] Test 18: TRG_RETENTION_RULES_AUDIT (Policy update triggers automatic audit record)
====================================================================
TEST SUITE EXECUTION SUMMARY
====================================================================
Total Tests Executed : 18
Total Tests Passed   : 18
Total Tests Failed   : 0
RESULT: ALL 18 TESTS PASSED SUCCESSFULLY (100% SPECIFICATION COMPLIANCE)
====================================================================
```

#### 5.1 Idempotency & Repeatability Verification

To prove that the test harness creates no persistent state leakage or uncleaned fixtures, the entire suite was executed a **second consecutive time**:
- **Run 1:** 18 Tests Executed | 18 Passed | 0 Failed.
- **Run 2:** 18 Tests Executed | 18 Passed | 0 Failed.
- **State Audit Post-Run 2:** Table row counts and object statuses in `AURORA_APP` remained perfectly identical to post-seed state.

---

### 6. Implementation Defects Remediated During Live Deployment

During actual execution on Oracle AI Database 26ai Free, several real-world database engine behaviors were identified and resolved:

#### Defect 1: SQL*Plus Ampersand Character Substitution
- **Symptom:** Executing `01_compliance_packages.sql` halted with interactive prompt `Enter value for audit:`.
- **Root Cause:** Comment headers containing `&` (e.g. `-- 3. Finalize Request Status & Audit`) triggered SQL*Plus substitution variable prompting.
- **Remediation:** Added `SET DEFINE OFF;` at the top of package and trigger scripts and rephrased comments to use `and`.

#### Defect 2: Day Interval Literal Precision Limit (`ORA-01873`)
- **Symptom:** `INTERVAL '150' DAY` in seed data and `INTERVAL '100' DAY` in test script failed with `ORA-01873: the leading precision of the interval is too small`.
- **Root Cause:** In Oracle SQL, the default leading precision for `INTERVAL DAY TO SECOND` is 2 digits (max 99 days). Any duration $\ge 100$ days requires explicit precision specification `DAY(3)`.
- **Remediation:** Updated literals to `INTERVAL '150' DAY(3)` in `01_synthetic_seed_data.sql` and `INTERVAL '100' DAY(3)` in `01_test_compliance_engine.sql`.

#### Defect 3: PL/SQL Anonymous Block Declaration Ordering (`PLS-00103`)
- **Symptom:** Test execution aborted with `PLS-00103: Encountered the symbol "V_ADMIN_ID" when expecting one of the following: begin function pragma procedure`.
- **Root Cause:** Standard PL/SQL grammar requires that all variable declarations precede any local subprogram declarations (`PROCEDURE report_result`).
- **Remediation:** Re-ordered the declarative section in `01_test_compliance_engine.sql` so all scalar variables and counters precede the local procedure.

#### Defect 4: Identity Column Sequence Alignment on Explicit Inserts (`ORA-00001`)
- **Symptom:** Temporary test user creation in Phase 4 aborted with `ORA-00001: unique constraint (AURORA_APP.PK_APP_USERS) violated on column (USER_ID) with value 2`.
- **Root Cause:** When seeding records with explicit surrogate keys (`USER_ID 1..10`), Oracle's internal sequence generator does not advance automatically. When the test harness inserted a user omitting `USER_ID`, nextval generated `2`, colliding with Bob Longterm.
- **Remediation:** Added native Oracle identity re-alignment commands at the conclusion of `01_synthetic_seed_data.sql`:
  ```sql
  ALTER TABLE APP_USERS MODIFY USER_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
  ALTER TABLE USER_DATA MODIFY DATA_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
  ALTER TABLE RETENTION_RULES MODIFY RULE_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
  ALTER TABLE LEGAL_HOLDS MODIFY HOLD_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
  ALTER TABLE DELETION_REQUESTS MODIFY REQUEST_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
  ALTER TABLE DELETION_REQUEST_ITEMS MODIFY REQUEST_ITEM_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
  ALTER TABLE AUDIT_LOGS MODIFY LOG_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
  ```

#### Defect 5: Immutable Audit Foreign Key Restraint on Test Teardown (`ORA-02292`)
- **Symptom:** The test teardown block threw `ORA-02292: integrity constraint (AURORA_APP.FK_AUDIT_REQ) violated - child record found` when attempting `DELETE FROM DELETION_REQUESTS WHERE REQUEST_ID = v_flow_req_id`.
- **Root Cause:** During the Phase 4 workflow test, `PKG_COMPLIANCE_ENGINE` legitimately wrote compliance audit entries into `AUDIT_LOGS` with foreign keys referencing the test request and test user. Because `AUDIT_LOGS` is protected by `TRG_AUDIT_LOGS_IMMUTABLE`, standard `DELETE` statements cannot remove audit rows, and foreign key integrity prevents deleting parent request or user entities.
- **Remediation:** Replaced physical `DELETE` statements in the test harness with a transactional savepoint boundary:
  ```sql
  SAVEPOINT sp_lifecycle_fixture;
  -- [Run Tests 11-16: Submit -> Evaluate -> Simulate -> Soft-Purge -> Complete]
  ROLLBACK TO SAVEPOINT sp_lifecycle_fixture;
  ```
  This cleanly rolls back all temporary test records and audit entries using Oracle's undo management without invoking table delete triggers or violating immutable audit foreign keys.

---

### 7. Reproduction Script Reference

The live deployment and test execution can be reproduced deterministically using the following CLI workflow:

```powershell
# 1. Schema Provisioning (as SYSDBA)
sqlplus / as sysdba @database/schema/00_create_schema.sql

# 2. Object Deployment (as AURORA_APP)
sqlplus AURORA_APP/<password>@localhost:1521/FREEPDB1 @database/schema/01_tables.sql
sqlplus AURORA_APP/<password>@localhost:1521/FREEPDB1 @database/schema/02_constraints.sql
sqlplus AURORA_APP/<password>@localhost:1521/FREEPDB1 @database/schema/03_indexes.sql
sqlplus AURORA_APP/<password>@localhost:1521/FREEPDB1 @database/views/01_reporting_views.sql
sqlplus AURORA_APP/<password>@localhost:1521/FREEPDB1 @database/procedures/01_compliance_packages.sql
sqlplus AURORA_APP/<password>@localhost:1521/FREEPDB1 @database/triggers/01_audit_triggers.sql

# 3. Seed Data Loading & Sequence Alignment (as AURORA_APP)
sqlplus AURORA_APP/<password>@localhost:1521/FREEPDB1 @database/seed/01_synthetic_seed_data.sql

# 4. Automated Compliance Test Suite Execution (as AURORA_APP)
sqlplus AURORA_APP/<password>@localhost:1521/FREEPDB1 @tests/database/01_test_compliance_engine.sql
```

---

### 8. Milestone Sign-Off & Next Steps

With Task 2 completed and live database functionality verified:
1. The **database tier is 100% complete, fully verified, and operational**.
2. All statutory compliance rules, legal hold overrides, dry-run simulation procedures, soft-purge anonymization, and audit immutability triggers are verified functional.
3. The legacy schema `CP_PROJECT` remains intact and preserved as a reference baseline.
4. **Task 3 (Lightweight Java REST Backend with Type-4 JDBC Connectivity)** is ready to commence upon authorization.
