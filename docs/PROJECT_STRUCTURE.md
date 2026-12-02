# AURORA LEDGER — Project Structure & Architecture Guide

**Project Name:** AURORA LEDGER — Automated Right to Be Forgotten Compliance Engine  
**Project Workspace:** `C:\Users\LENOVO\Documents\CPs\Complete-Project`  
**Architecture Model:** Clean 3-Tier Enterprise Privacy Governance Architecture (Oracle 26ai Free + Java SE 11 REST Middleware + Vanilla Web Frontend)  
**Status:** Post-Cleanup Organization & Verified Baseline  

---

## 1. High-Level Architectural Layout

The AURORA LEDGER repository is organized strictly by **architectural responsibility** rather than file extension. The repository maintains a clean 6-tier root structure:

```text
Complete-Project/
├── [Root Directory]                   # Essential operational launchers, environment templates, and README
├── assets/                            # Canonical UI screenshots and design assets
├── backend/                           # Java SE 11 REST service, Oracle JDBC driver, compiled classes, and tests
├── database/                          # Production schema DDL, PL/SQL packages, triggers, views, and test harness
├── docs/                              # Architecture, API specifications, run guides, learning textbook, and final reports
└── frontend/                          # Single-page web portals (Portal Hub, User Portal, Admin Panel) and tests
```

---

## 2. Directory Breakdown by Responsibility

### 2.1 Root Directory (`/`)
The root directory is intentionally minimal and contains only project entry points, configuration templates, and master documentation:

| File Name | Responsibility |
|---|---|
| [`README.md`](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/README.md) | Master entry point, technical overview, architecture diagram, test matrix, and quick-start guide. |
| [`START_AURORA_LEDGER.bat`](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/START_AURORA_LEDGER.bat) | One-click automated launcher. Performs 8-stage verification (Java 11, Node.js, `ojdbc11.jar`, Oracle `FREEPDB1` probe, port availability, backend/frontend spawning, live health polling, and browser launch). |
| [`STOP_AURORA_LEDGER.bat`](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/STOP_AURORA_LEDGER.bat) | Safe automated shutdown script. Verifies process signatures before termination, protecting unrelated Java/Node processes. |
| [`start-frontend.bat`](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/start-frontend.bat) | Standalone launcher for the Node.js frontend static server (port 3000). |
| [`.gitignore`](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/.gitignore) | Version control exclusion rules, including runtime `.pid` files and sensitive environment overrides. |
| [`.env.example`](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/.env.example) | Root environment configuration template documenting database connection variables. |
| [`.aurora_services.pid`](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/.aurora_services.pid) | Runtime lockfile created upon startup containing active backend and frontend process IDs. |

---

### 2.2 `assets/` (Design & Certified Screenshots)
Houses canonical visual assets and desktop demonstration screenshots:

```text
assets/
├── README.md                          # Asset catalog and design token reference
└── screenshots/                       # 9 certified UI captures
    ├── hub.png                        # Portal Hub default desktop viewport
    ├── hub_1366x768.png               # Portal Hub laptop viewport (1366x768)
    ├── hub_1920x1080.png              # Portal Hub full HD viewport (1920x1080)
    ├── user_portal.png                # User Privacy Portal default viewport
    ├── user_portal_1366x768.png       # User Privacy Portal laptop viewport (1366x768)
    ├── user_portal_1920x1080.png      # User Privacy Portal full HD viewport (1920x1080)
    ├── admin_panel.png                # Admin Compliance Panel default viewport
    ├── admin_panel_1366x768.png       # Admin Compliance Panel laptop viewport (1366x768)
    └── admin_panel_1920x1080.png      # Admin Compliance Panel full HD viewport (1920x1080)
```

---

### 2.3 `backend/` (Java SE 11 REST Middleware)
A zero-framework microservice providing REST endpoints for authentication, personal data footprint inspection, right to erasure requests, multi-gate evaluation, and administrative governance:

