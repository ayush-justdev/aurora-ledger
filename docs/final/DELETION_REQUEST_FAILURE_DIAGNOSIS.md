# AURORA LEDGER — Deletion Request Failure: Root Cause Diagnostic Report

**Project:** AURORA LEDGER — Right to Be Forgotten Compliance Engine  
**Workspace:** `C:\Users\LENOVO\Documents\CPs\Complete-Project`  
**Investigation Mode:** Strictly Read-Only Diagnostic Audit  
**Date:** November 17, 2026  
**Status:** Completed Diagnostic — Awaiting User Approval Before Implementation  

---

## Executive Summary

A comprehensive, end-to-end trace of the Article 17 Deletion Request submission pipeline was conducted across all application tiers (DOM & Event Listeners, CSS Rendering Engine, Client State & API Dispatcher, Mock In-Memory Engine, Java SE 11 HTTP Handlers, JDBC DAO Layer, and Oracle AI Database 26ai PL/SQL Stored Packages).

The investigation revealed that submitting a deletion request fails in **both Mock Mode and Live Mode**, but the failure operates across **two distinct architectural layers**:

1. **Universal Frontend Presentation Blocker (Affects BOTH Mock Mode & Live Mode in Web UI):**  
   The primary action button `#submitErasureBtn` invokes `openRequestModal()`, which executes `classList.add("active")` on `#requestModal`. In `frontend/shared/styles.css` (line 848), `.modal-overlay` is defined with `display: none;`, but **no CSS rule exists anywhere in the application for `.modal-overlay.active`**. As a result, clicking the button never displays the modal. The user cannot see the form, enter a reason, or submit a request via the interface.

