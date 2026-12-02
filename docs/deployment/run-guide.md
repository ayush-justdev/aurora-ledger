# AURORA LEDGER — Comprehensive System Run Guide & Deployment Manual

**Project:** AURORA LEDGER — Automated Right to Be Forgotten Compliance Engine  
**Document Path:** `docs/deployment/run-guide.md`  
**Target Audience:** Evaluators, System Administrators, DevOps Engineers, and Capstone Reviewers  
**Last Updated:** November 10, 2026  
**Status:** Milestone B5.3 Draft — Awaiting Final Coordinator Review and Approval

---

## 1. System Overview & Architecture

AURORA LEDGER is a three-tier privacy governance platform that enforces GDPR Article 17 ("Right to Erasure") through database-level compliance logic.

```
┌────────────────────────────────────────────────────────┐
│               PRESENTATION TIER (PORT 3000)            │
│  - Portal Hub:        http://localhost:3000/           │
│  - User Portal:       http://localhost:3000/user-portal│
│  - Admin Panel:       http://localhost:3000/admin-panel│
└───────────────────────────┬────────────────────────────┘
                            │ HTTP / JSON (Proxy / REST)
                            ▼
┌────────────────────────────────────────────────────────┐
│                MIDDLEWARE TIER (PORT 8080)             │
│  - Java SE 11 HttpServer (com.aurora.ledger.Main)      │
│  - Stateless REST Endpoints: /api/auth, /api/user,     │
│    /api/admin, /api/health                             │
│  - In-Memory Session & Rate Limiting Engine            │
└───────────────────────────┬────────────────────────────┘
                            │ Type-4 JDBC (ojdbc11.jar)
                            │ TCP / Net8 Port 1521
                            ▼
┌────────────────────────────────────────────────────────┐
│           DATABASE COMPLIANCE TIER (PORT 1521)         │
│  - Oracle AI Database 26ai Free (FREEPDB1)             │
│  - Schema: AURORA_APP (8 Relational Tables)            │
│  - PL/SQL Packages: PKG_COMPLIANCE_ENGINE,             │
│    PKG_RULE_MANAGER, PKG_AUDIT                         │
│  - Immutable Trigger: TRG_AUDIT_LOGS_IMMUTABLE         │
└────────────────────────────────────────────────────────┘
```

---

## 2. Prerequisites & Software Requirements

Before building or launching AURORA LEDGER, verify the following dependencies:

| Component | Minimum Version | Recommended / Verified Path | Verification Command |
| :--- | :--- | :--- | :--- |
| **Operating System** | Windows 10/11 (or Linux) | Host Windows 10/11 64-bit | `cmd.exe /c ver` |
| **Java Development Kit** | JDK 11 LTS or higher | Oracle Home JDK 11.0.32 LTS at `C:\app\LENOVO\product\26ai\dbhomeFree\jdk` | `javac -version` & `java -version` |
| **Node.js Runtime** | Node.js v18.0+ | Node.js v24.22.2 (`C:\Program Files\nodejs\node.exe`) | `node --version` |
| **Database Engine** | Oracle 26ai Free / 23ai | Oracle AI Database 26ai Free (`FREEPDB1`) | `sqlplus / as sysdba` |
| **Database Services** | Windows Services | `OracleServiceFREE` & `OracleOraDB23Home1TNSListener` | `sc.exe query OracleServiceFREE` |

---

## 3. Database Preparation & Schema References

The application requires the `AURORA_APP` schema on container database `FREEPDB1`. The database initialization scripts are structured in dependency order:

### 3.1 Initial Schema Provisioning (DBA Execution)
Connect to Oracle as `SYSDBA` or `SYSTEM` using SQL*Plus or SQLcl:
```sql
-- Connect to pluggable database
ALTER SESSION SET CONTAINER = FREEPDB1;

-- Run schema creation script
@database/schema/00_create_schema.sql
```
This script creates user `AURORA_APP` with required system privileges (`CREATE SESSION`, `CREATE TABLE`, `CREATE VIEW`, `CREATE PROCEDURE`, `CREATE TRIGGER`, `CREATE SEQUENCE`) and unlimited quota on the `USERS` tablespace.

### 3.2 Application Objects Deployment (Connect as AURORA_APP)
Execute the remaining deployment assets in sequence:
```sql
ALTER SESSION SET CURRENT_SCHEMA = AURORA_APP;

-- 1. Tables (8 Relational Entities)
@database/schema/01_tables.sql

-- 2. Referential Constraints & Foreign Keys
@database/schema/02_constraints.sql

-- 3. B-Tree & Unique Performance Indexes
@database/schema/03_indexes.sql

-- 4. Stored Procedures & PL/SQL Packages (PKG_AUDIT, PKG_RULE_MANAGER, PKG_COMPLIANCE_ENGINE)
@database/packages/01_compliance_packages.sql

-- 5. Audit & Immutability Triggers
@database/triggers/01_audit_triggers.sql

-- 6. Analytical & Reporting Views
@database/views/01_reporting_views.sql

-- 7. Synthetic Test Personas & Seed Records
@database/seed/01_synthetic_seed_data.sql
```

