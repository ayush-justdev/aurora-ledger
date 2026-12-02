# AURORA LEDGER — Complete Project Learning Guide
## From Relational Database Foundations to Enterprise Compliance Engineering

**Academic Degree:** Bachelor of Technology (B.Tech) Capstone Project  
**Branch / Specialization:** Computer Science & Engineering / CS & AI  
**Institution:** Department of Computer Science & Engineering, VIT Pune  
**Project:** AURORA LEDGER — Automated Right to Be Forgotten Compliance Engine  
**Workspace Root:** `C:\Users\LENOVO\Documents\CPs\Complete-Project`  
**Target Audience:** Undergraduate engineering students, viva defense candidates, and junior software engineers.

---

## Guide Overview & Pedagogical Roadmap

Welcome to the **AURORA LEDGER Complete Project Learning Guide**. This manual is engineered to take you from foundational computer science and database principles all the way to understanding a production-grade, enterprise compliance engine.

Every major technical concept in this guide follows a standardized **6-Step Pedagogical Model**:
1. **Simple Language Definition:** What the concept is in plain English, free of unnecessary jargon.
2. **Why It Is Needed:** The real-world software engineering problem that necessitated its invention.
3. **Connection to AURORA LEDGER:** How and why our application specifically utilizes this concept.
4. **Practical Code/Query Example:** A minimal, focused example illustrating the concept in action.
5. **Actual Project Implementation:** Direct references to the project's source files, schemas, and methods.
6. **Common Misunderstandings:** The subtle traps, mistakes, and misconceptions students face during technical evaluations.

---

## Table of Contents

- [Module 1 — Project Foundations](#module-1--project-foundations)
- [Module 2 — Database Foundations](#module-2--database-foundations)
- [Module 3 — SQL Mastery](#module-3--sql-mastery)
- [Module 4 — PL/SQL Programming & Database Packages](#module-4--plsql-programming--database-packages)
- [Module 5 — Compliance Logic & Decision Engineering](#module-5--compliance-logic--decision-engineering)
- [Module 6 — Java Backend Architecture](#module-6--java-backend-architecture)
- [Module 7 — Frontend Architecture & User Experience](#module-7--frontend-architecture--user-experience)
- [Module 8 — Complete End-to-End Application Workflow](#module-8--complete-end-to-end-application-workflow)
- [Module 9 — Testing, Verification & Quality Assurance](#module-9--testing-verification--quality-assurance)
- [Module 10 — Project Setup, Execution & Troubleshooting](#module-10--project-setup-execution--troubleshooting)
- [Module 11 — Architecture & Design Decisions](#module-11--architecture--design-decisions)
- [Module 12 — Final Understanding & Capstone Viva Mastery](#module-12--final-understanding--capstone-viva-mastery)

---

# Module 1 — Project Foundations

## 1.1 What is AURORA LEDGER?
**AURORA LEDGER** is an automated compliance platform designed to resolve one of the most critical legal and architectural dilemmas in enterprise data management: **how to honor a consumer's legal right to have their personal data erased without violating mandatory statutory retention laws or destroying historical relational database integrity.**

The name reflects its dual purpose:
- **Aurora** represents transparency, illumination, and visibility into enterprise data footprints and compliance decisions.
- **Ledger** emphasizes that every compliance evaluation, policy update, and data anonymization is recorded into an append-only, immutable audit trail protected by database triggers that cannot be retroactively altered.

## 1.2 The Right to Be Forgotten (RTBF) & GDPR Article 17
In 2016, the European Union enacted the **General Data Protection Regulation (GDPR)**. A centerpiece of this regulation is **Article 17**, officially titled the *"Right to Erasure"* and colloquially known as the **"Right to Be Forgotten" (RTBF)**.

### Plain Language Explanation
Under GDPR Article 17, when an individual no longer wants an organization to hold their Personally Identifiable Information (PII)—such as their home address, search queries, contact telephone number, or browsing telemetry—they have the legal right to submit a formal erasure request. The organization is legally bound to delete or anonymize that data without undue delay.

> [!NOTE]
> **Academic Reference Disclaimer:** In this B.Tech capstone project, GDPR Article 17 serves as an **academic and conceptual reference architecture**. AURORA LEDGER models the engineering mechanisms of statutory retention and erasure; it is not an accredited commercial legal compliance advisory tool.

## 1.3 The Core Industrial Conflict: Privacy vs. Statutory Retention
If deleting data were simply a matter of running `DELETE FROM USERS WHERE ID = 5;`, the problem would be trivial. In real-world enterprise databases, however, running a hard `DELETE` causes severe legal and architectural failures:

1. **Statutory Commercial & Tax Retentions:** Corporate commercial codes, financial regulations, and tax laws legally obligate companies to retain transaction records, invoices, and accounting history for mandatory periods (e.g., 2 years / 730 days). Deleting an invoice simply because a customer requested account closure is a direct violation of tax law.
2. **Judicial Legal Holds:** When an organization is involved in civil litigation, criminal proceedings, or a regulatory audit, courts issue **Legal Holds** (preservation notices). If an enterprise deletes records subject to an active court hold, its executives face criminal contempt and severe sanctions for **spoliation of evidence**.
3. **Relational Integrity Breakdown:** In relational databases, customer records are tied by foreign keys to orders, invoices, payment logs, and support tickets. Executing a cascading hard delete (`DELETE CASCADE`) destroys the historical transaction ledger, breaking accounting balances and reporting analytics.

```mermaid
flowchart TD
    UserReq["Consumer Submits Erasure Request<br/>(GDPR Article 17)"] --> Engine["AURORA LEDGER Compliance Kernel"]
    
    subgraph Conflict ["The Industrial Conflict"]
        Privacy["Privacy Mandate:<br/>Must delete expired PII<br/>(Browsing, Wishlist, Search)"]
        Retention["Statutory Retention:<br/>Must preserve tax invoices<br/>(730 Days Commercial Code)"]
        Holds["Judicial Holds:<br/>Must freeze disputed data<br/>(Court Subpoenas)"]
    end
    
    Engine --> Privacy
    Engine --> Retention
    Engine --> Holds
    
    Privacy --> Decision["Granular Decision:<br/>Soft-Purge Expired Data<br/>Preserve Protected Data"]
    Retention --> Decision
    Holds --> Decision
    Decision --> Ledger[("Immutable Audit Ledger<br/>(ORA-20050 Protected)")]
```

## 1.4 A Concrete Real-World Example: Evan Mixed
To make this conflict tangible, consider synthetic demonstration persona **Evan Mixed** (`evan.mixed@test.local`, `USER_ID = 5` in the project seed data). Over a two-year period, Evan engaged with an e-commerce platform:
- He searched for products and clicked articles (**Search & Browsing History**).
- He bookmarked a 4K monitor (**Wishlist**).
- He provided his mobile number and home address (**Contact Profile**).
- He purchased an ergonomic desk chair (**Commercial Purchase Invoice**).

Twenty days after his last activity, Evan exercises his Right to Be Forgotten and requests complete erasure of his personal records.

### What should happen?
- **Ephemeral Interest Data (Browsing, Wishlist, Search):** These categories have short retention limits (Wishlist = 3 days, Browsing = 10 days). Because Evan's activity occurred 20–25 days ago, their retention window has expired. Furthermore, there are no legal holds on this activity. **Decision: APPROVED FOR PURGE.**
- **Contact Profile (Phone, Address):** Customer relationship policies require preserving contact data for 365 days for warranty and fulfillment validation. Since only 20 days have elapsed, the retention clock is still active. **Decision: RETAINED PURSUANT TO STATUTORY POLICY.**
- **Purchase History (Invoice #INV-2026-9110):** Tax legislation mandates 730 days of retention. Additionally, compliance officers placed a category-level tax audit hold on purchase records. **Decision: RETAINED PURSUANT TO STATUTORY LAW & ACTIVE LEGAL HOLD.**

AURORA LEDGER evaluates each record individually, soft-purges the approved items, preserves the legally mandated records, and writes an unalterable justification to the audit ledger.

---

## Module 1 Recap
- **AURORA LEDGER** is an automated compliance engine balancing consumer privacy requests against statutory retention mandates and court-ordered legal holds.
- **GDPR Article 17** gives users the right to request erasure of their personal data.
- **Statutory retention** (e.g., tax laws) and **judicial legal holds** (litigation freezes) legally override deletion requests.
- Erasure must be **granular and multi-item**: an all-or-nothing approach either violates tax law or violates privacy rights.

---

## Module 1 Knowledge Check (5 MCQs)

**1. What is the primary purpose of GDPR Article 17?**  
a) To mandate that all customer data be deleted after 30 days automatically.  
b) To grant individuals the right to request the erasure of their personal data without undue delay.  
c) To force companies to publish customer passwords online.  
d) To eliminate foreign key constraints in relational databases.  

**2. What happens if a company deletes customer transaction records that are under an active judicial legal hold?**  
a) The company receives a tax refund.  
b) The database automatically restores the records from cache.  
c) The company commits illegal spoliation of evidence and faces court sanctions.  
d) Nothing, because consumer deletion requests always override court orders.  

**3. Why is an "all-or-nothing" hard delete (`DELETE FROM ...`) dangerous in relational databases?**  
a) It requires too much CPU cooling.  
b) It breaks foreign key referential integrity and destroys historical accounting records.  
c) It converts integers into strings.  
d) It permanently disables database indexes.  

**4. In the Evan Mixed demonstration scenario, why is Evan's wishlist item approved for deletion while his purchase invoice is retained?**  
a) Wishlist items have an expired 3-day retention rule, while purchase invoices are governed by a 730-day statutory tax rule.  
b) The database administrator likes wishlists better than invoices.  
c) Wishlist items are stored in memory, while invoices are stored on disk.  
d) Wishlists cannot contain personal data.  

**5. How does AURORA LEDGER treat GDPR Article 17 within this capstone project?**  
a) As a commercial legal guarantee signed by European regulators.  
b) As an academic and conceptual reference architecture modeling technical compliance mechanisms.  
c) As a proprietary cryptographic algorithm.  
d) As an automated replacement for human judges.  

---

### Module 1 Answers & Explanations
1. **b** — GDPR Article 17 establishes the Right to Erasure, empowering data subjects to request that their PII be removed.
2. **c** — Deleting records subject to an active court order or subpoena constitutes spoliation of evidence, which is illegal.
3. **b** — Naive cascading deletes destroy related foreign-key rows (like order histories and tax ledgers), corrupting relational data models.
4. **a** — Personal data items have category-specific lifecycles; short-term ephemeral data expires quickly, whereas commercial invoices must be preserved for statutory tax audit periods.
5. **b** — The project explicitly clarifies that it is an academic engineering reference architecture, not an accredited legal advisory tool.

---

# Module 2 — Database Foundations

## 2.1 DBMS vs. RDBMS
Before inspecting the internal schema of AURORA LEDGER, you must understand the underlying database software:
- **DBMS (Database Management System):** Software that manages electronic collections of data, providing mechanisms to store, search, and retrieve files (e.g., a simple key-value store or XML repository).
- **RDBMS (Relational Database Management System):** A specialized DBMS based on **E.F. Codd’s Relational Model**. An RDBMS stores information in structured, two-dimensional **tables** (relations) consisting of horizontal **rows** (tuples/records) and vertical **columns** (attributes/fields). Relationships between tables are enforced mathematically using **keys**.

## 2.2 Oracle AI Database 26ai Free Architecture
AURORA LEDGER is built upon **Oracle AI Database 26ai Free**. In Oracle's multitenant database architecture:
- **CDB (Container Database):** The parent database instance providing system memory, background processes, and shared system dictionaries.
- **PDB (Pluggable Database):** A self-contained, portable database environment that runs inside the CDB. AURORA LEDGER resides in the default pluggable database **`FREEPDB1`**.
- **Schema:** A logical collection of database objects (tables, views, triggers, packages, indexes) owned by a specific database user. Our entire compliance engine lives within the **`AURORA_APP`** schema.
- **Schema Isolation:** The Oracle environment also contains an external legacy schema called `CP_PROJECT` (7 tables, 102 rows, 49 objects). AURORA LEDGER connects strictly as `AURORA_APP` and never modifies or depends upon `CP_PROJECT`, demonstrating strict enterprise isolation.

## 2.3 Relational Concepts: Keys, Constraints & Indexes
To ensure data correctness and high query performance, relational databases use strict structural rules:
1. **Primary Key (PK):** A column (or set of columns) that uniquely identifies every single row in a table. It cannot contain `NULL` values. In `APP_USERS`, `USER_ID` is the Primary Key.
2. **Foreign Key (FK):** A column that establishes a direct referential link between a row in one table and the Primary Key of another table. It guarantees **referential integrity**—preventing orphaned records. For instance, `USER_DATA.USER_ID` references `APP_USERS.USER_ID`.
3. **Unique Key (UK):** Enforces that no two rows can have duplicate values in a column (e.g., `APP_USERS.EMAIL`).
4. **Check Constraint (CHK):** A logical rule validating that data inserted into a column meets specific conditions (e.g., `USER_ROLE IN ('USER', 'ADMIN')`).
5. **Identity Column:** A column whose numeric sequence is generated automatically by the database kernel upon insertion. AURORA LEDGER uses:
   ```sql
   NUMBER GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH 1 INCREMENT BY 1)
   ```
6. **Index:** A physical database structure (typically a B-tree) that speeds up data retrieval on frequently searched columns, similar to an index at the back of a book.

## 2.4 The Eight Core Relational Tables of `AURORA_APP`
The authoritative database schema of AURORA LEDGER (`database/schema/01_tables.sql`) consists of exactly eight core tables:

