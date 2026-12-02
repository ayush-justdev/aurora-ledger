# Backend Automated Unit Test Suites
## AURORA LEDGER — Java SE 11 Automated Regression Baseline

This directory contains standalone, zero-dependency automated unit and integration test suites for the AURORA LEDGER backend.

> [!NOTE]  
> **Directory Path Reference:** All backend test classes reside strictly in `backend/tests/`. (The legacy path reference `backend/test/` does not exist on disk).

---

## 1. Test Suites Structure & Coverage

### 1.1 `BackendFoundationTest.java` (Milestone B1 Foundation)
- **Assertion Count:** 27 automated assertions covering:
  - Externalized configuration precedence (Environment variables > Properties files > Safe defaults)
  - Configuration builder and URL generation
  - Credential masking (guaranteeing zero password disclosure)
  - Missing credential validation
  - JSON serialization and character escaping
  - Oracle Type-4 JDBC driver initialization
  - Health check handler JSON structure and live database diagnostic probe

### 1.2 `AuthFoundationTest.java` (Milestone B2 Authentication Foundation)
- **Assertion Count:** 66 automated assertions covering:
  - `PasswordVerifier`: Constant-time byte array comparison against authoritative SHA-256 + salt database hashes
  - `SimpleJsonParser`: Recursive-descent parser, types (strings, numbers, booleans, null, arrays, objects), escape sequences, 64 KB max payload size, 20-level max nesting depth, syntax violation rejection
  - `SessionManager`: Cryptographic token generation via `SecureRandom` (256-bit entropy), SHA-256 token digest indexing, rolling idle timeout (30 min), maximum session lifetime (8 hours), token invalidation (logout)
  - `RateLimiter`: In-memory tracking of failed attempts (5 failures / 5 minutes), automatic lockout, IP-based unblock on success, sliding window expiration
  - `AuthPrincipal` & `AuthMiddleware`: Authenticated identity immutability, role-based access control (`USER` vs `ADMIN`), case-insensitive `Bearer` token extraction
  - CORS Hardening: Configurable origin allowlists, `Vary: Origin`, credentials allow flag, unauthorized origin rejection
  - `AuthHandler`: End-to-end REST request processing for `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`, and preflight `OPTIONS`

### 1.3 `UserPortalIntegrationTest.java` (Milestone B3 User Portal Operations)
- **Assertion Count:** 48 automated assertions covering:
  - Personal data retrieval (`GET /api/user/data` and `/api/users/{userId}/data`) with retention periods and statutory basis
  - Strict server-side identity isolation (preventing cross-user footprint snooping via 403 Forbidden)
  - Right to Erasure request submission (`POST /api/requests` & `/api/user/requests`) invoking `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST`
  - Deletion request history with item status breakdown (`GET /api/user/requests` and `/api/users/{userId}/requests`)
  - PL/SQL error code mappings: `ORA-20014` (409 Conflict), `ORA-20015` (422 Unprocessable Entity), `ORA-20013` (400 Bad Request)
  - Method Not Allowed (405) and generic database failure handling (500 without stack leakage)

### 1.4 `AdminPanelIntegrationTest.java` (Milestone B4 & B5.1 Admin Operations & Alignment)
- **Assertion Count:** 200 automated assertions covering:
  - Strict RBAC and authentication guard (401 unauthenticated, 403 USER, 200 ADMIN) across all admin endpoints
  - Authoritative actor ID derivation (`caller.getUserId()`) immune to client parameter spoofing
  - Executive Governance KPIs aggregation (`GET /api/admin/kpis` & alias `GET /api/dashboard/kpis`)
  - Deletion requests global directory (`GET /api/admin/requests` & alias `GET /api/requests`)
  - Request inspection with snapshotted items (`GET /api/admin/requests/{id}` & alias `GET /api/requests/{id}`)
  - Multi-gate item evaluation invoking `PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS`
  - Dry-run simulation vs. live soft-purge execution controls with strict default-safe simulation (`dryRun: true`)
  - Statutory retention rules management (`GET /api/admin/retention-rules` & `PUT /{categoryCode}`, aliases under `/api/rules`)
  - Legal holds governance lifecycle (creation validation across scopes, release, aliases under `/api/holds`)
  - Immutable compliance audit trail querying (`GET /api/admin/audit-logs` & alias `GET /api/audit`)
  - Users directory lookup (`GET /api/admin/users` & alias `GET /api/users`) with absolute credential non-leakage guarantee
  - **Milestone B5.1 Alignment Gaps (36 assertions):**
    - GAP-1: Admin user data inspection (`GET /api/admin/user-data?userId={id}`) with RBAC and input validation
    - GAP-2: Dual key compatibility for legal holds (`scope` / `holdScope` and `reason` / `holdReason`)
    - GAP-3: SQL-level query filtering on deletion requests (`GET /api/admin/requests?userId={id}`)
  - Oracle error code mappings: `ORA-20019`/`20029` (404), `ORA-20020` (409), `ORA-20030` (409), `ORA-20041` (400), `ORA-20042` (404), `ORA-20058` (404), `ORA-20059` (409), `ORA-20048` (422)
  - HTTP Method Not Allowed (405) protections across all administrative endpoints

