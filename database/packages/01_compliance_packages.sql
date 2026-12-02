-- ====================================================================
-- AURORA LEDGER: PL/SQL COMPLIANCE ENGINE AND GOVERNANCE PACKAGES
-- Project: Automated Right to Be Forgotten Compliance Engine
-- Schema:  AURORA_APP (Oracle AI Database 26ai Free)
-- File:    database/packages/01_compliance_packages.sql
-- Purpose: Modular PL/SQL packages implementing the authoritative compliance
--          decision gates, retention rule governance, legal hold overrides,
--          dry-run simulations, and atomic audit logging.
-- ====================================================================

SET DEFINE OFF;

-- ====================================================================
-- 1. PACKAGE SPECIFICATION: PKG_AUDIT
-- Centralized logging helper ensuring consistent audit entries.
-- ====================================================================
CREATE OR REPLACE PACKAGE PKG_AUDIT AS
    PROCEDURE LOG_EVENT (
        P_REQUEST_ID        IN NUMBER    DEFAULT NULL,
        P_ACTION_TYPE       IN VARCHAR2,
        P_ACTION_DETAILS    IN VARCHAR2,
        P_ACTOR_USER_ID     IN NUMBER    DEFAULT NULL,
        P_AFFECTED_USER_ID  IN NUMBER    DEFAULT NULL,
        P_DATA_ID           IN NUMBER    DEFAULT NULL,
        P_ACTION_REASON     IN VARCHAR2  DEFAULT NULL
    );
END PKG_AUDIT;
/

-- ====================================================================
-- 2. PACKAGE BODY: PKG_AUDIT
-- ====================================================================
CREATE OR REPLACE PACKAGE BODY PKG_AUDIT AS
    PROCEDURE LOG_EVENT (
        P_REQUEST_ID        IN NUMBER    DEFAULT NULL,
        P_ACTION_TYPE       IN VARCHAR2,
        P_ACTION_DETAILS    IN VARCHAR2,
        P_ACTOR_USER_ID     IN NUMBER    DEFAULT NULL,
        P_AFFECTED_USER_ID  IN NUMBER    DEFAULT NULL,
        P_DATA_ID           IN NUMBER    DEFAULT NULL,
        P_ACTION_REASON     IN VARCHAR2  DEFAULT NULL
    ) IS
    BEGIN
        -- Insert directly within caller transaction boundary
        -- Does not swallow exceptions: audit failures bubble up to prevent silent failures
        INSERT INTO AUDIT_LOGS (
            REQUEST_ID,
            ACTION_TYPE,
            ACTION_DETAILS,
            ACTION_TIMESTAMP,
            ACTOR_USER_ID,
            AFFECTED_USER_ID,
            DATA_ID,
            ACTION_REASON
        ) VALUES (
            P_REQUEST_ID,
            P_ACTION_TYPE,
            SUBSTR(P_ACTION_DETAILS, 1, 1000),
            CURRENT_TIMESTAMP,
            P_ACTOR_USER_ID,
            P_AFFECTED_USER_ID,
            P_DATA_ID,
            SUBSTR(P_ACTION_REASON, 1, 500)
        );
    END LOG_EVENT;
END PKG_AUDIT;
/

-- ====================================================================
-- 3. PACKAGE SPECIFICATION: PKG_RULE_MANAGER
-- Administration of statutory retention policies and legal hold freezes.
-- Note: DML operations on RETENTION_RULES and LEGAL_HOLDS are automatically
--       audited by their respective database triggers.
-- ====================================================================
CREATE OR REPLACE PACKAGE PKG_RULE_MANAGER AS
    PROCEDURE SET_RETENTION_RULE (
        P_CATEGORY_CODE     IN VARCHAR2,
        P_RETENTION_DAYS    IN NUMBER,
        P_IS_ACTIVE         IN NUMBER   DEFAULT 1,
        P_ADMIN_ID          IN NUMBER,
        P_UPDATE_REASON     IN VARCHAR2 DEFAULT NULL
    );

    PROCEDURE CREATE_LEGAL_HOLD (
        P_USER_ID           IN NUMBER,
        P_HOLD_SCOPE        IN VARCHAR2,
        P_CATEGORY_CODE     IN VARCHAR2 DEFAULT NULL,
        P_DATA_ID           IN NUMBER   DEFAULT NULL,
        P_HOLD_REASON       IN VARCHAR2,
        P_ADMIN_ID          IN NUMBER,
        P_HOLD_ID           OUT NUMBER
    );

    PROCEDURE RELEASE_LEGAL_HOLD (
        P_HOLD_ID           IN NUMBER,
        P_ADMIN_ID          IN NUMBER,
        P_RELEASE_REASON    IN VARCHAR2
    );