```mermaid
erDiagram
    APP_USERS ||--o{ USER_DATA : owns
    APP_USERS ||--o{ DELETION_REQUESTS : submits
    APP_USERS ||--o{ LEGAL_HOLDS : target_or_creator
    APP_USERS ||--o{ AUDIT_LOGS : actor_or_affected
    DATA_CATEGORIES ||--o{ USER_DATA : classifies
    DATA_CATEGORIES ||--o{ RETENTION_RULES : governs
    DATA_CATEGORIES ||--o{ LEGAL_HOLDS : restricts
    USER_DATA ||--o{ DELETION_REQUEST_ITEMS : snapshotted_as
    USER_DATA ||--o{ LEGAL_HOLDS : target_item
    DELETION_REQUESTS ||--o{ DELETION_REQUEST_ITEMS : contains
    DELETION_REQUESTS ||--o{ AUDIT_LOGS : logged_in

    APP_USERS {
        NUMBER USER_ID PK
        VARCHAR2 FULL_NAME
        VARCHAR2 EMAIL UK
        VARCHAR2 USER_ROLE
        VARCHAR2 PASSWORD_HASH
        VARCHAR2 ACCOUNT_STATUS
    }
    DATA_CATEGORIES {
        VARCHAR2 CATEGORY_CODE PK
        VARCHAR2 CATEGORY_NAME
        VARCHAR2 SENSITIVITY_LEVEL
        NUMBER DEFAULT_RETENTION_DAYS
        NUMBER IS_ACTIVE
    }
    USER_DATA {
        NUMBER DATA_ID PK
        NUMBER USER_ID FK
        VARCHAR2 CATEGORY_CODE FK
        VARCHAR2 DATA_VALUE
        TIMESTAMP ANCHOR_DATE
        NUMBER IS_PURGED
    }
    RETENTION_RULES {
        NUMBER RULE_ID PK
        VARCHAR2 CATEGORY_CODE UK
        NUMBER RETENTION_DAYS
        VARCHAR2 LEGAL_BASIS
        NUMBER IS_ACTIVE
    }
    LEGAL_HOLDS {
        NUMBER HOLD_ID PK
        NUMBER USER_ID FK
        VARCHAR2 HOLD_SCOPE
        VARCHAR2 CATEGORY_CODE FK
        NUMBER DATA_ID FK
        VARCHAR2 HOLD_STATUS
    }
    DELETION_REQUESTS {
        NUMBER REQUEST_ID PK
        NUMBER USER_ID FK
        VARCHAR2 REQUEST_STATUS
        TIMESTAMP REQUEST_DATE
    }
    DELETION_REQUEST_ITEMS {
        NUMBER REQUEST_ITEM_ID PK
        NUMBER REQUEST_ID FK
        NUMBER DATA_ID FK
        VARCHAR2 ITEM_STATUS
        VARCHAR2 DECISION_REASON
    }
    AUDIT_LOGS {
        NUMBER LOG_ID PK
        NUMBER REQUEST_ID FK
        VARCHAR2 ACTION_TYPE
        VARCHAR2 ACTION_DETAILS
        TIMESTAMP ACTION_TIMESTAMP
    }
```

### Table 1: `APP_USERS`
- **Purpose:** Central directory of consumer personas and compliance administrators.
- **Key Columns:** `USER_ID` (PK), `FULL_NAME`, `EMAIL` (UK), `USER_ROLE` (`USER` or `ADMIN`), `PASSWORD_HASH`, `PASSWORD_SALT`, `ACCOUNT_STATUS` (`ACTIVE`, `SUSPENDED`, `DEACTIVATED`).
- **Seeded State:** 10 synthetic personas (Users 1–8 are consumers; Users 9–10 are compliance officers).

### Table 2: `DATA_CATEGORIES`
- **Purpose:** Standardized master lookup catalog defining personal data types.
- **Key Columns:** `CATEGORY_CODE` (PK, e.g., `PHONE`, `PURCHASE_HISTORY`, `WISHLIST`), `CATEGORY_NAME`, `SENSITIVITY_LEVEL` (`STANDARD`, `SENSITIVE`, `CONFIDENTIAL`), `DEFAULT_RETENTION_DAYS`, `IS_ACTIVE`.
- **Seeded State:** 9 standardized categories.

### Table 3: `USER_DATA`
- **Purpose:** Stores the actual granular personal data items belonging to users.
- **Key Columns:** `DATA_ID` (PK), `USER_ID` (FK), `CATEGORY_CODE` (FK), `DATA_VALUE` (e.g., phone string, invoice description), `ANCHOR_DATE` (timestamp used to calculate retention age), `IS_PURGED` (`0` = active, `1` = soft-purged), `PURGED_AT`.
- **Seeded State:** 18 records across demonstration personas (all initialized with `IS_PURGED = 0`).

### Table 4: `RETENTION_RULES`
- **Purpose:** Contains statutory retention durations linked to specific data categories.
- **Key Columns:** `RULE_ID` (PK), `CATEGORY_CODE` (UK, FK), `RETENTION_DAYS`, `LEGAL_BASIS` (e.g., "Statutory Commercial Code & Tax Law"), `POLICY_PURPOSE`, `IS_ACTIVE`, `UPDATED_BY` (FK).
- **Seeded State:** 9 statutory rules (e.g., `WISHLIST`: 3 days, `PURCHASE_HISTORY`: 730 days).

### Table 5: `LEGAL_HOLDS`
- **Purpose:** Judicial and statutory freeze registry that overrides deletion rules.
- **Key Columns:** `HOLD_ID` (PK), `USER_ID` (FK), `HOLD_SCOPE` (`USER_LEVEL`, `CATEGORY_LEVEL`, `ITEM_SPECIFIC`), `CATEGORY_CODE` (FK, nullable), `DATA_ID` (FK, nullable), `HOLD_REASON`, `HOLD_STATUS` (`ACTIVE`, `RELEASED`), `STARTS_AT`, `ENDS_AT`.
- **Scope Alignment Constraint (`CHK_HOLD_TARGET_ALIGNMENT`):**
  - If `HOLD_SCOPE = 'USER_LEVEL'`, then `CATEGORY_CODE` and `DATA_ID` must be `NULL`.
  - If `HOLD_SCOPE = 'CATEGORY_LEVEL'`, then `CATEGORY_CODE` is required, and `DATA_ID` must be `NULL`.
  - If `HOLD_SCOPE = 'ITEM_SPECIFIC'`, then `DATA_ID` is required.

### Table 6: `DELETION_REQUESTS`
- **Purpose:** Master tracking record for consumer erasure requests submitted under GDPR Art. 17.
- **Key Columns:** `REQUEST_ID` (PK), `USER_ID` (FK), `REQUEST_DATE`, `REASON`, `REQUEST_STATUS` (`PENDING`, `PROCESSING`, `COMPLETED`, `REJECTED`), `COMPLETED_AT`, `PROCESSED_BY` (FK).

### Table 7: `DELETION_REQUEST_ITEMS`
- **Purpose:** Line-item decision registry. When a user submits a deletion request, the system takes an immutable snapshot of all their existing `USER_DATA` records into this table.
- **Key Columns:** `REQUEST_ITEM_ID` (PK), `REQUEST_ID` (FK), `DATA_ID` (FK), `CATEGORY_CODE` (FK), `ITEM_STATUS` (`PENDING`, `APPROVED`, `RETAINED`, `PURGED`), `DECISION_REASON`, `REVIEWED_BY` (FK), `REVIEWED_AT`.
- **Unique Constraint (`UK_REQITEM_REQ_DATA`):** A request cannot snapshot the exact same `DATA_ID` more than once (`UNIQUE(REQUEST_ID, DATA_ID)`).

### Table 8: `AUDIT_LOGS`
- **Purpose:** Append-only compliance journal recording every security event, evaluation decision, rule modification, and purge execution.
- **Key Columns:** `LOG_ID` (PK), `REQUEST_ID` (FK, nullable), `ACTION_TYPE` (e.g., `REQUEST_RECEIVED`, `ITEMS_EVALUATED`, `DRY_RUN_PROCESSED`, `EXECUTION_COMPLETED`), `ACTION_DETAILS`, `ACTION_TIMESTAMP`, `ACTOR_USER_ID` (FK), `AFFECTED_USER_ID` (FK).
- **Immutability:** Protected by trigger `TRG_AUDIT_LOGS_IMMUTABLE`, which throws error `ORA-20050` on any attempt to `UPDATE` or `DELETE`.

---

## Module 2 Recap
- An **RDBMS** stores data in structured tables linked by Primary and Foreign keys.
- AURORA LEDGER runs in **Oracle AI Database 26ai Free** inside pluggable database **`FREEPDB1`** under schema **`AURORA_APP`**.
- The schema comprises **eight tables**: `APP_USERS`, `DATA_CATEGORIES`, `USER_DATA`, `RETENTION_RULES`, `LEGAL_HOLDS`, `DELETION_REQUESTS`, `DELETION_REQUEST_ITEMS`, and `AUDIT_LOGS`.
- Constraints enforce domain integrity, prevent invalid hold configurations, and protect foreign-key relationships.

---

## Module 2 Knowledge Check (5 MCQs)

**1. What is the role of a Foreign Key in a relational database?**  
a) To automatically encrypt passwords.  
b) To enforce referential integrity by linking a column to the Primary Key of another table.  
c) To speed up hard disk rotation.  
d) To convert relational tables into JSON files.  

**2. Which Oracle pluggable database (PDB) hosts the AURORA LEDGER application?**  
a) `ORCLPDB`  
b) `FREEPDB1`  
c) `XEPDB1`  
d) `SYSTEM_PDB`  

**3. In `AURORA_APP`, what table stores the individual personal data records (such as phone numbers and search logs) belonging to a user?**  
a) `DATA_CATEGORIES`  
b) `RETENTION_RULES`  
c) `USER_DATA`  
d) `DELETION_REQUESTS`  

**4. What does the `CHK_HOLD_TARGET_ALIGNMENT` check constraint enforce on the `LEGAL_HOLDS` table?**  
a) That all legal holds expire within 24 hours.  
b) That the target columns (`CATEGORY_CODE`, `DATA_ID`) strictly match the declared `HOLD_SCOPE`.  
c) That only administrators can log in.  
d) That all user passwords must contain numbers.  

**5. Why are consumer deletion requests split into two separate tables: `DELETION_REQUESTS` and `DELETION_REQUEST_ITEMS`?**  
a) To satisfy First Normal Form and allow each personal data item to be evaluated and decided independently.  
b) Because Oracle does not allow more than four columns per table.  
c) To separate admin users from standard users.  
d) To hide customer data from the audit log.  

---

### Module 2 Answers & Explanations
1. **b** — Foreign keys guarantee that child records always reference valid, existing parent records, preventing orphaned data.
2. **b** — The project runs specifically inside `FREEPDB1` in Oracle AI Database 26ai Free.
3. **c** — `USER_DATA` holds the granular records linked to users via `USER_ID`.
4. **b** — It guarantees data integrity: a user-level hold cannot have a specific category or item ID attached, whereas an item-specific hold must specify a `DATA_ID`.
5. **a** — This master-detail relational design enables granular, line-item decision making (`APPROVED` vs. `RETAINED`) rather than a naive all-or-nothing approach.

---

# Module 3 — SQL Mastery

## 3.1 Understanding SQL (Structured Query Language)
**SQL** is the standard declarative programming language used to interact with relational databases. In a declarative language, you state *what* data you want, and the database query optimizer figures out *how* to retrieve it efficiently.

SQL commands are divided into functional sub-languages:
- **DQL (Data Query Language):** `SELECT` — retrieves records from the database.
- **DML (Data Manipulation Language):** `INSERT`, `UPDATE`, `DELETE` — modifies table records.
- **DDL (Data Definition Language):** `CREATE`, `ALTER`, `DROP` — defines table schemas, constraints, and indexes.
- **TCL (Transaction Control Language):** `COMMIT`, `ROLLBACK` — manages transactional boundaries.

## 3.2 Core SQL Clauses & Joins
When retrieving data, SQL uses structured clauses in a strict logical order:
- `SELECT`: Specifies the columns or expressions to display.
- `FROM`: Identifies the source table(s) or view(s).
- `WHERE`: Filters individual rows based on boolean conditions.
- `GROUP BY`: Aggregates multiple rows sharing common values into summary rows.
- `HAVING`: Filters grouped summary rows (applied after aggregation).
- `ORDER BY`: Sorts the final result set in ascending (`ASC`) or descending (`DESC`) order.

### Joins: Combining Relational Tables
Because relational databases split data across normalized tables to prevent redundancy, we use **JOINs** to reassemble related records:
- **INNER JOIN:** Returns rows only when there is a match in *both* tables.
- **LEFT (OUTER) JOIN:** Returns *all* rows from the left table, plus matched records from the right table. If there is no match on the right, it fills the missing columns with `NULL`.

## 3.3 Aggregate Functions & Subqueries
- `COUNT(*)`: Counts the total number of rows.
- `COUNT(CASE WHEN ... THEN 1 END)`: Conditional aggregation, counting only rows meeting a specific condition.
- `NVL(expression, default_value)`: An Oracle function that replaces `NULL` with a fallback value.
- **Subquery:** A query nested inside another query (e.g., inside a `FROM` or `WHERE` clause) to calculate intermediate result sets.

## 3.4 Actual SQL Examples from AURORA LEDGER

### Example 1: The Request Summary View Query (`database/views/01_reporting_views.sql`)
The view `VW_DELETION_REQUEST_SUMMARY` calculates a real-time summary of approved, retained, and purged items for every deletion request:

```sql
SELECT 
    r.REQUEST_ID,
    r.USER_ID,
    u.FULL_NAME                  AS USER_NAME,
    r.REQUEST_STATUS,
    NVL(stats.TOTAL_ITEMS, 0)    AS TOTAL_ITEMS_COUNT,
    NVL(stats.APPROVED_ITEMS, 0) AS APPROVED_ITEMS_COUNT,
    NVL(stats.RETAINED_ITEMS, 0) AS RETAINED_ITEMS_COUNT,
    NVL(stats.PURGED_ITEMS, 0)   AS PURGED_ITEMS_COUNT
FROM DELETION_REQUESTS r
JOIN APP_USERS u ON r.USER_ID = u.USER_ID
LEFT JOIN (
    SELECT 
        REQUEST_ID,
        COUNT(*) AS TOTAL_ITEMS,
        COUNT(CASE WHEN ITEM_STATUS = 'APPROVED' THEN 1 END) AS APPROVED_ITEMS,
        COUNT(CASE WHEN ITEM_STATUS = 'RETAINED' THEN 1 END) AS RETAINED_ITEMS,
        COUNT(CASE WHEN ITEM_STATUS = 'PURGED'   THEN 1 END) AS PURGED_ITEMS
    FROM DELETION_REQUEST_ITEMS
    GROUP BY REQUEST_ID
) stats ON r.REQUEST_ID = stats.REQUEST_ID;
```
**Why this matters:** Notice the `LEFT JOIN` on the subquery `stats`. If a deletion request has just been created and has zero items snapshotted yet, an `INNER JOIN` would drop the request from the output entirely! The `LEFT JOIN` and `NVL()` ensure the request appears with `0` total items.

### Example 2: The Non-Destructive Soft-Purge `UPDATE`
When AURORA LEDGER executes an approved erasure in `PKG_COMPLIANCE_ENGINE`, it does **not** execute a destructive `DELETE FROM USER_DATA`. Instead, it executes an in-place field redaction:

```sql
UPDATE USER_DATA
SET DATA_VALUE = '[PURGED_RTBF_VERIFIED]',
    IS_PURGED  = 1,
    PURGED_AT  = CURRENT_TIMESTAMP
WHERE DATA_ID = :1 
  AND IS_PURGED = 0;
```
**Why this matters:**
1. It overwrites sensitive PII with the redaction tombstone `[PURGED_RTBF_VERIFIED]`.
2. It sets `IS_PURGED = 1` and marks the exact timestamp.
3. Crucially, the row itself and its `DATA_ID = :1` **remain physically in the database**. Foreign keys in `DELETION_REQUEST_ITEMS` and `AUDIT_LOGS` remain 100% valid, preserving relational graph integrity.

