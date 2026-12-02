# AURORA LEDGER: Final Presentation & Viva Defense Rehearsal Guide
## Comprehensive Slide-by-Slide Delivery Script, Progressive Technical Viva Questions, Difficult Evaluator Defense, and Live Demonstration Checklist

**Academic Degree:** Bachelor of Technology (B.Tech) Capstone Project  
**Branch / Specialization:** Computer Science & Engineering / CS & AI  
**Institution:** Department of Computer Science & Engineering, VIT Pune  
**Project Title:** AURORA LEDGER — Automated Right to Be Forgotten Compliance Engine  
**Workspace Root:** `C:\Users\LENOVO\Documents\CPs\Complete-Project`  
**Primary Presentation Deck:** `docs/presentation/AURORA_LEDGER_Final_Presentation.pptx` (14 Widescreen Slides)  
**Target Audience:** Capstone project presenters, viva defense candidates, internal examiners, and technical evaluators.

---

## Guide Architecture & Rehearsal Strategy

This guide is designed as an exhaustive rehearsal handbook to ensure maximum technical competence, oral confidence, and academic rigor during the final B.Tech capstone viva examination. It is divided into five specialized parts:

- **Part 1 — Slide-by-Slide Presentation Rehearsal:** Comprehensive breakdown of all 14 slides, providing core concepts, a natural 1.5–2 minute student delivery script, technical vocabulary, likely follow-ups, common traps to avoid, and smooth transitions.
- **Part 2 — Progressive Technical Viva Questions & Model Answers:** 15 multi-tiered technical questions spanning Beginner (DBMS/SQL), Intermediate (PL/SQL/JDBC/REST), and Advanced (Compliance/IDOR/Concurrency/Immutability) levels.
- **Part 3 — Difficult Evaluator Defense (Engineering Trade-Offs & Architectural Rationale):** 12 probing questions addressing architectural choices (Oracle vs. Postgres, PL/SQL vs. microservices, Java SE vs. Spring Boot, DAO vs. ORM, hard vs. soft delete, and GDPR legal reality).
- **Part 4 — Controlled Live Demonstration Guide & Safety Checklist:** Step-by-step demonstration checklist for oral examiners, verifying startup, user workflows, admin controls, and audit trails without executing live soft-purges on baseline records.
- **Part 5 — Common Presentation Pitfalls & Final Readiness Assessment:** 10 major technical pitfalls and a final candidate readiness checklist.

---

# Part 1 — Slide-by-Slide Presentation Rehearsal

---

### Slide 1: Title Slide — Project Identity & Academic Context

#### 1. What the Slide Communicates
Slide 1 introduces the project title, institutional affiliation (Department of Computer Science & Engineering, VIT Pune), academic degree (B.Tech CSE / CS & AI), and four high-level architectural pillar cards: Oracle 26ai Free database kernel, Java 11 SE zero-framework backend, responsive dual-portal web frontend, and multi-tier empirical verification.

#### 2. Key Concepts the Presenter Must Understand
- **Project Identity:** AURORA LEDGER is an automated compliance platform resolving the industrial conflict between GDPR Article 17 privacy erasure mandates and statutory enterprise retention laws.
- **The Four Pillars:** Database Kernel (`AURORA_APP`), Lightweight Backend (`AuroraHttpServer` on port 8080), Dual Web Portals (ports 3000 & 8080), and Multi-Tier Testing (195 backend assertions, 68 frontend assertions, 39 smoke checks).
- **Academic Reference Scope:** It is an engineering capstone modeling compliance mechanics, not an accredited legal advisory tool.

#### 3. Natural Spoken Delivery Script (~1.5 Minutes)
> *"Respected members of the evaluation committee, external examiners, and faculty. Today, I am proud to present our final year B.Tech capstone project from the Department of Computer Science & Engineering at VIT Pune: **AURORA LEDGER — Automated Right to Be Forgotten Compliance Engine**.*
>
> *In today's digital economy, data privacy is no longer optional. Under regulations like GDPR Article 17, consumers have the legal right to request the complete erasure of their personal data. However, in enterprise environments, deleting data is fundamentally complicated. Companies are legally bound by statutory tax laws and corporate commercial codes that mandate preserving financial transactions and customer records for years. Furthermore, court-ordered legal holds legally forbid destroying records during litigation.*
>
> *AURORA LEDGER solves this dilemma. We have engineered an authoritative, database-centric compliance platform powered by Oracle AI Database 26ai Free, a lightweight Java 11 backend, and a dual-portal web interface. Over the next fifteen minutes, I will walk you through our architectural design, PL/SQL kernel implementation, immutable audit mechanisms, and empirical verification."*

#### 4. Important Technical Terms
- **GDPR Article 17:** European Union General Data Protection Regulation clause establishing the "Right to Erasure" / "Right to Be Forgotten".
- **PII (Personally Identifiable Information):** Any data that can identify an individual (phone numbers, addresses, search history, browsing logs).
- **Authoritative Database Kernel:** Placing core business and compliance rules inside database stored packages rather than transient application services.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Why the name 'AURORA LEDGER'?**  
  *Answer:* "'Aurora' represents transparency and visibility into enterprise data footprints, while 'Ledger' emphasizes that all compliance operations and soft-purges are recorded into an append-only, immutable audit trail protected by database triggers that cannot be retroactively modified."

#### 6. Common Mistakes to Avoid
- *Trap:* Claiming this software provides certified legal compliance.  
  *Correction:* State that it is an academic engineering reference architecture modeling the technical mechanisms of GDPR Article 17.

#### 7. Transition to Next Slide
> *"To understand why an automated compliance engine is necessary, let us examine the fundamental industry conflict between data privacy and legal retention on Slide 2."*

---

### Slide 2: Problem Statement — The Right to Erasure Conflict

#### 1. What the Slide Communicates
Slide 2 contrasts the privacy mandate (GDPR Article 17) against overriding statutory retentions (corporate tax and commercial codes) and court-ordered legal holds, highlighting why naive relational deletion approaches fail.

#### 2. Key Concepts the Presenter Must Understand
- **The Three Forces in Conflict:**
  1. *Privacy Mandate:* Legal obligation to delete personal data upon request under severe regulatory fines (€20M or 4% of turnover).
  2. *Statutory Retentions:* Commercial codes requiring financial transactions, invoices, and accounting records to be preserved for statutory durations (e.g., 730 days).
  3. *Judicial Legal Holds:* Court preservation notices that immediately freeze disputed records; deleting them is evidence spoliation (a criminal offense).
- **Why Naive Deletion Fails:** Hard deletes (`DELETE FROM ...`) trigger foreign key violations or cascading deletions that corrupt historical accounting ledgers, and treat erasure as all-or-nothing.

#### 3. Natural Spoken Delivery Script (~2 Minutes)
> *"Slide 2 illustrates the core industrial dilemma. On the left, we have **The Privacy Mandate**. When a consumer exercises their Right to Be Forgotten, companies face strict deadlines to delete their personal data.
>
> *However, looking at the center card, businesses face **Overriding Statutory Retentions**. Under commercial codes and corporate tax legislation, customer purchase histories and invoices must be preserved for multi-year periods—often up to two years or more. Even more critical are **Judicial Legal Holds**. When a company is served with a court subpoena during ongoing litigation, deleting disputed records constitutes illegal spoliation of evidence, exposing executives to court sanctions.
>
> *On the right, we see why existing enterprise approaches fail. Most systems handle deletion through ad-hoc microservice scripts or direct SQL `DELETE` queries. This naive approach causes three critical failures: first, it triggers foreign key constraint violations or cascades that corrupt historical accounting ledgers; second, it treats erasure as an all-or-nothing operation, unable to separate an expired marketing wishlist from an active tax invoice; and third, it leaves no immutable audit trail to legally justify to data protection authorities why certain data was purged while other data was retained."*

#### 4. Important Technical Terms
- **Spoliation of Evidence:** The intentional, reckless, or negligent destruction, alteration, or withholding of documents relevant to ongoing or anticipated litigation.
- **Referential Integrity:** A relational database property ensuring that foreign key references between child and parent tables remain valid and uncorrupted.
- **Cascading Deletion:** An automated database mechanism (`ON DELETE CASCADE`) where deleting a parent row automatically deletes all related child rows.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Why can't companies just use a simple `is_deleted = 1` boolean flag?**  
  *Answer:* "A simple soft-delete flag leaves sensitive PII stored in plaintext in the table. If a data breach occurs, that personal data is completely exposed, violating privacy regulations. AURORA LEDGER performs field-level soft-purging: it overwrites PII with `[PURGED_RTBF_VERIFIED]` and flags `IS_PURGED = 1`, preserving the relational row structure while destroying the personal data payload."

#### 6. Common Mistakes to Avoid
- *Trap:* Saying that GDPR mandates deleting 100% of all customer data immediately.  
  *Correction:* Emphasize that GDPR Article 17(3) contains explicit legal exemptions for compliance with statutory legal obligations and defense of legal claims.

#### 7. Transition to Next Slide
> *"Having established this industrial dilemma, Slide 3 defines our core project objectives and architectural pillars."*

---

### Slide 3: Project Objectives & Design Goals

#### 1. What the Slide Communicates
Slide 3 presents the four engineering pillars of AURORA LEDGER: Authoritative Database Rule Kernel, Granular Multi-Item Evaluation, Safe Dry-Run Simulation & Soft-Purge, and Immutable Compliance Audit Trail.

#### 2. Key Concepts the Presenter Must Understand
- **Authoritative Database Kernel:** Rules belong inside Oracle PL/SQL stored packages, ensuring no external service or rogue query can bypass compliance checks.
- **Granular Multi-Item Evaluation:** Deletion requests evaluate every item individually (`APPROVED` vs. `RETAINED`) rather than using a blanket binary decision.
- **Dry-Run Simulation:** A safe, non-destructive preview mode allowing compliance officers to model erasure impact before committing changes.
- **Immutable Audit Trail:** Append-only logging protected by database triggers that intercept and reject all `UPDATE` and `DELETE` attempts.

#### 3. Natural Spoken Delivery Script (~1.5 Minutes)
> *"On Slide 3, we translate these industrial challenges into four core engineering objectives.
>
> *First, we establish an **Authoritative Database Rule Kernel**. Instead of scattering compliance checks across distributed microservices where bugs could lead to unauthorized deletions, all evaluation logic is implemented inside Oracle PL/SQL stored packages.
>
> *Second, we implement **Granular Multi-Item Evaluation**. When a user requests erasure, the engine takes an immutable point-in-time snapshot of their active records. Each record is evaluated independently against statutory retention clocks and legal hold registries, producing specific line-item decisions.
>
> *Third, we provide **Safe Dry-Run Simulation and Non-Destructive Soft-Purging**. Compliance officers can simulate an erasure operation to inspect the exact consequences before executing changes. When approved, data is redacted in-place rather than hard-deleted.
>
> *Fourth, we guarantee an **Immutable Compliance Audit Trail**. Every evaluation, simulation, rule update, and purge is recorded into an append-only ledger protected at the database kernel level against modification or deletion."*

