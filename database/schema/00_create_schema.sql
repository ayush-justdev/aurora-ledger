-- ====================================================================
-- AURORA LEDGER: SCHEMA PROVISIONING SCRIPT
-- Target Service: FREEPDB1
-- Target Schema:  AURORA_APP
-- Description:    Provisions dedicated, isolated application schema user
--                 with least-privilege role assignments.
-- Execution:      Execute as SYSDBA or PDB Administrator (e.g. SYSTEM).
-- Security Note:  Prompts the executing DBA for the password securely.
--                 Never store plaintext credentials in source control.
-- ====================================================================

SET ECHO OFF;
SET FEEDBACK ON;
SET SERVEROUTPUT ON;

-- Ensure connected to correct Pluggable Database
ALTER SESSION SET CONTAINER = FREEPDB1;

PROMPT ====================================================================
PROMPT AURORA LEDGER: PROVISIONING APPLICATION SCHEMA (AURORA_APP)
PROMPT ====================================================================

-- Check if user already exists
DECLARE
    v_user_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_user_count FROM dba_users WHERE username = 'AURORA_APP';
    IF v_user_count > 0 THEN
        DBMS_OUTPUT.PUT_LINE('NOTICE: Schema AURORA_APP already exists in FREEPDB1.');
    ELSE
        DBMS_OUTPUT.PUT_LINE('Schema AURORA_APP does not exist. Ready for provisioning.');
    END IF;
END;
/

-- Prompt the DBA for a secure password if user does not exist
-- (In automated CI/CD pipelines, supply &aurora_app_password via define)
ACCEPT aurora_app_password CHAR PROMPT 'Enter secure password for new user AURORA_APP: ' HIDE

DECLARE
    v_user_count NUMBER;
    v_password   VARCHAR2(128) := '&aurora_app_password';
BEGIN
    SELECT COUNT(*) INTO v_user_count FROM dba_users WHERE username = 'AURORA_APP';
    IF v_user_count = 0 THEN
        IF TRIM(v_password) IS NULL THEN
            RAISE_APPLICATION_ERROR(-20001, 'Password cannot be empty. Provisioning aborted.');
        END IF;

        EXECUTE IMMEDIATE 'CREATE USER AURORA_APP IDENTIFIED BY "' || v_password || '" ' ||
                          'DEFAULT TABLESPACE USERS ' ||
                          'TEMPORARY TABLESPACE TEMP ' ||
                          'QUOTA 200M ON USERS ' ||
                          'ACCOUNT UNLOCK';
        DBMS_OUTPUT.PUT_LINE('SUCCESS: User AURORA_APP created in FREEPDB1.');
    END IF;
END;
/

-- Clear sensitive password substitution variable from SQL*Plus memory
UNDEFINE aurora_app_password;

-- Grant standard least-privilege developer roles
GRANT CREATE SESSION TO AURORA_APP;
GRANT CREATE TABLE TO AURORA_APP;
GRANT CREATE VIEW TO AURORA_APP;
GRANT CREATE SEQUENCE TO AURORA_APP;
GRANT CREATE PROCEDURE TO AURORA_APP;
GRANT CREATE TRIGGER TO AURORA_APP;

PROMPT Grants successfully assigned to AURORA_APP.
PROMPT ====================================================================
PROMPT Schema provisioning script completed.
PROMPT ====================================================================
