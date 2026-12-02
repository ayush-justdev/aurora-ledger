package com.aurora.ledger;

import com.aurora.ledger.auth.AuthMiddleware;
import com.aurora.ledger.auth.AuthPrincipal;
import com.aurora.ledger.auth.SessionManager;
import com.aurora.ledger.dao.UserPortalDao;
import com.aurora.ledger.dao.UserPortalDao.DeletionRequestRecord;
import com.aurora.ledger.dao.UserPortalDao.RequestItemRecord;
import com.aurora.ledger.dao.UserPortalDao.UserDataRecord;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.http.SimpleJsonParser;
import com.aurora.ledger.http.handler.UserPortalHandler;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Automated Unit & Mock Integration Test Suite for Milestone B3: User Portal Operations.
 *
 * <p>Validates all 15 functional requirements specified in the coordinator scope:
 * <ol>
 *   <li>Authenticated user retrieves own personal data (GET /api/users/{userId}/data)</li>
 *   <li>Unauthenticated request is rejected (401)</li>
 *   <li>User cannot retrieve another user's personal data (403)</li>
 *   <li>Admin access across users is correctly permitted (200)</li>
 *   <li>Invalid user ID path parameter is rejected (400)</li>
 *   <li>Empty personal data result is handled cleanly ([])</li>
 *   <li>Valid deletion request is submitted via PKG_COMPLIANCE_ENGINE (POST /api/requests -> 201)</li>
 *   <li>Missing or blank reason is rejected (400)</li>
 *   <li>Conflicting client-supplied userId is rejected (403)</li>
 *   <li>Duplicate active request conflict is handled (ORA-20014 -> 409)</li>
 *   <li>No active personal data error is handled (ORA-20015 -> 422)</li>
 *   <li>Account inactive error is handled (ORA-20013 -> 400)</li>
 *   <li>Request history with item status breakdown is returned (GET /api/users/{userId}/requests -> 200)</li>
 *   <li>Empty request history is handled cleanly ([])</li>
 *   <li>Another user's request history is inaccessible to standard users (403)</li>
 *   <li>Unexpected SQL exceptions are safely handled without leakage (500)</li>
 * </ol>
 */
public final class UserPortalIntegrationTest {

    private static int totalTests = 0;
    private static int passedTests = 0;
    private static int failedTests = 0;

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER - Milestone B3 User Portal Integration Test Suite");
        System.out.println("====================================================================");

        testPersonalDataRetrieval();
        testDeletionRequestSubmission();
        testDeletionRequestHistory();
        testErrorAndExceptionHandling();

        System.out.println("====================================================================");
        System.out.println("B3 TEST RESULTS: " + passedTests + "/" + totalTests + " PASSED, " + failedTests + " FAILED");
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
    // Test Setup Fixture
    // -------------------------------------------------------------------------
    private static TestFixture setupFixture() {
        SessionManager sessionManager = new SessionManager();
        AuthMiddleware authMiddleware = new AuthMiddleware(sessionManager);

        // Standard user: Abhishek Jadhav (id: 1)
        AuthPrincipal user1 = new AuthPrincipal(1, "abhishek.jadhav@test.local", "Abhishek Jadhav", "USER");
        String tokenUser1 = sessionManager.createSession(user1);

        // Standard user: Nilesh Sanap (id: 2)
        AuthPrincipal user2 = new AuthPrincipal(2, "nilesh.sanap@test.local", "Nilesh Sanap", "USER");
        String tokenUser2 = sessionManager.createSession(user2);

        // Compliance Admin: AYUSH THAKUR (id: 9)
        AuthPrincipal admin9 = new AuthPrincipal(9, "ayush.thakur@aurora.local", "AYUSH THAKUR", "ADMIN");
        String tokenAdmin = sessionManager.createSession(admin9);

        // In-memory Mock UserPortalDao
        MockUserPortalDao stubDao = new MockUserPortalDao();

        // Seed mock data for User 1 (2 records)
        stubDao.addUserData(1, new UserDataRecord(
            1, 1, "SEARCH_HISTORY", "In-App Query Records", "STANDARD",
            "privacy compliance regulation", Instant.parse("2026-10-25T10:00:00Z"),
            0, null, 10, "GDPR Recital 39 (Data Minimization)"
        ));
        stubDao.addUserData(1, new UserDataRecord(
            2, 1, "WISHLIST", "Saved Consumer Favourites", "STANDARD",
            "Hardware Security Key #482", Instant.parse("2026-10-28T12:00:00Z"),
            0, null, 3, "Consent-based Marketing Policy"
        ));

        // Seed mock data for User 2 (1 record)
        stubDao.addUserData(2, new UserDataRecord(
            3, 2, "PURCHASE_HISTORY", "Tax Commercial Records", "SENSITIVE",
            "Invoice #2026-9921", Instant.parse("2026-01-15T09:00:00Z"),
            0, null, 730, "Statutory Commercial Code & Tax Law"
        ));

        // Seed mock request for User 1 with items
        DeletionRequestRecord req1 = new DeletionRequestRecord(
            101, 1, Instant.parse("2026-11-04T14:00:00Z"),
            "Consent revoked for in-app search telemetries", "PENDING", null, null, null
        );
        req1.addItem(new RequestItemRecord(
            1, 101, 1, "SEARCH_HISTORY", "APPROVED", "Retention period expired", null, null, null
        ));
        req1.addItem(new RequestItemRecord(
            2, 101, 2, "WISHLIST", "PENDING", "Awaiting evaluation", null, null, null
        ));
        stubDao.addRequest(1, req1);

        UserPortalHandler handler = new UserPortalHandler(stubDao, authMiddleware);

        return new TestFixture(handler, stubDao, tokenUser1, tokenUser2, tokenAdmin);
    }