#### 4. Important Technical Terms
- **Point-in-Time Snapshot:** Capturing the exact state of user records at the moment of request submission to freeze the evaluation scope.
- **Dry-Run Mode:** Executing business logic in simulation mode to verify outcomes without persisting state changes.
- **In-Place Redaction:** Overwriting sensitive table attributes with static redaction markers while preserving primary and foreign keys.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: What is the main benefit of granular multi-item evaluation?**  
  *Answer:* "It allows organizations to satisfy consumer privacy requests for expired marketing data (like wishlists and browsing telemetry) while simultaneously preserving legally required transaction records (like invoices) under statutory tax codes, all within a single request."

#### 6. Common Mistakes to Avoid
- *Trap:* Claiming dry-run processing deletes data and restores it from a backup.  
  *Correction:* Clarify that dry-run simulation never touches the `USER_DATA` table; it merely models the outcome and logs a `DRY_RUN_PROCESSED` audit entry.

#### 7. Transition to Next Slide
> *"Now let us review the regulatory grounding and operational boundaries of our system on Slide 4."*

---

### Slide 4: Regulatory Context & Technical Scope (GDPR Art. 17)

#### 1. What the Slide Communicates
Slide 4 details the regulatory mapping of GDPR Article 17, explains statutory retention exceptions under Article 17(3), outlines the system's operational boundaries, and details the seeded demonstration persona **Evan Mixed** (`USER_ID = 5`).

#### 2. Key Concepts the Presenter Must Understand
- **Article 17(1) Rights vs. Article 17(3) Exceptions:** Explains why data subjects have the right to erasure, and why legal obligations and legal claims legally override erasure.
- **Synthetic Demonstration Personas:** Explains that all test data is synthetic. User 5 (Evan Mixed) has 6 records (3 expired ephemeral items + 3 active statutory items).
- **Academic Scope Disclaimer:** Models technical compliance mechanics; not accredited legal software.

#### 3. Natural Spoken Delivery Script (~1.5 Minutes)
> *"Slide 4 outlines our regulatory framework and technical operational boundaries.
>
> *GDPR Article 17(1) gives data subjects the right to request erasure when personal data is no longer necessary. However, Article 17(3) explicitly carves out exceptions: data cannot be erased if processing is necessary for compliance with a legal obligation, such as commercial tax laws, or for the establishment, exercise, or defense of legal claims.
>
> *To demonstrate this interaction in a live environment, we seeded our database with realistic, synthetic user profiles. Our primary demonstration persona is **Evan Mixed** (`USER_ID = 5`). Evan has six personal records across different categories: short-term browsing history, search history, a bookmarked wishlist, a telephone number, a shipping address, and a commercial purchase invoice.
>
> *As we will demonstrate, Evan’s profile allows us to prove that the engine cleanly approves expired marketing data while legally retaining active tax records and contact profiles, providing complete audit defensibility."*

#### 4. Important Technical Terms
- **Statutory Retention Exception:** A legal provision in privacy legislation exempting data controllers from erasure if other laws require data retention.
- **Synthetic Test Dataset:** Programmatically generated mock data containing zero real-world personal information, used to safely verify software functionality.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Does AURORA LEDGER handle automated deletion without human oversight?**  
  *Answer:* "No. In accordance with enterprise risk governance, AURORA LEDGER provides automated multi-gate evaluation and dry-run simulation, but mandates human-in-the-loop review by an authorized compliance officer before live soft-purging is executed."

#### 6. Common Mistakes to Avoid
- *Trap:* Using fictional names not present in the database (e.g. Vikram Sharma).  
  *Correction:* Always refer to the actual seeded personas: Evan Mixed (User 5), Alice Ephemeral (User 1), and Marcus Vance (Admin 9).

#### 7. Transition to Next Slide
> *"To support this compliance logic, Slide 5 presents our high-level three-tier system architecture."*

---

### Slide 5: System Architecture & Three-Tier Design

#### 1. What the Slide Communicates
Slide 5 displays the end-to-end three-tier architecture: Oracle AI Database 26ai Free (`AURORA_APP`), Pure Java 11 SE HttpServer (port 8080), and Vanilla HTML5/CSS3/ES6+ Web Portals (port 3000).

#### 2. Key Concepts the Presenter Must Understand
- **Tier 1 (Database):** Oracle 26ai Free in `FREEPDB1`. Schema `AURORA_APP` has 62 objects (8 tables, 6 views, 3 packages, automated triggers). Isolated from `CP_PROJECT` (102 rows).
- **Tier 2 (Backend):** Java 11 SE using built-in `com.sun.net.httpserver.HttpServer` on port 8080. Uses DAO pattern, direct Oracle JDBC (`ojdbc11.jar`), 3s timeout, and 25 handled REST routes (18 canonical + 7 aliases).
- **Tier 3 (Frontend):** Vanilla HTML5/CSS3/ES6+ served on port 3000. Dual portals for consumers and compliance officers. Zero runtime bundler dependencies.

#### 3. Natural Spoken Delivery Script (~2 Minutes)
> *"Slide 5 illustrates our complete end-to-end three-tier architecture.
>
> *At the **Database Tier**, we run **Oracle AI Database 26ai Free** within the `FREEPDB1` pluggable database. The entire compliance domain is contained within schema `AURORA_APP`, featuring 62 valid objects including 8 core tables, 6 specialized reporting views, 3 authoritative PL/SQL packages, and database triggers. Importantly, we maintain strict isolation: our engine connects as `AURORA_APP` and never modifies legacy tables in the external `CP_PROJECT` schema.
>
> *At the **Backend Tier**, we selected **Pure Java 11 Standard Edition**. Rather than importing heavy web frameworks, we utilize Java's built-in `com.sun.net.httpserver.HttpServer` listening on port 8080. We connect to Oracle using the official Oracle JDBC Driver (`ojdbc11.jar`) managed by `ConnectionFactory` with an explicit 3-second login timeout. We implemented a clean Data Access Object (DAO) architecture, secure session management with 64-character Bearer tokens, and 18 canonical REST endpoints plus 7 convenience aliases, totaling 25 handled routes.
>
> *At the **Frontend Tier**, we adhere strictly to **Vanilla Web Standards**: semantic HTML5, glassmorphic CSS3 styling, and modular ES6+ JavaScript. We intentionally eliminated Node.js runtime bundlers, Webpack, and npm runtime dependencies from production. The application provides two responsive desktop-first portals tailored for 1366x768 and Full HD resolutions, communicating with the Java backend via asynchronous REST calls."*

#### 4. Important Technical Terms
- **Three-Tier Architecture:** A client-server software architecture comprising presentation tier (UI), application tier (business logic), and data tier (database).
- **Zero-Framework Architecture:** Building software using language standard libraries rather than third-party runtime frameworks.
- **Fail-Fast Connection:** Aborting database connection attempts rapidly (3 seconds) when the database is unreachable, rather than blocking threads.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Why separate the frontend and backend onto different ports (3000 and 8080)?**  
  *Answer:* "It establishes clean architectural separation: port 3000 serves static frontend presentation assets, while port 8080 serves authenticated JSON REST API endpoints. This mirrors modern enterprise decoupled deployments."

#### 6. Common Mistakes to Avoid
- *Trap:* Claiming the project uses Spring Boot, Tomcat, or React.  
  *Correction:* Emphasize that the backend uses Java's built-in `com.sun.net.httpserver.HttpServer` and the frontend uses Vanilla HTML5/CSS3/ES6+.

#### 7. Transition to Next Slide
> *"Let us now inspect the relational schema at the core of our database tier on Slide 6."*

---

### Slide 6: Database Architecture & Core Relational Schema (8 Tables)

#### 1. What the Slide Communicates
Slide 6 details the eight core relational tables of `AURORA_APP`, their primary/foreign key relationships, default-on-null identity columns, domain check constraints, and historical isolation from `CP_PROJECT`.

#### 2. Key Concepts the Presenter Must Understand
- **The Eight Core Tables:** `APP_USERS`, `DATA_CATEGORIES`, `USER_DATA`, `RETENTION_RULES`, `LEGAL_HOLDS`, `DELETION_REQUESTS`, `DELETION_REQUEST_ITEMS`, `AUDIT_LOGS`.
- **Identity Columns:** `NUMBER GENERATED BY DEFAULT ON NULL AS IDENTITY`.
- **Referential Integrity:** Master-detail relationship between `DELETION_REQUESTS` and `DELETION_REQUEST_ITEMS`.
- **Domain Constraints:** `CHK_HOLD_TARGET_ALIGNMENT`, `CHK_APP_USERS_ROLE`, `CHK_AUDIT_ACTION_TYPE`.

#### 3. Natural Spoken Delivery Script (~2 Minutes)
> *"Slide 6 presents our relational database schema. The `AURORA_APP` schema is structured into exactly eight normalized core tables.
>
> *At the center, **`APP_USERS`** acts as our user directory, managing roles (`USER` vs. `ADMIN`) and hashed credentials.
>
> *Personal data is governed by **`DATA_CATEGORIES`**, which catalogs 9 standardized data classifications and baseline retention rules. The actual personal records reside in **`USER_DATA`**, which stores attributes alongside an `ANCHOR_DATE` representing when the data lifecycle began, and an `IS_PURGED` flag.
>
> *Statutory compliance is driven by **`RETENTION_RULES`**, which defines category retention durations, and **`LEGAL_HOLDS`**, which acts as our judicial freeze registry.
>
> *When an erasure request is submitted, a master tracking row is created in **`DELETION_REQUESTS`**, while **`DELETION_REQUEST_ITEMS`** snapshots each active user record as a child line item.
>
> *Finally, **`AUDIT_LOGS`** provides an append-only compliance journal recording every operation.
>
> *All tables use modern identity columns (`GENERATED BY DEFAULT ON NULL AS IDENTITY`) and strict domain constraints, such as `CHK_HOLD_TARGET_ALIGNMENT`, which enforces that legal hold target columns strictly align with their declared scope."*