## 3.5 Read-Only Operations vs. Data-Changing Operations
Understanding the boundary between read-only and data-changing SQL is essential for verification safety:
- **Read-Only Operations:** `SELECT` queries and viewing database views. These do not acquire persistent exclusive locks, do not modify table blocks, and do not advance table row counts. During Task 6 smoke testing, all verifications were strictly read-only.
- **Data-Changing Operations:** `INSERT`, `UPDATE`, `DELETE`, and `ALTER TABLE`. These modify database state and must be protected by transactions (`COMMIT` / `ROLLBACK`).

---

## Module 3 Recap
- **SQL** is a declarative language containing DQL (`SELECT`), DML (`INSERT`, `UPDATE`, `DELETE`), and DDL (`CREATE`, `ALTER`).
- **LEFT JOIN** preserves all rows from the primary table even when matching records are absent in the joined table.
- **Conditional aggregation** (`COUNT(CASE WHEN ... THEN 1 END)`) enables multi-state tallying in a single query.
- AURORA LEDGER performs **field-level soft-purging** via `UPDATE` rather than destructive `DELETE`, protecting relational foreign keys.

---

## Module 3 Knowledge Check (5 MCQs)

**1. What is the fundamental difference between an `INNER JOIN` and a `LEFT JOIN`?**  
a) `INNER JOIN` only works on numbers; `LEFT JOIN` works on text.  
b) `INNER JOIN` returns rows only when there is a match in both tables; `LEFT JOIN` returns all rows from the left table even if there is no match on the right.  
c) `INNER JOIN` deletes data; `LEFT JOIN` inserts data.  
d) `INNER JOIN` is an Oracle proprietary feature.  

**2. What does the Oracle function `NVL(val, 0)` do?**  
a) It converts a string into a timestamp.  
b) If `val` is `NULL`, it replaces it with `0`; otherwise, it returns `val`.  
c) It deletes the column if it equals `0`.  
d) It creates a new database view.  

**3. In AURORA LEDGER, how is an approved personal data record erased?**  
a) The database administrator drops the entire table.  
b) The backend executes `DROP DATABASE`.  
c) An `UPDATE` query overwrites `DATA_VALUE` with `[PURGED_RTBF_VERIFIED]` and sets `IS_PURGED = 1`.  
d) A background cron job runs `TRUNCATE TABLE USER_DATA`.  

**4. Why does AURORA LEDGER avoid executing `DELETE FROM USER_DATA WHERE DATA_ID = ...`?**  
a) Because SQL does not support the `DELETE` keyword.  
b) Because hard deleting the row would trigger foreign key constraint errors or cascade-delete audit references.  
c) Because `USER_DATA` is a read-only table.  
d) Because Oracle charges money for every `DELETE` statement.  

**5. Which SQL clause is used to filter summary rows after a `GROUP BY` aggregation?**  
a) `WHERE`  
b) `ORDER BY`  
c) `HAVING`  
d) `START WITH`  

---

### Module 3 Answers & Explanations
1. **b** — An `INNER JOIN` filters out non-matching rows, while a `LEFT JOIN` guarantees that left-side parent rows are preserved with `NULL` placeholders for missing child data.
2. **b** — `NVL()` is Oracle’s null-value substitution function.
3. **c** — The application performs field-level redaction and flags `IS_PURGED = 1`, preserving the row and its foreign keys.
4. **b** — Hard deletes break foreign key links in `DELETION_REQUEST_ITEMS` and `AUDIT_LOGS`, violating historical relational integrity.
5. **c** — `WHERE` filters rows *before* grouping; `HAVING` filters grouped summaries *after* aggregation.

---

# Module 4 — PL/SQL Programming & Database Packages

## 4.1 SQL vs. PL/SQL
While SQL is powerful for set-based data retrieval, it lacks general procedural programming constructs: it cannot declare local variables, execute `IF/THEN/ELSE` conditional branches, loop over cursor result sets, or catch and handle exceptions.

To address this, Oracle developed **PL/SQL (Procedural Language/Structured Query Language)**.
- **Execution Efficiency:** Instead of sending twenty separate SQL queries back and forth across the network between the Java backend and the database server, a single PL/SQL stored package executes inside the database kernel in a single round-trip, dramatically reducing network latency.
- **Kernel-Level Authority:** Placing compliance rules in PL/SQL ensures that no application—whether Java, Python, or an ad-hoc SQL developer console—can bypass legal hold checks or erase data improperly.

## 4.2 Core PL/SQL Constructs
- **Anonymous Blocks:** Unnamed PL/SQL blocks executed on the fly (`DECLARE ... BEGIN ... END;`).
- **Procedures:** Named PL/SQL subprograms that perform actions (taking `IN`, `OUT`, or `IN OUT` parameters).
- **Functions:** Subprograms that compute and `RETURN` a single value.
- **Packages:** Two-part database containers:
  1. **Package Specification (`CREATE OR REPLACE PACKAGE`):** The public interface declaring available procedures, functions, and types.
  2. **Package Body (`CREATE OR REPLACE PACKAGE BODY`):** The private implementation containing actual PL/SQL code.
- **Exceptions:** Error handling mechanisms. In PL/SQL, custom user errors are raised using:
  ```sql
  RAISE_APPLICATION_ERROR(error_number, error_message);
  ```
  Oracle reserves error numbers between `-20000` and `-20999` for user-defined application errors.

## 4.3 The Three Authoritative Packages in AURORA LEDGER
All compliance logic in `AURORA_APP` (`database/procedures/01_compliance_packages.sql`) is organized into three stored packages:

```mermaid
flowchart TD
    subgraph Packages ["Authoritative PL/SQL Packages"]
        PKG_COMPLIANCE["PKG_COMPLIANCE_ENGINE<br/>(Core Compliance Kernel)"]
        PKG_RULE["PKG_RULE_MANAGER<br/>(Policy Governance)"]
        PKG_AUDIT["PKG_AUDIT<br/>(Immutable Logging)"]
    end
    
    subgraph Methods ["Key Methods & Execution"]
        IS_HOLD["IS_ITEM_ON_HOLD()"]
        IS_EXP["IS_RETENTION_EXPIRED()"]
        SUBMIT["SUBMIT_REQUEST()"]
        EVAL["EVALUATE_ITEMS()"]
        EXEC["EXECUTE_PROCESSING()"]
        LOG["LOG_EVENT()"]
    end
    
    PKG_COMPLIANCE --> IS_HOLD
    PKG_COMPLIANCE --> IS_EXP
    PKG_COMPLIANCE --> SUBMIT
    PKG_COMPLIANCE --> EVAL
    PKG_COMPLIANCE --> EXEC
    PKG_AUDIT --> LOG
    
    EVAL --> IS_HOLD
    EVAL --> IS_EXP
    EXEC --> LOG
```

### 1. `PKG_AUDIT`
- **Purpose:** Centralized, atomic compliance logging helper.
- **Key Method:** `LOG_EVENT(P_REQUEST_ID, P_ACTION_TYPE, P_ACTION_DETAILS, P_ACTOR_USER_ID, P_AFFECTED_USER_ID, P_DATA_ID, P_ACTION_REASON)`.
- **Architectural Design:** Inserts directly within the caller's transaction boundary without swallowing exceptions. If the audit insert fails, the calling transaction fails, preventing "silent" compliance actions.

### 2. `PKG_RULE_MANAGER`
- **Purpose:** Governance and lifecycle management of retention policies and legal holds.
- **Key Methods:**
  - `SET_RETENTION_RULE`: Updates the statutory retention duration for a category.
  - `CREATE_LEGAL_HOLD`: Imposes a judicial freeze at `USER_LEVEL`, `CATEGORY_LEVEL`, or `ITEM_SPECIFIC` scope.
  - `RELEASE_LEGAL_HOLD`: Releases an active freeze with a mandatory legal justification reason.

### 3. `PKG_COMPLIANCE_ENGINE`
- **Purpose:** The core compliance kernel orchestrating erasure request submissions, multi-gate evaluation, dry-run simulation, and live soft-purging.
- **Key Functions & Procedures:**
  - `IS_ITEM_ON_HOLD(P_DATA_ID NUMBER) RETURN NUMBER`: Returns `1` if the item is frozen by an active user-, category-, or item-level hold; returns `0` otherwise.
  - `IS_RETENTION_EXPIRED(P_DATA_ID NUMBER) RETURN NUMBER`: Compares the item's `ANCHOR_DATE` against its category's `RETENTION_DAYS`. Returns `1` if expired (eligible); returns `0` if still within the retention window.
  - `SUBMIT_REQUEST(P_USER_ID, P_REASON, P_REQUEST_ID OUT)`: Validates user status, prevents duplicate pending requests, inserts into `DELETION_REQUESTS`, and snapshots active records into `DELETION_REQUEST_ITEMS`.
  - `EVALUATE_ITEMS(P_REQUEST_ID, P_REVIEWER_ID)`: Loops over all snapshotted items for a request, runs the multi-gate check, and marks decisions as `APPROVED` or `RETAINED` with statutory explanations.
  - `EXECUTE_PROCESSING(P_REQUEST_ID, P_OPERATOR_ID, P_DRY_RUN)`: Processes the request. If `P_DRY_RUN = 'TRUE'`, it simulates the purge, recording dry-run audit entries without updating `USER_DATA`. If `P_DRY_RUN = 'FALSE'`, it performs field-level redaction on approved items and marks the request `COMPLETED`.

## 4.4 The Immutable Audit Trigger & `ORA-20050`
Enterprise privacy regulations require proof that compliance ledgers cannot be tampered with. To guarantee append-only immutability, AURORA LEDGER attaches trigger **`TRG_AUDIT_LOGS_IMMUTABLE`** (`database/triggers/01_audit_triggers.sql`) to the `AUDIT_LOGS` table:

```sql
CREATE OR REPLACE TRIGGER TRG_AUDIT_LOGS_IMMUTABLE
BEFORE UPDATE OR DELETE ON AUDIT_LOGS
FOR EACH ROW
BEGIN
    RAISE_APPLICATION_ERROR(
        -20050,
        'Compliance Violation: AUDIT_LOGS is an append-only immutable ledger. Modification (UPDATE) and deletion (DELETE) are prohibited.'
    );
END;
/
```
**How it works:** Even if a database administrator or compromised backend service executes `DELETE FROM AUDIT_LOGS;` or `UPDATE AUDIT_LOGS SET ...`, the Oracle trigger fires *before* the operation and aborts the statement with error code **`ORA-20050`**. Only `INSERT` statements are permitted.

## 4.5 The Six Specialized Reporting Views
The database schema includes six relational views (`database/views/01_reporting_views.sql`) designed for compliance monitoring:
1. **`VW_COMPLIANCE_AUDIT_TRAIL`:** Resolves user IDs in audit logs to actor and affected user names and roles.
2. **`VW_DELETION_REQUEST_SUMMARY`:** Summarizes counts of total, approved, retained, purged, and pending items per request.
3. **`VW_ITEM_DECISION_REPORT`:** Detailed line-item report displaying compliance justifications (e.g., "APPROVED FOR PURGE", "RETAINED PURSUANT TO STATUTORY LAW").
4. **`VW_LEGAL_HOLDS_ACTIVE`:** Aggregates currently active legal holds overriding erasure requests.
5. **`VW_USER_DATA_SUMMARY`:** Summarizes user personal data footprints, record counts, and purge statuses per category.
6. **`VW_ACTIVE_RETENTION_POLICIES`:** Maps personal data categories to active statutory retention durations and legal bases.

---

## Module 4 Recap
- **PL/SQL** adds procedural programming (variables, loops, conditions, exception handling) to SQL and executes directly inside the database kernel.
- Packages have two distinct parts: the public **Specification** and the private **Body**.
- AURORA LEDGER uses three packages: **`PKG_AUDIT`**, **`PKG_RULE_MANAGER`**, and **`PKG_COMPLIANCE_ENGINE`**.
- Trigger **`TRG_AUDIT_LOGS_IMMUTABLE`** intercepts any `UPDATE` or `DELETE` on `AUDIT_LOGS` and throws **`ORA-20050`**, guaranteeing an unalterable audit ledger.
- Six specialized **reporting views** aggregate real-time compliance metrics and human-readable audit journals.

---

## Module 4 Knowledge Check (5 MCQs)

**1. Why does AURORA LEDGER implement compliance decision logic in PL/SQL stored packages rather than exclusively in Java backend code?**  
a) Because Java cannot connect to relational databases.  
b) To enforce authoritative kernel-level governance and eliminate multi-hop network round trips.  
c) Because PL/SQL code is automatically converted into web pages.  
d) Because Oracle does not allow Java to query tables.  

**2. What happens if an administrator tries to run `DELETE FROM AUDIT_LOGS WHERE LOG_ID = 5;`?**  
a) The row is deleted immediately without any warning.  
b) The database prompts the user for their credit card.  
c) Trigger `TRG_AUDIT_LOGS_IMMUTABLE` intercepts the command and aborts it with error `ORA-20050`.  
d) The row is archived to a floppy disk.  

**3. In `PKG_COMPLIANCE_ENGINE`, what does function `IS_ITEM_ON_HOLD(P_DATA_ID)` return if the record is protected by an active legal hold?**  
a) The string `'TRUE'`  
b) The integer `1`  
c) The integer `0`  
d) A `NULL` pointer  

**4. What is the difference between a PL/SQL Package Specification and a Package Body?**  
a) The Specification is written in Java; the Body is written in C.  
b) The Specification declares public method signatures; the Body implements the actual executable code.  
c) The Specification contains table data; the Body contains indexes.  
d) There is no difference; they are exact duplicates.  

**5. What is the purpose of the `VW_COMPLIANCE_AUDIT_TRAIL` view?**  
a) To reset user passwords automatically.  
b) To provide a human-readable journal of audit events by joining user IDs to their actual names and roles.  
c) To delete audit logs older than 30 days.  
d) To encrypt all columns using AES-256.  

---

### Module 4 Answers & Explanations
1. **b** — Database stored packages provide authoritative, kernel-level enforcement that cannot be bypassed by external application bugs, while executing set-based evaluations in a single database round-trip.
2. **c** — The immutability trigger raises application error `-20050`, blocking all updates and deletions.
3. **b** — In Oracle PL/SQL, boolean values cannot be queried directly in SQL expressions, so standard compliance functions return numeric flags (`1` for true/on hold, `0` for false/not on hold).
4. **b** — The specification acts as the public interface contract, while the body encapsulates the private algorithmic implementation.
5. **b** — It resolves raw foreign-key user IDs to actor and affected user names (`FULL_NAME`, `USER_ROLE`), making logs instantly understandable to compliance officers.

