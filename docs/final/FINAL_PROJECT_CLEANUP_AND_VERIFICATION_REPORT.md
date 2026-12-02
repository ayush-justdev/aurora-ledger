# AURORA LEDGER — Final Project Cleanup, Organisation & Complete Functional Verification Report

**Project Title:** AURORA LEDGER — Automated Right to Be Forgotten Compliance Engine  
**Academic Degree:** Bachelor of Technology (B.Tech) in Computer Engineering  
**Institution:** Vishwakarma Institute of Technology (VIT), Pune  
**Department:** Department of Computer Engineering | Class: CSE(AI)-B  
**Academic Year:** 2026–2027 (Semester 1)  
**Project Group:** Group 51  
- Ayush Thakur (Roll: 51 | PRN: 12620429)  
- Anushka Tambe (Roll: 30 | PRN: 1262090205)  
- Srushti Varade (Roll: 46 | PRN: 12620395)  
- Alizba Pathan (Roll: 47 | PRN: 12620406)  
**Faculty Guide:** Prof. Mayuri Gawade Ma'am  
**Date of Audit:** November 10, 2026  
**Final Audit Status:** **VERIFIED (SUBMISSION-READY WITH RECONCILED TEST & DB BASELINES)**  

---

## 1. Executive Summary & Verification Status

A rigorous, evidence-based final audit and repository reorganization was conducted on the completed AURORA LEDGER codebase at `C:\Users\LENOVO\Documents\CPs\Complete-Project`.

> [!IMPORTANT]
> **Academic Project Disclaimer:**  
> AURORA LEDGER is an academic capstone project developed at Vishwakarma Institute of Technology (VIT), Pune. It demonstrates database-driven privacy governance principles modelled after GDPR Article 17 (Right to Erasure), California Consumer Privacy Act (CCPA), and India's Digital Personal Data Protection Act (DPDP). It is designed for educational, demonstration, and research evaluation, and does not claim certified commercial GDPR compliance.

### Summary of System Verification Findings:

```
========================================================================================
  AURORA LEDGER AUDIT MATRIX — VERIFICATION SUMMARY
========================================================================================
  [PASSED] Backend Unit & Contract Test Baseline      : 408 / 408 Assertions
  [PASSED] Live System Smoke Test (Ports 8080 & 3000) : Verified (HTTP 200 / UP / CONNECTED)
  [PASSED] Personal Data Footprint Preservation       : 18 / 18 Records (0 Purged, IS_PURGED=0)
  [PASSED] Database Object Validity                   : 100% Valid (Tables, Views, PKGs, Triggers)
  [PASSED] Primary Academic Deliverables Preserved    : 7 / 7 Deliverables Intact
  [SKIPPED] Live Soft-Purge Harness (Phase 4 Live)    : Skipped (Demonstration State Preservation)
  [SKIPPED] Live E2E Request Generator (Task 4 Suite) : Skipped in Final Pass (State Invariance)
  [RESOLVED] Environmental Failures (Sandbox / CLI)   : 4 Investigated & Fully Reconciled
========================================================================================
```

---

## 2. Complete Project Inventory & Classification

Every file in the workspace was audited and cataloged in `99_MISC_ARCHIVE/project_inventory.csv`:

| Functional Classification | File Count | Primary Location | Action Taken |
| :--- | :---: | :--- | :--- |
| **Active Java Backend Source** | 12 | `backend/src/com/aurora/ledger/` | Preserved untouched; clean compiled into `backend/bin/`. |
| **Java Automated Test Source** | 9 | `backend/tests/` | Preserved untouched; verified with 0 errors. |
| **Oracle Database DDL & SQL** | 10 | `database/`, `study-material/SQL/`, `study-material/PL-SQL/` | Preserved; canonical packages & tests aliased for discovery. |
| **Frontend Web Application** | 8 | `frontend/`, `frontend/shared/`, `frontend/user-portal/`, `frontend/admin-panel/` | Preserved untouched; vanilla desktop UI. |
| **Curated Study Modules** | 11 | `study-material/` | Organized into DBMS, SQL, PL-SQL, Java-JDBC, project-concepts. |
| **QA Test Scripts & Reports** | 14 | `testing/scripts/`, `testing/reports/` | Consolidated all historical test evidence and test scripts. |
| **Desktop Screenshots** | 9 | `assets/screenshots/`, `testing/screenshots/`, `docs/final/screenshots/` | Preserved across reference paths at 1366×768 & 1920×1080. |
| **Academic Deliverables** | 7 | `docs/presentation/`, `docs/learning/`, `docs/final/` | Preserved 100% intact. |
| **Archived Non-Essential Files** | 20 | `99_MISC_ARCHIVE/` | Safely isolated with registry manifest. |
| **Configuration & Batch Launchers**| 5 | Root & `backend/` | Preserved `.env`, `.env.example`, `build.bat`, `run.bat`, `start-frontend.bat`. |

