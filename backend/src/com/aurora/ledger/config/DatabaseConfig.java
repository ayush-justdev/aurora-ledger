package com.aurora.ledger.config;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Externalized configuration for the AURORA LEDGER runtime and database connectivity.
 *
 * <p>Configuration resolution precedence:
 * <ol>
 *   <li>System Environment Variables (e.g. {@code AURORA_DB_URL}, {@code AURORA_DB_USER})</li>
 *   <li>Local environment file ({@code .env} or {@code backend/.env})</li>
 *   <li>Optional properties file ({@code config.properties} or {@code db.properties})</li>
 *   <li>Safe built-in defaults</li>
 * </ol>
 *
 * <p>Guarantees zero hardcoded credentials and zero secret leakage.
 */
public final class DatabaseConfig {

    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 1521;
    public static final String DEFAULT_SERVICE = "FREEPDB1";
    public static final String DEFAULT_USER = "AURORA_APP";
    public static final String DEFAULT_PASSWORD = "";
    public static final int DEFAULT_SERVER_PORT = 8080;
    public static final String DEFAULT_JDBC_URL = "jdbc:oracle:thin:@" + DEFAULT_HOST + ":" + DEFAULT_PORT + "/" + DEFAULT_SERVICE;
    public static final String DEFAULT_CORS_ALLOWED_ORIGINS = "http://localhost:3000,http://localhost:8080,http://127.0.0.1:3000,http://127.0.0.1:8080,null";
    public static final boolean DEFAULT_TRUST_PROXY = false;

    private final String host;
    private final int port;
    private final String serviceName;
    private final String user;
    private final String password;
    private final String customUrl;
    private final int serverPort;
    private final String corsAllowedOrigins;
    private final Set<String> allowedOriginsSet;
    private final boolean trustProxy;
    private final String firebaseProjectId;
    private final String firebaseApiKey;
    private final String firebaseAuthDomain;
    private final String firebaseAppId;
    private final Set<String> firebaseAdminEmails;
    private final String firebaseAdminActorEmail;
    private final boolean adminRequireFirebase;

    private DatabaseConfig(Builder builder) {
        this.host = builder.host;
        this.port = builder.port;
        this.serviceName = builder.serviceName;
        this.user = builder.user;
        this.password = builder.password;
        this.customUrl = builder.customUrl;
        this.serverPort = builder.serverPort;
        this.corsAllowedOrigins = builder.corsAllowedOrigins;
        this.trustProxy = builder.trustProxy;
        this.firebaseProjectId = builder.firebaseProjectId;
        this.firebaseApiKey = builder.firebaseApiKey;
        this.firebaseAuthDomain = builder.firebaseAuthDomain;
        this.firebaseAppId = builder.firebaseAppId;
        this.firebaseAdminActorEmail = builder.firebaseAdminActorEmail;
        this.adminRequireFirebase = builder.adminRequireFirebase;

        Set<String> set = new HashSet<>();
        if (this.corsAllowedOrigins != null) {
            for (String origin : this.corsAllowedOrigins.split(",")) {
                String trimmed = origin.trim();
                if (!trimmed.isEmpty()) {
                    set.add(trimmed);
                }
            }
        }
        this.allowedOriginsSet = Collections.unmodifiableSet(set);

        Set<String> adminEmails = new HashSet<>();
        if (builder.firebaseAdminEmails != null) {
            for (String email : builder.firebaseAdminEmails.split(",")) {
                String trimmed = email.trim().toLowerCase();
                if (!trimmed.isEmpty()) {
                    adminEmails.add(trimmed);
                }
            }
        }
        this.firebaseAdminEmails = Collections.unmodifiableSet(adminEmails);
    }