2. **Authoritative Engine & Database Constraint Blocker (Affects Live Mode & Persona Switching):**  
   If the UI modal defect is bypassed (or requests are submitted via API), Live Mode fails for the default demo personas (**User 1 - Alice Active** and **User 5 - Evan Mixed**) because both users **already have active deletion requests** in the live Oracle database (`DELETION_REQUESTS` holds Request #1 in `PROCESSING` for User 5 and Request #23 in `PENDING` for User 1).  
   The Oracle package procedure `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST` strictly enforces GDPR single-active-request integrity (`ORA-20014: 'An active deletion request already exists for this user.'`). The Java backend maps this to `409 Conflict`, which triggers an alert in `user-portal.js`: `"Deletion Request Refused: An active deletion request already exists for this user."`.

---

## 1. End-to-End Submission Pipeline Architecture

```mermaid
flowchart TD
    subgraph UI_Tier ["Frontend UI Tier (User Portal)"]
        A["User clicks '#submitErasureBtn'<br/>('Submit Erasure Request')"] --> B["openRequestModal()<br/>user-portal.js:446"]
        B -- "classList.add('active')" --> C{"CSS Check<br/>.modal-overlay.active"}
        C -- "MISSING CSS RULE<br/>(computed: display: none)" --> D["💥 UI BLOCKER<br/>Modal never appears on screen"]
        C -. "If display: flex applied" .-> E["User Enters Reason in<br/>#requestReasonInput"]
        E --> F["Form Submit: handleRequestSubmission(e)<br/>user-portal.js:461"]
        F --> G{"Reason Valid?<br/>length >= 5"}
        G -- "No" --> G1["alert('Please enter substantive legal reason')"]
        G -- "Yes" --> H{"Account Status<br/>== 'ACTIVE'?"}
        H -- "No (e.g. Fiona ID 6)" --> H1["alert('Account is suspended or inactive')"]
        H -- "Yes" --> I{"Inspection Mode<br/>isInspectionMode == true?"}
        I -- "Yes" --> I1["alert('Administrative inspection mode is read-only')"]
        I -- "No" --> J["AuroraAPI.submitDeletionRequest(userId, reason)<br/>api.js:457"]
    end

    subgraph Mode_Branch ["Mode Dispatcher (api.js)"]
        J --> K{"AuroraAPI.mode"}
    end

    subgraph Mock_Tier ["Mock Execution Tier"]
        K -- "'mock'" --> L["AuroraComplianceEngine.submitDeletionRequest(userId, reason)<br/>mock-data.js:284"]
        L --> M["Validate User Status == 'ACTIVE'"]
        M --> N["Generate Request ID & Push to state.requests"]
        N --> O["Snapshot User Records into state.requestItems"]
        O --> P["Log Audit Event & Save State"]
        P --> Q["Return newRequest (Status: PENDING)"]
    end

    subgraph Live_Tier ["Live Execution Tier"]
        K -- "'live'" --> R["ensureAuthenticated(userId)<br/>Bearer Token verified"]
        R --> S["HTTP POST /api/user/requests<br/>Body: { reason }"]
        S --> T["AuroraHttpServer -> UserPortalHandler.java:149"]
        T --> U["AuthMiddleware: Authenticate Caller<br/>Enforce Caller ID == User ID"]
        U --> V["UserPortalDao.submitDeletionRequest(callerId, reason)<br/>UserPortalDao.java:122"]
        V --> W["CallableStatement:<br/>BEGIN PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST(?, ?, ?); END;"]
    end

    subgraph Oracle_Tier ["Oracle 26ai Database Engine"]
        W --> X{"PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST<br/>01_compliance_packages.sql:414"}
        X -- "Check 1: Reason Blank?" --> X1["ORA-20011 -> 400 Bad Request"]
        X -- "Check 2: Status != 'ACTIVE'?" --> X2["ORA-20013 -> 400 Bad Request"]
        X -- "Check 3: Active Request Exists?<br/>(User 1 & User 5 already have PENDING/PROCESSING)" --> X3["💥 ORA-20014<br/>'An active deletion request already exists'"]
        X -- "Check 4: Data Items == 0?" --> X4["ORA-20015 -> 422 Unprocessable"]
        X -- "All Checks Pass" --> Y["INSERT INTO DELETION_REQUESTS<br/>Snapshot into DELETION_REQUEST_ITEMS<br/>PKG_AUDIT.LOG_EVENT"]
        Y --> Z["HTTP 201 Created -> UI Toast Success"]
        X3 --> AA["UserPortalHandler: handleSqlException (code 20014)<br/>HTTP 409 Conflict"]
        AA --> AB["user-portal.js catch block:<br/>alert('Deletion Request Refused: An active deletion request already exists for this user.')"]
    end
```

---

## 2. Investigation of Potential Failure Points

Each hypothesized failure point specified in the investigation protocol was verified against the actual codebase and runtime configuration:

| Category | Potential Failure Point | Verification Result | Evidence & Findings |
|---|---|---|---|
| **UI / DOM** | Missing or incorrectly bound submit handler | **Partially Intact / Blocked by CSS** | Button has `onclick="openRequestModal()"` ([index.html#L89](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/frontend/user-portal/index.html#L89)) and form has `onsubmit="handleRequestSubmission(event)"` ([index.html#L215](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/frontend/user-portal/index.html#L215)). Both functions are properly exposed to `window`. |
| **CSS Rendering** | Modal overlay visibility and display styles | **DEFECTIVE (Root Cause 1)** | `.modal-overlay` has `display: none;` ([styles.css#L848](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/frontend/shared/styles.css#L848)). `openRequestModal()` adds class `active` ([user-portal.js#L451](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/frontend/user-portal/user-portal.js#L451)), but **no CSS rule for `.modal-overlay.active` exists anywhere**. Modal remains invisible. |
| **UI Form Fields** | Incorrect form field IDs or element binding | **Verified Correct** | Textarea has `id="requestReasonInput"` matching `document.getElementById("requestReasonInput")` in `openRequestModal()` and `handleRequestSubmission()`. |
| **Payload Schema** | Property mismatch between frontend & backend | **Verified Correct** | `api.js` sends `{ reason }` ([api.js#L467](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/frontend/shared/api.js#L467)). `UserPortalHandler.java` reads `payload.get("reason")` ([UserPortalHandler.java#L375](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/backend/src/com/aurora/ledger/http/handler/UserPortalHandler.java#L375)). No mismatch. |
| **Authentication** | Missing session token or incorrect user ID | **Verified Correct** | `api.js` calls `this.ensureAuthenticated(userId)` ([api.js#L463](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/frontend/shared/api.js#L463)) and attaches Bearer token. `UserPortalHandler.java` validates caller ID against token. |
| **API Routing** | Incorrect base URL or HTTP route | **Verified Correct** | Frontend calls `/user/requests` on base `/api`. `AuroraHttpServer.java` binds `/api/user` ([AuroraHttpServer.java#L67](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/backend/src/com/aurora/ledger/http/AuroraHttpServer.java#L67)), which dispatches to `handleSessionUserSubroute` ([UserPortalHandler.java#L145](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/backend/src/com/aurora/ledger/http/handler/UserPortalHandler.java#L145)). |
| **CORS & HTTP** | CORS headers missing or method blocked | **Verified Correct** | CORS preflight `OPTIONS` and standard response headers (`Access-Control-Allow-Origin: *`, `Authorization`, `Content-Type`) are handled in `AuroraHttpServer.java`. |
| **Mock Engine** | In-memory method missing or broken | **Verified Correct** | `window.AuroraComplianceEngine.submitDeletionRequest(userId, reason)` exists, operates properly, and snapshots records in isolated memory. |
| **Response Parsing**| Client response field mismatch | **Verified Correct** | Backend returns `{ "status": "PENDING", "id": requestId, "requestId": requestId }`. `api.js` extracts `res.requestId || res.id`. Matches `user-portal.js` toast handler. |
| **Oracle PL/SQL** | Duplicate active request constraint | **DEFECTIVE (Root Cause 2)** | `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST` lines 442–448 raises `ORA-20014` because User 1 (Request #23 `PENDING`) and User 5 (Request #1 `PROCESSING`) already have active requests. |
| **Oracle PL/SQL** | User account status constraint | **Verified Enforcement** | `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST` line 438 raises `ORA-20013` if account is `SUSPENDED` (User 6). |
| **Oracle PL/SQL** | Active personal data records constraint | **Verified Enforcement** | `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST` line 456 raises `ORA-20015` if user has 0 unpurged records in `USER_DATA`. |

---

## 3. Mock Mode Findings

### A. The UI Blocker in Mock Mode
When running the User Privacy Portal (`frontend/user-portal/index.html`) in Mock Mode:
1. The user views their personal data footprint.
2. The user clicks `<button class="btn btn-primary" id="submitErasureBtn" onclick="openRequestModal()">Submit Erasure Request</button>`.
3. `openRequestModal()` runs:
   ```javascript
   // frontend/user-portal/user-portal.js:451
   document.getElementById("requestModal").classList.add("active");
   document.getElementById("requestReasonInput").value = "I am formally requesting the erasure of all personal data eligible under GDPR Article 17.";
   ```
4. In `frontend/shared/styles.css` (line 848):
   ```css
   .modal-overlay {
     position: fixed;
     inset: 0;
     background-color: rgba(11, 15, 25, 0.72);
     backdrop-filter: blur(10px);
     -webkit-backdrop-filter: blur(10px);
     display: none;
     align-items: center;
     justify-content: center;
     z-index: 10000;
     padding: 1.5rem;
   }
   ```
5. Grepping across the entire frontend stylesheet base confirms **zero occurrences** of `.modal-overlay.active` or `#requestModal.active`.
6. Computed CSS style on `#requestModal` remains `display: none;`. The dialog is never displayed.
7. Consequently, in normal browser operation, **no user can submit a request in Mock Mode because the submission dialog is physically unreachable**.

### B. Isolated In-Memory Engine Execution
When the form validation and mock engine are tested directly in an isolated memory harness without the UI CSS bug:
- **Active Personas (User 1 - Alice, User 2 - Bob, User 5 - Evan):**  
  `window.AuroraComplianceEngine.submitDeletionRequest(userId, reason)` succeeds completely. It increments the request ID, snapshots all active personal data items into `state.requestItems`, writes an immutable audit log entry, and returns `{ id: 2, status: "PENDING", ... }`.
- **Suspended Personas (User 6 - Fiona):**  
  `submitDeletionRequest` throws: `"Only active users may submit Article 17 erasure requests."`. `user-portal.js` line 483 alerts: `"Account is suspended or inactive. Article 17 erasure requests cannot be filed."`.
- **Admin Inspection Mode (`isInspectionMode == true`):**  
  `openRequestModal()` intercepts execution at line 447 and blocks submission:  
  `alert("Administrative inspection mode is read-only. Deletion requests cannot be filed on behalf of the inspected user.")`.

---

## 4. Live Mode Findings

### A. The UI Blocker in Live Mode
In Live Mode, the frontend uses the exact same HTML, CSS, and JS components as Mock Mode. The user is prevented from opening the modal dialog by the exact same missing CSS rule `.modal-overlay.active`.

### B. The Live Database & Backend Constraints
If the UI defect is bypassed (e.g. via direct script or API call), Live Mode encounters a second, strict compliance blocker:

#### Current Live Database Census:
- **`APP_USERS`:** 10 registered accounts.
- **`DELETION_REQUESTS`:**
  - **Request #1:** `USER_ID = 5` (Evan Mixed), `REQUEST_STATUS = 'PROCESSING'`
  - **Request #23:** `USER_ID = 1` (Alice Active), `REQUEST_STATUS = 'PENDING'`
- **`USER_DATA`:** 18 active records across users.

#### PL/SQL Package Enforcement:
When `POST /api/user/requests` is dispatched with payload `{"reason": "..."}`:
1. `UserPortalHandler.java` validates authentication and calls `userPortalDao.submitDeletionRequest(caller.getUserId(), reason)`.
2. `UserPortalDao.java` invokes `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST`:
   ```sql
   -- database/packages/01_compliance_packages.sql:442-448
   SELECT COUNT(*) INTO V_ACTIVE_COUNT
   FROM DELETION_REQUESTS
   WHERE USER_ID = P_USER_ID AND REQUEST_STATUS IN ('PENDING', 'PROCESSING');

   IF V_ACTIVE_COUNT > 0 THEN
       RAISE_APPLICATION_ERROR(-20014, 'An active deletion request already exists for this user.');
   END IF;
   ```
3. For both **User 1 (Alice)** and **User 5 (Evan)**, `V_ACTIVE_COUNT > 0`.
4. Oracle raises:
   `ORA-20014: An active deletion request already exists for this user.`
5. `UserPortalHandler.java` handles `code == 20014`:
   ```java
   // backend/src/com/aurora/ledger/http/handler/UserPortalHandler.java:405-408
   case 20014:
       // Active request already in progress
       sendConflict(exchange, "An active deletion request already exists for this user.");
       break;
   ```
6. The client receives HTTP `409 Conflict`.
7. `user-portal.js` catches the error and executes:
   ```javascript
   // frontend/user-portal/user-portal.js:490-492
   } catch (err) {
     const msg = (err.data && (err.data.message || err.data.error)) || err.message;
     alert("Deletion Request Refused:\n\n" + msg);
   }
   ```
8. The user sees:
   `Deletion Request Refused:`  
   `An active deletion request already exists for this user.`

---

## 5. Root Cause Analysis: Shared vs. Separate Causes

### Shared Root Cause (Tier 1 — Frontend Presentation)
- **Origin:** CSS styling regression introduced during visual polish / executive design modernization.
- **Mechanism:** In `frontend/shared/styles.css` (lines 848–859), `.modal-overlay` was refactored to `display: none;`. In the previous baseline (`backup_before_cleanup/frontend/shared/styles.css` lines 634–651), `.modal-overlay` had an explicit `.modal-overlay.active` companion rule (`opacity: 1; pointer-events: auto;`). In the current `styles.css`, `.modal-overlay.active` was completely omitted.
- **Impact:** Affects **BOTH** Mock Mode and Live Mode identically. The user clicks "Submit Erasure Request", but no modal appears.

### Mode-Specific Root Cause (Tier 2 — Live Database State & Business Logic)
- **Origin:** Authoritative GDPR Article 17 single-active-request constraint enforced by Oracle 26ai PL/SQL package `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST`.
- **Mechanism:** In the live Oracle database, test transactions already created Request #1 (`PROCESSING` for User 5) and Request #23 (`PENDING` for User 1). A user cannot have two concurrent deletion requests open under statutory compliance rules.
- **Impact:** Affects Live Mode when attempting to submit for User 1 or User 5, resulting in `ORA-20014` and HTTP `409 Conflict`.

---

## 6. Affected Files and Exact Code Locations

| File | Exact Lines | Nature of Issue |
|---|---|---|
| `frontend/shared/styles.css` | [Lines 848–859](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/frontend/shared/styles.css#L848-L859) | Missing `.modal-overlay.active { display: flex !important; }` rule. `.modal-overlay` remains `display: none;`. |
| `frontend/user-portal/user-portal.js` | [Lines 446–459](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/frontend/user-portal/user-portal.js#L446-L459) | `openRequestModal()` and `closeRequestModal()` rely solely on `classList.add("active")` / `classList.remove("active")`, unlike `openResetConfirmModal()` which safely uses `.style.display = "flex"`. |
| `database/packages/01_compliance_packages.sql` | [Lines 442–448](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/database/packages/01_compliance_packages.sql#L442-L448) | `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST` enforces `ORA-20014` when `V_ACTIVE_COUNT > 0`. |
| `backend/src/com/aurora/ledger/http/handler/UserPortalHandler.java` | [Lines 405–408](file:///c:/Users/LENOVO/Documents/CPs/Complete-Project/backend/src/com/aurora/ledger/http/handler/UserPortalHandler.java#L405-L408) | Catches `ORA-20014` and maps it to `409 Conflict` (Working correctly as designed). |

---

## 7. Recommended Minimal Safe Fix

To restore full functionality while strictly preserving database safety, immutability, and GDPR business rules, two targeted adjustments are recommended:

### Correction A: Restore Modal CSS & Display Toggle (Frontend Fix)
1. **In `frontend/shared/styles.css`** (immediately following line 859):
   Add the missing activation rule:
   ```css
   .modal-overlay.active {
     display: flex !important;
   }
   ```
2. **In `frontend/user-portal/user-portal.js`** (lines 446–459):
   Align `openRequestModal()` and `closeRequestModal()` with the defensive pattern already used by `openResetConfirmModal()`:
   ```javascript
   function openRequestModal() {
     if (isInspectionMode) {
       alert("Administrative inspection mode is read-only. Deletion requests cannot be filed on behalf of the inspected user.");
       return;
     }
     const modal = document.getElementById("requestModal");
     if (modal) {
       modal.classList.add("active");
       modal.style.display = "flex";
     }
     document.getElementById("requestReasonInput").value = "I am formally requesting the erasure of all personal data eligible under GDPR Article 17.";
   }

   function closeRequestModal() {
     const modal = document.getElementById("requestModal");
     if (modal) {
       modal.classList.remove("active");
       modal.style.display = "none";
     }
   }
   ```
   *(This provides dual protection: works via CSS class and guarantees DOM visibility even if stylesheet loading is delayed).*

### Correction B: Live Mode Persona Handling & User Feedback
1. **Persona Awareness:**  
   In Live Mode, when demonstrating new deletion request submission:
   - For demo personas that already have an active request (User 1 with Request #23 or User 5 with Request #1), the system is behaving **100% correctly and in compliance with GDPR rules** by refusing duplicate requests.
   - To demonstrate a fresh submission in Live Mode without altering existing database records, a user persona with active data but no existing active request (e.g., User 2 or User 4) can be selected on the Portal Hub.
2. **Enhanced UI Guidance in User Portal:**  
   When a user already has an active request (`requests.some(r => r.status === 'PENDING' || r.status === 'PROCESSING')`), disable or badge the `#submitErasureBtn` with tooltip `"Active request in progress — additional requests barred under GDPR Art. 17"`. This prevents confusion before the user clicks.

---

## 8. Safe Verification Plan (Post-Approval)

Once approved by the user, verification will proceed according to the following strict safety protocols:

1. **Step 1 (CSS & DOM Verification — Zero Database Activity):**
   - Open User Portal in browser.
   - Click "Submit Erasure Request".
   - Verify modal smoothly transitions to visible state (`display: flex`).
   - Click "Cancel" and verify modal closes (`display: none`).
2. **Step 2 (Mock Mode Functional Verification):**
   - In Mock Mode, submit a request with a valid legal justification.
   - Verify toast appears: `"Request #X successfully registered! Snapshotted for evaluation."`.
   - Verify new request appears in "Active Erasure Requests" list.
   - Use "Reset Demo Data" and verify clean recovery.
3. **Step 3 (Live Mode Read-Only Verification):**
   - In Live Mode, inspect existing requests for User 1 and User 5.
   - Confirm that attempting to submit for an active-request user gracefully surfaces the `409 Conflict` explanation.
   - **Strict Database Boundary:** No deletion requests will be committed to the Oracle database, no legal holds will be touched, and no immutable audit logs will be altered.

---

**STOP: Diagnosis Complete.**  
No source code, database records, schema, or configuration files have been modified. Implementation is held pending user review and approval.