---

# Module 5 — Compliance Logic & Decision Engineering

## 5.1 The Two Fundamental Compliance Gates
When evaluating whether a personal data item can be legally erased under GDPR Article 17, AURORA LEDGER enforces a strict **Two-Gate Decision Hierarchy**:

```mermaid
flowchart TD
    Start["Item Evaluated<br/>(P_DATA_ID)"] --> Gate1{"Gate 1: Legal Hold Check<br/>IS_ITEM_ON_HOLD(P_DATA_ID) == 1?"}
    
    Gate1 -- Yes --> RetainedHold["DECISION: RETAINED<br/>Reason: Active Legal Hold Overrides Deletion<br/>(Litigation / Regulatory Freeze)"]
    Gate1 -- No --> Gate2{"Gate 2: Statutory Retention<br/>IS_RETENTION_EXPIRED(P_DATA_ID) == 1?"}
    
    Gate2 -- No --> RetainedPolicy["DECISION: RETAINED<br/>Reason: Statutory Retention Period Active<br/>(Commercial Code / Tax Laws)"]
    Gate2 -- Yes --> Approved["DECISION: APPROVED FOR PURGE<br/>Reason: Retention Expired & No Active Legal Holds"]
```

### Gate 1: Judicial Legal Hold Check (Top Priority)
- **Concept:** Court subpoenas, regulatory inquiries, and litigation preservation notices **always override** privacy erasure requests.
- **Implementation:** `PKG_COMPLIANCE_ENGINE.IS_ITEM_ON_HOLD(P_DATA_ID)`.
- **Rule:** If an active legal hold covers this item (at User, Category, or Item scope), the evaluation **immediately halts**. The item is marked **`RETAINED`** with a reason such as *"Active legal hold overrides erasure."* The retention expiration date is not even considered.

### Gate 2: Statutory Retention Duration Check
- **Concept:** If no legal hold exists, the engine checks whether the mandatory statutory preservation window has elapsed.
- **Implementation:** `PKG_COMPLIANCE_ENGINE.IS_RETENTION_EXPIRED(P_DATA_ID)`.
- **Formula:**
  $$\text{Anchor Date} \le \text{Current Timestamp} - \text{Retention Days}$$
- **Rule:**
  - If the item's age is **greater than** the statutory retention duration, the retention period has expired. **Decision: `APPROVED`**.
  - If the item is still **within** its mandatory retention window, it cannot be legally deleted. **Decision: `RETAINED`**.

## 5.2 The Three Scopes of Legal Holds
Legal holds in `LEGAL_HOLDS` support three hierarchical levels of granularity:
1. **`USER_LEVEL`:** Freezes *all* data items belonging to the target user across all categories (e.g., synthetic persona Charlie Disputed, `USER_ID = 3`, undergoing civil litigation).
2. **`CATEGORY_LEVEL`:** Freezes *all* data items of a specific category for a target user (e.g., freezing all `PURCHASE_HISTORY` for a tax audit while allowing browsing history to be evaluated).
3. **`ITEM_SPECIFIC`:** Freezes one specific `DATA_ID` record (e.g., a single disputed transaction line).

## 5.3 Snapshot Isolation: Why We Snapshot Request Items
When a user clicks "Submit Deletion Request", `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST` immediately copies references to all active records in `USER_DATA` into `DELETION_REQUEST_ITEMS`.
- **Why snapshot?** If a user adds new browsing telemetry *after* submitting their deletion request, that new activity was not part of the evaluated request. Snapshotting freezes the scope of the audit request, creating an immutable, point-in-time boundary for compliance review.

## 5.4 Dry-Run Simulation vs. Live Soft-Purge
Enterprise compliance officers must be able to audit the impact of an erasure operation before making permanent changes. AURORA LEDGER supports two execution modes via `PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING(P_REQUEST_ID, P_OPERATOR_ID, P_DRY_RUN)`:

| Feature / Behavior | Dry-Run Simulation (`P_DRY_RUN = 'TRUE'`) | Live Soft-Purge (`P_DRY_RUN = 'FALSE'`) |
| :--- | :--- | :--- |
| **HTTP Endpoint** | `POST /api/admin/requests/{id}/process` with `{"dryRun": true}` | `POST /api/admin/requests/{id}/process` with `{"dryRun": false}` |
| **`USER_DATA` Modification** | **None.** All 18 rows remain untouched; `IS_PURGED` stays `0`. | **Soft-Purge.** `DATA_VALUE` set to `[PURGED_RTBF_VERIFIED]`, `IS_PURGED` set to `1`. |
| **Item Status Updated** | Items remain in their evaluated status (`APPROVED` / `RETAINED`). | Approved items transition from `APPROVED` $\rightarrow$ `PURGED`. |
| **Master Request Status** | Transitions from `PENDING` $\rightarrow$ `PROCESSING`. | Transitions to `COMPLETED`. |
| **Audit Log Entry** | Action type: **`DRY_RUN_PROCESSED`**. | Action type: **`EXECUTION_COMPLETED`**. |
| **Operational Goal** | Enables compliance review, report generation, and impact preview. | Permanent, irreversible destruction of sensitive PII payloads. |

> [!IMPORTANT]
> **Verification State Certification:** During Task 5, Task 6 smoke testing, and Task 7 presentation verification, Request #1 remained in **`PROCESSING`** status. Zero live soft-purges were executed against Request #1, preserving all 18 baseline demonstration records with `IS_PURGED = 0`.

---

## Module 5 Recap
- Compliance decisions use a **Two-Gate Hierarchy**: Gate 1 (Legal Holds) takes absolute precedence over Gate 2 (Statutory Retention).
- Legal holds operate across three distinct scopes: **`USER_LEVEL`**, **`CATEGORY_LEVEL`**, and **`ITEM_SPECIFIC`**.
- Erasure requests take a **point-in-time snapshot** of user data records into `DELETION_REQUEST_ITEMS`.
- **Dry-run simulation** (`dryRun: true`) allows compliance officers to verify decisions safely without altering personal data records.
- **Live processing** (`dryRun: false`) performs irreversible field-level soft-purging (`[PURGED_RTBF_VERIFIED]`).

---

## Module 5 Knowledge Check (5 MCQs)

**1. If a personal data record has an expired retention rule of 10 days, but is also subject to an active court legal hold, what is the final compliance decision?**  
a) `APPROVED FOR PURGE`, because retention expired.  
b) `RETAINED`, because legal holds take absolute priority over retention rules.  
c) The record is randomly deleted.  
d) The database crashes with a fatal error.  

**2. What are the three scopes supported by the `LEGAL_HOLDS` table in AURORA LEDGER?**  
a) `LOCAL`, `REGIONAL`, `GLOBAL`  
b) `USER_LEVEL`, `CATEGORY_LEVEL`, `ITEM_SPECIFIC`  
c) `TABLE`, `VIEW`, `INDEX`  
d) `READ`, `WRITE`, `EXECUTE`  

**3. What is the mathematical condition for retention expiration in AURORA LEDGER?**  
a) $\text{Anchor Date} > \text{Current Timestamp}$  
b) $\text{Anchor Date} \le \text{Current Timestamp} - \text{Retention Days}$  
c) $\text{Retention Days} = 0$  
d) $\text{Data ID} > 100$  

**4. What does executing a dry-run simulation (`{"dryRun": true}`) do to the records in `USER_DATA`?**  
a) It replaces all text with exclamation marks.  
b) It permanently deletes all records.  
c) It leaves all records completely untouched (`IS_PURGED` remains `0`).  
d) It moves the table into a temporary tablespace.  

**5. What is the recorded status of demonstration Request #1 in the verified baseline?**  
a) `COMPLETED` with 100% data purged.  
b) `REJECTED` by the database.  
c) `PROCESSING` with 3 approved items and 3 retained items, with zero live purges executed.  
d) `PENDING` with no items snapshotted.  

---

### Module 5 Answers & Explanations
1. **b** — Legal holds represent judicial preservation mandates and strictly override statutory expiration dates.
2. **b** — The schema explicitly validates `HOLD_SCOPE IN ('USER_LEVEL', 'CATEGORY_LEVEL', 'ITEM_SPECIFIC')`.
3. **b** — An item is expired when its creation/anchor timestamp is older than the current timestamp minus the mandatory retention duration.
4. **c** — A dry-run simulation is non-destructive; it models the purge and logs audit records without modifying personal data payloads.
5. **c** — Request #1 was evaluated (3 items approved, 3 items retained) and processed in simulation mode, leaving its status as `PROCESSING` and all records intact.

---

# Module 6 — Java Backend Architecture

## 6.1 Java 11 LTS & The Zero-Framework Philosophy
The backend service of AURORA LEDGER is built using **Java 11 Long-Term Support (LTS)**. Rather than relying on heavyweight, multi-megabyte enterprise frameworks like Spring Boot, Quarkus, or external servlet containers (such as Apache Tomcat), AURORA LEDGER uses standard, built-in Java Standard Edition libraries:
- **Server:** `com.sun.net.httpserver.HttpServer` listening on port `8080`.
- **Zero Third-Party Web Dependencies:** Eliminates vulnerability risks (CVEs), supply-chain package bloat, and runtime overhead. The backend boots in under 200 milliseconds.

```mermaid
flowchart LR
    Client["Browser / REST Client"] <--> |Port 8080 HTTP| Server["AuroraHttpServer<br/>(com.sun.net.httpserver)"]
    
    subgraph Handlers ["HTTP Handlers & Middleware"]
        Auth["AuthHandler<br/>(/api/auth/*)"]
        User["UserPortalHandler<br/>(/api/user/*)"]
        Admin["AdminPortalHandler<br/>(/api/admin/*)"]
        Health["HealthHandler<br/>(/api/health)"]
    end
    
    Server --> Auth
    Server --> User
    Server --> Admin
    Server --> Health
    
    subgraph DAOs ["Data Access Objects (DAO)"]
        UserDao["UserDao"]
        UserPortalDao["UserPortalDao"]
        AdminPortalDao["AdminPortalDao"]
    end
    
    User --> UserPortalDao
    Admin --> AdminPortalDao
    Auth --> UserDao
    
    subgraph DB ["Oracle Connectivity"]
        ConnFactory["ConnectionFactory<br/>(3s Timeout)"]
        Driver["Oracle JDBC<br/>(ojdbc11.jar)"]
    end
    
    UserPortalDao --> ConnFactory
    AdminPortalDao --> ConnFactory
    UserDao --> ConnFactory
    ConnFactory --> Driver
    Driver <--> |Port 1521| Oracle[("Oracle FREEPDB1<br/>AURORA_APP")]
```

## 6.2 The Data Access Object (DAO) Pattern
To maintain clean separation of concerns, the backend strictly follows the **DAO Pattern**:
- **Handlers** (`com.aurora.ledger.http.handler.*`) process incoming HTTP request parameters, parse JSON payloads, and format HTTP status codes and responses.
- **DAOs** (`com.aurora.ledger.dao.*`) contain all database SQL queries, `PreparedStatement` mappings, and PL/SQL `CallableStatement` invocations.
- **Why this matters:** If the database schema or query changes, zero HTTP routing code needs modification. The persistence layer remains entirely decoupled from the presentation layer.

## 6.3 Oracle JDBC & `ConnectionFactory`
Java connects to Oracle AI Database 26ai Free via the official Oracle Thin Driver (**`ojdbc11.jar`**).
- **Direct Connection Management:** Connections are established using `java.sql.DriverManager.getConnection(...)` targeted at `jdbc:oracle:thin:@localhost:1521/FREEPDB1`.
- **3-Second Login Timeout:** `ConnectionFactory.java` explicitly calls `DriverManager.setLoginTimeout(3)`. If the Oracle listener is stopped or unreachable, the backend fails fast within 3 seconds rather than hanging threads indefinitely.
- **Strict Leak Prevention:** All database operations utilize Java’s `try-with-resources` construct:
  ```java
  try (Connection conn = ConnectionFactory.getConnection();
       PreparedStatement stmt = conn.prepareStatement(SQL)) {
      // Execute query
  } // Automatically closes stmt and conn, preventing connection exhaustion
  ```

## 6.4 Authentication, Sessions & Anti-IDOR Security
- **Credential Hashing:** Passwords are verified using PBKDF2 with SHA-256 (`PasswordVerifier.java`), matching the hashed credentials in `APP_USERS`.
- **Session Tokens:** Upon successful login (`POST /api/auth/login`), `SessionManager.java` generates an in-memory, cryptographically random **64-character hex Bearer token** with a Time-To-Live (TTL) of 2 hours.
- **Role-Based Access Control (RBAC):** `AuthMiddleware.java` validates tokens and checks roles. Standard consumers can only reach `/api/user/*`; compliance officers can reach `/api/admin/*`.

### What is IDOR and How Does AURORA LEDGER Prevent It?
**IDOR (Insecure Direct Object Reference)** is a common web security vulnerability where an attacker modifies a URL parameter (e.g., changing `/api/user?userId=5` to `/api/user?userId=2`) to view another customer’s private records.
- **The AURORA LEDGER Defense:** In `UserPortalHandler.java`, the handler **never** accepts a `userId` from the request body or URL path. Instead, it inspects the Bearer token in the `Authorization` header, asks `SessionManager` which user owns that token, and uses that cryptographically verified ID. A user cannot view or delete another person’s data under any circumstances.

## 6.5 Reconciled REST API Inventory (18 Canonical + 7 Aliases = 25 Total Handled)
As established in Task 3B Table 2.1, the Java backend implements **18 canonical endpoint specifications** plus **7 convenience/legacy aliases**, totaling **25 handled REST routes**:

### 1. System & Authentication (4 Routes: 4 Canonical)
- `GET /api/health`: Probes Oracle JDBC connectivity via `SELECT 1 FROM DUAL`.
- `POST /api/auth/login`: Authenticates credentials; returns 64-char Bearer token and user role.
- `POST /api/auth/logout`: Invalidates session token in `SessionManager`.
- `GET /api/auth/me`: Returns current authenticated user context and role.

### 2. User Privacy Portal (8 Routes: 5 Canonical + 3 Aliases)
- `GET /api/user/dashboard`: User summary metrics and active request status.
- `GET /api/user/data` *(Alias: `GET /api/users/{id}/data`)*: Granular personal data footprint.
- `POST /api/user/requests` *(Alias: `POST /api/requests`)*: Submits erasure request via `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST`.
- `GET /api/user/requests` *(Alias: `GET /api/users/{id}/requests`)*: Active and past request history.
- `GET /api/user/requests/{id}`: Detailed line-item decisions for a specific request.
- `GET /api/user/retention-info`: Explains statutory category retention countdowns.