---

## 4. Environment Configuration

AURORA LEDGER utilizes externalized configuration via system environment variables, local `.env` files, or safe built-in defaults:

| Variable | Default Value | Description |
| :--- | :--- | :--- |
| `SERVER_PORT` (or `PORT`) | `8080` | Port for Java HTTP REST Server |
| `AURORA_DB_HOST` | `localhost` | Hostname of the Oracle database server |
| `AURORA_DB_PORT` | `1521` | TNS listener TCP port |
| `AURORA_DB_SERVICE` | `FREEPDB1` | Pluggable Database (PDB) service name |
| `AURORA_DB_USER` | `AURORA_APP` | Application database schema username |
| `AURORA_DB_PASSWORD` | *(empty string)* | Application database schema password |
| `AURORA_DB_URL` | *(constructed)* | Custom JDBC connection string override |
| `AURORA_CORS_ORIGINS` | `http://localhost:3000,http://localhost:8080` | Comma-delimited list of permitted CORS origins |

> [!TIP]  
> If connecting to Oracle with a local password, set `AURORA_DB_PASSWORD` in your terminal session before launching the backend:
> ```cmd
> set AURORA_DB_PASSWORD=YourSecurePassword
> ```

---

## 5. Backend Build Instructions

The backend requires no Maven or Gradle dependencies. It compiles purely via `javac` using the bundled Oracle JDBC driver `backend/lib/ojdbc11.jar`.

### Option A: Automated Build Script (Recommended)
From the project workspace root:
```cmd
cd backend
build.bat
```

### Option B: Manual Compilation via Oracle JDK 11
From the project root in PowerShell:
```powershell
$javac = "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\javac.exe"
& $javac -encoding UTF-8 -cp "backend\lib\ojdbc11.jar" -d "backend\bin" (Get-ChildItem -Recurse backend\src\*.java | ForEach-Object { $_.FullName })
```
A successful compilation outputs `[BUILD] SUCCESS` and writes `.class` files into `backend/bin`.

---

## 6. Backend Startup Instructions

### Option A: Standard Batch Runner
From the `backend` directory:
```cmd
run.bat
```

### Option B: Direct Command Line Launch
From the workspace root:
```powershell
$java = "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe"
& $java -cp "backend\bin;backend\lib\ojdbc11.jar" com.aurora.ledger.Main
```

### Expected Startup Output
```
====================================================================
  AURORA LEDGER — Privacy Compliance & Data Governance Platform
====================================================================
[CONFIG] Server Port:       8080
[CONFIG] Database Host:     localhost
[CONFIG] Database Port:     1521
[CONFIG] Database Service:  FREEPDB1
[CONFIG] Database User:     AURORA_APP
[CONFIG] JDBC URL:          jdbc:oracle:thin:@localhost:1521/FREEPDB1
[SERVER] Initializing ConnectionFactory...
[SERVER] Starting AuroraHttpServer on port 8080...
[SERVER] Routes registered:
  - GET, OPTIONS  /api/health
  - POST, OPTIONS /api/auth/login
  - POST, OPTIONS /api/auth/logout
  - GET, OPTIONS  /api/auth/me
  - GET, OPTIONS  /api/user/data, /api/user/dashboard, /api/user/requests
  - GET, OPTIONS  /api/admin/kpis, /api/admin/users, /api/admin/user-data
  - GET, POST, OPTIONS /api/admin/requests, /api/admin/requests/{id}/evaluate, /api/admin/requests/{id}/process
  - GET, PUT, OPTIONS  /api/admin/retention-rules
  - GET, POST, OPTIONS /api/admin/legal-holds
  - GET, OPTIONS  /api/admin/audit-logs
[SERVER] Service successfully listening on http://localhost:8080
```

---

## 7. Frontend Startup Instructions

The frontend is served via an integrated Node.js HTTP server that hosts static assets and proxies API requests to the Java backend.

From the project root:
```cmd
start-frontend.bat
```
Or directly via Node.js:
```cmd
node frontend/server.js
```

### Expected Startup Output
```
AURORA LEDGER Frontend Server running at http://localhost:3000
API Proxy Target: http://localhost:8080
Serving:
  - Portal Hub:        http://localhost:3000/
  - User Portal:       http://localhost:3000/user-portal/
  - Admin Panel:       http://localhost:3000/admin-panel/
```

---

## 8. Browser Access & Verification URLs

Open a standard modern web browser (Chrome, Edge, Firefox):

