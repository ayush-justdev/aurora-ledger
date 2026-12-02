# AURORA LEDGER — DATABASE ARCHITECTURE & DESIGN
## Automated Right to Be Forgotten Compliance Engine
**Academic Reference:** B.Tech Major Project | Department of Computer Engineering | VIT Pune  
**Target Engine:** Oracle AI Database 26ai Free (`FREEPDB1`) | **Schema:** `AURORA_APP`

---

## 1. Executive Summary & Design Vision

In enterprise relational database architectures, implementing GDPR Article 17 (Right to Erasure) cannot be accomplished via a simplistic `DELETE FROM users WHERE user_id = :id` query. Real-world systems operate under competing legal and architectural obligations:
- **Tax and statutory regulations** mandate preserving financial receipts and commercial transactions for 2 to 7 years.
- **Judicial and regulatory holds** require immediately freezing disputed or subpoenaed data regardless of retention expiration.
- **Audit accountability** (GDPR Article 5(2)) demands that an organization mathematically demonstrate *why* data was deleted, *when* it was deleted, and *why* specific records were lawfully retained.

**AURORA LEDGER** establishes an **authoritative, database-enforced compliance engine** inside Oracle Database. Every request is broken down into itemized records, evaluated independently against category retention policies and active holds, simulated via dry runs, and permanently journaled in an immutable audit ledger.

---

## 2. Normalization Analysis (1NF, 2NF, 3NF)

The schema satisfies Third Normal Form (3NF) criteria:

```text
┌────────────────────────────────────────────────────────────────────────┐
│                        NORMALIZATION SUMMARY                           │
├─────────────┬──────────────────────────────────────────────────────────┤
│ Normal Form │ Verification in AURORA LEDGER Architecture               │
├─────────────┼──────────────────────────────────────────────────────────┤
│ 1NF         │ All attributes are atomic. No multi-valued fields or     │
│             │ comma-separated strings. Every row is uniquely identified│
│             │ by an explicit surrogate Primary Key.                    │
├─────────────┼──────────────────────────────────────────────────────────┤
│ 2NF         │ Schema is in 1NF and all non-key attributes are fully    │
│             │ functionally dependent on the primary key. All primary   │
│             │ keys are single-column identity values.                  │
├─────────────┼──────────────────────────────────────────────────────────┤
│ 3NF         │ Schema is in 2NF with zero transitive dependencies. Data │
│             │ category metadata (name, sensitivity, default retention) │
│             │ is isolated into DATA_CATEGORIES rather than duplicated  │
│             │ across USER_DATA or RETENTION_RULES.                     │
└─────────────┴──────────────────────────────────────────────────────────┘
```

---

## 3. Resolving Historical Architectural Flaws

During Tasks 0C, 0D, and 1.5, critical architectural limitations were identified and resolved:

### A. The Foreign-Key Deletion Blocker (`ORA-02292`)
- **Historical Defect:** `DELETION_REQUEST_ITEMS` and `AUDIT_LOGS` maintained `RESTRICT` foreign keys pointing to `USER_DATA(DATA_ID)`. A physical `DELETE` crashed immediately with `ORA-02292: integrity constraint violated - child record found`. The legacy developers disabled physical deletion and only supported dry runs.
- **Architectural Solution — Relational Soft-Purge with Field-Level Redaction:**
  ```sql
  UPDATE USER_DATA
  SET DATA_VALUE = '[PURGED_RTBF_VERIFIED]',
      IS_PURGED  = 1,
      PURGED_AT  = CURRENT_TIMESTAMP
  WHERE DATA_ID = :item_id;
  ```
- **Rigorous Governance Assessment (Pseudonymization vs Irreversible Anonymization):**
  - *Relational Stability:* The `DATA_ID` surrogate key remains intact in `USER_DATA`, preserving child foreign keys for request history and audit tracking without breaking referential integrity.
  - *Technical Scope & Limitations:* Replacing `DATA_VALUE` alone is **pseudonymized field-level redaction**, not complete irreversible anonymization. Because `USER_DATA` preserves `USER_ID`, anyone joining `USER_DATA` with `APP_USERS` can observe metadata (e.g., that a user once possessed a record in that category). True irreversible anonymization under GDPR Recital 26 requires breaking indirect linkages, masking user directory entries, and removing re-identification vectors across audit logs.
  - *Account Deactivation:* Upon live completion of an erasure request, the compliance engine automatically updates `APP_USERS.ACCOUNT_STATUS = 'DEACTIVATED'`, preventing further access while preserving statutory transaction history.

### B. Three-Tier Legal Hold Scoping
- **Historical Defect:** The legacy constraint `CHECK (data_type IS NOT NULL OR data_id IS NOT NULL)` prohibited a blanket freeze on an entire user.
- **Architectural Solution:** Three-tier hierarchical hold scope enforced via check constraint `CHK_HOLD_TARGET_ALIGNMENT`:
  1. `USER_LEVEL`: Freezes all data categories and items for the target user (`CATEGORY_CODE IS NULL AND DATA_ID IS NULL`).
  2. `CATEGORY_LEVEL`: Freezes all records in a specific category for the user (`CATEGORY_CODE IS NOT NULL AND DATA_ID IS NULL`).
  3. `ITEM_SPECIFIC`: Pinpoint freeze on an individual data record (`DATA_ID IS NOT NULL`). Validated in `PKG_RULE_MANAGER` to ensure the item belongs strictly to the target user.
- **Date Range Constraint:** `CHK_HOLD_DATE_RANGE` enforces `ENDS_AT IS NULL OR ENDS_AT >= STARTS_AT`.

