package com.aurora.ledger;

import com.aurora.ledger.auth.AuthMiddleware;
import com.aurora.ledger.auth.AuthPrincipal;
import com.aurora.ledger.auth.PasswordVerifier;
import com.aurora.ledger.auth.RateLimiter;
import com.aurora.ledger.auth.SessionManager;
import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.dao.UserDao;
import com.aurora.ledger.dao.UserDao.UserRecord;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.http.AuroraHttpServer;
import com.aurora.ledger.http.JsonUtil;
import com.aurora.ledger.http.SimpleJsonParser;
import com.aurora.ledger.http.SimpleJsonParser.JsonParseException;
import com.aurora.ledger.http.handler.AuthHandler;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Comprehensive automated test suite for Milestone B2: Authentication Foundation.
 *
 * <p>Validates:
 * <ol>
 *   <li>Password Verification against authoritative database SHA-256 + salt scheme</li>
 *   <li>SimpleJsonParser syntax, types, escaping, max size (64KB), and max depth (20)</li>
 *   <li>SessionManager cryptographic token generation, SHA-256 digest indexing, timeouts, and logout</li>
 *   <li>RateLimiter tracking and blocking brute-force attempts</li>
 *   <li>AuthPrincipal and AuthMiddleware role checking and token extraction</li>
 *   <li>CORS Hardening and origin allowlist validation</li>
 *   <li>AuthHandler REST endpoint flows (login, logout, me, CORS preflight, error handling)</li>
 * </ol>
 */
public final class AuthFoundationTest {

    private static int totalTests = 0;
    private static int passedTests = 0;
    private static int failedTests = 0;

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER - Milestone B2 Authentication Unit Test Suite");
        System.out.println("====================================================================");

        testPasswordVerifier();
        testSimpleJsonParser();
        testSessionManager();
        testRateLimiter();
        testAuthPrincipalAndMiddleware();
        testCorsHardening();
        testAuthHandlerEndpoints();

        System.out.println("====================================================================");
        System.out.println("B2 TEST RESULTS: " + passedTests + "/" + totalTests + " PASSED, " + failedTests + " FAILED");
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

    // -------------------------------------------------------------------------
    // 1. PasswordVerifier Tests
    // -------------------------------------------------------------------------
    private static void testPasswordVerifier() {
        System.out.println("\n--- Testing PasswordVerifier ---");

        // Canonical test user from seed: elena.rostova@auroraledger.org
        // Password: password123
        // Salt: a1b2c3d4e5f60718293a4b5c6d7e8f90
        // Expected Hash: 324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514
        String rawPass = "password123";
        String salt = "a1b2c3d4e5f60718293a4b5c6d7e8f90";
        String expectedHash = "324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514";

        String computedHash = PasswordVerifier.hashPassword(rawPass, salt);
        assertTrue("PasswordVerifier Computes Correct Hash", expectedHash.equalsIgnoreCase(computedHash), "Expected " + expectedHash + ", got " + computedHash);

        boolean verified = PasswordVerifier.verifyPassword(rawPass, expectedHash, salt);
        assertTrue("PasswordVerifier Verifies Correct Password", verified, "Correct password failed verification");

        boolean wrongPass = PasswordVerifier.verifyPassword("WrongPassword123!", expectedHash, salt);
        assertTrue("PasswordVerifier Rejects Wrong Password", !wrongPass, "Wrong password was accepted");

        boolean wrongSalt = PasswordVerifier.verifyPassword(rawPass, expectedHash, "ffffffffffffffffffffffffffffffff");
        assertTrue("PasswordVerifier Rejects Wrong Salt", !wrongSalt, "Wrong salt was accepted");

        boolean nullPass = PasswordVerifier.verifyPassword(null, expectedHash, salt);
        assertTrue("PasswordVerifier Rejects Null Password Safely", !nullPass, "Null password should return false");

        boolean nullHash = PasswordVerifier.verifyPassword(rawPass, null, salt);
        assertTrue("PasswordVerifier Rejects Null Expected Hash Safely", !nullHash, "Null expected hash should return false");
    }

