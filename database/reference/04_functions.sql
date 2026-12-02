-- ====================================================================
-- AURORA LEDGER: HISTORICAL DATABASE REFERENCE - FUNCTIONS
-- Extracted from CP_PROJECT@FREEPDB1 (Read-Only Reference Artifact)
-- ====================================================================
-- --------------------------------------------------------------------
-- FUNCTION: CHECK_LEGAL_HOLD
-- --------------------------------------------------------------------
 CREATE OR REPLACE EDITIONABLE FUNCTION "CP_PROJECT"."CHECK_LEGAL_HOLD" ( P_DATA_ID IN NUMBER ) RETURN NUMBER IS V_USER_ID	 USER_DATA.USER_ID%TYPE; V_DATA_TYPE  USER_DATA.DATA_TYPE%TYPE; V_HOLD_COUNT NUMBER; BEGIN -- 1. Locate the data record to identify owner and data category SELECT USER_ID, DATA_TYPE INTO V_USER_ID, V_DATA_TYPE FROM USER_DATA WHERE DATA_ID = P_DATA_ID;  -- 2. Count active and effective legal holds for this user. -- A hold is legally active and effective if and only if: --	 a) HOLD_STATUS = 'ACTIVE' --	 b) STARTS_AT is either NULL or in the past/present (STARTS_AT <= CURRENT_TIMESTAMP) --	 c) ENDS_AT is either NULL or in the future (ENDS_AT > CURRENT_TIMESTAMP) -- Matching either: --	 - Specific item hold: DATA_ID = P_DATA_ID --	 - Category-level hold: DATA_ID IS NULL AND DATA_TYPE = V_DATA_TYPE SELECT COUNT(*) INTO V_HOLD_COUNT FROM LEGAL_HOLDS WHERE USER_ID = V_USER_ID AND HOLD_STATUS = 'ACTIVE' AND (STARTS_AT IS NULL OR STARTS_AT <= CURRENT_TIMESTAMP) AND (ENDS_AT IS NULL OR ENDS_AT > CURRENT_TIMESTAMP) AND ( DATA_ID = P_DATA_ID OR (DATA_ID IS NULL AND DATA_TYPE = V_DATA_TYPE) );  -- 3. Return 1 if at least one active hold protects this data, otherwise 0 IF V_HOLD_COUNT > 0 THEN RETURN 1; ELSE RETURN 0; END IF;  EXCEPTION WHEN NO_DATA_FOUND THEN RAISE_APPLICATION_ERROR( -20002, 'Data record not found with DATA_ID: ' || P_DATA_ID ); END CHECK_LEGAL_HOLD; /  

-- --------------------------------------------------------------------
-- FUNCTION: CHECK_RETENTION_ELIGIBILITY
-- --------------------------------------------------------------------
 CREATE OR REPLACE EDITIONABLE FUNCTION "CP_PROJECT"."CHECK_RETENTION_ELIGIBILITY" ( P_DATA_ID IN NUMBER ) RETURN NUMBER IS V_DATA_TYPE USER_DATA.DATA_TYPE%TYPE; V_CREATED_AT USER_DATA.CREATED_AT%TYPE; V_RETENTION_DAYS RETENTION_RULES.RETENTION_DAYS%TYPE; BEGIN -- Find the data record SELECT DATA_TYPE, CREATED_AT INTO V_DATA_TYPE, V_CREATED_AT FROM USER_DATA WHERE DATA_ID = P_DATA_ID;  -- Find its active retention rule SELECT RETENTION_DAYS INTO V_RETENTION_DAYS FROM RETENTION_RULES WHERE DATA_TYPE = V_DATA_TYPE AND IS_ACTIVE = 1;  -- Check whether the retention period has passed IF V_CREATED_AT <= CURRENT_TIMESTAMP - NUMTODSINTERVAL(V_RETENTION_DAYS, 'DAY') THEN RETURN 1; ELSE RETURN 0; END IF;  EXCEPTION WHEN NO_DATA_FOUND THEN RAISE_APPLICATION_ERROR( -20001, 'Data record or active retention rule not found.' ); END; /  