END PKG_RULE_MANAGER;
/

-- ====================================================================
-- 4. PACKAGE BODY: PKG_RULE_MANAGER
-- ====================================================================
CREATE OR REPLACE PACKAGE BODY PKG_RULE_MANAGER AS

    PROCEDURE SET_RETENTION_RULE (
        P_CATEGORY_CODE     IN VARCHAR2,
        P_RETENTION_DAYS    IN NUMBER,
        P_IS_ACTIVE         IN NUMBER   DEFAULT 1,
        P_ADMIN_ID          IN NUMBER,
        P_UPDATE_REASON     IN VARCHAR2 DEFAULT NULL
    ) IS
        V_CAT_EXISTS NUMBER;
        V_ADMIN_ROLE APP_USERS.USER_ROLE%TYPE;
    BEGIN
        -- 1. Validate inputs
        IF P_CATEGORY_CODE IS NULL THEN
            RAISE_APPLICATION_ERROR(-20040, 'Category code must be provided.');
        END IF;

        IF P_RETENTION_DAYS IS NULL OR P_RETENTION_DAYS <= 0 THEN
            RAISE_APPLICATION_ERROR(-20041, 'Retention days must be greater than zero.');
        END IF;

        -- 2. Validate category existence
        SELECT COUNT(*) INTO V_CAT_EXISTS FROM DATA_CATEGORIES WHERE CATEGORY_CODE = P_CATEGORY_CODE;
        IF V_CAT_EXISTS = 0 THEN
            RAISE_APPLICATION_ERROR(-20042, 'Data category not found: ' || P_CATEGORY_CODE);
        END IF;

        -- 3. Validate administrator role
        BEGIN
            SELECT USER_ROLE INTO V_ADMIN_ROLE FROM APP_USERS WHERE USER_ID = P_ADMIN_ID AND ACCOUNT_STATUS = 'ACTIVE';
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20043, 'Active administrator not found with ID: ' || P_ADMIN_ID);
        END;

        IF V_ADMIN_ROLE != 'ADMIN' THEN
            RAISE_APPLICATION_ERROR(-20044, 'Access denied: caller does not hold the ADMIN role.');
        END IF;

        -- 4. Upsert rule (Audit entry is automatically created by TRG_RETENTION_RULES_AUDIT)
        BEGIN
            UPDATE RETENTION_RULES
            SET RETENTION_DAYS = P_RETENTION_DAYS,
                IS_ACTIVE      = P_IS_ACTIVE,
                UPDATED_AT     = CURRENT_TIMESTAMP,
                UPDATED_BY     = P_ADMIN_ID,
                POLICY_PURPOSE = NVL(TRIM(P_UPDATE_REASON), POLICY_PURPOSE)
            WHERE CATEGORY_CODE = P_CATEGORY_CODE;

            IF SQL%ROWCOUNT = 0 THEN
                INSERT INTO RETENTION_RULES (
                    CATEGORY_CODE, RETENTION_DAYS, RULE_DESCRIPTION, LEGAL_BASIS, POLICY_PURPOSE, IS_ACTIVE, UPDATED_BY
                ) VALUES (
                    P_CATEGORY_CODE, P_RETENTION_DAYS, 'Custom configured retention period', 'Regulatory Compliance Policy', P_UPDATE_REASON, P_IS_ACTIVE, P_ADMIN_ID
                );
            END IF;
        END;
    END SET_RETENTION_RULE;

    PROCEDURE CREATE_LEGAL_HOLD (
        P_USER_ID           IN NUMBER,
        P_HOLD_SCOPE        IN VARCHAR2,
        P_CATEGORY_CODE     IN VARCHAR2 DEFAULT NULL,
        P_DATA_ID           IN NUMBER   DEFAULT NULL,
        P_HOLD_REASON       IN VARCHAR2,
        P_ADMIN_ID          IN NUMBER,
        P_HOLD_ID           OUT NUMBER
    ) IS
        V_ADMIN_ROLE   APP_USERS.USER_ROLE%TYPE;
        V_USER_EXISTS  NUMBER;
        V_DATA_USER_ID NUMBER;
        V_CAT_EXISTS   NUMBER;
    BEGIN
        -- 1. Validate Admin
        BEGIN
            SELECT USER_ROLE INTO V_ADMIN_ROLE FROM APP_USERS WHERE USER_ID = P_ADMIN_ID AND ACCOUNT_STATUS = 'ACTIVE';
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20045, 'Administrator not found with ID: ' || P_ADMIN_ID);
        END;

        IF V_ADMIN_ROLE != 'ADMIN' THEN
            RAISE_APPLICATION_ERROR(-20046, 'Access denied: caller does not hold ADMIN role.');
        END IF;

        -- 2. Validate User
        SELECT COUNT(*) INTO V_USER_EXISTS FROM APP_USERS WHERE USER_ID = P_USER_ID;
        IF V_USER_EXISTS = 0 THEN
            RAISE_APPLICATION_ERROR(-20047, 'Target user not found with ID: ' || P_USER_ID);
        END IF;

        -- 3. Scope-Specific Referential Alignment Checks
        IF P_HOLD_SCOPE = 'ITEM_SPECIFIC' THEN
            IF P_DATA_ID IS NULL THEN
                RAISE_APPLICATION_ERROR(-20048, 'ITEM_SPECIFIC hold requires a valid DATA_ID.');
            END IF;
            BEGIN
                SELECT USER_ID INTO V_DATA_USER_ID FROM USER_DATA WHERE DATA_ID = P_DATA_ID;
                IF V_DATA_USER_ID != P_USER_ID THEN
                    RAISE_APPLICATION_ERROR(-20049, 'Data item ID ' || P_DATA_ID || ' does not belong to user ID ' || P_USER_ID || '.');
                END IF;
            EXCEPTION
                WHEN NO_DATA_FOUND THEN
                    RAISE_APPLICATION_ERROR(-20051, 'Data item not found with ID: ' || P_DATA_ID);
            END;
        ELSIF P_HOLD_SCOPE = 'CATEGORY_LEVEL' THEN
            IF P_CATEGORY_CODE IS NULL THEN
                RAISE_APPLICATION_ERROR(-20052, 'CATEGORY_LEVEL hold requires a valid CATEGORY_CODE.');
            END IF;
            SELECT COUNT(*) INTO V_CAT_EXISTS FROM DATA_CATEGORIES WHERE CATEGORY_CODE = P_CATEGORY_CODE;
            IF V_CAT_EXISTS = 0 THEN
                RAISE_APPLICATION_ERROR(-20053, 'Category code not found: ' || P_CATEGORY_CODE);
            END IF;
        ELSIF P_HOLD_SCOPE = 'USER_LEVEL' THEN
            IF P_CATEGORY_CODE IS NOT NULL OR P_DATA_ID IS NOT NULL THEN
                RAISE_APPLICATION_ERROR(-20054, 'USER_LEVEL hold must have NULL category code and NULL data ID.');
            END IF;
        ELSE
            RAISE_APPLICATION_ERROR(-20055, 'Invalid hold scope: ' || P_HOLD_SCOPE);
        END IF;

        -- 4. Insert Hold (TRG_LEGAL_HOLDS_AUDIT automatically writes the audit log)
        INSERT INTO LEGAL_HOLDS (
            USER_ID, HOLD_SCOPE, CATEGORY_CODE, DATA_ID, HOLD_REASON, HOLD_STATUS, CREATED_BY
        ) VALUES (
            P_USER_ID, P_HOLD_SCOPE, P_CATEGORY_CODE, P_DATA_ID, TRIM(P_HOLD_REASON), 'ACTIVE', P_ADMIN_ID
        ) RETURNING HOLD_ID INTO P_HOLD_ID;

    END CREATE_LEGAL_HOLD;

    PROCEDURE RELEASE_LEGAL_HOLD (
        P_HOLD_ID           IN NUMBER,
        P_ADMIN_ID          IN NUMBER,
        P_RELEASE_REASON    IN VARCHAR2
    ) IS
        V_ADMIN_ROLE APP_USERS.USER_ROLE%TYPE;
        V_STATUS     LEGAL_HOLDS.HOLD_STATUS%TYPE;
    BEGIN
        -- 1. Validate Admin
        BEGIN
            SELECT USER_ROLE INTO V_ADMIN_ROLE FROM APP_USERS WHERE USER_ID = P_ADMIN_ID AND ACCOUNT_STATUS = 'ACTIVE';
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20056, 'Administrator not found with ID: ' || P_ADMIN_ID);
        END;

        IF V_ADMIN_ROLE != 'ADMIN' THEN
            RAISE_APPLICATION_ERROR(-20057, 'Access denied: caller does not hold ADMIN role.');
        END IF;

        -- 2. Validate Hold
        BEGIN
            SELECT HOLD_STATUS INTO V_STATUS FROM LEGAL_HOLDS WHERE HOLD_ID = P_HOLD_ID;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20058, 'Legal hold not found with ID: ' || P_HOLD_ID);
        END;

        IF V_STATUS = 'RELEASED' THEN
            RAISE_APPLICATION_ERROR(-20059, 'Legal hold is already in RELEASED status.');
        END IF;

        -- 3. Update Hold (TRG_LEGAL_HOLDS_AUDIT automatically writes the audit log)
        UPDATE LEGAL_HOLDS
        SET HOLD_STATUS    = 'RELEASED',
            RELEASED_AT    = CURRENT_TIMESTAMP,
            RELEASED_BY    = P_ADMIN_ID,
            RELEASE_REASON = TRIM(P_RELEASE_REASON)
        WHERE HOLD_ID = P_HOLD_ID;

    END RELEASE_LEGAL_HOLD;