    // -------------------------------------------------------------------------
    // 2. SimpleJsonParser Tests
    // -------------------------------------------------------------------------
    private static void testSimpleJsonParser() {
        System.out.println("\n--- Testing SimpleJsonParser ---");

        // Test valid JSON object parsing
        String json = "{\n"
            + "  \"email\": \"elena.rostova@auroraledger.org\",\n"
            + "  \"userId\": 1,\n"
            + "  \"active\": true,\n"
            + "  \"nullable\": null,\n"
            + "  \"score\": 98.6,\n"
            + "  \"tags\": [\"privacy\", \"compliance\"]\n"
            + "}";

        Map<String, Object> map = SimpleJsonParser.parseObject(json);
        assertTrue("JsonParser Parses String Field", "elena.rostova@auroraledger.org".equals(map.get("email")), "Email mismatch");
        assertTrue("JsonParser Parses Long Field", Long.valueOf(1).equals(map.get("userId")), "userId mismatch");
        assertTrue("JsonParser Parses Boolean Field", Boolean.TRUE.equals(map.get("active")), "active mismatch");
        assertTrue("JsonParser Parses Null Field", map.containsKey("nullable") && map.get("nullable") == null, "nullable mismatch");
        assertTrue("JsonParser Parses Double Field", Double.valueOf(98.6).equals(map.get("score")), "score mismatch");

        List<?> tags = (List<?>) map.get("tags");
        assertTrue("JsonParser Parses Array Elements", tags != null && tags.size() == 2 && "privacy".equals(tags.get(0)), "tags mismatch");

        // Test escape sequences in strings
        String escapedJson = "{\"escaped\": \"Hello \\\"World\\\" \\n \\t \\\\ \\u0041\"}";
        Map<String, Object> escMap = SimpleJsonParser.parseObject(escapedJson);
        assertTrue("JsonParser Decodes Escapes", "Hello \"World\" \n \t \\ A".equals(escMap.get("escaped")), "Escaped string mismatch: " + escMap.get("escaped"));

        // Test rejection of malformed JSON
        try {
            SimpleJsonParser.parseObject("{\"unclosed\": \"string}");
            assertTrue("JsonParser Rejects Unclosed String", false, "Should throw JsonParseException");
        } catch (JsonParseException e) {
            assertTrue("JsonParser Rejects Unclosed String", true, "");
        }

        try {
            SimpleJsonParser.parseObject("{\"a\": 1} trailing");
            assertTrue("JsonParser Rejects Trailing Garbage", false, "Should throw JsonParseException");
        } catch (JsonParseException e) {
            assertTrue("JsonParser Rejects Trailing Garbage", true, "");
        }

        // Test max payload size limit (64 KB)
        StringBuilder huge = new StringBuilder();
        huge.append("{\"key\": \"");
        for (int i = 0; i < 70000; i++) {
            huge.append("x");
        }
        huge.append("\"}");
        try {
            SimpleJsonParser.parseObject(huge.toString());
            assertTrue("JsonParser Rejects Oversized Payload (>64KB)", false, "Should throw JsonParseException");
        } catch (JsonParseException e) {
            assertTrue("JsonParser Rejects Oversized Payload (>64KB)", e.getMessage().contains("exceeds maximum allowed limit"), "Expected max limit error");
        }

        // Test max nesting depth limit (20 levels)
        StringBuilder deep = new StringBuilder();
        for (int i = 0; i < 25; i++) {
            deep.append("{\"nested\": ");
        }
        deep.append("1");
        for (int i = 0; i < 25; i++) {
            deep.append("}");
        }
        try {
            SimpleJsonParser.parseObject(deep.toString());
            assertTrue("JsonParser Rejects Excessive Nesting Depth (>20)", false, "Should throw JsonParseException");
        } catch (JsonParseException e) {
            assertTrue("JsonParser Rejects Excessive Nesting Depth (>20)", e.getMessage().contains("nesting depth exceeded"), "Expected depth error");
        }
    }

