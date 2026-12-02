# AURORA LEDGER — BACKEND ARCHITECTURE SPECIFICATION
## Lightweight Java 11 REST Middleware & Oracle Database Integration

**Project Identity:** Automated Right to Be Forgotten Compliance Engine (**AURORA LEDGER**)  
**Subtitle:** Privacy Compliance & Data Governance Platform  
**Academic Reference:** B.Tech Major Project | Department of Computer Engineering | Vishwakarma Institute of Technology (VIT), Pune  
**Target Engine:** Oracle AI Database 26ai Free (`FREEPDB1`) | **Schema:** `AURORA_APP`  
**Backend Runtime:** Java SE 11 LTS (Built-in `HttpServer`, Type-4 JDBC `ojdbc11.jar`)  
**Date:** 2026-11-05  
**Author:** Antigravity Autonomous Engineering Agent  
**Status:** `ACTIVE DESIGN SPECIFICATION`

---

### 1. Executive Summary & Philosophy

AURORA LEDGER implements an authoritative privacy governance engine for GDPR Article 17 ("Right to Be Forgotten"). The backend middleware functions as the secure, stateless communication bridge connecting the web frontends (User Portal and Compliance Admin Panel) to the authoritative Oracle AI Database 26ai Free instance.

#### Core Architectural Philosophy:
1. **Zero External Framework Bloat:** Developed strictly using the Java SE 11 Standard Library. No Spring Boot, no Jakarta EE, no Tomcat container, no Hibernate ORM, and no Maven/Gradle build bloat.
2. **Instant Startup & Low Resource Footprint:** Cold start time is under 300 milliseconds; heap memory usage is under 30 megabytes.
3. **Pure Type-4 JDBC:** Communicates with Oracle AI Database 26ai Free over TCP port 1521 using the official Oracle JDBC driver (`backend/lib/ojdbc11.jar`).
4. **Database as Authoritative Source of Truth:** Business compliance logic, retention evaluations, and immutable auditing are enforced at the database layer (via `PKG_COMPLIANCE_ENGINE`, `PKG_RULE_MANAGER`, and triggers). The Java layer handles protocol translation, HTTP routing, JSON marshaling, and session authentication.
5. **Academic Clarity:** Every class, method, and SQL interaction is transparent, maintainable, and directly explainable during capstone project viva examinations.

---

### 2. High-Level System Architecture

```text
┌──────────────────────────────────────────────────────────────────────────────┐
│                           WEB PRESENTATION LAYER                             │
│       User Portal (Vanilla HTML/CSS/JS)   |   Admin Panel (Vanilla JS)       │
└──────────────────────────────────────┬───────────────────────────────────────┘
                                       │ HTTP / JSON (REST over TCP :8080)
                                       ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                    AURORA LEDGER JAVA 11 REST MIDDLEWARE                     │
│                                                                              │
│  ┌────────────────────────────────────────────────────────────────────────┐  │
│  │ 1. Server Layer (com.aurora.ledger.server)                            │  │
│  │    - AuroraHttpServer (com.sun.net.httpserver.HttpServer)              │  │
│  │    - ThreadPoolExecutor (8 worker threads)                             │  │
│  │    - CORS & Standard Security Headers (nosniff, frame-options)         │  │
│  └───────────────────────────────────┬────────────────────────────────────┘  │
│                                      │ Dispatches HttpExchange               │
│                                      ▼                                       │
│  ┌────────────────────────────────────────────────────────────────────────┐  │
│  │ 2. Routes & Handlers Layer (com.aurora.ledger.routes)                  │  │
│  │    - HealthHandler       (/api/health)                                 │  │
│  │    - AuthHandler         (/api/auth/*)                                 │  │
│  │    - UserHandler         (/api/user/*)                                 │  │
│  │    - AdminHandler        (/api/admin/*)                                │  │
│  │    - RequestErrorHandler (404, 405, 500 fallback)                      │  │
│  └──────────────────┬─────────────────────────────────┬───────────────────┘  │
│                     │ Authenticates / Calls           │                      │
│                     ▼                                 ▼                      │
│  ┌─────────────────────────────────────┐  ┌───────────────────────────────┐  │
│  │ 3. Services Layer                   │  │ 7. Utilities Layer            │  │
│  │    (com.aurora.ledger.services)     │  │    (com.aurora.ledger.utils)  │  │
│  │    - AuthService                    │  │    - JsonUtil (zero-dep JSON) │  │
│  │    - ComplianceService              │  │    - SecurityUtil (PBKDF2/    │  │
│  │    - RetentionService               │  │      Session Tokens)          │  │
│  │    - UserDataService                │  │    - ValidationUtil           │  │
│  └──────────────────┬──────────────────┘  └───────────────────────────────┘  │
│                     │ Domain Calls                                           │
│                     ▼                                                        │
│  ┌─────────────────────────────────────┐  ┌───────────────────────────────┐  │
│  │ 4. Repositories Layer (DAO)         │  │ 6. Models Layer               │  │
│  │    (com.aurora.ledger.repositories) │  │    (com.aurora.ledger.models) │  │
│  │    - UserRepository                 │  │    - User / SessionContext    │  │
│  │    - DeletionRequestRepository      │  │    - UserDataItem             │  │
│  │    - RetentionRuleRepository        │  │    - DeletionRequest / Item   │  │
│  │    - LegalHoldRepository            │  │    - RetentionRule / Hold     │  │
│  │    - AuditLogRepository             │  │    - AuditLogEntry            │  │
│  └──────────────────┬──────────────────┘  └───────────────────────────────┘  │
│                     │ JDBC SQL & PL/SQL Calls                                │
│                     ▼                                                        │
│  ┌────────────────────────────────────────────────────────────────────────┐  │
│  │ 5. Database Connection Layer (com.aurora.ledger.database / config)     │  │
│  │    - DatabaseConfig (Reads AURORA_DB_URL, USER, PASSWORD, PORT)       │  │
│  │    - ConnectionFactory (Loads oracle.jdbc.OracleDriver via JDBC)       │  │
│  │    - Try-with-resources connection lifecycle & diagnostic probes       │  │
│  └───────────────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────────────┼───────────────────────────────────────┘
                                       │ Oracle Net / TNS Protocol (Port 1521)
                                       ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                    ORACLE AI DATABASE 26ai FREE (FREEPDB1)                   │
│                                                                              │
│  Schema: AURORA_APP                                                          │
│  - Storage Layer: 8 Tables (APP_USERS, USER_DATA, RETENTION_RULES, etc.)     │
│  - Reporting Views: 6 Views (VW_USER_DATA_SUMMARY, VW_COMPLIANCE_AUDIT_TRAIL)│
│  - PL/SQL Packages: PKG_COMPLIANCE_ENGINE, PKG_RULE_MANAGER, PKG_AUDIT      │
│  - Immutability Triggers: TRG_AUDIT_LOGS_IMMUTABLE (ORA-20050)              │
│                                                                              │
│  Preserved Legacy Schema: CP_PROJECT (102 records, strictly isolated)       │
└──────────────────────────────────────────────────────────────────────────────┘
```

