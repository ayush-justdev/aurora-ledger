# AURORA LEDGER — REST API CONTRACT SPECIFICATION
## Comprehensive Endpoints, Request/Response Schemas & Database Mappings

**Project Identity:** Automated Right to Be Forgotten Compliance Engine (**AURORA LEDGER**)  
**Subtitle:** Privacy Compliance & Data Governance Platform  
**Target Schema:** `AURORA_APP` | **Database:** Oracle AI Database 26ai Free (`FREEPDB1`)  
**Base URL:** `http://localhost:8080`  
**Communication Protocol:** HTTP/1.1 | **Content-Type:** `application/json; charset=UTF-8`  
**Document Date:** 2026-11-05  
**Status:** `APPROVED CONTRACT`

---

### Table of Contents
1. [General Conventions & Status Codes](#1-general-conventions--status-codes)
2. [Authentication & Session Endpoints](#2-authentication--session-endpoints)
3. [End-User Privacy Endpoints (Role: USER)](#3-end-user-privacy-endpoints-role-user)
4. [Compliance Administrator Endpoints (Role: ADMIN)](#4-compliance-administrator-endpoints-role-admin)
5. [System & Diagnostic Endpoints](#5-system--diagnostic-endpoints)
6. [Strict User-Data Isolation Matrix](#6-strict-user-data-isolation-matrix)

---

### 1. General Conventions & Status Codes

#### 1.1 HTTP Headers
- **Request:**  
  `Content-Type: application/json` (Required for `POST`, `PUT`, `PATCH`)  
  `Authorization: Bearer <session_token>` (Required for all protected endpoints)
- **Response:**  
  `Content-Type: application/json; charset=UTF-8`  
  `X-Content-Type-Options: nosniff`  
  `X-Frame-Options: DENY`

#### 1.2 Standard HTTP Status Codes
| Code | Meaning | Usage |
| :---: | :--- | :--- |
| `200` | OK | Successful `GET`, `PUT`, or evaluated `POST` operation. |
| `201` | Created | Resource successfully created (e.g. deletion request submitted, hold created). |
| `204` | No Content | Successful operation with no return payload (e.g. `OPTIONS` preflight, logout). |
| `400` | Bad Request | Malformed JSON, missing required fields, or validation constraint failure. |
| `401` | Unauthorized | Missing, expired, or invalid session token. |
| `403` | Forbidden | Authenticated user lacks required role or attempted cross-user data access. |
| `404` | Not Found | Requested entity (request ID, user ID, rule) does not exist. |
| `405` | Method Not Allowed | Request used an unsupported HTTP verb for that path. |
| `500` | Internal Server Error | Unhandled server error. Error message is sanitized; no stack traces leaked. |
| `503` | Service Unavailable | Database unreachable or JDBC connection timeout. |

#### 1.3 Uniform Error Schema
```json
{
  "error": "Short Error Identifier",
  "message": "Human-readable explanation of failure.",
  "status": 400,
  "timestamp": "2026-11-05T15:00:00Z"
}
```

---

### 2. Authentication & Session Endpoints

#### 2.1 User / Admin Login
- **Endpoint:** `POST /api/auth/login`
- **Role Required:** `PUBLIC` (No token required)
- **Database Mapping:** Reads `APP_USERS` where `EMAIL = ?` and `ACCOUNT_STATUS = 'ACTIVE'`.
- **Request Headers:** `Content-Type: application/json`
- **Request Body:**
  ```json
  {
    "email": "abhishek.jadhav@test.local",
    "password": "Password123!"
  }
  ```
- **Validation Rules:**
  - `email`: Non-empty, valid email format, max 150 chars.
  - `password`: Non-empty, max 100 chars.
- **Success Response (`200 OK`):**
  ```json
  {
    "token": "4f8a9b2c1d3e5f7a0b2c4d6e8f1a3b5c7d9e1f3a5b7c9d1e3f5a7b9c1d3e5f7a",
    "user": {
      "userId": 1,
      "email": "abhishek.jadhav@test.local",
      "fullName": "Abhishek Jadhav",
      "role": "USER",
      "accountStatus": "ACTIVE"
    },
    "expiresAt": "2026-11-05T19:00:00Z"
  }
  ```
- **Error Codes:** `400 Bad Request` (Missing fields), `401 Unauthorized` (Invalid credentials or inactive account), `500 Internal Error`.

---

#### 2.2 User / Admin Logout
- **Endpoint:** `POST /api/auth/logout`
- **Role Required:** `USER` or `ADMIN`
- **Database Mapping:** None (In-memory session invalidation).
- **Request Headers:** `Authorization: Bearer <session_token>`
- **Request Body:** None.
- **Success Response (`200 OK`):**
  ```json
  {
    "status": "SUCCESS",
    "message": "Session invalidated successfully."
  }
  ```
- **Error Codes:** `401 Unauthorized` (Invalid token).

---

#### 2.3 Current Authenticated Session Profile
- **Endpoint:** `GET /api/auth/me`
- **Role Required:** `USER` or `ADMIN`
- **Database Mapping:** Reads `APP_USERS` for authenticated `USER_ID`.
- **Request Headers:** `Authorization: Bearer <session_token>`
- **Success Response (`200 OK`):**
  ```json
  {
    "userId": 1,
    "email": "abhishek.jadhav@test.local",
    "fullName": "Abhishek Jadhav",
    "role": "USER",
    "accountStatus": "ACTIVE",
    "createdAt": "2026-11-04T12:00:00Z"
  }
  ```
- **Error Codes:** `401 Unauthorized`.

---

### 3. End-User Privacy Endpoints (Role: USER)

> [!IMPORTANT]  
> **Horizontal Isolation Rule:** Every endpoint under `/api/user/*` automatically derives the target `USER_ID` strictly from the session token. Request bodies or query parameters containing alternative user IDs are strictly ignored or rejected.

---

#### 3.1 Personal Privacy Dashboard
- **Endpoint:** `GET /api/user/dashboard`
- **Role Required:** `USER`
- **Database Mapping:** Aggregates `USER_DATA`, `DELETION_REQUESTS`, and `LEGAL_HOLDS` for the authenticated `USER_ID`.
- **Success Response (`200 OK`):**
  ```json
  {
    "userId": 1,
    "totalPersonalRecords": 3,
    "activeRecords": 3,
    "purgedRecords": 0,
    "activeLegalHolds": 0,
    "activeRequests": 0,
    "recentRequests": []
  }
  ```
- **Error Codes:** `401 Unauthorized`, `403 Forbidden`.

---

#### 3.2 Own Personal Data Inventory
- **Endpoint:** `GET /api/user/data`
- **Role Required:** `USER`
- **Database Mapping:** Queries `USER_DATA` joined with `DATA_CATEGORIES` where `USER_ID = ?`.
- **Success Response (`200 OK`):**
  ```json
  {
    "userId": 1,
    "records": [
      {
        "dataId": 1,
        "categoryCode": "BROWSING_HISTORY",
        "categoryName": "Browsing History",
        "dataValue": "Visited Product Page #404 (Wireless Keyboard)",
        "createdAt": "2026-10-11T12:00:00Z",
        "anchorDate": "2026-10-11T12:00:00Z",
        "isPurged": false,
        "isExpired": true,
        "isOnHold": false
      },
      {
        "dataId": 3,
        "categoryCode": "WISHLIST",
        "categoryName": "Saved Wishlist Items",
        "dataValue": "Saved item: USB-C Fast Charger 65W",
        "createdAt": "2026-10-16T12:00:00Z",
        "anchorDate": "2026-10-16T12:00:00Z",
        "isPurged": false,
        "isExpired": true,
        "isOnHold": false
      }
    ]
  }
  ```
- **Error Codes:** `401 Unauthorized`, `403 Forbidden`.

---

#### 3.3 Submit Deletion Request (Right to Be Forgotten)
- **Endpoint:** `POST /api/user/requests`
- **Role Required:** `USER`
- **Database Mapping:** Calls PL/SQL stored procedure:
  ```sql
  PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST(
      P_USER_ID    => :sessionUserId,
      P_REASON     => :reason,
      P_REQUEST_ID => :outRequestId
  );
  ```
- **Request Body:**
  ```json
  {
    "reason": "Exercising my Right to Erasure under GDPR Article 17."
  }
  ```
- **Validation Rules:**
  - `reason`: Required string, 5 to 300 characters.
  - User must have active records (`IS_PURGED = 0`).
  - User cannot have an active request in `PENDING` or `PROCESSING` status (`ORA-20014`).
- **Success Response (`201 Created`):**
  ```json
  {
    "status": "SUBMITTED",
    "requestId": 2,
    "userId": 1,
    "requestStatus": "PENDING",
    "reason": "Exercising my Right to Erasure under GDPR Article 17.",
    "submittedAt": "2026-11-05T15:00:00Z",
    "totalItems": 3,
    "message": "Deletion request successfully submitted and personal data items snapshotted for evaluation."
  }
  ```
- **Error Codes:** `400 Bad Request` (Missing reason or no active data), `409 Conflict` (Existing active request, mapped from `ORA-20014`), `401 Unauthorized`.

---

#### 3.4 Own Deletion Request History
- **Endpoint:** `GET /api/user/requests`
- **Role Required:** `USER`
- **Database Mapping:** Queries `DELETION_REQUESTS` where `USER_ID = ?` ordered by `REQUESTED_AT DESC`.
- **Success Response (`200 OK`):**
  ```json
  {
    "userId": 1,
    "requests": [
      {
        "requestId": 2,
        "status": "PENDING",
        "requestedAt": "2026-11-05T15:00:00Z",
        "processedAt": null,
        "totalItems": 3,
        "approvedItems": 0,
        "retainedItems": 0
      }
    ]
  }
  ```

---

#### 3.5 Specific Own Deletion Request Details
- **Endpoint:** `GET /api/user/requests/{requestId}`
- **Role Required:** `USER`
- **Database Mapping:** Queries `DELETION_REQUESTS` and `DELETION_REQUEST_ITEMS` where `REQUEST_ID = ?` AND `USER_ID = ?`.
- **Validation:** If the request exists but belongs to a different user, returns `404 Not Found` (avoids confirming existence to unauthorized callers).
- **Success Response (`200 OK`):**
  ```json
  {
    "requestId": 1,
    "userId": 5,
    "status": "PROCESSING",
    "reason": "Right to be Forgotten request: I wish to remove my personal footprint.",
    "requestedAt": "2026-11-03T12:00:00Z",
    "processedAt": null,
    "totalItems": 6,
    "approvedItems": 3,
    "retainedItems": 3,
    "items": [
      {
        "requestItemId": 1,
        "dataId": 11,
        "categoryCode": "BROWSING_HISTORY",
        "status": "APPROVED",
        "decisionReason": "Retention period of 10 days has expired; eligible for deletion."
      },
      {
        "requestItemId": 4,
        "dataId": 14,
        "categoryCode": "PHONE",
        "status": "RETAINED",
        "decisionReason": "Record is within active statutory retention window of 365 days."
      }
    ]
  }
  ```

---

#### 3.6 Category Retention & Statutory Policy Information
- **Endpoint:** `GET /api/user/retention-info`
- **Role Required:** `USER` or `ADMIN`
- **Database Mapping:** Queries `VW_RETENTION_RULE_OVERVIEW` or active `RETENTION_RULES` joined with `DATA_CATEGORIES`.
- **Success Response (`200 OK`):**
  ```json
  {
    "policies": [
      {
        "categoryCode": "BROWSING_HISTORY",
        "categoryName": "Browsing History",
        "retentionDays": 10,
        "legalBasis": "GDPR Recital 39 (Data Minimization)",
        "policyPurpose": "Performance telemetry & UX optimization"
      },
      {
        "categoryCode": "PURCHASE_HISTORY",
        "categoryName": "Commercial Purchases & Invoices",
        "retentionDays": 730,
        "legalBasis": "Statutory Commercial Code & Tax Law",
        "policyPurpose": "Commercial contract fulfillment & statutory tax accounting"
      }
    ]
  }
  ```

---

### 4. Compliance Administrator Endpoints (Role: ADMIN)

---

#### 4.1 Admin Compliance Dashboard Summary
- **Endpoint:** `GET /api/admin/dashboard`
- **Role Required:** `ADMIN`
- **Database Mapping:** Aggregates `APP_USERS`, `DELETION_REQUESTS`, `LEGAL_HOLDS`, and `AUDIT_LOGS`.
- **Success Response (`200 OK`):**
  ```json
  {
    "totalUsers": 10,
    "activeUsers": 8,
    "totalRequests": 1,
    "pendingRequests": 0,
    "processingRequests": 1,
    "completedRequests": 0,
    "activeLegalHolds": 2,
    "totalAuditEvents": 14,
    "retentionRulesActive": 9
  }
  ```

---

#### 4.2 User Management: Listing & Detail
- **Endpoint:** `GET /api/admin/users`
- **Role Required:** `ADMIN`
- **Database Mapping:** Queries `VW_USER_DATA_SUMMARY` or `APP_USERS`.
- **Query Parameters:** `?role=USER&status=ACTIVE&search=alice`
- **Success Response (`200 OK`):**
  ```json
  {
    "total": 10,
    "users": [
      {
        "userId": 1,
        "fullName": "Abhishek Jadhav",
        "email": "abhishek.jadhav@test.local",
        "role": "USER",
        "status": "ACTIVE",
        "recordCount": 3,
        "activeRecords": 3,
        "purgedRecords": 0
      }
    ]
  }
  ```

- **Endpoint:** `GET /api/admin/users/{userId}`
- **Role Required:** `ADMIN`
- **Success Response (`200 OK`):** Detailed user profile including account timestamps and hold status.

---

#### 4.3 Global Personal Data Inspection
- **Endpoint:** `GET /api/admin/user-data`
- **Role Required:** `ADMIN`
- **Database Mapping:** Queries `USER_DATA` joined with `APP_USERS` and `DATA_CATEGORIES`.
- **Query Parameters:** `?userId=1&isPurged=0`
- **Success Response (`200 OK`):** Array of all personal data records across the platform.

---

#### 4.4 Deletion Request Administration
- **Endpoint:** `GET /api/admin/requests`
- **Role Required:** `ADMIN`
- **Database Mapping:** Queries `VW_DELETION_REQUEST_SUMMARY`.
- **Query Parameters:** `?status=PROCESSING`
- **Success Response (`200 OK`):** Array of deletion requests with item status counts.

- **Endpoint:** `GET /api/admin/requests/{requestId}`
- **Role Required:** `ADMIN`
- **Database Mapping:** Detailed request view with all snapshotted items from `VW_ITEM_DECISION_REPORT`.

---

#### 4.5 Evaluate Request Items (Automated Decision Procedure)
- **Endpoint:** `POST /api/admin/requests/{requestId}/evaluate`
- **Role Required:** `ADMIN`
- **Database Mapping:** Calls PL/SQL procedure:
  ```sql
  PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS(
      P_REQUEST_ID  => :requestId,
      P_REVIEWER_ID => :sessionAdminId
  );
  ```
- **Success Response (`200 OK`):**
  ```json
  {
    "status": "EVALUATED",
    "requestId": 1,
    "requestStatus": "PROCESSING",
    "totalItems": 6,
    "approvedItems": 3,
    "retainedItems": 3,
    "message": "All snapshotted items evaluated against category retention policies and active legal holds."
  }
  ```
- **Error Codes:** `400 Bad Request` (Request not in `PENDING` status), `403 Forbidden` (Caller not admin), `404 Not Found`.

---

#### 4.6 Execute Request Processing (Dry-Run & Soft-Purge)
- **Endpoint:** `POST /api/admin/requests/{requestId}/process`
- **Role Required:** `ADMIN`
- **Database Mapping:** Calls PL/SQL procedure:
  ```sql
  PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING(
      P_REQUEST_ID  => :requestId,
      P_OPERATOR_ID => :sessionAdminId,
      P_DRY_RUN     => :dryRunFlag
  );
  ```
- **Request Body:**
  ```json
  {
    "dryRun": false
  }
  ```
- **Success Response (`200 OK`):**
  ```json
  {
    "status": "COMPLETED",
    "requestId": 1,
    "dryRun": false,
    "purgedItems": 3,
    "preservedItems": 3,
    "message": "Eligible personal data records soft-purged to [PURGED_RTBF_VERIFIED]. Immutable audit log written."
  }
  ```
- **Error Codes:** `400 Bad Request` (Request not evaluated or already completed), `403 Forbidden`, `404 Not Found`.

---

#### 4.7 Retention Rule Management
- **Endpoint:** `GET /api/admin/retention-rules`
- **Role Required:** `ADMIN`
- **Database Mapping:** Queries `VW_RETENTION_RULE_OVERVIEW`.

- **Endpoint:** `PUT /api/admin/retention-rules/{categoryCode}`
- **Role Required:** `ADMIN`
- **Database Mapping:** Calls PL/SQL procedure:
  ```sql
  PKG_RULE_MANAGER.SET_RETENTION_RULE(
      P_CATEGORY_CODE  => :categoryCode,
      P_RETENTION_DAYS => :retentionDays,
      P_IS_ACTIVE      => :isActive,
      P_ADMIN_ID       => :sessionAdminId,
      P_UPDATE_REASON  => :updateReason
  );
  ```
- **Request Body:**
  ```json
  {
    "retentionDays": 15,
    "isActive": 1,
    "updateReason": "Adjusted telemetry data retention to 15 days following legal review."
  }
  ```
- **Validation:** `retentionDays` > 0. `categoryCode` must exist in `DATA_CATEGORIES`.

---

#### 4.8 Legal Hold Management
- **Endpoint:** `GET /api/admin/legal-holds`
- **Role Required:** `ADMIN`
- **Database Mapping:** Queries `VW_LEGAL_HOLDS_ACTIVE` and historical holds in `LEGAL_HOLDS`.

- **Endpoint:** `POST /api/admin/legal-holds`
- **Role Required:** `ADMIN`
- **Database Mapping:** Calls PL/SQL procedure:
  ```sql
  PKG_RULE_MANAGER.CREATE_LEGAL_HOLD(
      P_USER_ID       => :userId,
      P_HOLD_SCOPE    => :holdScope,
      P_CATEGORY_CODE => :categoryCode,
      P_DATA_ID       => :dataId,
      P_HOLD_REASON   => :holdReason,
      P_ADMIN_ID      => :sessionAdminId,
      P_HOLD_ID       => :outHoldId
  );
  ```
- **Request Body:**
  ```json
  {
    "userId": 3,
    "holdScope": "USER_LEVEL",
    "categoryCode": null,
    "dataId": null,
    "holdReason": "Court Subpoena #SUB-2026-104: Ongoing commercial dispute litigation."
  }
  ```

- **Endpoint:** `POST /api/admin/legal-holds/{holdId}/release`
- **Role Required:** `ADMIN`
- **Database Mapping:** Calls PL/SQL procedure:
  ```sql
  PKG_RULE_MANAGER.RELEASE_LEGAL_HOLD(
      P_HOLD_ID        => :holdId,
      P_ADMIN_ID       => :sessionAdminId,
      P_RELEASE_REASON => :releaseReason
  );
  ```

---

#### 4.9 Compliance Audit Trail
- **Endpoint:** `GET /api/admin/audit-logs`
- **Role Required:** `ADMIN`
- **Database Mapping:** Queries `VW_COMPLIANCE_AUDIT_TRAIL` ordered by `ACTION_TIMESTAMP DESC`.
- **Query Parameters:** `?requestId=1&actionType=EXECUTION_COMPLETED&limit=50`
- **Success Response (`200 OK`):**
  ```json
  {
    "total": 14,
    "logs": [
      {
        "logId": 14,
        "requestId": 1,
        "actionType": "EXECUTION_COMPLETED",
        "actionDetails": "Processed request ID: 1. Purged: 3 items. Preserved: 3 items.",
        "timestamp": "2026-11-04T12:00:00Z",
        "actorUserId": 9,
        "affectedUserId": 5,
        "actionReason": "Statutory execution under GDPR Art. 17"
      }
    ]
  }
  ```

---

### 5. System & Diagnostic Endpoints

#### 5.1 System Health & Database Connectivity Probe
- **Endpoint:** `GET /api/health`
- **Role Required:** `PUBLIC` (No authorization header required)
- **Database Mapping:** Direct diagnostic probe executing:
  ```sql
  SELECT 1 FROM DUAL
  ```
- **Security Guarantee:** Exposes zero credentials, zero internal paths, zero stack traces, and zero connection strings.
- **Success Response (`200 OK`):**
  ```json
  {
    "status": "UP",
    "database": "CONNECTED",
    "application": "AURORA LEDGER"
  }
  ```
- **Database Failure Response (`503 Service Unavailable`):**
  ```json
  {
    "status": "DOWN",
    "database": "DISCONNECTED",
    "application": "AURORA LEDGER",
    "message": "Database connectivity check failed. Please ensure Oracle listener is operational."
  }
  ```

---

### 6. Strict User-Data Isolation Matrix

The following matrix documents the architectural access controls preventing Horizontal Privilege Escalation:

| Resource Path | Operation | Target Subject ID Origin | Isolation Enforcement Mechanism |
| :--- | :--- | :--- | :--- |
| `/api/user/dashboard` | `GET` | Derived from `session.userId` | Query binds strictly to session `USER_ID`. |
| `/api/user/data` | `GET` | Derived from `session.userId` | URL cannot override subject. Any `userId` query parameter is discarded. |
| `/api/user/requests` | `POST` | Derived from `session.userId` | `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST` called with `session.userId`. |
| `/api/user/requests` | `GET` | Derived from `session.userId` | Returns only records where `USER_ID = session.userId`. |
| `/api/user/requests/{id}`| `GET` | Validated ownership | Query checks `WHERE REQUEST_ID = ? AND USER_ID = ?`. If user doesn't own it, returns `404 Not Found`. |
| `/api/admin/*` | All | Governed by Role | Caller must possess `USER_ROLE = 'ADMIN'` in session. If role is `USER`, returns `403 Forbidden`. |
