# AURORA LEDGER — ENTITY RELATIONSHIP ARCHITECTURE
## Automated Right to Be Forgotten Compliance Engine
**Academic Reference:** B.Tech Major Project | Department of Computer Engineering | VIT Pune  
**Target Engine:** Oracle AI Database 26ai Free (`FREEPDB1`) | **Schema:** `AURORA_APP`

---

## 1. Relational Architecture Overview

The **AURORA LEDGER** database model is engineered to satisfy strict Third Normal Form (3NF) relational criteria while guaranteeing the compliance, retention, and non-destructive soft-purge demands of GDPR Article 17.

The database model is composed of eight specialized entities:
1. `APP_USERS`: Security and principal directory (subject users and privacy officers).
2. `DATA_CATEGORIES`: Normalized metadata catalogue defining classification and default retention.
3. `USER_DATA`: Granular subject data records equipped with soft-purge compliance flags.
4. `RETENTION_RULES`: Statutory retention periods and legal justifications per data category.
5. `LEGAL_HOLDS`: Hierarchical freeze registry overriding erasure (User, Category, or Item).
6. `DELETION_REQUESTS`: Root ledger for consumer erasure requests.
7. `DELETION_REQUEST_ITEMS`: Atomic compliance decisions per personal data item.
8. `AUDIT_LOGS`: Append-only, immutable regulatory ledger protected by database triggers.

---

## 2. Visual Entity-Relationship Diagram (ERD)

```mermaid
erDiagram
    APP_USERS ||--o{ USER_DATA : "owns"
    APP_USERS ||--o{ LEGAL_HOLDS : "targeted_by"
    APP_USERS ||--o{ LEGAL_HOLDS : "created_by"
    APP_USERS ||--o{ LEGAL_HOLDS : "released_by"
    APP_USERS ||--o{ DELETION_REQUESTS : "submits"
    APP_USERS ||--o{ DELETION_REQUESTS : "processed_by"
    APP_USERS ||--o{ DELETION_REQUEST_ITEMS : "reviewed_by"
    APP_USERS ||--o{ AUDIT_LOGS : "acted_as"
    APP_USERS ||--o{ AUDIT_LOGS : "affected_subject"
    APP_USERS ||--o{ RETENTION_RULES : "updated_by"

    DATA_CATEGORIES ||--o{ USER_DATA : "classifies"
    DATA_CATEGORIES ||--o{ RETENTION_RULES : "governs"
    DATA_CATEGORIES ||--o{ LEGAL_HOLDS : "scopes"
    DATA_CATEGORIES ||--o{ DELETION_REQUEST_ITEMS : "records_type"

    USER_DATA ||--o{ LEGAL_HOLDS : "frozen_by"
    USER_DATA ||--o{ DELETION_REQUEST_ITEMS : "targeted_item"
    USER_DATA ||--o{ AUDIT_LOGS : "referenced_in"

    DELETION_REQUESTS ||--o{ DELETION_REQUEST_ITEMS : "contains"
    DELETION_REQUESTS ||--o{ AUDIT_LOGS : "logged_under"

    APP_USERS {
        number USER_ID PK
        string FULL_NAME
        string EMAIL UK
        string USER_ROLE
        string PASSWORD_HASH
        string PASSWORD_SALT
        string ACCOUNT_STATUS
        timestamp CREATED_AT
        timestamp UPDATED_AT
    }

    DATA_CATEGORIES {
        string CATEGORY_CODE PK
        string CATEGORY_NAME
        string DESCRIPTION
        string SENSITIVITY_LEVEL
        number DEFAULT_RETENTION_DAYS
        number IS_ACTIVE
        timestamp CREATED_AT
    }

    USER_DATA {
        number DATA_ID PK
        number USER_ID FK
        string CATEGORY_CODE FK
        string DATA_VALUE
        timestamp CREATED_AT
        timestamp ANCHOR_DATE
        number IS_PURGED
        timestamp PURGED_AT
    }

    RETENTION_RULES {
        number RULE_ID PK
        string CATEGORY_CODE FK,UK
        number RETENTION_DAYS
        string RULE_DESCRIPTION
        string LEGAL_BASIS
        string POLICY_PURPOSE
        number IS_ACTIVE
        timestamp CREATED_AT
        timestamp UPDATED_AT
        number UPDATED_BY FK
    }

    LEGAL_HOLDS {
        number HOLD_ID PK
        number USER_ID FK
        string HOLD_SCOPE
        string CATEGORY_CODE FK
        number DATA_ID FK
        string HOLD_REASON
        string HOLD_STATUS
        timestamp STARTS_AT
        timestamp ENDS_AT
        timestamp CREATED_AT
        number CREATED_BY FK
        timestamp RELEASED_AT
        number RELEASED_BY FK
        string RELEASE_REASON
    }

    DELETION_REQUESTS {
        number REQUEST_ID PK
        number USER_ID FK
        timestamp REQUEST_DATE
        string REASON
        string REQUEST_STATUS
        timestamp COMPLETED_AT
        number PROCESSED_BY FK
        string PROCESSING_NOTES
    }

    DELETION_REQUEST_ITEMS {
        number REQUEST_ITEM_ID PK
        number REQUEST_ID FK,UK
        number DATA_ID FK,UK
        string CATEGORY_CODE FK
        string ITEM_STATUS
        string DECISION_REASON
        number REVIEWED_BY FK
        timestamp REVIEWED_AT
        timestamp PURGED_AT
    }

    AUDIT_LOGS {
        number LOG_ID PK
        number REQUEST_ID FK
        string ACTION_TYPE
        string ACTION_DETAILS
        timestamp ACTION_TIMESTAMP
        number ACTOR_USER_ID FK
        number AFFECTED_USER_ID FK
        number DATA_ID FK
        string ACTION_REASON
    }
```