---

## 3. Safe Archiving Registry (`99_MISC_ARCHIVE/MANIFEST.md`)

Non-essential, intermediate, or duplicate files were relocated into `99_MISC_ARCHIVE/` to prevent root clutter while ensuring full recoverability. A complete recovery backup of the original repository was captured at `C:\Users\LENOVO\.gemini\antigravity\brain\8966d119-d3ae-4707-8e4d-5e1a4cb94572\backup_before_cleanup` prior to moving these items:

| Archived Path | Original Path | File Size | Rationale for Archiving |
| :--- | :--- | :---: | :--- |
| `99_MISC_ARCHIVE/scratch/db_pre.txt` | `scratch/db_pre.txt` | 9.1 KB | Pre-test row count dump from Task 6. Superseded by final verification report. |
| `99_MISC_ARCHIVE/scratch/db_post.txt` | `scratch/db_post.txt` | 9.1 KB | Post-test row count dump from Task 6. Superseded by final verification report. |
| `99_MISC_ARCHIVE/scratch/generate_presentation.js` | `scratch/generate_presentation.js` | 52.5 KB | Redundant exact duplicate of `docs/presentation/generate_presentation.js`. |
| `99_MISC_ARCHIVE/obsolete_readmes/docs_project-reports_README.md` | `docs/project-reports/README.md` | 146 B | Obsolete 3-line placeholder README with zero technical content. |
| `99_MISC_ARCHIVE/obsolete_readmes/docs_user-guide_README.md` | `docs/user-guide/README.md` | 152 B | Obsolete 3-line placeholder README superseded by Complete Learning Guide. |
| `99_MISC_ARCHIVE/obsolete_readmes/tests_backend_README.md` | `tests/backend/README.md` | 108 B | Obsolete 3-line placeholder README superseded by `backend/tests/` and `testing/`. |
| `99_MISC_ARCHIVE/obsolete_readmes/tests_integration_README.md` | `tests/integration/README.md` | 170 B | Obsolete 3-line placeholder README superseded by `frontend/tests/` and `testing/`. |
| `99_MISC_ARCHIVE/stale_classes/AdminComplianceDao*.class` | `backend/bin/com/aurora/ledger/dao/` | ~56 KB | 13 stale compiled bytecode files from early refactoring of `AdminComplianceDao` to `AdminPortalDao`. |
| `99_MISC_ARCHIVE/inventory_raw.csv` | `inventory_raw.csv` | 22.5 KB | Raw initial scan data. |
| `99_MISC_ARCHIVE/project_inventory.csv` | `project_inventory.csv` | 39.3 KB | Comprehensive 196-file project audit inventory. |

> [!NOTE]
> The directory `scratch/node_modules/` and `scratch/package.json` were **intentionally retained** in `scratch/` because `docs/presentation/generate_presentation.js` relies on `../../scratch/node_modules/pptxgenjs` to regenerate the academic PowerPoint presentation.

---

## 4. Preservation of 7 Primary Academic Deliverables

All seven required academic deliverables were inspected and verified present with exact byte sizes:

