-- ====================================================================
-- AURORA LEDGER: COMPLIANCE REPORTING & GOVERNANCE VIEWS
-- Project: Automated Right to Be Forgotten Compliance Engine
-- Schema:  AURORA_APP (Oracle AI Database 26ai Free)
-- File:    database/views/01_reporting_views.sql
-- Purpose: Relational views aggregating compliance status, item decision
--          metrics, legal hold active freezes, and audit trail events.
-- ====================================================================

SET DEFINE OFF;

-- --------------------------------------------------------------------
-- 1. VIEW: VW_COMPLIANCE_AUDIT_TRAIL
-- Human-readable compliance journal resolving user IDs to names & roles.
-- --------------------------------------------------------------------
CREATE OR REPLACE VIEW VW_COMPLIANCE_AUDIT_TRAIL AS
SELECT 
    a.LOG_ID,
    a.ACTION_TIMESTAMP,
    a.ACTION_TYPE,
    a.ACTION_DETAILS,
    a.ACTION_REASON,
    a.REQUEST_ID,
    a.DATA_ID,
    a.ACTOR_USER_ID,
    actor.FULL_NAME     AS ACTOR_NAME,
    actor.USER_ROLE     AS ACTOR_ROLE,
    a.AFFECTED_USER_ID,
    affected.FULL_NAME  AS AFFECTED_NAME,
    affected.EMAIL      AS AFFECTED_EMAIL
FROM AUDIT_LOGS a
LEFT JOIN APP_USERS actor    ON a.ACTOR_USER_ID = actor.USER_ID
LEFT JOIN APP_USERS affected ON a.AFFECTED_USER_ID = affected.USER_ID;

-- --------------------------------------------------------------------
-- 2. VIEW: VW_DELETION_REQUEST_SUMMARY
-- Aggregated dashboard view summarizing counts of approved, retained,
-- purged, and pending items per request.
-- --------------------------------------------------------------------
CREATE OR REPLACE VIEW VW_DELETION_REQUEST_SUMMARY AS
SELECT 
    r.REQUEST_ID,
    r.USER_ID,
    u.FULL_NAME         AS USER_NAME,
    u.EMAIL             AS USER_EMAIL,
    r.REQUEST_DATE,
    r.REQUEST_STATUS,
    r.COMPLETED_AT,
    r.REASON            AS REQUEST_REASON,
    r.PROCESSING_NOTES,
    NVL(stats.TOTAL_ITEMS, 0)    AS TOTAL_ITEMS_COUNT,
    NVL(stats.APPROVED_ITEMS, 0) AS APPROVED_ITEMS_COUNT,
    NVL(stats.RETAINED_ITEMS, 0) AS RETAINED_ITEMS_COUNT,
    NVL(stats.PURGED_ITEMS, 0)   AS PURGED_ITEMS_COUNT,
    NVL(stats.PENDING_ITEMS, 0)  AS PENDING_ITEMS_COUNT
FROM DELETION_REQUESTS r
JOIN APP_USERS u ON r.USER_ID = u.USER_ID
LEFT JOIN (
    SELECT 
        REQUEST_ID,
        COUNT(*) AS TOTAL_ITEMS,
        COUNT(CASE WHEN ITEM_STATUS = 'APPROVED' THEN 1 END) AS APPROVED_ITEMS,
        COUNT(CASE WHEN ITEM_STATUS = 'RETAINED' THEN 1 END) AS RETAINED_ITEMS,
        COUNT(CASE WHEN ITEM_STATUS = 'PURGED'   THEN 1 END) AS PURGED_ITEMS,
        COUNT(CASE WHEN ITEM_STATUS = 'PENDING'  THEN 1 END) AS PENDING_ITEMS
    FROM DELETION_REQUEST_ITEMS
    GROUP BY REQUEST_ID
) stats ON r.REQUEST_ID = stats.REQUEST_ID;

-- --------------------------------------------------------------------
-- 3. VIEW: VW_ITEM_DECISION_REPORT
-- Detailed item-level compliance report presenting statutory reasons.
-- --------------------------------------------------------------------
CREATE OR REPLACE VIEW VW_ITEM_DECISION_REPORT AS
SELECT 
    i.REQUEST_ID,
    i.REQUEST_ITEM_ID,
    i.DATA_ID,
    r.USER_ID            AS AFFECTED_USER_ID,
    u.FULL_NAME          AS USER_NAME,
    i.CATEGORY_CODE      AS DATA_CATEGORY,
    c.CATEGORY_NAME,
    c.SENSITIVITY_LEVEL,
    i.ITEM_STATUS,
    CASE 
        WHEN i.ITEM_STATUS = 'APPROVED' THEN 'APPROVED FOR PURGE'
        WHEN i.ITEM_STATUS = 'RETAINED' THEN 'RETAINED PURSUANT TO STATUTORY LAW'
        WHEN i.ITEM_STATUS = 'PURGED'   THEN 'PERMANENTLY ANONYMIZED / PURGED'
        WHEN i.ITEM_STATUS = 'PENDING'  THEN 'AWAITING COMPLIANCE REVIEW'
        ELSE i.ITEM_STATUS 
    END AS COMPLIANCE_DECISION,
    i.DECISION_REASON,
    i.REVIEWED_BY        AS REVIEWER_USER_ID,
    rev.FULL_NAME        AS REVIEWER_NAME,
    i.REVIEWED_AT,
    i.PURGED_AT
