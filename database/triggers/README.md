# AURORA LEDGER — DATABASE TRIGGERS
## Automated Right to Be Forgotten Compliance Engine

This directory contains triggers enforcing audit immutability and automatic journal tracking.

### Modules

1. [**`01_audit_triggers.sql`**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/triggers/01_audit_triggers.sql)
   - **`TRG_AUDIT_LOGS_IMMUTABLE`**: Before `UPDATE` or `DELETE` trigger on `AUDIT_LOGS` raising `ORA-20050` to guarantee append-only ledger security.
   - **`TRG_RETENTION_RULES_AUDIT`**: After `INSERT`, `UPDATE`, or `DELETE` trigger on `RETENTION_RULES` logging policy changes automatically.
   - **`TRG_LEGAL_HOLDS_AUDIT`**: After `INSERT` or `UPDATE` trigger on `LEGAL_HOLDS` logging creation and release state transitions automatically.