END PKG_RULE_MANAGER;
/

-- ====================================================================
-- 5. PACKAGE SPECIFICATION: PKG_COMPLIANCE_ENGINE
-- Core decision engine orchestrating request submission, item evaluation,
-- dry-run processing, and live anonymization.
-- ====================================================================
CREATE OR REPLACE PACKAGE PKG_COMPLIANCE_ENGINE AS
    FUNCTION IS_ITEM_ON_HOLD (
        P_DATA_ID IN NUMBER
    ) RETURN NUMBER;

    FUNCTION IS_RETENTION_EXPIRED (
        P_DATA_ID IN NUMBER
    ) RETURN NUMBER;

    PROCEDURE SUBMIT_REQUEST (
        P_USER_ID       IN  NUMBER,
        P_REASON        IN  VARCHAR2,
        P_REQUEST_ID    OUT NUMBER
    );

    PROCEDURE EVALUATE_ITEMS (
        P_REQUEST_ID    IN NUMBER,
        P_REVIEWER_ID   IN NUMBER DEFAULT NULL
    );

    PROCEDURE EXECUTE_PROCESSING (
        P_REQUEST_ID    IN NUMBER,
        P_OPERATOR_ID   IN NUMBER   DEFAULT NULL,
        P_DRY_RUN       IN VARCHAR2 DEFAULT 'TRUE'
    );