### 3. Admin Governance & Compliance (13 Routes: 9 Canonical + 4 Aliases)
- `GET /api/admin/dashboard` & `GET /api/admin/kpis` *(Alias: `GET /api/dashboard/kpis`)*: Enterprise compliance KPIs.
- `GET /api/admin/users` (with `GET /api/admin/users/{id}`): User management directory.
- `GET /api/admin/user-data`: System-wide personal data records across all users.
- `GET /api/admin/requests` (with `GET /api/admin/requests/{id}`): Erasure request review queue.
- `POST /api/admin/requests/{id}/evaluate`: Triggers multi-gate evaluation via `PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS`.
- `POST /api/admin/requests/{id}/process`: Executes dry-run simulation or live soft-purge via `PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING`.
- `GET /api/admin/retention-rules` (with `PUT /api/admin/retention-rules/{code}`; *Alias: `GET /api/rules`*): Retention policy manager.
- `GET /api/admin/legal-holds` (with `POST /api/admin/legal-holds`, `POST /api/admin/legal-holds/{id}/release`; *Alias: `GET /api/holds`*): Legal hold registry and release workflow.
- `GET /api/admin/audit-logs` *(Alias: `GET /api/audit`)*: Searchable compliance audit journal.

---

## Module 6 Recap
- The backend is written in **Java 11 LTS** using the built-in **`com.sun.net.httpserver.HttpServer`** on port 8080 (zero external web frameworks).
- **`ConnectionFactory`** manages direct Oracle JDBC connections with a **3-second login timeout** and `try-with-resources` leak prevention.
- The **DAO Pattern** separates HTTP routing logic from database SQL persistence.
- **Anti-IDOR protection** derives user identity strictly from verified session tokens, preventing cross-user data tampering.
- The service implements **18 canonical REST endpoints + 7 convenience aliases = 25 handled routes**.

---

## Module 6 Knowledge Check (5 MCQs)

**1. What lightweight Java SE class powers the HTTP web server in AURORA LEDGER?**  
a) `org.springframework.boot.SpringApplication`  
b) `com.sun.net.httpserver.HttpServer`  
c) `org.apache.catalina.startup.Tomcat`  
d) `javax.servlet.http.HttpServlet`  

**2. How does `ConnectionFactory.java` protect the backend from hanging when the Oracle database is unreachable?**  
a) It ignores database errors and sends mock data.  
b) It sets a 3-second login timeout via `DriverManager.setLoginTimeout(3)`.  
c) It restarts the entire computer.  
d) It converts all queries into HTTP POST requests.  

**3. What is an Insecure Direct Object Reference (IDOR) vulnerability?**  
a) An error where the database runs out of disk storage.  
b) A security flaw where an application permits a user to access another user's data by tampering with an ID parameter in the request.  
c) A broken CSS styling rule that causes text overlap.  
d) A network cable disconnection.  

**4. How does the AURORA LEDGER backend prevent IDOR attacks on `/api/user/data`?**  
a) It requires users to enter their password for every single HTTP request.  
b) It derives the target `userId` strictly from the cryptographically verified session token in `SessionManager`, ignoring user-supplied ID parameters.  
c) It disables all user accounts after 5:00 PM.  
d) It hides the URL bar in the web browser.  

**5. How many total handled REST routes (canonical specifications plus convenience aliases) does the Java backend implement?**  
a) 10  
b) 14  
c) 25 (18 canonical + 7 aliases)  
d) 100  

---

### Module 6 Answers & Explanations
1. **b** — The backend uses the standard library `com.sun.net.httpserver.HttpServer` on port 8080, completely eliminating Spring or Tomcat dependencies.
2. **b** — `DriverManager.setLoginTimeout(3)` guarantees that socket connection attempts fail fast within 3 seconds if the database is down.
3. **b** — IDOR occurs when an application exposes a reference to an internal object without verifying the requester’s authorization to access that object.
4. **b** — The session token maps directly to a trusted user ID stored in server memory; clients cannot spoof another user's identity.
5. **c** — The authoritative backend inventory implements 18 canonical endpoints and 7 convenience aliases, totaling 25 handled routes.

---

# Module 7 — Frontend Architecture & User Experience

## 7.1 Vanilla Web Standards: Why No React, Angular, or Webpack?
The frontend of AURORA LEDGER is built strictly using **Vanilla Web Standards**:
- **Semantic HTML5:** Native tags (`<header>`, `<main>`, `<section>`, `<article>`, `<table>`, `<dialog>`) providing clear structural hierarchy and accessibility.
- **Glassmorphic CSS3:** Modern enterprise styling using CSS variables, flexbox, CSS grid, backdrop filters, and subtle border highlights.
- **Modern ES6+ JavaScript:** Native classes, `async/await`, `fetch()` API, arrow functions, and native modules without transpilations.

### Architectural Rationale
In university capstone projects and enterprise reference architectures, using heavyweight frontend frameworks (React, Angular, Vue, Vite, Webpack) introduces thousands of nested `node_modules` dependencies, build-step brittleness, and framework version churn. By using Vanilla Web standards:
1. **Zero Runtime Dependencies:** The frontend runs instantly in any modern web browser without requiring a Node.js runtime bundler or compilation step.
2. **Instant Hot-Reload:** Edits to HTML, CSS, or JS files take effect immediately upon browser refresh (`F5`).
3. **Transparent Debugging:** Inspecting network requests, DOM nodes, and console events in Chrome DevTools maps 1:1 to the actual source files on disk.

```mermaid
flowchart TD
    subgraph Browser ["Web Browser (Port 3000)"]
        Index["Application Hub<br/>(frontend/index.html)"]
        UserUI["User Privacy Portal<br/>(user-portal/index.html)"]
        AdminUI["Compliance Admin Console<br/>(admin-panel/index.html)"]
        SharedJS["API Client Layer<br/>(shared/api.js)"]
    end
    
    Index --> UserUI
    Index --> AdminUI
    UserUI --> SharedJS
    AdminUI --> SharedJS
    
    SharedJS <--> |REST JSON / Port 8080| JavaBackend["Java HttpServer<br/>(AuroraHttpServer)"]
```

## 7.2 The API Client Layer (`frontend/shared/api.js`)
All communication between the web browser and the Java backend is centralized within `frontend/shared/api.js`.
- **Base URL Routing:** Points to `http://127.0.0.1:8080`.
- **Bearer Token Handling:** Automatically reads the stored session token from `localStorage.getItem('aurora_token')` and injects it into HTTP request headers:
  ```javascript
  headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
  }
  ```
- **Centralized Error Handling:** Catches HTTP `401 Unauthorized`, clears expired session tokens, and redirects the user to the login screen. It also parses PL/SQL application errors (such as `ORA-20050` or `ORA-20014`) and displays human-readable error toasts.

## 7.3 The Dual-Portal User Experience
Privacy compliance involves two completely different audiences with opposing workflows. AURORA LEDGER models this through two dedicated interfaces:

### 1. The End-User Privacy Portal (`frontend/user-portal/index.html`)
Designed for consumers exercising their privacy rights under GDPR Article 17:
- **Personal Data Footprint:** Displays a searchable, categorized table of all personal records (`DATA_VALUE`) currently held by the organization, along with creation dates and sensitivity badges.
- **Statutory Retention Info:** Displays category countdown clocks showing how many days remain before specific records become eligible for erasure.
- **Erasure Request Submission Modal:** A simple dialog allowing the user to provide a statutory reason (e.g., "Account closure") and submit a formal request. Features an anti-double-submission lock that prevents duplicate clicks.
- **Line-Item Request Tracker:** Allows the user to track submitted requests and inspect the exact decision (`APPROVED` or `RETAINED`) for every individual data item, accompanied by clear legal justifications.

### 2. The Compliance Admin Console (`frontend/admin-panel/index.html`)
Designed for Data Protection Officers (DPOs) and enterprise compliance administrators:
- **Enterprise KPI Dashboard:** Real-time KPI cards displaying total personal records, active requests, pending items, active legal holds, and overall compliance rate.
- **Request Processing Queue:** A centralized table showing all submitted erasure requests, user identities, submission timestamps, and lifecycle statuses.
- **Multi-Gate Evaluation Drawer:** Allows officers to trigger `POST /api/admin/requests/{id}/evaluate`, invoking `PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS` to classify snapshotted items into `APPROVED` or `RETAINED`.
- **Two-Step Processing Modal:**
  - **Step 1 (Dry-Run Simulation):** Compliance officers can click "Simulate Dry-Run" to run `EXECUTE_PROCESSING` in simulation mode, validating the expected outcome without modifying `USER_DATA`.
  - **Step 2 (Live Soft-Purge Confirmation):** A high-consequence modal requiring explicit officer confirmation before triggering permanent field-level anonymization.
- **Statutory Retention Policy Manager:** View and update retention durations across the 9 personal data categories.
- **Judicial Legal Hold Manager:** Impose new holds at User, Category, or Item scope, or release existing holds with mandatory legal release justifications.
- **Immutable Audit Explorer:** A live, filterable table reading directly from `VW_COMPLIANCE_AUDIT_TRAIL`.

## 7.4 Desktop-First Optimization (1366x768 & 1920x1080)
Both portals are engineered specifically for enterprise desktop environments:
- **Standard Laptop Resolution (1366 × 768):** Layouts use compact data grids, collapsible sidebars, and sticky table headers so compliance officers can view complex tabular data without horizontal overflow.
- **Full HD Desktop Resolution (1920 × 1080):** Uses multi-column dashboard layouts, spacious KPI metric cards, and side-by-side decision comparisons.

---

## Module 7 Recap
- The frontend is built with **Semantic HTML5, Glassmorphic CSS3, and ES6+ JavaScript** (zero framework or bundler runtime dependencies).
- **`frontend/shared/api.js`** centralizes all HTTP `fetch()` requests, token injection, and error toast handling.
- The **User Privacy Portal** lets consumers inspect their data footprint and submit/track erasure requests.
- The **Compliance Admin Console** gives compliance officers KPI dashboards, multi-gate evaluation controls, a two-step dry-run/purge workflow, rule managers, and audit logs.
- The UI is optimized and verified for enterprise desktop resolutions (**1366 × 768** and **1920 × 1080**).

---

## Module 7 Knowledge Check (5 MCQs)

**1. Why does AURORA LEDGER use Vanilla Web standards (HTML5/CSS3/ES6+) instead of React or Angular?**  
a) Because modern web browsers cannot run React.  
b) To eliminate complex bundler build steps, prevent package dependency rot, and provide zero-overhead execution.  
c) Because Vanilla JavaScript is faster than the Oracle database.  
d) Because CSS cannot be used with React.  

**2. Where does `frontend/shared/api.js` store and retrieve the user's session token?**  
a) In a hidden text file on the hard drive.  
b) In the browser's `localStorage` under key `'aurora_token'`.  
c) In the URL search parameters.  
d) In the database trigger.  

**3. What is the purpose of the two-step processing modal in the Admin Console?**  
a) It allows compliance officers to simulate a dry-run and review decisions before committing to permanent, irreversible data soft-purging.  
b) It requires the administrator to log in twice.  
c) It converts the database schema from Oracle to MySQL.  
d) It reboots the backend server.  

**4. What happens when an API call in `api.js` receives an HTTP `401 Unauthorized` response?**  
a) The browser window closes automatically.  
b) It clears expired session data and redirects the user to the login screen.  
c) It alerts the local police.  
d) It converts the user's account into an administrator.  

**5. Which desktop resolutions were specifically verified for the AURORA LEDGER user interface?**  
a) 320 × 480 mobile only  
b) 1366 × 768 (standard laptop) and 1920 × 1080 (Full HD desktop)  
c) 800 × 600 CRT monitor  
d) 4K television resolution only  

---

### Module 7 Answers & Explanations
1. **b** — Vanilla standards provide complete independence from third-party npm package vulnerabilities, transpilation steps, and framework obsolescence.
2. **b** — The token is saved in browser `localStorage` upon login and retrieved for subsequent authenticated requests.
3. **a** — In enterprise compliance, irreversible data destruction must be preceded by a non-destructive simulation (dry-run) to verify correctness.
4. **b** — An HTTP 401 signifies that the session token has expired or is invalid; the client purges local credentials and prompts re-authentication.
5. **b** — The application was designed and verified for enterprise laptop (1366 × 768) and desktop (1920 × 1080) viewports.

---

# Module 8 — Complete End-to-End Application Workflow

## 8.1 The Life of an Erasure Request
To understand how all database tables, PL/SQL packages, Java backend classes, and frontend portals operate together, let us trace an actual erasure request submitted by synthetic demonstration persona **Evan Mixed** (`USER_ID = 5`) from start to finish.

```mermaid
sequenceDiagram
    autonumber
    actor Evan as Evan Mixed (User 5)
    participant UI as User Portal (Port 3000)
    participant Java as Java Backend (Port 8080)
    participant Oracle as Oracle Kernel (AURORA_APP)
    actor Marcus as Marcus Vance (Admin 9)
    participant AdminUI as Admin Console (Port 3000)

    Evan->>UI: 1. Login with credentials
    UI->>Java: POST /api/auth/login
    Java->>Oracle: SELECT * FROM APP_USERS WHERE EMAIL = ?
    Oracle-->>Java: Valid credentials (PBKDF2 verified)
    Java-->>UI: Return 64-char Bearer Token (T_EVAN)

    Evan->>UI: 2. View Data Footprint
    UI->>Java: GET /api/user/data (Bearer T_EVAN)
    Java->>Oracle: SELECT * FROM USER_DATA WHERE USER_ID = 5
    Oracle-->>Java: 6 Records (Browsing, Search, Wishlist, Phone, Address, Purchase)
    Java-->>UI: Return JSON personal data records

    Evan->>UI: 3. Submit Erasure Request ("Account closure")
    UI->>Java: POST /api/user/requests (Bearer T_EVAN)
    Java->>Oracle: CALL PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST(5, 'Account closure', ?)
    Note over Oracle: Validates account status<br/>Inserts DELETION_REQUESTS (ID=1)<br/>Snapshots 6 items to DELETION_REQUEST_ITEMS<br/>Logs REQUEST_RECEIVED in AUDIT_LOGS
    Oracle-->>Java: Return REQUEST_ID = 1
    Java-->>UI: HTTP 201 Created (Request #1 PENDING)

    Marcus->>AdminUI: 4. Open Admin Queue & Click "Evaluate Request #1"
    AdminUI->>Java: POST /api/admin/requests/1/evaluate (Bearer T_MARCUS)
    Java->>Oracle: CALL PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS(1, 9)
    Note over Oracle: Loops through 6 items:<br/>Item 1-3: Retention Expired -> APPROVED<br/>Item 4-5: Retention Active -> RETAINED<br/>Item 6: Hold Active & Retention Active -> RETAINED<br/>Logs ITEMS_EVALUATED in AUDIT_LOGS
    Oracle-->>Java: Evaluation complete
    Java-->>AdminUI: HTTP 200 OK (3 Approved, 3 Retained)

    Marcus->>AdminUI: 5. Click "Simulate Dry-Run"
    AdminUI->>Java: POST /api/admin/requests/1/process {"dryRun": true}
    Java->>Oracle: CALL PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING(1, 9, 'TRUE')
    Note over Oracle: Simulates purge<br/>USER_DATA remains 100% untouched<br/>DELETION_REQUESTS status -> PROCESSING<br/>Logs DRY_RUN_PROCESSED in AUDIT_LOGS
    Oracle-->>Java: Dry-run simulation complete
    Java-->>AdminUI: HTTP 200 OK (Simulation Verified)
```

