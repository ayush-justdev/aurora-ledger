package com.aurora.ledger;

import com.aurora.ledger.auth.AuthMiddleware;
import com.aurora.ledger.auth.AuthPrincipal;
import com.aurora.ledger.auth.SessionManager;
import com.aurora.ledger.dao.AdminPortalDao;
import com.aurora.ledger.dao.AdminPortalDao.AdminRequestDetail;
import com.aurora.ledger.dao.AdminPortalDao.AdminRequestItem;
import com.aurora.ledger.dao.AdminPortalDao.AdminRequestSummary;
import com.aurora.ledger.dao.AdminPortalDao.AuditLogEntry;
import com.aurora.ledger.dao.AdminPortalDao.DashboardKpis;
import com.aurora.ledger.dao.AdminPortalDao.EvaluationResult;
import com.aurora.ledger.dao.AdminPortalDao.LegalHold;
import com.aurora.ledger.dao.AdminPortalDao.ProcessingResult;
import com.aurora.ledger.dao.AdminPortalDao.RetentionRule;
import com.aurora.ledger.dao.AdminPortalDao.UserDirectoryEntry;
import com.aurora.ledger.dao.UserPortalDao;
import com.aurora.ledger.dao.UserPortalDao.UserDataRecord;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.http.SimpleJsonParser;
import com.aurora.ledger.http.handler.AdminPortalHandler;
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
import java.util.Optional;

/**
 * Automated Unit & Mock Integration Test Suite for Milestone B4: Admin Panel Operations.
 *
 * <p>Validates:
 * <ol>
 *   <li>Authentication and strict ADMIN RBAC (401 for anonymous, 403 for standard USER, 200 for ADMIN).</li>
 *   <li>Server-side caller identity derivation (actor attribution immunity against spoofing).</li>
 *   <li>Executive Governance KPIs aggregation (/api/admin/kpis &amp; /api/dashboard/kpis).</li>
 *   <li>Deletion requests directory inspection (/api/admin/requests &amp; /api/requests).</li>
 *   <li>Detailed request snapshot item inspection (/api/admin/requests/{id} &amp; /api/requests/{id}).</li>
 *   <li>Multi-gate evaluation invoking PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS.</li>
 *   <li>Dry-run vs. live processing controls with strict default-safe simulation (dryRun: true).</li>
 *   <li>Statutory retention rules governance (/api/admin/retention-rules &amp; /api/rules).</li>
 *   <li>Legal holds lifecycle (/api/admin/legal-holds, creation validation, release, aliases /api/holds).</li>
 *   <li>Immutable audit trail querying (/api/admin/audit-logs &amp; /api/audit).</li>
 *   <li>User accounts directory lookup with absolute credential non-leakage guarantee (/api/admin/users &amp; /api/users).</li>
 *   <li>Oracle error code mappings (ORA-20019, 20020, 20030, 20041, 20042, 20058, 20059).</li>
 *   <li>HTTP Method Not Allowed (405) checks across all admin endpoints.</li>
 * </ol>
 */
public final class AdminPanelIntegrationTest {

    private static int totalTests = 0;
    private static int passedTests = 0;
    private static int failedTests = 0;

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("  AURORA LEDGER - Milestone B4 Admin Panel Integration Test Suite");
        System.out.println("====================================================================");

        testAuthenticationAndRbac();
        testActorAttributionAndSpoofingProtection();
        testExecutiveGovernanceKpis();
        testDeletionRequestsDirectoryAndDetails();
        testMultiGateItemEvaluation();
        testDryRunAndLiveProcessingControls();
        testStatutoryRetentionRulesManagement();
        testLegalHoldsGovernanceLifecycle();
        testImmutableAuditTrailQuerying();
        testUsersDirectoryAndCredentialProtection();
        testOracleExceptionMappingsAndBoundaries();
        testMethodNotAllowedProtections();
        testBackendIntegrationAlignmentB5();

        System.out.println("====================================================================");
        System.out.println("B4 & B5.1 TEST RESULTS: " + passedTests + "/" + totalTests + " PASSED, " + failedTests + " FAILED");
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

    // =========================================================================
    // 1. Authentication and Strict ADMIN RBAC
    // =========================================================================