---

### 3. Layered Package Responsibilities

The Java backend code is organized into 8 modular packages under `com.aurora.ledger`:

| Package | Name | Primary Responsibilities |
| :--- | :--- | :--- |
| `config` | `com.aurora.ledger.config` | External configuration loading from environment variables (`AURORA_DB_URL`, `AURORA_DB_USER`, `AURORA_DB_PASSWORD`, `AURORA_SERVER_PORT`) with safe `.env` fallback. Masks sensitive credentials from string output. |
| `database` | `com.aurora.ledger.database` | JDBC driver registration (`oracle.jdbc.OracleDriver`), connection acquisition via `DriverManager`, try-with-resources lifecycle management, connection health diagnostic probing. |
| `server` | `com.aurora.ledger.server` | Lifecycle management of `com.sun.net.httpserver.HttpServer`. Configures thread pooling (`ThreadPoolExecutor`), context route dispatching, CORS headers, and graceful shutdown hooks. |
| `routes` | `com.aurora.ledger.routes` | HTTP endpoint handlers implementing `com.sun.net.httpserver.HttpHandler`. Validates HTTP methods, parses URL query parameters, unmarshals JSON payloads, invokes service layer, and writes JSON HTTP responses. |
| `services` | `com.aurora.ledger.services` | High-level business orchestration. Manages authentication sessions, enforces RBAC authorization checks, coordinates repository calls, and prevents unauthorized cross-user data tampering. |
| `repositories`| `com.aurora.ledger.repositories`| Data Access Objects (DAOs). Prepares SQL statements (`PreparedStatement`, `CallableStatement`), maps Oracle `ResultSet` rows to domain models, and calls database stored procedures (`PKG_COMPLIANCE_ENGINE`). |
| `models` | `com.aurora.ledger.models` | Plain Old Java Objects (POJOs) representing domain entities: `User`, `UserDataItem`, `DeletionRequest`, `DeletionRequestItem`, `RetentionRule`, `LegalHold`, `AuditLogEntry`, and `SessionContext`. |
| `utils` | `com.aurora.ledger.utils` | Lightweight helper classes: zero-dependency JSON serialization and escaping (`JsonUtil`), PBKDF2 password hashing and secure token generation (`SecurityUtil`), and HTTP parameter validation (`ValidationUtil`). |

---

### 4. Authentication & Authorization Strategy