FROM DELETION_REQUEST_ITEMS i
JOIN DELETION_REQUESTS r   ON i.REQUEST_ID = r.REQUEST_ID
JOIN APP_USERS u           ON r.USER_ID = u.USER_ID
JOIN DATA_CATEGORIES c     ON i.CATEGORY_CODE = c.CATEGORY_CODE
LEFT JOIN APP_USERS rev    ON i.REVIEWED_BY = rev.USER_ID;

-- --------------------------------------------------------------------
-- 4. VIEW: VW_LEGAL_HOLDS_ACTIVE
-- Overview of active legal holds that override erasure requests.
-- --------------------------------------------------------------------
CREATE OR REPLACE VIEW VW_LEGAL_HOLDS_ACTIVE AS
SELECT 
    h.HOLD_ID,
    h.USER_ID            AS AFFECTED_USER_ID,
    u.FULL_NAME          AS AFFECTED_USER_NAME,
    u.EMAIL              AS AFFECTED_USER_EMAIL,
    h.HOLD_SCOPE,
    h.CATEGORY_CODE      AS TARGET_CATEGORY,
    h.DATA_ID            AS TARGET_DATA_ID,
    h.HOLD_REASON,
    h.HOLD_STATUS,
    h.STARTS_AT          AS EFFECTIVE_FROM,
    h.ENDS_AT            AS EXPIRES_AT,
    h.CREATED_BY         AS CREATED_BY_ADMIN_ID,
    admin.FULL_NAME      AS CREATED_BY_ADMIN_NAME
FROM LEGAL_HOLDS h
JOIN APP_USERS u          ON h.USER_ID = u.USER_ID
LEFT JOIN APP_USERS admin ON h.CREATED_BY = admin.USER_ID
WHERE h.HOLD_STATUS = 'ACTIVE'
  AND (h.STARTS_AT <= CURRENT_TIMESTAMP)
  AND (h.ENDS_AT IS NULL OR h.ENDS_AT > CURRENT_TIMESTAMP);

-- --------------------------------------------------------------------
-- 5. VIEW: VW_USER_DATA_SUMMARY
-- Overview of user personal data volume and purge status per category.
-- --------------------------------------------------------------------
CREATE OR REPLACE VIEW VW_USER_DATA_SUMMARY AS
SELECT 
    u.USER_ID,
    u.FULL_NAME          AS USER_NAME,
    u.EMAIL              AS USER_EMAIL,
    u.ACCOUNT_STATUS,
    d.CATEGORY_CODE      AS DATA_CATEGORY,
    c.CATEGORY_NAME,
    COUNT(d.DATA_ID)     AS TOTAL_RECORD_COUNT,
    COUNT(CASE WHEN d.IS_PURGED = 0 THEN 1 END) AS ACTIVE_RECORD_COUNT,
    COUNT(CASE WHEN d.IS_PURGED = 1 THEN 1 END) AS PURGED_RECORD_COUNT,
    MIN(d.ANCHOR_DATE)   AS EARLIEST_ANCHOR_DATE,
    MAX(d.ANCHOR_DATE)   AS LATEST_ANCHOR_DATE,
    NVL(r.RETENTION_DAYS, c.DEFAULT_RETENTION_DAYS) AS APPLICABLE_RETENTION_DAYS,
    NVL(r.IS_ACTIVE, c.IS_ACTIVE) AS IS_RULE_ACTIVE
FROM APP_USERS u
JOIN USER_DATA d       ON u.USER_ID = d.USER_ID
JOIN DATA_CATEGORIES c ON d.CATEGORY_CODE = c.CATEGORY_CODE
LEFT JOIN RETENTION_RULES r ON d.CATEGORY_CODE = r.CATEGORY_CODE
GROUP BY 
    u.USER_ID, u.FULL_NAME, u.EMAIL, u.ACCOUNT_STATUS, 
    d.CATEGORY_CODE, c.CATEGORY_NAME, r.RETENTION_DAYS, c.DEFAULT_RETENTION_DAYS, r.IS_ACTIVE, c.IS_ACTIVE;

-- --------------------------------------------------------------------
-- 6. VIEW: VW_ACTIVE_RETENTION_POLICIES
-- Complete view of personal data categories mapped to active rules.
-- --------------------------------------------------------------------
CREATE OR REPLACE VIEW VW_ACTIVE_RETENTION_POLICIES AS
SELECT 
    c.CATEGORY_CODE,
    c.CATEGORY_NAME,
    c.SENSITIVITY_LEVEL,
    c.DEFAULT_RETENTION_DAYS,
    NVL(r.RETENTION_DAYS, c.DEFAULT_RETENTION_DAYS) AS CURRENT_RETENTION_DAYS,
    NVL(r.IS_ACTIVE, c.IS_ACTIVE) AS IS_ACTIVE,
    NVL(r.LEGAL_BASIS, 'Default category statutory duration') AS LEGAL_BASIS,
    r.POLICY_PURPOSE,
    r.UPDATED_AT,
    admin.FULL_NAME AS UPDATED_BY_NAME
FROM DATA_CATEGORIES c
LEFT JOIN RETENTION_RULES r ON c.CATEGORY_CODE = r.CATEGORY_CODE
LEFT JOIN APP_USERS admin   ON r.UPDATED_BY = admin.USER_ID;