---

## 3. Relationship Cardinality & Referential Integrity Matrix

| Parent Table | Child Table | Relationship | Foreign Key Name | On Delete | Business Enforcement & Compliance Rule |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `APP_USERS` | `USER_DATA` | 1 to Many | `FK_USERDATA_USER` | RESTRICT | A user owns zero or more personal data entries. Users cannot be deleted while data exists. |
| `DATA_CATEGORIES` | `USER_DATA` | 1 to Many | `FK_USERDATA_CATEGORY` | RESTRICT | Every data record must reference an active, valid category code. |
| `DATA_CATEGORIES` | `RETENTION_RULES` | 1 to 1 (Optional) | `FK_RETRULES_CAT` | RESTRICT | A category has at most one statutory retention rule (`UK_RETRULES_CAT`). |
| `APP_USERS` | `RETENTION_RULES` | 1 to Many | `FK_RETRULES_ADMIN` | RESTRICT | Audit reference linking policy configuration to the authorized admin. |
| `APP_USERS` | `LEGAL_HOLDS` | 1 to Many | `FK_HOLD_USER` | RESTRICT | The user whose data is subject to judicial or statutory hold. |
| `DATA_CATEGORIES` | `LEGAL_HOLDS` | 1 to Many | `FK_HOLD_CATEGORY` | RESTRICT | Required if `HOLD_SCOPE = 'CATEGORY_LEVEL'`; must be NULL otherwise. |
| `USER_DATA` | `LEGAL_HOLDS` | 1 to Many | `FK_HOLD_DATA` | RESTRICT | Required if `HOLD_SCOPE = 'ITEM_SPECIFIC'`; must be NULL otherwise. |
| `APP_USERS` | `LEGAL_HOLDS` | 1 to Many | `FK_HOLD_CREATOR` | RESTRICT | Identifies the compliance officer who instituted the legal hold. |
| `APP_USERS` | `LEGAL_HOLDS` | 1 to Many | `FK_HOLD_RELEASER` | RESTRICT | Identifies the compliance officer who authorized the hold release. |
| `APP_USERS` | `DELETION_REQUESTS`| 1 to Many | `FK_DELREQ_USER` | RESTRICT | The data subject requesting erasure under GDPR Article 17. |
| `APP_USERS` | `DELETION_REQUESTS`| 1 to Many | `FK_DELREQ_ADMIN` | RESTRICT | Privacy officer who executed or reviewed the overall request. |
| `DELETION_REQUESTS`| `DELETION_REQUEST_ITEMS` | 1 to Many | `FK_REQITEM_REQ` | RESTRICT | Deconstructs request into atomic, itemized decisions. |
| `USER_DATA` | `DELETION_REQUEST_ITEMS` | 1 to Many | `FK_REQITEM_DATA` | RESTRICT | Preserved via soft-purge (`IS_PURGED=1`) without violating relational constraint. |
| `DATA_CATEGORIES` | `DELETION_REQUEST_ITEMS` | 1 to Many | `FK_REQITEM_CATEGORY` | RESTRICT | Ensures category context is permanently recorded for reporting. |
| `APP_USERS` | `DELETION_REQUEST_ITEMS` | 1 to Many | `FK_REQITEM_REVIEWER` | RESTRICT | Officer who manually or automatedly reviewed the item. |
| `DELETION_REQUESTS`| `AUDIT_LOGS` | 1 to Many | `FK_AUDIT_REQ` | RESTRICT | Links journal events to the root deletion request. |
| `APP_USERS` | `AUDIT_LOGS` | 1 to Many | `FK_AUDIT_ACTOR` | RESTRICT | Tracks the principal who initiated the action (User or Admin). |
| `APP_USERS` | `AUDIT_LOGS` | 1 to Many | `FK_AUDIT_AFFECTED`| RESTRICT | Tracks the data subject whose privacy profile was modified. |
| `USER_DATA` | `AUDIT_LOGS` | 1 to Many | `FK_AUDIT_DATA` | RESTRICT | Granular data record link for non-repudiation audit trails. |