Security is designed around the principle of **Accountable by Design**:

#### 4.1 Authentication Mechanism
- **Credentials:** Users and administrators authenticate using `EMAIL` and `PASSWORD`.
- **Password Verification:** Passwords stored in `APP_USERS` use PBKDF2 with HMAC-SHA256 (65,536 iterations) or SHA-256 with cryptographic salt.
- **Session Tokens:** Upon successful login, the server generates a cryptographically secure 256-bit hexadecimal session token (`SecureRandom`).
- **Session Store:** In-memory session cache mapping token $\rightarrow$ `SessionContext(userId, email, fullName, role, expiresAt)`. Sessions automatically expire after 4 hours of inactivity.
- **Header Format:** Authenticated requests pass the session token in the `Authorization` HTTP header:
  ```http
  Authorization: Bearer <session_token>
  ```

#### 4.2 Role-Based Access Control (RBAC)
Two distinct roles exist in `APP_USERS`:
1. **`USER`:** Permitted only on `/api/user/*` and `/api/auth/*` routes.
2. **`ADMIN`:** Permitted on `/api/admin/*`, `/api/user/*`, and `/api/auth/*` routes.

#### 4.3 Strict User-Data Isolation (Horizontal Privilege Escalation Prevention)
- **Vulnerability Addressed:** In poorly architected APIs, a user logged in as User #1 can fetch User #2's data simply by sending `GET /api/user/data?userId=2`.
- **Enforcement Rule:** All user-facing endpoints extract the target `USER_ID` **strictly from the authenticated `SessionContext`**, completely ignoring any `userId` passed in URL parameters, query strings, or JSON request bodies.
- **Tampering Detection:** If a user explicitly attempts to provide a `userId` in a request body that does not match their session ID, the service immediately aborts with `HTTP 403 Forbidden` and logs a security alert.

---

### 5. Error Handling & Security Headers

#### 5.1 Centralized JSON Error Format
All errors follow a uniform, predictable JSON envelope:

```json
{
  "error": "Short Error Descriptor",
  "message": "Human-readable explanation of why the request failed.",
  "status": 400,
  "timestamp": "2026-11-05T15:00:00Z"
}
```

#### 5.2 Sanitization Rules (Zero Secret Leakage)
1. **No Stack Traces:** Java exception stack traces are logged exclusively to the server console; they are **never** returned in HTTP responses.
2. **No Database Password Leakage:** JDBC connection strings and passwords are never included in error messages or logs.
3. **No Internal Path Exposure:** Local filesystem directories (`C:\app\...`, `C:\Users\...`) are stripped from client responses.
4. **Sanitized Oracle Errors:** Low-level Oracle errors (e.g. `ORA-00001`, `ORA-02292`) are translated by repositories into meaningful compliance messages before being sent to the client.

#### 5.3 Cross-Origin Resource Sharing (CORS) & Browser Security Headers
To support local development with frontend files served from separate ports or the filesystem:
```http
Access-Control-Allow-Origin: *
Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS
Access-Control-Allow-Headers: Content-Type, Authorization, X-Requested-With
Access-Control-Max-Age: 86400
X-Content-Type-Options: nosniff
X-Frame-Options: DENY
```

---

### 6. Mapping Architecture to Java Standard Library

| Capability | Standard Library Solution (Java 11) | Reason for Selection |
| :--- | :--- | :--- |
| **HTTP Server** | `com.sun.net.httpserver.HttpServer` | Built directly into JDK; zero dependencies; reliable socket handling. |
| **Concurrency** | `java.util.concurrent.Executors.newFixedThreadPool(8)` | Lightweight thread pooling for non-blocking multi-client support. |
| **Database I/O** | `java.sql.DriverManager`, `Connection`, `PreparedStatement` | Standard JDBC API; native compatibility with `ojdbc11.jar`. |
| **JSON Serialization** | Custom `JsonUtil` | Fast string-buffer builder with full character escaping; avoids Jackson/Gson bloat. |
| **Cryptography** | `java.security.SecureRandom`, `javax.crypto.SecretKeyFactory` | Hardware-backed random generation and PBKDF2 key derivation. |
| **Time Handling** | `java.time.Instant`, `java.time.LocalDateTime` | Modern Java date-time API with ISO-8601 UTC formatting. |

---

### 7. Task 3A Implementation Scope

In accordance with Task 3A requirements:
- Establish the configuration loader (`DatabaseConfig`).
- Establish the JDBC connection manager (`ConnectionFactory`).
- Establish the HTTP server harness (`AuroraHttpServer`).
- Implement the verified health check endpoint (`GET /api/health`).
- Verify live Oracle connectivity via `SELECT 1 FROM DUAL`.
- Author architecture and API contract documentation.
- **Stop after Task 3A** before building remaining business endpoints.