```text
backend/
├── build.bat                          # Automated batch build script (invokes javac with JDK 11)
├── run.bat                            # Standalone batch runner (invokes com.aurora.ledger.Main)
├── start_backend.ps1                  # PowerShell daemon runner with password security checks
├── README.md                          # Backend architectural manual and endpoint reference
├── .env                               # Live database credentials (AURORA_APP on FREEPDB1)
├── .env.example                       # Documented configuration template
├── pom.xml.disabled                   # Preserved Maven POM reference (zero-dependency build)
├── lib/
│   └── ojdbc11.jar                    # Official Oracle Type-4 JDBC driver (7.59 MB)
├── bin/                               # Clean compiled class files (61 classes)
│   └── com/aurora/ledger/             # Compiled bytecode mirroring source hierarchy
├── src/com/aurora/ledger/             # 18 Java source classes across 6 functional packages
│   ├── Main.java                      # Microservice bootstrap & HTTP server entrypoint
│   ├── auth/                          # Authentication, sessions, crypto & rate limiting
│   │   ├── AuthHandler.java           # Endpoints: /api/auth/login, /api/auth/logout, /api/auth/me
│   │   ├── AuthMiddleware.java        # Bearer token validation and RBAC guards
│   │   ├── AuthPrincipal.java         # Immutable caller security identity context
│   │   ├── PasswordVerifier.java      # Salted SHA-256 constant-time cryptographic verification
│   │   ├── RateLimiter.java           # Sliding-window IP-based brute-force defense
│   │   └── SessionManager.java        # SecureRandom 256-bit token management & expiry
│   ├── config/
│   │   └── DatabaseConfig.java        # Externalized config loader (Env > .env > Defaults)
│   ├── dao/                           # Relational data access objects
│   │   ├── AdminPortalDao.java        # Administrative governance queries & PL/SQL package calls
│   │   ├── UserDao.java               # User identity & authentication queries
│   │   └── UserPortalDao.java         # Personal footprint inspection & request submission
│   ├── db/
│   │   └── ConnectionFactory.java     # JDBC connection lifecycle & diagnostic probes
│   └── http/                          # HTTP server engine & serialization
│       ├── AuroraHttpServer.java      # com.sun.net.httpserver wrapper with thread pool
│       ├── JsonUtil.java              # Lightweight JSON string serializer
│       ├── SimpleJsonParser.java      # Zero-dependency recursive descent JSON parser
│       └── handler/                   # REST routing handlers
│           ├── AdminPortalHandler.java # Governance routes (/api/admin/*)
│           ├── AuthHandler.java       # Session routes (/api/auth/*)
│           ├── HealthHandler.java     # Diagnostic probe route (/api/health)
│           └── UserPortalHandler.java  # Consumer routes (/api/user/*, /api/users/*)
└── tests/                             # Consolidated backend automated regression suites
    ├── README.md                      # Backend testing guide and execution instructions
    ├── test_startup_lifecycle.bat     # End-to-end launcher lifecycle verification script
    ├── test_start_backend_offline.ps1 # Offline static AST & launcher security analysis suite (48 checks)
    ├── BackendFoundationTest.java     # Milestone B1 unit tests (27 assertions)
    ├── AuthFoundationTest.java        # Milestone B2 authentication & crypto unit tests (66 assertions)
    ├── UserPortalIntegrationTest.java # Milestone B3 user operations integration tests (48 assertions)
    ├── AdminPanelIntegrationTest.java # Milestone B4/B5.1 admin operations integration tests (200 assertions)
    ├── DatabasePreservationAudit.java # Pre/post-test relational table row count invariance audit (23 assertions)
    ├── EvidenceReconciliationAudit.java # Artifact, report, and screenshot reference integrity audit (18 assertions)
    ├── LiveHttpServerTest.java        # Socket binding and live HTTP protocol verification (21 assertions)
    ├── LiveJdbcTest.java              # Oracle database connectivity and version probe (3 assertions)
    └── LiveBusinessApiTest.java       # Live mutation integration test (prohibited during read-only audit)
```

