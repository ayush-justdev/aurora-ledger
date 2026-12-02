# AURORA LEDGER — DATABASE VIEWS
## Automated Right to Be Forgotten Compliance Engine

This directory contains reporting and governance views designed to serve the administrative dashboard, compliance audits, and REST API reporting endpoints.

### Modules

1. [**`01_reporting_views.sql`**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/views/01_reporting_views.sql)
   - **`VW_COMPLIANCE_AUDIT_TRAIL`**: Human-readable audit log joining actor and affected user identities.
   - **`VW_DELETION_REQUEST_SUMMARY`**: Master deletion request summary with itemized counts (total, pending, approved, retained, purged).
   - **`VW_ITEM_DECISION_REPORT`**: Granular decision report displaying retention rules, hold statuses, and soft-purge flags.
   - **`VW_LEGAL_HOLDS_ACTIVE`**: Filtered view displaying only active legal holds with creator details.
   - **`VW_USER_DATA_SUMMARY`**: Summary of personal records per user and category with active vs purged metrics.
   - **`VW_ACTIVE_RETENTION_POLICIES`**: Catalogue of active retention durations and legal justifications.