#### 4. Important Technical Terms
- **Third Normal Form (3NF):** Relational design standard eliminating transitive dependencies and data redundancy.
- **Identity Column:** Oracle mechanism for automatic sequence generation on primary key columns.
- **Scope Alignment Constraint:** Ensuring check constraints enforce valid combinations of columns (e.g. user-level hold cannot specify a data ID).

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Why does `USER_DATA` contain an `ANCHOR_DATE` column separate from `CREATED_AT`?**  
  *Answer:* "`CREATED_AT` tracks when the record was inserted into Oracle, whereas `ANCHOR_DATE` represents the legally significant event timestamp (such as transaction fulfillment or account activity) from which statutory retention durations are calculated."

#### 6. Common Mistakes to Avoid
- *Trap:* Mentioning fictional tables like `SYSTEM_USERS` or `CRYPTO_RECEIPTS`.  
  *Correction:* Stick strictly to the eight real tables: `APP_USERS`, `DATA_CATEGORIES`, `USER_DATA`, `RETENTION_RULES`, `LEGAL_HOLDS`, `DELETION_REQUESTS`, `DELETION_REQUEST_ITEMS`, `AUDIT_LOGS`.

#### 7. Transition to Next Slide
> *"Having established our table structures, Slide 7 examines how retention durations and legal holds are governed."*

---

### Slide 7: Statutory Retention Rules & Legal Hold Hierarchy

#### 1. What the Slide Communicates
Slide 7 explains how statutory retention rules are mapped to data categories, details the three scopes of legal holds (`USER_LEVEL`, `CATEGORY_LEVEL`, `ITEM_SPECIFIC`), and illustrates how legal holds override retention policies.

#### 2. Key Concepts the Presenter Must Understand
- **Statutory Retention Categories:**
  - Ephemeral data: `WISHLIST` (3 days), `BROWSING_HISTORY` (10 days), `SEARCH_HISTORY` (10 days).
  - Profile data: `PHONE` (365 days), `ADDRESS` (365 days).
  - Commercial data: `PURCHASE_HISTORY` (730 days / 2 years tax law).
- **The Three Legal Hold Scopes:**
  1. `USER_LEVEL`: Freezes all records of a user (Charlie Disputed).
  2. `CATEGORY_LEVEL`: Freezes all records of a specific category for a user (Tax audit on purchase history).
  3. `ITEM_SPECIFIC`: Freezes a single specific `DATA_ID` record.
- **Override Rule:** A legal hold *always* freezes an item, regardless of whether its retention duration has expired.

#### 3. Natural Spoken Delivery Script (~1.5 Minutes)
> *"Slide 7 details our retention policy rules and legal hold hierarchy.
>
> *In `RETENTION_RULES`, we map statutory preservation periods to our 9 data categories. For example, marketing telemetry and consumer wishlists have short retention durations—such as 3 days for wishlists and 10 days for browsing history. Once this window passes, the data is legally eligible for erasure. Conversely, tax and corporate commercial codes legally mandate preserving purchase histories and invoices for 730 days—two full years.
>
> *On the right, we display our **Legal Hold Hierarchy**. When litigation occurs, court preservation notices can freeze data at three distinct levels of granularity:
> - **User-Level Holds**, which freeze every personal record belonging to a target user.
> - **Category-Level Holds**, which freeze a specific category, such as freezing all purchase invoices during a tax audit.
> - **Item-Specific Holds**, which freeze a single disputed transaction line.
>
> *Crucially, our engine enforces that legal holds **always override** retention rules. Even if a record's retention period has expired, an active legal hold prevents deletion, eliminating the risk of evidence spoliation."*

#### 4. Important Technical Terms
- **Statutory Retention Period:** The minimum duration an organization is legally required to retain a record under corporate or tax law.
- **Litigation Hold / Legal Freeze:** A directive issued by a court or legal counsel requiring an organization to preserve all data relevant to a legal matter.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Who has the authority to create or release legal holds?**  
  *Answer:* "Only authenticated users with the `ADMIN` role (compliance officers) can create or release legal holds via `PKG_RULE_MANAGER`, and releasing a hold strictly requires providing a mandatory audit reason."

#### 6. Common Mistakes to Avoid
- *Trap:* Thinking a legal hold deletes data.  
  *Correction:* A legal hold *freezes* data, preventing it from being deleted or soft-purged.

#### 7. Transition to Next Slide
> *"Let us now examine the programmatic decision flow that evaluates these rules on Slide 8."*

---

### Slide 8: Multi-Gate Compliance Decision Logic (Gates 1 & 2)

#### 1. What the Slide Communicates
Slide 8 illustrates the algorithmic decision tree executed for every snapshotted request item: Gate 1 (Legal Hold Check) $\rightarrow$ Gate 2 (Statutory Retention Check) $\rightarrow$ Decision (`APPROVED` vs. `RETAINED`).

#### 2. Key Concepts the Presenter Must Understand
- **Gate 1 (Legal Hold Priority):** Calls `PKG_COMPLIANCE_ENGINE.IS_ITEM_ON_HOLD(P_DATA_ID)`. If `1` (hold detected), item is immediately marked `RETAINED`.
- **Gate 2 (Retention Expiration):** Calls `PKG_COMPLIANCE_ENGINE.IS_RETENTION_EXPIRED(P_DATA_ID)`. Compares `ANCHOR_DATE` against `RETENTION_DAYS`.
  - If expired: marked `APPROVED`.
  - If active: marked `RETAINED`.
- **Granular Outcome:** Each line item is decided independently with a legally defensible justification written to `DELETION_REQUEST_ITEMS`.

#### 3. Natural Spoken Delivery Script (~1.5 Minutes)
> *"Slide 8 presents our multi-gate compliance decision logic, executed inside the database kernel by `PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS`.
>
> *When an erasure request is evaluated, every snapshotted item passes through a strict two-gate decision tree:
>
> *First, it encounters **Gate 1: The Judicial Legal Hold Check**. The engine invokes function `IS_ITEM_ON_HOLD`. If an active user-, category-, or item-level hold covers this record, the evaluation halts immediately. The item is marked **`RETAINED`** with a reason indicating an active legal freeze. The retention clock is not even evaluated.
>
> *If no legal hold exists, the item advances to **Gate 2: The Statutory Retention Check**. The engine invokes function `IS_RETENTION_EXPIRED`, comparing the item's `ANCHOR_DATE` plus its statutory retention days against the current timestamp.
> - If the retention period has elapsed, the item is marked **`APPROVED FOR PURGE`**.
> - If the retention window is still active, the item is marked **`RETAINED PURSUANT TO STATUTORY LAW`**.
>
> *This two-gate hierarchy guarantees that legal holds take absolute priority, while statutory policies are strictly enforced."*

#### 4. Important Technical Terms
- **Decision Hierarchy:** A structured order of evaluation where high-priority legal constraints override lower-level business policies.
- **Short-Circuit Evaluation:** Halting further evaluation of an item as soon as a blocking condition (such as an active legal hold) is detected.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Where are the decisions and justifications stored?**  
  *Answer:* "In `DELETION_REQUEST_ITEMS.ITEM_STATUS` (`APPROVED` or `RETAINED`) and `DECISION_REASON`, creating a permanent line-item record accessible to both the user and compliance auditors."

#### 6. Common Mistakes to Avoid
- *Trap:* Claiming the decision is made by the Java backend.  
  *Correction:* Emphasize that the decision logic resides inside the Oracle PL/SQL package `PKG_COMPLIANCE_ENGINE`.

#### 7. Transition to Next Slide
> *"Slide 9 shows how these PL/SQL packages are implemented and how audit immutability is guaranteed."*

---

### Slide 9: PL/SQL Packages & Immutable Audit Ledger (`ORA-20050`)

#### 1. What the Slide Communicates
Slide 9 covers the three authoritative PL/SQL packages (`PKG_COMPLIANCE_ENGINE`, `PKG_RULE_MANAGER`, `PKG_AUDIT`), the immutable trigger `TRG_AUDIT_LOGS_IMMUTABLE` enforcing error `ORA-20050`, and the 6 reporting views.

#### 2. Key Concepts the Presenter Must Understand
- **`PKG_COMPLIANCE_ENGINE`:** Request submission, evaluation, dry-run simulation, and live soft-purge.
- **`PKG_RULE_MANAGER`:** Rule updates and legal hold lifecycle management.
- **`PKG_AUDIT`:** Centralized logging; executes within caller transaction boundary (exceptions bubble up).
- **`TRG_AUDIT_LOGS_IMMUTABLE`:** `BEFORE UPDATE OR DELETE ON AUDIT_LOGS`, raises error `-20050`.
- **The Six Views:** `VW_COMPLIANCE_AUDIT_TRAIL`, `VW_DELETION_REQUEST_SUMMARY`, `VW_ITEM_DECISION_REPORT`, `VW_LEGAL_HOLDS_ACTIVE`, `VW_USER_DATA_SUMMARY`, `VW_ACTIVE_RETENTION_POLICIES`.

#### 3. Natural Spoken Delivery Script (~2 Minutes)
> *"Slide 9 details our PL/SQL package implementation and database-level immutability enforcement.
>
> *All compliance operations are encapsulated within three authoritative packages:
> - **`PKG_COMPLIANCE_ENGINE`** contains our core functions `IS_ITEM_ON_HOLD`, `IS_RETENTION_EXPIRED`, and procedures `SUBMIT_REQUEST`, `EVALUATE_ITEMS`, and `EXECUTE_PROCESSING`.
> - **`PKG_RULE_MANAGER`** governs retention policies and legal hold administration.
> - **`PKG_AUDIT`** provides centralized event logging. Importantly, it executes within the caller's transaction boundary without swallowing exceptions, ensuring audit failures bubble up and prevent silent operations.
>
> *At the bottom right, we highlight our **Immutable Audit Trigger (`TRG_AUDIT_LOGS_IMMUTABLE`)**. Enterprise compliance requires proof that audit logs cannot be retroactively manipulated. We attached a trigger to `AUDIT_LOGS` that fires `BEFORE UPDATE OR DELETE`. If an administrator or malicious actor attempts to modify or delete an audit entry, the trigger aborts the operation and throws user-defined exception **`ORA-20050`**. Only append-only `INSERT` statements are permitted.
>
> *Finally, six relational views aggregate real-time metrics, including `VW_COMPLIANCE_AUDIT_TRAIL`, which resolves raw user IDs into human-readable actor and affected user names."*