END PKG_COMPLIANCE_ENGINE;
/

-- ====================================================================
-- 6. PACKAGE BODY: PKG_COMPLIANCE_ENGINE
-- ====================================================================
CREATE OR REPLACE PACKAGE BODY PKG_COMPLIANCE_ENGINE AS

    -- Check if record is frozen by active legal hold
    FUNCTION IS_ITEM_ON_HOLD (
        P_DATA_ID IN NUMBER
    ) RETURN NUMBER IS
        V_USER_ID  NUMBER;
        V_CAT_CODE VARCHAR2(50);
        V_HOLDS    NUMBER;
    BEGIN
        IF P_DATA_ID IS NULL THEN
            RETURN 0;
        END IF;

        SELECT USER_ID, CATEGORY_CODE INTO V_USER_ID, V_CAT_CODE
        FROM USER_DATA WHERE DATA_ID = P_DATA_ID;

        -- Check User-level, Category-level, or Item-specific active holds
        SELECT COUNT(*) INTO V_HOLDS
        FROM LEGAL_HOLDS
        WHERE USER_ID = V_USER_ID
          AND HOLD_STATUS = 'ACTIVE'
          AND (STARTS_AT <= CURRENT_TIMESTAMP)
          AND (ENDS_AT IS NULL OR ENDS_AT > CURRENT_TIMESTAMP)
          AND (
              (HOLD_SCOPE = 'USER_LEVEL') OR
              (HOLD_SCOPE = 'CATEGORY_LEVEL' AND CATEGORY_CODE = V_CAT_CODE) OR
              (HOLD_SCOPE = 'ITEM_SPECIFIC'  AND DATA_ID = P_DATA_ID)
          );

        IF V_HOLDS > 0 THEN
            RETURN 1;
        ELSE
            RETURN 0;
        END IF;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            RETURN 0;
    END IS_ITEM_ON_HOLD;

    -- Check if record is past statutory retention period
    FUNCTION IS_RETENTION_EXPIRED (
        P_DATA_ID IN NUMBER
    ) RETURN NUMBER IS
        V_CAT_CODE   VARCHAR2(50);
        V_ANCHOR     TIMESTAMP(6);
        V_RET_DAYS   NUMBER;
        V_IS_ACTIVE  NUMBER;
    BEGIN
        IF P_DATA_ID IS NULL THEN
            RETURN 0;
        END IF;

        SELECT CATEGORY_CODE, ANCHOR_DATE INTO V_CAT_CODE, V_ANCHOR
        FROM USER_DATA WHERE DATA_ID = P_DATA_ID;

        IF V_ANCHOR IS NULL THEN
            RETURN 0;
        END IF;

        -- Lookup active retention duration (priority: specific rule, then category default)
        BEGIN
            SELECT RETENTION_DAYS, IS_ACTIVE INTO V_RET_DAYS, V_IS_ACTIVE
            FROM RETENTION_RULES
            WHERE CATEGORY_CODE = V_CAT_CODE;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                -- Fall back to baseline default retention defined in DATA_CATEGORIES
                BEGIN
                    SELECT DEFAULT_RETENTION_DAYS, IS_ACTIVE INTO V_RET_DAYS, V_IS_ACTIVE
                    FROM DATA_CATEGORIES
                    WHERE CATEGORY_CODE = V_CAT_CODE;
                EXCEPTION
                    WHEN NO_DATA_FOUND THEN
                        RETURN 0; -- Unknown category: safety preservation
                END;
        END;

        IF V_IS_ACTIVE != 1 THEN
            RETURN 0; -- Inactive rules preserve records
        END IF;

        IF V_ANCHOR <= CURRENT_TIMESTAMP - NUMTODSINTERVAL(V_RET_DAYS, 'DAY') THEN
            RETURN 1; -- Expired -> Eligible for erasure
        ELSE
            RETURN 0; -- Still within statutory preservation window
        END IF;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            RETURN 0;
    END IS_RETENTION_EXPIRED;

    -- User submits formal erasure request
    PROCEDURE SUBMIT_REQUEST (
        P_USER_ID       IN  NUMBER,
        P_REASON        IN  VARCHAR2,
        P_REQUEST_ID    OUT NUMBER
    ) IS
        V_STATUS        APP_USERS.ACCOUNT_STATUS%TYPE;
        V_ACTIVE_COUNT  NUMBER;
        V_CLEAN_REASON  VARCHAR2(300);
        V_ITEM_COUNT    NUMBER := 0;
    BEGIN
        -- 1. Validate inputs
        IF P_USER_ID IS NULL THEN
            RAISE_APPLICATION_ERROR(-20010, 'User ID must be provided.');
        END IF;

        V_CLEAN_REASON := TRIM(P_REASON);
        IF V_CLEAN_REASON IS NULL THEN
            RAISE_APPLICATION_ERROR(-20011, 'Request reason cannot be blank.');
        END IF;

        -- 2. Validate user account status
        BEGIN
            SELECT ACCOUNT_STATUS INTO V_STATUS FROM APP_USERS WHERE USER_ID = P_USER_ID;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20012, 'User not found with ID: ' || P_USER_ID);
        END;

        IF V_STATUS != 'ACTIVE' THEN
            RAISE_APPLICATION_ERROR(-20013, 'Cannot submit deletion request: user account is ' || V_STATUS || '.');
        END IF;

        -- 3. Prevent duplicate active requests
        SELECT COUNT(*) INTO V_ACTIVE_COUNT
        FROM DELETION_REQUESTS
        WHERE USER_ID = P_USER_ID AND REQUEST_STATUS IN ('PENDING', 'PROCESSING');

        IF V_ACTIVE_COUNT > 0 THEN
            RAISE_APPLICATION_ERROR(-20014, 'An active deletion request already exists for this user.');
        END IF;

        -- 4. Count active user data records
        SELECT COUNT(*) INTO V_ITEM_COUNT
        FROM USER_DATA
        WHERE USER_ID = P_USER_ID AND IS_PURGED = 0;

        IF V_ITEM_COUNT = 0 THEN
            RAISE_APPLICATION_ERROR(-20015, 'Cannot submit deletion request: user has no active personal data records subject to erasure.');
        END IF;

        -- 5. Insert master request
        INSERT INTO DELETION_REQUESTS (
            USER_ID, REASON, REQUEST_STATUS, REQUEST_DATE
        ) VALUES (
            P_USER_ID, V_CLEAN_REASON, 'PENDING', CURRENT_TIMESTAMP
        ) RETURNING REQUEST_ID INTO P_REQUEST_ID;

        -- 6. Snapshot active user data records into request items
        FOR R IN (SELECT DATA_ID, CATEGORY_CODE FROM USER_DATA WHERE USER_ID = P_USER_ID AND IS_PURGED = 0) LOOP
            INSERT INTO DELETION_REQUEST_ITEMS (
                REQUEST_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, DECISION_REASON
            ) VALUES (
                P_REQUEST_ID, R.DATA_ID, R.CATEGORY_CODE, 'PENDING', 'Awaiting compliance evaluation'
            );
        END LOOP;

        -- 7. Log audit event
        PKG_AUDIT.LOG_EVENT(
            P_REQUEST_ID       => P_REQUEST_ID,
            P_ACTION_TYPE      => 'REQUEST_RECEIVED',
            P_ACTION_DETAILS   => 'Deletion request registered with ' || V_ITEM_COUNT || ' data items snapshotted.',
            P_ACTOR_USER_ID    => P_USER_ID,
            P_AFFECTED_USER_ID => P_USER_ID,
            P_ACTION_REASON    => V_CLEAN_REASON
        );
    END SUBMIT_REQUEST;

    -- Evaluate each snapshotted data item against retention and hold gates
    PROCEDURE EVALUATE_ITEMS (
        P_REQUEST_ID    IN NUMBER,
        P_REVIEWER_ID   IN NUMBER DEFAULT NULL
    ) IS
        V_USER_ID       NUMBER;
        V_STATUS        DELETION_REQUESTS.REQUEST_STATUS%TYPE;
        V_REVIEWER_ROLE APP_USERS.USER_ROLE%TYPE;
        V_HOLD_FLAG     NUMBER;
        V_EXP_FLAG      NUMBER;
        V_DECISION      VARCHAR2(20);
        V_REASON        VARCHAR2(300);
        V_RET_DAYS      NUMBER;
        V_TOTAL         NUMBER := 0;
        V_APPROVED      NUMBER := 0;
        V_RETAINED      NUMBER := 0;
    BEGIN
        -- 1. Validate request
        BEGIN
            SELECT USER_ID, REQUEST_STATUS INTO V_USER_ID, V_STATUS
            FROM DELETION_REQUESTS WHERE REQUEST_ID = P_REQUEST_ID;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20019, 'Deletion request not found with ID: ' || P_REQUEST_ID);
        END;

        IF V_STATUS IN ('COMPLETED', 'REJECTED') THEN
            RAISE_APPLICATION_ERROR(-20020, 'Cannot evaluate request in final status: ' || V_STATUS);
        END IF;

        -- Validate Reviewer if provided
        IF P_REVIEWER_ID IS NOT NULL THEN
            BEGIN
                SELECT USER_ROLE INTO V_REVIEWER_ROLE FROM APP_USERS WHERE USER_ID = P_REVIEWER_ID AND ACCOUNT_STATUS = 'ACTIVE';
                IF V_REVIEWER_ROLE != 'ADMIN' THEN
                    RAISE_APPLICATION_ERROR(-20021, 'Access denied: reviewer does not hold the ADMIN role.');
                END IF;
            EXCEPTION
                WHEN NO_DATA_FOUND THEN
                    RAISE_APPLICATION_ERROR(-20022, 'Active reviewer not found with ID: ' || P_REVIEWER_ID);
            END;
        END IF;

        -- 2. Evaluate each item
        FOR REC IN (SELECT REQUEST_ITEM_ID, DATA_ID, CATEGORY_CODE FROM DELETION_REQUEST_ITEMS WHERE REQUEST_ID = P_REQUEST_ID) LOOP
            V_TOTAL := V_TOTAL + 1;

            -- Check Gate 1: Legal Hold
            V_HOLD_FLAG := IS_ITEM_ON_HOLD(REC.DATA_ID);

            IF V_HOLD_FLAG = 1 THEN
                V_DECISION := 'RETAINED';
                V_REASON   := 'Active legal hold supersedes erasure for category: ' || REC.CATEGORY_CODE;
                V_RETAINED := V_RETAINED + 1;
            ELSE
                -- Check Gate 2: Statutory Retention Duration
                V_EXP_FLAG := IS_RETENTION_EXPIRED(REC.DATA_ID);

                BEGIN
                    SELECT RETENTION_DAYS INTO V_RET_DAYS
                    FROM RETENTION_RULES WHERE CATEGORY_CODE = REC.CATEGORY_CODE AND IS_ACTIVE = 1;
                EXCEPTION
                    WHEN NO_DATA_FOUND THEN
                        BEGIN
                            SELECT DEFAULT_RETENTION_DAYS INTO V_RET_DAYS
                            FROM DATA_CATEGORIES WHERE CATEGORY_CODE = REC.CATEGORY_CODE AND IS_ACTIVE = 1;
                        EXCEPTION
                            WHEN NO_DATA_FOUND THEN V_RET_DAYS := NULL;
                        END;
                END;

                IF V_EXP_FLAG = 1 THEN
                    V_DECISION := 'APPROVED';
                    V_REASON   := 'Retention period of ' || V_RET_DAYS || ' days has expired; eligible for deletion.';
                    V_APPROVED := V_APPROVED + 1;
                ELSE
                    V_DECISION := 'RETAINED';
                    IF V_RET_DAYS IS NULL THEN
                        V_REASON := 'Missing or inactive retention policy for category: ' || REC.CATEGORY_CODE;
                    ELSE
                        V_REASON := 'Record is within active statutory retention window of ' || V_RET_DAYS || ' days.';
                    END IF;
                    V_RETAINED := V_RETAINED + 1;
                END IF;
            END IF;

            -- Update item decision
            UPDATE DELETION_REQUEST_ITEMS
            SET ITEM_STATUS     = V_DECISION,
                DECISION_REASON = V_REASON,
                REVIEWED_BY     = P_REVIEWER_ID,
                REVIEWED_AT     = CURRENT_TIMESTAMP
            WHERE REQUEST_ITEM_ID = REC.REQUEST_ITEM_ID;
        END LOOP;

        -- 3. Advance request status to PROCESSING
        UPDATE DELETION_REQUESTS
        SET REQUEST_STATUS = 'PROCESSING'
        WHERE REQUEST_ID = P_REQUEST_ID;

        -- 4. Record audit event
        PKG_AUDIT.LOG_EVENT(
            P_REQUEST_ID       => P_REQUEST_ID,
            P_ACTION_TYPE      => 'ITEMS_EVALUATED',
            P_ACTION_DETAILS   => 'Item review completed. Total: ' || V_TOTAL || ' (Approved: ' || V_APPROVED || ', Retained: ' || V_RETAINED || ').',
            P_ACTOR_USER_ID    => P_REVIEWER_ID,
            P_AFFECTED_USER_ID => V_USER_ID,
            P_ACTION_REASON    => 'Automated item-level rule evaluation.'
        );
    END EVALUATE_ITEMS;

    -- Execute processing: dry-run review or live soft-purge execution
    PROCEDURE EXECUTE_PROCESSING (
        P_REQUEST_ID    IN NUMBER,
        P_OPERATOR_ID   IN NUMBER   DEFAULT NULL,
        P_DRY_RUN       IN VARCHAR2 DEFAULT 'TRUE'
    ) IS
        V_USER_ID       NUMBER;
        V_STATUS        DELETION_REQUESTS.REQUEST_STATUS%TYPE;
        V_OPERATOR_ROLE APP_USERS.USER_ROLE%TYPE;
        V_IS_DRY_RUN    BOOLEAN;
        V_HOLD_FLAG     NUMBER;
        V_APPROVED_CNT  NUMBER := 0;
        V_HOLD_BLOCKED  NUMBER := 0;
        V_PURGED_CNT    NUMBER := 0;
        V_FINAL_RETAIN  NUMBER := 0;
    BEGIN
        V_IS_DRY_RUN := (UPPER(TRIM(NVL(P_DRY_RUN, 'TRUE'))) = 'TRUE');

        -- 1. Validate request
        BEGIN
            SELECT USER_ID, REQUEST_STATUS INTO V_USER_ID, V_STATUS
            FROM DELETION_REQUESTS WHERE REQUEST_ID = P_REQUEST_ID;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20029, 'Deletion request not found with ID: ' || P_REQUEST_ID);
        END;

        IF V_STATUS != 'PROCESSING' THEN
            RAISE_APPLICATION_ERROR(-20030, 'Request must be in PROCESSING status (current: ' || V_STATUS || '). Run EVALUATE_ITEMS first.');
        END IF;

        -- Validate Operator if provided
        IF P_OPERATOR_ID IS NOT NULL THEN
            BEGIN
                SELECT USER_ROLE INTO V_OPERATOR_ROLE FROM APP_USERS WHERE USER_ID = P_OPERATOR_ID AND ACCOUNT_STATUS = 'ACTIVE';
                IF V_OPERATOR_ROLE != 'ADMIN' THEN
                    RAISE_APPLICATION_ERROR(-20031, 'Access denied: operator does not hold the ADMIN role.');
                END IF;
            EXCEPTION
                WHEN NO_DATA_FOUND THEN
                    RAISE_APPLICATION_ERROR(-20032, 'Active operator not found with ID: ' || P_OPERATOR_ID);
            END;
        END IF;

        -- 2. Pre-Processing Revalidation Loop
        FOR ITM IN (SELECT REQUEST_ITEM_ID, DATA_ID, CATEGORY_CODE FROM DELETION_REQUEST_ITEMS WHERE REQUEST_ID = P_REQUEST_ID AND ITEM_STATUS = 'APPROVED') LOOP
            -- Re-check hold immediately prior to execution (safeguard against newly instituted holds)
            V_HOLD_FLAG := IS_ITEM_ON_HOLD(ITM.DATA_ID);

            IF V_HOLD_FLAG = 1 THEN
                -- Revoke approval due to newly introduced hold
                UPDATE DELETION_REQUEST_ITEMS
                SET ITEM_STATUS     = 'RETAINED',
                    DECISION_REASON = 'Hold detected immediately prior to execution; approval revoked.'
                WHERE REQUEST_ITEM_ID = ITM.REQUEST_ITEM_ID;

                V_HOLD_BLOCKED := V_HOLD_BLOCKED + 1;

                PKG_AUDIT.LOG_EVENT(
                    P_REQUEST_ID       => P_REQUEST_ID,
                    P_ACTION_TYPE      => 'HOLD_DETECTED',
                    P_ACTION_DETAILS   => 'Pre-execution hold detected on item ID: ' || ITM.DATA_ID,
                    P_ACTOR_USER_ID    => P_OPERATOR_ID,
                    P_AFFECTED_USER_ID => V_USER_ID,
                    P_DATA_ID          => ITM.DATA_ID,
                    P_ACTION_REASON    => 'Pre-execution hold revalidation.'
                );
            ELSE
                V_APPROVED_CNT := V_APPROVED_CNT + 1;

                -- If LIVE mode, execute field-level redaction and soft-purge
                IF NOT V_IS_DRY_RUN THEN
                    -- Anonymize personal data payload while preserving relational row
                    UPDATE USER_DATA
                    SET DATA_VALUE = '[PURGED_RTBF_VERIFIED]',
                        IS_PURGED  = 1,
                        PURGED_AT  = CURRENT_TIMESTAMP
                    WHERE DATA_ID = ITM.DATA_ID;

                    -- Update item decision register
                    UPDATE DELETION_REQUEST_ITEMS
                    SET ITEM_STATUS = 'PURGED',
                        PURGED_AT   = CURRENT_TIMESTAMP
                    WHERE REQUEST_ITEM_ID = ITM.REQUEST_ITEM_ID;

                    V_PURGED_CNT := V_PURGED_CNT + 1;
                END IF;
            END IF;
        END LOOP;

        SELECT COUNT(*) INTO V_FINAL_RETAIN
        FROM DELETION_REQUEST_ITEMS WHERE REQUEST_ID = P_REQUEST_ID AND ITEM_STATUS = 'RETAINED';

        -- 3. Finalize Request Status and Audit
        IF V_IS_DRY_RUN THEN
            -- Dry run preserves PROCESSING status: allows inspection before actual execution
            PKG_AUDIT.LOG_EVENT(
                P_REQUEST_ID       => P_REQUEST_ID,
                P_ACTION_TYPE      => 'DRY_RUN_PROCESSED',
                P_ACTION_DETAILS   => 'Simulation verified: ' || V_APPROVED_CNT || ' eligible for purge, ' || V_FINAL_RETAIN || ' retained (' || V_HOLD_BLOCKED || ' newly blocked by hold). Zero records altered.',
                P_ACTOR_USER_ID    => P_OPERATOR_ID,
                P_AFFECTED_USER_ID => V_USER_ID,
                P_ACTION_REASON    => 'Controlled simulation.'
            );
        ELSE
            -- Live execution marks master request COMPLETED
            UPDATE DELETION_REQUESTS
            SET REQUEST_STATUS   = 'COMPLETED',
                COMPLETED_AT     = CURRENT_TIMESTAMP,
                PROCESSED_BY     = P_OPERATOR_ID,
                PROCESSING_NOTES = 'Live execution completed. Purged: ' || V_PURGED_CNT || ', Retained: ' || V_FINAL_RETAIN || '.'
            WHERE REQUEST_ID = P_REQUEST_ID;

            -- Deactivate the subject account upon completion of the erasure request
            UPDATE APP_USERS
            SET ACCOUNT_STATUS = 'DEACTIVATED',
                UPDATED_AT     = CURRENT_TIMESTAMP
            WHERE USER_ID = V_USER_ID;

            PKG_AUDIT.LOG_EVENT(
                P_REQUEST_ID       => P_REQUEST_ID,
                P_ACTION_TYPE      => 'EXECUTION_COMPLETED',
                P_ACTION_DETAILS   => 'Live execution completed: ' || V_PURGED_CNT || ' items permanently redacted/purged, ' || V_FINAL_RETAIN || ' items retained. Account deactivated.',
                P_ACTOR_USER_ID    => P_OPERATOR_ID,
                P_AFFECTED_USER_ID => V_USER_ID,
                P_ACTION_REASON    => 'Authoritative RTBF compliance execution.'
            );
        END IF;
    END EXECUTE_PROCESSING;

END PKG_COMPLIANCE_ENGINE;
/
