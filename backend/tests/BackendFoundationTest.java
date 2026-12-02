package com.aurora.ledger;

import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.db.ConnectionFactory.ConnectionStatus;
import com.aurora.ledger.http.JsonUtil;

import java.util.List;

/**
 * Self-contained unit test suite verifying the AURORA LEDGER backend foundation components.
 */
public final class BackendFoundationTest {

    private static int totalTests = 0;
    private static int passedTests = 0;
    private static int failedTests = 0;

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER - Backend Foundation Unit Test Suite");
        System.out.println("====================================================================");

        testDatabaseConfigDefaults();
        testDatabaseConfigBuilder();
        testDatabaseConfigMasking();
        testDatabaseConfigValidation();
        testJsonUtilEscaping();
        testOracleDriverLoading();
        testConnectionFactoryDiagnosticHandling();
        testHealthJsonProperties();

        System.out.println("====================================================================");
        System.out.println("TEST RESULTS: " + passedTests + "/" + totalTests + " PASSED, " + failedTests + " FAILED");
        System.out.println("====================================================================");

        if (failedTests > 0) {
            System.exit(1);
        }
    }

    private static void assertTrue(String testName, boolean condition, String details) {
        totalTests++;
        if (condition) {
            passedTests++;
            System.out.println("[PASS] " + testName);
        } else {
            failedTests++;
            System.err.println("[FAIL] " + testName + " -> " + details);
        }
    }

    private static void testDatabaseConfigDefaults() {
        DatabaseConfig cfg = DatabaseConfig.load();
        assertTrue("DatabaseConfig Default Host", "localhost".equals(cfg.getHost()), "Expected localhost, got " + cfg.getHost());
        assertTrue("DatabaseConfig Default Port", cfg.getPort() == 1521, "Expected 1521, got " + cfg.getPort());
        assertTrue("DatabaseConfig Default Service", "FREEPDB1".equals(cfg.getServiceName()), "Expected FREEPDB1, got " + cfg.getServiceName());
        assertTrue("DatabaseConfig Default User", "AURORA_APP".equals(cfg.getUser()), "Expected AURORA_APP, got " + cfg.getUser());
        assertTrue("DatabaseConfig Default Server Port", cfg.getServerPort() == 8080, "Expected 8080, got " + cfg.getServerPort());
        assertTrue("DatabaseConfig Default JDBC URL", "jdbc:oracle:thin:@localhost:1521/FREEPDB1".equals(cfg.getJdbcUrl()), "Unexpected URL: " + cfg.getJdbcUrl());
    }

    private static void testDatabaseConfigBuilder() {
        DatabaseConfig custom = new DatabaseConfig.Builder()
            .host("db.internal")
            .port(1522)
            .serviceName("TESTPDB")
            .user("CUSTOM_USER")
            .serverPort(9090)
            .build();

        assertTrue("DatabaseConfig Custom Host", "db.internal".equals(custom.getHost()), "Host mismatch");
        assertTrue("DatabaseConfig Custom Port", custom.getPort() == 1522, "Port mismatch");
        assertTrue("DatabaseConfig Custom URL", "jdbc:oracle:thin:@db.internal:1522/TESTPDB".equals(custom.getJdbcUrl()), "URL mismatch");
        assertTrue("DatabaseConfig Custom Server Port", custom.getServerPort() == 9090, "Server port mismatch");
    }

    private static void testDatabaseConfigMasking() {
        DatabaseConfig cfg = new DatabaseConfig.Builder()
            .password("SensitiveSecret#123")
            .build();

        String masked = cfg.toMaskedString();
        assertTrue("DatabaseConfig Masking Excludes Password", !masked.contains("SensitiveSecret#123"), "Masked string contains password!");
        assertTrue("DatabaseConfig Masking Flags Password Set", masked.contains("passwordSet=true"), "Expected passwordSet=true");
    }

    private static void testDatabaseConfigValidation() {
        DatabaseConfig incomplete = new DatabaseConfig.Builder()
            .user("")
            .password("")
            .build();

        List<String> errors = incomplete.validate();
        assertTrue("DatabaseConfig Incomplete Has Errors", !errors.isEmpty(), "Expected validation errors for empty user/password");
        assertTrue("DatabaseConfig Incomplete User Error", errors.stream().anyMatch(e -> e.contains("AURORA_DB_USER")), "Expected username error");
        assertTrue("DatabaseConfig Incomplete Password Error", errors.stream().anyMatch(e -> e.contains("AURORA_DB_PASSWORD")), "Expected password error");
    }

    private static void testJsonUtilEscaping() {
        String input = "Hello \"World\"\nLine 2\tTabbed \\Backslash";
        String escaped = JsonUtil.escape(input);
        assertTrue("JsonUtil Escaping Quotes", escaped.contains("\\\"World\\\""), "Quotes not escaped");
        assertTrue("JsonUtil Escaping Newline", escaped.contains("\\n"), "Newline not escaped");
        assertTrue("JsonUtil Escaping Backslash", escaped.contains("\\\\Backslash"), "Backslash not escaped");

        String prop = JsonUtil.stringProp("service", "aurora");
        assertTrue("JsonUtil stringProp format", "\"service\": \"aurora\"".equals(prop), "Unexpected stringProp format: " + prop);

        String num = JsonUtil.numProp("port", 8080);
        assertTrue("JsonUtil numProp format", "\"port\": 8080".equals(num), "Unexpected numProp format: " + num);

        String bool = JsonUtil.boolProp("active", true);
        assertTrue("JsonUtil boolProp format", "\"active\": true".equals(bool), "Unexpected boolProp format: " + bool);
    }

    private static void testOracleDriverLoading() {
        ConnectionFactory factory = ConnectionFactory.getInstance();
        assertTrue("Oracle JDBC Driver Loaded", factory.isDriverLoaded(), "Driver load failed: " + factory.getDriverLoadError());
    }

    private static void testConnectionFactoryDiagnosticHandling() {
        ConnectionFactory factory = ConnectionFactory.getInstance();
        ConnectionStatus status = factory.testConnection();
        assertTrue("ConnectionStatus Not Null", status != null, "testConnection returned null");
        assertTrue("ConnectionStatus Has Message", status.getMessage() != null && !status.getMessage().isEmpty(), "Message missing");
        System.out.println("       Diagnostic Probe Result: connected=" + status.isConnected() + ", message=" + status.getMessage());
    }

    private static void testHealthJsonProperties() {
        String statusProp = JsonUtil.stringProp("status", "UP");
        String appProp = JsonUtil.stringProp("application", "AURORA LEDGER");
        String dbProp = JsonUtil.stringProp("database", "CONNECTED");

        assertTrue("Health JSON Status Property", "\"status\": \"UP\"".equals(statusProp), "Expected status UP");
        assertTrue("Health JSON Application Property", "\"application\": \"AURORA LEDGER\"".equals(appProp), "Application mismatch");
        assertTrue("Health JSON DB Property", "\"database\": \"CONNECTED\"".equals(dbProp), "DB status property mismatch");
    }
}