    // -------------------------------------------------------------------------
    // 1. Tests: GET /api/users/{userId}/data
    // -------------------------------------------------------------------------
    private static void testPersonalDataRetrieval() {
        System.out.println("\n--- 1. Testing GET /api/users/{userId}/data ---");
        TestFixture f = setupFixture();

        try {
            // A. Authenticated user retrieves own personal data
            MockHttpExchange ex1 = new MockHttpExchange("GET", "/api/users/1/data");
            ex1.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            f.handler.handle(ex1);

            assertTrue("GET /api/users/1/data by owner returns 200", ex1.getResponseCode() == 200, "Status: " + ex1.getResponseCode());
            List<Object> list1 = SimpleJsonParser.parseArray(ex1.getResponseBodyAsString());
            assertTrue("Owner receives 2 personal data items", list1.size() == 2, "Size: " + list1.size());

            @SuppressWarnings("unchecked")
            Map<String, Object> firstItem = (Map<String, Object>) list1.get(0);
            assertTrue("Item contains categoryCode SEARCH_HISTORY", "SEARCH_HISTORY".equals(firstItem.get("categoryCode")), "catCode: " + firstItem.get("categoryCode"));
            assertTrue("Item contains dataValue", "privacy compliance regulation".equals(firstItem.get("dataValue")), "val: " + firstItem.get("dataValue"));
            assertTrue("Item contains retentionDays", Long.valueOf(10).equals(firstItem.get("retentionDays")), "retDays: " + firstItem.get("retentionDays"));

            // B. Unauthenticated request is rejected (401)
            MockHttpExchange exNoAuth = new MockHttpExchange("GET", "/api/users/1/data");
            f.handler.handle(exNoAuth);
            assertTrue("Unauthenticated GET /api/users/1/data returns 401", exNoAuth.getResponseCode() == 401, "Expected 401, got " + exNoAuth.getResponseCode());

            // C. User cannot retrieve another user's personal data (403)
            MockHttpExchange exCrossUser = new MockHttpExchange("GET", "/api/users/2/data");
            exCrossUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1); // User 1 requesting User 2
            f.handler.handle(exCrossUser);
            assertTrue("User 1 requesting User 2 data returns 403 Forbidden", exCrossUser.getResponseCode() == 403, "Expected 403, got " + exCrossUser.getResponseCode());
            assertTrue("Forbidden response details", exCrossUser.getResponseBodyAsString().contains("Access denied"), "Missing access denied msg");

            // D. Admin access across users is permitted (200)
            MockHttpExchange exAdmin = new MockHttpExchange("GET", "/api/users/1/data");
            exAdmin.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAdmin);
            assertTrue("Admin requesting User 1 data returns 200 OK", exAdmin.getResponseCode() == 200, "Expected 200, got " + exAdmin.getResponseCode());

            // E. Invalid user ID path parameter is rejected (400)
            MockHttpExchange exInvalidId = new MockHttpExchange("GET", "/api/users/non-numeric/data");
            exInvalidId.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            f.handler.handle(exInvalidId);
            assertTrue("Non-numeric user ID path returns 400 Bad Request", exInvalidId.getResponseCode() == 400, "Expected 400, got " + exInvalidId.getResponseCode());