---

### 2.4 `database/` (Oracle SQL & PL/SQL Assets)
Contains all relational schema definitions, business logic packages, triggers, views, and non-production verification harnesses deployed on Oracle AI Database 26ai Free (`FREEPDB1`):

```text
database/
├── schema/                            # Production Schema Definitions (DDL)
│   ├── README.md                      # Schema deployment sequence and tablespace requirements
│   ├── 00_create_schema.sql           # DBA script creating AURORA_APP user and granting privileges
│   ├── 01_tables.sql                  # 8 relational entities with surrogate identities
│   ├── 02_constraints.sql             # Primary keys, foreign keys, check constraints, and unique keys
│   └── 03_indexes.sql                 # Explicit B-tree performance indexes on query access paths
├── packages/                          # Authoritative Business Logic (PL/SQL)
│   ├── README.md                      # Package specification, procedure catalog, and error codes
│   └── 01_compliance_packages.sql     # PKG_AUDIT, PKG_RULE_MANAGER, PKG_COMPLIANCE_ENGINE
├── triggers/                          # Audit & Immutability Enforcement
│   ├── README.md                      # Trigger catalog and error code documentation
│   └── 01_audit_triggers.sql          # TRG_AUDIT_LOGS_IMMUTABLE (ORA-20050), rule & hold triggers
├── views/                             # Reporting & Governance Views
│   ├── README.md                      # View dictionary and query mapping
│   └── 01_reporting_views.sql         # VW_COMPLIANCE_AUDIT_TRAIL, VW_DELETION_REQUEST_SUMMARY, etc.
├── seed/                              # Synthetic Test Data
│   ├── README.md                      # Seed persona catalog and scenario descriptions
│   └── 01_synthetic_seed_data.sql     # 10 test users, 9 retention rules, 25+ records, 3 holds
├── reference/                         # Reference DDL/DML for Manual DBA Inspection
│   ├── 00_full_schema_reference.sql   # Complete unified schema reference script
│   ├── 01_tables_and_constraints.sql  # Consolidated tables and constraints
│   ├── 02_indexes.sql                 # Consolidated indexes reference
│   ├── 03_views.sql                   # Consolidated views reference
│   ├── 04_functions.sql               # Reference helper functions
│   ├── 05_procedures.sql              # Reference standalone procedures
│   └── 06_triggers.sql                # Reference triggers
└── verification/                      # Database Compliance Test Harness
    ├── README.md                      # Verification harness instructions
    └── 01_test_compliance_engine.sql  # 18-stage automated PL/SQL compliance test harness
```

---

### 2.5 `frontend/` (Desktop Web Applications)
Vanilla HTML5, CSS3, and ES6 single-page web applications with the Warm Pearl design system:

```text
frontend/
├── index.html                         # Portal Hub (entry point, SSO switcher, persona preview)
├── server.js                          # Lightweight Node.js static HTTP server (port 3000)
├── shared/                            # Shared Frontend Modules & Styles
│   ├── styles.css                     # Design tokens, typography, glassmorphism cards, modals
│   ├── api.js                         # REST client adapter (session tokens, error mapping, live/mock mode)
│   └── mock-data.js                   # Offline fallback mock data for disconnected demonstrations
├── user-portal/                       # Consumer Privacy Portal
│   ├── README.md                      # User portal feature overview
│   ├── index.html                     # Portal markup (footprint table, request form, status tracker)
│   ├── user-portal.css                # User portal layout and styling
│   └── user-portal.js                 # Event handling, authentication, request submission lifecycle
├── admin-panel/                       # Compliance Officer Governance Panel
│   ├── README.md                      # Admin panel feature overview
│   ├── index.html                     # Admin markup (KPI cards, requests table, rules, holds, audit logs)
│   ├── admin-panel.css                # Admin panel layout and styling
│   └── admin-panel.js                 # KPI polling, multi-gate evaluation, hold enactment, audit filtering
└── tests/                             # Frontend Automated Test Harness
    ├── README.md                      # Frontend testing manual and safety guidelines
    ├── test_auth_contract.js          # Authentication contract test suite (50 assertions)
    ├── test_live_server_smoke.ps1     # Live socket binding and HTTP smoke test
    ├── run_integration.ps1            # Automated staging integration runner
    └── test_all_scenarios.js          # End-to-end scenario test (prohibited during read-only audit)
```

