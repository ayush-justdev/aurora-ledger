# AURORA LEDGER
## Privacy Compliance & Data Governance Platform
### *Automated Right to Be Forgotten Compliance Engine — GDPR Article 17*

---

## 1. Project Overview & Objectives

**AURORA LEDGER** is an enterprise-grade academic software and database management system designed to implement an automated compliance engine inspired by the **Right to Be Forgotten** (modelled after **GDPR Article 17 - Right to Erasure**).

In modern data-driven architectures, user deletion requests cannot be handled as simplistic, unconditional "drop account" operations. Statutory tax requirements, regulatory retention windows, and active legal holds create competing legal obligations where certain financial or audit records must be preserved while non-essential personal records may be safely purged.

AURORA LEDGER resolves this challenge by implementing an **authoritative, item-level database compliance engine** inside Oracle AI Database 26ai Free. Every deletion request is broken down into individual personal data items, evaluated against category-specific retention rules and active judicial holds, simulated through controlled dry-run processing, and permanently logged in an immutable, append-only compliance audit trail.

> [!NOTE]  
> **Academic Context:** This capstone project was developed for academic evaluation at **Vishwakarma Institute of Technology (VIT), Pune**, Department of Computer Engineering (B.Tech Major Project, Semester 1, AY 2026-27). It demonstrates database-driven privacy governance principles and does not claim certified commercial GDPR compliance.

### Project Team & Faculty Guide
- **Institution:** Vishwakarma Institute of Technology (VIT), Pune
- **Department:** Department of Computer Engineering | Class: CSE(AI)-B
- **Group Members:**
  1. **Ayush Thakur** (Roll: 51 | PRN: 12620429)
  2. **Anushka Tambe** (Roll: 30 | PRN: 1262090205)
  3. **Srushti Varade** (Roll: 46 | PRN: 12620395)
  4. **Alizba Pathan** (Roll: 47 | PRN: 12620406)
- **Project Guide:** Prof. Mayuri Gawade Ma'am

### 1.1 Academic Submission & Core Deliverables

For project examination, viva rehearsal, and academic review, all core deliverables are preserved and verified:

| # | Academic Deliverable | File Path | Description |
| :-: | :--- | :--- | :--- |
| **1** | **[Final PowerPoint Deck](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/docs/presentation/AURORA_LEDGER_Final_Presentation.pptx)** | `docs/presentation/AURORA_LEDGER_Final_Presentation.pptx` | 14-slide widescreen presentation deck with embedded architecture diagrams and certified desktop screenshots. |
| **2** | **[Presentation Speaker Notes](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/docs/presentation/AURORA_LEDGER_Presentation_Notes.md)** | `docs/presentation/AURORA_LEDGER_Presentation_Notes.md` | Comprehensive slide-by-slide speaker notes with exact timing, verbal explanations, and technical bullet points. |
| **3** | **[Complete Learning Guide](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/docs/learning/AURORA_LEDGER_Complete_Learning_Guide.md)** | `docs/learning/AURORA_LEDGER_Complete_Learning_Guide.md` | Exhaustive 12-chapter textbook covering legal foundations (GDPR/CCPA/DPDP), Oracle 26ai schema, PL/SQL engine, Java middleware, and UI/UX. |
| **4** | **[Viva Rehearsal Guide](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/docs/final/AURORA_LEDGER_Presentation_Viva_Rehearsal_Guide.md)** | `docs/final/AURORA_LEDGER_Presentation_Viva_Rehearsal_Guide.md` | Slide-by-slide verbal script, technical concepts, 40+ evaluator Q&As, transition lines, and defense strategy. |
| **5** | **[Task 7 Completion Report](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/docs/final/task-7-completion-report.md)** | `docs/final/task-7-completion-report.md` | Formal sign-off and verification audit for presentation deck and slide deck generation. |
| **6** | **[Task 8 Completion Report](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/docs/final/task-8-completion-report.md)** | `docs/final/task-8-completion-report.md` | Formal sign-off for the complete learning guide and syllabus alignment. |
| **7** | **[Task 9 Completion Report](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/docs/final/task-9-completion-report.md)** | `docs/final/task-9-completion-report.md` | Formal sign-off for viva rehearsal materials and defense preparation. |
| **8** | **[Final Cleanup & Verification Report](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/docs/final/FINAL_PROJECT_CLEANUP_AND_VERIFICATION_REPORT.md)** | `docs/final/FINAL_PROJECT_CLEANUP_AND_VERIFICATION_REPORT.md` | Exhaustive 20-point final system audit, 408/408 automated test proofs, database preservation invariance, and submission readiness sign-off. |

