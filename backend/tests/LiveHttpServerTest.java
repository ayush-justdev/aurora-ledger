package com.aurora.ledger;

import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.db.ConnectionFactory.ConnectionStatus;
import com.aurora.ledger.http.AuroraHttpServer;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * End-to-end integration test verifying the AuroraHttpServer and HealthHandler over live HTTP.
 * Tests 200 OK simulation, 503 unavailable handling, 204 CORS preflight, 405 method rejection,
 * and standard JSON response envelopes.
 */
public final class LiveHttpServerTest {

    private static int totalTests = 0;
    private static int passedTests = 0;
    private static int failedTests = 0;

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER - Live HTTP Server & Health Endpoint Test Suite");
        System.out.println("====================================================================");

        int testPort = 8085;

        // Test 1: Live Server with default/environment ConnectionFactory (testing 503 or 200 based on DB state)
        testDefaultServerLifecycle(testPort);

        // Test 2: Live Server with Simulated Connected State (verifying HTTP 200 OK code path)
        testSimulatedConnectedServer(testPort + 1);

        System.out.println("====================================================================");
        System.out.println("HTTP TEST RESULTS: " + passedTests + "/" + totalTests + " PASSED, " + failedTests + " FAILED");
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

    private static void testDefaultServerLifecycle(int port) {
        System.out.println("\n--- Testing Default Server Lifecycle on Port " + port + " ---");
        AuroraHttpServer server = new AuroraHttpServer(port);

        try {
            server.start();
            assertTrue("Server isRunning() returns true", server.isRunning(), "Server did not report running");

            // 1. GET /api/health probe
            HttpResult healthRes = sendRequest("http://localhost:" + port + "/api/health", "GET", null);
            assertTrue("Health status code is 200 or 503", healthRes.code == 200 || healthRes.code == 503, "Unexpected code: " + healthRes.code);
            assertTrue("Health Content-Type is application/json", healthRes.contentType != null && healthRes.contentType.contains("application/json"), "Content-Type: " + healthRes.contentType);
            assertTrue("Health body contains application property", healthRes.body.contains("\"application\": \"AURORA LEDGER\""), "Body missing application property");
            assertTrue("Health body contains status property", healthRes.body.contains("\"status\":"), "Body missing status property");
            assertTrue("Health body contains database property", healthRes.body.contains("\"database\":"), "Body missing database property");

            // If 503, verify DOWN status and sanitized failure message
            if (healthRes.code == 503) {
                assertTrue("Health 503 reports DOWN status", healthRes.body.contains("\"status\": \"DOWN\""), "Expected DOWN status for 503");
                assertTrue("Health 503 reports DISCONNECTED database", healthRes.body.contains("\"database\": \"DISCONNECTED\""), "Expected DISCONNECTED database for 503");
            } else {
                assertTrue("Health 200 reports UP status", healthRes.body.contains("\"status\": \"UP\""), "Expected UP status for 200");
                assertTrue("Health 200 reports CONNECTED database", healthRes.body.contains("\"database\": \"CONNECTED\""), "Expected CONNECTED database for 200");
            }

            // 2. OPTIONS /api/health CORS preflight
            HttpResult optionsRes = sendRequest("http://localhost:" + port + "/api/health", "OPTIONS", null);
            assertTrue("OPTIONS returns 204 No Content", optionsRes.code == 204, "Unexpected OPTIONS code: " + optionsRes.code);

            // 3. POST /api/health (Method Not Allowed)
            HttpResult postRes = sendRequest("http://localhost:" + port + "/api/health", "POST", "{}");
            assertTrue("POST returns 405 Method Not Allowed", postRes.code == 405, "Unexpected POST code: " + postRes.code);
            assertTrue("POST 405 returns error JSON", postRes.body.contains("Method Not Allowed"), "Body missing error message");

            // 4. GET / root welcome endpoint
            HttpResult rootRes = sendRequest("http://localhost:" + port + "/", "GET", null);
            assertTrue("Root endpoint returns 200 OK", rootRes.code == 200, "Unexpected root code: " + rootRes.code);
            assertTrue("Root endpoint lists /api/health", rootRes.body.contains("/api/health"), "Root body missing health endpoint");

            // 5. GET /unknown 404 endpoint
            HttpResult notFoundRes = sendRequest("http://localhost:" + port + "/api/nonexistent", "GET", null);
            assertTrue("Unknown path returns 404", notFoundRes.code == 404, "Unexpected 404 code: " + notFoundRes.code);

        } catch (Exception e) {
            assertTrue("Server lifecycle exception occurred", false, e.getMessage());
        } finally {
            server.stop(0);
            assertTrue("Server isRunning() returns false after stop", !server.isRunning(), "Server still reported running after stop");
        }
    }

    private static void testSimulatedConnectedServer(int port) {
        System.out.println("\n--- Testing Simulated Connected Server (HTTP 200 OK) on Port " + port + " ---");

        // Create a test ConnectionFactory subclass returning simulated UP connection status
        ConnectionFactory simulatedFactory = new ConnectionFactory(DatabaseConfig.load()) {
            @Override
            public ConnectionStatus testConnection() {
                return new ConnectionStatus(
                    true,
                    12,
                    "Oracle",
                    "Oracle AI Database 26ai Free Release 23.26.3.0.0",
                    "Simulated Healthy Connectivity"
                );
            }
        };

        AuroraHttpServer simulatedServer = new AuroraHttpServer(port, simulatedFactory);

        try {
            simulatedServer.start();
            assertTrue("Simulated Server started", simulatedServer.isRunning(), "Simulated server failed to start");

            HttpResult res = sendRequest("http://localhost:" + port + "/api/health", "GET", null);
            assertTrue("Simulated Healthy Probe returns HTTP 200 OK", res.code == 200, "Expected 200, got: " + res.code);
            assertTrue("Simulated 200 reports UP", res.body.contains("\"status\": \"UP\""), "Body missing UP");
            assertTrue("Simulated 200 reports CONNECTED", res.body.contains("\"database\": \"CONNECTED\""), "Body missing CONNECTED");
            assertTrue("Simulated 200 contains responseTimeMs", res.body.contains("\"responseTimeMs\": 12"), "Body missing responseTimeMs");

        } catch (Exception e) {
            assertTrue("Simulated server exception occurred", false, e.getMessage());
        } finally {
            simulatedServer.stop(0);
            assertTrue("Simulated Server stopped", !simulatedServer.isRunning(), "Simulated server still running");
        }
    }

    private static HttpResult sendRequest(String urlStr, String method, String requestBody) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(3000);
        conn.setInstanceFollowRedirects(false);

        if (requestBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(requestBody.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
        }

        int code = conn.getResponseCode();
        String contentType = conn.getHeaderField("Content-Type");

        InputStream stream = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder body = new StringBuilder();
        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line).append("\n");
                }
            }
        }

        conn.disconnect();
        return new HttpResult(code, contentType, body.toString());
    }

    private static final class HttpResult {
        final int code;
        final String contentType;
        final String body;

        HttpResult(int code, String contentType, String body) {
            this.code = code;
            this.contentType = contentType;
            this.body = body;
        }
    }
}