    /**
     * Loads configuration resolving environment variables, local .env files, and safe defaults.
     */
    public static DatabaseConfig load() {
        Map<String, String> localFileEntries = loadLocalFiles();

        Builder b = new Builder();

        // 1. Resolve custom JDBC URL
        String dbUrl = resolve("AURORA_DB_URL", "DB_URL", localFileEntries, null);
        b.customUrl(dbUrl);

        // 2. Resolve individual connection parameters
        String host = resolve("AURORA_DB_HOST", "DB_HOST", localFileEntries, DEFAULT_HOST);
        b.host(host);

        int port = resolveInt("AURORA_DB_PORT", "DB_PORT", localFileEntries, DEFAULT_PORT);
        b.port(port);

        String service = resolve("AURORA_DB_SERVICE", "DB_SERVICE", localFileEntries, DEFAULT_SERVICE);
        b.serviceName(service);

        String user = resolve("AURORA_DB_USER", "DB_USER", localFileEntries, DEFAULT_USER);
        b.user(user);

        String pass = resolve("AURORA_DB_PASSWORD", "DB_PASSWORD", localFileEntries, DEFAULT_PASSWORD);
        b.password(pass);

        // 3. Resolve HTTP server port (default: 8080)
        int serverPort = resolveInt("AURORA_SERVER_PORT", "SERVER_PORT", localFileEntries, -1);
        if (serverPort <= 0) {
            serverPort = resolveInt("PORT", null, localFileEntries, DEFAULT_SERVER_PORT);
        }
        b.serverPort(serverPort);

        // 4. Resolve CORS allowed origins
        String corsOrigins = resolve("AURORA_CORS_ORIGINS", "CORS_ORIGINS", localFileEntries, DEFAULT_CORS_ALLOWED_ORIGINS);
        b.corsAllowedOrigins(corsOrigins);

        // 5. Resolve Proxy Trust policy (default: false)
        boolean trustProxy = resolveBoolean("AURORA_TRUST_PROXY", "TRUST_PROXY", localFileEntries, DEFAULT_TRUST_PROXY);
        b.trustProxy(trustProxy);

        // 6. Resolve optional Firebase Authentication settings (Admin Panel only)
        b.firebaseProjectId(resolve("AURORA_FIREBASE_PROJECT_ID", "FIREBASE_PROJECT_ID", localFileEntries, ""));
        b.firebaseApiKey(resolve("AURORA_FIREBASE_API_KEY", "FIREBASE_API_KEY", localFileEntries, ""));
        b.firebaseAuthDomain(resolve("AURORA_FIREBASE_AUTH_DOMAIN", "FIREBASE_AUTH_DOMAIN", localFileEntries, ""));
        b.firebaseAppId(resolve("AURORA_FIREBASE_APP_ID", "FIREBASE_APP_ID", localFileEntries, ""));
        b.firebaseAdminEmails(resolve("AURORA_FIREBASE_ADMIN_EMAILS", "FIREBASE_ADMIN_EMAILS", localFileEntries, ""));
        b.firebaseAdminActorEmail(resolve("AURORA_FIREBASE_ADMIN_ACTOR_EMAIL", "FIREBASE_ADMIN_ACTOR_EMAIL", localFileEntries, ""));
        b.adminRequireFirebase(resolveBoolean("AURORA_ADMIN_REQUIRE_FIREBASE", "ADMIN_REQUIRE_FIREBASE", localFileEntries, false));

        return b.build();
    }

    /**
     * Helper to resolve a key from environment variables, local file map, or default value.
     */
    private static String resolve(String primaryKey, String altKey, Map<String, String> fileMap, String defaultValue) {
        // Check System environment first
        String val = System.getenv(primaryKey);
        if (val != null && !val.trim().isEmpty()) {
            return val.trim();
        }
        if (altKey != null) {
            val = System.getenv(altKey);
            if (val != null && !val.trim().isEmpty()) {
                return val.trim();
            }
        }

        // Check local file map
        val = fileMap.get(primaryKey);
        if (val != null && !val.trim().isEmpty()) {
            return val.trim();
        }
        if (altKey != null) {
            val = fileMap.get(altKey);
            if (val != null && !val.trim().isEmpty()) {
                return val.trim();
            }
        }

        return defaultValue;
    }