---

## 2. Core Features & Capabilities

1. **Normalized Relational Schema (3NF):** 8 relational entities with surrogate identities, referential integrity, check constraints, and B-tree indexes deployed on Oracle 26ai Free (`FREEPDB1`).
2. **Category-Based Retention Rules:** Enforces statutory retention windows across 9 personal data categories (e.g. 730-day tax rule for commercial invoices vs. 3-day ephemeral wishlist data).
3. **Legal Hold Freeze Enforcement:** Immediate judicial and regulatory overrides (user-level and category-level) that freeze data from logical or physical deletion.
4. **Item-Level Multi-Gate Evaluation:** PL/SQL package procedure (`PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS`) evaluates each snapshotted personal data item individually into `APPROVED` or `RETAINED` status.
5. **Controlled Dry-Run Simulation:** `PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING` defaults strictly to simulation mode (`dryRun: true`), allowing compliance officers to inspect audit forecasts with zero risk of accidental data loss.
6. **Logical Soft-Purge Anonymization:** In live mode (`dryRun: false`), records are irreversibly anonymized (`DATA_VALUE = '[PURGED_RTBF_VERIFIED]'`, `IS_PURGED = 1`) while preserving referential row integrity, and the subject account is deactivated.
7. **Immutable Audit Journal:** Every compliance action is recorded in `AUDIT_LOGS`, protected by a database trigger (`TRG_AUDIT_LOGS_IMMUTABLE`) enforcing `ORA-20050` against unauthorized modification or truncation.
8. **Pure Java SE 11 REST Middleware:** Zero-dependency microservice utilizing `com.sun.net.httpserver.HttpServer` and official Type-4 JDBC (`ojdbc11.jar`), providing cold-starts in < 300 ms and heap footprint < 30 MB.
9. **Dual-Portal Desktop Web Interfaces:** HTML5/CSS3/ES6 web architecture featuring the Warm Pearl design system, optimized for standard laptop (1366×768) and desktop (1920×1080) viewports.

---

## 3. System Architecture & Information Flow