#### 4. Important Technical Terms
- **Append-Only Immutability:** A data storage guarantee ensuring records can only be created and read, but never updated or deleted.
- **`RAISE_APPLICATION_ERROR`:** Oracle PL/SQL procedure used to throw custom exceptions with error codes between -20000 and -20999.
- **Transactional Boundary:** Ensuring logging and business mutations commit or roll back together atomically.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Does `PKG_AUDIT` use `PRAGMA AUTONOMOUS_TRANSACTION`?**  
  *Answer:* "No. In AURORA LEDGER, logging executes within the caller's transaction boundary without swallowing exceptions. This guarantees atomicity: if an audit insert fails, the compliance operation itself fails, preventing silent compliance actions without audit trails."

#### 6. Common Mistakes to Avoid
- *Trap:* Claiming the trigger error code is `ORA-20001`.  
  *Correction:* The actual implemented error code in `database/triggers/01_audit_triggers.sql` is **`ORA-20050`**.

#### 7. Transition to Next Slide
> *"Now let us examine how the Java backend exposes these database packages to client applications on Slide 10."*

---

### Slide 10: Java Backend Architecture: 18 Canonical Endpoints (25 Total Handled)

#### 1. What the Slide Communicates
Slide 10 details the Java 11 SE backend architecture, zero-framework HTTP server, direct Oracle JDBC connection management (`ConnectionFactory` with 3s timeout), Anti-IDOR session authorization, and the complete reconciled REST API inventory (18 canonical + 7 aliases = 25 handled).

#### 2. Key Concepts the Presenter Must Understand
- **Zero-Framework Java 11:** `com.sun.net.httpserver.HttpServer` on port 8080.
- **DAO Architecture:** `UserDao`, `UserPortalDao`, `AdminPortalDao` isolate SQL from HTTP routing.
- **ConnectionFactory:** Direct `DriverManager` connection with `setLoginTimeout(3)` and `try-with-resources`.
- **Anti-IDOR Security:** User ID derived strictly from 64-char Bearer token in `SessionManager`.
- **Reconciled REST Inventory (Task 3B Table 2.1):**
  - System & Auth: 4 routes (4 canonical)
  - User Privacy: 8 routes (5 canonical + 3 aliases)
  - Admin Governance: 13 routes (9 canonical + 4 aliases)
  - Total: 18 canonical + 7 aliases = 25 handled routes.

#### 3. Natural Spoken Delivery Script (~2 Minutes)
> *"Slide 10 presents our Java 11 backend architecture and complete business REST API.
>
> *On the left, we highlight our **Core Architecture**. The backend runs on Java 11's standard `com.sun.net.httpserver.HttpServer` on port 8080 with zero external web framework dependencies. It follows a clean Data Access Object (DAO) pattern using `UserDao`, `UserPortalDao`, and `AdminPortalDao` with parameterized `PreparedStatement` queries. `ConnectionFactory` manages direct Oracle JDBC connections with an explicit 3-second login timeout and strict `try-with-resources` leak prevention.
>
> *`SessionManager` issues 64-character hex Bearer tokens, enforcing **Anti-IDOR Protection**. For example, `/api/user/data` derives user identity strictly from the verified session token rather than user-supplied URL parameters, preventing cross-user data tampering.
>
> *On the right, we present our **Complete API Inventory**, formally reconciled from Task 3B Table 2.1:
> - **System & Authentication (4 routes: 4 canonical):** `GET /api/health` probes Oracle via `SELECT 1 FROM DUAL`, plus login, logout, and current session identity endpoints.
> - **User Privacy Portal (8 routes: 5 canonical + 3 aliases):** Dashboard, data footprint, deletion request submission, request history, line-item details, and statutory retention countdowns.
> - **Admin Governance & Compliance (13 routes: 9 canonical + 4 aliases):** Compliance KPIs, user directory, system-wide data records, request queue, item evaluation invocation, dry-run simulation, live soft-purge execution, retention policy manager, legal hold registry, and audit log inspection.
>
> *Every endpoint has been verified against our live Oracle database."*

#### 4. Important Technical Terms
- **Insecure Direct Object Reference (IDOR):** An access control vulnerability where a client accesses unauthorized resources by changing an identifier parameter.
- **Parameterized Query (`PreparedStatement`):** A database query using `?` bind variables, ensuring user input is treated as literal data, completely preventing SQL injection.
- **Bearer Token:** A security token passed in the HTTP `Authorization` header confirming the caller's authenticated identity.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: How does the backend handle endpoint aliases?**  
  *Answer:* "Convenience aliases (such as `/api/rules` aliasing `/api/admin/retention-rules` or `/api/dashboard/kpis` aliasing `/api/admin/kpis`) route to the exact same DAO methods and handler logic, providing backward compatibility for earlier client workflows."

#### 6. Common Mistakes to Avoid
- *Trap:* Stating "20 canonical + 7 aliases = 25 total".  
  *Correction:* State **18 canonical endpoint specifications + 7 convenience aliases = 25 total handled routes**.

#### 7. Transition to Next Slide
> *"Let us now look at the client interfaces that interact with these endpoints on Slide 11."*

---

### Slide 11: Dual-Portal Interface: End-User Privacy & Admin Console

#### 1. What the Slide Communicates
Slide 11 showcases the dual-portal frontend architecture, featuring embedded high-resolution desktop captures (1366 × 768) of the User Privacy Portal (`user-portal/index.html`) and the Compliance Admin Console (`admin-panel/index.html`).

#### 2. Key Concepts the Presenter Must Understand
- **User Privacy Portal:** Consumer data footprint table, retention countdown clocks, request submission modal with anti-double-submission lock, line-item request tracking.
- **Compliance Admin Console:** Real-time KPI cards, request processing queue, multi-gate evaluation drawer, two-step dry-run / live-purge confirmation dialog, statutory rule editor, legal hold manager, live audit log viewer.
- **Desktop-First Optimization:** Designed and verified for 1366 × 768 and 1920 × 1080 Full HD viewports.

#### 3. Natural Spoken Delivery Script (~1.5 Minutes)
> *"Slide 11 showcases our dual-portal user interface, displaying live 1366x768 desktop captures.
>
> *On the left, we have the **End-User Privacy Portal**. When consumers log in, they see their complete data footprint across all categories, statutory retention countdowns showing when records become eligible for deletion, and a simple erasure submission modal equipped with anti-double-submission locking. Once submitted, consumers can track their request and inspect itemized decisions with clear legal explanations.
>
> *On the right, we display the **Compliance Admin Console**. Data protection officers have a centralized dashboard showing real-time KPIs: active requests, pending items, and active legal holds. Officers can open any request, trigger multi-gate evaluation, and use our two-step processing modal to simulate a dry-run before confirming a live soft-purge.
>
> *Both portals are built with Vanilla HTML5, glassmorphic CSS3, and ES6+ JavaScript, running natively in any modern browser without npm runtime dependencies or build steps."*

#### 4. Important Technical Terms
- **Anti-Double-Submission Lock:** A client-side UI control that disables submit buttons and prevents duplicate HTTP requests from repeated clicking.
- **Glassmorphism:** A UI design aesthetic utilizing blurred translucent backgrounds, subtle borders, and depth layering.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: How does the Admin Console prevent accidental data purges?**  
  *Answer:* "Through a two-step human-in-the-loop workflow: the officer must first run a dry-run simulation to review the impact, followed by a high-consequence confirmation modal before live soft-purging can be initiated."

#### 6. Common Mistakes to Avoid
- *Trap:* Saying the frontend was built using Bootstrap or Tailwind.  
  *Correction:* Both portals use custom, handcrafted CSS3 located in `frontend/shared/styles.css`, `user-portal.css`, and `admin-panel.css`.

#### 7. Transition to Next Slide
> *"Slide 12 traces an actual erasure request end-to-end through our system architecture."*

---

### Slide 12: End-to-End Compliance Workflow (Evan Mixed Request #1)

