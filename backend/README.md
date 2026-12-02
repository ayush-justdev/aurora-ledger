# AURORA LEDGER — Java REST Backend Service
## Automated Right to Be Forgotten Compliance Engine

---

## 1. Overview & Architecture

The **AURORA LEDGER** backend is an ultra-lightweight, zero-external-dependency Java REST microservice. It provides the integration bridge between client-side interfaces (User Portal and Compliance Admin Panel) and the authoritative Oracle AI Database 26ai Free compliance engine.

### Key Architectural Characteristics
- **Pure Java SE Runtime:** Built exclusively using standard JDK 11+ libraries (`com.sun.net.httpserver.HttpServer`, standard `java.sql`, `java.net`).
- **Zero Bloat / No Heavy Frameworks:** Operates without Spring Boot, Tomcat, or third-party JSON libraries, ensuring instant cold-starts (< 300 ms), minimal memory footprint (< 30 MB heap), and direct code traceability.
- **Official Oracle Type-4 JDBC & Direct Connection Lifecycle:** Directly interfaces with Oracle via the official Type-4 driver `ojdbc11.jar` over TCP port 1521. `ConnectionFactory` uses `DriverManager.getConnection(...)` with an explicit 3-second login timeout. Database interactions are scoped within `try-with-resources` blocks for immediate, deterministic closure. The backend does not implement a connection pool; connection pooling (e.g. HikariCP or Oracle UCP) is designated as future scope.
- **Externalized Configuration:** Supports flexible runtime configuration via environment variables and optional property files with zero hardcoded credentials.
- **In-Memory Session & Rate Limiting Engine:** Sessions and sliding-window brute-force protections are managed in memory via `SessionManager` and `RateLimiter`.

---

## 2. Directory Structure

```text
backend/
├── build.bat                                  # Automated batch build script for Windows (javac)
├── run.bat                                    # Automated execution script for Windows (java)
├── README.md                                  # Backend documentation and developer guide
├── lib/
│   └── ojdbc11.jar                            # Official Oracle JDBC Driver (23.26.3.0.0)
├── bin/                                       # Compiled bytecode (.class files)
├── src/
│   └── com/aurora/ledger/
│       ├── Main.java                          # Service entrypoint and shutdown lifecycle
│       ├── auth/
│       │   ├── AuthPrincipal.java             # Immutable authenticated principal identity
│       │   ├── AuthMiddleware.java            # Bearer token verification & RBAC guard
│       │   ├── PasswordVerifier.java          # Constant-time SHA-256 + salt verification
│       │   ├── RateLimiter.java               # Sliding-window brute force protection
│       │   └── SessionManager.java            # In-memory session store & token digest index
│       ├── config/
│       │   └── DatabaseConfig.java            # Externalized configuration & CORS allowlist
│       ├── dao/
│       │   ├── UserDao.java                   # Parameterized JDBC identity repository
│       │   ├── UserPortalDao.java             # Parameterized personal data & deletion request DAO
│       │   └── AdminPortalDao.java            # Parameterized admin operations & compliance DAO
│       ├── db/
│       │   └── ConnectionFactory.java         # JDBC connection manager & diagnostic probe
│       └── http/
│           ├── AuroraHttpServer.java          # Built-in JDK HttpServer wrapper & routing
│           ├── JsonUtil.java                  # Zero-dependency JSON serializer helper
│           ├── SimpleJsonParser.java          # Zero-dependency recursive-descent JSON parser
│           └── handler/
│               ├── HealthHandler.java         # GET /api/health controller
│               ├── AuthHandler.java           # Authentication controller (login, logout, me)
│               ├── UserPortalHandler.java     # User Portal controller (data, requests)
│               └── AdminPortalHandler.java    # Admin Portal controller (KPIs, requests, rules, holds, audit)
└── tests/
    ├── BackendFoundationTest.java             # B1 foundation test suite (27/27 assertions)
    ├── AuthFoundationTest.java                # B2 authentication test suite (66/66 assertions)
    ├── UserPortalIntegrationTest.java         # B3 user portal test suite (48/48 assertions)
    ├── AdminPanelIntegrationTest.java         # B4/B5.1 admin operations test suite (200/200 assertions)
    └── README.md                              # Backend testing guide
```

---

## 3. Runtime & Prerequisites

- **Java Development Kit:** JDK 11 LTS or higher (verified with Oracle Database Home JDK 11.0.32 LTS at `C:\app\LENOVO\product\26ai\dbhomeFree\jdk`).
- **Database Driver:** `lib/ojdbc11.jar` (bundled, version 23.26.3.0.0).
- **Database Engine:** Oracle AI Database 26ai Free / 23ai Free (`FREEPDB1`).

---

## 4. Configuration Reference