---

### 2.6 `docs/` (Authoritative Documentation Suite)
Organized into 8 dedicated documentation categories:

```text
docs/
├── PROJECT_STRUCTURE.md               # This architectural guide
├── api/
│   └── README.md                      # Canonical REST API specification & error code dictionary
├── architecture/
│   └── README.md                      # Detailed layered system architecture and data flow diagrams
├── backend/
│   ├── api-contract.md                # Detailed HTTP payload structures and route definitions
│   ├── backend-architecture.md        # Java threading, connection management, and handler architecture
│   ├── task-3a-backend-foundation-report.md # Milestone B1 completion report
│   └── task-3b-api-completion-report.md    # Milestone B2 & B3 completion report
├── database/
│   ├── data-dictionary.md             # Complete table-by-table schema dictionary
│   ├── database-design.md             # 3NF normalization, relational design, and hold hierarchy
│   ├── entity-relationship.md         # Mermaid ER diagrams and cardinality documentation
│   ├── README.md                      # Database documentation overview
│   ├── task-1.5-quality-review.md     # Schema quality review report
│   └── task-2-deployment-report.md    # Database deployment verification report
├── deployment/
│   └── run-guide.md                   # Complete system installation, configuration, and troubleshooting
├── frontend/
│   └── task-4-frontend-integration-report.md # Frontend integration and design system report
├── learning/
│   └── AURORA_LEDGER_Complete_Learning_Guide.md # Comprehensive 12-chapter textbook for viva defense
├── presentation/
│   ├── AURORA_LEDGER_Final_Presentation.pptx # 25-slide widescreen academic presentation deck
│   ├── AURORA_LEDGER_Presentation_Notes.md   # Slide-by-slide speaker notes with timings and defense Q&As
│   └── generate_presentation.js       # Standalone presentation generator script
└── final/                             # Final Milestone Completion & Audit Reports
    ├── AURORA_LEDGER_Presentation_Viva_Rehearsal_Guide.md # Comprehensive defense rehearsal guide
    ├── FINAL_CLEANUP_REPORT.md        # Final controlled repository cleanup report
    ├── FINAL_EVIDENCE_RECONCILIATION.md # Final evidence reconciliation audit
    ├── FINAL_PROJECT_CLEANUP_AND_VERIFICATION_REPORT.md # 20-point system audit report
    ├── final-project-verification-report.md # Post-cleanup functional verification report
    ├── POST_CLEANUP_ORGANIZATION_REPORT.md # Post-cleanup reorganization log and reference audit
    ├── FINAL_APPLICATION_VERIFICATION_REPORT.md # Live application and regression verification report
    ├── task-6-demo-readiness-report.md # Demonstration readiness report
    ├── task-7-completion-report.md    # Presentation generation audit report
    ├── task-8-completion-report.md    # Learning guide audit report
    ├── task-9-completion-report.md    # Viva rehearsal sign-off report
    └── task-10-auth-fix-aubergine-luxe-report.md # Auth fix & visual polish completion report
```

---

## 3. Layered Architectural Interaction