#### 1. What the Slide Communicates
Slide 12 traces the real-world request lifecycle of Evan Mixed (`USER_ID = 5`, Request #1), illustrating how the 6 items are split into 3 Approved and 3 Retained items, followed by dry-run simulation and audit recording.

#### 2. Key Concepts the Presenter Must Understand
- **Evan's 6 Items:**
  1. Browsing History (25d old, rule 10d) $\rightarrow$ **`APPROVED`**
  2. Search History (25d old, rule 10d) $\rightarrow$ **`APPROVED`**
  3. Wishlist (20d old, rule 3d) $\rightarrow$ **`APPROVED`**
  4. Phone (20d old, rule 365d) $\rightarrow$ **`RETAINED`** (Active duration)
  5. Address (20d old, rule 365d) $\rightarrow$ **`RETAINED`** (Active duration)
  6. Purchase History (20d old, rule 730d) $\rightarrow$ **`RETAINED`** (Tax hold & statutory duration)
- **Status Progression:** `PENDING` $\rightarrow$ `PROCESSING` (after dry-run simulation).
- **Preservation Reality:** All 18 baseline records remained intact with `IS_PURGED = 0`.

#### 3. Natural Spoken Delivery Script (~2 Minutes)
> *"Slide 12 walks through an actual, live execution trace using synthetic persona Evan Mixed (`USER_ID = 5`, Request #1).
>
> *In Step 1, Evan logs into the User Portal and submits an erasure request for account closure. The backend invokes `PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST`, which validates Evan’s active account, creates Request #1 in status `PENDING`, and snapshots Evan’s six active data records into `DELETION_REQUEST_ITEMS`.
>
> *In Step 2, compliance officer Marcus Vance opens Request #1 in the Admin Console and triggers multi-gate evaluation. The PL/SQL kernel evaluates each item:
> - Items 1, 2, and 3—Evan’s browsing history, search history, and wishlist—have passed their statutory retention windows of 10 days and 3 days, with zero legal holds. They are marked **`APPROVED FOR PURGE`**.
> - Items 4 and 5—telephone number and shipping address—are only 20 days old against a 365-day customer service rule. They are marked **`RETAINED`**.
> - Item 6—Purchase Invoice #INV-2026-9110—is subject to an active Tax Audit Legal Hold and a 730-day statutory tax rule. It is marked **`RETAINED`**.
>
> *In Step 3, the officer simulates a dry-run. The engine transitions the request to `PROCESSING` and logs a `DRY_RUN_PROCESSED` audit entry. In Step 4, live soft-purging would redact approved items to `[PURGED_RTBF_VERIFIED]`.
>
> *During our verification testing, Request #1 remained in `PROCESSING` status with zero live purges executed, preserving our baseline records."*

#### 4. Important Technical Terms
- **Line-Item Decision:** An individual compliance outcome (`APPROVED` or `RETAINED`) recorded per data item rather than per user.
- **Redaction Tombstone:** The placeholder text `[PURGED_RTBF_VERIFIED]` indicating that PII was erased pursuant to verified RTBF procedures.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Why was Evan's purchase invoice retained even if he specifically asked to delete it?**  
  *Answer:* "Because under commercial codes and tax legislation, purchase invoices must be retained for 730 days, and User 5 was subject to an active Tax Audit Legal Hold. Statutory compliance and court holds legally override user preference."

#### 6. Common Mistakes to Avoid
- *Trap:* Claiming live soft-purge was executed on Request #1 during test verification.  
  *Correction:* Request #1 remained in `PROCESSING` status with zero live purges executed, preserving baseline demonstration records.

#### 7. Transition to Next Slide
> *"Slide 13 presents our empirical test results and verification evidence."*

---

### Slide 13: System Verification, Test Evidence & Live Renders (195 + 68 + 39)

#### 1. What the Slide Communicates
Slide 13 details our distinct multi-tier test results: 195 backend assertions across 4 suites, 68 frontend assertions across 17 browser scenarios, 39 smoke test checks, table row-count invariance verification, and an embedded desktop capture of the Application Hub.

#### 2. Key Concepts the Presenter Must Understand
- **Backend Test Suites (195 Assertions Passed):** `LiveBusinessApiTest` (54), `UserPortalIntegrationTest` (48), `AuthFoundationTest` (66), `BackendFoundationTest` (27), plus `LiveJdbcTest` probe (1).
- **Frontend Integration Suite (68 Assertions Passed):** 17 browser scenarios via `test_all_scenarios.js`.
- **Smoke Test (39 Checks Passed):** Startup (8), User Portal (14), Admin Console (17).
- **Table Row-Count Invariance Verification:** Pre- and post-test audits confirmed row counts across all eight core tables remained unchanged, with `IS_PURGED = 0` on all 18 records. Distinguishes table row-count comparisons from binary tablespace hashing.
- **Legacy Schema Isolation:** `CP_PROJECT` remained 100% untouched (102 rows).

#### 3. Natural Spoken Delivery Script (~2 Minutes)
> *"Slide 13 presents our empirical verification evidence and live desktop captures. We did not merely build the system; we subjected it to rigorous multi-tier verification.
>
> *Across the top, we display our distinct verification metrics:
> - **195 Backend Tests Passed** across four dedicated test suites: 54 in Live Business API integration, 48 in User Portal integration, 66 in Authentication Foundation, and 27 in Backend Foundation, plus our JDBC probe.
> - **68 Frontend Integration Assertions Passed** across 17 real browser scenarios via `test_all_scenarios.js`, verifying authentication contracts, request submission, multi-gate evaluation, dry-run simulation, and live audit logging.
> - **39 End-to-End Smoke Test Checks Passed** during our Task 6 verification of the running application.
>
> *Crucially, we conducted **Table Row-Count Invariance Verification**. Pre- and post-test audits confirmed that row counts across all eight core tables remained unchanged, and `USER_DATA` maintained all 18 records with zero soft-purged values (`IS_PURGED = 0`). The audit verified table row counts and targeted column state rather than binary tablespace hashing. Additional holds and audit entries represent documented test activity.
>
> *Furthermore, legacy schema `CP_PROJECT` remained 100% untouched across all 7 tables, 102 rows, and 49 objects. On the right is a live capture of our Application Hub running at `http://127.0.0.1:3000/index.html`."*

#### 4. Important Technical Terms
- **Empirical Verification:** Probing software correctness through measurable, automated, repeatable test execution rather than subjective manual review.
- **Table Row-Count Invariance:** Proving that executing read-only verification workflows causes zero unintended row additions or deletions across database tables.
- **Target Column State Audit:** Querying specific database columns (e.g., verifying `IS_PURGED = 0` across all records) to verify data integrity.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: Why does `AUDIT_LOGS` have 40 entries when seed data initially had 14?**  
  *Answer:* "The initial seed data contained 14 audit entries. At the end of Task 2, verification activity brought the count to 18. During Tasks 3B, 4, and 5, automated integration tests legitimately executed request submissions, evaluations, rule updates, and hold creations, resulting in the verified final baseline of 40 audit entries. Every single entry represents documented test activity."

#### 6. Common Mistakes to Avoid
- *Trap:* Summing the test metrics into a single fictional number (e.g. 195 + 68 + 39 = 302).  
  *Correction:* Keep the three testing tiers strictly separate, as they measure different levels of the application stack.

#### 7. Transition to Next Slide
> *"Finally, Slide 14 outlines our academic limitations, proposed future enhancements, and overall project conclusions."*

---

### Slide 14: Academic Limitations, Future Scope & Project Conclusion

#### 1. What the Slide Communicates
Slide 14 details academic scope limitations, outlines four concrete proposed future enhancements (connection pooling, cryptographic receipts, distributed sharding, object storage scanning), and delivers the capstone conclusion.

#### 2. Key Concepts the Presenter Must Understand
- **Academic Scope Boundaries:** Demonstrates engineering mechanisms of GDPR Article 17; not accredited commercial legal advisory software.
- **Proposed Future Scope:**
  1. Connection Pooling (HikariCP / Oracle UCP)
  2. Cryptographic Compliance Receipts & Zero-Knowledge Proofs
  3. Multi-Tenant Database Sharding
  4. Cloud Object Storage Scanning (S3 / GCS)
- **Capstone Conclusion:** Relational databases can enforce privacy compliance without sacrificing historical data integrity.

#### 3. Natural Spoken Delivery Script (~1.5 Minutes)
> *"Slide 14 concludes our presentation by defining our project boundaries, future scope, and final conclusions.
>
> *First, we establish our **Academic Boundaries**. AURORA LEDGER is designed as an educational and engineering reference architecture modeling the technical mechanisms of GDPR Article 17. It is not an accredited legal advisory tool, and organizations must consult legal counsel for jurisdiction-specific compliance policies.
>
> *Second, we outline four concrete **Future Enhancements**:
> 1. Upgrading our direct JDBC connection factory to high-concurrency connection pooling using HikariCP or Oracle Universal Connection Pool.
> 2. Generating cryptographic Merkle-tree compliance receipts with Zero-Knowledge Proofs to verify purges without revealing user data.
> 3. Supporting multi-tenant database sharding across geographic regulatory jurisdictions.
> 4. Extending the compliance engine to scan and purge unstructured files in cloud object stores such as Amazon S3 or Google Cloud Storage.
>
> *In conclusion, AURORA LEDGER proves that enterprise data privacy and relational database integrity are not mutually exclusive. By embedding compliance logic inside an authoritative Oracle database kernel, organizations can automate statutory retention, enforce judicial legal holds, and provide immutable audit trails.
>
> *Thank you. We are now open for questions from the evaluation committee."*

#### 4. Important Technical Terms
- **Connection Pooling:** A cache of reusable database connections maintained by a server to avoid connection establishment overhead.
- **Zero-Knowledge Proof (ZKP):** A cryptographic method enabling one party to prove to another that a statement is true without revealing any underlying private information.
- **Database Sharding:** Horizontally partitioning database tables across multiple physical database servers.

#### 5. Likely Evaluator Follow-Up Questions
- **Q: What is the most critical technical lesson learned from building AURORA LEDGER?**  
  *Answer:* "That privacy compliance logic belongs inside the database kernel as stored procedures and immutable triggers rather than distributed microservices. Database-centric enforcement guarantees referential integrity, eliminates network round-trips, and ensures compliance rules cannot be bypassed."

#### 6. Common Mistakes to Avoid
- *Trap:* Claiming connection pooling or zero-knowledge proofs are already implemented.  
  *Correction:* Clearly designate them as proposed future research extensions.

#### 7. Transition to Viva Q&A
> *"This concludes our presentation. We welcome your questions."*

---

# Part 2 — Progressive Technical Viva Questions & Model Answers

The following 15 viva defense questions progress across Beginner, Intermediate, and Advanced tiers, testing conceptual understanding, architectural depth, and direct codebase familiarity.

---

## Tier 1: Beginner Level (DBMS, SQL, Relational Design)

### Question 1: What is the difference between a DBMS and an RDBMS, and what makes Oracle an RDBMS?
- **Concept Tested:** Relational database foundations.
- **Model Answer:**  
  "A DBMS is any software system that manages electronic data storage and retrieval, such as flat-file stores or key-value databases. An RDBMS is a specialized DBMS based on E.F. Codd's Relational Model, where data is organized into structured, two-dimensional tables (relations) comprising horizontal rows (tuples) and vertical columns (attributes). In an RDBMS, relationships between entities are mathematically enforced using Primary Keys and Foreign Keys, ensuring ACID transactional properties (Atomicity, Consistency, Isolation, Durability). Oracle AI Database 26ai Free is an RDBMS because it enforces relational constraints, supports SQL, executes concurrent transactions with multi-version concurrency control (MVCC), and maintains relational integrity across tables."

### Question 2: Explain the difference between a Primary Key, a Foreign Key, and a Unique Key using actual tables from `AURORA_APP`.
- **Concept Tested:** Relational keys and constraints.
- **Model Answer:**  
  "In `AURORA_APP`:
  - **Primary Key (PK):** Uniquely identifies every row in a table and cannot contain `NULL` values. In `APP_USERS`, `USER_ID` is the Primary Key.
  - **Foreign Key (FK):** Creates a referential link to a Primary Key in another table, preventing orphaned records. In `USER_DATA`, column `USER_ID` is a Foreign Key referencing `APP_USERS.USER_ID`.
  - **Unique Key (UK):** Guarantees that all non-null values in a column are distinct across the table. In `APP_USERS`, `EMAIL` has a Unique Key constraint (`UK_APP_USERS_EMAIL`) preventing duplicate account registrations."

### Question 3: What is a Check Constraint, and how is it used in the `LEGAL_HOLDS` table?
- **Concept Tested:** Domain integrity constraints.
- **Model Answer:**  
  "A Check Constraint is an integrity rule that validates data values before allowing an `INSERT` or `UPDATE` to commit. In `LEGAL_HOLDS`, constraint `CHK_HOLD_TARGET_ALIGNMENT` validates that the target columns align strictly with the declared `HOLD_SCOPE`:
  ```sql
  CHECK (
      (HOLD_SCOPE = 'USER_LEVEL'     AND CATEGORY_CODE IS NULL     AND DATA_ID IS NULL) OR
      (HOLD_SCOPE = 'CATEGORY_LEVEL' AND CATEGORY_CODE IS NOT NULL AND DATA_ID IS NULL) OR
      (HOLD_SCOPE = 'ITEM_SPECIFIC'  AND DATA_ID IS NOT NULL)
  )
  ```
  This prevents database corruption, ensuring an administrator cannot accidentally create a user-level hold that specifies a category, or an item-level hold without a data ID."

### Question 4: What is an Identity Column, and how is it defined in AURORA LEDGER tables?
- **Concept Tested:** Automatic sequence generation.
- **Model Answer:**  
  "An Identity Column is an automatic numeric sequence generator built directly into a table column, eliminating the need for standalone Oracle sequence objects and `BEFORE INSERT` triggers. In `01_tables.sql`, all eight tables define their primary keys using:
  ```sql
  USER_ID NUMBER GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH 1 INCREMENT BY 1)
  ```
  If an `INSERT` statement omits `USER_ID` or supplies `NULL`, the database kernel automatically generates the next sequential integer."

### Question 5: Why does `VW_DELETION_REQUEST_SUMMARY` use a `LEFT JOIN` on the items subquery instead of an `INNER JOIN`?
- **Concept Tested:** SQL JOIN mechanics and query correctness.
- **Model Answer:**  
  "In `database/views/01_reporting_views.sql`, `VW_DELETION_REQUEST_SUMMARY` joins `DELETION_REQUESTS` to an aggregated subquery on `DELETION_REQUEST_ITEMS`. If an `INNER JOIN` were used, any newly submitted deletion request that has not yet had items snapshotted would be completely omitted from the summary view. The `LEFT JOIN` guarantees that every request row is returned, and `NVL(stats.TOTAL_ITEMS, 0)` replaces missing child tallies with `0`."

---

## Tier 2: Intermediate Level (PL/SQL, JDBC, REST APIs, Security)

### Question 6: What is the architectural difference between a PL/SQL procedure, a function, and a package?
- **Concept Tested:** PL/SQL program unit structure.
- **Model Answer:**  
  "In PL/SQL:
  - A **Procedure** is an executable subprogram that performs actions (like `SUBMIT_REQUEST` or `EVALUATE_ITEMS`) and can return multiple values via `OUT` parameters.
  - A **Function** is an executable subprogram that computes and returns a single value via the `RETURN` keyword (like `IS_ITEM_ON_HOLD` returning `1` or `0`). Functions can be used inside SQL queries.
  - A **Package** is a container that groups related procedures, functions, variables, and exceptions together. It has two distinct parts: the **Specification** (the public interface contract) and the **Body** (the encapsulated private implementation)."

### Question 7: Explain the trigger `TRG_AUDIT_LOGS_IMMUTABLE` and why it raises error `ORA-20050`.
- **Concept Tested:** Active database triggers and immutability.
- **Model Answer:**  
  "In `database/triggers/01_audit_triggers.sql`, `TRG_AUDIT_LOGS_IMMUTABLE` is attached to `AUDIT_LOGS` as a `BEFORE UPDATE OR DELETE FOR EACH ROW` trigger. If any database session attempts to execute an `UPDATE` or `DELETE` statement, the trigger intercepts the command and calls:
  ```sql
  RAISE_APPLICATION_ERROR(-20050, 'Compliance Violation: AUDIT_LOGS is an append-only immutable ledger. Modification (UPDATE) and deletion (DELETE) are prohibited.');
  ```
  Error numbers between -20000 and -20999 are reserved for user-defined Oracle application errors. By throwing `ORA-20050`, Oracle immediately aborts the statement, ensuring append-only immutability at the storage engine level."

### Question 8: How does the Java backend manage Oracle JDBC connections, and how does it prevent resource leaks?
- **Concept Tested:** JDBC architecture and connection lifecycle.
- **Model Answer:**  
  "In `backend/src/com/aurora/ledger/db/ConnectionFactory.java`, connections are created using `DriverManager.getConnection(...)` targeted at `jdbc:oracle:thin:@localhost:1521/FREEPDB1`. The factory sets `DriverManager.setLoginTimeout(3)`, ensuring that if Oracle is stopped, connection attempts fail fast within 3 seconds. To prevent resource leaks, all DAOs use Java's `try-with-resources` construct:
  ```java
  try (Connection conn = ConnectionFactory.getConnection();
       PreparedStatement stmt = conn.prepareStatement(sql)) {
      // Execute query
  }
  ```
  When the block exits, the JVM automatically closes both the `PreparedStatement` and the `Connection`, preventing cursor and socket exhaustion."

### Question 9: What is Insecure Direct Object Reference (IDOR), and how does AURORA LEDGER prevent it?
- **Concept Tested:** Web application security and access control.
- **Model Answer:**  
  "IDOR occurs when an application exposes a reference to an internal resource (such as `/api/user/data?userId=5`) and fails to verify that the requesting user owns that resource, allowing an attacker to access other users' data by tampering with the parameter. AURORA LEDGER prevents IDOR in `UserPortalHandler.java`: the `/api/user/*` endpoints do not accept a `userId` from request parameters. Instead, the handler extracts the Bearer token from the `Authorization` header and looks up the authenticated user ID in server-side `SessionManager`. The user ID is derived strictly from the verified session token, making cross-user data tampering impossible."

### Question 10: How does `AuthMiddleware.java` implement Role-Based Access Control (RBAC)?
- **Concept Tested:** Authentication and authorization middleware.
- **Model Answer:**  
  "When an HTTP request arrives, `AuthMiddleware.java` inspects the request path:
  - If the path begins with `/api/auth/` or `/api/health`, it permits anonymous access.
  - If the path begins with `/api/user/`, it validates the Bearer token and ensures the user has role `USER` or `ADMIN`.
  - If the path begins with `/api/admin/`, it validates the token and strictly checks that `principal.getRole().equals('ADMIN')`. If a standard user attempts to access an admin endpoint, the middleware rejects the request with HTTP `403 Forbidden`."

---

## Tier 3: Advanced Level (Compliance Logic, Concurrency, Architecture)

### Question 11: Explain the complete Two-Gate compliance decision hierarchy executed by `PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS`.
- **Concept Tested:** Multi-gate compliance decision algorithms.
- **Model Answer:**  
  "When `EVALUATE_ITEMS` evaluates a snapshotted item (`P_DATA_ID`), it executes a strict two-gate hierarchy:
  - **Gate 1: Legal Hold Check:** Calls `IS_ITEM_ON_HOLD(P_DATA_ID)`. It checks if any active legal hold covers this user, category, or specific item. If found, the evaluation halts immediately. The item is marked **`RETAINED`** with a reason indicating an active judicial hold. The retention expiration date is ignored.
  - **Gate 2: Statutory Retention Check:** If no legal hold exists, it calls `IS_RETENTION_EXPIRED(P_DATA_ID)`, checking if $\text{ANCHOR\_DATE} \le \text{CURRENT\_TIMESTAMP} - \text{RETENTION\_DAYS}$. If expired, the item is marked **`APPROVED`**. If the retention period is still active, it is marked **`RETAINED`** pursuant to statutory law.
  - Every decision is committed to `DELETION_REQUEST_ITEMS`, and summary events are logged to `AUDIT_LOGS`."

### Question 12: Why does `SUBMIT_REQUEST` snapshot user records into `DELETION_REQUEST_ITEMS` instead of evaluating `USER_DATA` on the fly?
- **Concept Tested:** Snapshot isolation and point-in-time audit boundaries.
- **Model Answer:**  
  "`SUBMIT_REQUEST` snapshots references to all active records into `DELETION_REQUEST_ITEMS` at the exact moment of request creation. This provides **point-in-time snapshot isolation**: if a user generates new browsing telemetry or purchases an item *after* submitting their erasure request, those subsequent records are not part of the submitted request. Snapshotting freezes the scope of compliance review, creating an immutable, auditable boundary for legal evaluation."

### Question 13: What happens to a record during field-level soft-purging, and how does this protect relational integrity?
- **Concept Tested:** Non-destructive soft-purging vs. hard deletion.
- **Model Answer:**  
  "During live soft-purging, the engine executes:
  ```sql
  UPDATE USER_DATA
  SET DATA_VALUE = '[PURGED_RTBF_VERIFIED]',
      IS_PURGED  = 1,
      PURGED_AT  = CURRENT_TIMESTAMP
  WHERE DATA_ID = :1 AND IS_PURGED = 0;
  ```
  Sensitive PII in `DATA_VALUE` is permanently overwritten with the tombstone `[PURGED_RTBF_VERIFIED]`, and `IS_PURGED` is flagged. Because the physical row remains in the table with its primary key `DATA_ID` intact, all foreign key references in `DELETION_REQUEST_ITEMS`, `LEGAL_HOLDS`, and `AUDIT_LOGS` remain valid. This completely eliminates foreign key constraint violations while satisfying erasure requirements."

### Question 14: How does `PKG_AUDIT` handle transactions, and why does it avoid `PRAGMA AUTONOMOUS_TRANSACTION`?
- **Concept Tested:** Database transaction boundaries and audit atomicity.
- **Model Answer:**  
  "In `database/procedures/01_compliance_packages.sql`, `PKG_AUDIT.LOG_EVENT` executes standard `INSERT` statements within the caller's transaction boundary without swallowing exceptions. We intentionally avoided `PRAGMA AUTONOMOUS_TRANSACTION`: if an autonomous transaction were used and an audit insert failed (for instance, due to tablespace exhaustion), the autonomous transaction would fail silently or be rolled back independently while the main data mutation committed. By keeping logging within the main transaction boundary, if the audit log fails, the entire compliance operation fails, preventing un-audited compliance actions."

### Question 15: What did the database preservation audit verify, and why is "row-count invariance" more accurate than "100% DB hash match"?
- **Concept Tested:** Empirical testing terminology and baseline integrity.
- **Model Answer:**  
  "The database preservation audit (`backend/tests/DatabasePreservationAudit.java`) executed `SELECT COUNT(*)` queries across all 8 tables in `AURORA_APP` and all 7 tables in `CP_PROJECT`, and verified that `USER_DATA` had zero soft-purged values (`IS_PURGED = 0`) across all 18 records. Calling this 'Table Row-Count Invariance Verification' is scientifically accurate because the audit verified table row counts and targeted column states. Terminology like '100% DB Hash Match' is misleading because it implies low-level binary disk block hashing, whereas our audit verified relational row counts and column state preservation."

---

# Part 3 — Difficult Evaluator Questions (Architectural Trade-Offs & Rationale)

Evaluators frequently ask probing questions designed to test whether the student truly understands the architectural trade-offs of the system or merely memorized code. Below are twelve high-yield questions with rigorous engineering answers.

---

### Question 1: Why did you choose Oracle AI Database 26ai Free instead of PostgreSQL or MySQL?
- **Model Answer:**  
  "We selected Oracle AI Database 26ai Free for four decisive engineering reasons:
  1. **Enterprise Compliance Heritage:** Oracle is the established standard in regulated enterprise industries (banking, healthcare, corporate ERP), where compliance engines are most urgently required.
  2. **Superior Procedural Packaging (PL/SQL):** Oracle provides modular package specifications and bodies, allowing clean public/private API boundaries inside the database kernel. PostgreSQL functions lack formal package encapsulation unless external extensions are installed.
  3. **Pluggable Database (PDB) Multitenancy:** Oracle's multitenant container architecture (`FREEPDB1`) allowed us to demonstrate strict schema isolation alongside external legacy schemas (`CP_PROJECT`) on the same instance.
  4. **Active Database Security:** Oracle provides robust trigger execution semantics and custom application error code ranges (`-20000` to `-20999`), enabling kernel-level enforcement of audit immutability via `ORA-20050`."

---

### Question 2: Why implement compliance logic in PL/SQL stored packages rather than in Java application microservices?
- **Model Answer:**  
  "In enterprise data governance, compliance rules cannot be trusted to external application layers.
  - **Unbypassable Authority:** If compliance checks reside only in a Java service, an administrator or developer connecting via SQL*Plus or DBeaver could execute unauthorized updates or bypass legal holds. By embedding rules in PL/SQL stored packages, the database kernel itself enforces the rules regardless of which client connects.
  - **Single Round-Trip Performance:** A single call to `PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS` evaluates hundreds of records internally within microseconds. Doing this in Java would require dozens of round-trip network queries, causing latency and locking overhead.
  - **Atomic Transaction Boundaries:** PL/SQL executes within native database transactional blocks, guaranteeing that evaluation state transitions and audit logging commit or rollback together."

---

### Question 3: Why did you build the backend using Java 11 JDBC rather than Spring Boot?
- **Model Answer:**  
  "We intentionally chose Java 11 Standard Edition (`com.sun.net.httpserver.HttpServer`) to demonstrate fundamental software engineering principles without third-party framework magic.
  - **Zero Dependency Bloat:** Spring Boot introduces over 40 megabytes of JAR dependencies, dozens of transitively imported libraries, and constant security vulnerabilities (CVEs) in servlet containers.
  - **Blazing Fast Startup:** Our zero-framework server boots in under 200 milliseconds, compared to 8–15 seconds for Spring Boot.
  - **Total Control & Transparency:** Using raw `com.sun.net.httpserver` and JDBC `PreparedStatement` forced us to write explicit routing, connection handling, and parameter binding. Evaluators can inspect every line of code without hidden ORM abstractions."

---

### Question 4: Why use the Data Access Object (DAO) pattern instead of an ORM like Hibernate or JPA?
- **Model Answer:**  
  "Object-Relational Mapping (ORM) frameworks like Hibernate create serious problems in compliance systems:
  - **The Object-Relational Impedance Mismatch:** ORMs attempt to map relational tables to Java objects. In a compliance engine, we do not want objects cached in Java memory; we want the Oracle database kernel to manage relational state.
  - **Hidden Query Hazards:** Hibernate frequently introduces hidden 'n+1 query problems' and unexpected lazy-loading database calls.
  - **Explicit SQL Control:** The DAO pattern (`UserDao`, `UserPortalDao`, `AdminPortalDao`) cleanly separates persistence from routing, while ensuring every single SQL query uses explicit bind variables (`?`), guaranteeing optimal execution plans and preventing SQL injection."

---

### Question 5: How are legal holds fundamentally different from statutory retention rules?
- **Model Answer:**  
  "They originate from completely different legal requirements and have opposing operational lifecycles:
  - **Statutory Retention Rules** represent proactive, routine corporate policies derived from tax laws or commercial regulations. They have a predictable expiration duration (e.g., 3 days for wishlists, 730 days for invoices). Once that duration expires, the data becomes eligible for deletion.
  - **Legal Holds** are reactive, extraordinary preservation notices issued by judicial courts, regulatory auditors, or litigation counsel. They freeze data indefinitely until an explicit legal release is issued.
  - **Hierarchy:** Legal holds strictly override retention rules. Even if a record is 10 years past its statutory retention date, an active legal hold legally forbids its erasure."

---

### Question 6: What actually happens when an item is marked `RETAINED`? Is it moved or deleted?
- **Model Answer:**  
  "When an item is marked `RETAINED`, **it is neither moved nor deleted**.
  - In `DELETION_REQUEST_ITEMS`, its status is updated to `'RETAINED'` and the specific legal justification is recorded in `DECISION_REASON` (for example, 'Statutory retention active: Commercial Code §257' or 'Legal Hold Active: Tax Audit').
  - In `USER_DATA`, the row remains active with `IS_PURGED = 0`, and the original data payload remains intact so business operations can continue.
  - In `AUDIT_LOGS`, an entry records that the item was evaluated and retained. This gives the user and regulators complete transparency as to why the item was preserved."

---

### Question 7: What does a 'Dry-Run' mean, and what is the technical difference between dry-run and live processing?
- **Model Answer:**  
  "A dry-run is a non-destructive simulation mode.
  - When the admin calls `POST /api/admin/requests/{id}/process` with `{"dryRun": true}`, the backend invokes `PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING` with `P_DRY_RUN = 'TRUE'`.
  - The engine checks item statuses, calculates simulation statistics, logs a `DRY_RUN_PROCESSED` event in `AUDIT_LOGS`, and transitions the request to `PROCESSING`.
  - Crucially, **`USER_DATA` is 100% untouched**; `IS_PURGED` remains `0`.
  - In Live Processing (`{"dryRun": false}`), the engine executes an `UPDATE` on `USER_DATA`, overwriting approved PII with `[PURGED_RTBF_VERIFIED]`, setting `IS_PURGED = 1`, transitioning items to `PURGED`, and setting the request to `COMPLETED`."

---

### Question 8: How does the system prevent unauthorized users from viewing or deleting another user’s personal data?
- **Model Answer:**  
  "Through two independent layers of security:
  1. **Role-Based Access Control (`AuthMiddleware.java`):** Anonymous users cannot reach `/api/user/*` or `/api/admin/*` endpoints without a valid 64-character hex Bearer token. Standard users cannot reach `/api/admin/*` endpoints (returns HTTP 403).
  2. **Anti-IDOR Token Derivation (`UserPortalHandler.java`):** When a user requests their data footprint or submits a deletion request, the handler never accepts a `userId` from the URL or JSON body. The handler extracts the Bearer token, asks server-side `SessionManager` which user owns that token, and queries Oracle using that verified ID. User A cannot view or delete User B's records by tampering with request parameters."

---

### Question 9: How is audit log immutability enforced, and can a database administrator tamper with it?
- **Model Answer:**  
  "Immutability is enforced at the database storage engine layer by trigger `TRG_AUDIT_LOGS_IMMUTABLE`.
  - The trigger fires `BEFORE UPDATE OR DELETE ON AUDIT_LOGS FOR EACH ROW` and immediately calls `RAISE_APPLICATION_ERROR(-20050, 'Compliance Violation: AUDIT_LOGS is an append-only immutable ledger...')`.
  - Even if a DBA connects via SQL*Plus or an admin tool and executes `DELETE FROM AUDIT_LOGS;` or `UPDATE AUDIT_LOGS SET ...`, Oracle halts execution and throws `ORA-20050`.
  - Only append-only `INSERT` statements are permitted. Modifying the table would require dropping or disabling the trigger, an action that is captured by Oracle database system event triggers and DBA audit trails."

---

### Question 10: What are the current limitations of your implemented architecture?
- **Model Answer:**  
  "We recognize three specific academic and technical boundaries:
  1. **Direct Connection Management:** Currently, `ConnectionFactory` creates a direct `DriverManager` connection per request with a 3-second timeout and `try-with-resources`. Under thousands of concurrent requests, enterprise connection pooling (HikariCP / Oracle UCP) would be required.
  2. **Single-Node Relational Storage:** The system currently runs within a single pluggable database (`FREEPDB1`). It does not yet support distributed multi-tenant sharding across geographic jurisdictions.
  3. **Relational Scope:** The engine currently evaluates structured relational data in Oracle. It does not scan unstructured objects (like scanned PDFs or audio files) stored in cloud buckets (S3 / GCS)."

---

### Question 11: What concrete improvements would you implement in a production enterprise deployment?
- **Model Answer:**  
  "As detailed in Slide 14 of our presentation, we have defined four concrete future enhancements:
  1. **Connection Pooling:** Integrate HikariCP or Oracle Universal Connection Pool to maintain a warm pool of database sockets.
  2. **Cryptographic Compliance Receipts:** Implement Merkle-tree hashing and Zero-Knowledge Proofs (ZKPs) so the engine can generate a verifiable cryptographic proof of erasure for regulators without exposing underlying PII.
  3. **Geographic Sharding:** Partition data tables across localized regional database nodes (e.g. EU node, US node) to satisfy national data sovereignty regulations.
  4. **Unstructured Data Pipeline Connectors:** Extend `PKG_COMPLIANCE_ENGINE` using webhooks to trigger erasure in external cloud object stores (AWS S3, GCP Cloud Storage)."

---

### Question 12: What does your capstone project actually demonstrate about GDPR Article 17?
- **Model Answer:**  
  "Our project demonstrates that GDPR Article 17 cannot be treated as a simple 'delete button'. In enterprise architectures, privacy compliance is an algorithmic balancing act between consumer erasure rights and statutory legal preservation.
  - We prove that a relational database can achieve this balance through **granular line-item evaluations**, separating ephemeral marketing data from legally mandated tax records.
  - We prove that non-destructive soft-purging (`[PURGED_RTBF_VERIFIED]`) satisfies data erasure requirements while preserving historical relational database referential integrity.
  - We explicitly clarify that AURORA LEDGER is an academic engineering reference architecture, not an accredited legal advisory tool."

---

# Part 4 — Controlled Live Demonstration Guide & Safety Checklist

When presenting before an examination committee, live software demonstrations can fail if an untested or destructive workflow is executed. Follow this exact sequence to ensure a flawless demonstration while preserving baseline demonstration data.

---

## 4.1 Safe Demonstration Protocol

> [!CAUTION]
> **STRICT SAFETY RULE FOR DEMONSTRATIONS:**  
> **DO NOT execute a Live Soft-Purge (`dryRun: false`) during your presentation!**  
> Running live soft-purges will permanently alter `USER_DATA` and mark demonstration records as purged, destroying your baseline for subsequent viva questions. Always demonstrate the **Dry-Run Simulation (`dryRun: true`)**, which demonstrates the complete compliance workflow while keeping all records intact.

---

## 4.2 Step-by-Step Demonstration Checklist

### Step 1: Pre-Flight Verification (Before Examiners Arrive)
- [ ] Open PowerShell and verify Oracle listener: `lsnrctl status`. Confirm `FREEPDB1` is registered.
- [ ] Start Java backend: `powershell -ExecutionPolicy Bypass -File backend\start_backend.ps1`.
- [ ] Verify health endpoint: Open `http://127.0.0.1:8080/api/health`. Confirm `{"status":"UP","database":"CONNECTED"}`.
- [ ] Start frontend static server: In a second terminal, run `node frontend/server.js`. Confirm port 3000.
- [ ] Open web browser at `http://127.0.0.1:3000/index.html`.

### Step 2: Application Hub Demonstration
- [ ] Show examiners the Application Hub (`http://127.0.0.1:3000/index.html`).
- [ ] Point out the system status pills (Backend: Port 8080 Connected; Frontend: Port 3000 Active).
- [ ] Explain the dual-portal architecture: End-User Privacy Portal vs. Compliance Admin Console.

### Step 3: End-User Privacy Portal (Evan Mixed Workflow)
- [ ] Click "Launch User Privacy Portal" (`http://127.0.0.1:3000/user-portal/index.html`).
- [ ] Log in with synthetic consumer persona:
  - **Email:** `evan.mixed@test.local`
  - **Password:** `User@123`
- [ ] **Demonstrate Personal Data Footprint:**
  - Show the 6 records displayed in the data footprint table.
  - Explain the categories: Browsing, Search, Wishlist, Phone, Address, Purchase Invoice.
  - Point out that all records show status `ACTIVE` and `IS_PURGED = 0`.
- [ ] **Demonstrate Retention Countdown Timers:**
  - Show that Wishlist (3 days) and Browsing (10 days) have expired.
  - Show that Phone (365 days) and Purchase History (730 days) are active.
- [ ] **Demonstrate Existing Erasure Request (Request #1):**
  - Scroll to "My Deletion Requests".
  - Show Request #1 in status **`PROCESSING`**.
  - Click to expand Request #1 line items: point out that 3 items are `APPROVED` (Browsing, Search, Wishlist) and 3 items are `RETAINED` (Phone, Address, Purchase Invoice).
  - Emphasize to examiners: *"Notice that the consumer has complete visibility into why their phone number and invoice were retained under statutory law."*

### Step 4: Compliance Officer Admin Console Workflow
- [ ] Open a new browser tab or log out, and navigate to `http://127.0.0.1:3000/admin-panel/index.html`.
- [ ] Log in with synthetic compliance administrator:
  - **Email:** `marcus.vance@aurora.local`
  - **Password:** `Admin@123`
- [ ] **Demonstrate Enterprise KPI Cards:**
  - Point out real-time metrics: Total Users (10), Personal Records (18), Active Legal Holds (6), Pending/Processing Requests (2).
- [ ] **Demonstrate Request Queue:**
  - Show Request #1 for Evan Mixed. Point out status `PROCESSING`.
  - Click "Inspect Request #1": show the line-item review table with decisions and statutory justifications.
- [ ] **Demonstrate Safe Dry-Run Simulation:**
  - Click the **"Simulate Dry-Run"** button.
  - Show examiners the simulated preview modal: 3 items eligible for purge, 3 items protected.
  - Emphasize: *"This allows compliance officers to verify legal impact without modifying personal records."*
  - **Stop here:** Close the modal. Do not confirm live purge.
- [ ] **Demonstrate Statutory Retention Policy Manager:**
  - Click the "Retention Rules" navigation tab.
  - Show the 9 categories, active retention days (e.g. `WISHLIST` = 3 days, `PURCHASE_HISTORY` = 730 days), and legal bases.
- [ ] **Demonstrate Legal Hold Registry:**
  - Click the "Legal Holds" navigation tab.
  - Show active holds: Point out the User-Level hold on Charlie Disputed and the Category-Level tax audit hold on Evan Mixed's purchase history.
- [ ] **Demonstrate Immutable Audit Log Explorer:**
  - Click the "Audit Logs" navigation tab.
  - Show the live streaming table reading from `VW_COMPLIANCE_AUDIT_TRAIL`.
  - Point out recent actions: `REQUEST_RECEIVED`, `ITEMS_EVALUATED`, `HOLD_DETECTED`, `DRY_RUN_PROCESSED`.
  - Explain trigger `TRG_AUDIT_LOGS_IMMUTABLE` enforcing `ORA-20050`.

### Step 5: Backend Health & System Invariance Proof
- [ ] Open a browser tab to `http://127.0.0.1:8080/api/health`.
- [ ] Show JSON response: `{"status":"UP","database":"CONNECTED"}`.
- [ ] Conclude demonstration: *"As verified, the entire multi-tier stack is active, responsive, and preserved without data drift."*

---

# Part 5 — Common Presentation Pitfalls & Final Readiness Assessment

---

## 5.1 Top 10 Common Presentation & Viva Mistakes to Avoid

1. **Mistake 1: Claiming GDPR Legal Certification**  
   *Why it's bad:* External examiners will challenge you on ISO/IEC 27701 privacy certifications and accredited legal audits.  
   *Correct Approach:* State clearly that AURORA LEDGER is an **academic engineering reference architecture** modeling technical compliance mechanisms under GDPR Article 17.
2. **Mistake 2: Claiming the System Performs Hard Deletion (`DELETE`)**  
   *Why it's bad:* Hard deletes break foreign keys and destroy audit trails.  
   *Correct Approach:* State that the system performs **field-level soft-purging**, replacing PII with `[PURGED_RTBF_VERIFIED]` and flagging `IS_PURGED = 1` while preserving relational rows.
3. **Mistake 3: Saying the Backend Uses Spring Boot or Tomcat**  
   *Why it's bad:* Evaluators who inspect your code will see you imported neither.  
   *Correct Approach:* Emphasize the **Zero-Framework Architecture** using Java 11's built-in `com.sun.net.httpserver.HttpServer`.
4. **Mistake 4: Claiming the Frontend Uses React, Angular, or Vue**  
   *Why it's bad:* Evaluators can view page source and see plain HTML5 and Vanilla JavaScript.  
   *Correct Approach:* Proudly highlight **Vanilla Web Standards** with zero build steps or npm runtime dependencies.
5. **Mistake 5: Stating Contradictory Endpoint Counts ("20 + 7 = 25")**  
   *Why it's bad:* Mathematical contradictions damage technical credibility.  
   *Correct Approach:* State **18 canonical endpoint specifications + 7 convenience aliases = 25 total handled routes** (Task 3B Table 2.1).
6. **Mistake 6: Summing Backend (195), Frontend (68), and Smoke (39) Tests Together**  
   *Why it's bad:* Adding unit assertions to browser scenarios and operational checks is scientifically meaningless.  
   *Correct Approach:* Keep them separate: 195 backend assertions across 4 suites, 68 frontend assertions across 17 browser scenarios, and 39 operational checks.
7. **Mistake 7: Saying "100% DB Hash Match"**  
   *Why it's bad:* Implies binary tablespace disk hashing.  
   *Correct Approach:* Use **Table Row-Count Invariance Verification** and **Target Column Data Preservation** (`IS_PURGED = 0`).
8. **Mistake 8: Claiming Live Soft-Purge Was Executed During Testing**  
   *Why it's bad:* Contradicts database records where Request #1 is in `PROCESSING` status.  
   *Correct Approach:* Explain that Request #1 was evaluated and processed in dry-run simulation mode to preserve baseline records for viva defense.
9. **Mistake 9: Forgetting Trigger Error Code `ORA-20050`**  
   *Why it's bad:* Examiners will ask for the exact error code thrown when attempting to alter `AUDIT_LOGS`.  
   *Correct Approach:* Confidently state **`ORA-20050`** raised by `TRG_AUDIT_LOGS_IMMUTABLE`.
10. **Mistake 10: Claiming Proposed Future Features Are Currently Implemented**  
    *Why it's bad:* If an examiner asks to see connection pooling or zero-knowledge proofs in your code, you will be caught.  
    *Correct Approach:* Explicitly classify HikariCP connection pooling, ZKPs, sharding, and cloud storage scanning as **Proposed Future Scope (Slide 14)**.

---

## 5.2 Final Candidate Readiness Checklist

Print or review this checklist on the morning of your capstone defense:

### Mental & Conceptual Readiness
- [ ] I can explain the conflict between GDPR Article 17 and statutory tax retention in under 60 seconds.
- [ ] I can list all 8 core tables from memory and explain why `USER_DATA` and `DELETION_REQUEST_ITEMS` are separate.
- [ ] I can explain the Two-Gate Decision Hierarchy (Gate 1 Legal Holds $\rightarrow$ Gate 2 Statutory Retention).
- [ ] I know why trigger `TRG_AUDIT_LOGS_IMMUTABLE` throws `ORA-20050` on update or delete.
- [ ] I know that our REST API has 18 canonical endpoints and 7 convenience aliases (25 total handled).
- [ ] I can explain Anti-IDOR protection and why `/api/user/data` derives user identity from session tokens.
- [ ] I can explain why Request #1 has 3 approved items and 3 retained items, and is in `PROCESSING` status.
- [ ] I know our exact test counts: 195 backend assertions, 68 frontend assertions, 39 smoke checks.

### Hardware & Software Environment Readiness
- [ ] Laptop charger plugged in; screen sleep/lock timeout set to "Never".
- [ ] Oracle 26ai Free service running (`FREEPDB1` open read-write).
- [ ] Java 11 configured on PATH (`java -version` returns 11).
- [ ] Node.js configured on PATH (`node -v` returns v18+).
- [ ] PowerShell terminal 1: Java backend running on port 8080 (`backend/start_backend.ps1`).
- [ ] PowerShell terminal 2: Frontend server running on port 3000 (`node frontend/server.js`).
- [ ] Chrome browser open with tabs pre-loaded:
  1. Application Hub (`http://127.0.0.1:3000/index.html`)
  2. Health Check (`http://127.0.0.1:8080/api/health`)
  3. Presentation Deck (`AURORA_LEDGER_Final_Presentation.pptx` in PowerPoint Presenter View)
- [ ] Demo credentials written down:
  - Consumer: `evan.mixed@test.local` / `User@123`
  - Admin: `marcus.vance@aurora.local` / `Admin@123`

---
*End of AURORA LEDGER Presentation & Viva Defense Rehearsal Guide.*
