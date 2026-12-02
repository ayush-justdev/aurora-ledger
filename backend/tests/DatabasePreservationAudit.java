package com.aurora.ledger;

import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.db.ConnectionFactory;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Read-Only Database Preservation & Schema Audit for AURORA LEDGER (Task 5).
 * Strictly read-only queries against AURORA_APP and verification of CP_PROJECT.
 */
public final class DatabasePreservationAudit {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER — Task 5 Read-Only Database Preservation Audit");
        System.out.println("====================================================================");

        DatabaseConfig config = DatabaseConfig.load();
        ConnectionFactory factory = ConnectionFactory.initialize(config);

        try (Connection conn = factory.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            System.out.println("Connected to: " + meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion());
            System.out.println("Current User: " + meta.getUserName());

            // 1. AURORA_APP Table Row Counts
            System.out.println("\n--- 1. AURORA_APP Table Row Counts ---");
            String[] tables = {
                "APP_USERS", "DATA_CATEGORIES", "RETENTION_RULES", "LEGAL_HOLDS",
                "USER_DATA", "DELETION_REQUESTS", "DELETION_REQUEST_ITEMS", "AUDIT_LOGS"
            };
            for (String tbl : tables) {
                try (PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM " + tbl);
                     ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        System.out.printf("  %-25s : %d rows%n", tbl, rs.getInt(1));
                    }
                }
            }

