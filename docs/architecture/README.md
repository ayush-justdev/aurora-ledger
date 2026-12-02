# AURORA LEDGER — System Architecture Specification
## Privacy Compliance & Data Governance Platform

**Document Path:** `docs/architecture/README.md`  
**Target Engine:** Oracle AI Database 26ai Free (`FREEPDB1`) | **Schema:** `AURORA_APP`  
**Backend Runtime:** Java SE 11 (Pure JDK, Type-4 JDBC `ojdbc11.jar`)  
**Frontend Runtime:** Vanilla HTML5 / CSS3 / ES6 (Served via Node.js Gateway)  
**Last Updated:** November 10, 2026

---

## 1. High-Level Tiered Architecture

AURORA LEDGER implements a strictly decoupled, three-tier enterprise architecture:

```
┌────────────────────────────────────────────────────────────────────────┐
│                        PRESENTATION TIER (PORT 3000)                   │
├───────────────────────────────────┬────────────────────────────────────┤
│   USER PORTAL (HTML5/CSS3/JS)     │     ADMIN PANEL (HTML5/CSS3/JS)    │
│  - Personal Data Footprint        │   - Executive Governance KPIs      │
│  - Active Legal Holds Warning     │   - Deletion Requests Queue        │
│  - RTBF Request Submission        │   - Multi-Gate Item Evaluation     │
│  - Item Decision Tracking         │   - Dry-Run Simulation / Live Purge│
│  - Responsive 1366px/1920px Canvas│   - Retention Rules & Legal Holds  │
└─────────────────┬─────────────────┴──────────────────┬─────────────────┘
                  │                                    │
                  │   HTTP/1.1 REST (JSON Payloads)    │
                  ▼                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                      MIDDLEWARE TIER (PORT 8080)                       │
├────────────────────────────────────────────────────────────────────────┤
│  Java SE 11 Lightweight REST Service (com.aurora.ledger.Main)          │
│                                                                        │
│  [1] Security & Auth:                                                  │
│      - Salted SHA-256 Password Verification (PasswordVerifier)         │
│      - In-Memory Session Token Storage (SessionManager, 256-bit)       │
│      - Role-Based Access Control & Anti-IDOR Guards (AuthMiddleware)   │
│      - Sliding-Window Brute Force Rate Limiter (RateLimiter)           │
│                                                                        │
│  [2] HTTP REST Layer:                                                  │
│      - Built-in JDK HttpServer (AuroraHttpServer)                      │
│      - Zero-Dependency JSON Parser & Serializer (SimpleJsonParser)     │
│      - REST Handlers: HealthHandler, AuthHandler, UserPortalHandler,   │
│        AdminPortalHandler                                              │
│                                                                        │
│  [3] Data Access:                                                      │
│      - ConnectionFactory: Direct DriverManager JDBC Connections        │
│      - Parameterized DAOs: UserDao, UserPortalDao, AdminPortalDao      │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    │   TCP/IP Port 1521 (Oracle Net8)
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                   DATABASE COMPLIANCE TIER (PORT 1521)                 │
├────────────────────────────────────────────────────────────────────────┤
│  Oracle AI Database 26ai Free (FREEPDB1) | Schema: AURORA_APP          │
│                                                                        │
│  [1] Relational Storage (8 Core Relational Entities):                  │
│      APP_USERS, DATA_CATEGORIES, USER_DATA, RETENTION_RULES,           │
│      LEGAL_HOLDS, DELETION_REQUESTS, DELETION_REQUEST_ITEMS, AUDIT_LOGS│
│                                                                        │
│  [2] Authoritative Compliance Packages (PL/SQL):                       │
│      - PKG_COMPLIANCE_ENGINE:                                          │
│          * SUBMIT_REQUEST(p_user_id, p_reason, p_request_id OUT)       │
│          * EVALUATE_ITEMS(p_request_id, p_reviewer_id)                 │
│          * EXECUTE_PROCESSING(p_request_id, p_operator_id, p_dry_run) │
│          * IS_ITEM_ON_HOLD(p_data_id) -> NUMBER                        │
│          * IS_RETENTION_EXPIRED(p_data_id) -> NUMBER                   │
│      - PKG_RULE_MANAGER:                                               │
│          * SET_RETENTION_RULE(category, days, active, actor, reason)   │
│          * CREATE_LEGAL_HOLD(user, scope, cat, data, actor, reason)    │
│          * RELEASE_LEGAL_HOLD(hold_id, actor, reason)                  │
│      - PKG_AUDIT:                                                      │
│          * LOG_EVENT(req, action, details, actor, affected, data, rsn) │
│                                                                        │
│  [3] Immutability & Audit Triggers:                                    │
│      - TRG_AUDIT_LOGS_IMMUTABLE (Enforces ORA-20050 on UPDATE/DELETE)  │
│      - TRG_RETENTION_RULES_AUDIT (Audit trail on policy modifications) │
│      - TRG_LEGAL_HOLDS_AUDIT    (Audit trail on legal hold lifecycle)  │
│                                                                        │
│  [4] Analytical Reporting Views:                                       │
│      - VW_COMPLIANCE_AUDIT_TRAIL, VW_DELETION_REQUEST_SUMMARY,         │
│        VW_ITEM_DECISION_REPORT, VW_LEGAL_HOLDS_ACTIVE,                 │
│        VW_USER_DATA_SUMMARY, VW_COMPLIANCE_OVERVIEW                    │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Multi-Gate Request Evaluation Lifecycle

When a user exercises their Right to Erasure, the workflow proceeds through three distinct stages:

```
[1. User Submission]
        │
        ▼
PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST
  - Inserts row into DELETION_REQUESTS (status: 'PENDING')
  - Atomically snapshots active USER_DATA items into DELETION_REQUEST_ITEMS
  - Calculates statutory retention deadlines based on category policies
  - Logs 'REQUEST_RECEIVED' in AUDIT_LOGS
        │
        ▼
[2. Compliance Officer Review]
        │
        ▼
PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS
  - For each snapshotted item:
      ├─ GATE 1: IS_ITEM_ON_HOLD(data_id)
      │    If frozen by user-level, category-level, or item-level hold:
      │    ==> Mark ITEM_STATUS = 'RETAINED' ("Active legal hold supersedes erasure")
      │
      └─ GATE 2: IS_RETENTION_EXPIRED(data_id)
           If retention period has expired:
           ==> Mark ITEM_STATUS = 'APPROVED' ("Retention period expired; eligible")
           If retention period is still active:
           ==> Mark ITEM_STATUS = 'RETAINED' ("Record is within active retention window")
  - Updates DELETION_REQUESTS.REQUEST_STATUS = 'PROCESSING'
  - Logs 'ITEMS_EVALUATED' in AUDIT_LOGS
        │
        ▼
[3. Controlled Execution]
        │
        ▼
PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING
        ├─────────────────────────────────────────────────┐
        ▼ (dryRun = 'TRUE')                               ▼ (dryRun = 'FALSE')
  [DRY-RUN SIMULATION]                              [LIVE SOFT-PURGE]
  - Re-evaluates holds                              - Irreversibly anonymizes USER_DATA:
  - Verifies approved items                             DATA_VALUE = '[PURGED_RTBF_VERIFIED]'
  - Zero personal records altered                       IS_PURGED  = 1, PURGED_AT = SYSTIMESTAMP
  - Request remains 'PROCESSING'                    - Updates DELETION_REQUEST_ITEMS to 'PURGED'
  - Logs 'DRY_RUN_PROCESSED' in AUDIT_LOGS          - Updates DELETION_REQUESTS to 'COMPLETED'
                                                    - Deactivates user account in APP_USERS
                                                    - Logs 'EXECUTION_COMPLETED' in AUDIT_LOGS
```

---

## 3. Database Layer Architecture & Immutability

### 3.1 Relational Schema Integrity
The 8 core tables in `AURORA_APP` enforce relational integrity:
- **Default-on-Null Identities:** Automatic identity columns (`NUMBER GENERATED BY DEFAULT ON NULL AS IDENTITY`).
- **Referential Integrity:** Foreign keys enforce strict referential boundaries with `ON DELETE CASCADE` on request items.
- **Check Constraints:** Enforces allowable values for `USER_ROLE` (`USER`, `ADMIN`), `ACCOUNT_STATUS` (`ACTIVE`, `SUSPENDED`, `DEACTIVATED`), `ITEM_STATUS` (`PENDING`, `APPROVED`, `RETAINED`, `PURGED`), and `HOLD_SCOPE` (`USER_LEVEL`, `CATEGORY_LEVEL`, `ITEM_SPECIFIC`).

### 3.2 Audit Immutability (`TRG_AUDIT_LOGS_IMMUTABLE`)
The compliance audit trail in `AUDIT_LOGS` is protected by a dedicated database trigger:
```sql
CREATE OR REPLACE TRIGGER TRG_AUDIT_LOGS_IMMUTABLE
BEFORE UPDATE OR DELETE ON AUDIT_LOGS
BEGIN
    RAISE_APPLICATION_ERROR(-20050, 'Compliance Audit Trail is immutable. UPDATE and DELETE operations are strictly prohibited.');
END;
```
Any attempt to update, tamper with, or delete an audit log row is rejected at the database engine level with `ORA-20050`.

---

## 4. Middleware Tier & JDBC Integration

### 4.1 Connection Management
- `ConnectionFactory` manages direct, on-demand JDBC connections via `DriverManager` targeting `jdbc:oracle:thin:@localhost:1521/FREEPDB1` with an explicit 3-second login timeout (`DriverManager.setLoginTimeout(3)`).
- **No Connection Pool:** The backend does not implement a connection pool; every database interaction acquires a fresh connection from `DriverManager` and closes it immediately via `try-with-resources`.
- Connections are managed using `try-with-resources` blocks across all DAOs (`UserDao`, `UserPortalDao`, `AdminPortalDao`) to guarantee deterministic closure and prevent connection leakages.
- PreparedStatement queries utilize explicit query timeouts (3 to 10 seconds).

### 4.2 Security & Authentication Flow
1. Client submits credentials via `POST /api/auth/login`.
2. `UserDao` fetches `PASSWORD_HASH` and `PASSWORD_SALT` from `APP_USERS`.
3. `PasswordVerifier` computes `SHA-256(rawPassword + saltHex)` and executes a constant-time comparison via `MessageDigest.isEqual`.
4. `SessionManager` generates a 256-bit cryptographically secure random session token, registers an in-memory session, and returns the token to the client.
5. All subsequent requests send `Authorization: Bearer <token>`, validated by `AuthMiddleware`.
6. Client-supplied actor IDs are strictly ignored; all database actions attribute the actor ID from `AuthPrincipal.getUserId()`.

---

## 5. Presentation Tier & Visual Design

- **Static Serving & API Gateway:** Node.js server (`frontend/server.js`) serves static assets on port 3000 and reverse-proxies `/api/*` to Java backend on port 8080.
- **Design Tokens (Warm Pearl):** CSS rules format presentation across standard laptop (1366×768) and desktop (1920×1080) viewports with centered canvas, auto-fit KPI grids, and horizontally scrollable table containers.