    private static void testAuthenticationAndRbac() {
        System.out.println("\n--- 1. Testing Authentication & RBAC Boundaries ---");
        TestFixture f = setupFixture();

        try {
            String[] adminEndpoints = {
                "/api/admin/kpis",
                "/api/dashboard/kpis",
                "/api/admin/requests",
                "/api/requests",
                "/api/admin/requests/101",
                "/api/requests/101",
                "/api/admin/retention-rules",
                "/api/rules",
                "/api/admin/legal-holds",
                "/api/holds",
                "/api/admin/audit-logs",
                "/api/audit",
                "/api/admin/users",
                "/api/users"
            };

            // A. Anonymous unauthenticated caller receives 401 across all endpoints
            for (String endpoint : adminEndpoints) {
                MockHttpExchange ex = new MockHttpExchange("GET", endpoint);
                f.handler.handle(ex);
                assertTrue("Unauthenticated GET " + endpoint + " returns 401", ex.getResponseCode() == 401, "Expected 401, got " + ex.getResponseCode());
            }

            // B. Standard USER (Alice, role=USER) caller receives 403 Forbidden across all endpoints
            for (String endpoint : adminEndpoints) {
                MockHttpExchange ex = new MockHttpExchange("GET", endpoint);
                ex.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser);
                f.handler.handle(ex);
                assertTrue("USER role GET " + endpoint + " returns 403 Forbidden", ex.getResponseCode() == 403, "Expected 403, got " + ex.getResponseCode());
                assertTrue("403 response contains Forbidden message", ex.getResponseBodyAsString().contains("Access denied") || ex.getResponseBodyAsString().contains("Forbidden"), "Msg mismatch");
            }

            // C. Compliance Administrator (Marcus, role=ADMIN) caller receives 200 OK
            MockHttpExchange exAdmin = new MockHttpExchange("GET", "/api/admin/kpis");
            exAdmin.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAdmin);
            assertTrue("ADMIN role GET /api/admin/kpis returns 200 OK", exAdmin.getResponseCode() == 200, "Expected 200, got " + exAdmin.getResponseCode());

        } catch (Exception e) {
            assertTrue("Exception in testAuthenticationAndRbac: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 2. Actor Attribution and Client Spoofing Immunity
    // =========================================================================

    private static void testActorAttributionAndSpoofingProtection() {
        System.out.println("\n--- 2. Testing Authoritative Actor Attribution ---");
        TestFixture f = setupFixture();

        try {
            // A. Evaluation operation: client cannot spoof reviewerId
            MockHttpExchange exEval = new MockHttpExchange("POST", "/api/admin/requests/101/evaluate");
            exEval.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin); // Admin id: 9
            exEval.setRequestBody("{\"reviewerId\": 9999, \"adminId\": 8888}");
            f.handler.handle(exEval);

            assertTrue("Evaluate request returns 200 OK", exEval.getResponseCode() == 200, "Expected 200, got " + exEval.getResponseCode());
            assertTrue("Reviewer ID recorded in DAO is authoritative admin ID (9)", Long.valueOf(9).equals(f.stubDao.lastRecordedAdminId), "Spoofed ID was used: " + f.stubDao.lastRecordedAdminId);

            // B. Processing operation: client cannot spoof operatorId
            MockHttpExchange exProc = new MockHttpExchange("POST", "/api/admin/requests/101/process");
            exProc.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exProc.setRequestBody("{\"operatorId\": 7777, \"dryRun\": true}");
            f.handler.handle(exProc);

            assertTrue("Process request returns 200 OK", exProc.getResponseCode() == 200, "Expected 200, got " + exProc.getResponseCode());
            assertTrue("Operator ID recorded in DAO is authoritative admin ID (9)", Long.valueOf(9).equals(f.stubDao.lastRecordedAdminId), "Spoofed ID was used: " + f.stubDao.lastRecordedAdminId);

            // C. Rule update: client cannot spoof adminId
            MockHttpExchange exRule = new MockHttpExchange("PUT", "/api/admin/retention-rules/SEARCH_HISTORY");
            exRule.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exRule.setRequestBody("{\"retentionDays\": 60, \"adminId\": 6666, \"reason\": \"Legal update\"}");
            f.handler.handle(exRule);

            assertTrue("Update rule returns 200 OK", exRule.getResponseCode() == 200, "Expected 200, got " + exRule.getResponseCode());
            assertTrue("Admin ID recorded for rule update is authoritative admin ID (9)", Long.valueOf(9).equals(f.stubDao.lastRecordedAdminId), "Spoofed ID was used: " + f.stubDao.lastRecordedAdminId);

            // D. Legal hold creation: client cannot spoof createdBy
            MockHttpExchange exHold = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exHold.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exHold.setRequestBody("{\"userId\": 2, \"scope\": \"USER_LEVEL\", \"reason\": \"Federal Grand Jury Subpoena #2026-90\", \"createdBy\": 5555}");
            f.handler.handle(exHold);

            assertTrue("Create hold returns 201 Created", exHold.getResponseCode() == 201, "Expected 201, got " + exHold.getResponseCode());
            assertTrue("Creator ID recorded for legal hold is authoritative admin ID (9)", Long.valueOf(9).equals(f.stubDao.lastRecordedAdminId), "Spoofed ID was used: " + f.stubDao.lastRecordedAdminId);

            // E. Legal hold release: client cannot spoof releasedBy
            MockHttpExchange exRel = new MockHttpExchange("POST", "/api/admin/legal-holds/501/release");
            exRel.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exRel.setRequestBody("{\"reason\": \"Subpoena satisfied\", \"releasedBy\": 4444}");
            f.handler.handle(exRel);

            assertTrue("Release hold returns 200 OK", exRel.getResponseCode() == 200, "Expected 200, got " + exRel.getResponseCode());
            assertTrue("Releaser ID recorded for legal hold is authoritative admin ID (9)", Long.valueOf(9).equals(f.stubDao.lastRecordedAdminId), "Spoofed ID was used: " + f.stubDao.lastRecordedAdminId);

        } catch (Exception e) {
            assertTrue("Exception in testActorAttributionAndSpoofingProtection: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 3. Executive Governance KPIs
    // =========================================================================

    private static void testExecutiveGovernanceKpis() {
        System.out.println("\n--- 3. Testing Executive Governance KPIs ---");
        TestFixture f = setupFixture();

        try {
            // A. Canonical /api/admin/kpis
            MockHttpExchange ex1 = new MockHttpExchange("GET", "/api/admin/kpis");
            ex1.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(ex1);

            assertTrue("GET /api/admin/kpis returns 200 OK", ex1.getResponseCode() == 200, "Status: " + ex1.getResponseCode());
            Map<String, Object> kpiMap = SimpleJsonParser.parseObject(ex1.getResponseBodyAsString());
            assertTrue("totalRequests matches expected (12)", Long.valueOf(12).equals(kpiMap.get("totalRequests")), "val: " + kpiMap.get("totalRequests"));
            assertTrue("totalItems matches expected (45)", Long.valueOf(45).equals(kpiMap.get("totalItems")), "val: " + kpiMap.get("totalItems"));
            assertTrue("approvedItems matches expected (30)", Long.valueOf(30).equals(kpiMap.get("approvedItems")), "val: " + kpiMap.get("approvedItems"));
            assertTrue("retainedItems matches expected (10)", Long.valueOf(10).equals(kpiMap.get("retainedItems")), "val: " + kpiMap.get("retainedItems"));
            assertTrue("purgedItems matches expected (5)", Long.valueOf(5).equals(kpiMap.get("purgedItems")), "val: " + kpiMap.get("purgedItems"));
            assertTrue("activeHolds matches expected (2)", Long.valueOf(2).equals(kpiMap.get("activeHolds")), "val: " + kpiMap.get("activeHolds"));

            // B. Direct alias /api/dashboard/kpis
            MockHttpExchange exAlias = new MockHttpExchange("GET", "/api/dashboard/kpis");
            exAlias.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAlias);

            assertTrue("GET /api/dashboard/kpis returns 200 OK", exAlias.getResponseCode() == 200, "Status: " + exAlias.getResponseCode());
            Map<String, Object> aliasMap = SimpleJsonParser.parseObject(exAlias.getResponseBodyAsString());
            assertTrue("Alias totalRequests matches canonical", kpiMap.get("totalRequests").equals(aliasMap.get("totalRequests")), "Mismatch");

        } catch (Exception e) {
            assertTrue("Exception in testExecutiveGovernanceKpis: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 4. Deletion Requests Directory and Details
    // =========================================================================

    private static void testDeletionRequestsDirectoryAndDetails() {
        System.out.println("\n--- 4. Testing Request Directory & Request Details ---");
        TestFixture f = setupFixture();

        try {
            // A. GET /api/admin/requests summary list
            MockHttpExchange exList = new MockHttpExchange("GET", "/api/admin/requests");
            exList.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exList);

            assertTrue("GET /api/admin/requests returns 200 OK", exList.getResponseCode() == 200, "Status: " + exList.getResponseCode());
            List<Object> list = SimpleJsonParser.parseArray(exList.getResponseBodyAsString());
            assertTrue("List contains 2 summary records", list.size() == 2, "Size: " + list.size());

            @SuppressWarnings("unchecked")
            Map<String, Object> req1 = (Map<String, Object>) list.get(0);
            assertTrue("Request 1 has id 101", Long.valueOf(101).equals(req1.get("id")), "id: " + req1.get("id"));
            assertTrue("Request 1 has requestId 101", Long.valueOf(101).equals(req1.get("requestId")), "requestId: " + req1.get("requestId"));
            assertTrue("Request 1 has userEmail abhishek.jadhav@test.local", "abhishek.jadhav@test.local".equals(req1.get("userEmail")), "email: " + req1.get("userEmail"));
            assertTrue("Request 1 has totalItemsCount 2", Long.valueOf(2).equals(req1.get("totalItemsCount")), "total: " + req1.get("totalItemsCount"));

            // B. Alias GET /api/requests
            MockHttpExchange exAliasList = new MockHttpExchange("GET", "/api/requests");
            exAliasList.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAliasList);
            assertTrue("GET /api/requests (alias) returns 200 OK", exAliasList.getResponseCode() == 200, "Status: " + exAliasList.getResponseCode());

            // C. GET /api/admin/requests/101 details with snapshotted items
            MockHttpExchange exDetail = new MockHttpExchange("GET", "/api/admin/requests/101");
            exDetail.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exDetail);

            assertTrue("GET /api/admin/requests/101 returns 200 OK", exDetail.getResponseCode() == 200, "Status: " + exDetail.getResponseCode());
            Map<String, Object> detailMap = SimpleJsonParser.parseObject(exDetail.getResponseBodyAsString());
            assertTrue("Detail has requestId 101", Long.valueOf(101).equals(detailMap.get("requestId")), "requestId: " + detailMap.get("requestId"));
            assertTrue("Detail has userName Abhishek Jadhav", "Abhishek Jadhav".equals(detailMap.get("userName")), "userName: " + detailMap.get("userName"));

            @SuppressWarnings("unchecked")
            List<Object> items = (List<Object>) detailMap.get("items");
            assertTrue("Detail contains 2 snapshotted items", items != null && items.size() == 2, "items size: " + (items != null ? items.size() : "null"));

            @SuppressWarnings("unchecked")
            Map<String, Object> item1 = (Map<String, Object>) items.get(0);
            assertTrue("Item 1 category is SEARCH_HISTORY", "SEARCH_HISTORY".equals(item1.get("categoryCode")), "category: " + item1.get("categoryCode"));
            assertTrue("Item 1 status is PENDING", "PENDING".equals(item1.get("itemStatus")), "itemStatus: " + item1.get("itemStatus"));

            // D. Alias GET /api/requests/101
            MockHttpExchange exAliasDetail = new MockHttpExchange("GET", "/api/requests/101");
            exAliasDetail.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAliasDetail);
            assertTrue("GET /api/requests/101 (alias) returns 200 OK", exAliasDetail.getResponseCode() == 200, "Status: " + exAliasDetail.getResponseCode());

            // E. Request ID not found returns 404
            MockHttpExchange exNotFound = new MockHttpExchange("GET", "/api/admin/requests/9999");
            exNotFound.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exNotFound);
            assertTrue("Non-existent requestId returns 404 Not Found", exNotFound.getResponseCode() == 404, "Status: " + exNotFound.getResponseCode());

            // F. Invalid request ID format returns 400
            MockHttpExchange exInvalid = new MockHttpExchange("GET", "/api/admin/requests/abc");
            exInvalid.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exInvalid);
            assertTrue("Invalid non-numeric requestId returns 400 Bad Request", exInvalid.getResponseCode() == 400, "Status: " + exInvalid.getResponseCode());

        } catch (Exception e) {
            assertTrue("Exception in testDeletionRequestsDirectoryAndDetails: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 5. Multi-Gate Item Evaluation
    // =========================================================================

    private static void testMultiGateItemEvaluation() {
        System.out.println("\n--- 5. Testing Multi-Gate Item Evaluation ---");
        TestFixture f = setupFixture();

        try {
            // A. Canonical POST /api/admin/requests/101/evaluate
            MockHttpExchange exEval = new MockHttpExchange("POST", "/api/admin/requests/101/evaluate");
            exEval.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exEval);

            assertTrue("POST /api/admin/requests/101/evaluate returns 200 OK", exEval.getResponseCode() == 200, "Status: " + exEval.getResponseCode());
            Map<String, Object> resMap = SimpleJsonParser.parseObject(exEval.getResponseBodyAsString());
            assertTrue("Evaluation returns requestId 101", Long.valueOf(101).equals(resMap.get("requestId")), "requestId: " + resMap.get("requestId"));
            assertTrue("Evaluation returns status PROCESSING", "PROCESSING".equals(resMap.get("status")), "status: " + resMap.get("status"));
            assertTrue("Evaluation returns totalItems 2", Long.valueOf(2).equals(resMap.get("totalItems")), "totalItems: " + resMap.get("totalItems"));
            assertTrue("Evaluation returns approvedItems 1", Long.valueOf(1).equals(resMap.get("approvedItems")), "approvedItems: " + resMap.get("approvedItems"));
            assertTrue("Evaluation returns retainedItems 1", Long.valueOf(1).equals(resMap.get("retainedItems")), "retainedItems: " + resMap.get("retainedItems"));

            // B. Direct alias POST /api/requests/101/evaluate
            MockHttpExchange exAlias = new MockHttpExchange("POST", "/api/requests/101/evaluate");
            exAlias.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAlias);
            assertTrue("POST /api/requests/101/evaluate (alias) returns 200 OK", exAlias.getResponseCode() == 200, "Status: " + exAlias.getResponseCode());

        } catch (Exception e) {
            assertTrue("Exception in testMultiGateItemEvaluation: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 6. Dry-Run & Live Processing Controls (Default-Safe Simulation)
    // =========================================================================

    private static void testDryRunAndLiveProcessingControls() {
        System.out.println("\n--- 6. Testing Dry-Run Simulation vs. Live Processing Controls ---");
        TestFixture f = setupFixture();

        try {
            // A. Default-safe verification: empty body defaults to dryRun: true
            MockHttpExchange exEmpty = new MockHttpExchange("POST", "/api/admin/requests/101/process");
            exEmpty.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exEmpty.setRequestBody("");
            f.handler.handle(exEmpty);

            assertTrue("Empty body returns 200 OK", exEmpty.getResponseCode() == 200, "Status: " + exEmpty.getResponseCode());
            assertTrue("Empty body defaults to dryRun: true in DAO", Boolean.TRUE.equals(f.stubDao.lastRecordedDryRun), "DryRun was not true: " + f.stubDao.lastRecordedDryRun);
            Map<String, Object> mapEmpty = SimpleJsonParser.parseObject(exEmpty.getResponseBodyAsString());
            assertTrue("Response reflects dryRun: true", Boolean.TRUE.equals(mapEmpty.get("dryRun")), "dryRun field mismatch");
            assertTrue("Response message reflects DRY-RUN SIMULATION", mapEmpty.get("message").toString().contains("DRY-RUN SIMULATION"), "Msg mismatch");

            // B. Default-safe verification: omitted dryRun property in JSON defaults to dryRun: true
            MockHttpExchange exOmitted = new MockHttpExchange("POST", "/api/admin/requests/101/process");
            exOmitted.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exOmitted.setRequestBody("{}");
            f.handler.handle(exOmitted);

            assertTrue("Omitted dryRun returns 200 OK", exOmitted.getResponseCode() == 200, "Status: " + exOmitted.getResponseCode());
            assertTrue("Omitted dryRun defaults to dryRun: true in DAO", Boolean.TRUE.equals(f.stubDao.lastRecordedDryRun), "DryRun was not true: " + f.stubDao.lastRecordedDryRun);

            // C. Explicit dryRun: true executes simulation
            MockHttpExchange exTrue = new MockHttpExchange("POST", "/api/admin/requests/101/process");
            exTrue.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exTrue.setRequestBody("{\"dryRun\": true}");
            f.handler.handle(exTrue);

            assertTrue("Explicit dryRun: true returns 200 OK", exTrue.getResponseCode() == 200, "Status: " + exTrue.getResponseCode());
            assertTrue("DAO executed with dryRun: true", Boolean.TRUE.equals(f.stubDao.lastRecordedDryRun), "DryRun mismatch");

            // D. Explicit dryRun: false requests live purge execution
            MockHttpExchange exFalse = new MockHttpExchange("POST", "/api/admin/requests/101/process");
            exFalse.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exFalse.setRequestBody("{\"dryRun\": false}");
            f.handler.handle(exFalse);

            assertTrue("Explicit dryRun: false returns 200 OK", exFalse.getResponseCode() == 200, "Status: " + exFalse.getResponseCode());
            assertTrue("DAO executed with dryRun: false", Boolean.FALSE.equals(f.stubDao.lastRecordedDryRun), "DryRun mismatch");
            Map<String, Object> mapFalse = SimpleJsonParser.parseObject(exFalse.getResponseBodyAsString());
            assertTrue("Response reflects dryRun: false", Boolean.FALSE.equals(mapFalse.get("dryRun")), "dryRun field mismatch");
            assertTrue("Response status is COMPLETED", "COMPLETED".equals(mapFalse.get("status")), "status mismatch");
            assertTrue("Response message reflects LIVE SOFT-PURGE COMPLETE", mapFalse.get("message").toString().contains("LIVE SOFT-PURGE COMPLETE"), "Msg mismatch");

            // E. Non-boolean dryRun value is strictly rejected (400 Bad Request)
            MockHttpExchange exInvalidType = new MockHttpExchange("POST", "/api/admin/requests/101/process");
            exInvalidType.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exInvalidType.setRequestBody("{\"dryRun\": \"false\"}"); // String instead of JSON boolean
            f.handler.handle(exInvalidType);

            assertTrue("String dryRun 'false' returns 400 Bad Request", exInvalidType.getResponseCode() == 400, "Status: " + exInvalidType.getResponseCode());
            assertTrue("Error message explains boolean requirement", exInvalidType.getResponseBodyAsString().contains("boolean"), "Msg mismatch");

            // F. Safety Verification: No actual live database calls were executed against host Oracle
            assertTrue("Automated test executed exclusively against mock DAO fixture", f.stubDao.totalDbCalls > 0, "No calls recorded");

        } catch (Exception e) {
            assertTrue("Exception in testDryRunAndLiveProcessingControls: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 7. Statutory Retention Rules Management
    // =========================================================================

    private static void testStatutoryRetentionRulesManagement() {
        System.out.println("\n--- 7. Testing Statutory Retention Rules Governance ---");
        TestFixture f = setupFixture();

        try {
            // A. GET /api/admin/retention-rules
            MockHttpExchange exList = new MockHttpExchange("GET", "/api/admin/retention-rules");
            exList.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exList);

            assertTrue("GET /api/admin/retention-rules returns 200 OK", exList.getResponseCode() == 200, "Status: " + exList.getResponseCode());
            List<Object> rules = SimpleJsonParser.parseArray(exList.getResponseBodyAsString());
            assertTrue("Returns 3 active retention rules", rules.size() == 3, "Size: " + rules.size());

            @SuppressWarnings("unchecked")
            Map<String, Object> r1 = (Map<String, Object>) rules.get(0);
            assertTrue("Rule 1 categoryCode is SEARCH_HISTORY", "SEARCH_HISTORY".equals(r1.get("categoryCode")), "code: " + r1.get("categoryCode"));
            assertTrue("Rule 1 currentRetentionDays is 30", Long.valueOf(30).equals(r1.get("currentRetentionDays")), "days: " + r1.get("currentRetentionDays"));
            assertTrue("Rule 1 dual-key retentionDays is 30", Long.valueOf(30).equals(r1.get("retentionDays")), "days: " + r1.get("retentionDays"));

            // B. Alias GET /api/rules
            MockHttpExchange exAliasList = new MockHttpExchange("GET", "/api/rules");
            exAliasList.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAliasList);
            assertTrue("GET /api/rules (alias) returns 200 OK", exAliasList.getResponseCode() == 200, "Status: " + exAliasList.getResponseCode());

            // C. PUT /api/admin/retention-rules/SEARCH_HISTORY valid update
            MockHttpExchange exUpdate = new MockHttpExchange("PUT", "/api/admin/retention-rules/SEARCH_HISTORY");
            exUpdate.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exUpdate.setRequestBody("{\"retentionDays\": 45, \"isActive\": 1, \"reason\": \"Updated telemetries policy\"}");
            f.handler.handle(exUpdate);

            assertTrue("PUT /api/admin/retention-rules/SEARCH_HISTORY returns 200 OK", exUpdate.getResponseCode() == 200, "Status: " + exUpdate.getResponseCode());
            Map<String, Object> resUpdate = SimpleJsonParser.parseObject(exUpdate.getResponseBodyAsString());
            assertTrue("Updated retentionDays is 45", Long.valueOf(45).equals(resUpdate.get("retentionDays")), "days: " + resUpdate.get("retentionDays"));
            assertTrue("Updated status is SUCCESS", "SUCCESS".equals(resUpdate.get("status")), "status: " + resUpdate.get("status"));

            // D. Missing retentionDays returns 400 Bad Request
            MockHttpExchange exNoDays = new MockHttpExchange("PUT", "/api/admin/retention-rules/SEARCH_HISTORY");
            exNoDays.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exNoDays.setRequestBody("{\"reason\": \"Missing days\"}");
            f.handler.handle(exNoDays);
            assertTrue("Missing retentionDays returns 400 Bad Request", exNoDays.getResponseCode() == 400, "Status: " + exNoDays.getResponseCode());

            // E. Non-numeric retentionDays returns 400 Bad Request
            MockHttpExchange exBadDays = new MockHttpExchange("PUT", "/api/admin/retention-rules/SEARCH_HISTORY");
            exBadDays.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exBadDays.setRequestBody("{\"retentionDays\": \"not-a-number\"}");
            f.handler.handle(exBadDays);
            assertTrue("Non-numeric retentionDays returns 400 Bad Request", exBadDays.getResponseCode() == 400, "Status: " + exBadDays.getResponseCode());

            // F. Non-positive retentionDays returns 400 Bad Request
            MockHttpExchange exZeroDays = new MockHttpExchange("PUT", "/api/admin/retention-rules/SEARCH_HISTORY");
            exZeroDays.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exZeroDays.setRequestBody("{\"retentionDays\": 0}");
            f.handler.handle(exZeroDays);
            assertTrue("Zero retentionDays returns 400 Bad Request", exZeroDays.getResponseCode() == 400, "Status: " + exZeroDays.getResponseCode());

        } catch (Exception e) {
            assertTrue("Exception in testStatutoryRetentionRulesManagement: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 8. Legal Holds Governance Lifecycle
    // =========================================================================

    private static void testLegalHoldsGovernanceLifecycle() {
        System.out.println("\n--- 8. Testing Legal Holds Governance Lifecycle ---");
        TestFixture f = setupFixture();

        try {
            // A. GET /api/admin/legal-holds
            MockHttpExchange exList = new MockHttpExchange("GET", "/api/admin/legal-holds");
            exList.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exList);

            assertTrue("GET /api/admin/legal-holds returns 200 OK", exList.getResponseCode() == 200, "Status: " + exList.getResponseCode());
            List<Object> holds = SimpleJsonParser.parseArray(exList.getResponseBodyAsString());
            assertTrue("Returns 2 legal holds", holds.size() == 2, "Size: " + holds.size());

            @SuppressWarnings("unchecked")
            Map<String, Object> h1 = (Map<String, Object>) holds.get(0);
            assertTrue("Hold 1 has id 501", Long.valueOf(501).equals(h1.get("id")), "id: " + h1.get("id"));
            assertTrue("Hold 1 has holdId 501", Long.valueOf(501).equals(h1.get("holdId")), "holdId: " + h1.get("holdId"));
            assertTrue("Hold 1 status is ACTIVE", "ACTIVE".equals(h1.get("holdStatus")), "status: " + h1.get("holdStatus"));

            // B. Alias GET /api/holds
            MockHttpExchange exAliasList = new MockHttpExchange("GET", "/api/holds");
            exAliasList.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAliasList);
            assertTrue("GET /api/holds (alias) returns 200 OK", exAliasList.getResponseCode() == 200, "Status: " + exAliasList.getResponseCode());

            // C. POST /api/admin/legal-holds valid USER_LEVEL creation
            MockHttpExchange exCreate = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exCreate.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exCreate.setRequestBody("{\"userId\": 2, \"scope\": \"USER_LEVEL\", \"reason\": \"SEC Civil Investigation #2026-081\"}");
            f.handler.handle(exCreate);

            assertTrue("POST /api/admin/legal-holds returns 201 Created", exCreate.getResponseCode() == 201, "Status: " + exCreate.getResponseCode());
            Map<String, Object> resCreate = SimpleJsonParser.parseObject(exCreate.getResponseBodyAsString());
            assertTrue("Created hold has positive id", resCreate.containsKey("id") && (Long) resCreate.get("id") > 0, "Missing id");
            assertTrue("Created hold status is ACTIVE", "ACTIVE".equals(resCreate.get("status")), "status: " + resCreate.get("status"));

            // D. Validation: Missing userId returns 400
            MockHttpExchange exNoUser = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exNoUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exNoUser.setRequestBody("{\"scope\": \"USER_LEVEL\", \"reason\": \"Investigation\"}");
            f.handler.handle(exNoUser);
            assertTrue("Missing userId returns 400 Bad Request", exNoUser.getResponseCode() == 400, "Status: " + exNoUser.getResponseCode());

            // E. Validation: Invalid scope returns 400
            MockHttpExchange exBadScope = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exBadScope.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exBadScope.setRequestBody("{\"userId\": 2, \"scope\": \"INVALID_SCOPE\", \"reason\": \"Investigation\"}");
            f.handler.handle(exBadScope);
            assertTrue("Invalid scope returns 400 Bad Request", exBadScope.getResponseCode() == 400, "Status: " + exBadScope.getResponseCode());

            // F. Validation: CATEGORY_LEVEL without categoryCode returns 400
            MockHttpExchange exNoCat = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exNoCat.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exNoCat.setRequestBody("{\"userId\": 2, \"scope\": \"CATEGORY_LEVEL\", \"reason\": \"Investigation\"}");
            f.handler.handle(exNoCat);
            assertTrue("CATEGORY_LEVEL without categoryCode returns 400 Bad Request", exNoCat.getResponseCode() == 400, "Status: " + exNoCat.getResponseCode());

            // G. Validation: ITEM_SPECIFIC without dataId returns 400
            MockHttpExchange exNoDataId = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exNoDataId.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exNoDataId.setRequestBody("{\"userId\": 2, \"scope\": \"ITEM_SPECIFIC\", \"reason\": \"Investigation\"}");
            f.handler.handle(exNoDataId);
            assertTrue("ITEM_SPECIFIC without dataId returns 400 Bad Request", exNoDataId.getResponseCode() == 400, "Status: " + exNoDataId.getResponseCode());

            // H. Validation: Reason too short (< 5 chars) returns 400
            MockHttpExchange exShortReason = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exShortReason.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exShortReason.setRequestBody("{\"userId\": 2, \"scope\": \"USER_LEVEL\", \"reason\": \"abc\"}");
            f.handler.handle(exShortReason);
            assertTrue("Reason under 5 characters returns 400 Bad Request", exShortReason.getResponseCode() == 400, "Status: " + exShortReason.getResponseCode());

            // I. Release hold: POST /api/admin/legal-holds/501/release
            MockHttpExchange exRelease = new MockHttpExchange("POST", "/api/admin/legal-holds/501/release");
            exRelease.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exRelease.setRequestBody("{\"releaseReason\": \"Settlement agreement executed; litigation concluded.\"}");
            f.handler.handle(exRelease);

            assertTrue("Release hold returns 200 OK", exRelease.getResponseCode() == 200, "Status: " + exRelease.getResponseCode());
            Map<String, Object> resRelease = SimpleJsonParser.parseObject(exRelease.getResponseBodyAsString());
            assertTrue("Released hold status is RELEASED", "RELEASED".equals(resRelease.get("status")), "status: " + resRelease.get("status"));
            assertTrue("Released hold id is 501", Long.valueOf(501).equals(resRelease.get("id")), "id: " + resRelease.get("id"));

            // J. Alias release: POST /api/holds/501/release
            MockHttpExchange exAliasRelease = new MockHttpExchange("POST", "/api/holds/501/release");
            exAliasRelease.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exAliasRelease.setRequestBody("{\"releaseReason\": \"Settlement verified via alias endpoint.\"}");
            f.handler.handle(exAliasRelease);
            assertTrue("Release hold (alias) returns 200 OK", exAliasRelease.getResponseCode() == 200, "Status: " + exAliasRelease.getResponseCode());

        } catch (Exception e) {
            assertTrue("Exception in testLegalHoldsGovernanceLifecycle: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 9. Immutable Compliance Audit Trail
    // =========================================================================

    private static void testImmutableAuditTrailQuerying() {
        System.out.println("\n--- 9. Testing Immutable Audit Trail ---");
        TestFixture f = setupFixture();

        try {
            // A. GET /api/admin/audit-logs
            MockHttpExchange ex1 = new MockHttpExchange("GET", "/api/admin/audit-logs");
            ex1.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(ex1);

            assertTrue("GET /api/admin/audit-logs returns 200 OK", ex1.getResponseCode() == 200, "Status: " + ex1.getResponseCode());
            List<Object> logs = SimpleJsonParser.parseArray(ex1.getResponseBodyAsString());
            assertTrue("Returns 2 audit log entries", logs.size() == 2, "Size: " + logs.size());

            @SuppressWarnings("unchecked")
            Map<String, Object> l1 = (Map<String, Object>) logs.get(0);
            assertTrue("Log 1 has actionType RTBF_SUBMITTED", "RTBF_SUBMITTED".equals(l1.get("actionType")), "actionType: " + l1.get("actionType"));
            assertTrue("Log 1 has actorName Abhishek Jadhav", "Abhishek Jadhav".equals(l1.get("actorName")), "actorName: " + l1.get("actorName"));

            // B. Direct alias /api/audit with query filters
            MockHttpExchange exAlias = new MockHttpExchange("GET", "/api/audit?requestId=101&actionType=RTBF_SUBMITTED&limit=50");
            exAlias.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAlias);

            assertTrue("GET /api/audit (alias with filters) returns 200 OK", exAlias.getResponseCode() == 200, "Status: " + exAlias.getResponseCode());
            List<Object> filteredLogs = SimpleJsonParser.parseArray(exAlias.getResponseBodyAsString());
            assertTrue("Filtered logs returns results", !filteredLogs.isEmpty(), "Expected non-empty list");

        } catch (Exception e) {
            assertTrue("Exception in testImmutableAuditTrailQuerying: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 10. Users Directory and Absolute Credential Protection
    // =========================================================================

    private static void testUsersDirectoryAndCredentialProtection() {
        System.out.println("\n--- 10. Testing Users Directory & Credential Protection ---");
        TestFixture f = setupFixture();

        try {
            // A. GET /api/admin/users
            MockHttpExchange ex1 = new MockHttpExchange("GET", "/api/admin/users");
            ex1.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(ex1);

            assertTrue("GET /api/admin/users returns 200 OK", ex1.getResponseCode() == 200, "Status: " + ex1.getResponseCode());
            List<Object> users = SimpleJsonParser.parseArray(ex1.getResponseBodyAsString());
            assertTrue("Directory contains 3 accounts", users.size() == 3, "Size: " + users.size());

            // B. Direct alias /api/users
            MockHttpExchange exAlias = new MockHttpExchange("GET", "/api/users");
            exAlias.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAlias);
            assertTrue("GET /api/users (alias) returns 200 OK", exAlias.getResponseCode() == 200, "Status: " + exAlias.getResponseCode());

            // C. Strict Credential Protection Verification: Never leak hashes, salts, or passwords
            String body = ex1.getResponseBodyAsString();
            assertTrue("Users directory response NEVER contains passwordHash", !body.toLowerCase().contains("passwordhash") && !body.toLowerCase().contains("password_hash"), "Credential leakage!");
            assertTrue("Users directory response NEVER contains passwordSalt", !body.toLowerCase().contains("passwordsalt") && !body.toLowerCase().contains("password_salt"), "Credential leakage!");
            assertTrue("Users directory response NEVER contains raw password field", !body.toLowerCase().contains("\"password\":"), "Credential leakage!");

            // Verify legitimate fields are present
            @SuppressWarnings("unchecked")
            Map<String, Object> adminUser = (Map<String, Object>) users.get(2);
            assertTrue("Account contains userId (9)", Long.valueOf(9).equals(adminUser.get("userId")), "userId: " + adminUser.get("userId"));
            assertTrue("Account contains userRole ADMIN", "ADMIN".equals(adminUser.get("userRole")), "role: " + adminUser.get("userRole"));
            assertTrue("Account contains accountStatus ACTIVE", "ACTIVE".equals(adminUser.get("accountStatus")), "status: " + adminUser.get("accountStatus"));

        } catch (Exception e) {
            assertTrue("Exception in testUsersDirectoryAndCredentialProtection: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 11. PL/SQL Exception Mappings & Error Boundaries
    // =========================================================================

    private static void testOracleExceptionMappingsAndBoundaries() {
        System.out.println("\n--- 11. Testing Oracle Exception Mappings & Error Boundaries ---");
        TestFixture f = setupFixture();

        try {
            // A. ORA-20019 / ORA-20029: Deletion request not found -> 404 Not Found
            f.stubDao.setOperationException(new SQLException("ORA-20019: Deletion request not found.", "72000", 20019));
            MockHttpExchange ex404 = new MockHttpExchange("POST", "/api/admin/requests/999/evaluate");
            ex404.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(ex404);
            assertTrue("ORA-20019 maps to 404 Not Found", ex404.getResponseCode() == 404, "Status: " + ex404.getResponseCode());

            // B. ORA-20020: Cannot evaluate completed request -> 409 Conflict
            f.stubDao.setOperationException(new SQLException("ORA-20020: Cannot evaluate request: status is COMPLETED.", "72000", 20020));
            MockHttpExchange ex409Eval = new MockHttpExchange("POST", "/api/admin/requests/101/evaluate");
            ex409Eval.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(ex409Eval);
            assertTrue("ORA-20020 maps to 409 Conflict", ex409Eval.getResponseCode() == 409, "Status: " + ex409Eval.getResponseCode());

            // C. ORA-20030: Request must be in PROCESSING status -> 409 Conflict
            f.stubDao.setOperationException(new SQLException("ORA-20030: Request must be in PROCESSING status before execution.", "72000", 20030));
            MockHttpExchange ex409Proc = new MockHttpExchange("POST", "/api/admin/requests/101/process");
            ex409Proc.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            ex409Proc.setRequestBody("{\"dryRun\": true}");
            f.handler.handle(ex409Proc);
            assertTrue("ORA-20030 maps to 409 Conflict", ex409Proc.getResponseCode() == 409, "Status: " + ex409Proc.getResponseCode());

            // D. ORA-20041: Retention days must be > 0 -> 400 Bad Request
            f.stubDao.setOperationException(new SQLException("ORA-20041: Retention days must be greater than zero.", "72000", 20041));
            MockHttpExchange ex400Days = new MockHttpExchange("PUT", "/api/admin/retention-rules/SEARCH_HISTORY");
            ex400Days.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            ex400Days.setRequestBody("{\"retentionDays\": 1}");
            f.handler.handle(ex400Days);
            assertTrue("ORA-20041 maps to 400 Bad Request", ex400Days.getResponseCode() == 400, "Status: " + ex400Days.getResponseCode());

            // E. ORA-20042: Category not found -> 404 Not Found
            f.stubDao.setOperationException(new SQLException("ORA-20042: Data category not found.", "72000", 20042));
            MockHttpExchange ex404Cat = new MockHttpExchange("PUT", "/api/admin/retention-rules/UNKNOWN_CAT");
            ex404Cat.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            ex404Cat.setRequestBody("{\"retentionDays\": 30}");
            f.handler.handle(ex404Cat);
            assertTrue("ORA-20042 maps to 404 Not Found", ex404Cat.getResponseCode() == 404, "Status: " + ex404Cat.getResponseCode());

            // F. ORA-20058: Legal hold not found -> 404 Not Found
            f.stubDao.setOperationException(new SQLException("ORA-20058: Legal hold not found.", "72000", 20058));
            MockHttpExchange ex404Hold = new MockHttpExchange("POST", "/api/admin/legal-holds/999/release");
            ex404Hold.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            ex404Hold.setRequestBody("{\"releaseReason\": \"Settled\"}");
            f.handler.handle(ex404Hold);
            assertTrue("ORA-20058 maps to 404 Not Found", ex404Hold.getResponseCode() == 404, "Status: " + ex404Hold.getResponseCode());

            // G. ORA-20059: Legal hold already released -> 409 Conflict
            f.stubDao.setOperationException(new SQLException("ORA-20059: Legal hold is already released.", "72000", 20059));
            MockHttpExchange ex409Hold = new MockHttpExchange("POST", "/api/admin/legal-holds/501/release");
            ex409Hold.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            ex409Hold.setRequestBody("{\"releaseReason\": \"Settled\"}");
            f.handler.handle(ex409Hold);
            assertTrue("ORA-20059 maps to 409 Conflict", ex409Hold.getResponseCode() == 409, "Status: " + ex409Hold.getResponseCode());

            // H. ORA-20048: Legal hold constraint violation -> 422 Unprocessable Entity
            f.stubDao.setOperationException(new SQLException("ORA-20048: Cannot enact hold: user is under active retention hold.", "72000", 20048));
            MockHttpExchange ex422Hold = new MockHttpExchange("POST", "/api/admin/legal-holds");
            ex422Hold.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            ex422Hold.setRequestBody("{\"userId\": 2, \"scope\": \"USER_LEVEL\", \"reason\": \"Active litigation hold\"}");
            f.handler.handle(ex422Hold);
            assertTrue("ORA-20048 maps to 422 Unprocessable Entity", ex422Hold.getResponseCode() == 422, "Status: " + ex422Hold.getResponseCode());

            // I. Unexpected generic SQL failure -> 500 Internal Server Error (Zero Stack Leakage)
            f.stubDao.setOperationException(new SQLException("ORA-00600: internal error code (confidential host data)", "60000", 600));
            MockHttpExchange ex500 = new MockHttpExchange("POST", "/api/admin/requests/101/evaluate");
            ex500.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(ex500);
            assertTrue("Unexpected SQLException maps to 500 Internal Server Error", ex500.getResponseCode() == 500, "Status: " + ex500.getResponseCode());
            assertTrue("500 response does NOT leak raw ORA error code or message", !ex500.getResponseBodyAsString().contains("ORA-00600"), "Information leakage detected!");

            f.stubDao.clearOperationException();

        } catch (Exception e) {
            assertTrue("Exception in testOracleExceptionMappingsAndBoundaries: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 12. Method Not Allowed (405) Protections
    // =========================================================================

    private static void testMethodNotAllowedProtections() {
        System.out.println("\n--- 12. Testing Method Not Allowed (405) Protections ---");
        TestFixture f = setupFixture();

        try {
            // A. POST /api/admin/kpis -> 405
            MockHttpExchange exKpis = new MockHttpExchange("POST", "/api/admin/kpis");
            exKpis.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exKpis);
            assertTrue("POST /api/admin/kpis returns 405 Method Not Allowed", exKpis.getResponseCode() == 405, "Status: " + exKpis.getResponseCode());

            // B. DELETE /api/admin/requests -> 405
            MockHttpExchange exReqs = new MockHttpExchange("DELETE", "/api/admin/requests");
            exReqs.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exReqs);
            assertTrue("DELETE /api/admin/requests returns 405 Method Not Allowed", exReqs.getResponseCode() == 405, "Status: " + exReqs.getResponseCode());

            // C. GET /api/admin/requests/101/evaluate -> 405
            MockHttpExchange exEval = new MockHttpExchange("GET", "/api/admin/requests/101/evaluate");
            exEval.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exEval);
            assertTrue("GET /api/admin/requests/101/evaluate returns 405 Method Not Allowed", exEval.getResponseCode() == 405, "Status: " + exEval.getResponseCode());

            // D. GET /api/admin/requests/101/process -> 405
            MockHttpExchange exProc = new MockHttpExchange("GET", "/api/admin/requests/101/process");
            exProc.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exProc);
            assertTrue("GET /api/admin/requests/101/process returns 405 Method Not Allowed", exProc.getResponseCode() == 405, "Status: " + exProc.getResponseCode());

            // E. POST /api/admin/retention-rules -> 405 (Only GET and PUT /code supported)
            MockHttpExchange exRule = new MockHttpExchange("POST", "/api/admin/retention-rules");
            exRule.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exRule);
            assertTrue("POST /api/admin/retention-rules returns 405 Method Not Allowed", exRule.getResponseCode() == 405, "Status: " + exRule.getResponseCode());

            // F. DELETE /api/admin/legal-holds -> 405
            MockHttpExchange exHold = new MockHttpExchange("DELETE", "/api/admin/legal-holds");
            exHold.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exHold);
            assertTrue("DELETE /api/admin/legal-holds returns 405 Method Not Allowed", exHold.getResponseCode() == 405, "Status: " + exHold.getResponseCode());

            // G. POST /api/admin/audit-logs -> 405
            MockHttpExchange exAudit = new MockHttpExchange("POST", "/api/admin/audit-logs");
            exAudit.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAudit);
            assertTrue("POST /api/admin/audit-logs returns 405 Method Not Allowed", exAudit.getResponseCode() == 405, "Status: " + exAudit.getResponseCode());

            // H. POST /api/admin/users -> 405
            MockHttpExchange exUsers = new MockHttpExchange("POST", "/api/admin/users");
            exUsers.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exUsers);
            assertTrue("POST /api/admin/users returns 405 Method Not Allowed", exUsers.getResponseCode() == 405, "Status: " + exUsers.getResponseCode());

        } catch (Exception e) {
            assertTrue("Exception in testMethodNotAllowedProtections: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // 13. Milestone B5.1: Backend Integration Alignment
    // =========================================================================

    private static void testBackendIntegrationAlignmentB5() {
        System.out.println("\n--- 13. Testing Milestone B5.1: Backend Integration Alignment ---");
        TestFixture f = setupFixture();

        try {
            // -----------------------------------------------------------------
            // Task 1 (GAP-1): Admin User Data Inspection (GET /api/admin/user-data?userId=X)
            // -----------------------------------------------------------------

            // 1. Admin successfully inspects Alice's data records (userId: 1)
            MockHttpExchange exAlice = new MockHttpExchange("GET", "/api/admin/user-data?userId=1");
            exAlice.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAlice);
            assertTrue("Admin GET /api/admin/user-data?userId=1 returns 200 OK", exAlice.getResponseCode() == 200, "Status: " + exAlice.getResponseCode());
            Map<String, Object> aliceBody = SimpleJsonParser.parseObject(exAlice.getResponseBodyAsString());
            assertTrue("Admin user-data contains userId=1", Long.valueOf(1).equals(((Number) aliceBody.get("userId")).longValue()), "Body: " + exAlice.getResponseBodyAsString());
            @SuppressWarnings("unchecked")
            List<Object> aliceRecords = (List<Object>) aliceBody.get("records");
            assertTrue("Admin user-data returns Alice's 2 personal records", aliceRecords != null && aliceRecords.size() == 2, "Records count mismatch");

            // 2. Admin successfully inspects Bob's data records (userId: 2)
            MockHttpExchange exBob = new MockHttpExchange("GET", "/api/admin/user-data?userId=2");
            exBob.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exBob);
            assertTrue("Admin GET /api/admin/user-data?userId=2 returns 200 OK", exBob.getResponseCode() == 200, "Status: " + exBob.getResponseCode());
            Map<String, Object> bobBody = SimpleJsonParser.parseObject(exBob.getResponseBodyAsString());
            @SuppressWarnings("unchecked")
            List<Object> bobRecords = (List<Object>) bobBody.get("records");
            assertTrue("Admin user-data returns Bob's 1 personal record", bobRecords != null && bobRecords.size() == 1, "Records count mismatch");

            // 3. Missing userId query parameter rejected with 400 Bad Request
            MockHttpExchange exNoUser = new MockHttpExchange("GET", "/api/admin/user-data");
            exNoUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exNoUser);
            assertTrue("Admin GET /api/admin/user-data without userId returns 400 Bad Request", exNoUser.getResponseCode() == 400, "Status: " + exNoUser.getResponseCode());

            // 4. Non-numeric userId query parameter rejected with 400 Bad Request
            MockHttpExchange exInvalidUser = new MockHttpExchange("GET", "/api/admin/user-data?userId=notanumber");
            exInvalidUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exInvalidUser);
            assertTrue("Admin GET /api/admin/user-data?userId=notanumber returns 400 Bad Request", exInvalidUser.getResponseCode() == 400, "Status: " + exInvalidUser.getResponseCode());

            // 5. Zero or negative userId query parameter rejected with 400 Bad Request
            MockHttpExchange exNegativeUser = new MockHttpExchange("GET", "/api/admin/user-data?userId=-5");
            exNegativeUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exNegativeUser);
            assertTrue("Admin GET /api/admin/user-data?userId=-5 returns 400 Bad Request", exNegativeUser.getResponseCode() == 400, "Status: " + exNegativeUser.getResponseCode());

            MockHttpExchange exZeroUser = new MockHttpExchange("GET", "/api/admin/user-data?userId=0");
            exZeroUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exZeroUser);
            assertTrue("Admin GET /api/admin/user-data?userId=0 returns 400 Bad Request", exZeroUser.getResponseCode() == 400, "Status: " + exZeroUser.getResponseCode());

            // 6. Nonexistent userId rejected with 404 Not Found
            MockHttpExchange exNotFoundUser = new MockHttpExchange("GET", "/api/admin/user-data?userId=999");
            exNotFoundUser.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exNotFoundUser);
            assertTrue("Admin GET /api/admin/user-data?userId=999 returns 404 Not Found", exNotFoundUser.getResponseCode() == 404, "Status: " + exNotFoundUser.getResponseCode());

            // 7. Standard USER role forbidden from admin user-data inspection (403 Forbidden)
            MockHttpExchange exUserRole = new MockHttpExchange("GET", "/api/admin/user-data?userId=1");
            exUserRole.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser);
            f.handler.handle(exUserRole);
            assertTrue("USER role GET /api/admin/user-data returns 403 Forbidden", exUserRole.getResponseCode() == 403, "Status: " + exUserRole.getResponseCode());

            // 8. Unauthenticated caller rejected with 401 Unauthorized
            MockHttpExchange exAnon = new MockHttpExchange("GET", "/api/admin/user-data?userId=1");
            f.handler.handle(exAnon);
            assertTrue("Unauthenticated GET /api/admin/user-data returns 401 Unauthorized", exAnon.getResponseCode() == 401, "Status: " + exAnon.getResponseCode());

            // 9. Unsupported HTTP method on /api/admin/user-data rejected with 405 Method Not Allowed
            MockHttpExchange exPost = new MockHttpExchange("POST", "/api/admin/user-data?userId=1");
            exPost.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exPost);
            assertTrue("POST /api/admin/user-data returns 405 Method Not Allowed", exPost.getResponseCode() == 405, "Status: " + exPost.getResponseCode());

            // -----------------------------------------------------------------
            // Task 2 (GAP-2): Legal Hold Payload Compatibility (holdScope & holdReason)
            // -----------------------------------------------------------------

            // 10. Frontend naming convention (holdScope & holdReason) successfully creates legal hold
            MockHttpExchange exFrontendHold = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exFrontendHold.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exFrontendHold.setRequestBody("{"
                + "\"userId\": 1,"
                + "\"holdScope\": \"USER_LEVEL\","
                + "\"holdReason\": \"SEC Inquiry Case #2026-99\""
                + "}");
            f.handler.handle(exFrontendHold);
            assertTrue("Frontend keys holdScope/holdReason returns 201 Created", exFrontendHold.getResponseCode() == 201, "Status: " + exFrontendHold.getResponseCode() + ", Body: " + exFrontendHold.getResponseBodyAsString());
            assertTrue("Actor attribution in hold creation remains authenticated admin (9)", Long.valueOf(9).equals(f.stubDao.lastRecordedAdminId), "Admin ID mismatch: " + f.stubDao.lastRecordedAdminId);

            // 11. Canonical backend naming convention (scope & reason) successfully creates legal hold
            MockHttpExchange exCanonicalHold = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exCanonicalHold.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exCanonicalHold.setRequestBody("{"
                + "\"userId\": 1,"
                + "\"scope\": \"USER_LEVEL\","
                + "\"reason\": \"Tax Audit Docket #2026-101\""
                + "}");
            f.handler.handle(exCanonicalHold);
            assertTrue("Canonical keys scope/reason returns 201 Created", exCanonicalHold.getResponseCode() == 201, "Status: " + exCanonicalHold.getResponseCode());

            // 12. Precedence: canonical keys prefer over fallback keys when both present
            MockHttpExchange exBothHold = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exBothHold.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exBothHold.setRequestBody("{"
                + "\"userId\": 1,"
                + "\"scope\": \"USER_LEVEL\","
                + "\"holdScope\": \"INVALID_FALLBACK_SCOPE\","
                + "\"reason\": \"Substantive Valid Legal Justification\","
                + "\"holdReason\": \"Tiny\""
                + "}");
            f.handler.handle(exBothHold);
            assertTrue("Canonical keys preferred when both provided returns 201 Created", exBothHold.getResponseCode() == 201, "Status: " + exBothHold.getResponseCode());

            // 13. Missing both scope and holdScope rejected with 400 Bad Request
            MockHttpExchange exNoScope = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exNoScope.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exNoScope.setRequestBody("{"
                + "\"userId\": 1,"
                + "\"reason\": \"Substantive Valid Legal Justification\""
                + "}");
            f.handler.handle(exNoScope);
            assertTrue("Missing both scope and holdScope returns 400 Bad Request", exNoScope.getResponseCode() == 400, "Status: " + exNoScope.getResponseCode());

            // 14. Missing both reason and holdReason rejected with 400 Bad Request
            MockHttpExchange exNoReason = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exNoReason.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exNoReason.setRequestBody("{"
                + "\"userId\": 1,"
                + "\"holdScope\": \"USER_LEVEL\""
                + "}");
            f.handler.handle(exNoReason);
            assertTrue("Missing both reason and holdReason returns 400 Bad Request", exNoReason.getResponseCode() == 400, "Status: " + exNoReason.getResponseCode());

            // 15. Short reason/holdReason (< 5 chars) rejected with 400 Bad Request
            MockHttpExchange exShortReason = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exShortReason.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exShortReason.setRequestBody("{"
                + "\"userId\": 1,"
                + "\"holdScope\": \"USER_LEVEL\","
                + "\"holdReason\": \"abc\""
                + "}");
            f.handler.handle(exShortReason);
            assertTrue("Short holdReason (<5 chars) returns 400 Bad Request", exShortReason.getResponseCode() == 400, "Status: " + exShortReason.getResponseCode());

            // 16. Client cannot spoof adminId in legal hold creation
            MockHttpExchange exSpoofAdmin = new MockHttpExchange("POST", "/api/admin/legal-holds");
            exSpoofAdmin.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            exSpoofAdmin.setRequestBody("{"
                + "\"userId\": 1,"
                + "\"holdScope\": \"USER_LEVEL\","
                + "\"holdReason\": \"Anti-spoofing verification docket\","
                + "\"adminId\": 9999"
                + "}");
            f.handler.handle(exSpoofAdmin);
            assertTrue("Legal hold creation succeeds", exSpoofAdmin.getResponseCode() == 201, "Status: " + exSpoofAdmin.getResponseCode());
            assertTrue("Actor attribution ignores client adminId and records session admin (9)", Long.valueOf(9).equals(f.stubDao.lastRecordedAdminId), "Spoofed admin ID recorded: " + f.stubDao.lastRecordedAdminId);

            // -----------------------------------------------------------------
            // Task 3 (GAP-3): Admin Request User Filter (GET /api/admin/requests?userId=X)
            // -----------------------------------------------------------------

            // 17. GET /api/admin/requests with no query filter returns all requests (Alice: 101, Bob: 102)
            MockHttpExchange exAllReqs = new MockHttpExchange("GET", "/api/admin/requests");
            exAllReqs.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAllReqs);
            assertTrue("GET /api/admin/requests without filter returns 200 OK", exAllReqs.getResponseCode() == 200, "Status: " + exAllReqs.getResponseCode());
            List<Object> allReqsList = SimpleJsonParser.parseArray(exAllReqs.getResponseBodyAsString());
            assertTrue("No-filter request list contains all 2 platform requests", allReqsList != null && allReqsList.size() == 2, "Size: " + (allReqsList != null ? allReqsList.size() : 0));

            // 18. GET /api/admin/requests?userId=1 returns only Alice's request (#101)
            MockHttpExchange exAliceReqs = new MockHttpExchange("GET", "/api/admin/requests?userId=1");
            exAliceReqs.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exAliceReqs);
            assertTrue("GET /api/admin/requests?userId=1 returns 200 OK", exAliceReqs.getResponseCode() == 200, "Status: " + exAliceReqs.getResponseCode());
            List<Object> aliceReqsList = SimpleJsonParser.parseArray(exAliceReqs.getResponseBodyAsString());
            assertTrue("Filtered request list contains exactly 1 request for Alice", aliceReqsList != null && aliceReqsList.size() == 1, "Size: " + (aliceReqsList != null ? aliceReqsList.size() : 0));
            @SuppressWarnings("unchecked")
            Map<String, Object> aliceFirstReq = (Map<String, Object>) aliceReqsList.get(0);
            assertTrue("Returned request belongs to Alice (userId=1, requestId=101)",
                Long.valueOf(1).equals(((Number) aliceFirstReq.get("userId")).longValue()) &&
                Long.valueOf(101).equals(((Number) aliceFirstReq.get("requestId")).longValue()),
                "Mismatch: " + aliceFirstReq);

            // 19. GET /api/admin/requests?userId=2 returns only Bob's request (#102)
            MockHttpExchange exBobReqs = new MockHttpExchange("GET", "/api/admin/requests?userId=2");
            exBobReqs.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exBobReqs);
            assertTrue("GET /api/admin/requests?userId=2 returns 200 OK", exBobReqs.getResponseCode() == 200, "Status: " + exBobReqs.getResponseCode());
            List<Object> bobReqsList = SimpleJsonParser.parseArray(exBobReqs.getResponseBodyAsString());
            assertTrue("Filtered request list contains exactly 1 request for Bob", bobReqsList != null && bobReqsList.size() == 1, "Size: " + (bobReqsList != null ? bobReqsList.size() : 0));
            @SuppressWarnings("unchecked")
            Map<String, Object> bobFirstReq = (Map<String, Object>) bobReqsList.get(0);
            assertTrue("Returned request belongs to Bob (userId=2, requestId=102)",
                Long.valueOf(2).equals(((Number) bobFirstReq.get("userId")).longValue()) &&
                Long.valueOf(102).equals(((Number) bobFirstReq.get("requestId")).longValue()),
                "Mismatch: " + bobFirstReq);

            // 20. GET /api/admin/requests?userId=999 returns empty list (no requests for user 999)
            MockHttpExchange exEmptyReqs = new MockHttpExchange("GET", "/api/admin/requests?userId=999");
            exEmptyReqs.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exEmptyReqs);
            assertTrue("GET /api/admin/requests?userId=999 returns 200 OK", exEmptyReqs.getResponseCode() == 200, "Status: " + exEmptyReqs.getResponseCode());
            List<Object> emptyReqsList = SimpleJsonParser.parseArray(exEmptyReqs.getResponseBodyAsString());
            assertTrue("Filtered request list is empty for user with no requests", emptyReqsList != null && emptyReqsList.isEmpty(), "Expected empty, got: " + emptyReqsList);

            // 21. Invalid non-numeric filter value rejected with 400 Bad Request
            MockHttpExchange exInvalidFilter = new MockHttpExchange("GET", "/api/admin/requests?userId=badvalue");
            exInvalidFilter.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exInvalidFilter);
            assertTrue("GET /api/admin/requests?userId=badvalue returns 400 Bad Request", exInvalidFilter.getResponseCode() == 400, "Status: " + exInvalidFilter.getResponseCode());

            // 22. Negative or zero filter value rejected with 400 Bad Request
            MockHttpExchange exNegativeFilter = new MockHttpExchange("GET", "/api/admin/requests?userId=-1");
            exNegativeFilter.getRequestHeaders().set("Authorization", "Bearer " + f.tokenAdmin);
            f.handler.handle(exNegativeFilter);
            assertTrue("GET /api/admin/requests?userId=-1 returns 400 Bad Request", exNegativeFilter.getResponseCode() == 400, "Status: " + exNegativeFilter.getResponseCode());

            // 23. Standard USER role forbidden from filtered admin requests (403 Forbidden)
            MockHttpExchange exUserFiltered = new MockHttpExchange("GET", "/api/admin/requests?userId=1");
            exUserFiltered.getRequestHeaders().set("Authorization", "Bearer " + f.tokenUser);
            f.handler.handle(exUserFiltered);
            assertTrue("USER role GET /api/admin/requests?userId=1 returns 403 Forbidden", exUserFiltered.getResponseCode() == 403, "Status: " + exUserFiltered.getResponseCode());

            // 24. Unauthenticated caller rejected with 401 Unauthorized on filtered requests
            MockHttpExchange exAnonFiltered = new MockHttpExchange("GET", "/api/admin/requests?userId=1");
            f.handler.handle(exAnonFiltered);
            assertTrue("Unauthenticated GET /api/admin/requests?userId=1 returns 401 Unauthorized", exAnonFiltered.getResponseCode() == 401, "Status: " + exAnonFiltered.getResponseCode());

        } catch (Exception e) {
            assertTrue("Exception in testBackendIntegrationAlignmentB5: " + e.getMessage(), false, e.toString());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // Test Setup Fixture & Mock In-Memory DAO
    // =========================================================================

    private static TestFixture setupFixture() {
        SessionManager sessionManager = new SessionManager();
        AuthMiddleware authMiddleware = new AuthMiddleware(sessionManager);

        // Standard user: Abhishek Jadhav (id: 1, role: USER)
        AuthPrincipal userPrincipal = new AuthPrincipal(1, "abhishek.jadhav@test.local", "Abhishek Jadhav", "USER");
        String tokenUser = sessionManager.createSession(userPrincipal);

        // Compliance Administrator: AYUSH THAKUR (id: 9, role: ADMIN)
        AuthPrincipal adminPrincipal = new AuthPrincipal(9, "ayush.thakur@aurora.local", "AYUSH THAKUR", "ADMIN");
        String tokenAdmin = sessionManager.createSession(adminPrincipal);

        // Mock DAOs
        MockAdminPortalDao stubDao = new MockAdminPortalDao();
        MockUserPortalDao stubUserDao = new MockUserPortalDao();

        // Admin handler
        AdminPortalHandler handler = new AdminPortalHandler(stubDao, stubUserDao, authMiddleware);

        return new TestFixture(handler, stubDao, stubUserDao, tokenUser, tokenAdmin);
    }

    private static final class TestFixture {
        final AdminPortalHandler handler;
        final MockAdminPortalDao stubDao;
        final MockUserPortalDao stubUserDao;
        final String tokenUser;
        final String tokenAdmin;

        TestFixture(AdminPortalHandler handler, MockAdminPortalDao stubDao, MockUserPortalDao stubUserDao, String tokenUser, String tokenAdmin) {
            this.handler = handler;
            this.stubDao = stubDao;
            this.stubUserDao = stubUserDao;
            this.tokenUser = tokenUser;
            this.tokenAdmin = tokenAdmin;
        }
    }

    /**
     * In-memory test stub extending UserPortalDao for hermetic unit testing.
     */
    private static final class MockUserPortalDao extends UserPortalDao {
        private final Map<Long, List<UserDataRecord>> dataMap = new HashMap<>();

        public MockUserPortalDao() {
            super(ConnectionFactory.getInstance());
            seedData();
        }

        private void seedData() {
            List<UserDataRecord> aliceData = new ArrayList<>();
            aliceData.add(new UserDataRecord(
                101, 1, "PROFILE", "Account Profile", "STANDARD",
                "Abhishek Jadhav", Instant.parse("2026-01-01T00:00:00Z"),
                0, null, 365, "Consent - GDPR Art. 6(1)(a)"
            ));
            aliceData.add(new UserDataRecord(
                102, 1, "SEARCH_HISTORY", "Search Queries", "STANDARD",
                "quantum privacy", Instant.parse("2026-06-01T00:00:00Z"),
                0, null, 30, "Consent Marketing"
            ));
            dataMap.put(1L, aliceData);

            List<UserDataRecord> bobData = new ArrayList<>();
            bobData.add(new UserDataRecord(
                201, 2, "TAX_INVOICES", "Tax & Financial Invoices", "SENSITIVE",
                "INV-2026-001", Instant.parse("2026-02-01T00:00:00Z"),
                0, null, 2555, "Commercial Code 147"
            ));
            dataMap.put(2L, bobData);
        }

        @Override
        public List<UserDataRecord> getUserData(long userId) throws SQLException {
            return dataMap.getOrDefault(userId, Collections.emptyList());
        }
    }

    /**
     * In-memory test fixture extending AdminPortalDao for hermetic unit testing.
     */
    private static final class MockAdminPortalDao extends AdminPortalDao {
        Long lastRecordedAdminId = null;
        Boolean lastRecordedDryRun = null;
        int totalDbCalls = 0;
        private SQLException operationException = null;

        private final List<AdminRequestSummary> requestsList = new ArrayList<>();
        private final Map<Long, AdminRequestDetail> detailsMap = new HashMap<>();
        private final List<RetentionRule> rulesList = new ArrayList<>();
        private final List<LegalHold> holdsList = new ArrayList<>();
        private final List<AuditLogEntry> auditLogs = new ArrayList<>();
        private final List<UserDirectoryEntry> usersList = new ArrayList<>();

        public MockAdminPortalDao() {
            super(ConnectionFactory.getInstance());
            seedData();
        }

        private void seedData() {
            // Seed Request 101 (Abhishek)
            AdminRequestSummary s1 = new AdminRequestSummary(
                101, 1, "Abhishek Jadhav", "abhishek.jadhav@test.local",
                Instant.parse("2026-11-04T14:00:00Z"), "Right to be forgotten request",
                "PENDING", null, null, 2, 0, 0, 0, 2
            );
            requestsList.add(s1);

            // Seed Request 102 (Nilesh)
            AdminRequestSummary s2 = new AdminRequestSummary(
                102, 2, "Nilesh Sanap", "nilesh.sanap@test.local",
                Instant.parse("2026-11-05T09:30:00Z"), "Commercial records purge",
                "PENDING", null, null, 1, 0, 0, 0, 1
            );
            requestsList.add(s2);

            // Seed Request Details for 101 with items
            AdminRequestDetail d1 = new AdminRequestDetail(
                101, 1, "Abhishek Jadhav", "abhishek.jadhav@test.local",
                Instant.parse("2026-11-04T14:00:00Z"), "Right to be forgotten request",
                "PENDING", null, null, null
            );
            d1.addItem(new AdminRequestItem(
                1, 101, 1, "SEARCH_HISTORY", "In-App Query Records", "STANDARD",
                "search telemetries", Instant.parse("2026-10-25T10:00:00Z"), "PENDING", null, null, null, null
            ));
            d1.addItem(new AdminRequestItem(
                2, 101, 2, "WISHLIST", "Saved Favourites", "STANDARD",
                "product bookmark", Instant.parse("2026-10-28T12:00:00Z"), "PENDING", null, null, null, null
            ));
            detailsMap.put(101L, d1);

            // Seed Retention Rules
            rulesList.add(new RetentionRule(
                "SEARCH_HISTORY", "In-App Query Records", "STANDARD", 30, 30, 1,
                "GDPR Recital 39", "Data minimization", Instant.parse("2026-10-01T00:00:00Z"), "Compliance Officer"
            ));
            rulesList.add(new RetentionRule(
                "WISHLIST", "Saved Favourites", "STANDARD", 90, 90, 1,
                "Consent Marketing", "Consumer preferences", Instant.parse("2026-10-01T00:00:00Z"), "Compliance Officer"
            ));
            rulesList.add(new RetentionRule(
                "TAX_INVOICES", "Tax & Financial Invoices", "SENSITIVE", 2555, 2555, 1,
                "Commercial Code 147", "Statutory audit obligations", Instant.parse("2026-10-01T00:00:00Z"), "Compliance Officer"
            ));

            // Seed Legal Holds
            holdsList.add(new LegalHold(
                501, 2, "Nilesh Sanap", "nilesh.sanap@test.local", "USER_LEVEL", null, null,
                "SEC Subpoena #2026-44", "ACTIVE", Instant.parse("2026-11-01T10:00:00Z"), null,
                9L, "AYUSH THAKUR", null, null, null, null
            ));
            holdsList.add(new LegalHold(
                502, 1, "Abhishek Jadhav", "abhishek.jadhav@test.local", "CATEGORY_LEVEL", "TAX_INVOICES", null,
                "Tax Authority Audit #9812", "ACTIVE", Instant.parse("2026-11-02T11:00:00Z"), null,
                9L, "AYUSH THAKUR", null, null, null, null
            ));

            // Seed Audit Logs
            auditLogs.add(new AuditLogEntry(
                901, Instant.parse("2026-11-04T14:00:00Z"), "RTBF_SUBMITTED", "User submitted RTBF request #101",
                "Exercising GDPR Art. 17", 101L, null, 1L, "Abhishek Jadhav", "USER",
                1L, "Abhishek Jadhav", "abhishek.jadhav@test.local"
            ));
            auditLogs.add(new AuditLogEntry(
                902, Instant.parse("2026-11-05T08:00:00Z"), "RULE_CALIBRATED", "Retention days for SEARCH_HISTORY set to 30",
                "Compliance calibration", null, null, 9L, "AYUSH THAKUR", "ADMIN",
                null, null, null
            ));

            // Seed Users Directory
            usersList.add(new UserDirectoryEntry(1, "Abhishek Jadhav", "abhishek.jadhav@test.local", "USER", "ACTIVE", Instant.parse("2026-01-01T00:00:00Z")));
            usersList.add(new UserDirectoryEntry(2, "Nilesh Sanap", "nilesh.sanap@test.local", "USER", "ACTIVE", Instant.parse("2026-01-02T00:00:00Z")));
            usersList.add(new UserDirectoryEntry(9, "AYUSH THAKUR", "ayush.thakur@aurora.local", "ADMIN", "ACTIVE", Instant.parse("2026-01-01T00:00:00Z")));
        }

        public void setOperationException(SQLException ex) {
            this.operationException = ex;
        }

        public void clearOperationException() {
            this.operationException = null;
        }

        private void checkException() throws SQLException {
            if (operationException != null) {
                throw operationException;
            }
        }

        @Override
        public DashboardKpis getDashboardKpis() throws SQLException {
            totalDbCalls++;
            checkException();
            return new DashboardKpis(12, 45, 30, 10, 5, 2);
        }

        @Override
        public List<AdminRequestSummary> getAllRequests() throws SQLException {
            return getAllRequests(null);
        }

        @Override
        public List<AdminRequestSummary> getAllRequests(Long userIdFilter) throws SQLException {
            totalDbCalls++;
            checkException();
            if (userIdFilter != null && userIdFilter > 0) {
                List<AdminRequestSummary> filtered = new ArrayList<>();
                for (AdminRequestSummary s : requestsList) {
                    if (s.getUserId() == userIdFilter) {
                        filtered.add(s);
                    }
                }
                return filtered;
            }
            return requestsList;
        }

        @Override
        public AdminRequestDetail getRequestDetails(long requestId) throws SQLException {
            totalDbCalls++;
            checkException();
            return detailsMap.get(requestId);
        }

        @Override
        public EvaluationResult evaluateRequest(long requestId, long adminId) throws SQLException {
            totalDbCalls++;
            this.lastRecordedAdminId = adminId;
            checkException();
            return new EvaluationResult(requestId, "PROCESSING", 2, 1, 1, "Evaluation completed.");
        }

        @Override
        public ProcessingResult processRequest(long requestId, long adminId, boolean dryRun) throws SQLException {
            totalDbCalls++;
            this.lastRecordedAdminId = adminId;
            this.lastRecordedDryRun = dryRun;
            checkException();
            String status = dryRun ? "PROCESSING" : "COMPLETED";
            String msg = dryRun
                ? "DRY-RUN SIMULATION COMPLETE: Verified 1 eligible for purge, 1 retained. Zero records altered."
                : "LIVE SOFT-PURGE COMPLETE: 1 items permanently redacted, 1 items retained. Account deactivated.";
            return new ProcessingResult(requestId, status, dryRun, 2, 1, 1, msg);
        }

        @Override
        public List<RetentionRule> getRetentionRules() throws SQLException {
            totalDbCalls++;
            checkException();
            return rulesList;
        }

        @Override
        public void updateRetentionRule(String categoryCode, long retentionDays, int isActive, long adminId, String reason) throws SQLException {
            totalDbCalls++;
            this.lastRecordedAdminId = adminId;
            checkException();
        }

        @Override
        public List<LegalHold> getLegalHolds() throws SQLException {
            totalDbCalls++;
            checkException();
            return holdsList;
        }

        @Override
        public long createLegalHold(long userId, String scope, String categoryCode, Long dataId, String reason, long adminId) throws SQLException {
            totalDbCalls++;
            this.lastRecordedAdminId = adminId;
            checkException();
            return 503L;
        }

        @Override
        public void releaseLegalHold(long holdId, long adminId, String reason) throws SQLException {
            totalDbCalls++;
            this.lastRecordedAdminId = adminId;
            checkException();
        }

        @Override
        public List<AuditLogEntry> getAuditLogs(Long requestId, String actionType, int limit) throws SQLException {
            totalDbCalls++;
            checkException();
            return auditLogs;
        }

        @Override
        public List<UserDirectoryEntry> getUsersDirectory() throws SQLException {
            totalDbCalls++;
            checkException();
            return usersList;
        }

        @Override
        public Optional<UserDirectoryEntry> getUserById(long userId) throws SQLException {
            totalDbCalls++;
            checkException();
            for (UserDirectoryEntry u : usersList) {
                if (u.getUserId() == userId) {
                    return Optional.of(u);
                }
            }
            return Optional.empty();
        }
    }

    // =========================================================================
    // MockHttpExchange
    // =========================================================================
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

        @Override public Headers getRequestHeaders() { return requestHeaders; }
        @Override public Headers getResponseHeaders() { return responseHeaders; }
        @Override public URI getRequestURI() { return uri; }
        @Override public String getRequestMethod() { return method; }
        @Override public HttpContext getHttpContext() { return null; }
        @Override public void close() {}
        @Override public InputStream getRequestBody() { return requestBody; }
        @Override public OutputStream getResponseBody() { return responseBody; }
        @Override public void sendResponseHeaders(int rCode, long responseLength) throws IOException {
            this.responseCode = rCode;
            this.responseLength = responseLength;
        }
        @Override public InetSocketAddress getRemoteAddress() { return new InetSocketAddress("127.0.0.1", 12345); }
        @Override public int getResponseCode() { return responseCode; }
        @Override public InetSocketAddress getLocalAddress() { return new InetSocketAddress("127.0.0.1", 8080); }
        @Override public String getProtocol() { return "HTTP/1.1"; }
        @Override public Object getAttribute(String name) { return null; }
        @Override public void setAttribute(String name, Object value) {}
        @Override public void setStreams(InputStream i, OutputStream o) {}
        @Override public HttpPrincipal getPrincipal() { return null; }
    }
}