            // 2. Personal Data Preservation & Deletion Verification
            System.out.println("\n--- 2. USER_DATA Preservation Check ---");
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT " +
                    "  COUNT(*) AS total_records, " +
                    "  COUNT(CASE WHEN DATA_VALUE = '[PURGED_RTBF_VERIFIED]' THEN 1 END) AS purged_values " +
                    "FROM USER_DATA");
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    System.out.printf("  Total Records:    %d%n", rs.getInt("total_records"));
                    System.out.printf("  Purged Values:    %d ([PURGED_RTBF_VERIFIED])%n", rs.getInt("purged_values"));
                }
            }

            // 3. Retention Policies Status
            System.out.println("\n--- 3. Retention Policies Status ---");
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT c.CATEGORY_CODE, c.DEFAULT_RETENTION_DAYS, r.RETENTION_DAYS, r.IS_ACTIVE, r.UPDATED_AT " +
                    "FROM DATA_CATEGORIES c " +
                    "LEFT JOIN RETENTION_RULES r ON c.CATEGORY_CODE = r.CATEGORY_CODE " +
                    "ORDER BY c.CATEGORY_CODE");
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String cat = rs.getString("CATEGORY_CODE");
                    int defDays = rs.getInt("DEFAULT_RETENTION_DAYS");
                    int curDays = rs.getInt("RETENTION_DAYS");
                    int active = rs.getInt("IS_ACTIVE");
                    String upAt = rs.getString("UPDATED_AT");
                    System.out.printf("  %-26s Default: %4d days | Current: %4d days | Active: %d | Updated: %s%n",
                            cat, defDays, curDays, active, upAt);
                }
            }

            // 4. Legal Holds Inventory
            System.out.println("\n--- 4. Legal Holds Status & History ---");
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT HOLD_ID, USER_ID, HOLD_SCOPE, HOLD_STATUS, HOLD_REASON, CREATED_BY, RELEASED_BY, STARTS_AT, ENDS_AT " +
                    "FROM LEGAL_HOLDS ORDER BY HOLD_ID ASC");
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("  Hold #%-2d | User %-2d | Scope: %-14s | Status: %-8s | CreatedBy: %d | ReleasedBy: %s | Reason: %s%n",
                            rs.getLong("HOLD_ID"),
                            rs.getLong("USER_ID"),
                            rs.getString("HOLD_SCOPE"),
                            rs.getString("HOLD_STATUS"),
                            rs.getLong("CREATED_BY"),
                            rs.getString("RELEASED_BY") != null ? rs.getString("RELEASED_BY") : "N/A",
                            rs.getString("HOLD_REASON"));
                }
            }

            // 5. Deletion Requests & Items Status
            System.out.println("\n--- 5. Deletion Requests & Items ---");
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT r.REQUEST_ID, r.USER_ID, r.REQUEST_STATUS, r.REQUEST_DATE, r.REASON, " +
                    "       COUNT(i.REQUEST_ITEM_ID) AS item_count, " +
                    "       COUNT(CASE WHEN i.ITEM_STATUS = 'APPROVED' THEN 1 END) AS approved_items, " +
                    "       COUNT(CASE WHEN i.ITEM_STATUS = 'RETAINED' THEN 1 END) AS retained_items, " +
                    "       COUNT(CASE WHEN i.ITEM_STATUS = 'PURGED' THEN 1 END) AS purged_items " +
                    "FROM DELETION_REQUESTS r " +
                    "LEFT JOIN DELETION_REQUEST_ITEMS i ON r.REQUEST_ID = i.REQUEST_ID " +
                    "GROUP BY r.REQUEST_ID, r.USER_ID, r.REQUEST_STATUS, r.REQUEST_DATE, r.REASON " +
                    "ORDER BY r.REQUEST_ID ASC");
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("  Request #%-2d | User: %-2d | Status: %-10s | Items: %d (Appr:%d, Ret:%d, Purg:%d) | Reason: %s%n",
                            rs.getLong("REQUEST_ID"),
                            rs.getLong("USER_ID"),
                            rs.getString("REQUEST_STATUS"),
                            rs.getInt("item_count"),
                            rs.getInt("approved_items"),
                            rs.getInt("retained_items"),
                            rs.getInt("purged_items"),
                            rs.getString("REASON"));
                }
            }

            // 6. Audit Trail Volume & Recent Entries
            System.out.println("\n--- 6. Audit Log Summary ---");
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT ACTION_TYPE, COUNT(*) AS cnt FROM AUDIT_LOGS GROUP BY ACTION_TYPE ORDER BY cnt DESC");
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("  Action: %-25s : %d entries%n", rs.getString("ACTION_TYPE"), rs.getInt("cnt"));
                }
            }

            // 7. Object Validity in AURORA_APP
            System.out.println("\n--- 7. AURORA_APP Object Validity ---");
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT OBJECT_TYPE, STATUS, COUNT(*) AS cnt " +
                    "FROM USER_OBJECTS " +
                    "GROUP BY OBJECT_TYPE, STATUS " +
                    "ORDER BY OBJECT_TYPE, STATUS");
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("  %-20s | Status: %-8s | Count: %d%n",
                            rs.getString("OBJECT_TYPE"), rs.getString("STATUS"), rs.getInt("cnt"));
                }
            }

            // 8. Historical CP_PROJECT Schema Untouched Verification
            System.out.println("\n--- 8. Historical CP_PROJECT Schema Check ---");
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT TABLE_NAME, NUM_ROWS FROM ALL_TABLES WHERE OWNER = 'CP_PROJECT' ORDER BY TABLE_NAME");
                 ResultSet rs = stmt.executeQuery()) {
                int cpTableCount = 0;
                while (rs.next()) {
                    cpTableCount++;
                    System.out.printf("  CP_PROJECT Table: %-25s (Reported Rows: %s)%n",
                            rs.getString("TABLE_NAME"), rs.getString("NUM_ROWS"));
                }
                System.out.printf("  Total CP_PROJECT Tables visible: %d%n", cpTableCount);
            } catch (SQLException e) {
                System.out.println("  Note: Direct query to ALL_TABLES for CP_PROJECT returned: " + e.getMessage());
            }

            System.out.println("\n====================================================================");
            System.out.println("  AUDIT COMPLETE: All checks performed successfully.");
            System.out.println("====================================================================");
        } catch (SQLException e) {
            System.err.println("[ERROR] Database audit failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