```
┌────────────────────────────────────────────────────────────────────────┐
│                        PRESENTATION TIER (PORT 3000)                   │
├───────────────────────────────────┬────────────────────────────────────┤
│   USER PORTAL (HTML5/CSS3/JS)     │     ADMIN PANEL (HTML5/CSS3/JS)    │
│  - View Personal Data Footprint   │   - Executive Governance KPIs      │
│  - Track Active Legal Holds       │   - Multi-Gate Item Evaluation     │
│  - Submit RTBF Erasure Requests   │   - Controlled Dry-Run Simulation  │
│  - Monitor Item Approval Status   │   - Retention Rules & Legal Holds  │
│  - View Item-Level Decisions      │   - Immutable Compliance Audits    │
└─────────────────┬─────────────────┴──────────────────┬─────────────────┘
                  │                                    │
                  │   HTTP/1.1 REST (JSON Payloads)    │
                  ▼                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                      MIDDLEWARE TIER (PORT 8080)                       │
├────────────────────────────────────────────────────────────────────────┤
│  - Lightweight Java SE 11 REST Service (com.aurora.ledger.Main)        │
│  - Session Manager & Salted SHA-256 Credential Verifier                │
│  - Role-Based Access Control (RBAC: USER vs ADMIN) & Anti-IDOR Guards  │
│  - Direct Type-4 JDBC Connections via backend/lib/ojdbc11.jar          │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    │   TCP/IP Port 1521 (Oracle Net8)
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                   AUTHORITATIVE DATABASE TIER (ORACLE)                 │
├────────────────────────────────────────────────────────────────────────┤
│  Container: FREEPDB1 | Schema: AURORA_APP                              │
│                                                                        │
│  [1] Relational Entities (8 Core Tables):                              │
│      APP_USERS, DATA_CATEGORIES, USER_DATA, RETENTION_RULES,           │
│      LEGAL_HOLDS, DELETION_REQUESTS, DELETION_REQUEST_ITEMS, AUDIT_LOGS│
│                                                                        │
│  [2] PL/SQL Compliance Engine Packages:                                │
│      - PKG_COMPLIANCE_ENGINE: SUBMIT_REQUEST, EVALUATE_ITEMS,          │
│                               EXECUTE_PROCESSING, IS_ITEM_ON_HOLD,    │
│                               IS_RETENTION_EXPIRED                     │
│      - PKG_RULE_MANAGER:      SET_RETENTION_RULE, CREATE_LEGAL_HOLD,   │
│                               RELEASE_LEGAL_HOLD                       │
│      - PKG_AUDIT:             LOG_EVENT (Centralized Audit Logger)     │
│                                                                        │
│  [3] Immutability & Auditing Triggers:                                 │
│      - TRG_AUDIT_LOGS_IMMUTABLE (Enforces ORA-20050 on UPDATE/DELETE)  │
│      - TRG_RETENTION_RULES_AUDIT (Tracks retention policy changes)     │
│      - TRG_LEGAL_HOLDS_AUDIT    (Tracks legal hold lifecycle)          │
│                                                                        │
│  [4] Analytical Reporting Views:                                       │
│      - VW_COMPLIANCE_AUDIT_TRAIL, VW_DELETION_REQUEST_SUMMARY,         │
│        VW_ITEM_DECISION_REPORT, VW_LEGAL_HOLDS_ACTIVE,                 │
│        VW_USER_DATA_SUMMARY, VW_COMPLIANCE_OVERVIEW                    │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 4. Technology Stack

| Layer | Technology | Version | Purpose & Architecture |
| :--- | :--- | :--- | :--- |
| **Database** | Oracle AI Database 26ai Free | 23.26.3.0.0 | Relational core, transactions, PL/SQL packages, triggers (`FREEPDB1`). |
| **Connectivity** | Oracle JDBC Thin Driver | 23.26.3.0.0 | `backend/lib/ojdbc11.jar` (Pure Java Type-4 driver over TCP port 1521). |
| **Backend** | Java SE Standard Library | JDK 11.0.32 LTS | Built-in `com.sun.net.httpserver.HttpServer`; zero third-party dependencies. |
| **Frontend** | Semantic HTML5, CSS3, ES6 JS | Modern Web Standards | Vanilla JavaScript SPA architecture, Warm Pearl visual system. |
| **Web Gateway** | Node.js HTTP Server | v24.22.2 | Serves static UI assets on port 3000 and proxies API calls to port 8080. |

---

## 5. Database Schema & Compliance Logic

The `AURORA_APP` schema comprises 8 normalized tables designed in Third Normal Form (3NF):

1. **`APP_USERS`**: Directory of 10 synthetic test personas (8 standard users, 2 compliance officers) with salted SHA-256 credentials.
2. **`DATA_CATEGORIES`**: Normalized catalog of 9 personal data classifications with statutory default retention durations and sensitivity levels.
3. **`USER_DATA`**: Granular personal data items linked to users and categories. Supports logical soft-purge (`IS_PURGED = 1`) and payload redaction.
4. **`RETENTION_RULES`**: Statutory retention duration policies linked to categories.
5. **`LEGAL_HOLDS`**: Active and released judicial/regulatory freezes operating at `USER_LEVEL`, `CATEGORY_LEVEL`, or `ITEM_LEVEL`.
6. **`DELETION_REQUESTS`**: Master erasure requests tracking status (`PENDING`, `PROCESSING`, `COMPLETED`, `REJECTED`).
7. **`DELETION_REQUEST_ITEMS`**: Snapshotted item decisions (`APPROVED`, `RETAINED`, `PURGED`) with decision rationales.
8. **`AUDIT_LOGS`**: Immutable journal recording every administrative and compliance event.

---

## 6. Authentication & Security Architecture

- **Password Verification:** Single-iteration **SHA-256 with 32-character hexadecimal salt** (`rawPassword + saltHex`), compared in constant-time via `MessageDigest.isEqual`.
- **Session Tokens:** 256-bit cryptographically secure hexadecimal tokens (64 characters) generated by `SecureRandom` and indexed server-side via SHA-256 token digest.
- **In-Memory Session Storage:** Managed in `SessionManager` with a 30-minute rolling idle timeout and 8-hour absolute maximum lifetime. *(Note: In-memory sessions reset upon backend process restart).*
- **Role-Based Access Control (RBAC):** Strict segregation between `USER` and `ADMIN` roles enforced by `AuthMiddleware`.
- **Horizontal Isolation (Anti-IDOR):** User Portal endpoints derive identity exclusively from the authenticated `AuthPrincipal.getUserId()`. Any attempt by User 1 to access User 2's data returns `403 Forbidden`.
- **CORS Hardening:** Configurable origin matching (`http://localhost:3000`), preflight `OPTIONS` support, and credentials authorization.