    // -------------------------------------------------------------------------
    // 3. SessionManager Tests
    // -------------------------------------------------------------------------
    private static void testSessionManager() {
        System.out.println("\n--- Testing SessionManager ---");

        SessionManager sm = new SessionManager(2, 5); // 2s idle timeout, 5s max lifetime
        AuthPrincipal principal = new AuthPrincipal(1, "elena.rostova@auroraledger.org", "Elena Rostova", "USER");

        String token = sm.createSession(principal);
        assertTrue("SessionManager Generates 64-char Hex Token", token != null && token.length() == 64, "Token length: " + (token == null ? 0 : token.length()));

        // Validate active session
        Optional<AuthPrincipal> active = sm.validateSession(token);
        assertTrue("SessionManager Validates Active Token", active.isPresent() && active.get().getUserId() == 1, "Failed to validate active token");

        // Validate wrong token fails
        Optional<AuthPrincipal> wrong = sm.validateSession("0000000000000000000000000000000000000000000000000000000000000000");
        assertTrue("SessionManager Rejects Invalid Token", wrong.isEmpty(), "Invalid token was accepted");

        // Test Invalidation / Logout
        boolean invalidated = sm.invalidateSession(token);
        assertTrue("SessionManager Invalidates Session on Logout", invalidated, "Invalidation returned false");
        assertTrue("SessionManager Invalidate Rejects Subsequent Validation", sm.validateSession(token).isEmpty(), "Invalidated token still validated");

        // Test Idle Timeout
        SessionManager smTimeout = new SessionManager(1, 10); // 1s idle timeout
        String shortToken = smTimeout.createSession(principal);
        try {
            Thread.sleep(1200); // Wait for idle timeout
        } catch (InterruptedException ignored) {}
        assertTrue("SessionManager Enforces Idle Timeout", smTimeout.validateSession(shortToken).isEmpty(), "Session remained active after idle timeout");
    }

    // -------------------------------------------------------------------------
    // 4. RateLimiter Tests
    // -------------------------------------------------------------------------
    private static void testRateLimiter() {
        System.out.println("\n--- Testing RateLimiter ---");

        // Verify production defaults
        RateLimiter defaultRl = new RateLimiter();
        assertTrue("RateLimiter Default Instance Allows Initial Caller", !defaultRl.isBlocked("10.0.0.1"), "Default limiter initial state");

        // Verify configurable sliding-window limits using fast test fixture (3 attempts / 2s window)
        RateLimiter rl = new RateLimiter(3, 2); // 3 attempts, 2-second window
        String testIp = "192.168.1.100";

        assertTrue("RateLimiter Initially Allows Caller", !rl.isBlocked(testIp), "Fresh IP should not be blocked");

        rl.recordFailure(testIp);
        assertTrue("RateLimiter Allows 1 Failure", !rl.isBlocked(testIp), "1 failure blocked");
        rl.recordFailure(testIp);
        assertTrue("RateLimiter Allows 2 Failures", !rl.isBlocked(testIp), "2 failures blocked");
        rl.recordFailure(testIp);
        assertTrue("RateLimiter Configured Threshold Blocks at 3 Failures", rl.isBlocked(testIp), "3 failures not blocked");

        // Reset
        rl.reset(testIp);
        assertTrue("RateLimiter Unblocks Upon Reset", !rl.isBlocked(testIp), "Failed to unblock after reset");

        // Window expiration
        rl.recordFailure(testIp);
        rl.recordFailure(testIp);
        rl.recordFailure(testIp);
        assertTrue("RateLimiter Blocks Again", rl.isBlocked(testIp), "Not blocked");
        try {
            Thread.sleep(2200);
        } catch (InterruptedException ignored) {}
        assertTrue("RateLimiter Clears Block After Window Expiry", !rl.isBlocked(testIp), "Block not cleared after window");
    }