```mermaid
graph TD
    subgraph Client Layer [Desktop Browser (Ports 3000 / 8080)]
        Hub["Portal Hub (index.html)"]
        UserUI["User Privacy Portal (/user-portal/)"]
        AdminUI["Admin Compliance Panel (/admin-panel/)"]
    end

    subgraph Service Layer [Java SE 11 REST Middleware (Port 8080)]
        Http["HttpServer (AuroraHttpServer)"]
        Auth["SessionManager & PasswordVerifier (SHA-256 + Salt)"]
        UserHandler["UserPortalHandler (/api/user/*)"]
        AdminHandler["AdminPortalHandler (/api/admin/*)"]
        HealthHandler["HealthHandler (/api/health)"]
        DAO["AdminPortalDao / UserPortalDao / UserDao"]
    end

    subgraph Persistence Layer [Oracle AI Database 26ai Free (FREEPDB1:1521)]
        JDBC["Type-4 Driver (ojdbc11.jar)"]
        PKG_ENG["PKG_COMPLIANCE_ENGINE (Evaluation & Dual-Mode Purge)"]
        PKG_RULE["PKG_RULE_MANAGER (Retention Rules & Legal Holds)"]
        PKG_AUD["PKG_AUDIT (Centralized Logging)"]
        TRG["TRG_AUDIT_LOGS_IMMUTABLE (ORA-20050 Trigger)"]
        TABLES[("8 Core Relational Tables (3NF)")]
    end

    Hub -->|Selects Persona| UserUI
    Hub -->|Selects Persona| AdminUI
    UserUI -->|Bearer Auth / REST| Http
    AdminUI -->|Bearer Auth / REST| Http
    Http --> Auth
    Http --> UserHandler
    Http --> AdminHandler
    Http --> HealthHandler
    UserHandler --> DAO
    AdminHandler --> DAO
    DAO --> JDBC
    JDBC --> PKG_ENG
    JDBC --> PKG_RULE
    JDBC --> PKG_AUD
    JDBC --> TABLES
    PKG_ENG --> TABLES
    PKG_RULE --> TABLES
    PKG_AUD --> TABLES
    TABLES --> TRG
```

---

## 4. Testing & Verification Hierarchy

Testing in AURORA LEDGER is organized into three non-overlapping, strictly isolated tiers:

1. **Safe Offline Regression (Zero Oracle Mutation):**
   - **`backend/tests/BackendFoundationTest.java`** (27 assertions): Configuration, connection properties, and health payload serialization.
   - **`backend/tests/AuthFoundationTest.java`** (66 assertions): Crypto, PBKDF2/SHA-256, session tokens, rate limiting, and RBAC.
   - **`backend/tests/UserPortalIntegrationTest.java`** (48 assertions): User footprint inspection, mock DAO boundaries, and error mappings.
   - **`backend/tests/AdminPanelIntegrationTest.java`** (200 assertions): Admin governance, KPIs, evaluation, holds, and error mappings.
   - **`frontend/tests/test_auth_contract.js`** (50 assertions): Client-server auth contract, token injection, self-healing retries.
   - *Total Offline Assertions:* **391 / 391 Passed (0 Failures).**

2. **System Static Analysis & Smoke Testing:**
   - **`backend/tests/test_start_backend_offline.ps1`** (48 assertions): PowerShell AST syntax, password boundary enforcement, and parameter validation.
   - **`frontend/tests/test_live_server_smoke.ps1`** (4 assertions): Live socket binding (8080 & 3000), `/api/health`, and HTML rendering.
   - **`backend/tests/test_startup_lifecycle.bat`**: Full startup, port inspection, idempotency, and safe shutdown.

3. **Database Compliance Verification:**
   - **`database/verification/01_test_compliance_engine.sql`** (18 test blocks): Multi-gate hold evaluation, statutory retention, soft-purge anonymization, and trigger immutability.
   - **`backend/tests/DatabasePreservationAudit.java`**: Table row-count invariance verification across `AURORA_APP` and `CP_PROJECT`.
