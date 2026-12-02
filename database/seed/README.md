# AURORA LEDGER — SYNTHETIC SEED DATA
## Automated Right to Be Forgotten Compliance Engine

This directory contains synthetic dataset scripts providing clean, realistic, and legally unencumbered data for testing and demonstration.

### Modules

1. [**`01_synthetic_seed_data.sql`**](file:///C:/Users/LENOVO/Documents/CPs/Complete-Project/database/seed/01_synthetic_seed_data.sql)
   - **Personas**: 10 synthetic user accounts (2 Privacy Officers / Admins and 8 Consumer Subjects) with SHA-256 salted password hashes.
   - **Data Categories**: 9 normalized privacy categories across standard, sensitive, and confidential classifications.
   - **Retention Policies**: 9 statutory retention rules mapping to specific legal bases (e.g. Tax Code, GDPR Recital, Telecom Law).
   - **Personal Records**: 25+ realistic personal data records across users with varying anchor dates.
   - **Legal Holds**: 3 targeted holds demonstrating all 3 scopes (`USER_LEVEL`, `CATEGORY_LEVEL`, `ITEM_SPECIFIC`).
   - **Demo Request**: 1 pre-staged multi-item deletion request demonstrating mixed decisions (some approved/purged, some retained due to hold, some retained due to active statutory retention).
