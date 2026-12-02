-- ====================================================================
-- AURORA LEDGER: DATABASE COMPLIANCE ENGINE TEST HARNESS
-- Project: Automated Right to Be Forgotten Compliance Engine
-- Schema:  AURORA_APP (Oracle AI Database 26ai Free)
-- File:    database/verification/01_test_compliance_engine.sql
-- Purpose: Automated, repeatable verification suite testing constraints,
--          retention gate evaluation, legal hold overrides, dry-run
--          simulation, soft-purge execution, and audit immutability.
-- Execution: Connect as AURORA_APP and execute via SQL*Plus or SQLcl.
-- Idempotency: All lifecycle workflow fixtures are cleaned up automatically.
-- ====================================================================

SET SERVEROUTPUT ON SIZE UNLIMITED
SET FEEDBACK OFF
SET LINESIZE 200
SET PAGESIZE 100

PROMPT ====================================================================
PROMPT AURORA LEDGER: STARTING COMPLIANCE ENGINE TEST SUITE
PROMPT ====================================================================

DECLARE
    -- Test tracking counters
    v_total_tests  PLS_INTEGER := 0;
    v_passed_tests PLS_INTEGER := 0;
    v_failed_tests PLS_INTEGER := 0;

    -- Working variables
    v_admin_id       NUMBER;
    v_alice_id       NUMBER;
    v_charlie_id     NUMBER;
    v_george_id      NUMBER;
    v_bob_id         NUMBER;
    v_data_id_exp    NUMBER;
    v_data_id_unexp  NUMBER;
    v_data_id_held   NUMBER;
    v_data_id_catheld NUMBER;
    v_hold_flag      NUMBER;
    v_exp_flag       NUMBER;
    v_exception_hit  BOOLEAN;

    -- Local reporting helper
    PROCEDURE report_result(p_test_name IN VARCHAR2, p_passed IN BOOLEAN, p_details IN VARCHAR2 DEFAULT NULL) IS
    BEGIN
        v_total_tests := v_total_tests + 1;
        IF p_passed THEN
            v_passed_tests := v_passed_tests + 1;
            DBMS_OUTPUT.PUT_LINE('[PASS] Test ' || LPAD(v_total_tests, 2, '0') || ': ' || p_test_name);
        ELSE
            v_failed_tests := v_failed_tests + 1;
            DBMS_OUTPUT.PUT_LINE('[FAIL] Test ' || LPAD(v_total_tests, 2, '0') || ': ' || p_test_name);
            IF p_details IS NOT NULL THEN
                DBMS_OUTPUT.PUT_LINE('       Reason: ' || p_details);
            END IF;
        END IF;
    END report_result;

