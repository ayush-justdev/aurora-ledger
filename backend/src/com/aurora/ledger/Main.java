package com.aurora.ledger;

import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.http.AuroraHttpServer;

import java.io.IOException;

/**
 * Main application entrypoint for the AURORA LEDGER backend service.
 */
public final class Main {

    private static final String VERSION = "1.0.0";

    public static void main(String[] args) {
        printBanner();

        // 1. Load configuration
        DatabaseConfig config = DatabaseConfig.load();
        System.out.println("[CONFIG] Server Port:        " + config.getServerPort());
        System.out.println("[CONFIG] Database Target:    " + config.getJdbcUrl());
        System.out.println("[CONFIG] Database User:      " + config.getUser());
        System.out.println("[CONFIG] Password Supplied:  " + (config.getPassword() != null && !config.getPassword().isEmpty()));

        // 2. Initialize connection factory
        ConnectionFactory connectionFactory = ConnectionFactory.initialize(config);
        System.out.println("[INIT] Oracle JDBC Driver:   " + (connectionFactory.isDriverLoaded() ? "Loaded (oracle.jdbc.OracleDriver)" : "NOT LOADED"));
        if (!connectionFactory.isDriverLoaded()) {
            System.err.println("[WARN] " + connectionFactory.getDriverLoadError());
        }

        // 3. Start HTTP Server
        int port = config.getServerPort();
        try {
            AuroraHttpServer server = new AuroraHttpServer(port, connectionFactory);
            server.start();

            System.out.println("--------------------------------------------------------------------");
            System.out.println("[READY] Aurora Ledger HTTP REST Service is active!");
            System.out.println("[READY] Health Check Endpoint:  http://localhost:" + port + "/api/health");
            System.out.println("[READY] Auth Endpoints:         /api/auth/login, /api/auth/logout, /api/auth/me");
            System.out.println("[READY] User Privacy Portal:    /api/user/dashboard, /api/user/data, /api/user/requests, /api/user/retention-info");
            System.out.println("[READY] Admin Governance:       /api/admin/kpis, /api/admin/requests, /api/admin/users");
            System.out.println("[READY] Compliance Operations:  /api/admin/requests/{id}/evaluate, /api/admin/requests/{id}/process");
            System.out.println("[READY] Policy & Legal Holds:   /api/admin/retention-rules, /api/admin/legal-holds, /api/admin/audit-logs");
            System.out.println("[READY] Press Ctrl+C to terminate the server.");
            System.out.println("--------------------------------------------------------------------");

            // Register shutdown hook
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n[SHUTDOWN] Stopping Aurora Ledger HTTP server...");
                server.stop(1);
                System.out.println("[SHUTDOWN] Server stopped successfully.");
            }));

        } catch (IOException e) {
            System.err.println("[ERROR] Failed to start HTTP server on port " + port + ": " + e.getMessage());
            if (e.getMessage() != null && (e.getMessage().contains("loopback") || e.getMessage().contains("Permission denied"))) {
                System.err.println("[NOTE] Java NIO loopback pipe initialization was blocked by the OS sandbox isolation policy.");
                System.err.println("[NOTE] To run the live HTTP REST server and serve requests, launch run.bat in a standard host command prompt.");
            }
            System.exit(1);
        }
    }

    private static void printBanner() {
        System.out.println("====================================================================");
        System.out.println("       AURORA LEDGER - Privacy & RTBF Compliance Engine");
        System.out.println("                     Version: " + VERSION);
        System.out.println("====================================================================");
    }
}