            MockHttpExchange exNegativeId = new MockHttpExchange("GET", "/api/users/-3/data");
            exNegativeId.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            f.handler.handle(exNegativeId);
            assertTrue("Negative user ID path returns 400 Bad Request", exNegativeId.getResponseCode() == 400, "Expected 400, got " + exNegativeId.getResponseCode());

            // F. Empty personal data result is handled cleanly ([])
            MockHttpExchange exEmpty = new MockHttpExchange("GET", "/api/users/99/data");
            exEmpty.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin); // Admin requests user with no data
            f.handler.handle(exEmpty);
            assertTrue("User with no data returns 200 OK", exEmpty.getResponseCode() == 200, "Expected 200, got " + exEmpty.getResponseCode());
            List<Object> emptyList = SimpleJsonParser.parseArray(exEmpty.getResponseBodyAsString());
            assertTrue("User with no data returns empty array []", emptyList.isEmpty(), "Expected empty list");

        } catch (Exception e) {
            assertTrue("Exception in testPersonalDataRetrieval: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // -------------------------------------------------------------------------
    // 2. Tests: POST /api/requests
    // -------------------------------------------------------------------------
    private static void testDeletionRequestSubmission() {
        System.out.println("\n--- 2. Testing POST /api/requests ---");
        TestFixture f = setupFixture();

        try {
            // A. Valid deletion request is submitted (201)
            MockHttpExchange exValid = new MockHttpExchange("POST", "/api/requests");
            exValid.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            exValid.setRequestBody("{\"reason\": \"I exercise my Right to Be Forgotten under GDPR Article 17.\"}");
            f.handler.handle(exValid);

            assertTrue("POST /api/requests valid returns 201 Created", exValid.getResponseCode() == 201, "Expected 201, got " + exValid.getResponseCode());
            Map<String, Object> resMap = SimpleJsonParser.parseObject(exValid.getResponseBodyAsString());
            assertTrue("Response contains positive requestId", resMap.containsKey("requestId") && (Long) resMap.get("requestId") > 0, "Missing requestId");
            assertTrue("Response contains id matching requestId", resMap.containsKey("id") && resMap.get("id").equals(resMap.get("requestId")), "id mismatch");
            assertTrue("Response reflects caller userId (1)", Long.valueOf(1).equals(resMap.get("userId")), "userId mismatch");
            assertTrue("Response status is PENDING", "PENDING".equals(resMap.get("status")), "status mismatch");

            // B. Unauthenticated submission is rejected (401)
            MockHttpExchange exNoAuth = new MockHttpExchange("POST", "/api/requests");
            exNoAuth.setRequestBody("{\"reason\": \"No token supplied.\"}");
            f.handler.handle(exNoAuth);
            assertTrue("Unauthenticated POST /api/requests returns 401", exNoAuth.getResponseCode() == 401, "Expected 401, got " + exNoAuth.getResponseCode());

            // C. Missing reason is rejected (400)
            MockHttpExchange exNoReason = new MockHttpExchange("POST", "/api/requests");
            exNoReason.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            exNoReason.setRequestBody("{}");
            f.handler.handle(exNoReason);
            assertTrue("POST /api/requests missing reason returns 400", exNoReason.getResponseCode() == 400, "Expected 400, got " + exNoReason.getResponseCode());

            // D. Blank reason is rejected (400)
            MockHttpExchange exBlankReason = new MockHttpExchange("POST", "/api/requests");
            exBlankReason.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            exBlankReason.setRequestBody("{\"reason\": \"   \"}");
            f.handler.handle(exBlankReason);
            assertTrue("POST /api/requests blank reason returns 400", exBlankReason.getResponseCode() == 400, "Expected 400, got " + exBlankReason.getResponseCode());

            // E. Conflicting client-supplied userId is rejected (403)
            MockHttpExchange exConflictUser = new MockHttpExchange("POST", "/api/requests");
            exConflictUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1); // Authenticated as User 1
            exConflictUser.setRequestBody("{\"userId\": 2, \"reason\": \"Attempting to spoof User 2 request.\"}");
            f.handler.handle(exConflictUser);
            assertTrue("Conflicting userId in request body returns 403 Forbidden", exConflictUser.getResponseCode() == 403, "Expected 403, got " + exConflictUser.getResponseCode());
            assertTrue("Forbidden message details", exConflictUser.getResponseBodyAsString().contains("Conflicting user ID"), "Missing conflict msg");

            // E2. Administrator inspection sessions are strictly READ-ONLY (403 Forbidden)
            MockHttpExchange exAdminSubmit = new MockHttpExchange("POST", "/api/requests");
            exAdminSubmit.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exAdminSubmit.setRequestBody("{\"reason\": \"Admin attempting to submit user erasure request.\"}");
            f.handler.handle(exAdminSubmit);
            assertTrue("Admin submitting request on /api/requests returns 403 Forbidden", exAdminSubmit.getResponseCode() == 403, "Expected 403, got " + exAdminSubmit.getResponseCode());
            assertTrue("Forbidden message specifies read-only inspection", exAdminSubmit.getResponseBodyAsString().contains("strictly READ-ONLY"), "Missing read-only explanation");

            // F. Client-supplied matching userId is accepted (201)
            MockHttpExchange exMatchingUser = new MockHttpExchange("POST", "/api/requests");
            exMatchingUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            exMatchingUser.setRequestBody("{\"userId\": 1, \"reason\": \"Explicit matching user ID.\"}");
            f.handler.handle(exMatchingUser);
            assertTrue("Matching userId in request body returns 201 Created", exMatchingUser.getResponseCode() == 201, "Expected 201, got " + exMatchingUser.getResponseCode());

        } catch (Exception e) {
            assertTrue("Exception in testDeletionRequestSubmission: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // -------------------------------------------------------------------------
    // 3. Tests: GET /api/users/{userId}/requests
    // -------------------------------------------------------------------------
    private static void testDeletionRequestHistory() {
        System.out.println("\n--- 3. Testing GET /api/users/{userId}/requests ---");
        TestFixture f = setupFixture();

        try {
            // A. Owner retrieves request history with item breakdown (200)
            MockHttpExchange exHistory = new MockHttpExchange("GET", "/api/users/1/requests");
            exHistory.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            f.handler.handle(exHistory);

            assertTrue("GET /api/users/1/requests by owner returns 200", exHistory.getResponseCode() == 200, "Expected 200, got " + exHistory.getResponseCode());
            List<Object> requests = SimpleJsonParser.parseArray(exHistory.getResponseBodyAsString());
            assertTrue("Owner has 1 request record", requests.size() == 1, "Requests count: " + requests.size());

            @SuppressWarnings("unchecked")
            Map<String, Object> req = (Map<String, Object>) requests.get(0);
            assertTrue("Request contains requestId 101", Long.valueOf(101).equals(req.get("requestId")), "requestId: " + req.get("requestId"));
            assertTrue("Request contains id matching requestId", Long.valueOf(101).equals(req.get("id")), "id: " + req.get("id"));
            assertTrue("Request contains date matching requestDate", req.containsKey("date") && req.get("date").equals(req.get("requestDate")), "date mismatch");
            assertTrue("Request status is PENDING", "PENDING".equals(req.get("status")), "status: " + req.get("status"));
            assertTrue("Total items count is 2", Long.valueOf(2).equals(req.get("totalItems")), "totalItems: " + req.get("totalItems"));
            assertTrue("Approved items count is 1", Long.valueOf(1).equals(req.get("approvedItems")), "approvedItems: " + req.get("approvedItems"));
            assertTrue("Pending items count is 1", Long.valueOf(1).equals(req.get("pendingItems")), "pendingItems: " + req.get("pendingItems"));

            @SuppressWarnings("unchecked")
            List<Object> items = (List<Object>) req.get("items");
            assertTrue("Request contains items array with 2 entries", items != null && items.size() == 2, "Items size mismatch");

            // B. User cannot retrieve another user's request history (403)
            MockHttpExchange exCrossUser = new MockHttpExchange("GET", "/api/users/2/requests");
            exCrossUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1); // User 1 requests User 2 history
            f.handler.handle(exCrossUser);
            assertTrue("User 1 requesting User 2 request history returns 403 Forbidden", exCrossUser.getResponseCode() == 403, "Expected 403, got " + exCrossUser.getResponseCode());

            // C. Admin can retrieve another user's request history (200)
            MockHttpExchange exAdmin = new MockHttpExchange("GET", "/api/users/1/requests");
            exAdmin.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAdmin);
            assertTrue("Admin requesting User 1 requests returns 200 OK", exAdmin.getResponseCode() == 200, "Expected 200, got " + exAdmin.getResponseCode());

            // D. User with no requests receives empty array ([])
            MockHttpExchange exNoRequests = new MockHttpExchange("GET", "/api/users/2/requests");
            exNoRequests.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser2);
            f.handler.handle(exNoRequests);
            assertTrue("User with no requests returns 200 OK", exNoRequests.getResponseCode() == 200, "Expected 200, got " + exNoRequests.getResponseCode());
            List<Object> emptyRequests = SimpleJsonParser.parseArray(exNoRequests.getResponseBodyAsString());
            assertTrue("Empty request history returns empty array []", emptyRequests.isEmpty(), "Expected empty list");

        } catch (Exception e) {
            assertTrue("Exception in testDeletionRequestHistory: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // -------------------------------------------------------------------------
    // 4. Tests: PL/SQL Exception Mapping and Error Boundaries
    // -------------------------------------------------------------------------
    private static void testErrorAndExceptionHandling() {
        System.out.println("\n--- 4. Testing PL/SQL Exception Mapping & Error Boundaries ---");
        TestFixture f = setupFixture();

        try {
            // A. Simulate ORA-20014: Active deletion request already exists -> 409 Conflict
            f.stubDao.setSubmissionException(new SQLException("ORA-20014: An active deletion request already exists for this user.", "72000", 20014));

            MockHttpExchange exConflict = new MockHttpExchange("POST", "/api/requests");
            exConflict.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            exConflict.setRequestBody("{\"reason\": \"Duplicate active request.\"}");
            f.handler.handle(exConflict);

            assertTrue("ORA-20014 maps to 409 Conflict", exConflict.getResponseCode() == 409, "Expected 409, got " + exConflict.getResponseCode() + ", body: " + exConflict.getResponseBodyAsString());
            assertTrue("Conflict response contains friendly message", exConflict.getResponseBodyAsString().contains("active deletion request already exists"), "Msg mismatch: " + exConflict.getResponseBodyAsString());

            // B. Simulate ORA-20015: No active personal data records -> 422 Unprocessable Entity
            f.stubDao.setSubmissionException(new SQLException("ORA-20015: Cannot submit deletion request: user has no active personal data records subject to erasure.", "72000", 20015));

            MockHttpExchange exUnprocessable = new MockHttpExchange("POST", "/api/requests");
            exUnprocessable.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            exUnprocessable.setRequestBody("{\"reason\": \"No data exists.\"}");
            f.handler.handle(exUnprocessable);

            assertTrue("ORA-20015 maps to 422 Unprocessable Entity", exUnprocessable.getResponseCode() == 422, "Expected 422, got " + exUnprocessable.getResponseCode() + ", body: " + exUnprocessable.getResponseBodyAsString());
            assertTrue("422 response contains friendly message", exUnprocessable.getResponseBodyAsString().contains("no active personal data records"), "Msg mismatch: " + exUnprocessable.getResponseBodyAsString());

            // C. Simulate ORA-20013: Account not active -> 400 Bad Request
            f.stubDao.setSubmissionException(new SQLException("ORA-20013: Cannot submit deletion request: user account is SUSPENDED.", "72000", 20013));

            MockHttpExchange exSuspended = new MockHttpExchange("POST", "/api/requests");
            exSuspended.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            exSuspended.setRequestBody("{\"reason\": \"Suspended user submission.\"}");
            f.handler.handle(exSuspended);

            assertTrue("ORA-20013 maps to 400 Bad Request", exSuspended.getResponseCode() == 400, "Expected 400, got " + exSuspended.getResponseCode() + ", body: " + exSuspended.getResponseBodyAsString());
            assertTrue("400 response mentions inactive/suspended account", exSuspended.getResponseBodyAsString().contains("inactive or suspended"), "Msg mismatch: " + exSuspended.getResponseBodyAsString());

            // D. Simulate unexpected generic database failure -> 500 Internal Server Error (Zero Stack Trace Leakage)
            f.stubDao.setSubmissionException(new SQLException("ORA-00942: table or view does not exist (sensitive schema metadata)", "42000", 942));

            MockHttpExchange exInternal = new MockHttpExchange("POST", "/api/requests");
            exInternal.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            exInternal.setRequestBody("{\"reason\": \"Trigger unexpected internal error.\"}");
            f.handler.handle(exInternal);

            assertTrue("Unexpected SQLException maps to 500 Internal Server Error", exInternal.getResponseCode() == 500, "Expected 500, got " + exInternal.getResponseCode());
            assertTrue("500 response does NOT leak raw ORA error code or message", !exInternal.getResponseBodyAsString().contains("ORA-00942") && !exInternal.getResponseBodyAsString().contains("table or view does not exist"), "Information leakage detected!");

            // E. Method Not Allowed (405) handling on endpoints
            f.stubDao.clearSubmissionException();

            MockHttpExchange exMethod = new MockHttpExchange("DELETE", "/api/requests");
            exMethod.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            f.handler.handle(exMethod);
            assertTrue("DELETE /api/requests returns 405 Method Not Allowed", exMethod.getResponseCode() == 405, "Expected 405, got " + exMethod.getResponseCode() + ", body: " + exMethod.getResponseBodyAsString());

            MockHttpExchange exDataMethod = new MockHttpExchange("POST", "/api/users/1/data");
            exDataMethod.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser1);
            f.handler.handle(exDataMethod);
            assertTrue("POST /api/users/1/data returns 405 Method Not Allowed", exDataMethod.getResponseCode() == 405, "Expected 405, got " + exDataMethod.getResponseCode());

        } catch (Exception e) {
            assertTrue("Exception in testErrorAndExceptionHandling: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // -------------------------------------------------------------------------
    // Test Fixtures & Mock DAO Implementation
    // -------------------------------------------------------------------------
    private static final class TestFixture {
        final UserPortalHandler handler;
        final MockUserPortalDao stubDao;
        final String tokenUser1;
        final String tokenUser2;
        final String tokenAdmin;

        TestFixture(UserPortalHandler handler, MockUserPortalDao stubDao,
                    String tokenUser1, String tokenUser2, String tokenAdmin) {
            this.handler = handler;
            this.stubDao = stubDao;
            this.tokenUser1 = tokenUser1;
            this.tokenUser2 = tokenUser2;
            this.tokenAdmin = tokenAdmin;
        }
    }

    /**
     * In-memory test stub extending UserPortalDao to allow isolated HTTP pipeline testing.
     */
    private static final class MockUserPortalDao extends UserPortalDao {
        private final Map<Long, List<UserDataRecord>> userDataMap = new HashMap<>();
        private final Map<Long, List<DeletionRequestRecord>> requestsMap = new HashMap<>();
        private SQLException submissionException = null;
        private long idSequence = 1000;

        public MockUserPortalDao() {
            super(ConnectionFactory.getInstance());
        }

        public void addUserData(long userId, UserDataRecord record) {
            userDataMap.computeIfAbsent(userId, k -> new ArrayList<>()).add(record);
        }

        public void addRequest(long userId, DeletionRequestRecord record) {
            requestsMap.computeIfAbsent(userId, k -> new ArrayList<>()).add(record);
        }

        public void setSubmissionException(SQLException ex) {
            this.submissionException = ex;
        }

        public void clearSubmissionException() {
            this.submissionException = null;
        }

        @Override
        public List<UserDataRecord> getUserData(long userId) throws SQLException {
            return userDataMap.getOrDefault(userId, Collections.emptyList());
        }

        @Override
        public long submitDeletionRequest(long userId, String reason) throws SQLException {
            if (submissionException != null) {
                throw submissionException;
            }
            long newReqId = ++idSequence;
            DeletionRequestRecord req = new DeletionRequestRecord(
                newReqId, userId, Instant.now(), reason, "PENDING", null, null, null
            );
            requestsMap.computeIfAbsent(userId, k -> new ArrayList<>()).add(req);
            return newReqId;
        }

        @Override
        public List<DeletionRequestRecord> getUserRequests(long userId) throws SQLException {
            return requestsMap.getOrDefault(userId, Collections.emptyList());
        }
    }

    // -------------------------------------------------------------------------
    // MockHttpExchange: In-memory HttpExchange implementation for tests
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
        public Headers getRequestHeaders() { return requestHeaders; }

        @Override
        public Headers getResponseHeaders() { return responseHeaders; }

        @Override
        public URI getRequestURI() { return uri; }

        @Override
        public String getRequestMethod() { return method; }

        @Override
        public HttpContext getHttpContext() { return null; }

        @Override
        public void close() {}

        @Override
        public InputStream getRequestBody() { return requestBody; }

        @Override
        public OutputStream getResponseBody() { return responseBody; }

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
        public int getResponseCode() { return responseCode; }

        @Override
        public InetSocketAddress getLocalAddress() {
            return new InetSocketAddress("127.0.0.1", 8080);
        }

        @Override
        public String getProtocol() { return "HTTP/1.1"; }

        @Override
        public Object getAttribute(String name) { return null; }

        @Override
        public void setAttribute(String name, Object value) {}

        @Override
        public void setStreams(InputStream i, OutputStream o) {}

        @Override
        public HttpPrincipal getPrincipal() { return null; }
    }
}