The service reads configuration with the following precedence:
1. **Environment Variables** (highest priority)
2. **Optional Properties File** (`config.properties` or `db.properties` in current or backend directory)
3. **Built-in Safe Defaults** (lowest priority)

| Environment Variable | Alternate Variable | Default Value | Description |
| :--- | :--- | :--- | :--- |
| `SERVER_PORT` | `PORT` | `8080` | TCP port for HTTP REST service |
| `DB_URL` | `AURORA_DB_URL` | *(constructed)* | Full custom JDBC connection string |
| `DB_HOST` | `AURORA_DB_HOST` | `localhost` | Oracle Database host address |
| `DB_PORT` | `AURORA_DB_PORT` | `1521` | Oracle Net (TNS) listener port |
| `DB_SERVICE` | `AURORA_DB_SERVICE` | `FREEPDB1` | Target Pluggable Database (PDB) |
| `DB_USER` | `AURORA_DB_USER` | `AURORA_APP` | Application schema owner username |
| `DB_PASSWORD` | `AURORA_DB_PASSWORD`| *(empty)* | Application schema user password |
| `AURORA_CORS_ORIGINS` | `CORS_ORIGINS` | `http://localhost:3000,http://localhost:8080,http://127.0.0.1:3000,http://127.0.0.1:8080,null` | Allowed CORS origins |

---

## 5. Build and Execution Instructions

### Windows Quick-Start Scripts

1. **Compile Backend:**
   ```cmd
   cd backend
   build.bat
   ```

2. **Launch Backend Service:**
   ```cmd
   cd backend
   run.bat
   ```

### Manual Compilation & Execution (via Oracle Home JDK)

```cmd
:: 1. Compile
"C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\javac.exe" -encoding UTF-8 -cp "lib\ojdbc11.jar" -d "bin" src\com\aurora\ledger\Main.java src\com\aurora\ledger\auth\*.java src\com\aurora\ledger\config\*.java src\com\aurora\ledger\dao\*.java src\com\aurora\ledger\db\*.java src\com\aurora\ledger\http\*.java src\com\aurora\ledger\http\handler\*.java

:: 2. Run
"C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe" -cp "bin;lib\ojdbc11.jar" com.aurora.ledger.Main
```

---

## 6. REST API Endpoints & Route Reference

### 6.1 System Health: `GET /api/health`
- **Method:** `GET`, `OPTIONS`
- **Authentication:** Public
- **Description:** Verifies Java runtime health and probes live Oracle database connectivity using `SELECT 1 FROM DUAL`.

### 6.2 Authentication Login: `POST /api/auth/login`
- **Method:** `POST`, `OPTIONS`
- **Authentication:** Public
- **Payload:** `{"email": "abhishek.jadhav@test.local", "password": "password123"}`
- **Security:** Verifies salted SHA-256 hash (`password + saltHex`) against `APP_USERS`. Issues 256-bit opaque session token.

### 6.3 Authentication Logout: `POST /api/auth/logout`
- **Method:** `POST`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>`
- **Description:** Invalidates the caller's server-side session token in `SessionManager`.

### 6.4 Identity Verification: `GET /api/auth/me`
- **Method:** `GET`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>`
- **Description:** Returns the authenticated principal without exposing passwords, hashes, or salts.

### 6.5 User Personal Data: `GET /api/user/data` (alias `GET /api/users/{userId}/data`)
- **Method:** `GET`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (Owner role required)
- **Description:** Retrieves all personal data records for the authenticated user from `USER_DATA`, enriched with retention periods and legal basis. Anti-IDOR guards prevent accessing another user's footprint (`403 Forbidden`).

### 6.6 Submit Erasure Request: `POST /api/requests` (alias `POST /api/user/requests`)
- **Method:** `POST`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (Owner role required)
- **Payload:** `{"reason": "Exercising GDPR Article 17 Right to Erasure"}`
- **Description:** Submits a formal deletion request for the authenticated caller via `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST`. Enforces duplicate request protection (`409 Conflict` if active request exists).

### 6.7 User Request History: `GET /api/user/requests` (alias `GET /api/users/{userId}/requests`)
- **Method:** `GET`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (Owner role required)
- **Description:** Returns submission history for the authenticated user from `DELETION_REQUESTS` with aggregate counts (`totalItems`, `approvedItems`, `retainedItems`, `purgedItems`, `pendingItems`).

### 6.8 Governance KPIs: `GET /api/admin/kpis` (alias `/api/dashboard/kpis`)
- **Method:** `GET`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Description:** Aggregates platform-wide compliance metrics (`totalRequests`, `totalItems`, `approvedItems`, `retainedItems`, `purgedItems`, `activeHolds`).

