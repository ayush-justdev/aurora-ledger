# AURORA LEDGER — User Portal Interface
## Data Subject Rights & Personal Footprint Management

**Workspace Path:** `frontend/user-portal/`  
**Access URL:** `http://localhost:3000/user-portal/`  
**Required Role:** `USER` (Data Subject / Registered Persona)

---

## 1. Overview & Purpose

The **User Portal** is an intuitive, transparent self-service interface that empowers registered users to exercise their privacy rights under **GDPR Article 17 (Right to Erasure / Right to Be Forgotten)**.

The interface gives users full transparency over what personal data the platform holds, how long each category is statutorily preserved, why specific records cannot be immediately deleted, and the exact real-time progress of their erasure requests.

---

## 2. Core Functional Modules

### 2.1 Personal Data Footprint Inspection
- Fetches the user's active personal records via `GET /api/user/data`.
- Displays records grouped across normalized categories (Browsing History, Search History, Wishlist, Phone Number, Physical Address, Commercial Invoices, etc.).
- Transparently displays the statutory retention duration, legal preservation basis, and anchor date for each category.

### 2.2 Active Legal Hold Transparency Cards
- If a user's records are frozen under an active judicial subpoena, tax audit notice, or regulatory hold (e.g. Charlie Disputed or George MultiHold), a prominent warning banner explains that legal obligations supersede personal erasure requests.

### 2.3 Right to Erasure Request Submission
- Provides a formal request submission form (`POST /api/user/requests`).
- Requires a non-blank reason justifying the erasure request.
- Invokes Oracle PL/SQL package procedure `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST` in a single atomic transaction.
- **Duplicate Prevention:** If the user already has an active deletion request in `PENDING` or `PROCESSING` status, the backend rejects duplicate submissions with `409 Conflict`, which the UI displays as an informational alert.

### 2.4 Deletion Request Tracking & Timeline
- Retrieves the user's past and current requests via `GET /api/user/requests`.
- Displays request status badges (`PENDING`, `PROCESSING`, `COMPLETED`, `REJECTED`) and submission timestamps.

### 2.5 Item Decision Breakdown
- Clicking a request opens an item-by-item breakdown from `DELETION_REQUEST_ITEMS`.
- Displays which snapshotted items were `APPROVED` for deletion (retention expired) vs. `RETAINED` (within active statutory retention or under legal hold).

---

## 3. Security & Anti-IDOR Architecture

- **Session-Derived Identity:** All data retrieval and request submissions derive the caller's user identity strictly from the validated Bearer token via `AuthPrincipal.getUserId()`.
- **Zero Cross-Tenant Snooping:** Client-side route parameters or body-supplied user IDs are strictly ignored or validated against the principal. Any attempt by User 1 to query User 2's data returns `403 Forbidden`.
- **Credential Protection:** Passwords, hashes, and salts are never returned by the backend and never stored in client-side storage.

---

## 4. Visual Design System & Desktop Viewports

The User Portal implements the project's **Aurora Obsidian** design system:
- Light Theme (Frosted Aurora):
  - Canvas: Frosted Blue-Gray (`#E9EEF5`)
  - Glass Surfaces: Soft Pearl Glass (`rgba(248, 250, 253, 0.85)`)
  - Secondary Surface: Slate Tint (`#EDF2F8`)
  - Primary Text: Deep Navy Slate (`#1D293B`)
  - Accents: Steel Blue (`#5479B8`), Iris (`#758CCB`), Teal (`#438F8A`)
  - Borders: Thin Translucent Slate (`rgba(91, 112, 145, 0.18)`)
- Dark Theme (Midnight Aurora):
  - Canvas: Deep Midnight (`#0B1120`)
  - Glass Surfaces: Midnight Glass (`rgba(21, 31, 49, 0.82)`)
  - Secondary Surface: Deep Slate (`#1C2940`)
  - Primary Text: Bright Frosted Blue (`#E8EEF8`)
  - Accents: Sky Blue (`#89A9E8`), Lavender (`#A6A0E5`), Mint Teal (`#78C5B6`)
  - Borders: Translucent Frosted Border (`rgba(164, 185, 220, 0.16)`)

### Desktop Viewports Verified
1. **1366 × 768 (Standard Laptop):** Clean single-column layout within a 1360px centered container, responsive metrics grid, and horizontal table scroll wrappers (`.table-container { overflow-x: auto; }`).
2. **1920 × 1080 (Full HD Workstation):** Generous breathing room, crisp typography hierarchy, and centered visual alignment.

---

## 5. File Structure & Component Layout

```text
frontend/user-portal/
├── index.html        # Semantic HTML5 layout and modal containers
├── user-portal.css   # Aurora Obsidian visual theme and responsive styles
├── user-portal.js    # Data loading, request submission, and DOM updates
└── README.md         # Component documentation
```

### Integration with Shared Client
All HTTP communication is routed through `../shared/api.js`. If the backend service is offline, the interface displays an informative banner and can seamlessly fall back to local mock data for offline demonstrations.