---

## 7. Workspace Directory Structure

```text
Complete-Project/
├── README.md                          # Master project documentation & system overview
├── START_AURORA_LEDGER.bat            # One-click automated system launcher (backend + frontend)
├── STOP_AURORA_LEDGER.bat             # Safe automated system shutdown (targeted process cleanup)
├── start-frontend.bat                 # Direct launcher for Node.js frontend (port 3000)
├── .gitignore                         # Version control exclusions (ignores .pid runtime lockfiles)
├── .env.example                       # Root environment configuration template
├── .aurora_services.pid               # Runtime service PID lockfile (auto-managed by launchers)
│
├── assets/                            # Media & Design Assets
│   ├── README.md                      # Asset index and design guidelines
│   └── screenshots/                   # Canonical certified desktop screenshots (Hub, User, Admin)
│
├── backend/                           # Lightweight Java SE 11 REST Middleware
│   ├── build.bat                      # Automated batch compiler (javac)
│   ├── run.bat                        # Automated backend runner (java)
│   ├── start_backend.ps1              # PowerShell daemon runner
│   ├── README.md                      # Backend service architecture & developer guide
│   ├── .env                           # Live database connection parameters & secrets (secured)
│   ├── .env.example                   # Backend-specific environment template
│   ├── pom.xml.disabled               # Preserved Maven POM reference
│   ├── lib/                           # Oracle JDBC driver (ojdbc11.jar, 7.59 MB)
│   ├── bin/                           # Clean compiled Java bytecode (61 class files)
│   ├── src/com/aurora/ledger/         # Authoritative Java source code (18 classes across 6 packages)
│   └── tests/                         # Complete backend automated test suites & scripts
│
├── database/                          # Authoritative Oracle SQL & PL/SQL Assets
│   ├── schema/                        # Production DDL (00_create_schema, 01_tables, 02_constraints, 03_indexes)
│   ├── packages/                      # Core PL/SQL packages (PKG_COMPLIANCE_ENGINE, PKG_RULE_MANAGER, PKG_AUDIT)
│   ├── triggers/                      # Immutability & audit triggers (TRG_AUDIT_LOGS_IMMUTABLE)
│   ├── views/                         # Reporting and analytical views (01_reporting_views.sql)
│   ├── seed/                          # 10 synthetic test personas & seed personal records
│   ├── reference/                     # Read-only reference DDL & DML scripts for manual DBA inspection
│   └── verification/                  # Database compliance engine test harness (01_test_compliance_engine.sql)
│
├── frontend/                          # Clean Vanilla Web Frontend (Desktop-First)
│   ├── index.html                     # Portal Hub (single sign-on & persona switcher)
│   ├── server.js                      # Node.js static HTTP server (port 3000)
│   ├── admin-panel/                   # Compliance Admin Panel (KPIs, evaluation, rules, holds, audits)
│   ├── user-portal/                   # User Portal (data inspection, request submission & tracking)
│   ├── shared/                        # Shared styles (Warm Pearl tokens) & api.js adapter
│   └── tests/                         # Frontend contract tests, smoke tests, and scenario runners
│
└── docs/                              # Authoritative Project Documentation Suite
    ├── PROJECT_STRUCTURE.md           # Comprehensive repository guide & architectural layout
    ├── api/                           # Canonical REST API contract specification
    ├── architecture/                  # Layered architecture specifications & data flows
    ├── backend/                       # Backend architecture, API contracts, and task reports
    ├── database/                      # Data dictionary, entity-relationship, and deployment reports
    ├── deployment/                    # System run guide and local deployment manual
    ├── frontend/                      # Frontend integration reports and UI guidelines
    ├── learning/                      # 12-chapter Complete Learning Guide (viva textbook)
    ├── presentation/                  # PowerPoint deck (.pptx), speaker notes, and deck generator
    └── final/                         # Viva rehearsal guide, audit reports, and final verification logs
```

