package com.aurora.ledger;

import com.aurora.ledger.auth.AuthMiddleware;
import com.aurora.ledger.auth.AuthPrincipal;
import com.aurora.ledger.auth.FirebaseTokenVerifier;
import com.aurora.ledger.auth.FirebaseTokenVerifier.CertificateProvider;
import com.aurora.ledger.auth.FirebaseTokenVerifier.FirebaseVerificationException;
import com.aurora.ledger.auth.FirebaseTokenVerifier.VerifiedFirebaseToken;
import com.aurora.ledger.auth.PasswordVerifier;
import com.aurora.ledger.auth.RateLimiter;
import com.aurora.ledger.auth.SessionManager;
import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.dao.AdminPortalDao;
import com.aurora.ledger.dao.UserDao;
import com.aurora.ledger.dao.UserDao.UserRecord;
import com.aurora.ledger.dao.UserPortalDao;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.http.JsonUtil;
import com.aurora.ledger.http.SimpleJsonParser;
import com.aurora.ledger.http.handler.AdminPortalHandler;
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
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.sql.SQLException;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Offline unit test suite for Firebase Admin Panel Authentication (Java 11 pure standard library).
 * Executes completely in memory with zero Oracle DB operations and zero external network calls.
 */
public final class FirebaseAdminAuthTest {

    private static final String TEST_PROJECT_ID = "aurora-ledger-test-proj";
    private static final String TEST_KID = "test-rsa-key-1";
    private static final long FIXED_NOW = 1_796_200_000L;

    private static int totalTests = 0;
    private static int passedTests = 0;
    private static int failedTests = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER - Firebase Admin Authentication Offline Unit Suite");
        System.out.println("====================================================================");

        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();
        CertificateProvider certProvider = forceRefresh -> Collections.singletonMap(TEST_KID, kp.getPublic());

        testConfigDefaultsAndBuilder();
        testTokenVerifier(kp.getPrivate(), certProvider);
        testAuthHandlerFirebaseEndpoints(kp.getPrivate(), certProvider);
        testAdminPortalRequireFirebaseEnforcement();

        System.out.println("====================================================================");
        System.out.println("FIREBASE ADMIN AUTH TEST RESULTS: " + passedTests + "/" + totalTests + " PASSED, " + failedTests + " FAILED");
        System.out.println("====================================================================");

