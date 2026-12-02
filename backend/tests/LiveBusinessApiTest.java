package com.aurora.ledger;

import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.http.AuroraHttpServer;
import com.aurora.ledger.http.SimpleJsonParser;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Live End-to-End Test Suite for all newly implemented business REST endpoints in Task 3B.
 *
 * <p>Validates:
 * <ul>
 *   <li>User privacy endpoints (/api/user/*) and horizontal data isolation.</li>
 *   <li>Admin governance endpoints (/api/admin/*) and RBAC security.</li>
 *   <li>PL/SQL compliance package invocation (evaluation, dry-run simulation, rule update, hold create/release).</li>
 *   <li>Uniform JSON response formatting and HTTP status codes (200, 201, 400, 401, 403, 404).</li>
 * </ul>
 */
public final class LiveBusinessApiTest {

    private static final int TEST_PORT = 8089;
    private static final String BASE_URL = "http://localhost:" + TEST_PORT;

    private static int testsPassed = 0;
    private static int testsFailed = 0;

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER - Task 3B Live Business API Integration Suite");
        System.out.println("====================================================================");

        DatabaseConfig config = DatabaseConfig.load();
        ConnectionFactory connectionFactory = ConnectionFactory.initialize(config);

        AuroraHttpServer server = new AuroraHttpServer(TEST_PORT, connectionFactory);
        try {
            server.start();
            System.out.println("[INIT] Test HTTP Server started on port " + TEST_PORT);

            // 1. Authenticate Personas
            System.out.println("\n--- Step 1: Authentication & Token Acquisition ---");
            String userToken = login("abhishek.jadhav@test.local", "password123");
            assertCondition("User Token Acquired", userToken != null && !userToken.isEmpty());

            String adminToken = login("ayush.thakur@aurora.local", "Admin@123");
            assertCondition("Admin Token Acquired", adminToken != null && !adminToken.isEmpty());

            // 2. User Privacy Endpoints (Role: USER)
            System.out.println("\n--- Step 2: Testing User Privacy Endpoints (/api/user/*) ---");
            testUserEndpoints(userToken, adminToken);

            // 3. Admin Governance Endpoints (Role: ADMIN)
            System.out.println("\n--- Step 3: Testing Admin Governance Endpoints (/api/admin/*) ---");
            testAdminEndpoints(adminToken, userToken);

            // 4. PL/SQL Compliance Operations & Lifecycle
            System.out.println("\n--- Step 4: Testing PL/SQL Operations (Hold, Rule, Dry-Run) ---");
            testPlSqlOperations(adminToken);

            // 5. Security & RBAC Enforcement
            System.out.println("\n--- Step 5: Testing Security Isolation & Error Handling ---");
            testSecurityIsolation(userToken, adminToken);

        } catch (Exception e) {
            System.err.println("[FATAL] Test execution failed with exception: " + e.getMessage());
            e.printStackTrace();
            testsFailed++;
        } finally {
            server.stop(0);
            System.out.println("\n[SHUTDOWN] Test HTTP Server stopped.");
        }

        System.out.println("====================================================================");
        System.out.println("FINAL RESULTS: " + testsPassed + " PASSED, " + testsFailed + " FAILED");
        System.out.println("====================================================================");

        if (testsFailed > 0) {
            System.exit(1);
        }
    }

    private static void testUserEndpoints(String userToken, String adminToken) throws Exception {
        // GET /api/user/dashboard
        HttpResponse res = get("/api/user/dashboard", userToken);
        assertCondition("GET /api/user/dashboard returns 200", res.status == 200);
        assertCondition("Dashboard contains totalPersonalRecords", res.body.contains("totalPersonalRecords"));

        // GET /api/user/data
        res = get("/api/user/data", userToken);
        assertCondition("GET /api/user/data returns 200", res.status == 200);
        assertCondition("User data contains records array", res.body.contains("records"));
        assertCondition("User data contains dataValue", res.body.contains("dataValue"));

        // GET /api/user/requests
        res = get("/api/user/requests", userToken);
        assertCondition("GET /api/user/requests returns 200", res.status == 200);
        assertCondition("User requests contains requests array", res.body.contains("requests"));

        // GET /api/user/retention-info
        res = get("/api/user/retention-info", userToken);
        assertCondition("GET /api/user/retention-info returns 200", res.status == 200);
        assertCondition("Retention info contains policies array", res.body.contains("policies"));
        assertCondition("Retention info contains categoryCode", res.body.contains("categoryCode"));

        // GET /api/users/1/data (legacy compatibility)
        res = get("/api/users/1/data", userToken);
        assertCondition("GET /api/users/1/data returns 200", res.status == 200);

        // GET /api/users/1/requests (legacy compatibility)
        res = get("/api/users/1/requests", userToken);
        assertCondition("GET /api/users/1/requests returns 200", res.status == 200);
    }

    private static void testAdminEndpoints(String adminToken, String userToken) throws Exception {
        // GET /api/admin/dashboard
        HttpResponse res = get("/api/admin/dashboard", adminToken);
        assertCondition("GET /api/admin/dashboard returns 200", res.status == 200);
        assertCondition("Admin dashboard contains totalUsers", res.body.contains("totalUsers"));
        assertCondition("Admin dashboard contains activeLegalHolds", res.body.contains("activeLegalHolds"));

        // GET /api/dashboard/kpis (convenience route)
        res = get("/api/dashboard/kpis", adminToken);
        assertCondition("GET /api/dashboard/kpis returns 200", res.status == 200);

        // GET /api/admin/users
        res = get("/api/admin/users", adminToken);
        assertCondition("GET /api/admin/users returns 200", res.status == 200);
        assertCondition("Admin users list contains users array", res.body.contains("users"));

        // GET /api/admin/users/1
        res = get("/api/admin/users/1", adminToken);
        assertCondition("GET /api/admin/users/1 returns 200", res.status == 200);
        assertCondition("Admin user detail contains Alice Ephemeral", res.body.contains("Alice Ephemeral"));

        // GET /api/admin/user-data
        res = get("/api/admin/user-data?userId=1", adminToken);
        assertCondition("GET /api/admin/user-data?userId=1 returns 200", res.status == 200);
        assertCondition("Global user data contains records", res.body.contains("dataValue"));

        // GET /api/admin/requests
        res = get("/api/admin/requests", adminToken);
        assertCondition("GET /api/admin/requests returns 200", res.status == 200);
        assertCondition("Admin requests returns array", res.body.contains("requestId"));

        // GET /api/admin/requests/1
        res = get("/api/admin/requests/1", adminToken);
        assertCondition("GET /api/admin/requests/1 returns 200", res.status == 200);
        assertCondition("Request details contains items array", res.body.contains("items"));
        assertCondition("Request details contains complianceDecision", res.body.contains("complianceDecision"));

        // GET /api/admin/retention-rules
        res = get("/api/admin/retention-rules", adminToken);
        assertCondition("GET /api/admin/retention-rules returns 200", res.status == 200);
        assertCondition("Rules list contains categoryCode", res.body.contains("categoryCode"));

        // GET /api/admin/legal-holds
        res = get("/api/admin/legal-holds", adminToken);
        assertCondition("GET /api/admin/legal-holds returns 200", res.status == 200);
        assertCondition("Legal holds contains holdScope", res.body.contains("holdScope"));

        // GET /api/admin/audit-logs
        res = get("/api/admin/audit-logs?limit=10", adminToken);
        assertCondition("GET /api/admin/audit-logs returns 200", res.status == 200);
        assertCondition("Audit logs contains logs array", res.body.contains("logs"));
        assertCondition("Audit logs contains actionType", res.body.contains("actionType"));
    }

    private static void testPlSqlOperations(String adminToken) throws Exception {
        // 1. Dry-run execution simulation via PKG_COMPLIANCE_ENGINE
        HttpResponse res = post("/api/admin/requests/1/process", "{\"dryRun\": true}", adminToken);
        assertCondition("POST /api/admin/requests/1/process (dryRun) returns 200", res.status == 200);
        assertCondition("Dry run response indicates dryRun: true", res.body.contains("\"dryRun\": true"));
        assertCondition("Dry run response contains message", res.body.contains("Dry-run simulation completed"));

        // 2. Retention Rule Governance via PKG_RULE_MANAGER
        String ruleUpdatePayload = "{\"retentionDays\": 3, \"isActive\": 1, \"updateReason\": \"Integration test rule verification\"}";
        res = put("/api/admin/retention-rules/WISHLIST", ruleUpdatePayload, adminToken);
        assertCondition("PUT /api/admin/retention-rules/WISHLIST returns 200", res.status == 200);
        assertCondition("Updated rule has retentionDays: 3", res.body.contains("\"retentionDays\": 3"));

        // 3. Legal Hold Lifecycle: Create & Release via PKG_RULE_MANAGER
        String holdCreatePayload = "{\"userId\": 7, \"holdScope\": \"USER_LEVEL\", \"holdReason\": \"Integration test temporary freeze\"}";
        res = post("/api/admin/legal-holds", holdCreatePayload, adminToken);
        assertCondition("POST /api/admin/legal-holds returns 201 Created", res.status == 201);
        assertCondition("Created hold has holdId", res.body.contains("holdId"));

        Map<String, Object> holdMap = SimpleJsonParser.parseObject(res.body);
        long holdId = Long.parseLong(holdMap.get("holdId").toString());

        // Release the newly created hold
        String holdReleasePayload = "{\"releaseReason\": \"Integration test verification concluded.\"}";
        res = post("/api/admin/legal-holds/" + holdId + "/release", holdReleasePayload, adminToken);
        assertCondition("POST /api/admin/legal-holds/{id}/release returns 200", res.status == 200);
        assertCondition("Hold release indicates status: RELEASED", res.body.contains("RELEASED"));
    }

    private static void testSecurityIsolation(String userToken, String adminToken) throws Exception {
        // Unauthenticated access
        HttpResponse res = get("/api/user/dashboard", null);
        assertCondition("GET /api/user/dashboard without token returns 401", res.status == 401);

        res = get("/api/admin/dashboard", null);
        assertCondition("GET /api/admin/dashboard without token returns 401", res.status == 401);

        // RBAC: Normal user attempting to access Admin endpoint
        res = get("/api/admin/dashboard", userToken);
        assertCondition("User accessing /api/admin/dashboard returns 403 Forbidden", res.status == 403);

        res = get("/api/admin/users", userToken);
        assertCondition("User accessing /api/admin/users returns 403 Forbidden", res.status == 403);

        // Horizontal Data Isolation: User 1 trying to access User 2 data
        res = get("/api/users/2/data", userToken);
        assertCondition("User 1 accessing User 2 data returns 403 Forbidden", res.status == 403);

        res = get("/api/users/2/requests", userToken);
        assertCondition("User 1 accessing User 2 requests returns 403 Forbidden", res.status == 403);

        // Accessing non-existent entity
        res = get("/api/admin/users/9999", adminToken);
        assertCondition("Non-existent user returns 404 Not Found", res.status == 404);

        res = get("/api/admin/requests/9999", adminToken);
        assertCondition("Non-existent request returns 404 Not Found", res.status == 404);

        // Invalid input
        res = put("/api/admin/retention-rules/WISHLIST", "{\"retentionDays\": -5}", adminToken);
        assertCondition("Negative retentionDays returns 400 Bad Request", res.status == 400);
    }

    // =========================================================================
    // HTTP Helpers
    // =========================================================================

    private static String login(String email, String password) throws Exception {
        String json = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        HttpResponse res = post("/api/auth/login", json, null);
        if (res.status == 200) {
            Map<String, Object> map = SimpleJsonParser.parseObject(res.body);
            return (String) map.get("token");
        }
        return null;
    }

    private static HttpResponse get(String path, String token) throws Exception {
        return request("GET", path, null, token);
    }

    private static HttpResponse post(String path, String body, String token) throws Exception {
        return request("POST", path, body, token);
    }

    private static HttpResponse put(String path, String body, String token) throws Exception {
        return request("PUT", path, body, token);
    }

    private static HttpResponse request(String method, String path, String body, String token) throws Exception {
        URL url = new URL(BASE_URL + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        if (token != null) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }
        if (body != null) {
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }

        int status = conn.getResponseCode();
        InputStream is = (status >= 200 && status < 400) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
            }
        }

        return new HttpResponse(status, sb.toString());
    }

    private static void assertCondition(String testName, boolean condition) {
        if (condition) {
            System.out.println("[PASS] " + testName);
            testsPassed++;
        } else {
            System.err.println("[FAIL] " + testName);
            testsFailed++;
        }
    }

    private static final class HttpResponse {
        public final int status;
        public final String body;

        public HttpResponse(int status, String body) {
            this.status = status;
            this.body = body != null ? body : "";
        }
    }
}
