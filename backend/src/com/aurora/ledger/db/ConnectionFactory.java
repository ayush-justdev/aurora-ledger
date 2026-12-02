package com.aurora.ledger.db;

import com.aurora.ledger.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * JDBC Connection Manager for the AURORA LEDGER backend.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Loads and registers the official Oracle Type-4 JDBC driver ({@code oracle.jdbc.OracleDriver}).</li>
 *   <li>Establishes connections via {@link DriverManager} with explicit login timeouts.</li>
 *   <li>Provides safe diagnostic health probes executing {@code SELECT 1 FROM DUAL}.</li>
 *   <li>Enforces strict zero-leakage security (never exposes passwords, raw paths, or stack traces).</li>
 * </ul>
 */
public class ConnectionFactory {

    public static final String ORACLE_DRIVER_CLASS = "oracle.jdbc.OracleDriver";
    private static volatile ConnectionFactory instance;

    private final DatabaseConfig config;
    private final boolean driverLoaded;
    private final String driverLoadError;

    protected ConnectionFactory(DatabaseConfig config) {
        this.config = config != null ? config : DatabaseConfig.load();
        boolean loaded = false;
        String err = null;
        try {
            Class.forName(ORACLE_DRIVER_CLASS);
            loaded = true;
        } catch (ClassNotFoundException e) {
            err = "Oracle JDBC Driver class not found: " + ORACLE_DRIVER_CLASS + ". Verify ojdbc11.jar is on the classpath.";
        } catch (Throwable t) {
            err = "Failed to initialize Oracle JDBC Driver: " + t.getMessage();
        }
        this.driverLoaded = loaded;
        this.driverLoadError = err;
    }

    public static ConnectionFactory getInstance() {
        if (instance == null) {
            synchronized (ConnectionFactory.class) {
                if (instance == null) {
                    instance = new ConnectionFactory(DatabaseConfig.load());
                }
            }
        }
        return instance;
    }

    public static ConnectionFactory initialize(DatabaseConfig config) {
        synchronized (ConnectionFactory.class) {
            instance = new ConnectionFactory(config);
            return instance;
        }
    }

    public DatabaseConfig getConfig() {
        return config;
    }

    public boolean isDriverLoaded() {
        return driverLoaded;
    }

    public String getDriverLoadError() {
        return driverLoadError;
    }

    /**
     * Obtains a new JDBC connection using configured credentials.
     * Callers must manage the connection within a try-with-resources block.
     *
     * @return active {@link java.sql.Connection}
     * @throws SQLException on connection or authentication failure
     */
    public Connection getConnection() throws SQLException {
        if (!driverLoaded) {
            throw new SQLException(driverLoadError != null ? driverLoadError : "Oracle JDBC driver not loaded.");
        }
        DriverManager.setLoginTimeout(3);
        return DriverManager.getConnection(config.getJdbcUrl(), config.getUser(), config.getPassword());
    }

    /**
     * Safely probes database connectivity using {@code SELECT 1 FROM DUAL}.
     * Guarantees zero secret leakage and safe error diagnosis.
     *
     * @return {@link ConnectionStatus} containing sanitized connectivity outcome
     */
    public ConnectionStatus testConnection() {
        if (!driverLoaded) {
            return new ConnectionStatus(
                false,
                -1,
                null,
                null,
                "Oracle JDBC Driver is unavailable: " + (driverLoadError != null ? driverLoadError : "Driver class not found")
            );
        }

        long start = System.currentTimeMillis();
        DriverManager.setLoginTimeout(3);

        try (Connection conn = DriverManager.getConnection(config.getJdbcUrl(), config.getUser(), config.getPassword())) {
            long duration = System.currentTimeMillis() - start;
            DatabaseMetaData meta = conn.getMetaData();
            String prodName = meta.getDatabaseProductName();
            String prodVersion = meta.getDatabaseProductVersion();

            // Lightweight non-modifying health query
            try (Statement stmt = conn.createStatement()) {
                stmt.setQueryTimeout(2);
                try (ResultSet rs = stmt.executeQuery("SELECT 1 FROM DUAL")) {
                    if (rs.next() && rs.getInt(1) == 1) {
                        return new ConnectionStatus(
                            true,
                            duration,
                            prodName,
                            prodVersion,
                            "CONNECTED"
                        );
                    }
                }
            }

            return new ConnectionStatus(
                true,
                duration,
                prodName,
                prodVersion,
                "CONNECTED"
            );

        } catch (SQLException e) {
            long duration = System.currentTimeMillis() - start;
            String sanitizedDiag = diagnoseError(e);
            return new ConnectionStatus(
                false,
                duration,
                null,
                null,
                sanitizedDiag
            );
        } catch (Throwable t) {
            long duration = System.currentTimeMillis() - start;
            return new ConnectionStatus(
                false,
                duration,
                null,
                null,
                "Database probe encountered an unexpected error: " + t.getClass().getSimpleName()
            );
        }
    }

    /**
     * Translates low-level SQL exceptions into sanitized diagnostic messages
     * without exposing internal paths, connection strings, or credentials.
     */
    private String diagnoseError(SQLException e) {
        String msg = e.getMessage() != null ? e.getMessage() : "";
        int code = e.getErrorCode();

        if (msg.contains("Connection refused") || msg.contains("ConnectException")
            || code == 17002 || code == 17820 || "08006".equals(e.getSQLState())
            || msg.contains("The Network Adapter could not establish the connection")) {
            return "Oracle listener is unreachable on " + config.getHost() + ":" + config.getPort()
                + ". Verify listener service is running and accessible.";
        }
        if (code == 1017 || msg.contains("ORA-01017")) {
            return "Authentication failed for schema user: " + config.getUser()
                + ". Check password configuration.";
        }
        if (code == 12514 || msg.contains("ORA-12514")) {
            return "Oracle listener does not recognize service: " + config.getServiceName();
        }
        if (code == 12541 || msg.contains("ORA-12541")) {
            return "No Oracle TNS listener found running on " + config.getHost() + ":" + config.getPort();
        }
        return "Database connectivity check failed (ErrorCode=" + code + ")";
    }

    /**
     * Sanitized result record for database connectivity probes.
     */
    public static final class ConnectionStatus {
        private final boolean connected;
        private final long responseTimeMs;
        private final String databaseProductName;
        private final String databaseProductVersion;
        private final String message;

        public ConnectionStatus(
            boolean connected,
            long responseTimeMs,
            String databaseProductName,
            String databaseProductVersion,
            String message
        ) {
            this.connected = connected;
            this.responseTimeMs = responseTimeMs;
            this.databaseProductName = databaseProductName;
            this.databaseProductVersion = databaseProductVersion;
            this.message = message;
        }

        public boolean isConnected() {
            return connected;
        }

        public long getResponseTimeMs() {
            return responseTimeMs;
        }

        public String getDatabaseProductName() {
            return databaseProductName;
        }

        public String getDatabaseProductVersion() {
            return databaseProductVersion;
        }

        public String getMessage() {
            return message;
        }
    }
}