BEGIN
    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');
    DBMS_OUTPUT.PUT_LINE('PHASE 1: ENVIRONMENT & SEED PREREQUISITES VERIFICATION');
    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');

    -- Test 01: Verify Admin Persona exists (Marcus Vance - Admin #9)
    BEGIN
        SELECT USER_ID INTO v_admin_id 
        FROM APP_USERS 
        WHERE EMAIL = 'ayush.thakur@aurora.local' AND USER_ROLE = 'ADMIN';
        report_result('Admin Persona Verification (Marcus Vance)', TRUE);
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            report_result('Admin Persona Verification (Marcus Vance)', FALSE, 'Admin user not found. Run seed script first.');
    END;

    -- Test 02: Verify Standard Test Subject exists (Alice Ephemeral - User #1)
    BEGIN
        SELECT USER_ID INTO v_alice_id 
        FROM APP_USERS 
        WHERE EMAIL = 'abhishek.jadhav@test.local' AND ACCOUNT_STATUS = 'ACTIVE';
        report_result('Standard Test Subject Verification (Alice Ephemeral)', TRUE);
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            report_result('Standard Test Subject Verification (Alice Ephemeral)', FALSE, 'Alice Ephemeral not found. Run seed script first.');
    END;

    -- Test 03: Verify Legal Hold Subject exists (Charlie Disputed - User #3)
    BEGIN
        SELECT USER_ID INTO v_charlie_id 
        FROM APP_USERS 
        WHERE EMAIL = 'alijba.pathan@test.local';
        report_result('Legal Hold Subject Verification (Charlie Disputed)', TRUE);
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            report_result('Legal Hold Subject Verification (Charlie Disputed)', FALSE, 'Charlie Disputed not found. Run seed script first.');
    END;

    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');
    DBMS_OUTPUT.PUT_LINE('PHASE 2: DOMAIN & CHECK CONSTRAINT VALIDATION');
    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');

    -- Test 04: Enforce invalid user role check constraint
    v_exception_hit := FALSE;
    BEGIN
        INSERT INTO APP_USERS (FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH)
        VALUES ('Hacker User', 'hacker.invalid.role@test.local', 'SUPERUSER', 'hash_val');
    EXCEPTION
        WHEN OTHERS THEN
            IF SQLCODE = -2290 THEN -- ORA-02290 check constraint violated
                v_exception_hit := TRUE;
            END IF;
    END;
    report_result('CHK_APP_USERS_ROLE (Reject invalid role like SUPERUSER)', v_exception_hit);

    -- Test 05: Enforce negative retention days check constraint
    v_exception_hit := FALSE;
    BEGIN
        INSERT INTO RETENTION_RULES (CATEGORY_CODE, RETENTION_DAYS, LEGAL_BASIS)
        VALUES ('WISHLIST', -30, 'Invalid Negative Duration');
    EXCEPTION
        WHEN OTHERS THEN
            IF SQLCODE = -2290 THEN
                v_exception_hit := TRUE;
            END IF;
    END;
    report_result('CHK_RETRULES_DAYS (Reject negative retention days)', v_exception_hit);

    -- Test 06: Enforce hold scope alignment check constraint
    v_exception_hit := FALSE;
    BEGIN
        -- USER_LEVEL scope must NOT provide CATEGORY_CODE or DATA_ID
        INSERT INTO LEGAL_HOLDS (USER_ID, HOLD_SCOPE, CATEGORY_CODE, HOLD_REASON, CREATED_BY)
        VALUES (v_alice_id, 'USER_LEVEL', 'PHONE', 'Invalid Scope Alignment Test', v_admin_id);
    EXCEPTION
        WHEN OTHERS THEN
            IF SQLCODE = -2290 THEN
                v_exception_hit := TRUE;
            END IF;
    END;
    report_result('CHK_HOLD_TARGET_ALIGNMENT (USER_LEVEL hold must have NULL category/item)', v_exception_hit);

    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');
    DBMS_OUTPUT.PUT_LINE('PHASE 3: RETENTION ENGINE & LEGAL HOLD GATES');
    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');

    -- Test 07: Locate expired record for Alice (BROWSING_HISTORY: 25 days old vs 10-day rule)
    BEGIN
        SELECT DATA_ID INTO v_data_id_exp
        FROM USER_DATA
        WHERE USER_ID = v_alice_id AND CATEGORY_CODE = 'BROWSING_HISTORY' AND ROWNUM = 1;

        v_exp_flag := PKG_COMPLIANCE_ENGINE.IS_RETENTION_EXPIRED(v_data_id_exp);
        report_result('Gate Check: IS_RETENTION_EXPIRED (Expired record returns 1)', v_exp_flag = 1);
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            report_result('Gate Check: IS_RETENTION_EXPIRED (Expired record returns 1)', FALSE, 'No BROWSING_HISTORY record found for Alice');
    END;

    -- Test 08: Locate unexpired record for Bob (PHONE: 15 days old vs 365-day rule)
    BEGIN
        SELECT USER_ID INTO v_bob_id FROM APP_USERS WHERE EMAIL = 'nilesh.sanap@test.local';
        SELECT DATA_ID INTO v_data_id_unexp
        FROM USER_DATA
        WHERE USER_ID = v_bob_id AND CATEGORY_CODE = 'PHONE' AND ROWNUM = 1;

        v_exp_flag := PKG_COMPLIANCE_ENGINE.IS_RETENTION_EXPIRED(v_data_id_unexp);
        report_result('Gate Check: IS_RETENTION_EXPIRED (Active retention returns 0)', v_exp_flag = 0);
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            report_result('Gate Check: IS_RETENTION_EXPIRED (Active retention returns 0)', FALSE, 'No PHONE record found for Bob');
    END;

    -- Test 09: Locate record covered under active USER_LEVEL hold (Charlie Disputed)
    BEGIN
        SELECT DATA_ID INTO v_data_id_held
        FROM USER_DATA
        WHERE USER_ID = v_charlie_id AND ROWNUM = 1;

        v_hold_flag := PKG_COMPLIANCE_ENGINE.IS_ITEM_ON_HOLD(v_data_id_held);
        report_result('Gate Check: IS_ITEM_ON_HOLD (USER_LEVEL hold returns 1)', v_hold_flag = 1);
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            report_result('Gate Check: IS_ITEM_ON_HOLD (USER_LEVEL hold returns 1)', FALSE, 'No record found for Charlie');
    END;

    -- Test 10: Locate record covered under active CATEGORY_LEVEL hold (George MultiHold on PURCHASE_HISTORY)
    BEGIN
        SELECT USER_ID INTO v_george_id FROM APP_USERS WHERE EMAIL = 'vedant.joshi@test.local';
        SELECT DATA_ID INTO v_data_id_catheld
        FROM USER_DATA
        WHERE USER_ID = v_george_id AND CATEGORY_CODE = 'PURCHASE_HISTORY' AND ROWNUM = 1;

        v_hold_flag := PKG_COMPLIANCE_ENGINE.IS_ITEM_ON_HOLD(v_data_id_catheld);
        report_result('Gate Check: IS_ITEM_ON_HOLD (CATEGORY_LEVEL hold returns 1)', v_hold_flag = 1);
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            report_result('Gate Check: IS_ITEM_ON_HOLD (CATEGORY_LEVEL hold returns 1)', FALSE, 'No PURCHASE_HISTORY record found for George');
    END;

    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');
    DBMS_OUTPUT.PUT_LINE('PHASE 4: WORKFLOW LIFECYCLE (SUBMIT -> EVALUATE -> SIMULATE -> PURGE)');
    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');

    -- Setup an isolated, deterministic test user and items
    DECLARE
        v_flow_user_id   NUMBER;
        v_item_exp       NUMBER;
        v_item_unexp     NUMBER;
        v_item_held      NUMBER;
        v_flow_hold_id   NUMBER;
        v_flow_req_id    NUMBER;
        v_req_status     VARCHAR2(20);
        v_approved_cnt   NUMBER;
        v_retained_cnt   NUMBER;
        v_purged_val     VARCHAR2(1000);
        v_unpurged_val   VARCHAR2(1000);
        v_purged_flag    NUMBER;
        v_audit_sim_cnt  NUMBER;
        v_reblock_hit    BOOLEAN;
    BEGIN
        SAVEPOINT sp_lifecycle_fixture;

        -- 1. Create temporary test user
        INSERT INTO APP_USERS (FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, ACCOUNT_STATUS)
        VALUES ('Test Harness Subject', 'test.harness.subject@aurora.internal', 'USER', 'test_hash', 'ACTIVE')
        RETURNING USER_ID INTO v_flow_user_id;

        -- 2. Create item 1: Expired (BROWSING_HISTORY, 10 days retention, anchor date 30 days ago)
        INSERT INTO USER_DATA (USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
        VALUES (v_flow_user_id, 'BROWSING_HISTORY', 'Telemetry: Visited /products/search', CURRENT_TIMESTAMP - INTERVAL '30' DAY, CURRENT_TIMESTAMP - INTERVAL '30' DAY, 0)
        RETURNING DATA_ID INTO v_item_exp;

        -- 3. Create item 2: Active statutory retention (PHONE, 365 days retention, anchor date 5 days ago)
        INSERT INTO USER_DATA (USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
        VALUES (v_flow_user_id, 'PHONE', '+1-555-TEST-99', CURRENT_TIMESTAMP - INTERVAL '5' DAY, CURRENT_TIMESTAMP - INTERVAL '5' DAY, 0)
        RETURNING DATA_ID INTO v_item_unexp;

        -- 4. Create item 3: Frozen by Legal Hold (PURCHASE_HISTORY)
        INSERT INTO USER_DATA (USER_ID, CATEGORY_CODE, DATA_VALUE, CREATED_AT, ANCHOR_DATE, IS_PURGED)
        VALUES (v_flow_user_id, 'PURCHASE_HISTORY', 'Invoice #INV-TEST-001 ($50.00)', CURRENT_TIMESTAMP - INTERVAL '100' DAY(3), CURRENT_TIMESTAMP - INTERVAL '100' DAY(3), 0)
        RETURNING DATA_ID INTO v_item_held;

        -- 5. Apply Category-Level Hold on PURCHASE_HISTORY for test user
        PKG_RULE_MANAGER.CREATE_LEGAL_HOLD(
            P_USER_ID       => v_flow_user_id,
            P_HOLD_SCOPE    => 'CATEGORY_LEVEL',
            P_CATEGORY_CODE => 'PURCHASE_HISTORY',
            P_DATA_ID       => NULL,
            P_HOLD_REASON   => 'Test Harness Temporary Freeze',
            P_ADMIN_ID      => v_admin_id,
            P_HOLD_ID       => v_flow_hold_id
        );

        -- Test 11: Submit Erasure Request
        PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST(
            P_USER_ID    => v_flow_user_id,
            P_REASON     => 'Right to be forgotten test request',
            P_REQUEST_ID => v_flow_req_id
        );

        SELECT REQUEST_STATUS INTO v_req_status FROM DELETION_REQUESTS WHERE REQUEST_ID = v_flow_req_id;
        report_result('Workflow Step 1: SUBMIT_REQUEST (Status PENDING, items snapshotted)', v_req_status = 'PENDING');

        -- Test 12: Evaluate Items
        PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS(
            P_REQUEST_ID  => v_flow_req_id,
            P_REVIEWER_ID => v_admin_id
        );

        SELECT COUNT(*) INTO v_approved_cnt FROM DELETION_REQUEST_ITEMS WHERE REQUEST_ID = v_flow_req_id AND ITEM_STATUS = 'APPROVED';
        SELECT COUNT(*) INTO v_retained_cnt FROM DELETION_REQUEST_ITEMS WHERE REQUEST_ID = v_flow_req_id AND ITEM_STATUS = 'RETAINED';
        SELECT REQUEST_STATUS INTO v_req_status FROM DELETION_REQUESTS WHERE REQUEST_ID = v_flow_req_id;

        report_result('Workflow Step 2: EVALUATE_ITEMS (1 Approved, 2 Retained, Status PROCESSING)', 
                      (v_approved_cnt = 1 AND v_retained_cnt = 2 AND v_req_status = 'PROCESSING'));

        -- Test 13: Dry-Run Simulation (Must NOT alter USER_DATA)
        PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING(
            P_REQUEST_ID  => v_flow_req_id,
            P_OPERATOR_ID => v_admin_id,
            P_DRY_RUN     => 'TRUE'
        );

        SELECT DATA_VALUE INTO v_purged_val FROM USER_DATA WHERE DATA_ID = v_item_exp;
        SELECT COUNT(*) INTO v_audit_sim_cnt FROM AUDIT_LOGS WHERE REQUEST_ID = v_flow_req_id AND ACTION_TYPE = 'DRY_RUN_PROCESSED';

        report_result('Workflow Step 3: DRY RUN Simulation (USER_DATA unaltered, audit logged)', 
                      (v_purged_val = 'Telemetry: Visited /products/search' AND v_audit_sim_cnt > 0));

        -- Test 14: Live Execution — Soft-Purge Anonymization of Eligible Item
        PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING(
            P_REQUEST_ID  => v_flow_req_id,
            P_OPERATOR_ID => v_admin_id,
            P_DRY_RUN     => 'FALSE'
        );

        SELECT DATA_VALUE, IS_PURGED INTO v_purged_val, v_purged_flag FROM USER_DATA WHERE DATA_ID = v_item_exp;
        report_result('Workflow Step 4A: Soft-Purge (Eligible DATA_VALUE redacted, IS_PURGED=1)', 
                      (v_purged_val = '[PURGED_RTBF_VERIFIED]' AND v_purged_flag = 1));

        -- Test 15: Live Execution — Preservation of Retained Records
        SELECT DATA_VALUE, IS_PURGED INTO v_unpurged_val, v_purged_flag FROM USER_DATA WHERE DATA_ID = v_item_unexp;
        report_result('Workflow Step 4B: Statutory Preservation (Retained data untouched)', 
                      (v_unpurged_val = '+1-555-TEST-99' AND v_purged_flag = 0));

        -- Test 16: Live Execution — Request Completion & Prevention of Repeated Execution
        SELECT REQUEST_STATUS INTO v_req_status FROM DELETION_REQUESTS WHERE REQUEST_ID = v_flow_req_id;
        v_reblock_hit := FALSE;
        BEGIN
            -- Attempting to re-execute completed request must fail
            PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING(
                P_REQUEST_ID  => v_flow_req_id,
                P_OPERATOR_ID => v_admin_id,
                P_DRY_RUN     => 'FALSE'
            );
        EXCEPTION
            WHEN OTHERS THEN
                IF SQLCODE = -20030 THEN
                    v_reblock_hit := TRUE;
                END IF;
        END;
        report_result('Workflow Step 4C: Request Completion (COMPLETED status, repeated run blocked)', 
                      (v_req_status = 'COMPLETED' AND v_reblock_hit));

        -- Post-test cleanup of temporary test user fixture via savepoint rollback
        -- (Preserves referential integrity and avoids violating immutable audit FKs)
        ROLLBACK TO SAVEPOINT sp_lifecycle_fixture;

    END;

    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');
    DBMS_OUTPUT.PUT_LINE('PHASE 5: IMMUTABILITY & AUDIT TRIGGER VERIFICATION');
    DBMS_OUTPUT.PUT_LINE('--------------------------------------------------------------------');

    -- Test 17: Verify AUDIT_LOGS rejects UPDATE & DELETE (ORA-20050)
    v_exception_hit := FALSE;
    DECLARE
        v_upd_blocked BOOLEAN := FALSE;
        v_del_blocked BOOLEAN := FALSE;
    BEGIN
        -- Test UPDATE rejection
        BEGIN
            UPDATE AUDIT_LOGS
            SET ACTION_DETAILS = 'Malicious Tampering Attempt'
            WHERE ROWNUM = 1;
        EXCEPTION
            WHEN OTHERS THEN
                IF SQLCODE = -20050 THEN
                    v_upd_blocked := TRUE;
                END IF;
        END;

        -- Test DELETE rejection
        BEGIN
            DELETE FROM AUDIT_LOGS WHERE ROWNUM = 1;
        EXCEPTION
            WHEN OTHERS THEN
                IF SQLCODE = -20050 THEN
                    v_del_blocked := TRUE;
                END IF;
        END;

        report_result('TRG_AUDIT_LOGS_IMMUTABLE (Prohibits UPDATE & DELETE via ORA-20050)', (v_upd_blocked AND v_del_blocked));
    END;

    -- Test 18: Automatic Audit Trail Generation on Policy Updates
    DECLARE
        v_prior_audit_count NUMBER;
        v_post_audit_count  NUMBER;
        v_orig_days         NUMBER;
    BEGIN
        SELECT RETENTION_DAYS INTO v_orig_days FROM RETENTION_RULES WHERE CATEGORY_CODE = 'WISHLIST';
        SELECT COUNT(*) INTO v_prior_audit_count FROM AUDIT_LOGS WHERE ACTION_TYPE = 'RULE_UPDATED';

        -- Update rule via package
        PKG_RULE_MANAGER.SET_RETENTION_RULE(
            P_CATEGORY_CODE  => 'WISHLIST',
            P_RETENTION_DAYS => 5,
            P_IS_ACTIVE      => 1,
            P_ADMIN_ID       => v_admin_id,
            P_UPDATE_REASON  => 'Automated test suite policy adjustment'
        );

        SELECT COUNT(*) INTO v_post_audit_count FROM AUDIT_LOGS WHERE ACTION_TYPE = 'RULE_UPDATED';

        -- Restore original rule value
        PKG_RULE_MANAGER.SET_RETENTION_RULE(
            P_CATEGORY_CODE  => 'WISHLIST',
            P_RETENTION_DAYS => v_orig_days,
            P_IS_ACTIVE      => 1,
            P_ADMIN_ID       => v_admin_id,
            P_UPDATE_REASON  => 'Restored original retention rule after test'
        );

        report_result('TRG_RETENTION_RULES_AUDIT (Policy update triggers automatic audit record)', 
                      (v_post_audit_count > v_prior_audit_count));
    END;

    DBMS_OUTPUT.PUT_LINE('====================================================================');
    DBMS_OUTPUT.PUT_LINE('TEST SUITE EXECUTION SUMMARY');
    DBMS_OUTPUT.PUT_LINE('====================================================================');
    DBMS_OUTPUT.PUT_LINE('Total Tests Executed : ' || v_total_tests);
    DBMS_OUTPUT.PUT_LINE('Total Tests Passed   : ' || v_passed_tests);
    DBMS_OUTPUT.PUT_LINE('Total Tests Failed   : ' || v_failed_tests);

    IF v_failed_tests = 0 THEN
        DBMS_OUTPUT.PUT_LINE('RESULT: ALL 18 TESTS PASSED SUCCESSFULLY (100% SPECIFICATION COMPLIANCE)');
    ELSE
        DBMS_OUTPUT.PUT_LINE('RESULT: COMPLIANCE TEST FAILURES DETECTED - REVIEW FAILED ASSERTIONS');
    END IF;
    DBMS_OUTPUT.PUT_LINE('====================================================================');

END;
/