## 8.2 Detailed Step-by-Step Execution Trace

### Step 1: User Authentication (`POST /api/auth/login`)
- **Actor:** Evan Mixed.
- **Frontend Action:** Enters `evan.mixed@test.local` and password on `frontend/user-portal/index.html`.
- **Backend Execution:** `AuthHandler.java` receives credentials, delegates verification to `UserDao.java`, which queries `APP_USERS`. Passwords are validated using PBKDF2/SHA-256 via `PasswordVerifier.java`.
- **Session Issuance:** `SessionManager.java` generates a 64-character hex Bearer token (`T_EVAN`), caches the user context in memory, and returns it to the browser. The frontend stores it in `localStorage`.

### Step 2: Personal Data Inspection (`GET /api/user/data`)
- **Frontend Action:** The User Portal loads Evan's personal data footprint.
- **Backend Execution:** `UserPortalHandler.java` reads `T_EVAN`, validates it with `SessionManager`, and extracts `USER_ID = 5`. It calls `UserPortalDao.getUserData(5)`.
- **Database Query:** Executes `SELECT * FROM USER_DATA WHERE USER_ID = 5 ORDER BY CREATED_AT DESC`.
- **Result:** Oracle returns Evan's 6 personal records:
  1. `DATA_ID = 11`: `BROWSING_HISTORY` (25 days old)
  2. `DATA_ID = 12`: `SEARCH_HISTORY` (25 days old)
  3. `DATA_ID = 13`: `WISHLIST` (20 days old)
  4. `DATA_ID = 14`: `PHONE` (20 days old)
  5. `DATA_ID = 15`: `ADDRESS` (20 days old)
  6. `DATA_ID = 16`: `PURCHASE_HISTORY` (Invoice #INV-2026-9110, 20 days old)

### Step 3: Deletion Request Submission (`POST /api/user/requests`)
- **Frontend Action:** Evan fills out the request modal ("Account closure") and clicks "Submit Request".
- **Backend Execution:** `UserPortalHandler.java` derives `USER_ID = 5` from session token `T_EVAN`. It calls `UserPortalDao.submitDeletionRequest(5, "Account closure")`.
- **PL/SQL Invocation:**
  ```sql
  CALL PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST(
      P_USER_ID    => 5,
      P_REASON     => 'Account closure',
      P_REQUEST_ID => ?
  );
  ```
- **Database Kernel Processing:**
  1. Validates that Evan's account status is `'ACTIVE'`.
  2. Verifies no other active request is currently open for User 5.
  3. Inserts a new row into `DELETION_REQUESTS` (`REQUEST_ID = 1`, `REQUEST_STATUS = 'PENDING'`).
  4. **Snapshots active data:** Executes:
     ```sql
     INSERT INTO DELETION_REQUEST_ITEMS (REQUEST_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS)
     SELECT 1, DATA_ID, CATEGORY_CODE, 'PENDING'
     FROM USER_DATA WHERE USER_ID = 5 AND IS_PURGED = 0;
     ```
  5. Calls `PKG_AUDIT.LOG_EVENT` to record action `'REQUEST_RECEIVED'` in `AUDIT_LOGS`.
  6. Returns `REQUEST_ID = 1`.

### Step 4: Compliance Officer Multi-Gate Evaluation (`POST /api/admin/requests/1/evaluate`)
- **Actor:** Marcus Vance (`USER_ID = 9`, Compliance Administrator).
- **Frontend Action:** Marcus opens the Admin Console (`admin-panel/index.html`), reviews the request queue, opens Request #1, and clicks "Evaluate Request".
- **Backend Execution:** `AdminPortalHandler.java` verifies Marcus's admin role and invokes `AdminPortalDao.evaluateRequest(1, 9)`.
- **PL/SQL Invocation:** `CALL PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS(1, 9)`.
- **Item-by-Item Decision Logic:**
  - **Item 1 (`BROWSING_HISTORY`, ID 11):** `IS_ITEM_ON_HOLD(11) = 0`. Retention rule = 10 days; anchor age = 25 days $\rightarrow$ `IS_RETENTION_EXPIRED(11) = 1`. **Decision: `APPROVED`**.
  - **Item 2 (`SEARCH_HISTORY`, ID 12):** `IS_ITEM_ON_HOLD(12) = 0`. Retention rule = 10 days; anchor age = 25 days $\rightarrow$ `IS_RETENTION_EXPIRED(12) = 1`. **Decision: `APPROVED`**.
  - **Item 3 (`WISHLIST`, ID 13):** `IS_ITEM_ON_HOLD(13) = 0`. Retention rule = 3 days; anchor age = 20 days $\rightarrow$ `IS_RETENTION_EXPIRED(13) = 1`. **Decision: `APPROVED`**.
  - **Item 4 (`PHONE`, ID 14):** `IS_ITEM_ON_HOLD(14) = 0`. Retention rule = 365 days; anchor age = 20 days $\rightarrow$ `IS_RETENTION_EXPIRED(14) = 0`. **Decision: `RETAINED`** (*Statutory duration active*).
  - **Item 5 (`ADDRESS`, ID 15):** `IS_ITEM_ON_HOLD(15) = 0`. Retention rule = 365 days; anchor age = 20 days $\rightarrow$ `IS_RETENTION_EXPIRED(15) = 0`. **Decision: `RETAINED`** (*Statutory duration active*).
  - **Item 6 (`PURCHASE_HISTORY`, ID 16):** `IS_ITEM_ON_HOLD(16) = 1` (Tax Audit Hold #1 on purchase history) AND retention rule = 730 days. **Decision: `RETAINED`** (*Active legal hold & statutory tax rule*).
- **Audit Logging:** Calls `PKG_AUDIT.LOG_EVENT` recording `'ITEMS_EVALUATED'` and `'HOLD_DETECTED'` in `AUDIT_LOGS`.

### Step 5: Dry-Run Simulation (`POST /api/admin/requests/1/process` with `{"dryRun": true}`)
- **Frontend Action:** Marcus clicks "Simulate Dry-Run".
- **Backend Execution:** `AdminPortalHandler.java` calls `AdminPortalDao.processRequest(1, 9, true)`.
- **PL/SQL Invocation:** `CALL PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING(1, 9, 'TRUE')`.
- **Database Processing:**
  - Verifies that all items have been evaluated.
  - Generates simulation metrics: 3 items eligible for purge, 3 items protected by retention/holds.
  - **`USER_DATA` remains 100% untouched.** No rows are updated.
  - Updates master request status to `'PROCESSING'`.
  - Calls `PKG_AUDIT.LOG_EVENT` recording `'DRY_RUN_PROCESSED'` in `AUDIT_LOGS`.
- **UI Result:** The Admin Console displays a simulated impact preview: 3 records will be redacted; 3 records will remain safely preserved.

### Step 6: Conceptual Live Soft-Purge (`POST /api/admin/requests/1/process` with `{"dryRun": false}`)
*(Note: As verified in our testing baseline, this step was simulated during Task 6 smoke testing to preserve demo records).*
- **If executed with `dryRun: false`:**
  1. The engine executes the soft-purge query on the 3 approved items:
     ```sql
     UPDATE USER_DATA
     SET DATA_VALUE = '[PURGED_RTBF_VERIFIED]',
         IS_PURGED  = 1,
         PURGED_AT  = CURRENT_TIMESTAMP
     WHERE DATA_ID IN (11, 12, 13) AND IS_PURGED = 0;
     ```
  2. Updates `DELETION_REQUEST_ITEMS` status from `APPROVED` $\rightarrow$ `PURGED`.
  3. Updates `DELETION_REQUESTS` status from `PROCESSING` $\rightarrow$ `COMPLETED`.
  4. Records action `'EXECUTION_COMPLETED'` in `AUDIT_LOGS`.
  5. Views (`VW_COMPLIANCE_AUDIT_TRAIL`, `VW_DELETION_REQUEST_SUMMARY`) immediately reflect the finalized compliance state.

---

## Module 8 Recap
- An erasure request moves through **six distinct phases**: Authentication $\rightarrow$ Data Inspection $\rightarrow$ Submission & Snapshotting $\rightarrow$ Multi-Gate Evaluation $\rightarrow$ Dry-Run Simulation $\rightarrow$ Live Processing & Audit.
- In the Evan Mixed scenario (Request #1), exactly **3 items are approved** (Browsing, Search, Wishlist) and **3 items are retained** (Phone, Address, Purchase Invoice).
- **Snapshotting** ensures an unalterable point-in-time boundary for the request.
- The entire workflow is captured in **`AUDIT_LOGS`**, protected by trigger **`TRG_AUDIT_LOGS_IMMUTABLE`**.

---

## Module 8 Knowledge Check (5 MCQs)

**1. When a user submits an erasure request, what does `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST` do with the user's active data records?**  
a) It deletes them from `USER_DATA` immediately.  
b) It snapshots references to all active records into `DELETION_REQUEST_ITEMS` with status `'PENDING'`.  
c) It emails them to the compliance officer.  
d) It changes the user's role to `'ADMIN'`.  

**2. In Evan Mixed's Request #1, why was Item #13 (Wishlist) marked `APPROVED`?**  
a) Because wishlist items have an expired 3-day retention duration and no active legal holds.  
b) Because Evan requested that it be kept.  
c) Because wishlist items cannot be stored in Oracle.  
d) Because the administrator manually deleted it.  

**3. Why was Item #16 (Purchase Invoice #INV-2026-9110) marked `RETAINED` in Request #1?**  
a) The customer forgot their password.  
b) The item is protected by an active Tax Audit Legal Hold and the 730-day statutory tax retention rule.  
c) The database ran out of memory during evaluation.  
d) Commercial invoices are not considered personal data under any law.  

**4. What does executing a dry-run simulation on Request #1 record in `AUDIT_LOGS`?**  
a) It deletes all previous audit logs.  
b) An action entry with `ACTION_TYPE = 'DRY_RUN_PROCESSED'`.  
c) An error code `ORA-01017`.  
d) Nothing, because dry runs are never logged.  

**5. How does the live soft-purge maintain relational integrity with foreign keys?**  
a) By dropping all foreign key constraints before updating.  
b) By updating the data payload in-place to `[PURGED_RTBF_VERIFIED]` and flagging `IS_PURGED = 1`, keeping the row and its Primary Key intact.  
c) By creating a duplicate copy of the table.  
d) By converting the database to NoSQL.  

---

### Module 8 Answers & Explanations
1. **b** — The procedure copies current active record references into `DELETION_REQUEST_ITEMS`, establishing an immutable point-in-time audit snapshot.
2. **a** — Evan created the wishlist item 20 days prior; since its retention rule is only 3 days, it has legally expired and is approved for purge.
3. **b** — Purchase history invoices are subject to mandatory multi-year commercial tax preservation rules and an active litigation/audit hold.
4. **b** — Every compliance action—including simulation dry-runs—is recorded into `AUDIT_LOGS` to provide complete operational accountability.
5. **b** — In-place redaction ensures that child foreign key references in request items and audit logs never point to missing or deleted primary keys.

---

# Module 9 — Testing, Verification & Quality Assurance

## 9.1 The Multi-Tier Testing Philosophy
High academic evaluation marks and enterprise production readiness depend upon **empirical rigor**—proving that the software actually works under strict, automated, and repeatable verification conditions.

In AURORA LEDGER, testing is organized into **three distinct tiers**, which must **never be summed together** into a single meaningless metric:

```mermaid
flowchart TD
    subgraph Tier1 ["Tier 1: Backend Automated Test Suites"]
        LiveApi["LiveBusinessApiTest.java (54 Assertions)"]
        UserTest["UserPortalIntegrationTest.java (48 Assertions)"]
        AuthTest["AuthFoundationTest.java (66 Assertions)"]
        BackTest["BackendFoundationTest.java (27 Assertions)"]
        JdbcProbe["LiveJdbcTest.java (1 Socket Probe)"]
    end
    
    subgraph Tier2 ["Tier 2: Frontend Integration Suite"]
        FrontTest["test_all_scenarios.js (68 Assertions across 17 Scenarios)"]
    end
    
    subgraph Tier3 ["Tier 3: Demonstration Smoke Test"]
        Smoke["Task 6 Controlled Smoke Test (39 Checks)"]
    end
    
    subgraph DB ["Database State Verification"]
        Preserve["Table Row-Count Invariance & Target Column Verification<br/>(18 User Records Intact, 0 Purged, CP_PROJECT Untouched)"]
    end
    
    Tier1 --> DB
    Tier2 --> DB
    Tier3 --> DB
```

## 9.2 Tier 1: Backend Automated Tests (195 Assertions Passed)
Documented in `docs/backend/task-3b-api-completion-report.md`, the backend was verified across four dedicated Java test suites plus one socket probe:
1. **`LiveBusinessApiTest.java` (54 Assertions):** Executes live, end-to-end HTTP requests against the running Java server connected to Oracle 26ai Free. Verifies all business routes (`/api/admin/kpis`, `/api/user/data`, `/api/admin/requests`, evaluation invocations, and dry-run execution).
2. **`UserPortalIntegrationTest.java` (48 Assertions):** Verifies the User Privacy Portal endpoints, Anti-IDOR security checks, input sanitization, and exception mapping.
3. **`AuthFoundationTest.java` (66 Assertions):** Verifies password hashing (PBKDF2), credential verification, session token generation/expiration, rate limiting, and CORS headers.
4. **`BackendFoundationTest.java` (27 Assertions):** Verifies environment loading (`.env`), JSON serialization/deserialization (`SimpleJsonParser`, `JsonUtil`), database configuration parsing, and JDBC driver loading.
5. **`LiveJdbcTest.java` (1 Probe):** Dedicated raw socket probe confirming Oracle connectivity via `SELECT 1 FROM DUAL`.
- **Total Backend Assertions:** **195 / 195 Passed (100%)**.

## 9.3 Tier 2: Frontend Integration Tests (68 Assertions across 17 Scenarios)
Documented in `docs/frontend/task-4-frontend-integration-report.md`, the automated Node.js test runner (`frontend/tests/test_all_scenarios.js`) exercised **17 real-world integration scenarios** containing **68 assertions** against both the live frontend static server (port 3000) and Java REST API (port 8080):
- **Scenarios Tested:** Authentication lifecycle, invalid password handling, personal data footprint inspection, deletion request submission, anti-double-submission locking, multi-gate item evaluation, dry-run simulation, retention rule updates, legal hold creation and release, immutable audit log reading, and network failure boundaries.
- **Total Frontend Assertions:** **68 / 68 Passed (100%)**.