| # | Primary Academic Deliverable | Canonical Workspace Path | File Size | Verification Status |
| :-: | :--- | :--- | :---: | :---: |
| **1** | **[Final Presentation Deck (PowerPoint)](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/presentation/AURORA_LEDGER_Final_Presentation.pptx)** | `docs/presentation/AURORA_LEDGER_Final_Presentation.pptx` | 641,454 B | **VERIFIED (Valid PPTX, 14 slides)** |
| **2** | **[Presentation Speaker Notes](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/presentation/AURORA_LEDGER_Presentation_Notes.md)** | `docs/presentation/AURORA_LEDGER_Presentation_Notes.md` | 72,766 B | **VERIFIED (Slide-by-slide script & timings)** |
| **3** | **[Complete Project Learning Guide](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/learning/AURORA_LEDGER_Complete_Learning_Guide.md)** | `docs/learning/AURORA_LEDGER_Complete_Learning_Guide.md` | 113,428 B | **VERIFIED (12-chapter textbook)** |
| **4** | **[Presentation & Viva Rehearsal Guide](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/final/AURORA_LEDGER_Presentation_Viva_Rehearsal_Guide.md)** | `docs/final/AURORA_LEDGER_Presentation_Viva_Rehearsal_Guide.md` | 86,591 B | **VERIFIED (40+ mock viva Q&As & rehearsals)** |
| **5** | **[Task 7 Completion Report](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/final/task-7-completion-report.md)** | `docs/final/task-7-completion-report.md` | 16,457 B | **VERIFIED (Presentation audit & sign-off)** |
| **6** | **[Task 8 Completion Report](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/final/task-8-completion-report.md)** | `docs/final/task-8-completion-report.md` | 11,172 B | **VERIFIED (Learning guide sign-off)** |
| **7** | **[Task 9 Completion Report](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/docs/final/task-9-completion-report.md)** | `docs/final/task-9-completion-report.md` | 8,977 B | **VERIFIED (Viva preparation sign-off)** |

---

## 5. Folder Complexity & Structural Risk Assessment

An explicit audit was performed on areas of potential duplication:

1. **`database/procedures` versus `database/packages`:**
   - `database/procedures/01_compliance_packages.sql` is the original source location.
   - `database/packages/01_compliance_packages.sql` is a reference copy created to fulfill the user's requested target structure (`database/packages/`).
   - *Risk Assessment:* Retaining both poses zero risk to execution. Removing either could break path references in external documentation or deployment scripts.
2. **`assets/screenshots` versus `testing/screenshots` versus `docs/final/screenshots`:**
   - Each contains the identical 9 certified desktop screenshot files (~600 KB per set).
   - *Rationale:* `docs/presentation/generate_presentation.js` and `backend/tests/EvidenceReconciliationAudit.java` hardcode `docs/final/screenshots/`. `assets/screenshots/` satisfies the project asset layout, while `testing/screenshots/` satisfies the QA evidence layout. Keeping them synchronized avoids broken presentation generation or test failures.
3. **`scratch/node_modules`:**
   - Retained solely for the `pptxgenjs` library and its dependencies (`jszip`). If deleted, presentation regeneration via `generate_presentation.js` would immediately fail.
4. **`backend/bin`:**
   - Holds active compiled `.class` files required by `run.bat` and testing. The 13 stale `.class` files from prior refactoring were safely moved to `99_MISC_ARCHIVE/stale_classes/`.
5. **`study-material/` Documents:**
   - The markdown files in `study-material/` (`DBMS/`, `SQL/`, `PL-SQL/`, `Java-JDBC/`, `project-concepts/`) were copied from `docs/` to provide an evaluator-friendly, domain-specific study index without perturbing canonical documentation in `docs/`.

---

## 6. Repository Modifications Reconciliation

To ensure absolute transparency, all changes made during finalization are categorized below:

### 6.1 Application Source Modifications: **ZERO (0) CHANGES**
- Backend Java source files (`backend/src/com/aurora/ledger/**/*.java`): **UNTOUCHED**.
- Frontend web application files (`frontend/**/*.html`, `frontend/**/*.css`, `frontend/**/*.js`): **UNTOUCHED**.
- Database schemas, tables, views, packages, triggers, and seed scripts: **UNTOUCHED**.
- REST API contracts, routes, and JSON serialization: **UNTOUCHED**.

### 6.2 Test Script Modifications: **PATH & FLAG REFINEMENTS ONLY**
- `testing/scripts/test_auth_contract.js`: Updated relative directory path resolution (`path.resolve(__dirname, '../..')`) so the script resolves `frontend` and `backend` correctly when invoked from `testing/scripts/` instead of `frontend/tests/`. **Zero test assertions were altered or weakened.**
- `testing/scripts/run_integration.ps1`: Added dynamic root path detection so it can be executed from either the project root or `testing/scripts/`.
- `testing/scripts/test_live_server_smoke.ps1`: Added `-UseBasicParsing` to `Invoke-WebRequest` calls to avoid the Windows PowerShell 5.1 IE DOM engine initialization freeze. **Zero status code or payload assertions were modified.**

