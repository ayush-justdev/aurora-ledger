package com.aurora.ledger;

import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.db.ConnectionFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

public final class EvidenceReconciliationAudit {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER — Task 5.2 Evidence Reconciliation Audit");
        System.out.println("====================================================================");

        DatabaseConfig config = DatabaseConfig.load();
        ConnectionFactory factory = ConnectionFactory.initialize(config);

        try (Connection conn = factory.getConnection()) {
            // 1. Audit Logs Chronological Inspection
            System.out.println("\n--- 1. Chronological AUDIT_LOGS Dump ---");
            String sqlAudit = "SELECT LOG_ID, ACTION_TYPE, ACTION_DETAILS, ACTION_TIMESTAMP, ACTOR_USER_ID, AFFECTED_USER_ID, ACTION_REASON " +
                              "FROM AUDIT_LOGS ORDER BY LOG_ID ASC";
            try (PreparedStatement stmt = conn.prepareStatement(sqlAudit);
                 ResultSet rs = stmt.executeQuery()) {
                int totalLogs = 0;
                while (rs.next()) {
                    totalLogs++;
                    System.out.printf("[%2d] LOG_ID=%-3d | %-20s | Actor=%s | Affected=%s | Reason=%s%n",
                            totalLogs,
                            rs.getLong("LOG_ID"),
                            rs.getString("ACTION_TYPE"),
                            rs.getString("ACTOR_USER_ID"),
                            rs.getString("AFFECTED_USER_ID"),
                            rs.getString("ACTION_REASON"));
                    System.out.printf("     Details: %s%n", rs.getString("ACTION_DETAILS"));
                    System.out.printf("     Timestamp: %s%n", rs.getString("ACTION_TIMESTAMP"));
                }
                System.out.println("Total Audit Log Entries: " + totalLogs);
            }

            // 2. Request #1 Inspection
            System.out.println("\n--- 2. Request #1 Status & Metadata ---");
            try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM DELETION_REQUESTS WHERE REQUEST_ID = 1");
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    ResultSetMetaData md = rs.getMetaData();
                    for (int i = 1; i <= md.getColumnCount(); i++) {
                        System.out.printf("  %-20s : %s%n", md.getColumnName(i), rs.getString(i));
                    }
                }
            }

            // 3. Request #1 Items Inspection
            System.out.println("\n--- 3. Request #1 Associated Items ---");
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT REQUEST_ITEM_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, DECISION_REASON, REVIEWED_BY, REVIEWED_AT, PURGED_AT " +
                    "FROM DELETION_REQUEST_ITEMS WHERE REQUEST_ID = 1 ORDER BY REQUEST_ITEM_ID ASC");
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("  Item #%d | DataId=%-2d | Cat=%-18s | Status=%-10s | ReviewedBy=%s | ReviewedAt=%s | PurgedAt=%s%n",
                            rs.getLong("REQUEST_ITEM_ID"),
                            rs.getLong("DATA_ID"),
                            rs.getString("CATEGORY_CODE"),
                            rs.getString("ITEM_STATUS"),
                            rs.getString("REVIEWED_BY"),
                            rs.getString("REVIEWED_AT"),
                            rs.getString("PURGED_AT"));
                    System.out.printf("    Decision Reason: %s%n", rs.getString("DECISION_REASON"));
                }
            }

            // 4. Request #23 Inspection (Test Artifact)
            System.out.println("\n--- 4. Request #23 Status & Metadata (Test Artifact) ---");
            try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM DELETION_REQUESTS WHERE REQUEST_ID = 23");
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    ResultSetMetaData md = rs.getMetaData();
                    for (int i = 1; i <= md.getColumnCount(); i++) {
                        System.out.printf("  %-20s : %s%n", md.getColumnName(i), rs.getString(i));
                    }
                }
            }
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT REQUEST_ITEM_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, DECISION_REASON " +
                    "FROM DELETION_REQUEST_ITEMS WHERE REQUEST_ID = 23 ORDER BY REQUEST_ITEM_ID ASC");
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("  Item #%d | DataId=%-2d | Cat=%-18s | Status=%-10s | Decision=%s%n",
                            rs.getLong("REQUEST_ITEM_ID"),
                            rs.getLong("DATA_ID"),
                            rs.getString("CATEGORY_CODE"),
                            rs.getString("ITEM_STATUS"),
                            rs.getString("DECISION_REASON"));
                }
            }

        } catch (SQLException e) {
            System.err.println("[ERROR] Database check failed: " + e.getMessage());
            e.printStackTrace();
        }

        // 5. Inspect 6 Desktop Screenshot Files
        System.out.println("\n--- 5. Desktop Screenshot Artifact Inspection ---");
        String baseDir = "assets/screenshots";
        String[] files = {
            "hub_1366x768.png",
            "hub_1920x1080.png",
            "user_portal_1366x768.png",
            "user_portal_1920x1080.png",
            "admin_panel_1366x768.png",
            "admin_panel_1920x1080.png"
        };

        for (String fName : files) {
            File f = new File(baseDir, fName);
            System.out.println("File: " + fName);
            if (!f.exists()) {
                System.out.println("  STATUS: MISSING!");
                continue;
            }
            System.out.printf("  STATUS: PRESENT (%d bytes)%n", f.length());
            try {
                BufferedImage img = ImageIO.read(f);
                if (img != null) {
                    System.out.printf("  DIMENSIONS: %d × %d pixels%n", img.getWidth(), img.getHeight());
                    System.out.println("  USABILITY: VALID RENDER");
                } else {
                    System.out.println("  USABILITY: CORRUPTED (ImageIO returned null)");
                }
            } catch (Exception e) {
                System.out.println("  USABILITY: ERROR READING (" + e.getMessage() + ")");
            }
        }
        System.out.println("====================================================================");
    }
}
