-- ====================================================================
-- AURORA LEDGER: DATABASE AUDIT & IMMUTABILITY TRIGGERS
-- Project: Automated Right to Be Forgotten Compliance Engine
-- Schema:  AURORA_APP (Oracle AI Database 26ai Free)
-- File:    database/triggers/01_audit_triggers.sql
-- Purpose: Enforces append-only immutability on AUDIT_LOGS and captures
--          automatic audit trails on policy and hold modifications.
-- ====================================================================

SET DEFINE OFF;

-- ====================================================================
-- 1. TRIGGER: TRG_AUDIT_LOGS_IMMUTABLE
-- Guarantees that compliance audit entries cannot be modified or deleted
-- by standard database sessions or applications (enforcing ORA-20050).
-- ====================================================================
CREATE OR REPLACE TRIGGER TRG_AUDIT_LOGS_IMMUTABLE
BEFORE UPDATE OR DELETE ON AUDIT_LOGS
FOR EACH ROW
BEGIN
    RAISE_APPLICATION_ERROR(
        -20050,
        'Compliance Violation: AUDIT_LOGS is an append-only immutable ledger. Modification (UPDATE) and deletion (DELETE) are prohibited.'
    );
END;
/

-- ====================================================================
-- 2. TRIGGER: TRG_RETENTION_RULES_AUDIT
-- Automatically captures policy modifications into AUDIT_LOGS.
-- ====================================================================
CREATE OR REPLACE TRIGGER TRG_RETENTION_RULES_AUDIT
AFTER INSERT OR UPDATE OR DELETE ON RETENTION_RULES
FOR EACH ROW
DECLARE
    V_ACTION_TYPE    VARCHAR2(50);
    V_ACTION_DETAILS VARCHAR2(500);
    V_ACTOR_ID       NUMBER;
    V_REASON         VARCHAR2(300);
BEGIN
    IF INSERTING THEN
        V_ACTION_TYPE    := 'RULE_UPDATED';
        V_ACTION_DETAILS := 'Created retention rule for ' || :NEW.CATEGORY_CODE || ' (' || :NEW.RETENTION_DAYS || ' days, active=' || :NEW.IS_ACTIVE || ')';
        V_ACTOR_ID       := :NEW.UPDATED_BY;
        V_REASON         := :NEW.POLICY_PURPOSE;
    ELSIF UPDATING THEN
        V_ACTION_TYPE    := 'RULE_UPDATED';
        V_ACTION_DETAILS := 'Updated retention rule for ' || :NEW.CATEGORY_CODE || ': Days (' || :OLD.RETENTION_DAYS || ' -> ' || :NEW.RETENTION_DAYS || '), active (' || :OLD.IS_ACTIVE || ' -> ' || :NEW.IS_ACTIVE || ')';
        V_ACTOR_ID       := :NEW.UPDATED_BY;
        V_REASON         := :NEW.POLICY_PURPOSE;
    ELSIF DELETING THEN
        V_ACTION_TYPE    := 'RULE_UPDATED';
        V_ACTION_DETAILS := 'Deleted retention rule for ' || :OLD.CATEGORY_CODE;
        V_ACTOR_ID       := NULL;
        V_REASON         := 'Rule removed from system.';
    END IF;

    INSERT INTO AUDIT_LOGS (
        REQUEST_ID,
        ACTION_TYPE,
        ACTION_DETAILS,
        ACTION_TIMESTAMP,
        ACTOR_USER_ID,
        ACTION_REASON
    ) VALUES (
        NULL,
        V_ACTION_TYPE,
        V_ACTION_DETAILS,
        CURRENT_TIMESTAMP,
        V_ACTOR_ID,
        V_REASON
    );
END;
/

-- ====================================================================
-- 3. TRIGGER: TRG_LEGAL_HOLDS_AUDIT
-- Captures state transitions on legal holds directly into AUDIT_LOGS.
-- ====================================================================
CREATE OR REPLACE TRIGGER TRG_LEGAL_HOLDS_AUDIT
AFTER INSERT OR UPDATE ON LEGAL_HOLDS
FOR EACH ROW
DECLARE
    V_ACTION_TYPE    VARCHAR2(50);
    V_ACTION_DETAILS VARCHAR2(500);
    V_ACTOR_ID       NUMBER;
    V_REASON         VARCHAR2(300);
BEGIN
    IF INSERTING THEN
        V_ACTION_TYPE    := 'HOLD_CREATED';
        V_ACTION_DETAILS := 'Created ' || :NEW.HOLD_SCOPE || ' hold on user ' || :NEW.USER_ID || ' (Hold ID: ' || :NEW.HOLD_ID || ')';
        V_ACTOR_ID       := :NEW.CREATED_BY;
        V_REASON         := :NEW.HOLD_REASON;
    ELSIF UPDATING AND :OLD.HOLD_STATUS != :NEW.HOLD_STATUS THEN
        IF :NEW.HOLD_STATUS = 'RELEASED' THEN
            V_ACTION_TYPE    := 'HOLD_RELEASED';
            V_ACTION_DETAILS := 'Released ' || :NEW.HOLD_SCOPE || ' hold ID: ' || :NEW.HOLD_ID || ' on user ' || :NEW.USER_ID;
            V_ACTOR_ID       := :NEW.RELEASED_BY;
            V_REASON         := :NEW.RELEASE_REASON;
        ELSE
            V_ACTION_TYPE    := 'HOLD_CREATED';
            V_ACTION_DETAILS := 'Re-activated hold ID: ' || :NEW.HOLD_ID;
            V_ACTOR_ID       := :NEW.CREATED_BY;
            V_REASON         := :NEW.HOLD_REASON;
        END IF;
    ELSE
        RETURN;
    END IF;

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
        NULL,
        V_ACTION_TYPE,
        V_ACTION_DETAILS,
        CURRENT_TIMESTAMP,
        V_ACTOR_ID,
        :NEW.USER_ID,
        :NEW.DATA_ID,
        V_REASON
    );
END;
/