## 9.4 Tier 3: Demonstration Smoke Testing (39 Checks Passed)
Documented in `docs/final/task-6-demo-readiness-report.md`, the Task 6 smoke test performed a controlled readiness check verifying the running application:
- **Startup Checks (8 Checks):** Oracle listener active, Java backend listening on port 8080, health endpoint reporting `CONNECTED`, frontend server active on port 3000, and index hub loading cleanly.
- **User Portal Checks (14 Checks):** Consumer login, profile rendering, 6 personal records loading, retention countdown calculation, and request tracking.
- **Admin Console Checks (17 Checks):** Compliance officer login, KPI metrics loading, request queue rendering, item evaluation breakdown, two-step purge dialog presence, rule editor loading, legal hold registry display, and live audit log streaming.
- **Total Smoke Test Checks:** **39 / 39 Passed (100%)**.

## 9.5 Critical Distinction: Assertions vs. Scenarios vs. Checks
During technical evaluations, students frequently conflate these terms:
- **Assertion:** A single low-level programmatic check that compares an actual value against an expected value (e.g., `assertEquals(200, response.statusCode)` or `assertTrue(kpis.has("totalUsers"))`).
- **Scenario:** A multi-step business test case that models a real-world user flow (e.g., Scenario 5: *"User logs in, views data footprint, and submits an erasure request"*). A single scenario typically executes 3 to 6 distinct assertions.
- **Check:** An empirical operational verification step performed on a running system (e.g., verifying that the server port 8080 accepts HTTP connections).

## 9.6 Table Row-Count Invariance & Target Column Preservation
A critical quality assurance milestone was verifying that running demonstrations did not corrupt or alter baseline records:
- **Methodology:** Pre- and post-test audits (`backend/tests/DatabasePreservationAudit.java`) executed `SELECT COUNT(*)` across all eight core tables in `AURORA_APP` and all seven tables in legacy `CP_PROJECT`.
- **Target Column Audit:** Executed queries on `USER_DATA` verifying:
  - `COUNT(CASE WHEN DATA_VALUE = '[PURGED_RTBF_VERIFIED]' THEN 1 END) = 0`
  - `COUNT(CASE WHEN IS_PURGED = 1 THEN 1 END) = 0`
- **Verified Counts:** `APP_USERS`: 10, `DATA_CATEGORIES`: 9, `USER_DATA`: 18, `RETENTION_RULES`: 9, `LEGAL_HOLDS`: 6, `DELETION_REQUESTS`: 2, `DELETION_REQUEST_ITEMS`: 9, `AUDIT_LOGS`: 40.
- **Legacy Schema Isolation:** `CP_PROJECT` remained 100% untouched (7 tables, 102 rows, 49 objects).

> [!NOTE]
> **Clarification of Delta:** The seed data initially contained 2 holds, 1 request, and 14 audit logs. The current baseline counts (6 holds, 2 requests, 40 audit logs) represent documented, legitimate test activity executed during automated integration verification in Tasks 3B, 4, and 5.

## 9.7 What the Tests Prove vs. What They Do Not Prove
- **What They Prove:** The test suites prove that the Java backend compiles without warnings, JDBC connections are handled cleanly without leaks, PL/SQL packages execute correctly, Anti-IDOR authorization works, and the dual-portal frontend communicates seamlessly with the REST API.
- **What They Do Not Prove:** The tests **do not prove** that AURORA LEDGER is an officially certified legal tool under European Union GDPR accreditation. It is an academic engineering reference model. Furthermore, tests prove that live soft-purge **was not executed** on demonstration Request #1, leaving baseline records intact for future viva demonstrations.

---

## Module 9 Recap
- Testing is divided into **three independent tiers**: Backend Tests (195 assertions), Frontend Integration (68 assertions across 17 scenarios), and Smoke Testing (39 checks).
- An **assertion** is a unit check; a **scenario** is an end-to-end user flow; a **check** is a live operational probe.
- Pre- and post-test audits confirmed **Table Row-Count Invariance** and **Target Column Data Preservation** (`IS_PURGED = 0` on all 18 records).
- The legacy `CP_PROJECT` schema remained **100% untouched** (102 rows).

---

## Module 9 Knowledge Check (5 MCQs)

**1. Why should the backend test count (195), frontend test count (68), and smoke test count (39) never be summed into a single number?**  
a) Because the computer's calculator cannot handle numbers larger than 200.  
b) Because they measure completely different levels of the application stack (unit assertions vs. scenario flows vs. operational probes).  
c) Because frontend tests are written in Python.  
d) Because Oracle does not permit adding numbers from different files.  

**2. How many total assertions were executed and passed across the four backend Java test suites?**  
a) 50  
b) 100  
c) 195 (195 passed, 0 failed)  
d) 500  

**3. What is the difference between an assertion and a scenario?**  
a) An assertion is a single programmatic boolean comparison; a scenario is a high-level business workflow composed of multiple steps and assertions.  
b) Assertions are written in HTML; scenarios are written in SQL.  
c) Scenarios only test database triggers.  
d) There is no difference; they are exact synonyms.  

**4. What did the database preservation audit verify regarding `USER_DATA`?**  
a) That all records had been wiped completely.  
b) That all 18 demonstration records remained intact with zero unverified soft-purges (`IS_PURGED = 0`).  
c) That the table was converted into an Excel spreadsheet.  
d) That all user passwords were removed.  

**5. What is the status of the external historical schema `CP_PROJECT`?**  
a) It was dropped and replaced by AURORA_APP.  
b) It was merged into `DELETION_REQUESTS`.  
c) It remained 100% untouched across all 7 tables, 102 rows, and 49 objects.  
d) It was encrypted with a secret key.  

---

### Module 9 Answers & Explanations
1. **b** — Summing low-level unit assertions with high-level scenario counts and manual operational checks is methodologically invalid because they evaluate different layers of abstraction.
2. **c** — As documented in `task-3b-api-completion-report.md`, exactly 195 backend assertions passed across four test suites and one probe.
3. **a** — An assertion tests an individual value (e.g. status code 200), whereas a scenario represents an entire user journey (e.g. login, request, evaluation).
4. **b** — The audit verified that demonstration records were preserved with `IS_PURGED = 0`, ensuring demo repeatability.
5. **c** — Strict schema boundary rules ensured that the legacy `CP_PROJECT` schema was never modified or accessed by AURORA LEDGER.

---

# Module 10 — Project Setup, Execution & Troubleshooting

## 10.1 Environment Prerequisites
To run AURORA LEDGER locally, the following software components must be installed:
- **Operating System:** Windows 10/11 64-bit.
- **Database Engine:** Oracle AI Database 26ai Free (or Oracle Database 21c/23c Free). Pluggable database **`FREEPDB1`** must be configured and running on port `1521`.
- **Java Runtime & SDK:** **Java 11 SE LTS** (OpenJDK or Oracle JDK 11). `JAVA_HOME` must be configured and `java -version` must output `version "11.x.x"`.
- **Node.js:** Node.js v18+ (used strictly to run the lightweight static file server `frontend/server.js` and automated integration test harnesses).
- **Oracle JDBC Driver:** `ojdbc11.jar` located in `backend/lib/`.

## 10.2 Step-by-Step Startup Procedure

### Step 1: Verify Oracle Database Connectivity
Ensure the Oracle database service and TNS listener are running:
```powershell
# Check listener status in Windows PowerShell
lsnrctl status
```
Verify that service `FREEPDB1` is registered and ready.

### Step 2: Synchronize Database Credentials
Ensure the password in `backend/.env` matches the Oracle database account for `AURORA_APP`. The automated script `backend/start_backend.ps1` handles local password synchronization safely:
```powershell
cd C:\Users\LENOVO\Documents\CPs\Complete-Project
powershell -ExecutionPolicy Bypass -File backend\start_backend.ps1
```

### Step 3: Verify the Java Backend Health Endpoint
Once the backend boots on port `8080`, verify its health in a browser or PowerShell:
```powershell
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/health" -Method Get
```
**Expected JSON Response:**
```json
{
  "status": "UP",
  "database": "CONNECTED",
  "timestamp": "2026-11-10T..."
}
```
If `"database": "CONNECTED"` is returned, the backend has executed `SELECT 1 FROM DUAL` over JDBC successfully.

### Step 4: Start the Frontend Static Web Server
In a separate terminal window, launch the static frontend server:
```powershell
cd C:\Users\LENOVO\Documents\CPs\Complete-Project
node frontend\server.js
```
The console will display:
```text
AURORA LEDGER Frontend Server running at http://127.0.0.1:3000/
```

### Step 5: Access the Web Portals
Open Google Chrome, Microsoft Edge, or Mozilla Firefox and navigate to:
- **Application Hub:** `http://127.0.0.1:3000/index.html`
- **User Privacy Portal:** `http://127.0.0.1:3000/user-portal/index.html`
  - *Demo Login:* `evan.mixed@test.local` / `User@123`
- **Compliance Admin Console:** `http://127.0.0.1:3000/admin-panel/index.html`
  - *Admin Login:* `marcus.vance@aurora.local` / `Admin@123`

```mermaid
flowchart LR
    subgraph Startup ["Startup & Execution Sequence"]
        DB["1. Oracle 26ai Free<br/>(Listener Port 1521, FREEPDB1)"] --> Backend["2. Start Java Backend<br/>(backend/start_backend.ps1, Port 8080)"]
        Backend --> Health["3. Verify Health<br/>(GET /api/health -> UP/CONNECTED)"]
        Health --> Frontend["4. Start Frontend Server<br/>(node frontend/server.js, Port 3000)"]
        Frontend --> Browser["5. Open Web Browser<br/>(http://127.0.0.1:3000/index.html)"]
    end
```

## 10.3 Beginner-Friendly Troubleshooting Guide

### Error 1: `ORA-01017: invalid username/password; logon denied`
- **What it means:** The Java backend tried to connect to Oracle, but the password provided in `backend/.env` does not match the password stored in the Oracle database dictionary for user `AURORA_APP`.
- **How to fix it:** Run `backend/start_backend.ps1` as an administrator, which uses local `SYSDBA` authentication to synchronize the Oracle `AURORA_APP` password with `backend/.env` without altering application records.

### Error 2: `ORA-12514: TNS:listener does not currently know of service requested`
- **What it means:** The Oracle TNS listener is active, but the pluggable database `FREEPDB1` has not finished registering with the listener or is currently in `MOUNTED` rather than `OPEN` state.
- **How to fix it:** Connect via SQL*Plus as SYSDBA and open the pluggable database:
  ```sql
  sqlplus sys/oracle as sysdba
  ALTER PLUGGABLE DATABASE FREEPDB1 OPEN READ WRITE;
  EXIT;
  ```

### Error 3: `Address already in use: bind` (Port 8080 or Port 3000)
- **What it means:** Another application (or an orphaned instance of the backend/frontend) is already running and occupying port 8080 or port 3000.
- **How to fix it:** In PowerShell, find the offending process ID (PID) and terminate it:
  ```powershell
  # Find process occupying port 8080
  Get-NetTCPConnection -LocalPort 8080 | Select-Object OwningProcess
  # Terminate the process by PID
  Stop-Process -Id <PID> -Force
  ```

### Error 4: Browser Shows "Network Error" or Failed API Requests
- **What it means:** The frontend web page loaded on port 3000, but cannot reach the backend on port 8080.
- **How to fix it:**
  1. Verify the backend is running by opening `http://127.0.0.1:8080/api/health` in your browser.
  2. If the health endpoint does not load, restart the backend.
  3. Ensure CORS headers are permitted (the backend `AuroraHttpServer` automatically sets `Access-Control-Allow-Origin: *`).

---

## Module 10 Recap
- AURORA LEDGER requires **Oracle AI Database 26ai Free (`FREEPDB1`)**, **Java 11 SE**, and **Node.js v18+**.
- The backend runs on port **8080**; the static frontend server runs on port **3000**.
- Always verify the backend first using **`GET http://127.0.0.1:8080/api/health`** (`"database": "CONNECTED"`).
- Common connection errors (`ORA-01017`, `ORA-12514`) are resolved by checking database service registration and password synchronization.

---

## Module 10 Knowledge Check (5 MCQs)

**1. What port does the Java backend listen on by default?**  
a) 80  
b) 1521  
c) 3000  
d) 8080  

**2. What does an HTTP 200 response from `GET /api/health` with `"database": "CONNECTED"` confirm?**  
a) That the computer is connected to the public internet.  
b) That the Java backend successfully established a JDBC socket connection to Oracle and executed `SELECT 1 FROM DUAL`.  
c) That all user accounts have been deleted.  
d) That the web browser has been updated.  

**3. If the backend fails to start with `ORA-01017: invalid username/password`, what is the cause?**  
a) The computer keyboard is disconnected.  
b) The credentials in `backend/.env` do not match the Oracle `AURORA_APP` account password in `FREEPDB1`.  
c) Port 8080 is blocked by a firewall.  
d) Java 11 is not installed.  

**4. What command starts the static frontend web server?**  
a) `java -jar server.jar`  
b) `node frontend/server.js`  
c) `npm install --force`  
d) `sqlplus / as sysdba`  

**5. How do you resolve a port conflict error (`Address already in use: bind`) in PowerShell?**  
a) Delete the `node_modules` folder.  
b) Find the process occupying the port with `Get-NetTCPConnection` and terminate it with `Stop-Process`.  
c) Reinstall Windows.  
d) Change the database schema name.  

---

### Module 10 Answers & Explanations
1. **d** — As configured in `backend/.env` and `AuroraHttpServer.java`, the HTTP server listens on port 8080.
2. **b** — The health handler runs a live JDBC query (`SELECT 1 FROM DUAL`) against Oracle; returning `"database": "CONNECTED"` proves the end-to-end database link is operational.
3. **b** — Oracle error code `ORA-01017` indicates mismatched database logon credentials.
4. **b** — Running `node frontend/server.js` launches the static HTTP server on port 3000.
5. **b** — Identifying the occupying process ID via PowerShell and stopping it frees the bound port for the application.

---

# Module 11 — Architecture & Design Decisions

## 11.1 Key Architectural Trade-Offs
Every software system represents a collection of engineering trade-offs. During academic viva evaluations, external examiners frequently probe *why* specific technologies were chosen over alternatives.

