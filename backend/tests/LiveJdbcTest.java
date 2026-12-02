package com.aurora.ledger;

import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.db.ConnectionFactory.ConnectionStatus;

/**
 * Dedicated live test probe verifying JDBC connectivity against Oracle AI Database 26ai Free.
 */
public final class LiveJdbcTest {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER - Live JDBC Connectivity Probe");
        System.out.println("====================================================================");

        DatabaseConfig config = DatabaseConfig.load();
        System.out.println("Config Loaded: " + config.toMaskedString());
        System.out.println("Config Valid:  " + config.isValid());
        if (!config.isValid()) {
            System.out.println("Validation Errors: " + config.validate());
        }

        ConnectionFactory factory = ConnectionFactory.initialize(config);
        System.out.println("Driver Loaded: " + factory.isDriverLoaded());

        System.out.println("Executing testConnection() probe (SELECT 1 FROM DUAL)...");
        ConnectionStatus status = factory.testConnection();

        System.out.println("Probe Connected:    " + status.isConnected());
        System.out.println("Response Time:      " + status.getResponseTimeMs() + " ms");
        System.out.println("Product Name:       " + status.getDatabaseProductName());
        System.out.println("Product Version:    " + status.getDatabaseProductVersion());
        System.out.println("Diagnostic Message: " + status.getMessage());
        System.out.println("====================================================================");

        if (!status.isConnected()) {
            System.exit(1);
        }
    }
}