---

## 4. Key Architectural Patterns & Protections

### 4.1. Resolution of the Foreign-Key Deletion Blocker
In traditional relational databases, a physical `DELETE FROM USER_DATA WHERE DATA_ID = :id` fails immediately with `ORA-02292: integrity constraint violated - child record found` because `DELETION_REQUEST_ITEMS` and `AUDIT_LOGS` point to `DATA_ID`.

**The AURORA LEDGER Solution:**
1. Records are never physically dropped from `USER_DATA` during an approved RTBF erasure.
2. The engine executes a compliance soft-purge:
   ```sql
   UPDATE USER_DATA
   SET DATA_VALUE = '[PURGED_RTBF_VERIFIED]',
       IS_PURGED  = 1,
       PURGED_AT  = CURRENT_TIMESTAMP
   WHERE DATA_ID = :item_id;
   ```
3. *Governance Evaluation:* Overwriting `DATA_VALUE` eliminates the personal payload while preserving `DATA_ID` and `USER_ID`. This is an effective **pseudonymized field-level redaction** strategy that preserves referential integrity and statutory audit trails for retained records. True irreversible anonymization across the entire system requires breaking linkage to `APP_USERS` upon complete subject deactivation.

### 4.2. Three-Tier Legal Hold Scoping
A check constraint `CHK_HOLD_TARGET_ALIGNMENT` guarantees that legal holds cannot be corrupted with invalid scope combinations:
- **`USER_LEVEL`**: `CATEGORY_CODE IS NULL AND DATA_ID IS NULL` (blanket freeze on the user).
- **`CATEGORY_LEVEL`**: `CATEGORY_CODE IS NOT NULL AND DATA_ID IS NULL` (freezes specific data category).
- **`ITEM_SPECIFIC`**: `DATA_ID IS NOT NULL` (pinpoint freeze on an individual record).
- **`CHK_HOLD_DATE_RANGE`**: Enforces that `ENDS_AT IS NULL OR ENDS_AT >= STARTS_AT`.

### 4.3. Append-Only Immutability
`AUDIT_LOGS` is protected by database trigger `TRG_AUDIT_LOGS_IMMUTABLE`. Any attempt to execute `UPDATE` or `DELETE` statements against `AUDIT_LOGS` is rejected with `ORA-20050: Compliance Violation: AUDIT_LOGS is an append-only immutable ledger.`.
