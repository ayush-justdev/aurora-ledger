-- ====================================================================
-- AURORA LEDGER: SYNTHETIC TEST SEED DATASET
-- Project: Automated Right to Be Forgotten Compliance Engine
-- Schema:  AURORA_APP (Oracle AI Database 26ai Free)
-- File:    database/seed/01_synthetic_seed_data.sql
-- Purpose: Populates 10 synthetic personas and realistic personal data
--          records across 9 categories. Contains ZERO real personal data.
-- ====================================================================

SET DEFINE OFF;
SET FEEDBACK ON;

-- ====================================================================
-- 1. SEED DATA CATEGORIES (9 Standardized Categories)
-- ====================================================================
INSERT INTO DATA_CATEGORIES (CATEGORY_CODE, CATEGORY_NAME, DESCRIPTION, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, IS_ACTIVE)
VALUES ('PHONE', 'Telephone Number', 'User primary voice/SMS contact number', 'SENSITIVE', 365, 1);

INSERT INTO DATA_CATEGORIES (CATEGORY_CODE, CATEGORY_NAME, DESCRIPTION, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, IS_ACTIVE)
VALUES ('ADDRESS', 'Physical Postal Address', 'Residential shipping/billing address', 'SENSITIVE', 365, 1);

INSERT INTO DATA_CATEGORIES (CATEGORY_CODE, CATEGORY_NAME, DESCRIPTION, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, IS_ACTIVE)
VALUES ('DATE_OF_BIRTH', 'Date of Birth', 'Age verification and identity parameter', 'SENSITIVE', 365, 1);

INSERT INTO DATA_CATEGORIES (CATEGORY_CODE, CATEGORY_NAME, DESCRIPTION, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, IS_ACTIVE)
VALUES ('PURCHASE_HISTORY', 'Commercial Invoicing & Orders', 'Billing, transaction logs, and receipts', 'CONFIDENTIAL', 730, 1);

INSERT INTO DATA_CATEGORIES (CATEGORY_CODE, CATEGORY_NAME, DESCRIPTION, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, IS_ACTIVE)
VALUES ('BROWSING_HISTORY', 'Web Page Activity Logs', 'Telemetry of page visits, clicks, and navigation', 'STANDARD', 10, 1);

INSERT INTO DATA_CATEGORIES (CATEGORY_CODE, CATEGORY_NAME, DESCRIPTION, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, IS_ACTIVE)
VALUES ('SEARCH_HISTORY', 'In-App Query Records', 'Keywords searched inside the application portal', 'STANDARD', 10, 1);

INSERT INTO DATA_CATEGORIES (CATEGORY_CODE, CATEGORY_NAME, DESCRIPTION, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, IS_ACTIVE)
VALUES ('WISHLIST', 'Saved Consumer Favourites', 'User bookmarked items for potential future purchase', 'STANDARD', 3, 1);

INSERT INTO DATA_CATEGORIES (CATEGORY_CODE, CATEGORY_NAME, DESCRIPTION, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, IS_ACTIVE)
VALUES ('SESSION_HISTORY', 'Authentication & IP Sessions', 'Audit logs of user login timestamps and client IP', 'STANDARD', 30, 1);

INSERT INTO DATA_CATEGORIES (CATEGORY_CODE, CATEGORY_NAME, DESCRIPTION, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, IS_ACTIVE)
VALUES ('NOTIFICATION_PREFERENCES', 'Messaging Settings', 'Opt-in preferences for marketing and security alerts', 'STANDARD', 90, 1);