| Architectural Decision | Chosen Approach | Alternative Considered | Engineering Trade-Off Rationale |
| :--- | :--- | :--- | :--- |
| **Business Logic Location** | **Authoritative Database Kernel (PL/SQL)** | Application-Layer Microservices (Java/Node.js) | Placing compliance logic in stored packages guarantees that rules cannot be bypassed by external application bugs, provides atomic transactions, and executes complex evaluations in a single database round-trip without multi-hop network latency. |
| **Backend Framework** | **Zero-Framework Java 11 (`HttpServer`)** | Spring Boot / Apache Tomcat | Eliminates multi-megabyte dependency bloat, reduces boot time to under 200ms, and eliminates third-party framework CVE vulnerabilities. The trade-off is writing manual routing and JSON serialization logic. |
| **Frontend Architecture** | **Vanilla Web Standards (HTML5/CSS3/ES6+)** | React / Angular / Vue | Eliminates build steps, Webpack configurations, and runtime dependencies. The code runs natively in any browser with instant reload. The trade-off is manual DOM updates rather than virtual-DOM data binding. |
| **Persistence Layer** | **Direct JDBC + DAO Pattern** | Object-Relational Mapping (Hibernate / JPA) | Full control over SQL execution plans, explicit parameterized `PreparedStatement` bind variables, and zero ORM overhead/n+1 query traps. The trade-off is writing boilerplate `ResultSet` extraction code. |
| **Deletion Mechanism** | **Field-Level Soft-Purging (`[PURGED_RTBF_VERIFIED]`)** | Hard Deletion (`DELETE FROM ...`) | Preserves historical relational graph integrity, foreign key links, and financial accounting ledgers while destroying PII payloads. The trade-off is requiring `IS_PURGED = 0` filters on active user queries. |

## 11.2 What is Implemented vs. What is Proposed Future Scope
To maintain technical integrity during university presentations, students must clearly demarcate what is **currently implemented and verified** versus what is **proposed future research**:

### Currently Implemented & Verified Functionality
1. Eight normalized relational tables in Oracle schema `AURORA_APP` with primary, foreign, unique, and check constraints.
2. Three authoritative PL/SQL packages: `PKG_COMPLIANCE_ENGINE`, `PKG_RULE_MANAGER`, and `PKG_AUDIT`.
3. Database immutability trigger `TRG_AUDIT_LOGS_IMMUTABLE` enforcing `ORA-20050`.
4. Six specialized reporting views aggregating compliance KPIs and human-readable audit journals.
5. Lightweight Java 11 SE backend running on port 8080 with direct Oracle JDBC connectivity and 3-second fail-fast timeout.
6. 18 canonical REST endpoints plus 7 convenience aliases (25 total handled routes).
7. Anti-IDOR session-derived user authorization and PBKDF2 password verification.
8. Dual-portal desktop-first frontend (User Privacy Portal & Compliance Admin Console).
9. Automated multi-tier verification: 195 backend assertions, 68 frontend integration assertions, and 39 smoke test checks.

### Proposed Future Scope & Research Extensions
1. **Connection Pooling (HikariCP / Oracle Universal Connection Pool):** Currently, the backend creates direct `DriverManager` connections per operation with strict `try-with-resources`. Implementing enterprise connection pooling is a natural next step for high-concurrency production scale.
2. **Cryptographic Compliance Receipts & Zero-Knowledge Proofs:** Future extensions could generate cryptographic Merkle-tree receipts verifying that a purge occurred without revealing user data.
3. **Multi-Tenant Database Sharding:** Partitioning `USER_DATA` across distributed database shards based on geographic regulatory jurisdictions.
4. **Cloud Object Storage Scanning:** Extending the engine to scan and delete unstructured objects (PDFs, images) stored in Amazon S3 or Google Cloud Storage.

---

## Module 11 Recap
- AURORA LEDGER chooses **database-centric enforcement** in PL/SQL to guarantee unbypassable legal governance and eliminate network latency.
- The **Zero-Framework philosophy** in Java and Vanilla Web standards eliminates third-party dependencies, reduces memory footprints, and accelerates boot times.
- **Field-level soft-purging** resolves the conflict between privacy erasure and relational database referential integrity.
- Clear separation exists between **implemented realities** (8 tables, 3 packages, 25 routes, 195+68+39 test metrics) and **future extensions** (connection pooling, zero-knowledge proofs, cloud object store scanning).

---

## Module 11 Knowledge Check (5 MCQs)

**1. What is the primary architectural benefit of placing compliance logic inside PL/SQL packages rather than microservices?**  
a) It eliminates the need for an operating system.  
b) It enforces authoritative, kernel-level rules that cannot be bypassed by external application bugs, while executing in a single database round-trip.  
c) It allows the database to run without electricity.  
d) It converts all tables into flat text files.  

**2. What trade-off was accepted by choosing Vanilla Web standards over React or Angular?**  
a) The application cannot display colors.  
b) Developers must write manual DOM manipulation code rather than relying on automatic declarative data binding.  
c) The browser must be restarted every hour.  
d) Users cannot click buttons.  

**3. How does AURORA LEDGER’s connection management currently operate in Java?**  
a) It maintains an infinite pool of 5,000 idle connections.  
b) It establishes direct JDBC connections via `DriverManager` with a 3-second login timeout and strict `try-with-resources` closure.  
c) It connects to Oracle using FTP.  
d) It does not use JDBC.  

**4. Which of the following features is explicitly classified as FUTURE SCOPE rather than currently implemented?**  
a) The 8 core relational tables in `AURORA_APP`.  
b) The immutable audit trigger `TRG_AUDIT_LOGS_IMMUTABLE`.  
c) Cryptographic compliance receipts with Zero-Knowledge Proofs and HikariCP connection pooling.  
d) The dual-portal web interface.  

**5. Why is Hibernate / JPA avoided in favor of direct JDBC and the DAO pattern?**  
a) Because Hibernate is illegal under GDPR.  
b) To eliminate ORM complexity, prevent hidden n+1 query performance traps, and maintain full control over explicit parameterized SQL.  
c) Because Java 11 does not support Hibernate.  
d) Because Oracle does not support SQL.  

---

### Module 11 Answers & Explanations
1. **b** — Database stored packages guarantee that all applications and developer sessions adhere to identical compliance constraints without network latency overhead.
2. **b** — Vanilla JavaScript requires explicit DOM element updates (`document.getElementById()`), but completely eliminates build steps and framework dependencies.
3. **b** — The backend uses direct `DriverManager` connections with 3s timeouts, making connection pooling a designated future enhancement.
4. **c** — Cryptographic zero-knowledge proofs and HikariCP pooling are proposed future research extensions, as documented in Slide 14 of the presentation.
5. **b** — Direct JDBC via DAOs provides absolute transparency over database queries and execution plans without ORM overhead.

---

# Module 12 — Final Understanding & Capstone Viva Mastery

## 12.1 The Big Picture Summary
**AURORA LEDGER** is an academic capstone reference architecture that bridges the gap between legal privacy mandates (GDPR Article 17) and relational database engineering.

By anchoring compliance logic in **Oracle AI Database 26ai Free**, the system proves that enterprises do not have to choose between obeying privacy laws and maintaining historical database ledgers. Through **granular line-item snapshotting**, **statutory retention clocks**, **judicial legal hold overrides**, **dry-run simulations**, and **append-only immutable triggers (`ORA-20050`)**, the platform achieves automated, legally defensible, and architecturally resilient compliance.

```mermaid
flowchart TD
    User["Consumer<br/>(Evan Mixed)"] --> |Submit Erasure| UserUI["User Privacy Portal<br/>(Port 3000)"]
    Admin["Compliance Officer<br/>(Marcus Vance)"] --> |Review & Process| AdminUI["Compliance Admin Console<br/>(Port 3000)"]
    
    UserUI <--> |REST JSON| Backend["Java 11 HttpServer<br/>(Port 8080)"]
    AdminUI <--> |REST JSON| Backend
    
    Backend <--> |Oracle JDBC| DB[("Oracle 26ai Free (FREEPDB1)<br/>Schema: AURORA_APP")]
    
    subgraph Kernel ["Authoritative Database Kernel"]
        PKG_COMPLIANCE_ENGINE
        PKG_RULE_MANAGER
        PKG_AUDIT
        TRG_AUDIT_LOGS_IMMUTABLE
    end
    
    DB --- Kernel
```

## 12.2 Why AURORA LEDGER is an Exemplary DBMS Project
Many university projects claim to be "database projects" but are actually simple CRUD (Create, Read, Update, Delete) web apps where the database is treated as a dumb storage bucket.

**AURORA LEDGER is a true, advanced DBMS Project because:**
1. **Advanced Relational Modeling:** Utilizes 3NF normalization, identity columns, composite unique keys (`UK_REQITEM_REQ_DATA`), and multi-column check constraints (`CHK_HOLD_TARGET_ALIGNMENT`).
2. **Kernel-Level Procedural Logic:** Implements three modular PL/SQL packages (`PKG_COMPLIANCE_ENGINE`, `PKG_RULE_MANAGER`, `PKG_AUDIT`) encapsulating complex decision matrices.
3. **Active Database Enforcement (Triggers):** Uses triggers not merely for timestamping, but to enforce strict security invariants—throwing user-defined exceptions (`ORA-20050`) to guarantee an append-only immutable ledger.
4. **Relational Views with Conditional Aggregations:** Uses `LEFT JOIN`, `NVL()`, and conditional `COUNT(CASE WHEN ...)` to generate real-time compliance reporting dashboards.
5. **Non-Destructive Soft-Purging:** Solves real-world referential integrity challenges through in-place redaction (`[PURGED_RTBF_VERIFIED]`), preserving foreign keys and historical transaction ledgers.
6. **Strict Schema Isolation:** Coexists alongside legacy schemas (`CP_PROJECT`, 102 rows) without modifying or corrupting external data objects.

## 12.3 Top 10 Core Technical Concepts to Master Before Viva

1. **GDPR Article 17 ("Right to Erasure"):** The legal right of individuals to request personal data erasure, balanced against statutory retention exceptions.
2. **Statutory Retention Overrides:** Corporate, tax, and commercial laws that mandate preserving records for multi-year durations (e.g., 730 days for purchase invoices).
3. **Judicial Legal Holds:** Court-ordered preservation freezes across User, Category, or Item scope that take absolute priority over deletion requests.
4. **Snapshot Isolation:** Copying active user records into `DELETION_REQUEST_ITEMS` upon request submission to freeze the evaluation scope.
5. **Two-Gate Decision Hierarchy:** Gate 1 (Legal Holds) $\rightarrow$ Gate 2 (Statutory Retention) $\rightarrow$ Decision (`APPROVED` vs. `RETAINED`).
6. **Field-Level Soft-Purging:** Overwriting PII with `[PURGED_RTBF_VERIFIED]` and flagging `IS_PURGED = 1` while preserving relational rows and foreign keys.
7. **Immutable Audit Ledger:** Trigger `TRG_AUDIT_LOGS_IMMUTABLE` raising `ORA-20050` on any `UPDATE` or `DELETE` statement.
8. **Anti-IDOR Protection:** Deriving user identity strictly from verified server-side session tokens rather than user-supplied request parameters.
9. **Zero-Framework Architecture:** Building high-performance, lightweight services using Java 11’s `com.sun.net.httpserver.HttpServer` and Vanilla HTML5/CSS3/ES6+.
10. **Multi-Tier Testing Rigor:** Maintaining separate, uncombined metrics across Backend (195 assertions), Frontend (68 assertions), and Smoke Testing (39 checks), with table row-count invariance verified.

## 12.4 High-Yield Evaluator / Viva Defense Q&A

### Q1: Why not simply execute a hard delete (`DELETE FROM USER_DATA WHERE USER_ID = 5`)?
> **Model Answer:**  
> "A hard delete fails on two major fronts: legal compliance and relational architecture. Legally, an all-or-nothing delete destroys commercial tax invoices and court-ordered legal holds, resulting in evidence spoliation and regulatory fines. Architecturally, executing `DELETE` triggers foreign key constraint violations or cascading deletes that break historical transaction logs and reporting analytics. AURORA LEDGER performs granular, field-level soft-purging: replacing sensitive PII with `[PURGED_RTBF_VERIFIED]` and flagging `IS_PURGED = 1` while keeping the row structure and foreign keys completely intact."

### Q2: How does your system guarantee that audit logs cannot be altered by an administrator?
> **Model Answer:**  
> "We enforce append-only immutability at the Oracle database kernel level using trigger `TRG_AUDIT_LOGS_IMMUTABLE`. If any database session or application attempts to execute an `UPDATE` or `DELETE` statement on `AUDIT_LOGS`, the trigger fires *before* the operation and aborts the transaction with user-defined error `ORA-20050`. Only `INSERT` statements are permitted. This ensures that even users with direct database access cannot retroactively tamper with compliance records."

### Q3: What is the exact difference between a Dry-Run and Live Processing?
> **Model Answer:**  
> "Both modes invoke procedure `PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING`. In a Dry-Run (`P_DRY_RUN = 'TRUE'`), the engine evaluates items and logs a `DRY_RUN_PROCESSED` audit entry, but leaves all records in `USER_DATA` 100% untouched (`IS_PURGED` remains `0`). This allows compliance officers to simulate and inspect the impact safely. In Live Processing (`P_DRY_RUN = 'FALSE'`), the engine updates approved items to `[PURGED_RTBF_VERIFIED]`, sets `IS_PURGED = 1`, and logs `EXECUTION_COMPLETED`. During our formal project verification, Request #1 remained in `PROCESSING` status with zero live purges executed."

### Q4: How does your backend prevent cross-user data tampering (IDOR)?
> **Model Answer:**  
> "In `UserPortalHandler.java`, our `/api/user/*` endpoints do not accept or trust user IDs passed in URL parameters or request bodies. Instead, the handler extracts the 64-character hex Bearer token from the HTTP `Authorization` header and looks up the authenticated user context in server-side `SessionManager`. The user ID is derived strictly from the verified session, making it impossible for User A to view or delete User B's records by simply changing a number in the request."

### Q5: Why did your team avoid using Spring Boot and React?
> **Model Answer:**  
> "We intentionally chose a zero-framework approach—Java 11's built-in `com.sun.net.httpserver.HttpServer` and Vanilla HTML5/CSS3/ES6+—to demonstrate core computer science and database principles without hiding logic behind third-party abstractions. This eliminated hundreds of nested dependencies, prevented CVE security vulnerabilities, achieved sub-200ms server boot times, and ensured the application runs natively in any standard browser without compilation or bundler overhead."

---

## Final Concluding Words
Congratulations! You have completed the **AURORA LEDGER Complete Project Learning Guide**. You now possess a comprehensive, end-to-end understanding of relational schema design, PL/SQL package engineering, immutable database triggers, Java SE backend architecture, Anti-IDOR security, Vanilla Web UI design, and empirical test verification.

Carry this understanding into your presentations, code reviews, and viva examinations with confidence.

---
*End of AURORA LEDGER Complete Project Learning Guide.*