| Destination | Browser URL | Primary Functions |
| :--- | :--- | :--- |
| **Portal Hub** | `http://localhost:3000/` | Single sign-on entry point, persona switcher, system navigation |
| **User Portal** | `http://localhost:3000/user-portal/` | View personal data categories, inspect active holds, submit RTBF erasure requests, track item decisions |
| **Admin Panel** | `http://localhost:3000/admin-panel/` | Governance KPI dashboard, user data inspection, multi-gate evaluation, dry-run simulation, retention rule calibration, legal hold lifecycle, immutable audit trail |
| **Backend Health** | `http://localhost:8080/api/health` | Live JSON diagnostics and database connection probe |

---

## 9. Synthetic Test Personas & Login Credentials

AURORA LEDGER is pre-seeded with 10 synthetic test personas illustrating different GDPR Article 17 edge cases:

| Persona Name | Email Address | Role | Password | Compliance Test Case |
| :--- | :--- | :---: | :---: | :--- |
| **Abhishek Jadhav** | `abhishek.jadhav@test.local` | `USER` | `password123` | 100% Eligible: Wishlist, browsing, and search history only. |
| **Nilesh Sanap** | `nilesh.sanap@test.local` | `USER` | `password123` | Active Retention: Purchase and tax records subject to statutory preservation. |
| **Alijba Pathan** | `alijba.pathan@test.local` | `USER` | `password123` | Active Legal Hold: Subject to civil court subpoena (Hold #1). |
| **Anushka Tambe** | `anushka.tambe@test.local` | `USER` | `password123` | Commercial invoicing: 730-day statutory tax rule. |
| **Rajwardhan Patil** | `rajwardhan.patil@test.local` | `USER` | `password123` | Mixed Eligibility: Request #1 demonstrates 3 approved items and 3 retained items. |
| **Ankush Ikke** | `ankush.ikke@test.local` | `USER` | `password123` | Suspended Account: Verifies login rejection (`401 Unauthorized`). |
| **Vedant Joshi** | `vedant.joshi@test.local` | `USER` | `password123` | Overlapping holds: Tax authority audit hold (Hold #2). |
| **Pranav Gothwal** | `pranav.gothwal@test.local` | `USER` | `password123` | Released Hold: Previously frozen, now eligible for normal processing. |
| **AYUSH THAKUR** | `ayush.thakur@aurora.local` | `ADMIN` | `Admin@123` | Privacy Compliance Officer: Full administrative access. |
| **SRUSHTI VARADE** | `srushti.varade@aurora.local` | `ADMIN` | `Admin@123` | Chief Privacy Counsel: Full administrative access. |

> [!NOTE]  
> All passwords use salted SHA-256 (`password + saltHex`) matching pre-calculated hashes in `APP_USERS`. The frontend portal includes one-click persona quick-fill buttons for rapid demonstration.

---

## 10. Health-Check & Diagnostic Verification

To verify that the complete stack is operational:

### 10.1 Terminal Probe
```powershell
Invoke-RestMethod -Uri http://localhost:8080/api/health | ConvertTo-Json
```

### 10.2 Expected Health Payload (HTTP 200 OK)
```json
{
  "status": "UP",
  "timestamp": "2026-11-10T16:43:00.000Z",
  "version": "1.0.0",
  "database": {
    "connected": true,
    "message": "CONNECTED"
  }
}
```

---

## 11. Shutdown Instructions

### To stop servers gracefully:
1. In the terminal running the Node.js frontend server, press `Ctrl + C` (type `Y` if prompted).
2. In the terminal running the Java backend server, press `Ctrl + C`.

### To terminate background processes via PowerShell:
```powershell
Get-Process -Name java, node -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -match "AURORA" -or $_.CommandLine -match "com.aurora.ledger" } | Stop-Process -Force
```

---

## 12. Troubleshooting Common Issues

### 12.1 Oracle Connection Refused (`ORA-12541: TNS:no listener`)
- **Cause:** Oracle TNS Listener service is not running on port 1521.
- **Solution:** Verify service status via PowerShell:
  ```powershell
  sc.exe query OracleOraDB23Home1TNSListener
  ```
  If stopped, start it via elevated command prompt (`net start OracleOraDB23Home1TNSListener`).

### 12.2 Port 8080 Already in Use (`Address already in use: bind`)
- **Cause:** Another process or previous backend instance is occupying TCP port 8080.
- **Solution:** Identify and terminate the occupying process:
  ```powershell
  Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue | Select-Object OwningProcess
  ```
  Or change the port before starting:
  ```cmd
  set SERVER_PORT=8085
  run.bat
  ```

### 12.3 Port 3000 Already in Use
- **Cause:** Another frontend or dev server is using port 3000.
- **Solution:** Run on an alternate port:
  ```cmd
  set PORT=3005
  node frontend/server.js
  ```

### 12.4 Sandbox Loopback Socket Restriction (`EACCES / 0x5 Access Denied`)
- **Cause:** Windows AppContainer isolation blocks loopback TCP sockets when running inside automated sandboxes.
- **Solution:** Always run launch scripts (`backend/run.bat`, `start-frontend.bat`, and `run_integration.ps1`) outside the sandbox or with bypass permissions enabled.