### 1.5 `test_start_backend_offline.ps1` (Backend Launcher Security & AST Suite)
- **Assertion Count:** 48 automated assertions covering:
  - PowerShell AST syntax parsing (0 errors)
  - Password complexity, charset validation, and boundary enforcement
  - Injection character rejection (quotes, semicolons, control sequences)
  - Zero-trimming compliance and secure memory cleanup (`SecureString.Dispose()`, BSTR zero-freeing)
  - Process-scoped environment variable restoration and execution flow order

### 1.6 `test_startup_lifecycle.bat` (Automated System Lifecycle Integration)
- Automates port verification, clean startup via `START_AURORA_LEDGER.bat`, readiness confirmation, and safe termination via `STOP_AURORA_LEDGER.bat`.

### 1.7 Read-Only Audits and Diagnostics
- **`DatabasePreservationAudit.java`:** Audits pre- and post-test table row counts across `AURORA_APP` and `CP_PROJECT`, confirming target column data preservation (`IS_PURGED = 0`).
- **`EvidenceReconciliationAudit.java`:** Validates artifact integrity, screenshot references, and canonical paths.
- **`LiveJdbcTest.java`:** Non-mutating read-only probe (`SELECT 1 FROM DUAL`) verifying Oracle connectivity and version banner.

---

## 2. Compilation and Execution

### Running All Suites via Oracle JDK 11

```powershell
# In PowerShell from the backend directory:
$javac = "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\javac.exe"
$java  = "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe"

# 1. Compile backend classes:
.\build.bat

# 2. Compile all 4 test suites:
& $javac -encoding UTF-8 -cp "bin;lib\ojdbc11.jar" -d "bin" tests\BackendFoundationTest.java tests\AuthFoundationTest.java tests\UserPortalIntegrationTest.java tests\AdminPanelIntegrationTest.java

# 3. Execute Milestone B1 Foundation Suite (27/27)
& $java -cp "bin;lib\ojdbc11.jar" com.aurora.ledger.BackendFoundationTest

# 4. Execute Milestone B2 Authentication Suite (66/66)
& $java -cp "bin;lib\ojdbc11.jar" com.aurora.ledger.AuthFoundationTest

# 5. Execute Milestone B3 User Portal Suite (48/48)
& $java -cp "bin;lib\ojdbc11.jar" com.aurora.ledger.UserPortalIntegrationTest

# 6. Execute Milestone B4/B5.1 Admin Operations Suite (200/200)
& $java -cp "bin;lib\ojdbc11.jar" com.aurora.ledger.AdminPanelIntegrationTest
```

---

## 3. Regression Baseline Summary

```
======================================================================
AURORA LEDGER — COMPREHENSIVE AUTOMATED TEST RUNNER
======================================================================
Running com.aurora.ledger.test.BackendFoundationTest...
Tests run: 27, Failures: 0, Errors: 0

Running com.aurora.ledger.test.AuthFoundationTest...
Tests run: 66, Failures: 0, Errors: 0

Running com.aurora.ledger.test.UserPortalIntegrationTest...
Tests run: 48, Failures: 0, Errors: 0

Running com.aurora.ledger.test.AdminPanelIntegrationTest...
Tests run: 200, Failures: 0, Errors: 0

======================================================================
FINAL AUTOMATED REGRESSION SUMMARY
======================================================================
  Total Tests Run: 341
  Failures:        0
  Errors:          0
  Pass Rate:       100.0%
======================================================================
```