---

## 8. Quick Start & Execution Guide

### 8.1 One-Click Automated System Launcher (Recommended)

AURORA LEDGER includes a single-click startup orchestrator that automates all prerequisite checks, backend and frontend process spawning, live health polling, and browser opening:

1. **Start the Application:**
   Double-click `START_AURORA_LEDGER.bat` in the project root (or execute `.\START_AURORA_LEDGER.bat` in Command Prompt).
   
   The script performs an 8-stage verification pipeline:
   - **Stage 1 (Java 11 Check):** Validates JDK 11 installation via Oracle DBHome JDK, `JAVA_HOME`, or system `PATH`.
   - **Stage 2 (Node.js Check):** Validates Node.js (v18+) for the static server.
   - **Stage 3 (Configuration & Bytecode):** Verifies `ojdbc11.jar`, loads `.env`, and builds classes only if bytecode is missing.
   - **Stage 4 (Oracle AI Database 26ai Probe):** Executes live JDBC query (`SELECT 1 FROM DUAL`) against `localhost:1521/FREEPDB1`.
   - **Stage 5 (Backend Port 8080 Check):** Checks if the backend is already healthy. If occupied by an unrelated program, halts safely with conflict diagnostics without killing foreign processes. If free, launches `backend\run.bat` in a persistent window.
   - **Stage 6 (Frontend Port 3000 Check):** Checks if the frontend is already running. If occupied by an unrelated program, reports conflict safely. If free, launches `start-frontend.bat` in a persistent window.
   - **Stage 7 (Live Health Verification):** Actively polls `http://127.0.0.1:8080/api/health` (asserting `status: UP` and `database: CONNECTED`) and `http://127.0.0.1:3000/index.html` (asserting HTTP 200).
   - **Stage 8 (Browser & Registry):** Records active service PIDs into `.aurora_services.pid`, opens `http://127.0.0.1:3000/index.html` in your default browser, and displays demo login credentials.