### C. Category Normalization & Retention Anchor Dates
- **Historical Defect:** Category was an unconstrained loose string, and retention was computed solely from `CREATED_AT`.
- **Architectural Solution:**
  - `DATA_CATEGORIES` provides a single source of truth for categories and fallback retention durations.
  - `ANCHOR_DATE TIMESTAMP(6)` in `USER_DATA` allows statutory retention clocks to start from life events (e.g., account closure, order delivery, or contract termination).

### D. Identity Column Strategy (`GENERATED BY DEFAULT ON NULL AS IDENTITY`)
- **Historical Defect:** Using `GENERATED ALWAYS AS IDENTITY` threw `ORA-32795` when explicit surrogate keys were passed during deterministic synthetic seeding or data migration.
- **Architectural Solution:** Standardized all 7 identity tables to `NUMBER GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH 1 INCREMENT BY 1)`, supporting both auto-generation and deterministic seed inserts.

---

## 4. Multi-Gate Compliance Decision Engine

The compliance decision logic operates as a strict hierarchy of gates implemented in `PKG_COMPLIANCE_ENGINE`:

```
               [Incoming Personal Data Record]
                             │
                             ▼
             ┌───────────────────────────────┐
             │ GATE 1: Legal Hold Validation │
             └───────────────┬───────────────┘
                             │
             Is record under active hold?
              (User, Category, or Item)
                     /               \
              YES   /                 \   NO
                   ▼                   ▼
          [MARK: RETAINED]   ┌───────────────────────────────┐
          Reason: Active     │ GATE 2: Retention Policy Check│
          hold overrides     └───────────────┬───────────────┘
          erasure                            │
                             Has statutory retention period expired?
                              (Anchor Date + Retention <= Today)
                                     /               \
                              YES   /                 \   NO
                                   ▼                   ▼
                          [MARK: APPROVED]    [MARK: RETAINED]
                          Eligible for        Preserved pursuant to
                          safe soft-purge     statutory duration
```

---

## 5. PL/SQL Package Architecture & Transaction Boundaries

The PL/SQL codebase is divided into three focused packages:

1. **`PKG_COMPLIANCE_ENGINE`:**
   - `SUBMIT_REQUEST`: Validates active user account status, verifies active unpurged data exists, snapshots active records into `DELETION_REQUEST_ITEMS`, and logs `REQUEST_RECEIVED`.
   - `EVALUATE_ITEMS`: Evaluates each item against Gate 1 (Hold) and Gate 2 (Retention), setting status to `APPROVED` or `RETAINED`. Validates reviewer identity.
   - `EXECUTE_PROCESSING`: Revalidates holds immediately prior to execution.
     - *Dry Run (`P_DRY_RUN => 'TRUE'`):* Simulates outcomes, logs `DRY_RUN_PROCESSED`, and leaves `USER_DATA` 100% unaltered.
     - *Live Mode (`P_DRY_RUN => 'FALSE'`):* Replaces personal data with `[PURGED_RTBF_VERIFIED]`, updates `IS_PURGED = 1`, marks request `COMPLETED`, deactivates the user account, and logs `EXECUTION_COMPLETED`.
     - *Re-execution Guard:* Rejects execution on completed requests (`ORA-20030`).
2. **`PKG_RULE_MANAGER`:**
   - `SET_RETENTION_RULE`: Updates or inserts retention durations. Enforces admin authorization.
   - `CREATE_LEGAL_HOLD`: Enacts user, category, or item freezes. Validates referential alignment between item and user.
   - `RELEASE_LEGAL_HOLD`: Lifts active holds with mandatory release reason.
3. **`PKG_AUDIT`:**
   - Parameterized logger writing directly to `AUDIT_LOGS`. Does not swallow exceptions, guaranteeing that compliance operations abort if audit logging fails.

---

## 6. Audit Integrity & Trigger Architecture

### Elimination of Duplicate Audit Logging
- Table-level DML triggers (`TRG_RETENTION_RULES_AUDIT` and `TRG_LEGAL_HOLDS_AUDIT`) automatically capture all policy updates, hold creations, and releases into `AUDIT_LOGS`.
- Package procedures (`PKG_RULE_MANAGER`) do not duplicate calls to `PKG_AUDIT`, ensuring exactly one audit row is recorded per operation.

### Immutability Protection
- **`TRG_AUDIT_LOGS_IMMUTABLE`:**  
  Executes `BEFORE UPDATE OR DELETE ON AUDIT_LOGS FOR EACH ROW`. Any attempt by an application session or external user to alter or delete an audit row immediately raises `ORA-20050: Compliance Violation: AUDIT_LOGS is an append-only immutable ledger.`.

---

## 7. Authentication & Password Security Strategy

- **Database Credentials:** Source control and repository files contain ZERO reusable database passwords. The schema creation script prompts the executing DBA via SQL*Plus `ACCEPT` variables.
- **Application Password Hashing:**
  - Simple salted SHA-256 is inadequate for enterprise production because fast hash functions are vulnerable to high-throughput GPU brute-force attacks.
  - The schema accommodates modern password hashing formats by expanding `APP_USERS.PASSWORD_HASH` to `VARCHAR2(256)` and making `PASSWORD_SALT` nullable.
  - The Java 11 backend will utilize standard `javax.crypto.SecretKeyFactory` with **PBKDF2WithHmacSHA256** (configured with at least 600,000 iterations and a 32-byte cryptographically secure random salt), requiring zero external dependencies and meeting NIST SP 800-63B standards.
