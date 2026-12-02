# AURORA LEDGER — Compliance Admin Panel
## Privacy Compliance & Data Governance Web Interface

**Workspace Path:** `frontend/admin-panel/`  
**Access URL:** `http://localhost:3000/admin-panel/`  
**Required Role:** `ADMIN` (Compliance Officer / Data Protection Officer)

---

## 1. Overview & Purpose

The **Compliance Admin Panel** is an enterprise-grade web interface designed for privacy administrators, compliance officers, and legal counsel. It provides oversight and operational control over the automated Right to Be Forgotten (GDPR Article 17) engine implemented in Oracle AI Database 26ai Free.

The interface allows authorized officers to:
- Monitor platform-wide compliance KPIs and deletion queues.
- Inspect snapshotted personal data items submitted for erasure.
- Trigger authoritative multi-gate evaluation against active holds and statutory rules.
- Execute controlled dry-run simulations and authorized live soft-purge operations.
- Calibrate statutory retention durations per data category.
- Manage the lifecycle of judicial and regulatory legal holds (freeze/release).
- Review the immutable compliance audit journal.
- Inspect any individual user's personal data footprint.

---

## 2. Core Functional Modules

### 2.1 Executive KPI Metrics Dashboard
Aggregates real-time compliance metrics via `GET /api/admin/kpis`:
- **Total Requests:** Volume of erasure requests submitted across all users.
- **Total Snapshotted Items:** Total personal data items under compliance evaluation.
- **Approved for Erasure:** Items where statutory retention has expired and no holds apply.
- **Retained by Law:** Items preserved under statutory retention windows or legal holds.
- **Anonymized / Purged:** Items permanently redacted via live execution.
- **Active Legal Holds:** Judicial or tax freezes currently superseding erasure.

### 2.2 Requests Queue & Item Inspection
- Displays all requests from `VW_DELETION_REQUEST_SUMMARY` with status badges (`PENDING`, `PROCESSING`, `COMPLETED`, `REJECTED`).
- Supports query filtering by user ID (`GET /api/admin/requests?userId={id}`).
- Clicking any request opens the **Request Inspection Modal**, displaying header metadata and each snapshotted data item with category, sensitivity level, current decision, and justification.

### 2.3 Multi-Gate Evaluation Modal
- Dispatches `POST /api/admin/requests/{id}/evaluate` to invoke `PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS`.
- Evaluates Gate 1 (Active Legal Holds) and Gate 2 (Statutory Retention Expiration).
- Dynamically updates item status chips to `APPROVED` or `RETAINED` with authoritative legal reasons.

### 2.4 Controlled Processing Modal (Dry-Run vs. Live)
- Dispatches `POST /api/admin/requests/{id}/process`.
- **Default Simulation Mode (`dryRun: true`):** Simulates purge outcomes, verifies pre-execution hold checks, and logs audit events without altering a single personal record.
- **Live Execution Mode (`dryRun: false`):** Requires explicit operator confirmation. Irreversibly soft-purges approved records (`DATA_VALUE = '[PURGED_RTBF_VERIFIED]'`, `IS_PURGED = 1`), marks the master request `COMPLETED`, and deactivates the user account.

### 2.5 Statutory Retention Rules Manager
- Displays all 9 standardized personal data categories from `RETENTION_RULES`.
- Allows privacy officers to update retention duration days and active status via `PUT /api/admin/retention-rules/{categoryCode}`, invoking `PKG_RULE_MANAGER.SET_RETENTION_RULE`.

### 2.6 Legal Holds Governance
- Manages judicial, litigation, or regulatory freezes via `PKG_RULE_MANAGER`.
- Supports creating holds across three granular scopes:
  - `USER_LEVEL`: Freezes the user's entire footprint.
  - `CATEGORY_LEVEL`: Freezes all records in a category for the user.
  - `ITEM_SPECIFIC`: Freezes an individual data item.
- Supports one-click hold release via `POST /api/admin/legal-holds/{id}/release`.

### 2.7 Immutable Audit Trail Viewer
- Queries tamper-evident compliance audit records from `VW_COMPLIANCE_AUDIT_TRAIL` via `GET /api/admin/audit-logs`.
- Displays action type, timestamp, operator ID, affected user ID, and reason.

### 2.8 User Directory & Personal Data Inspection
- Lists registered personas from `APP_USERS` via `GET /api/admin/users`.
- Clicking "Inspect Data" calls `GET /api/admin/user-data?userId={id}` to display all personal data records for the selected persona.

---

## 3. Visual Design System & Desktop Viewports

The interface follows the project's **Aurora Obsidian** design system:
- **Light Theme (Frosted Aurora):**
  - Main background: `#E9EEF5`
  - Primary surface: `#F8FAFD` (Frosted glass `rgba(248, 250, 253, 0.85)`)
  - Secondary surface: `#EDF2F8`
  - Primary text: `#1D293B`
  - Secondary text: `#68778D`
  - Accents: `#5479B8` (Primary), `#758CCB` (Secondary), `#438F8A` (Teal)
  - Translucent border: `rgba(91, 112, 145, 0.18)`
- **Dark Theme (Midnight Aurora):**
  - Main background: `#0B1120`
  - Primary surface: `#151F31` (Midnight glass `rgba(21, 31, 49, 0.82)`)
  - Secondary surface: `#1C2940`
  - Primary text: `#E8EEF8`
  - Secondary text: `#9EADC2`
  - Accents: `#89A9E8` (Primary), `#A6A0E5` (Secondary), `#78C5B6` (Teal)
  - Translucent border: `rgba(164, 185, 220, 0.16)`

### Desktop Viewports Verified
1. **1366 × 768 (Standard Corporate Laptop):** Centered 1360px maximum width container, 4-card auto-fit KPI grid, horizontally scrollable data tables (`.table-container { overflow-x: auto; }`), and bounded modal dialogs with backdrop blur (`max-height: 85vh; overflow-y: auto;`).
2. **1920 × 1080 (Full HD Workstation):** Spacious presentation with balanced visual margins, enhanced breathing room, and zero horizontal drift.

---

## 4. Architecture & File Structure

```text
frontend/admin-panel/
├── index.html        # Semantic HTML5 single-page application structure
├── admin-panel.css   # Responsive layout rules, Aurora Obsidian design tokens, modal styles
├── admin-panel.js    # Client-side controller, modal rendering, API dispatch
└── README.md         # Component documentation
```

### API Integration
All network requests are dispatched through `../shared/api.js`. The adapter automatically injects the `Authorization: Bearer <token>` header, handles 401 token invalidation, and provides graceful fallback when the backend is offline.