    // -------------------------------------------------------------------------
    // 5. AuthPrincipal & AuthMiddleware Tests
    // -------------------------------------------------------------------------
    private static void testAuthPrincipalAndMiddleware() {
        System.out.println("\n--- Testing AuthPrincipal & AuthMiddleware ---");

        AuthPrincipal user = new AuthPrincipal(1, "user@aurora.org", "User One", "USER");
        AuthPrincipal admin = new AuthPrincipal(9, "admin@aurora.org", "Admin Nine", "ADMIN");

        assertTrue("AuthPrincipal User Role Check", user.isUser() && !user.isAdmin(), "User role check failed");
        assertTrue("AuthPrincipal Admin Role Check", admin.isAdmin() && !admin.isUser(), "Admin role check failed");

        SessionManager sm = new SessionManager();
        AuthMiddleware mw = new AuthMiddleware(sm);

        assertTrue("AuthMiddleware hasRole USER", mw.hasRole(user, "USER"), "Expected USER role");
        assertTrue("AuthMiddleware hasRole ADMIN", mw.hasRole(admin, "ADMIN"), "Expected ADMIN role");
        assertTrue("AuthMiddleware isAdmin", mw.isAdmin(admin) && !mw.isAdmin(user), "isAdmin check failed");

        // Test Bearer token extraction
        MockHttpExchange ex = new MockHttpExchange("GET", "/api/test");
        ex.getRequestHeaders().set("Authorization", "Bearer sample-token-abc-123");
        String extracted = AuthMiddleware.extractBearerToken(ex);
        assertTrue("AuthMiddleware Extracts Bearer Token", "sample-token-abc-123".equals(extracted), "Token extraction failed: " + extracted);

        // Case insensitivity of 'bearer'
        ex.getRequestHeaders().set("Authorization", "bearer lowercase-token");
        assertTrue("AuthMiddleware Accepts Case-Insensitive Bearer", "lowercase-token".equals(AuthMiddleware.extractBearerToken(ex)), "Case-insensitive extraction failed");

        // Malformed auth header
        ex.getRequestHeaders().set("Authorization", "Basic dXNlcjpwYXNz");
        assertTrue("AuthMiddleware Ignores Non-Bearer Header", AuthMiddleware.extractBearerToken(ex) == null, "Non-bearer was extracted");
    }

    // -------------------------------------------------------------------------
    // 6. CORS Hardening Tests
    // -------------------------------------------------------------------------
    private static void testCorsHardening() {
        System.out.println("\n--- Testing CORS Hardening ---");

        DatabaseConfig cfg = new DatabaseConfig.Builder()
            .corsAllowedOrigins("http://localhost:3000,http://localhost:8080,null")
            .build();

        assertTrue("CORS Allows localhost:3000", cfg.isOriginAllowed("http://localhost:3000"), "localhost:3000 rejected");
        assertTrue("CORS Allows localhost:8080", cfg.isOriginAllowed("http://localhost:8080"), "localhost:8080 rejected");
        assertTrue("CORS Allows 'null' (local file)", cfg.isOriginAllowed("null"), "'null' rejected");
        assertTrue("CORS Rejects Unknown Origin", !cfg.isOriginAllowed("http://malicious-site.com"), "Malicious site was accepted");

        // Verify CORS headers applied on HttpExchange
        MockHttpExchange ex = new MockHttpExchange("GET", "/api/health");
        ex.getRequestHeaders().set("Origin", "http://localhost:3000");
        AuroraHttpServer.setCorsHeaders(ex, cfg);

        assertTrue("CORS Header Allow-Origin Matches Request Origin", "http://localhost:3000".equals(ex.getResponseHeaders().getFirst("Access-Control-Allow-Origin")), "Allow-Origin header mismatch");
        assertTrue("CORS Header Allow-Credentials Set", "true".equals(ex.getResponseHeaders().getFirst("Access-Control-Allow-Credentials")), "Allow-Credentials missing");
        assertTrue("CORS Header Vary: Origin Set", "Origin".equals(ex.getResponseHeaders().getFirst("Vary")), "Vary header missing");

        // Verify disallowed origin does not receive Allow-Origin header
        MockHttpExchange rejectedEx = new MockHttpExchange("GET", "/api/health");
        rejectedEx.getRequestHeaders().set("Origin", "http://attacker.com");
        AuroraHttpServer.setCorsHeaders(rejectedEx, cfg);

        assertTrue("CORS Header Omitted For Disallowed Origin", rejectedEx.getResponseHeaders().getFirst("Access-Control-Allow-Origin") == null, "Disallowed origin received Allow-Origin header!");
    }