-- ====================================================================
-- 2. SEED APPLICATION USERS (10 Synthetic Personas)
-- Passwords formatted for synthetic test purposes.
-- Users 1-8:  Test password digest (Salt: a1b2c3d4e5f60718293a4b5c6d7e8f90)
-- Admins 9-10: Test admin digest (Salt: a1b2c3d4e5f60718293a4b5c6d7e8f90)
-- Note: Java backend should use PBKDF2WithHmacSHA256 for live authentication.
-- ====================================================================
-- User 1: 100% Eligible (Ephemeral data only)
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (1, 'Abhishek Jadhav', 'abhishek.jadhav@test.local', 'USER', '324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'ACTIVE');

-- User 2: 100% Retained (Active long-term retention)
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (2, 'Nilesh Sanap', 'nilesh.sanap@test.local', 'USER', '324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'ACTIVE');

-- User 3: Legal Hold Frozen (Litigation hold overrides retention)
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (3, 'Alijba Pathan', 'alijba.pathan@test.local', 'USER', '324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'ACTIVE');

-- User 4: Commercial Invoices (730-day tax rule)
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (4, 'Anushka Tambe', 'anushka.tambe@test.local', 'USER', '324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'ACTIVE');

-- User 5: Mixed Eligibility (Partial deletion test case)
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (5, 'Rajwardhan Patil', 'rajwardhan.patil@test.local', 'USER', '324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'ACTIVE');

-- User 6: Inactive Account (Tests submission gate)
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (6, 'Ankush Ikke', 'ankush.ikke@test.local', 'USER', '324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'SUSPENDED');

-- User 7: Multiple Overlapping Holds
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (7, 'Vedant Joshi', 'vedant.joshi@test.local', 'USER', '324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'ACTIVE');

-- User 8: Released Hold Scenario
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (8, 'Pranav Gothwal', 'pranav.gothwal@test.local', 'USER', '324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'ACTIVE');

-- User 9: Compliance Officer 1 (Admin)
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (9, 'AYUSH THAKUR', 'ayush.thakur@aurora.local', 'ADMIN', 'fd72ccc64a40e0837f525d381c86c51d3cb67e748eb2b574c2de95cfd362bd69', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'ACTIVE');

-- User 10: Compliance Officer 2 (Admin)
INSERT INTO APP_USERS (USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS)
VALUES (10, 'SRUSHTI VARADE', 'srushti.varade@aurora.local', 'ADMIN', 'fd72ccc64a40e0837f525d381c86c51d3cb67e748eb2b574c2de95cfd362bd69', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'ACTIVE');


-- ====================================================================
-- 3. SEED RETENTION RULES (9 Statutory Rules Linked to Categories)
-- ====================================================================
INSERT INTO RETENTION_RULES (RULE_ID, CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY)
VALUES (1, 'PHONE', 365, 'Preserve customer contact number for 1 year after registration', 'Customer Relationship & Service Delivery', 'Direct contact maintenance', 1, 9);

INSERT INTO RETENTION_RULES (RULE_ID, CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY)
VALUES (2, 'ADDRESS', 365, 'Preserve shipping address for 1 year for fulfillment verification', 'Fulfillment & Warranty Verification', 'Physical dispatch audit', 1, 9);

INSERT INTO RETENTION_RULES (RULE_ID, CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY)
VALUES (3, 'DATE_OF_BIRTH', 365, 'Preserve birthdate for 1 year for age verification audit', 'Statutory Age Verification', 'Minor protection compliance', 1, 9);

INSERT INTO RETENTION_RULES (RULE_ID, CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY)
VALUES (4, 'PURCHASE_HISTORY', 730, 'Mandatory 2-year tax and commercial transaction retention', 'Statutory Commercial Code & Tax Law', 'Tax inspection & financial audit', 1, 9);

INSERT INTO RETENTION_RULES (RULE_ID, CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY)
VALUES (5, 'BROWSING_HISTORY', 10, 'Ephemeral web telemetry purged after 10 days', 'GDPR Recital 39 (Data Minimization)', 'Website performance analytics', 1, 9);

INSERT INTO RETENTION_RULES (RULE_ID, CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY)
VALUES (6, 'SEARCH_HISTORY', 10, 'Search query logs purged after 10 days', 'GDPR Recital 39 (Data Minimization)', 'Search relevancy tuning', 1, 9);

INSERT INTO RETENTION_RULES (RULE_ID, CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY)
VALUES (7, 'WISHLIST', 3, 'Bookmarked favorites purged after 3 days of abandonment', 'Consent-based Marketing Policy', 'Temporary shopping cart preservation', 1, 9);

INSERT INTO RETENTION_RULES (RULE_ID, CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY)
VALUES (8, 'SESSION_HISTORY', 30, 'Authentication IP session records preserved for 30 days', 'Information Security & Fraud Monitoring', 'Cybersecurity incident investigation', 1, 9);

INSERT INTO RETENTION_RULES (RULE_ID, CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY)
VALUES (9, 'NOTIFICATION_PREFERENCES', 90, 'Notification delivery logs preserved for 90 days', 'Communication Audit Standard', 'Dispatch delivery confirmation', 1, 9);


-- ====================================================================
-- 4. SEED USER PERSONAL DATA (Targeted Testing Records)
-- Dates configured with deliberate anchor timestamps.
-- Explicit DATA_ID ensures deterministic primary/foreign keys.
-- ====================================================================

-- User 1 (Alice): All records created 25 days ago -> Past 10-day & 3-day retention -> 100% ELIGIBLE
INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (1, 1, 'BROWSING_HISTORY', 'Visited Product Page #404 (Wireless Keyboard)', CURRENT_TIMESTAMP - INTERVAL '25' DAY, CURRENT_TIMESTAMP - INTERVAL '25' DAY, 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (2, 1, 'SEARCH_HISTORY', 'Searched for "mechanical keyboard quiet"', CURRENT_TIMESTAMP - INTERVAL '25' DAY, CURRENT_TIMESTAMP - INTERVAL '25' DAY, 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (3, 1, 'WISHLIST', 'Saved item: USB-C Fast Charger 65W', CURRENT_TIMESTAMP - INTERVAL '20' DAY, CURRENT_TIMESTAMP - INTERVAL '20' DAY, 0);


-- User 2 (Bob): Records created 15 days ago -> Within 365-day retention -> 100% RETAINED
INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (4, 2, 'PHONE', '+1-555-0102', CURRENT_TIMESTAMP - INTERVAL '15' DAY, CURRENT_TIMESTAMP - INTERVAL '15' DAY, 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (5, 2, 'ADDRESS', '742 Evergreen Terrace, Springfield', CURRENT_TIMESTAMP - INTERVAL '15' DAY, CURRENT_TIMESTAMP - INTERVAL '15' DAY, 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (6, 2, 'DATE_OF_BIRTH', '1992-08-14', CURRENT_TIMESTAMP - INTERVAL '15' DAY, CURRENT_TIMESTAMP - INTERVAL '15' DAY, 0);


-- User 3 (Charlie): Expired browsing records (25 days old) BUT under active legal hold -> RETAINED BY HOLD
INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (7, 3, 'BROWSING_HISTORY', 'Visited Dispute Forum #12', CURRENT_TIMESTAMP - INTERVAL '25' DAY, CURRENT_TIMESTAMP - INTERVAL '25' DAY, 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (8, 3, 'SEARCH_HISTORY', 'Searched for "warranty refund policies"', CURRENT_TIMESTAMP - INTERVAL '25' DAY, CURRENT_TIMESTAMP - INTERVAL '25' DAY, 0);


-- User 4 (Diana): Commercial purchase invoices created 150 days ago -> Within 730-day rule -> RETAINED
INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (9, 4, 'PURCHASE_HISTORY', 'Invoice #INV-2026-9021: Enterprise Server License ($1,200.00)', CURRENT_TIMESTAMP - INTERVAL '150' DAY(3), CURRENT_TIMESTAMP - INTERVAL '150' DAY(3), 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (10, 4, 'PURCHASE_HISTORY', 'Invoice #INV-2026-9045: Hardware Maintenance Contract ($450.00)', CURRENT_TIMESTAMP - INTERVAL '90' DAY, CURRENT_TIMESTAMP - INTERVAL '90' DAY, 0);


-- User 5 (Evan): MIXED PROFILE (3 Expired Ephemeral records + 3 Active Long-Term records)
-- 3 Expired items:
INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (11, 5, 'BROWSING_HISTORY', 'Visited Help Center Article #101', CURRENT_TIMESTAMP - INTERVAL '25' DAY, CURRENT_TIMESTAMP - INTERVAL '25' DAY, 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (12, 5, 'SEARCH_HISTORY', 'Searched for "how to export my activity"', CURRENT_TIMESTAMP - INTERVAL '25' DAY, CURRENT_TIMESTAMP - INTERVAL '25' DAY, 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (13, 5, 'WISHLIST', 'Saved item: 4K UltraHD Monitor', CURRENT_TIMESTAMP - INTERVAL '20' DAY, CURRENT_TIMESTAMP - INTERVAL '20' DAY, 0);

-- 3 Retained items:
INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (14, 5, 'PHONE', '+1-555-0105', CURRENT_TIMESTAMP - INTERVAL '20' DAY, CURRENT_TIMESTAMP - INTERVAL '20' DAY, 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (15, 5, 'ADDRESS', '100 Market Street, Suite 400, San Francisco, CA', CURRENT_TIMESTAMP - INTERVAL '20' DAY, CURRENT_TIMESTAMP - INTERVAL '20' DAY, 0);

INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (16, 5, 'PURCHASE_HISTORY', 'Invoice #INV-2026-9110: Ergonomic Chair ($350.00)', CURRENT_TIMESTAMP - INTERVAL '20' DAY, CURRENT_TIMESTAMP - INTERVAL '20' DAY, 0);


-- User 7 (George): Subject to category hold on purchase history
INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (17, 7, 'PURCHASE_HISTORY', 'Invoice #INV-2026-9201: High Performance GPU ($800.00)', CURRENT_TIMESTAMP - INTERVAL '20' DAY, CURRENT_TIMESTAMP - INTERVAL '20' DAY, 0);


-- User 8 (Hannah): Has items where hold was previously active but now released
INSERT INTO USER_DATA (DATA_ID, USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
VALUES (18, 8, 'BROWSING_HISTORY', 'Visited Beta Program Feature Page', CURRENT_TIMESTAMP - INTERVAL '25' DAY, CURRENT_TIMESTAMP - INTERVAL '25' DAY, 0);


-- ====================================================================
-- 5. SEED LEGAL HOLDS
-- ====================================================================
-- Hold on Charlie Disputed: USER_LEVEL hold freezing all personal data
INSERT INTO LEGAL_HOLDS (HOLD_ID, USER_ID, HOLD_SCOPE, CATEGORY_CODE, DATA_ID, HOLD_REASON, HOLD_STATUS, STARTS_AT, CREATED_BY)
VALUES (1, 3, 'USER_LEVEL', NULL, NULL, 'Litigation Hold #LIT-2026-081: Civil Court Subpoena on User Records', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '5' DAY, 9);

-- Hold on George MultiHold: CATEGORY_LEVEL hold on PURCHASE_HISTORY
INSERT INTO LEGAL_HOLDS (HOLD_ID, USER_ID, HOLD_SCOPE, CATEGORY_CODE, DATA_ID, HOLD_REASON, HOLD_STATUS, STARTS_AT, CREATED_BY)
VALUES (2, 7, 'CATEGORY_LEVEL', 'PURCHASE_HISTORY', NULL, 'Tax Authority Audit Notice #AUD-2026-90', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '10' DAY, 9);

-- Hold on Hannah Released: Historical hold that is now RELEASED (does not block deletion)
INSERT INTO LEGAL_HOLDS (HOLD_ID, USER_ID, HOLD_SCOPE, CATEGORY_CODE, DATA_ID, HOLD_REASON, HOLD_STATUS, STARTS_AT, ENDS_AT, CREATED_BY, RELEASED_AT, RELEASED_BY, RELEASE_REASON)
VALUES (3, 8, 'CATEGORY_LEVEL', 'BROWSING_HISTORY', NULL, 'Routine regulatory compliance review', 'RELEASED', CURRENT_TIMESTAMP - INTERVAL '30' DAY, CURRENT_TIMESTAMP - INTERVAL '2' DAY, 9, CURRENT_TIMESTAMP - INTERVAL '2' DAY, 10, 'Review completed; no findings warranting continued preservation');


-- ====================================================================
-- 6. SEED PRE-EVALUATED DELETION REQUEST FOR DEMONSTRATION
-- Evan Mixed (User 5) submits request, evaluated showing mixed results.
-- Verified: DATA_ID 11-16 belong strictly to User 5.
-- ====================================================================
INSERT INTO DELETION_REQUESTS (REQUEST_ID, USER_ID, REQUEST_DATE, REASON, REQUEST_STATUS)
VALUES (1, 5, CURRENT_TIMESTAMP - INTERVAL '2' DAY, 'Right to be Forgotten request: I wish to remove my personal footprint.', 'PROCESSING');

-- Item decisions for Request 1 (Evan Mixed): 3 Approved (11, 12, 13), 3 Retained (14, 15, 16)
INSERT INTO DELETION_REQUEST_ITEMS (REQUEST_ITEM_ID, REQUEST_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, DECISION_REASON, REVIEWED_BY, REVIEWED_AT)
VALUES (1, 1, 11, 'BROWSING_HISTORY', 'APPROVED', 'Retention period of 10 days has expired; eligible for deletion.', 9, CURRENT_TIMESTAMP - INTERVAL '1' DAY);

INSERT INTO DELETION_REQUEST_ITEMS (REQUEST_ITEM_ID, REQUEST_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, DECISION_REASON, REVIEWED_BY, REVIEWED_AT)
VALUES (2, 1, 12, 'SEARCH_HISTORY', 'APPROVED', 'Retention period of 10 days has expired; eligible for deletion.', 9, CURRENT_TIMESTAMP - INTERVAL '1' DAY);

INSERT INTO DELETION_REQUEST_ITEMS (REQUEST_ITEM_ID, REQUEST_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, DECISION_REASON, REVIEWED_BY, REVIEWED_AT)
VALUES (3, 1, 13, 'WISHLIST', 'APPROVED', 'Retention period of 3 days has expired; eligible for deletion.', 9, CURRENT_TIMESTAMP - INTERVAL '1' DAY);

INSERT INTO DELETION_REQUEST_ITEMS (REQUEST_ITEM_ID, REQUEST_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, DECISION_REASON, REVIEWED_BY, REVIEWED_AT)
VALUES (4, 1, 14, 'PHONE', 'RETAINED', 'Record is within active statutory retention window of 365 days.', 9, CURRENT_TIMESTAMP - INTERVAL '1' DAY);

INSERT INTO DELETION_REQUEST_ITEMS (REQUEST_ITEM_ID, REQUEST_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, DECISION_REASON, REVIEWED_BY, REVIEWED_AT)
VALUES (5, 1, 15, 'ADDRESS', 'RETAINED', 'Record is within active statutory retention window of 365 days.', 9, CURRENT_TIMESTAMP - INTERVAL '1' DAY);

INSERT INTO DELETION_REQUEST_ITEMS (REQUEST_ITEM_ID, REQUEST_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, DECISION_REASON, REVIEWED_BY, REVIEWED_AT)
VALUES (6, 1, 16, 'PURCHASE_HISTORY', 'RETAINED', 'Record is within active statutory retention window of 730 days.', 9, CURRENT_TIMESTAMP - INTERVAL '1' DAY);


-- ====================================================================
-- 7. INITIAL AUDIT LOGS
-- Note: Audit entries preserve privacy by recording User IDs rather
--       than embedding raw personal names into the details string.
-- ====================================================================
INSERT INTO AUDIT_LOGS (REQUEST_ID, ACTION_TYPE, ACTION_DETAILS, ACTION_TIMESTAMP, ACTOR_USER_ID, AFFECTED_USER_ID, ACTION_REASON)
VALUES (1, 'REQUEST_RECEIVED', 'Deletion request registered for User ID: 5 with 6 items snapshotted.', CURRENT_TIMESTAMP - INTERVAL '2' DAY, 5, 5, 'User exercised GDPR Art. 17 right');

INSERT INTO AUDIT_LOGS (REQUEST_ID, ACTION_TYPE, ACTION_DETAILS, ACTION_TIMESTAMP, ACTOR_USER_ID, AFFECTED_USER_ID, ACTION_REASON)
VALUES (1, 'ITEMS_EVALUATED', 'Item review completed. Total: 6 (Approved: 3, Retained: 3).', CURRENT_TIMESTAMP - INTERVAL '1' DAY, 9, 5, 'Automated item-level rule evaluation');

-- ====================================================================
-- 8. SYNCHRONIZE IDENTITY SEQUENCES
-- Re-align internal sequence generators to MAX(ID) + 1 to prevent
-- primary key collisions on subsequent application inserts.
-- ====================================================================
ALTER TABLE APP_USERS MODIFY USER_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE USER_DATA MODIFY DATA_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE RETENTION_RULES MODIFY RULE_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE LEGAL_HOLDS MODIFY HOLD_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE DELETION_REQUESTS MODIFY REQUEST_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE DELETION_REQUEST_ITEMS MODIFY REQUEST_ITEM_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE AUDIT_LOGS MODIFY LOG_ID GENERATED BY DEFAULT ON NULL AS IDENTITY (START WITH LIMIT VALUE);

COMMIT;
PROMPT ====================================================================
PROMPT AURORA LEDGER: Synthetic seed dataset populated successfully.
PROMPT ====================================================================