        if (failedTests > 0) {
            System.exit(1);
        }
    }

    private static void assertTrue(String name, boolean condition, String details) {
        totalTests++;
        if (condition) {
            passedTests++;
            System.out.println("[PASS] " + name);
        } else {
            failedTests++;
            System.err.println("[FAIL] " + name + " -> " + details);
        }
    }

    private static void testConfigDefaultsAndBuilder() {
        DatabaseConfig defaults = new DatabaseConfig.Builder().build();
        assertTrue("Default Firebase config is unconfigured", !defaults.isFirebaseConfigured(), "Expected false");
        assertTrue("Default Firebase web config is unconfigured", !defaults.isFirebaseWebClientConfigured(), "Expected false");
        assertTrue("Default adminRequireFirebase is false", !defaults.isAdminRequireFirebase(), "Expected false");

        DatabaseConfig configured = new DatabaseConfig.Builder()
            .firebaseProjectId(TEST_PROJECT_ID)
            .firebaseApiKey("public-web-key-placeholder")
            .firebaseAuthDomain(TEST_PROJECT_ID + ".firebaseapp.com")
            .firebaseAdminEmails("Admin1@Example.com, admin2@example.com")
            .adminRequireFirebase(true)
            .build();

        assertTrue("Configured Firebase project detected", configured.isFirebaseConfigured(), "Expected true");
        assertTrue("Configured Firebase web client detected", configured.isFirebaseWebClientConfigured(), "Expected true");
        assertTrue("Configured admin emails normalized lowercase",
            configured.getFirebaseAdminEmails().contains("admin1@example.com")
                && configured.getFirebaseAdminEmails().contains("admin2@example.com"),
            "Normalized emails missing");
        assertTrue("Configured adminRequireFirebase is true", configured.isAdminRequireFirebase(), "Expected true");
    }

    private static void testTokenVerifier(PrivateKey privateKey, CertificateProvider certProvider) throws Exception {
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(TEST_PROJECT_ID, certProvider, () -> FIXED_NOW);

        String validJwt = signJwt(privateKey, TEST_KID, "RS256", buildClaims(
            TEST_PROJECT_ID,
            "https://securetoken.google.com/" + TEST_PROJECT_ID,
            "firebase-uid-admin-1",
            "ayush.thakur@aurora.local",
            true,
            FIXED_NOW - 60,
            FIXED_NOW + 3600
        ));

        VerifiedFirebaseToken verified = verifier.verify(validJwt);
        assertTrue("Valid RS256 Firebase token accepted",
            "ayush.thakur@aurora.local".equals(verified.getEmail()) && verified.isEmailVerified(),
            "Unexpected claims");

        String expiredJwt = signJwt(privateKey, TEST_KID, "RS256", buildClaims(
            TEST_PROJECT_ID,
            "https://securetoken.google.com/" + TEST_PROJECT_ID,
            "firebase-uid-admin-1",
            "ayush.thakur@aurora.local",
            true,
            FIXED_NOW - 7200,
            FIXED_NOW - 120
        ));
        assertThrowsVerification(verifier, expiredJwt, "Expired token rejected");

        String wrongAudJwt = signJwt(privateKey, TEST_KID, "RS256", buildClaims(
            "wrong-project-id",
            "https://securetoken.google.com/" + TEST_PROJECT_ID,
            "firebase-uid-admin-1",
            "ayush.thakur@aurora.local",
            true,
            FIXED_NOW - 60,
            FIXED_NOW + 3600
        ));
        assertThrowsVerification(verifier, wrongAudJwt, "Wrong audience rejected");

        String wrongIssJwt = signJwt(privateKey, TEST_KID, "RS256", buildClaims(
            TEST_PROJECT_ID,
            "https://securetoken.google.com/wrong-project",
            "firebase-uid-admin-1",
            "ayush.thakur@aurora.local",
            true,
            FIXED_NOW - 60,
            FIXED_NOW + 3600
        ));
        assertThrowsVerification(verifier, wrongIssJwt, "Wrong issuer rejected");

        String unverifiedEmailJwt = signJwt(privateKey, TEST_KID, "RS256", buildClaims(
            TEST_PROJECT_ID,
            "https://securetoken.google.com/" + TEST_PROJECT_ID,
            "firebase-uid-admin-1",
            "ayush.thakur@aurora.local",
            false,
            FIXED_NOW - 60,
            FIXED_NOW + 3600
        ));
        assertThrowsVerification(verifier, unverifiedEmailJwt, "Unverified email rejected");

        String unknownKidJwt = signJwt(privateKey, "unknown-kid", "RS256", buildClaims(
            TEST_PROJECT_ID,
            "https://securetoken.google.com/" + TEST_PROJECT_ID,
            "firebase-uid-admin-1",
            "ayush.thakur@aurora.local",
            true,
            FIXED_NOW - 60,
            FIXED_NOW + 3600
        ));
        assertThrowsVerification(verifier, unknownKidJwt, "Unknown kid rejected");

        String[] split = validJwt.split("\\.");
        String tampered = split[0] + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(
            buildClaims(
                TEST_PROJECT_ID,
                "https://securetoken.google.com/" + TEST_PROJECT_ID,
                "firebase-uid-admin-1",
                "attacker@aurora.local",
                true,
                FIXED_NOW - 60,
                FIXED_NOW + 3600
            ).getBytes(StandardCharsets.UTF_8)
        ) + "." + split[2];
        assertThrowsVerification(verifier, tampered, "Tampered JWT payload signature rejected");
    }

    private static void assertThrowsVerification(FirebaseTokenVerifier verifier, String jwt, String testName) {
        try {
            verifier.verify(jwt);
            assertTrue(testName, false, "Expected FirebaseVerificationException");
        } catch (FirebaseVerificationException expected) {
            assertTrue(testName, true, "");
        } catch (IOException unexpected) {
            assertTrue(testName, false, "Unexpected IOException: " + unexpected.getMessage());
        }
    }

    private static void testAuthHandlerFirebaseEndpoints(PrivateKey privateKey, CertificateProvider certProvider) throws Exception {
        UserDao stubUserDao = createStubUserDao();

        // 1. Unconfigured Firebase returns configured:false and 503 on admin-login
        DatabaseConfig unconfigured = new DatabaseConfig.Builder().build();
        AuthHandler unconfiguredHandler = new AuthHandler(stubUserDao, new SessionManager(), new RateLimiter(), unconfigured, null);

        MockHttpExchange cfgEx = new MockHttpExchange("GET", "/api/auth/firebase/config");
        unconfiguredHandler.handle(cfgEx);
        assertTrue("GET /api/auth/firebase/config returns 200 when unconfigured", cfgEx.getResponseCode() == 200,
            "Status: " + cfgEx.getResponseCode());
        Map<String, Object> cfgJson = SimpleJsonParser.parseObject(cfgEx.getResponseBodyAsString());
        assertTrue("Unconfigured config response has configured=false", Boolean.FALSE.equals(cfgJson.get("configured")),
            cfgEx.getResponseBodyAsString());

        MockHttpExchange login503Ex = new MockHttpExchange("POST", "/api/auth/firebase/admin-login");
        login503Ex.setRequestBody("{\"idToken\":\"abc\"}");
        unconfiguredHandler.handle(login503Ex);
        assertTrue("POST /api/auth/firebase/admin-login returns 503 when unconfigured", login503Ex.getResponseCode() == 503,
            "Status: " + login503Ex.getResponseCode());

        // 2. Configured Firebase verifier
        DatabaseConfig configured = new DatabaseConfig.Builder()
            .firebaseProjectId(TEST_PROJECT_ID)
            .firebaseApiKey("test-public-api-key")
            .firebaseAuthDomain(TEST_PROJECT_ID + ".firebaseapp.com")
            .firebaseAppId("1:123:web:abc")
            .firebaseAdminEmails("delegate.admin@example.com")
            .firebaseAdminActorEmail("ayush.thakur@aurora.local")
            .build();
        SessionManager sessionMgr = new SessionManager();
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(TEST_PROJECT_ID, certProvider, () -> FIXED_NOW);
        AuthHandler handler = new AuthHandler(stubUserDao, sessionMgr, new RateLimiter(), configured, verifier);

        MockHttpExchange cfg2Ex = new MockHttpExchange("GET", "/api/auth/firebase/config");
        handler.handle(cfg2Ex);
        Map<String, Object> cfg2Json = SimpleJsonParser.parseObject(cfg2Ex.getResponseBodyAsString());
        assertTrue("Configured config returns configured=true and projectId",
            Boolean.TRUE.equals(cfg2Json.get("configured")) && TEST_PROJECT_ID.equals(cfg2Json.get("projectId")),
            cfg2Ex.getResponseBodyAsString());

        // Missing token -> 400
        MockHttpExchange emptyEx = new MockHttpExchange("POST", "/api/auth/firebase/admin-login");
        emptyEx.setRequestBody("{}");
        handler.handle(emptyEx);
        assertTrue("Empty idToken returns 400", emptyEx.getResponseCode() == 400, "Status: " + emptyEx.getResponseCode());

        // Standard USER token rejected from Admin Login -> 403
        String userJwt = signJwt(privateKey, TEST_KID, "RS256", buildClaims(
            TEST_PROJECT_ID,
            "https://securetoken.google.com/" + TEST_PROJECT_ID,
            "uid-user-1",
            "abhishek.jadhav@test.local",
            true,
            FIXED_NOW - 60,
            FIXED_NOW + 3600
        ));
        MockHttpExchange userEx = new MockHttpExchange("POST", "/api/auth/firebase/admin-login");
        userEx.setRequestBody("{\"idToken\":\"" + userJwt + "\"}");
        handler.handle(userEx);
        assertTrue("Standard USER email rejected from Firebase Admin login with 403", userEx.getResponseCode() == 403,
            "Status: " + userEx.getResponseCode());

        // Unknown email not allowlisted -> 403
        String strangerJwt = signJwt(privateKey, TEST_KID, "RS256", buildClaims(
            TEST_PROJECT_ID,
            "https://securetoken.google.com/" + TEST_PROJECT_ID,
            "uid-stranger",
            "stranger@example.com",
            true,
            FIXED_NOW - 60,
            FIXED_NOW + 3600
        ));
        MockHttpExchange strangerEx = new MockHttpExchange("POST", "/api/auth/firebase/admin-login");
        strangerEx.setRequestBody("{\"idToken\":\"" + strangerJwt + "\"}");
        handler.handle(strangerEx);
        assertTrue("Unlisted email rejected from Firebase Admin login with 403", strangerEx.getResponseCode() == 403,
            "Status: " + strangerEx.getResponseCode());

        // Valid ADMIN email in APP_USERS -> 200 OK
        String adminJwt = signJwt(privateKey, TEST_KID, "RS256", buildClaims(
            TEST_PROJECT_ID,
            "https://securetoken.google.com/" + TEST_PROJECT_ID,
            "uid-admin-9",
            "ayush.thakur@aurora.local",
            true,
            FIXED_NOW - 60,
            FIXED_NOW + 3600
        ));
        MockHttpExchange adminEx = new MockHttpExchange("POST", "/api/auth/firebase/admin-login");
        adminEx.setRequestBody("{\"idToken\":\"" + adminJwt + "\"}");
        handler.handle(adminEx);
        assertTrue("Valid ADMIN Firebase login returns 200", adminEx.getResponseCode() == 200,
            "Status: " + adminEx.getResponseCode());
        Map<String, Object> adminBody = SimpleJsonParser.parseObject(adminEx.getResponseBodyAsString());
        String adminToken = (String) adminBody.get("token");
        assertTrue("Firebase admin login returns 64-char token and FIREBASE provider",
            adminToken != null && adminToken.length() == 64 && "FIREBASE".equals(adminBody.get("authProvider")),
            adminEx.getResponseBodyAsString());

        // /api/auth/me exposes authProvider=FIREBASE
        MockHttpExchange meEx = new MockHttpExchange("GET", "/api/auth/me");
        meEx.getRequestHeaders().set("Authorization", "Bearer " + adminToken);
        handler.handle(meEx);
        Map<String, Object> meBody = SimpleJsonParser.parseObject(meEx.getResponseBodyAsString());
        assertTrue("/api/auth/me reports authProvider=FIREBASE and role=ADMIN",
            "FIREBASE".equals(meBody.get("authProvider")) && "ADMIN".equals(meBody.get("role")),
            meEx.getResponseBodyAsString());

        // Existing User Portal /api/auth/login still works and sets authProvider=LOCAL
        MockHttpExchange localLoginEx = new MockHttpExchange("POST", "/api/auth/login");
        localLoginEx.setRequestBody("{\"email\":\"abhishek.jadhav@test.local\",\"password\":\"password123\"}");
        handler.handle(localLoginEx);
        assertTrue("Existing User Portal /api/auth/login returns 200", localLoginEx.getResponseCode() == 200,
            "Status: " + localLoginEx.getResponseCode());
        Map<String, Object> localBody = SimpleJsonParser.parseObject(localLoginEx.getResponseBodyAsString());
        String userToken = (String) localBody.get("token");
        MockHttpExchange userMeEx = new MockHttpExchange("GET", "/api/auth/me");
        userMeEx.getRequestHeaders().set("Authorization", "Bearer " + userToken);
        handler.handle(userMeEx);
        Map<String, Object> userMeBody = SimpleJsonParser.parseObject(userMeEx.getResponseBodyAsString());
        assertTrue("User Portal /api/auth/me reports authProvider=LOCAL and role=USER",
            "LOCAL".equals(userMeBody.get("authProvider")) && "USER".equals(userMeBody.get("role")),
            userMeEx.getResponseBodyAsString());
    }

    private static void testAdminPortalRequireFirebaseEnforcement() throws Exception {
        DatabaseConfig strictConfig = new DatabaseConfig.Builder()
            .firebaseProjectId(TEST_PROJECT_ID)
            .adminRequireFirebase(true)
            .build();
        ConnectionFactory cf = new ConnectionFactory(strictConfig) {};
        SessionManager sessionMgr = new SessionManager();
        AuthMiddleware middleware = new AuthMiddleware(sessionMgr);

        AdminPortalDao stubAdminDao = new AdminPortalDao(cf) {
            @Override
            public DashboardKpis getDashboardKpis() {
                return new DashboardKpis(1, 2, 1, 1, 0, 0);
            }
        };
        UserPortalDao stubUserPortalDao = new UserPortalDao(cf);

        AdminPortalHandler strictHandler = new AdminPortalHandler(cf);
        // Use custom middleware via SessionManager singleton test or direct AdminPortalHandler(cf):
        String localAdminToken = SessionManager.getInstance().createSession(
            new AuthPrincipal(9, "ayush.thakur@aurora.local", "AYUSH THAKUR", "ADMIN", "LOCAL")
        );
        MockHttpExchange localAdminEx = new MockHttpExchange("GET", "/api/admin/kpis");
        localAdminEx.getRequestHeaders().set("Authorization", "Bearer " + localAdminToken);
        strictHandler.handle(localAdminEx);
        assertTrue("When AURORA_ADMIN_REQUIRE_FIREBASE=true, LOCAL admin token gets 403",
            localAdminEx.getResponseCode() == 403,
            "Status: " + localAdminEx.getResponseCode());

        // Clean up singleton session created for strict check
        SessionManager.getInstance().invalidateSession(localAdminToken);
    }

    private static UserDao createStubUserDao() {
        String salt = "0123456789abcdef0123456789abcdef";
        String userHash = PasswordVerifier.hashPassword("password123", salt);
        String adminHash = PasswordVerifier.hashPassword("Admin@123", salt);

        Map<String, UserRecord> users = new HashMap<>();
        users.put("abhishek.jadhav@test.local",
            new UserRecord(1L, "Abhishek Jadhav", "abhishek.jadhav@test.local", "USER", userHash, salt, "ACTIVE"));
        users.put("ayush.thakur@aurora.local",
            new UserRecord(9L, "AYUSH THAKUR", "ayush.thakur@aurora.local", "ADMIN", adminHash, salt, "ACTIVE"));

        return new UserDao(ConnectionFactory.getInstance()) {
            @Override
            public Optional<UserRecord> findByEmail(String email) throws SQLException {
                if (email == null) return Optional.empty();
                return Optional.ofNullable(users.get(email.trim().toLowerCase()));
            }
        };
    }

    private static String buildClaims(String aud, String iss, String sub, String email, boolean emailVerified, long iat, long exp) {
        return "{"
            + "\"aud\":\"" + JsonUtil.escape(aud) + "\","
            + "\"iss\":\"" + JsonUtil.escape(iss) + "\","
            + "\"sub\":\"" + JsonUtil.escape(sub) + "\","
            + "\"email\":\"" + JsonUtil.escape(email) + "\","
            + "\"email_verified\":" + emailVerified + ","
            + "\"auth_time\":" + iat + ","
            + "\"iat\":" + iat + ","
            + "\"exp\":" + exp
            + "}";
    }

    private static String signJwt(PrivateKey privateKey, String kid, String alg, String payloadJson) throws Exception {
        String headerJson = "{\"alg\":\"" + alg + "\",\"typ\":\"JWT\",\"kid\":\"" + kid + "\"}";
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String headerB64 = encoder.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
        String payloadB64 = encoder.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = headerB64 + "." + payloadB64;

        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(privateKey);
        sig.update(signingInput.getBytes(StandardCharsets.US_ASCII));
        String sigB64 = encoder.encodeToString(sig.sign());
        return signingInput + "." + sigB64;
    }

    private static final class MockHttpExchange extends HttpExchange {
        private final String method;
        private final URI uri;
        private final Headers requestHeaders = new Headers();
        private final Headers responseHeaders = new Headers();
        private final ByteArrayOutputStream responseBody = new ByteArrayOutputStream();
        private InputStream requestBody = new ByteArrayInputStream(new byte[0]);
        private int responseCode = -1;

        MockHttpExchange(String method, String path) {
            this.method = method;
            this.uri = URI.create("http://localhost:8080" + path);
        }

        void setRequestBody(String body) {
            this.requestBody = new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
        }

        String getResponseBodyAsString() {
            return new String(responseBody.toByteArray(), StandardCharsets.UTF_8);
        }

        @Override public Headers getRequestHeaders() { return requestHeaders; }
        @Override public Headers getResponseHeaders() { return responseHeaders; }
        @Override public URI getRequestURI() { return uri; }
        @Override public String getRequestMethod() { return method; }
        @Override public HttpContext getHttpContext() { return null; }
        @Override public void close() {}
        @Override public InputStream getRequestBody() { return requestBody; }
        @Override public OutputStream getResponseBody() { return responseBody; }
        @Override public void sendResponseHeaders(int rCode, long responseLength) { this.responseCode = rCode; }
        @Override public InetSocketAddress getRemoteAddress() { return new InetSocketAddress("127.0.0.1", 50000); }
        @Override public int getResponseCode() { return responseCode; }
        @Override public InetSocketAddress getLocalAddress() { return new InetSocketAddress("127.0.0.1", 8080); }
        @Override public String getProtocol() { return "HTTP/1.1"; }
        @Override public Object getAttribute(String name) { return null; }
        @Override public void setAttribute(String name, Object value) {}
        @Override public void setStreams(InputStream i, OutputStream o) {}
        @Override public HttpPrincipal getPrincipal() { return null; }
    }
}