2. **Idempotence & Conflict Safety:**
   - **Already Running:** If either service is already running and healthy, `START_AURORA_LEDGER.bat` detects it, skips duplicate process launching, and reuses the active service.
   - **Port Conflict:** If port 8080 or 3000 is occupied by a foreign application, the script halts safely and protects unrelated processes from termination.

3. **Safe System Shutdown:**
   Double-click `STOP_AURORA_LEDGER.bat` in the project root.
   - Safely targets **only** verified Aurora Ledger processes (`java.exe` on port 8080 and `node.exe` on port 3000 matching application signatures and launcher PIDs).
   - Strictly protects unrelated Java, Node.js, and system processes.
   - Cleans up `.aurora_services.pid` and confirms ports 8080 and 3000 are freed.

---

### 8.2 Prerequisites
1. Oracle AI Database 26ai Free running with container `FREEPDB1` on `localhost:1521`.
2. Java SE 11 LTS (`javac` and `java` available).
3. Node.js v18+.

---

### 8.3 Manual Step-by-Step Launch (Fallback)
If you prefer running services manually in separate terminals:

1. **Compile Backend (One-time or on changes):**
   ```cmd
   cd backend
   build.bat
   ```
2. **Launch Java REST Backend (Port 8080):**
   ```cmd
   cd backend
   run.bat
   ```
3. **Launch Frontend Web Server (Port 3000):**
   In a separate terminal at the workspace root:
   ```cmd
   start-frontend.bat
   ```

---

### 8.4 Access the Application
- **Portal Hub:** Open `http://127.0.0.1:3000/` or `http://127.0.0.1:3000/index.html`
- **User Portal:** `http://127.0.0.1:3000/user-portal/`
- **Admin Panel:** `http://127.0.0.1:3000/admin-panel/`
- **Backend Health Probe:** `http://127.0.0.1:8080/api/health`

---

### 8.5 Demonstration Accounts
- **Standard User (Abhishek Jadhav):** `abhishek.jadhav@test.local` / `password123`
- **Compliance Officer (AYUSH THAKUR):** `ayush.thakur@aurora.local` / `Admin@123`
- **Secondary Auditor (SRUSHTI VARADE):** `srushti.varade@aurora.local` / `Admin@123`

*(For full setup, environment variables, and troubleshooting, see the [System Run Guide](docs/deployment/run-guide.md)).*

---

### 8.6 Presentation Regeneration
The 25-slide academic presentation deck ([`AURORA_LEDGER_Final_Presentation.pptx`](docs/presentation/AURORA_LEDGER_Final_Presentation.pptx)) is pre-generated and verified. To regenerate the deck from source:

1. **Install Minimal Dependency:**
   ```cmd
   npm install --no-save pptxgenjs
   ```
2. **Execute Presentation Generator:**
   ```cmd
   node docs/presentation/generate_presentation.js
   ```
   *(No permanent `node_modules` directory is required in the repository).*

---

## 9. Verification & Test Results

The platform has undergone exhaustive automated unit testing, end-to-end integration validation, and live database impact auditing:

