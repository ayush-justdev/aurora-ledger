# AURORA LEDGER — DATABASE SCHEMA (DDL)
## Automated Right to Be Forgotten Compliance Engine

This directory contains the core DDL scripts defining the fresh, normalized schema for AURORA LEDGER in Oracle AI Database 26ai Free (`FREEPDB1`).

### Deployment Scripts (Execution Order)

1. [**`00_create_schema.sql`**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/schema/00_create_schema.sql)
   - Must be executed by a DBA account (e.g., `SYSTEM` or `SYSDBA`).
   - Creates the application user `AURORA_APP`.
   - Grants standard privileges (`CREATE SESSION`, `CREATE TABLE`, `CREATE VIEW`, `CREATE PROCEDURE`, `CREATE TRIGGER`, `CREATE SEQUENCE`).
   - Assigns unlimited quota on the `USERS` tablespace.

2. [**`01_tables.sql`**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/schema/01_tables.sql)
   - Connect as `AURORA_APP`.
   - Creates the 8 core relational tables with identity columns:
     - `APP_USERS`
     - `DATA_CATEGORIES`
     - `USER_DATA`
     - `RETENTION_RULES`
     - `LEGAL_HOLDS`
     - `DELETION_REQUESTS`
     - `DELETION_REQUEST_ITEMS`
     - `AUDIT_LOGS`

3. [**`02_constraints.sql`**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/schema/02_constraints.sql)
   - Connect as `AURORA_APP`.
   - Adds named Primary Keys, Unique Keys, Check Constraints, and Foreign Key constraints.
   - Enforces domain constraints and the 3-tier legal hold scope alignment.

4. [**`03_indexes.sql`**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/schema/03_indexes.sql)
   - Connect as `AURORA_APP`.
   - Adds explicit performance B-Tree indexes on all foreign key columns and critical compliance query access paths.