    // -------------------------------------------------------------------------
    // 7. AuthHandler End-to-End Endpoint Tests
    // -------------------------------------------------------------------------
    private static void testAuthHandlerEndpoints() {
        System.out.println("\n--- Testing AuthHandler REST Endpoints ---");

        SessionManager sm = new SessionManager();
        RateLimiter rl = new RateLimiter(5, 300);

        // Create an in-memory stub UserDao containing test personas
        Map<String, UserRecord> userDb = new HashMap<>();

        // 1. Active User: Elena Rostova (password: User1Password!)
        userDb.put("elena.rostova@auroraledger.org", new UserRecord(
            1, "Elena Rostova", "elena.rostova@auroraledger.org", "USER",
            "324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514",
            "a1b2c3d4e5f60718293a4b5c6d7e8f90", "ACTIVE"
        ));

        // 2. Suspended User: Liam Patel
        userDb.put("liam.patel@auroraledger.org", new UserRecord(
            6, "Liam Patel", "liam.patel@auroraledger.org", "USER",
            "324175af958ab432fe9a7fdb84ff53efab80c9583bb137f11091907bd4a10514",
            "a1b2c3d4e5f60718293a4b5c6d7e8f90", "SUSPENDED"
        ));

        // 3. Active Admin: Maya Lin (password: Admin@123)
        userDb.put("maya.lin@auroraledger.org", new UserRecord(
            9, "Maya Lin", "maya.lin@auroraledger.org", "ADMIN",
            "fd72ccc64a40e0837f525d381c86c51d3cb67e748eb2b574c2de95cfd362bd69",
            "a1b2c3d4e5f60718293a4b5c6d7e8f90", "ACTIVE"
        ));

        // Stub UserDao subclass overriding findByEmail to use test personas
        UserDao stubUserDao = new UserDao(ConnectionFactory.getInstance()) {
            @Override
            public Optional<UserRecord> findByEmail(String email) {
                if (email == null) return Optional.empty();
                return Optional.ofNullable(userDb.get(email.trim().toLowerCase()));
            }
        };

        AuthHandler handler = new AuthHandler(stubUserDao, sm, rl);

        try {
            // A. Test CORS Preflight OPTIONS on /api/auth/login
            MockHttpExchange optionsEx = new MockHttpExchange("OPTIONS", "/api/auth/login");
            handler.handle(optionsEx);
            assertTrue("OPTIONS /api/auth/login returns 204", optionsEx.getResponseCode() == 204, "Expected 204, got " + optionsEx.getResponseCode());

            // B. Test Login with Malformed JSON
            MockHttpExchange badJsonEx = new MockHttpExchange("POST", "/api/auth/login");
            badJsonEx.setRequestBody("not-valid-json");
            handler.handle(badJsonEx);
            assertTrue("POST /api/auth/login bad JSON returns 400", badJsonEx.getResponseCode() == 400, "Expected 400, got " + badJsonEx.getResponseCode());

            // C. Test Login with Missing Password
            MockHttpExchange missingPassEx = new MockHttpExchange("POST", "/api/auth/login");
            missingPassEx.setRequestBody("{\"email\": \"elena.rostova@auroraledger.org\"}");
            handler.handle(missingPassEx);
            assertTrue("POST /api/auth/login missing password returns 400", missingPassEx.getResponseCode() == 400, "Expected 400, got " + missingPassEx.getResponseCode());

            // D. Test Login with Non-Existent User
            MockHttpExchange nonExistentEx = new MockHttpExchange("POST", "/api/auth/login");
            nonExistentEx.setRequestBody("{\"email\": \"nobody@aurora.org\", \"password\": \"SomePassword!\"}");
            handler.handle(nonExistentEx);
            assertTrue("POST /api/auth/login unknown email returns 401", nonExistentEx.getResponseCode() == 401, "Expected 401, got " + nonExistentEx.getResponseCode());

            // E. Test Login with Suspended Account
            MockHttpExchange suspendedEx = new MockHttpExchange("POST", "/api/auth/login");
            suspendedEx.setRequestBody("{\"email\": \"liam.patel@auroraledger.org\", \"password\": \"User1Password!\"}");
            handler.handle(suspendedEx);
            assertTrue("POST /api/auth/login suspended account returns 401", suspendedEx.getResponseCode() == 401, "Expected 401, got " + suspendedEx.getResponseCode());
            assertTrue("Suspended message details", suspendedEx.getResponseBodyAsString().contains("suspended or inactive"), "Expected suspended message");

            // F. Test Login with Invalid Password
            MockHttpExchange badPassEx = new MockHttpExchange("POST", "/api/auth/login");
            badPassEx.setRequestBody("{\"email\": \"elena.rostova@auroraledger.org\", \"password\": \"WrongPassword!\"}");
            handler.handle(badPassEx);
            assertTrue("POST /api/auth/login bad password returns 401", badPassEx.getResponseCode() == 401, "Expected 401, got " + badPassEx.getResponseCode());

            // G. Test Login with Valid Credentials (Elena Rostova)
            MockHttpExchange validLoginEx = new MockHttpExchange("POST", "/api/auth/login");
            validLoginEx.setRequestBody("{\"email\": \"elena.rostova@auroraledger.org\", \"password\": \"password123\"}");
            handler.handle(validLoginEx);
            assertTrue("POST /api/auth/login valid returns 200", validLoginEx.getResponseCode() == 200, "Expected 200, got " + validLoginEx.getResponseCode());

            String loginResponse = validLoginEx.getResponseBodyAsString();
            Map<String, Object> loginMap = SimpleJsonParser.parseObject(loginResponse);
            String sessionToken = (String) loginMap.get("token");
            assertTrue("Login Response contains session token", sessionToken != null && sessionToken.length() == 64, "Missing valid session token");

            @SuppressWarnings("unchecked")
            Map<String, Object> userObj = (Map<String, Object>) loginMap.get("user");
            assertTrue("Login Response contains user info", userObj != null && "Elena Rostova".equals(userObj.get("fullName")), "User object mismatch");
            assertTrue("Login Response does not leak password hash", !loginResponse.contains("passwordHash") && !loginResponse.contains("passwordSalt"), "Security violation: secret hash/salt in login response!");

            // H. Test Protected GET /api/auth/me without token
            MockHttpExchange meNoTokenEx = new MockHttpExchange("GET", "/api/auth/me");
            handler.handle(meNoTokenEx);
            assertTrue("GET /api/auth/me without token returns 401", meNoTokenEx.getResponseCode() == 401, "Expected 401, got " + meNoTokenEx.getResponseCode());

            // I. Test Protected GET /api/auth/me with valid Bearer token
            MockHttpExchange meValidTokenEx = new MockHttpExchange("GET", "/api/auth/me");
            meValidTokenEx.getRequestHeaders().set("Authorization", "Bearer " + sessionToken);
            handler.handle(meValidTokenEx);
            assertTrue("GET /api/auth/me with valid token returns 200", meValidTokenEx.getResponseCode() == 200, "Expected 200, got " + meValidTokenEx.getResponseCode());

            String meResponse = meValidTokenEx.getResponseBodyAsString();
            Map<String, Object> meMap = SimpleJsonParser.parseObject(meResponse);
            assertTrue("GET /api/auth/me returns Elena Rostova principal", "elena.rostova@auroraledger.org".equals(meMap.get("email")), "Email mismatch in me response");
            assertTrue("GET /api/auth/me returns role USER", "USER".equals(meMap.get("role")), "Role mismatch in me response");

            // J. Test POST /api/auth/logout
            MockHttpExchange logoutEx = new MockHttpExchange("POST", "/api/auth/logout");
            logoutEx.getRequestHeaders().set("Authorization", "Bearer " + sessionToken);
            handler.handle(logoutEx);
            assertTrue("POST /api/auth/logout returns 204", logoutEx.getResponseCode() == 204, "Expected 204, got " + logoutEx.getResponseCode());

            // K. Test GET /api/auth/me after logout -> should be 401
            MockHttpExchange meAfterLogoutEx = new MockHttpExchange("GET", "/api/auth/me");
            meAfterLogoutEx.getRequestHeaders().set("Authorization", "Bearer " + sessionToken);
            handler.handle(meAfterLogoutEx);
            assertTrue("GET /api/auth/me after logout returns 401", meAfterLogoutEx.getResponseCode() == 401, "Expected 401 after session invalidation, got " + meAfterLogoutEx.getResponseCode());

            // L. Test Admin Login (Maya Lin)
            MockHttpExchange adminLoginEx = new MockHttpExchange("POST", "/api/auth/login");
            adminLoginEx.setRequestBody("{\"email\": \"maya.lin@auroraledger.org\", \"password\": \"Admin@123\"}");
            handler.handle(adminLoginEx);
            assertTrue("POST /api/auth/login Admin returns 200", adminLoginEx.getResponseCode() == 200, "Expected 200, got " + adminLoginEx.getResponseCode());

            Map<String, Object> adminMap = SimpleJsonParser.parseObject(adminLoginEx.getResponseBodyAsString());
            @SuppressWarnings("unchecked")
            Map<String, Object> adminUser = (Map<String, Object>) adminMap.get("user");
            assertTrue("Admin User Role is ADMIN", "ADMIN".equals(adminUser.get("role")), "Expected ADMIN role");

        } catch (Exception e) {
            assertTrue("Exception during AuthHandler tests: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // -------------------------------------------------------------------------
    // MockHttpExchange: In-memory HttpExchange implementation for testing
    // -------------------------------------------------------------------------
    private static final class MockHttpExchange extends HttpExchange {
        private final String method;
        private final URI uri;
        private final Headers requestHeaders = new Headers();
        private final Headers responseHeaders = new Headers();
        private InputStream requestBody = new ByteArrayInputStream(new byte[0]);
        private final ByteArrayOutputStream responseBody = new ByteArrayOutputStream();
        private int responseCode = -1;
        private long responseLength = 0;

        public MockHttpExchange(String method, String path) {
            this.method = method;
            this.uri = URI.create(path);
        }

        public void setRequestBody(String body) {
            this.requestBody = new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
        }

        public String getResponseBodyAsString() {
            return responseBody.toString(StandardCharsets.UTF_8);
        }

        @Override
        public Headers getRequestHeaders() {
            return requestHeaders;
        }

        @Override
        public Headers getResponseHeaders() {
            return responseHeaders;
        }

        @Override
        public URI getRequestURI() {
            return uri;
        }

        @Override
        public String getRequestMethod() {
            return method;
        }

        @Override
        public HttpContext getHttpContext() {
            return null;
        }

        @Override
        public void close() {
        }

        @Override
        public InputStream getRequestBody() {
            return requestBody;
        }

        @Override
        public OutputStream getResponseBody() {
            return responseBody;
        }

        @Override
        public void sendResponseHeaders(int rCode, long responseLength) throws IOException {
            this.responseCode = rCode;
            this.responseLength = responseLength;
        }

        @Override
        public InetSocketAddress getRemoteAddress() {
            return new InetSocketAddress("127.0.0.1", 12345);
        }

        @Override
        public int getResponseCode() {
            return responseCode;
        }

        @Override
        public InetSocketAddress getLocalAddress() {
            return new InetSocketAddress("127.0.0.1", 8080);
        }

        @Override
        public String getProtocol() {
            return "HTTP/1.1";
        }

        @Override
        public Object getAttribute(String name) {
            return null;
        }

        @Override
        public void setAttribute(String name, Object value) {
        }

        @Override
        public void setStreams(InputStream i, OutputStream o) {
        }

        @Override
        public HttpPrincipal getPrincipal() {
            return null;
        }
    }
}