| Test Suite | Category | Assertions | Result | Status |
| :--- | :--- | :---: | :---: | :---: |
| [`BackendFoundationTest`](backend/tests/BackendFoundationTest.java) | Milestone B1: Config, JDBC, Health | 27 | 27 Passed | **APPROVED** |
| [`AuthFoundationTest`](backend/tests/AuthFoundationTest.java) | Milestone B2: Crypto, Sessions, RBAC | 66 | 66 Passed | **APPROVED** |
| [`UserPortalIntegrationTest`](backend/tests/UserPortalIntegrationTest.java) | Milestone B3: Personal Data, Requests | 48 | 48 Passed | **APPROVED** |
| [`AdminPanelIntegrationTest`](backend/tests/AdminPanelIntegrationTest.java) | Milestone B4 + B5.1: Admin Operations | 200 | 200 Passed | **APPROVED** |
| [`test_auth_contract.js`](frontend/tests/test_auth_contract.js) | Frontend-Backend Auth Contract | 50 | 50 Passed | **APPROVED** |
| **Offline Regression Baseline** | **Core Unit, Security & Integration Assertions** | **391** | **391 Passed** | **100% PASS** |
| [`test_start_backend_offline.ps1`](backend/tests/test_start_backend_offline.ps1) | Backend Launcher AST & Security Suite | 48 | 48 Passed | **APPROVED** |
| [`test_live_server_smoke.ps1`](frontend/tests/test_live_server_smoke.ps1) | Live Server Sockets & HTTP Endpoints | 4 | 4 Passed | **APPROVED** |
| [`LiveHttpServerTest`](backend/tests/LiveHttpServerTest.java) | Core HTTP/1.1 Socket & Health Probe | 21 | 21 Passed | **APPROVED** |
| [`01_test_compliance_engine.sql`](database/verification/01_test_compliance_engine.sql) | PL/SQL Multi-Gate Compliance Harness | 18 | 18 Passed | **APPROVED** |

### Verified Compliance Properties
- **Zero Destructive Data Loss:** 18/18 personal records in `USER_DATA` preserved without unverified redaction.
- **Dry-Run Simulation Guard:** `dryRun` defaults strictly to `true`; live purge requires explicit boolean `false`.
- **Database Immutability:** `TRG_AUDIT_LOGS_IMMUTABLE` strictly prohibits manual `UPDATE` or `DELETE` on `AUDIT_LOGS`.
- **Anti-IDOR Protection:** Cross-tenant personal data access strictly rejected with `403 Forbidden`.

---

## 10. Milestone Status & Project Progress

- [x] **Milestone B1: Backend Foundation & Health Architecture** — Approved (27/27 assertions)
- [x] **Milestone B2: Authentication, Crypto & Session Foundation** — Approved (66/66 assertions)
- [x] **Milestone B3: User Portal Integration & Request Submission** — Approved (48/48 assertions)
- [x] **Milestone B4: Admin Panel Operations & Multi-Gate Evaluation** — Approved (164/164 assertions)
- [x] **Milestone B5.1: Backend Integration Alignment** — Approved (GAP-1, GAP-2, GAP-3 resolved, 200/200 assertions)
- [x] **Milestone B5.2: End-to-End Integration & Database Preservation** — Approved (68/68 E2E assertions, 0 purges)
- [x] **Milestone B5.3: Final Documentation, System Run Guide & Packaging** — Approved (Complete Learning Guide & Viva Guide)
- [x] **Final System Verification & Live Demonstration:** Approved (Live smoke test verified on ports 8080 & 3000)
- [x] **Repository Finalization & Organization:** Approved (Structured into clean 6-tier architecture: `assets/`, `backend/`, `database/`, `docs/`, `frontend/`, and root launchers)
- [x] **Academic Submission Readiness:** Approved (100% complete, verified, and submission-ready)

---

## 11. Known Limitations & Production Recommendations

1. **In-Memory Session Storage:** Active session tokens reside in `SessionManager` memory. A backend restart invalidates active sessions, requiring users to log in again. In enterprise deployments, sessions should be backed by an external distributed cache (e.g. Redis) or signed JWTs.
2. **Single-Instance In-Memory Rate Limiting:** The IP-based sliding-window rate limiter is stored in JVM memory and does not share state across horizontally scaled cluster instances.
3. **Password Hashing:** The system utilizes salted SHA-256 for binary compatibility with existing Oracle seed datasets. For commercial production, migrating to Argon2id or PBKDF2WithHmacSHA256 (600,000+ iterations) is recommended.
4. **Direct JDBC Connections:** The backend utilizes on-demand `DriverManager` connections with strict `try-with-resources` lifecycle management per operation rather than a connection pool. For high-concurrency production deployments, adopting Oracle Universal Connection Pool (UCP) or HikariCP is recommended.