### 6.9 Administrative Request Directory: `GET /api/admin/requests`
- **Method:** `GET`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Query Parameter:** `?userId={id}` (optional SQL-level filter for specific user)
- **Description:** Retrieves deletion requests from `VW_DELETION_REQUEST_SUMMARY`, optionally filtered by target user.

### 6.10 Request Detail & Snapshots: `GET /api/admin/requests/{id}`
- **Method:** `GET`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Description:** Returns the master request header and individual snapshotted data items with current evaluation decisions.

### 6.11 Admin User Data Inspection: `GET /api/admin/user-data?userId={id}`
- **Method:** `GET`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Description:** Allows compliance officers to inspect the personal data records of any specific user (`userId`).

### 6.12 Multi-Gate Evaluation: `POST /api/admin/requests/{id}/evaluate`
- **Method:** `POST`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Description:** Invokes `PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS` to evaluate items against active legal holds and category retention rules.

### 6.13 Controlled Processing: `POST /api/admin/requests/{id}/process`
- **Method:** `POST`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Payload:** `{"dryRun": true}` (default: simulation) or `{"dryRun": false}` (live soft-purge)
- **Description:** Invokes `PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING`. Defaults safely to simulation unless explicitly set to false.

### 6.14 Statutory Retention Rules: `GET /api/admin/retention-rules` & `PUT /{categoryCode}`
- **Method:** `GET`, `PUT`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Payload:** `{"retentionDays": 365, "isActive": 1, "updateReason": "Policy calibration"}`
- **Description:** Inspects and updates statutory retention days via `PKG_RULE_MANAGER.SET_RETENTION_RULE`.

### 6.15 Legal Holds Governance: `GET /api/admin/legal-holds`, `POST`, `POST /{id}/release`
- **Method:** `GET`, `POST`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Payload:** Supports dual keys: `scope` / `holdScope` (`USER_LEVEL`, `CATEGORY_LEVEL`, `ITEM_LEVEL`) and `reason` / `holdReason`.
- **Description:** Manages judicial/investigative freezes across users, categories, or items via `PKG_RULE_MANAGER`.

### 6.16 Immutable Audit Trail: `GET /api/admin/audit-logs`
- **Method:** `GET`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Query Parameter:** `?limit=25`
- **Description:** Queries tamper-evident compliance audit trail from `VW_COMPLIANCE_AUDIT_TRAIL`.

### 6.17 Users Directory: `GET /api/admin/users`
- **Method:** `GET`, `OPTIONS`
- **Authentication:** `Authorization: Bearer <token>` (ADMIN role required)
- **Description:** Returns registered users with role and status. Strict credential non-disclosure guarantees passwords and hashes are never exposed.

---

## 7. Automated Test Execution

The backend includes a zero-dependency test framework exercising all layers:

```powershell
# Compile all 4 test suites:
& "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\javac.exe" -encoding UTF-8 -cp "bin;lib/ojdbc11.jar" -d "bin" tests/BackendFoundationTest.java tests/AuthFoundationTest.java tests/UserPortalIntegrationTest.java tests/AdminPanelIntegrationTest.java

# Run Milestone B1 Foundation Suite (27/27 assertions)
& "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe" -cp "bin;lib/ojdbc11.jar" com.aurora.ledger.BackendFoundationTest

# Run Milestone B2 Authentication Suite (66/66 assertions)
& "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe" -cp "bin;lib/ojdbc11.jar" com.aurora.ledger.AuthFoundationTest

# Run Milestone B3 User Portal Suite (48/48 assertions)
& "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe" -cp "bin;lib/ojdbc11.jar" com.aurora.ledger.UserPortalIntegrationTest

# Run Milestone B4 & B5.1 Admin Panel Suite (200/200 assertions)
& "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe" -cp "bin;lib/ojdbc11.jar" com.aurora.ledger.AdminPanelIntegrationTest
```

**Total Backend Test Baseline:** **341 / 341 assertions passing (100% pass rate)**.

---

## 8. Deployment Limitations & Production Notes

1. **In-Memory Session Lifecycle:** Active sessions are held in `SessionManager` memory. A backend process restart invalidates all active sessions. In production deployments, sessions should be backed by an external distributed session store (e.g. Redis) or signed JWTs.
2. **In-Memory Rate Limiting:** The sliding-window rate limiter tracks failed logins per IP address in JVM memory. It does not synchronize state across multi-instance clusters.
3. **Password Hashing:** Implemented with salted SHA-256 for binary compatibility with Oracle synthetic seed data. In commercial deployments, migrating to Argon2id or PBKDF2WithHmacSHA256 (600,000+ iterations) is strongly recommended.
4. **Direct JDBC Connection Model:** Every database request establishes an on-demand connection via `DriverManager` with a 3-second login timeout and immediate closure via `try-with-resources`. Connection pooling is not implemented in this phase.
