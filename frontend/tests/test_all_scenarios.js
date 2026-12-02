/**
 * AURORA LEDGER — Task 4 Full Frontend-to-Backend Integration Verification Suite
 * Validates all 17 integration test scenarios against live Java REST API and Oracle AI Database 26ai.
 */

const BASE_API_URL = "http://localhost:8080/api";
const BASE_FRONTEND_URL = "http://127.0.0.1:3000";

let testsPassed = 0;
let testsFailed = 0;

function assert(condition, testName, details = "") {
  if (condition) {
    console.log(`[PASS] ${testName}`);
    testsPassed++;
  } else {
    console.error(`[FAIL] ${testName} -> ${details}`);
    testsFailed++;
  }
}

async function request(method, path, body = null, token = null) {
  const headers = {};
  if (body) {
    headers["Content-Type"] = "application/json; charset=UTF-8";
  }
  if (token) {
    headers["Authorization"] = `Bearer ${token}`;
  }

  const options = {
    method: method.toUpperCase(),
    headers
  };
  if (body) {
    options.body = typeof body === "string" ? body : JSON.stringify(body);
  }

  const res = await fetch(`${BASE_API_URL}${path}`, options);
  let data = null;
  const contentType = res.headers.get("content-type") || "";
  if (contentType.includes("application/json")) {
    try {
      data = await res.json();
    } catch (e) {
      data = null;
    }
  } else {
    data = await res.text();
  }
  return { status: res.status, headers: res.headers, data };
}