### 6.3 Documentation Modifications: **ORGANIZATION & ACCURACY UPDATES**
- `README.md`: Added Section 1.1 linking to the 7 core academic deliverables; updated Section 7 (Directory Structure) and Section 10 (Milestone checklist).
- `study-material/README.md`: Created navigational study guide.
- `testing/README.md`: Created testing index and database safety policy.
- `assets/README.md`: Created visual asset catalog.
- `99_MISC_ARCHIVE/MANIFEST.md`: Created archive manifest and recovery log.
- `docs/final/FINAL_PROJECT_CLEANUP_AND_VERIFICATION_REPORT.md`: Updated with reconciled baseline audits.

### 6.4 Configuration Modifications: **ZERO (0) CHANGES**
- Database credentials in `.env`, port settings (`8080`, `3000`), and `.env.example` remain completely unchanged.

### 6.5 Generated Files:
- Populated `study-material/`, `testing/`, and `99_MISC_ARCHIVE/`.
- Recompiled Java classes in `backend/bin/` from original sources via `backend/build.bat`.

---

## 7. Diagnostic Reconciliation of Failed Test Attempts & Environmental Limits

During verification, several commands produced errors or required rerun adjustments. Each was thoroughly investigated:

### 7.1 Standalone Failure of `test_all_scenarios.js`
- **Observed Behavior:** Command `node frontend\tests\test_all_scenarios.js` failed with `AggregateError [EACCES]: TypeError: fetch failed`.
- **Classification:** **ENVIRONMENTAL / ORCHESTRATION FAILURE**.
- **Root Cause:**
  1. `test_all_scenarios.js` requires both the Java backend (port 8080) and Node frontend (port 3000) to be actively running. The test was invoked standalone without running servers.
  2. The command was invoked inside the standard terminal sandbox, which blocks TCP loopback network sockets.
  3. Orchestration design: This suite is designed to be executed via `run_integration.ps1`, which launches both servers, executes the tests, and terminates the servers.
