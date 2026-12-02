# Frontend Automated Test Suites & Integration Runners
## AURORA LEDGER — Web Frontend Test Harness

This directory contains automated contract tests, smoke tests, and scenario runners for the AURORA LEDGER web interface.

---

## 1. Test Suites Structure & Responsibilities

### 1.1 `test_auth_contract.js` (Authentication Contract Suite)
- **Assertion Count:** 50 automated assertions.
- **Execution:** `node frontend/tests/test_auth_contract.js`
- **Safety:** **100% Offline / Non-Mutating**.
- **Coverage:**
  1. Java backend source contract verification (route registrations, JSON field names, bearer prefix, RBAC guards).
  2. Frontend adapter initialization and mock mode switching.
  3. Live login request/response handling (64-char hex session token, localStorage persistence, `Bearer` authorization headers).
  4. Bearer token injection on subsequent requests (`/api/user/data`).
  5. Session identity validation via `/api/auth/me`.
  6. Logout and session invalidation.
  7. Error handling (HTTP 401, 403, network errors).
  8. Deletion request submission payload contract.
  9. Automatic 401 session expiration self-healing and token refresh.

### 1.2 `test_live_server_smoke.ps1` (Live Server Smoke Test)
- **Execution:** `powershell -NoProfile -ExecutionPolicy Bypass -File frontend/tests/test_live_server_smoke.ps1`
- **Safety:** **Read-Only Probe**.
- **Coverage:** Spawns backend on port 8080 and frontend on port 3000 in background, verifies `/api/health` and `/index.html`, and terminates cleanly.

### 1.3 `test_all_scenarios.js` (End-to-End Workflow Scenarios)
- **Execution:** Used during full staging integration.
- **Safety Warning:** **MUTATING TEST**. Submits live deletion requests. Prohibited during audit and read-only verification.

### 1.4 `run_integration.ps1` (Automated Integration Runner)
- **Execution:** Orchestrates server startup, runs `test_all_scenarios.js`, and shuts down servers.
- **Safety Warning:** Contains live mutation workflows.
