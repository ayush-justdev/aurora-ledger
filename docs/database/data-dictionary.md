# AURORA LEDGER — DATA DICTIONARY
## Relational Schema Specifications (Oracle AI Database 26ai Free)
**Schema:** `AURORA_APP` | **Container:** `FREEPDB1` | **Status:** Architectural Specification

---

### Table Index

1. [APP_USERS](#1-table-app_users) — User accounts, roles, and authentication credentials.
2. [DATA_CATEGORIES](#2-table-data_categories) — Normalized catalog of personal data categories and default retention.
3. [USER_DATA](#3-table-user_data) — Granular personal data records subject to retention and erasure.
4. [RETENTION_RULES](#4-table-retention_rules) — Statutory retention duration rules per data category.
5. [LEGAL_HOLDS](#5-table-legal_holds) — Judicial and litigation freeze orders preventing deletion.
6. [DELETION_REQUESTS](#6-table-deletion_requests) — Master record of user deletion requests.
7. [DELETION_REQUEST_ITEMS](#7-table-deletion_request_items) — Item-level evaluation decisions and processing outcomes.
8. [AUDIT_LOGS](#8-table-audit_logs) — Append-only immutable compliance activity ledger.

---

### 1. TABLE: `APP_USERS`
Stores application user accounts, role-based access classifications, and authentication hashes. Accommodates standard PBKDF2, bcrypt, or Argon2 hashes.

| Column Name | Data Type | Nullable | Default | Constraints | Description |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `USER_ID` | `NUMBER` | No | `IDENTITY (DEFAULT ON NULL)` | `PK_APP_USERS` (PK) | Surrogate primary key. |
| `FULL_NAME` | `VARCHAR2(100)` | No | — | — | Full display name of the user or administrator. |
| `EMAIL` | `VARCHAR2(150)` | No | — | `UK_APP_USERS_EMAIL` (UK) | Unique email address used as the login username. |
| `USER_ROLE` | `VARCHAR2(20)` | No | `'USER'` | `CHK_APP_USERS_ROLE` | Role authorization: `'USER'` or `'ADMIN'`. |
| `PASSWORD_HASH` | `VARCHAR2(256)` | No | — | — | Cryptographic password hash (PBKDF2-HMAC-SHA256, bcrypt, or Argon2). |
| `PASSWORD_SALT` | `VARCHAR2(64)` | Yes | — | — | Optional salt storage (for algorithms where salt is not embedded in hash string). |
| `ACCOUNT_STATUS` | `VARCHAR2(20)` | No | `'ACTIVE'` | `CHK_APP_USERS_STATUS`| Account state: `'ACTIVE'`, `'SUSPENDED'`, `'DEACTIVATED'`. |
| `CREATED_AT` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Timestamp of account registration. |
| `UPDATED_AT` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Timestamp of latest account profile update. |

---

### 2. TABLE: `DATA_CATEGORIES`
Normalizes personal data types, setting standard classifications and default statutory limits.

| Column Name | Data Type | Nullable | Default | Constraints | Description |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `CATEGORY_CODE` | `VARCHAR2(50)` | No | — | `PK_DATA_CATEGORIES` (PK) | Unique uppercase identifier (e.g., `'PHONE'`, `'WISHLIST'`). |
| `CATEGORY_NAME` | `VARCHAR2(100)` | No | — | — | Human-readable category title. |
| `DESCRIPTION` | `VARCHAR2(300)` | Yes | — | — | Explanation of the data nature and processing context. |
| `SENSITIVITY_LEVEL`| `VARCHAR2(20)` | No | `'STANDARD'` | `CHK_CAT_SENSITIVITY` | Security tier: `'STANDARD'`, `'SENSITIVE'`, `'CONFIDENTIAL'`.|
| `DEFAULT_RETENTION_DAYS`| `NUMBER`| No | — | `CHK_CAT_DEFAULT_DAYS` | Baseline retention period (must be > 0). |
| `IS_ACTIVE` | `NUMBER(1)` | No | `1` | `CHK_CAT_ACTIVE` | Active status: `1` (Active), `0` (Deprecated). |
| `CREATED_AT` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Timestamp of category definition. |

---

### 3. TABLE: `USER_DATA`
Stores personal data items linked to users and categories. Supports non-destructive compliance soft-purge via field-level redaction (`DATA_VALUE = '[PURGED_RTBF_VERIFIED]'`). Preserves `USER_ID` for referential integrity.

| Column Name | Data Type | Nullable | Default | Constraints | Description |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `DATA_ID` | `NUMBER` | No | `IDENTITY (DEFAULT ON NULL)` | `PK_USER_DATA` (PK) | Surrogate primary key. |
| `USER_ID` | `NUMBER` | No | — | `FK_USERDATA_USER` (FK) | Reference to `APP_USERS(USER_ID)`. |
| `CATEGORY_CODE` | `VARCHAR2(50)` | No | — | `FK_USERDATA_CATEGORY` (FK)| Reference to `DATA_CATEGORIES(CATEGORY_CODE)`. |
| `DATA_VALUE` | `VARCHAR2(1000)`| Yes| — | — | Personal data value (redacted to `[PURGED_RTBF_VERIFIED]` on purge). |
| `CREATED_AT` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Timestamp of data record ingestion. |
| `ANCHOR_DATE` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Reference date from which retention duration is calculated. |
| `IS_PURGED` | `NUMBER(1)` | No | `0` | `CHK_USERDATA_PURGED` | Purge flag: `0` (Active), `1` (Soft-purged / Redacted). |
| `PURGED_AT` | `TIMESTAMP(6)` | Yes| — | — | Timestamp when field redaction was executed. |

---

### 4. TABLE: `RETENTION_RULES`
Defines legally binding retention periods and regulatory justifications per personal data category.

| Column Name | Data Type | Nullable | Default | Constraints | Description |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `RULE_ID` | `NUMBER` | No | `IDENTITY (DEFAULT ON NULL)` | `PK_RETENTION_RULES` (PK) | Surrogate primary key. |
| `CATEGORY_CODE` | `VARCHAR2(50)` | No | — | `UK_RETRULES_CAT` (UK)<br>`FK_RETRULES_CAT` (FK) | References `DATA_CATEGORIES(CATEGORY_CODE)`. |
| `RETENTION_DAYS`| `NUMBER` | No | — | `CHK_RETRULES_DAYS` | Required retention window in days (must be > 0). |
| `RULE_DESCRIPTION`| `VARCHAR2(300)`| Yes| — | — | Explanation of retention calculation criteria. |
| `LEGAL_BASIS` | `VARCHAR2(300)` | No | — | — | Specific statute or regulatory code mandating retention. |
| `POLICY_PURPOSE`| `VARCHAR2(300)`| Yes| — | — | Purpose justification (e.g. warranty audit, tax defense). |
| `IS_ACTIVE` | `NUMBER(1)` | No | `1` | `CHK_RETRULES_ACTIVE` | Rule enforcement flag: `1` (Active), `0` (Inactive). |
| `CREATED_AT` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Timestamp of rule creation. |
| `UPDATED_AT` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Timestamp of latest rule modification. |
| `UPDATED_BY` | `NUMBER` | Yes| — | `FK_RETRULES_ADMIN` (FK) | Administrator user who authored or modified rule. |

---

### 5. TABLE: `LEGAL_HOLDS`
Authoritative judicial/statutory hold registry preventing erasure across three distinct hierarchical scopes.

| Column Name | Data Type | Nullable | Default | Constraints | Description |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `HOLD_ID` | `NUMBER` | No | `IDENTITY (DEFAULT ON NULL)` | `PK_LEGAL_HOLDS` (PK) | Surrogate primary key. |
| `USER_ID` | `NUMBER` | No | — | `FK_HOLD_USER` (FK) | Affected user subject to hold. |
| `HOLD_SCOPE` | `VARCHAR2(20)` | No | `'CATEGORY_LEVEL'` | `CHK_HOLD_SCOPE` | Scope: `'USER_LEVEL'`, `'CATEGORY_LEVEL'`, `'ITEM_SPECIFIC'`.|
| `CATEGORY_CODE` | `VARCHAR2(50)` | Yes| — | `FK_HOLD_CATEGORY` (FK) | Target category (if `CATEGORY_LEVEL`). |
| `DATA_ID` | `NUMBER` | Yes| — | `FK_HOLD_DATA` (FK) | Target record (if `ITEM_SPECIFIC`). |
| `HOLD_REASON` | `VARCHAR2(300)` | No | — | — | Formal legal justification or subpoena case reference. |
| `HOLD_STATUS` | `VARCHAR2(20)` | No | `'ACTIVE'` | `CHK_HOLD_STATUS` | State: `'ACTIVE'` or `'RELEASED'`. |
| `STARTS_AT` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Effective start timestamp of hold. |
| `ENDS_AT` | `TIMESTAMP(6)` | Yes| — | `CHK_HOLD_DATE_RANGE` | Optional expiration timestamp (`NULL` = Indefinite; must be >= `STARTS_AT`). |
| `CREATED_AT` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Timestamp hold record was logged. |
| `CREATED_BY` | `NUMBER` | Yes| — | `FK_HOLD_CREATOR` (FK) | Administrator who enacted the hold. |
| `RELEASED_AT` | `TIMESTAMP(6)` | Yes| — | — | Timestamp hold was formally lifted. |
| `RELEASED_BY` | `NUMBER` | Yes| — | `FK_HOLD_RELEASER` (FK)| Administrator who lifted the hold. |
| `RELEASE_REASON`| `VARCHAR2(300)`| Yes| — | — | Rationale for releasing hold (e.g., case dismissed). |

---

### 6. TABLE: `DELETION_REQUESTS`
Tracks consumer deletion requests submitted under GDPR Article 17.

| Column Name | Data Type | Nullable | Default | Constraints | Description |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `REQUEST_ID` | `NUMBER` | No | `IDENTITY (DEFAULT ON NULL)` | `PK_DELETION_REQUESTS` (PK)| Surrogate primary key. |
| `USER_ID` | `NUMBER` | No | — | `FK_DELREQ_USER` (FK) | Requesting user identifier. |
| `REQUEST_DATE` | `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Submission timestamp. |
| `REASON` | `VARCHAR2(300)` | No | — | — | Consumer-provided justification for erasure. |
| `REQUEST_STATUS`| `VARCHAR2(20)` | No | `'PENDING'` | `CHK_DELREQ_STATUS` | State: `'PENDING'`, `'PROCESSING'`, `'COMPLETED'`, `'REJECTED'`.|
| `COMPLETED_AT` | `TIMESTAMP(6)` | Yes| — | — | Timestamp when processing finished. |
| `PROCESSED_BY` | `NUMBER` | Yes| — | `FK_DELREQ_ADMIN` (FK) | Administrator executing request. |
| `PROCESSING_NOTES`| `VARCHAR2(500)`| Yes| — | — | Final summary notes from compliance review. |

---

### 7. TABLE: `DELETION_REQUEST_ITEMS`
Granular item-level compliance evaluation register linking master requests to individual records.

| Column Name | Data Type | Nullable | Default | Constraints | Description |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `REQUEST_ITEM_ID`| `NUMBER` | No | `IDENTITY (DEFAULT ON NULL)` | `PK_DELREQ_ITEMS` (PK) | Surrogate primary key. |
| `REQUEST_ID` | `NUMBER` | No | — | `FK_REQITEM_REQ` (FK) | Master request link. |
| `DATA_ID` | `NUMBER` | No | — | `FK_REQITEM_DATA` (FK) | Target personal data item. |
| `CATEGORY_CODE` | `VARCHAR2(50)` | No | — | `FK_REQITEM_CATEGORY` (FK)| Category identifier snapshot. |
| `ITEM_STATUS` | `VARCHAR2(20)` | No | `'PENDING'` | `CHK_REQITEM_STATUS` | Status: `'PENDING'`, `'APPROVED'`, `'RETAINED'`, `'PURGED'`. |
| `DECISION_REASON`| `VARCHAR2(300)`| Yes| — | — | Legal rationale explaining approval or retention. |
| `REVIEWED_BY` | `NUMBER` | Yes| — | `FK_REQITEM_REVIEWER` (FK) | Compliance officer who verified evaluation. |
| `REVIEWED_AT` | `TIMESTAMP(6)` | Yes| — | — | Timestamp of item decision. |
| `PURGED_AT` | `TIMESTAMP(6)` | Yes| — | — | Timestamp when field redaction took place. |
| — | — | — | — | `UK_REQITEM_REQ_DATA` (UK) | Enforces unique `(REQUEST_ID, DATA_ID)` combination. |

---

### 8. TABLE: `AUDIT_LOGS`
Append-only immutable compliance journal recording every operation, justification, and actor. Protected by trigger `TRG_AUDIT_LOGS_IMMUTABLE`.

| Column Name | Data Type | Nullable | Default | Constraints | Description |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `LOG_ID` | `NUMBER` | No | `IDENTITY (DEFAULT ON NULL)` | `PK_AUDIT_LOGS` (PK) | Surrogate primary key. |
| `REQUEST_ID` | `NUMBER` | Yes| — | `FK_AUDIT_REQ` (FK) | Associated deletion request (if applicable). |
| `ACTION_TYPE` | `VARCHAR2(50)` | No | — | `CHK_AUDIT_ACTION_TYPE`| Action classification (e.g. `'ITEMS_EVALUATED'`). |
| `ACTION_DETAILS` | `VARCHAR2(1000)`| Yes| — | — | Comprehensive event breakdown and metric summary. |
| `ACTION_TIMESTAMP`| `TIMESTAMP(6)` | No | `CURRENT_TIMESTAMP` | — | Precise execution timestamp. |
| `ACTOR_USER_ID` | `NUMBER` | Yes| — | `FK_AUDIT_ACTOR` (FK) | User/Admin who triggered the action. |
| `AFFECTED_USER_ID`| `NUMBER` | Yes| — | `FK_AUDIT_AFFECTED` (FK)| Data subject whose records were affected. |
| `DATA_ID` | `NUMBER` | Yes| — | `FK_AUDIT_DATA` (FK) | Specific data item involved (if single-item event). |
| `ACTION_REASON` | `VARCHAR2(500)` | Yes| — | — | Justification recorded in compliance trail. |