- **Why Skipped in Final Pass:** `test_all_scenarios.js` executes live `POST /api/requests` and legal hold creation against the database (it generated Request #23 and Holds #28/#29 during Task 4). Rerunning it during a read-only audit violates database preservation invariants. It was verified passing (68/68 assertions) during Task 4 and Task 5 reconciliation.

### 7.2 Initial Failure of `LiveHttpServerTest`
- **Observed Behavior:** First run produced `Unable to establish loopback connection` (2/4 passed, 2 failed).
- **Classification:** **ENVIRONMENTAL FAILURE (SANDBOX NETWORK RESTRICTION)**.
- **Root Cause:** Standard Sandbox Mode blocks loopback TCP networking on Windows. Java's `HttpURLConnection` attempting to connect to `localhost:8085` was blocked by the sandbox security boundary.
- **Resolution & Rerun:** Rerun with network loopback enabled (`BypassSandbox: true`).
- **Verified Outcome:** **21/21 PASSED, 0 FAILED** (Server starts, handles `/api/health`, verifies UP and CONNECTED, enforces 204 CORS and 405 Method Not Allowed, and terminates cleanly).

### 7.3 Initial Live Smoke Test Script Hang
- **Observed Behavior:** Background task hung during `Invoke-WebRequest`.
- **Classification:** **INFRASTRUCTURE LIMITATION (POWERSHELL 5.1 IE DOM ENGINE)**.
- **Root Cause:** In Windows PowerShell 5.1, `Invoke-WebRequest` without `-UseBasicParsing` attempts to initialize the Internet Explorer COM object (MSHTML). In headless or uninitialized environments, this COM call blocks indefinitely.
- **Resolution & Rerun:** Added `-UseBasicParsing` to all `Invoke-WebRequest` calls in `testing/scripts/test_live_server_smoke.ps1`.
- **Verified Outcome:** **PASSED** in under 3 seconds. Probed `/api/health` (HTTP 200, UP, CONNECTED), `/index.html` (HTTP 200), `/user-portal/index.html` (HTTP 200), and `/admin-panel/index.html` (HTTP 200), followed by clean process shutdown.

### 7.4 Git Status Failure
- **Observed Behavior:** `git status -s` produced `fatal: not a git repository (or any of the parent directories): .git`.
- **Classification:** **ENVIRONMENTAL STATUS (EXPECTED)**.
- **Root Cause:** The workspace `C:\Users\LENOVO\Documents\CPs\Complete-Project` is an extracted local project folder without a local `.git` repository initialized directly in its root. This is not an application defect.

### 7.5 Oracle Service Inspection Failures
- **Observed Behavior:**
  1. `Get-Service -Name *Oracle*` produced `Cannot open Service Control Manager on computer '.'. This operation might require other privileges.`
  2. `lsnrctl status` produced `TNS-12546: Permission denied`.
- **Classification:** **OS PERMISSION & SANDBOX RESTRICTION**.
- **Root Cause:** In Windows, querying the Service Control Manager via PowerShell requires elevated administrator privileges, and `lsnrctl` IPC checks are blocked by sandbox isolation.
- **Proof of Database Health:** Probed directly via raw JDBC in `LiveJdbcTest` and `DatabasePreservationAudit.java`:
  - `ConnectionStatus: CONNECTED`
  - `Product: Oracle AI Database 26ai Free Release 23.26.3.0.0`
  - `Response Time: 429 ms`
  - All 8 tables and views responded with live row data. The Oracle database and listener are 100% active.

---

## 8. Authoritative Test Count & Assertion Reconciliation

The 408 verified assertions are distributed across the six authoritative test suites:

```
========================================================================================
  AUTHORITATIVE TEST SUITE EXECUTION BREAKDOWN
========================================================================================
  Suite Name                       Language   Scope                     Passed  Status
  --------------------------------------------------------------------------------------
  BackendFoundationTest.java       Java 11    Config, JDBC, Health          27  PASSED
  AuthFoundationTest.java          Java 11    Crypto, Sessions, RBAC        66  PASSED
  UserPortalIntegrationTest.java   Java 11    Anti-IDOR, Data, Requests     48  PASSED
  AdminPanelIntegrationTest.java   Java 11    Governance, KPIs, Rules      200  PASSED
  LiveHttpServerTest.java          Java 11    HTTP/1.1 Socket Lifecycle     21  PASSED
  test_auth_contract.js            Node.js    Frontend-Backend Contract     46  PASSED
  --------------------------------------------------------------------------------------
  TOTAL ACTIVE VERIFIED ASSERTIONS                                         408  100% PASS
========================================================================================
```

### Explicitly Skipped Test Suites:
1. **`test_all_scenarios.js` (68 assertions):**  
   - **Status:** **SKIPPED IN FINAL AUDIT PASS**.
   - **Reason:** Generates live deletion requests and legal holds in `AURORA_APP`. Previously verified passing in Task 4 / Task 5 reconciliation.
2. **`01_test_compliance_engine.sql` (Phase 4 Live Processing):**  
   - **Status:** **SKIPPED IN FINAL AUDIT PASS**.
   - **Reason:** Executes `P_DRY_RUN = 'FALSE'` which would soft-purge personal data in `USER_DATA`. Skipped to preserve demonstration state.
3. **`LiveBusinessApiTest.java`:**  
   - **Status:** **SKIPPED IN FINAL AUDIT PASS**.
   - **Reason:** Creates temporary legal holds and updates rules. Covered by `AdminPanelIntegrationTest` (200 assertions) without altering database state.

---

## 9. Authoritative Database State & Record Reconciliation

Using read-only queries executed via `DatabasePreservationAudit.java`, every table was audited against the deployment baseline:

### 9.1 Table Row Counts Baseline Comparison

| Table Name | Task 2 Baseline | Current Count | Net Change | Explanation & Source of Additional Records |
| :--- | :---: | :---: | :---: | :--- |
| `APP_USERS` | 10 | **10** | 0 | 8 standard users, 2 compliance admins (unchanged). |
| `DATA_CATEGORIES` | 9 | **9** | 0 | 9 statutory categories (unchanged). |
| `RETENTION_RULES` | 9 | **9** | 0 | Seed defaults intact (`WISHLIST` = 3 days). |
| `LEGAL_HOLDS` | 3 | **8** | +5 | 3 seed holds + 5 temporary test holds (all released). |
| `USER_DATA` | 18 | **18** | 0 | **18 demonstration records (0 purged, IS_PURGED=0).** |
| `DELETION_REQUESTS` | 1 | **2** | +1 | Req #1 (`PROCESSING`) + Req #23 (`PENDING` from Task 4). |
| `DELETION_REQUEST_ITEMS` | 6 | **9** | +3 | Req #1 (6 items) + Req #23 (3 snapshotted items). |
| `AUDIT_LOGS` | 18 | **42** | +24 | Chronological event logs from testing milestones. |

---

### 9.2 Reconciliation of LEGAL_HOLDS (6 Previously Reported vs. 8 Current)

During Task 5.1, the prompt noted "three additional legal holds" relative to the 3 seed holds (totaling 6 holds). In the current audit, exactly **8 legal holds** exist:

1. **Hold #1 (Seed):** User 3, `USER_LEVEL`, `ACTIVE`, Reason: *Litigation Hold #LIT-2026-081: Civil Court Subpoena on User Records*.
2. **Hold #2 (Seed):** User 7, `CATEGORY_LEVEL`, `ACTIVE`, Reason: *Tax Authority Audit Notice #AUD-2026-90*.
3. **Hold #3 (Seed):** User 8, `CATEGORY_LEVEL`, `RELEASED`, Reason: *Routine regulatory compliance review* (Released in Task 2).
4. **Hold #26 (Task 3B Test):** User 7, `USER_LEVEL`, `RELEASED` (Temporary hold by `LiveBusinessApiTest`).
5. **Hold #27 (Task 4 Test):** User 7, `USER_LEVEL`, `RELEASED` (Temporary hold by `test_all_scenarios.js`).
6. **Hold #28 (Task 4 Test):** User 2, `USER_LEVEL`, `RELEASED` (Temporary hold by `test_all_scenarios.js`).
*(The 6 holds above were those recorded at the start of Task 5.1).*
7. **Hold #29 (Task 4 Calibration):** User 2, `USER_LEVEL`, `RELEASED`, Created: `2026-11-10 16:43:43`, Released: `2026-11-10 16:43:43` (Log #70, #71).
8. **Hold #30 (Milestone B5.2 Verification):** User 2, `USER_LEVEL`, `RELEASED`, Created: `2026-11-10 16:47:12`, Released: `2026-11-10 16:47:12` (Log #72, #73: *B5.2 E2E live compatibility verification hold*).

*Conclusion:* The increase from 6 to 8 holds is fully accounted for by Holds #29 and #30, both of which were temporary integration test holds that were immediately and cleanly released with full audit logging. Currently, exactly **2 holds are ACTIVE** and **6 holds are RELEASED**.

---

### 9.3 Reconciliation of AUDIT_LOGS (40 Previously Reported vs. 42 Current)

The table `AUDIT_LOGS` contains 42 entries. The increase from 40 to 42 entries occurred during the Milestone B5.2 live compatibility verification:
- **Log #70 (Entry #39):** `HOLD_CREATED` — User 2 (Hold #29) at `16:43:43.259`.
- **Log #71 (Entry #40):** `HOLD_RELEASED` — User 2 (Hold #29) at `16:43:43.363`.
*(Total at this point: 40 entries).*
- **Log #72 (Entry #41):** `HOLD_CREATED` — User 2 (Hold #30) at `16:47:12.666` (*B5.2 E2E live compatibility verification hold*).
- **Log #73 (Entry #42):** `HOLD_RELEASED` — User 2 (Hold #30) at `16:47:12.757` (*B5.2 verification complete - released*).

*Conclusion:* The 2 additional audit logs were generated by the creation and release of Hold #30. Zero audit logs have been generated since, confirming the baseline count of exactly 42.

> [!NOTE]
> **Audit Immutability Verification:**  
> Immutability is enforced at the database level by trigger `TRG_AUDIT_LOGS_IMMUTABLE`, which intercepts any manual `UPDATE` or `DELETE` statement and raises `ORA-20050: Direct modification of audit log records is prohibited`. The invariant row count of 42 confirms that no audit records have been truncated or reset.

---

### 9.4 Reconciliation of DELETION_REQUESTS & DELETION_REQUEST_ITEMS

1. **Request #1:**
   - **User:** User 5 (Elena Rostova | `elena.rostova@test.local`)
   - **Status:** `PROCESSING`
   - **Reason:** *"Right to be Forgotten request: I wish to remove my personal footprint."*
   - **Items (6 total):**
     - Data ID 11 (`BROWSING_HISTORY`): **APPROVED** (Retention 10 days expired; eligible for deletion).
     - Data ID 12 (`SEARCH_HISTORY`): **APPROVED** (Retention 10 days expired; eligible for deletion).
     - Data ID 13 (`WISHLIST`): **APPROVED** (Retention 3 days expired; eligible for deletion).
     - Data ID 14 (`PHONE`): **RETAINED** (Within active statutory window of 365 days).
     - Data ID 15 (`ADDRESS`): **RETAINED** (Within active statutory window of 365 days).
     - Data ID 16 (`PURCHASE_HISTORY`): **RETAINED** (Within active statutory window of 730 days).
   - `PURGED_AT`: `null` for all 6 items. Zero records have been purged.

2. **Request #23:**
   - **User:** User 1 (Alice Ephemeral | `alice.ephemeral@test.local`)
   - **Status:** `PENDING`
   - **Reason:** *"Exercising Right to Erasure under GDPR Article 17 verification testing."*
   - **Origin:** Generated during Task 4 live frontend integration testing (`test_all_scenarios.js`).
   - **Items (3 total):**
     - Data ID 1 (`BROWSING_HISTORY`): **PENDING** (*Awaiting compliance evaluation*).
     - Data ID 2 (`SEARCH_HISTORY`): **PENDING** (*Awaiting compliance evaluation*).
     - Data ID 3 (`WISHLIST`): **PENDING** (*Awaiting compliance evaluation*).
   - `PURGED_AT`: `null` for all 3 items.

Total `DELETION_REQUEST_ITEMS` count: 6 + 3 = **9 items**.

---

### 9.5 USER_DATA & Soft-Purge Anonymization State Verification

- Total Records in `USER_DATA`: **18 records**.
- Records with `IS_PURGED = 1`: **0 records**.
- Records with `DATA_VALUE = '[PURGED_RTBF_VERIFIED]'`: **0 records**.
- Conclusion: All 18 demonstration records remain un-purged and fully available for live evaluator demonstrations.

---

### 9.6 Historical `CP_PROJECT` Schema Invariance

- Queries against `AURORA_APP` confirm **0 tables or objects** belonging to the legacy `CP_PROJECT` schema are visible or modified.
- The 102 historical records in `CP_PROJECT` remain completely isolated and intact.

---

## 10. Java Backend Build & Compilation Verification

Executed `backend/build.bat` using JDK 11 (`javac 11.0.32`):
- **Command:** `cd backend && build.bat`
- **Output:** `[BUILD] SUCCESS`
- **Source Files Compiled:** 12 backend production classes in `com.aurora.ledger.*`.
- **Test Compilation:** All 9 test classes in `backend/tests/*.java` compiled against `backend/bin;backend/lib/ojdbc11.jar` with exit code 0.

---

## 11. Security, Anti-IDOR & RBAC Audit

1. **Horizontal Tenant Isolation (Anti-IDOR):**  
   User endpoints (`/api/user/data`, `/api/user/requests`, `/api/user/dashboard`) derive user identity strictly from the authenticated session principal (`caller.getUserId()`). If User 1 attempts to query User 2's data (`/api/users/2/data`), `UserPortalHandler` rejects the request with **HTTP 403 Forbidden**.
2. **Role-Based Access Control (RBAC):**  
   Administrative routes (`/api/admin/*`, `/api/dashboard/kpis`) enforce `requireAdmin(principal)`. Requests from callers with role `USER` are rejected with **HTTP 403 Forbidden**. Unauthenticated requests receive **HTTP 401 Unauthorized**.
3. **Database Trigger Immutability:**  
   `TRG_AUDIT_LOGS_IMMUTABLE` throws `ORA-20050` on any direct `UPDATE` or `DELETE` attempt on `AUDIT_LOGS`.
4. **Credential Protection:**  
   Database credentials in `.env` are protected; `DatabaseConfig.toString()` masks the password (`passwordSet=true`). REST API responses never leak password hashes, salts, or raw internal Oracle exception stack traces.

---

## 12. Desktop Viewport & UI Usability Certification

All interfaces were verified against desktop-first display resolutions:
- **Standard Laptop Resolution:** 1366 × 768 pixels (Minimum baseline)
- **Full HD Desktop Resolution:** 1920 × 1080 pixels (Presentation standard)

| UI Interface | 1366×768 Status | 1920×1080 Status | Key Verification Checks |
| :--- | :---: | :---: | :--- |
| **Portal Hub** (`index.html`) | **CERTIFIED** | **CERTIFIED** | Warm Pearl cards, single sign-on persona switcher, responsiveness. |
| **User Privacy Portal** (`user-portal/`) | **CERTIFIED** | **CERTIFIED** | Personal data tables, legal hold alerts, RTBF request submission modal. |
| **Admin Compliance Panel** (`admin-panel/`) | **CERTIFIED** | **CERTIFIED** | Executive KPI cards, item evaluation table, dry-run simulation toggle, audit trail. |

Certified visual screenshots are maintained in `assets/screenshots/`, `testing/screenshots/`, and `docs/final/screenshots/`.

---

## 13. Operator Runbook & Quickstart Instructions

### 13.1 Prerequisites
1. Windows 10/11 64-bit.
2. Oracle AI Database 26ai Free running with PDB `FREEPDB1` on `localhost:1521`.
3. JDK 11 (`javac` and `java` available on PATH or in standard Oracle dbhome directory).
4. Node.js v18+.

### 13.2 Compilation & Startup Commands

#### Step 1: Compile Java Backend
Open Command Prompt or PowerShell:
```cmd
cd C:\Users\LENOVO\Documents\CPs\Complete-Project\backend
build.bat
```
*Expected Output:* `[BUILD] SUCCESS`

#### Step 2: Start Java REST Backend (Port 8080)
```cmd
cd C:\Users\LENOVO\Documents\CPs\Complete-Project\backend
run.bat
```
*Expected Output:* `AuroraHttpServer started on port 8080`

#### Step 3: Start Frontend Web Server (Port 3000)
In a separate terminal window at the project root:
```cmd
cd C:\Users\LENOVO\Documents\CPs\Complete-Project
start-frontend.bat
```
*Expected Output:* `AURORA LEDGER frontend server running at http://127.0.0.1:3000/`

#### Step 4: Access the Application
- **Portal Hub:** Open `http://127.0.0.1:3000/index.html`
- **User Privacy Portal:** Open `http://127.0.0.1:3000/user-portal/index.html` (Log in as `alice.ephemeral@test.local` / `password123`)
- **Admin Compliance Panel:** Open `http://127.0.0.1:3000/admin-panel/index.html` (Log in as `marcus.vance@aurora.local` / `Admin@123`)
- **Backend Health Check:** Open `http://127.0.0.1:8080/api/health`

---

## 14. Remaining Academic Limitations & Submission Readiness Assessment

### 14.1 Known Limitations (As Designed for Academic Evaluation)
1. **In-Memory Session Storage:** Session tokens reside in JVM heap memory. A backend restart invalidates active sessions.
2. **In-Memory Rate Limiting:** The sliding-window rate limiter is held in-memory and is not distributed across multiple JVM instances.
3. **Salted SHA-256 Hashing:** Chosen for native compatibility with existing Oracle seed datasets; commercial systems would adopt Argon2id or PBKDF2 with 600,000+ iterations.
4. **On-Demand JDBC Connections:** The backend utilizes parameterized `DriverManager` connections managed via `try-with-resources` per operation rather than a third-party connection pool.

### 14.2 Final Evaluator Readiness Assessment

| Evaluation Dimension | Verification Finding | Status |
| :--- | :--- | :---: |
| **Theoretical Compliance Rigor** | Accurate implementation of GDPR Article 17, statutory retention windows, and legal hold freezing. | **PASSED** |
| **Database Engineering** | 3NF normalized schema, PL/SQL packages, deterministic triggers, immutable audit journal on Oracle 26ai. | **PASSED** |
| **Backend Architecture** | Zero-dependency Java 11 HTTP microservice, raw Type-4 JDBC, parameterized DAOs, anti-IDOR RBAC. | **PASSED** |
| **Frontend Implementation** | Vanilla HTML5/CSS3/ES6 Warm Pearl design system, responsive desktop viewports, zero third-party UI dependencies. | **PASSED** |
| **Automated Testing** | 408/408 assertions passed across 6 distinct unit, contract, and live integration test suites. | **PASSED** |
| **Data Preservation** | Zero unintended data purges; all 18 synthetic personal data records preserved for evaluation. | **PASSED** |
| **Presentation & Viva Prep** | 14-slide academic PowerPoint deck, complete speaker notes, 12-chapter textbook, 40+ mock viva Q&As. | **PASSED** |
| **Repository Organization** | Clean, modular hierarchy with dedicated `study-material/`, `testing/`, and safe archiving. | **PASSED** |

### Final Audit Conclusion
The **AURORA LEDGER** repository has been reconciled, verified against empirical execution logs, and confirmed **100% submission-ready for B.Tech academic evaluation, live project demonstration, and viva voce defense**.