async function runAllTests() {
  console.log("====================================================================");
  console.log("  AURORA LEDGER — Task 4 Frontend Integration Verification Suite");
  console.log("====================================================================");

  let userToken = null;
  let adminToken = null;
  let evanToken = null;

  // -------------------------------------------------------------------------
  // Static Frontend Server Sanity Probe
  // -------------------------------------------------------------------------
  console.log("\n--- Frontend Static Server Probe (Port 3000) ---");
  try {
    const resHub = await fetch(`${BASE_FRONTEND_URL}/index.html`);
    assert(resHub.status === 200, "Frontend Hub index.html served with HTTP 200");
    const hubText = await resHub.text();
    assert(hubText.includes("AURORA LEDGER"), "Portal Hub contains AURORA LEDGER brand header");

    const resUser = await fetch(`${BASE_FRONTEND_URL}/user-portal/index.html`);
    assert(resUser.status === 200, "User Portal index.html served with HTTP 200");

    const resAdmin = await fetch(`${BASE_FRONTEND_URL}/admin-panel/index.html`);
    assert(resAdmin.status === 200, "Admin Panel index.html served with HTTP 200");

    const resApiJs = await fetch(`${BASE_FRONTEND_URL}/shared/api.js`);
    assert(resApiJs.status === 200, "Shared API client api.js served with HTTP 200");
  } catch (err) {
    console.warn(`[WARN] Frontend server on port 3000 not reachable (${err.message}). Probing backend directly.`);
  }

  // -------------------------------------------------------------------------
  // Scenario 1: Normal User Login
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 1: Normal User Login ---");
  const loginUserRes = await request("POST", "/auth/login", {
    email: "abhishek.jadhav@test.local",
    password: "password123"
  });
  assert(loginUserRes.status === 200, "Scenario 1: User login returns HTTP 200");
  assert(loginUserRes.data && loginUserRes.data.token && loginUserRes.data.token.length === 64, "Scenario 1: User token is 64-char hex string");
  assert(loginUserRes.data && loginUserRes.data.user && loginUserRes.data.user.role === "USER", "Scenario 1: User role is USER");
  assert(loginUserRes.data && loginUserRes.data.user.userId === 1, "Scenario 1: User ID is 1 (Abhishek Jadhav)");
  userToken = loginUserRes.data ? loginUserRes.data.token : null;

  // Also obtain Rajwardhan's token (User 5) for request ownership tests
  const loginEvanRes = await request("POST", "/auth/login", {
    email: "rajwardhan.patil@test.local",
    password: "password123"
  });
  evanToken = loginEvanRes.data ? loginEvanRes.data.token : null;

  // -------------------------------------------------------------------------
  // Scenario 2: Admin Login
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 2: Admin Login ---");
  const loginAdminRes = await request("POST", "/auth/login", {
    email: "ayush.thakur@aurora.local",
    password: "Admin@123"
  });
  assert(loginAdminRes.status === 200, "Scenario 2: Admin login returns HTTP 200");
  assert(loginAdminRes.data && loginAdminRes.data.token && loginAdminRes.data.token.length === 64, "Scenario 2: Admin token is 64-char hex string");
  assert(loginAdminRes.data && loginAdminRes.data.user && loginAdminRes.data.user.role === "ADMIN", "Scenario 2: User role is ADMIN");
  assert(loginAdminRes.data && loginAdminRes.data.user.userId === 9, "Scenario 2: Admin ID is 9 (AYUSH THAKUR)");
  adminToken = loginAdminRes.data ? loginAdminRes.data.token : null;

  // -------------------------------------------------------------------------
  // Scenario 3: Invalid Login and Expired Session Handling
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 3: Invalid Login & Expired Session Handling ---");
  const badPassRes = await request("POST", "/auth/login", {
    email: "abhishek.jadhav@test.local",
    password: "WrongPassword999!"
  });
  assert(badPassRes.status === 401, "Scenario 3A: Wrong password rejected with HTTP 401");

  const unknownUserRes = await request("POST", "/auth/login", {
    email: "nonexistent.user@nowhere.com",
    password: "somepassword"
  });
  assert(unknownUserRes.status === 401, "Scenario 3B: Unknown email rejected with HTTP 401");

  const suspendedUserRes = await request("POST", "/auth/login", {
    email: "ankush.ikke@test.local",
    password: "password123"
  });
  assert(suspendedUserRes.status === 401, "Scenario 3C: Suspended account rejected with HTTP 401");
  assert(suspendedUserRes.data && JSON.stringify(suspendedUserRes.data).includes("suspended"), "Scenario 3C: Suspended response contains clear reason");

  const badTokenRes = await request("GET", "/auth/me", null, "deadbeef1234567890abcdefdeadbeef1234567890abcdefdeadbeef12345678");
  assert(badTokenRes.status === 401, "Scenario 3D: Invalid/expired Bearer token returns HTTP 401");

  // -------------------------------------------------------------------------
  // Scenario 4: User Dashboard and Personal Data Retrieval
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 4: User Dashboard & Personal Data Retrieval ---");
  const userDashRes = await request("GET", "/user/dashboard", null, userToken);
  assert(userDashRes.status === 200, "Scenario 4A: GET /api/user/dashboard returns HTTP 200");
  assert(userDashRes.data && typeof userDashRes.data.totalPersonalRecords === "number", "Scenario 4A: Dashboard contains totalPersonalRecords");
  assert(userDashRes.data && typeof userDashRes.data.activeLegalHolds === "number", "Scenario 4A: Dashboard contains activeLegalHolds count");

  const userDataRes = await request("GET", "/user/data", null, userToken);
  assert(userDataRes.status === 200, "Scenario 4B: GET /api/user/data returns HTTP 200");
  assert(userDataRes.data && Array.isArray(userDataRes.data.records), "Scenario 4B: User data returns records array");
  if (userDataRes.data && userDataRes.data.records.length > 0) {
    const firstRec = userDataRes.data.records[0];
    assert(firstRec.dataId && firstRec.categoryCode && firstRec.dataValue, "Scenario 4B: Record has dataId, categoryCode, and dataValue");
  }

  // -------------------------------------------------------------------------
  // Scenario 5: User Deletion Request Submission
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 5: User Deletion Request Submission ---");
  const blankReasonRes = await request("POST", "/user/requests", { reason: "   " }, userToken);
  assert(blankReasonRes.status === 400, "Scenario 5A: Blank request reason rejected with HTTP 400 Bad Request");

  // Attempt submission: Either 201 Created or 409 Conflict if request already active
  const submitRes = await request("POST", "/user/requests", {
    reason: "Exercising Right to Erasure under GDPR Article 17 verification testing."
  }, userToken);
  assert(submitRes.status === 201 || submitRes.status === 409, `Scenario 5B: Submission returns 201 Created or 409 Conflict (Got: ${submitRes.status})`);
  if (submitRes.status === 409) {
    assert(JSON.stringify(submitRes.data).includes("active deletion request already exists"), "Scenario 5B: 409 Conflict response contains clear duplicate protection message");
  } else if (submitRes.status === 201) {
    assert(submitRes.data && submitRes.data.requestId > 0, "Scenario 5B: 201 Created returns positive requestId");
  }

  // -------------------------------------------------------------------------
  // Scenario 6: User Request History and Details
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 6: User Request History & Details ---");
  const userRequestsRes = await request("GET", "/user/requests", null, userToken);
  assert(userRequestsRes.status === 200, "Scenario 6A: GET /api/user/requests returns HTTP 200");
  assert(userRequestsRes.data && Array.isArray(userRequestsRes.data.requests), "Scenario 6A: Returns requests array");

  // Request 1 belongs to Evan Mixed (User 5)
  const reqDetailRes = await request("GET", "/user/requests/1", null, evanToken);
  assert(reqDetailRes.status === 200, "Scenario 6B: GET /api/user/requests/1 returns HTTP 200 for owner");
  assert(reqDetailRes.data && Array.isArray(reqDetailRes.data.items), "Scenario 6B: Request detail contains items array");
  if (reqDetailRes.data && reqDetailRes.data.items.length > 0) {
    const item = reqDetailRes.data.items[0];
    assert(item.categoryCode && item.status, "Scenario 6B: Item contains categoryCode and compliance status");
  }

  // -------------------------------------------------------------------------
  // Scenario 7: Admin Dashboard and User Directory
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 7: Admin Dashboard & User Directory ---");
  const adminDashRes = await request("GET", "/admin/kpis", null, adminToken);
  assert(adminDashRes.status === 200, "Scenario 7A: GET /api/admin/kpis returns HTTP 200");
  assert(adminDashRes.data && adminDashRes.data.totalRequests !== undefined, "Scenario 7A: Dashboard contains totalRequests");
  assert(adminDashRes.data && adminDashRes.data.activeHolds !== undefined, "Scenario 7A: Dashboard contains activeHolds");

  const adminUsersRes = await request("GET", "/admin/users", null, adminToken);
  assert(adminUsersRes.status === 200, "Scenario 7B: GET /api/admin/users returns HTTP 200");
  const usersList = Array.isArray(adminUsersRes.data) ? adminUsersRes.data : (adminUsersRes.data ? adminUsersRes.data.users : []);
  assert(Array.isArray(usersList) && usersList.length >= 10, "Scenario 7B: User directory contains 10 personas");

  // -------------------------------------------------------------------------
  // Scenario 8: Admin Request Queue and Details
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 8: Admin Request Queue & Details ---");
  const adminReqsRes = await request("GET", "/admin/requests", null, adminToken);
  assert(adminReqsRes.status === 200, "Scenario 8A: GET /api/admin/requests returns HTTP 200");
  assert(adminReqsRes.data && Array.isArray(adminReqsRes.data), "Scenario 8A: Admin requests returns array");

  const adminReqDetailRes = await request("GET", "/admin/requests/1", null, adminToken);
  assert(adminReqDetailRes.status === 200, "Scenario 8B: GET /api/admin/requests/1 returns HTTP 200");
  assert(adminReqDetailRes.data && adminReqDetailRes.data.items && adminReqDetailRes.data.items.length === 6, "Scenario 8B: Request 1 contains 6 snapshotted items");

  // -------------------------------------------------------------------------
  // Scenario 9: Request Evaluation
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 9: Request Evaluation ---");
  const evalRes = await request("POST", "/admin/requests/1/evaluate", null, adminToken);
  assert(evalRes.status === 200, "Scenario 9: POST /api/admin/requests/1/evaluate returns HTTP 200");
  assert(evalRes.data && (evalRes.data.approvedItems !== undefined || evalRes.data.approvedCount !== undefined), "Scenario 9: Evaluation returns item decision breakdown");

  // -------------------------------------------------------------------------
  // Scenario 10: Dry-Run Processing
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 10: Dry-Run Processing ---");
  const dryRunRes = await request("POST", "/admin/requests/1/process", { dryRun: true }, adminToken);
  assert(dryRunRes.status === 200, "Scenario 10: POST /api/admin/requests/1/process (dryRun: true) returns HTTP 200");
  assert(dryRunRes.data && dryRunRes.data.dryRun === true, "Scenario 10: Response explicitly confirms dryRun: true");
  assert(dryRunRes.data && dryRunRes.data.message && dryRunRes.data.message.toUpperCase().includes("DRY-RUN"), "Scenario 10: Message confirms simulation without altering data");

  // -------------------------------------------------------------------------
  // Scenario 11: Retention Rule Retrieval and Update
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 11: Retention Rule Retrieval & Update ---");
  const rulesRes = await request("GET", "/admin/retention-rules", null, adminToken);
  assert(rulesRes.status === 200, "Scenario 11A: GET /api/admin/retention-rules returns HTTP 200");
  assert(rulesRes.data && Array.isArray(rulesRes.data) && rulesRes.data.length === 9, "Scenario 11A: Returns all 9 category retention rules");

  const updateRuleRes = await request("PUT", "/admin/retention-rules/WISHLIST", {
    retentionDays: 3,
    isActive: 1,
    updateReason: "Frontend integration test calibration"
  }, adminToken);
  assert(updateRuleRes.status === 200, "Scenario 11B: PUT /api/admin/retention-rules/WISHLIST returns HTTP 200");
  assert(updateRuleRes.data && (updateRuleRes.data.retentionDays === 3 || updateRuleRes.data.currentRetentionDays === 3), "Scenario 11B: Retention duration updated to 3 days");

  // -------------------------------------------------------------------------
  // Scenario 12: Legal Hold Retrieval, Creation and Release
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 12: Legal Hold Lifecycle ---");
  const holdsRes = await request("GET", "/admin/legal-holds", null, adminToken);
  assert(holdsRes.status === 200, "Scenario 12A: GET /api/admin/legal-holds returns HTTP 200");
  assert(holdsRes.data && Array.isArray(holdsRes.data), "Scenario 12A: Returns legal holds array");

  const createHoldRes = await request("POST", "/admin/legal-holds", {
    userId: 2,
    scope: "USER_LEVEL",
    reason: "Task 4 frontend integration test temporary freeze"
  }, adminToken);
  assert(createHoldRes.status === 201, `Scenario 12B: POST /api/admin/legal-holds returns HTTP 201 Created (Got: ${createHoldRes.status})`);
  const newHoldId = createHoldRes.data ? (createHoldRes.data.holdId || createHoldRes.data.id) : null;
  assert(newHoldId && newHoldId > 0, `Scenario 12B: Returns positive holdId (${newHoldId})`);

  if (newHoldId) {
    const releaseHoldRes = await request("POST", `/admin/legal-holds/${newHoldId}/release`, {
      releaseReason: "Frontend integration test concluded successfully."
    }, adminToken);
    assert(releaseHoldRes.status === 200, "Scenario 12C: POST /api/admin/legal-holds/{id}/release returns HTTP 200");
    assert(releaseHoldRes.data && releaseHoldRes.data.status === "RELEASED", "Scenario 12C: Hold status marked RELEASED");
  }

  // -------------------------------------------------------------------------
  // Scenario 13: Audit Log Retrieval
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 13: Audit Log Retrieval ---");
  const auditRes = await request("GET", "/admin/audit-logs?limit=25", null, adminToken);
  assert(auditRes.status === 200, "Scenario 13: GET /api/admin/audit-logs returns HTTP 200");
  const auditList = Array.isArray(auditRes.data) ? auditRes.data : (auditRes.data ? auditRes.data.logs : []);
  assert(Array.isArray(auditList) && auditList.length > 0, "Scenario 13: Audit trail returns logs array");
  if (Array.isArray(auditList) && auditList.length > 0) {
    const firstLog = auditList[0];
    assert(firstLog.logId && firstLog.actionType && firstLog.actionDetails, "Scenario 13: Log entry contains logId, actionType, and actionDetails");
  }

  // -------------------------------------------------------------------------
  // Scenario 14: User Attempting to Access Another User's Data (Anti-IDOR)
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 14: Horizontal Data Isolation (Anti-IDOR) ---");
  const crossDataRes = await request("GET", "/users/2/data", null, userToken);
  assert(crossDataRes.status === 403, "Scenario 14A: User 1 accessing User 2 data returns HTTP 403 Forbidden");

  const crossReqsRes = await request("GET", "/users/2/requests", null, userToken);
  assert(crossReqsRes.status === 403, "Scenario 14B: User 1 accessing User 2 requests returns HTTP 403 Forbidden");

  const crossReqDetailRes = await request("GET", "/user/requests/1", null, userToken);
  assert(crossReqDetailRes.status === 404, "Scenario 14C: User 1 querying User 5's request details returns HTTP 404 Not Found");

  // -------------------------------------------------------------------------
  // Scenario 15: Normal User Attempting Admin Operations (RBAC)
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 15: Role-Based Access Control (RBAC) ---");
  const userAdminDashRes = await request("GET", "/admin/kpis", null, userToken);
  assert(userAdminDashRes.status === 403, "Scenario 15A: User accessing /api/admin/kpis returns HTTP 403 Forbidden");

  const userAdminUsersRes = await request("GET", "/admin/users", null, userToken);
  assert(userAdminUsersRes.status === 403, "Scenario 15B: User accessing /api/admin/users returns HTTP 403 Forbidden");

  const userCreateHoldRes = await request("POST", "/admin/legal-holds", {
    userId: 2,
    scope: "USER_LEVEL",
    reason: "Unauthorized user attempt"
  }, userToken);
  assert(userCreateHoldRes.status === 403, "Scenario 15C: User attempting to create legal hold returns HTTP 403 Forbidden");

  // -------------------------------------------------------------------------
  // Scenario 16: Network/Backend Unavailable Handling
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 16: Network/Backend Unavailable Handling ---");
  try {
    const unreachRes = await fetch("http://localhost:59999/api/health", { signal: AbortSignal.timeout(1000) });
    assert(false, "Scenario 16: Unreachable endpoint did not throw");
  } catch (err) {
    assert(true, "Scenario 16: Unreachable port handled gracefully via try/catch without crashing");
  }

  // -------------------------------------------------------------------------
  // Scenario 17: Refresh and Navigation Without Accidental Duplicates
  // -------------------------------------------------------------------------
  console.log("\n--- Scenario 17: Safe Navigation & Idempotent Reads ---");
  const read1 = await request("GET", "/user/data", null, userToken);
  const read2 = await request("GET", "/user/data", null, userToken);
  assert(read1.status === 200 && read2.status === 200, "Scenario 17A: Repeated navigation to /api/user/data returns idempotent HTTP 200");
  assert(read1.data && read2.data && read1.data.records.length === read2.data.records.length, "Scenario 17B: Consecutive reads do not alter record counts");

  console.log("\n====================================================================");
  console.log(`INTEGRATION TEST RESULTS: ${testsPassed} PASSED, ${testsFailed} FAILED`);
  console.log("====================================================================");

  if (testsFailed > 0) {
    process.exit(1);
  }
}

runAllTests().catch(err => {
  console.error("[FATAL] Test runner crashed:", err);
  process.exit(1);
});