    private static int resolveInt(String primaryKey, String altKey, Map<String, String> fileMap, int defaultValue) {
        String str = resolve(primaryKey, altKey, fileMap, null);
        if (str == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static boolean resolveBoolean(String primaryKey, String altKey, Map<String, String> fileMap, boolean defaultValue) {
        String str = resolve(primaryKey, altKey, fileMap, null);
        if (str == null) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(str.trim()) || "1".equals(str.trim());
    }

    /**
     * Safely parses .env and properties files in standard locations without third-party libraries.
     */
    private static Map<String, String> loadLocalFiles() {
        Map<String, String> map = new HashMap<>();

        String[] potentialFiles = {
            ".env",
            "backend/.env",
            "../.env",
            "config.properties",
            "db.properties",
            "backend/config.properties",
            "backend/db.properties"
        };

        for (String path : potentialFiles) {
            File f = new File(path);
            if (!f.exists() || !f.isFile()) {
                continue;
            }

            if (path.endsWith(".env")) {
                parseEnvFile(f, map);
            } else if (path.endsWith(".properties")) {
                parsePropertiesFile(f, map);
            }
        }

        return map;
    }

    private static void parseEnvFile(File f, Map<String, String> targetMap) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eqIdx = line.indexOf('=');
                if (eqIdx > 0) {
                    String k = line.substring(0, eqIdx).trim();
                    String v = line.substring(eqIdx + 1).trim();
                    // Strip optional quotes
                    if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
                        if (v.length() >= 2) {
                            v = v.substring(1, v.length() - 1);
                        }
                    }
                    if (!targetMap.containsKey(k)) {
                        targetMap.put(k, v);
                    }
                }
            }
        } catch (Exception ignored) {
            // Silently ignore unreadable local files; environment variables and defaults will apply
        }
    }

    private static void parsePropertiesFile(File f, Map<String, String> targetMap) {
        try (InputStream in = new FileInputStream(f)) {
            Properties props = new Properties();
            props.load(in);
            for (String name : props.stringPropertyNames()) {
                if (!targetMap.containsKey(name)) {
                    targetMap.put(name, props.getProperty(name));
                }
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Validates configuration completeness and returns sanitized validation errors.
     * Never exposes password values in the validation report.
     */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (user == null || user.trim().isEmpty()) {
            errors.add("Database username (AURORA_DB_USER) is not configured.");
        }
        if (password == null || password.isEmpty()) {
            errors.add("Database password (AURORA_DB_PASSWORD) is not configured. Set AURORA_DB_PASSWORD or configure backend/.env.");
        }
        String url = getJdbcUrl();
        if (url == null || !url.startsWith("jdbc:oracle:thin:@")) {
            errors.add("Database JDBC URL (AURORA_DB_URL) must start with 'jdbc:oracle:thin:@'. Current: " + (url != null ? url : "null"));
        }
        if (serverPort <= 0 || serverPort > 65535) {
            errors.add("Server port (AURORA_SERVER_PORT) must be between 1 and 65535. Current: " + serverPort);
        }
        return Collections.unmodifiableList(errors);
    }

    public boolean isValid() {
        return validate().isEmpty();
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    public int getServerPort() {
        return serverPort;
    }

    public String getCorsAllowedOrigins() {
        return corsAllowedOrigins;
    }

    public boolean isOriginAllowed(String origin) {
        if (allowedOriginsSet.contains("*")) {
            return true;
        }
        if (origin == null || origin.trim().isEmpty()) {
            return true;
        }
        return allowedOriginsSet.contains(origin.trim());
    }

    public boolean isTrustProxy() {
        return trustProxy;
    }

    public String getFirebaseProjectId() {
        return firebaseProjectId;
    }

    public String getFirebaseApiKey() {
        return firebaseApiKey;
    }

    public String getFirebaseAuthDomain() {
        return firebaseAuthDomain;
    }

    public String getFirebaseAppId() {
        return firebaseAppId;
    }

    public Set<String> getFirebaseAdminEmails() {
        return firebaseAdminEmails;
    }

    public String getFirebaseAdminActorEmail() {
        return firebaseAdminActorEmail;
    }

    public boolean isAdminRequireFirebase() {
        return adminRequireFirebase;
    }

    public boolean isFirebaseConfigured() {
        return firebaseProjectId != null && !firebaseProjectId.trim().isEmpty();
    }

    public boolean isFirebaseWebClientConfigured() {
        return isFirebaseConfigured()
            && firebaseApiKey != null && !firebaseApiKey.trim().isEmpty()
            && firebaseAuthDomain != null && !firebaseAuthDomain.trim().isEmpty();
    }

    /**
     * Returns standard Oracle Thin JDBC URL format:
     * {@code jdbc:oracle:thin:@<host>:<port>/<service>}
     */
    public String getJdbcUrl() {
        if (customUrl != null && !customUrl.trim().isEmpty()) {
            return customUrl.trim();
        }
        return "jdbc:oracle:thin:@" + host + ":" + port + "/" + serviceName;
    }

    /**
     * Safe string representation strictly masking passwords.
     */
    public String toMaskedString() {
        return String.format(
            "DatabaseConfig[url=%s, user=%s, passwordSet=%b, serverPort=%d, corsOrigins=%s]",
            getJdbcUrl(),
            user,
            password != null && !password.isEmpty(),
            serverPort,
            corsAllowedOrigins
        );
    }

    @Override
    public String toString() {
        return toMaskedString();
    }

    public static class Builder {
        private String host = DEFAULT_HOST;
        private int port = DEFAULT_PORT;
        private String serviceName = DEFAULT_SERVICE;
        private String user = DEFAULT_USER;
        private String password = DEFAULT_PASSWORD;
        private String customUrl = null;
        private int serverPort = DEFAULT_SERVER_PORT;
        private String corsAllowedOrigins = DEFAULT_CORS_ALLOWED_ORIGINS;
        private boolean trustProxy = DEFAULT_TRUST_PROXY;
        private String firebaseProjectId = "";
        private String firebaseApiKey = "";
        private String firebaseAuthDomain = "";
        private String firebaseAppId = "";
        private String firebaseAdminEmails = "";
        private String firebaseAdminActorEmail = "";
        private boolean adminRequireFirebase = false;

        public Builder host(String host) {
            if (host != null && !host.trim().isEmpty()) this.host = host.trim();
            return this;
        }

        public Builder port(int port) {
            if (port > 0) this.port = port;
            return this;
        }

        public Builder serviceName(String serviceName) {
            if (serviceName != null && !serviceName.trim().isEmpty()) this.serviceName = serviceName.trim();
            return this;
        }

        public Builder user(String user) {
            if (user != null) this.user = user.trim();
            return this;
        }

        public Builder password(String password) {
            if (password != null) this.password = password;
            return this;
        }

        public Builder customUrl(String customUrl) {
            if (customUrl != null && !customUrl.trim().isEmpty()) this.customUrl = customUrl.trim();
            return this;
        }

        public Builder serverPort(int serverPort) {
            if (serverPort > 0) this.serverPort = serverPort;
            return this;
        }

        public Builder corsAllowedOrigins(String origins) {
            if (origins != null && !origins.trim().isEmpty()) this.corsAllowedOrigins = origins.trim();
            return this;
        }

        public Builder trustProxy(boolean trustProxy) {
            this.trustProxy = trustProxy;
            return this;
        }

        public Builder firebaseProjectId(String firebaseProjectId) {
            this.firebaseProjectId = firebaseProjectId != null ? firebaseProjectId.trim() : "";
            return this;
        }

        public Builder firebaseApiKey(String firebaseApiKey) {
            this.firebaseApiKey = firebaseApiKey != null ? firebaseApiKey.trim() : "";
            return this;
        }

        public Builder firebaseAuthDomain(String firebaseAuthDomain) {
            this.firebaseAuthDomain = firebaseAuthDomain != null ? firebaseAuthDomain.trim() : "";
            return this;
        }

        public Builder firebaseAppId(String firebaseAppId) {
            this.firebaseAppId = firebaseAppId != null ? firebaseAppId.trim() : "";
            return this;
        }

        public Builder firebaseAdminEmails(String firebaseAdminEmails) {
            this.firebaseAdminEmails = firebaseAdminEmails != null ? firebaseAdminEmails.trim() : "";
            return this;
        }

        public Builder firebaseAdminActorEmail(String firebaseAdminActorEmail) {
            this.firebaseAdminActorEmail = firebaseAdminActorEmail != null ? firebaseAdminActorEmail.trim() : "";
            return this;
        }

        public Builder adminRequireFirebase(boolean adminRequireFirebase) {
            this.adminRequireFirebase = adminRequireFirebase;
            return this;
        }

        public DatabaseConfig build() {
            return new DatabaseConfig(this);
        }
    }
}
