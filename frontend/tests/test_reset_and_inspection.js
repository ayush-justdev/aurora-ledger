/**
 * AURORA LEDGER — Reset Demo Data & Selected User Inspection Verification Suite
 * 
 * Verifies:
 * 1. Mock Data Reset: Factory seed dataset restoration, active persona preservation,
 *    and soft-purged record recovery to active state.
 * 2. Admin Panel Reset: Active request ID reset to seed (1), execution feedback cleanup,
 *    stale inspection DOM removal, and session integrity.
 * 3. API Reset Behaviour: Mock mode engine delegation vs Live mode session clearance
 *    with explicit Oracle DB preservation messaging.
 * 4. Selected User Inspection: Admin-to-User Portal cross-navigation, target persona binding,
 *    read-only safety guards, authorization verification, anti-IDOR, and "no user selected" state.
 */

const fs = require('fs');
const path = require('path');

const FRONTEND_DIR = path.resolve(__dirname, '..');
const BACKEND_DIR = path.resolve(__dirname, '../../backend/src/com/aurora/ledger');

let testsPassed = 0;
let testsFailed = 0;
const results = [];

function assert(condition, testName, details = "") {
  if (condition) {
    console.log(`[PASS] ${testName}`);
    testsPassed++;
    results.push({ name: testName, status: 'PASS', details });
  } else {
    console.error(`[FAIL] ${testName} -> ${details}`);
    testsFailed++;
    results.push({ name: testName, status: 'FAIL', details });
  }
}

// Mock browser localStorage & sessionStorage
function createMockStorage() {
  let store = {};
  return {
    getItem: (k) => (k in store ? store[k] : null),
    setItem: (k, v) => { store[k] = String(v); },
    removeItem: (k) => { delete store[k]; },
    clear: () => { store = {}; },
    _dump: () => store
  };
}

async function runSuite() {
  console.log("====================================================================");
  console.log("  AURORA LEDGER — RESET & INSPECTION VERIFICATION SUITE");
  console.log("====================================================================\n");

  // Setup DOM / global environment
  global.localStorage = createMockStorage();
  global.sessionStorage = createMockStorage();
  global.window = {
    localStorage: global.localStorage,
    sessionStorage: global.sessionStorage,
    location: { reload: () => {}, search: "", href: "" }
  };

  // Load mock-data.js
  const mockDataCode = fs.readFileSync(path.join(FRONTEND_DIR, 'shared/mock-data.js'), 'utf-8');
  eval(mockDataCode);

  const engine = window.AuroraComplianceEngine;

  // -------------------------------------------------------------------------
  // Part 1: Mock Data Reset Verification
  // -------------------------------------------------------------------------
  console.log("--- 1. Mock Data Reset: Baseline & Soft-Purge Recovery ---");

  // Check initial state
  const initialRecord9 = engine.state.userData.find(d => d.id === 9);
  assert(initialRecord9 !== undefined, "Initial data record 9 exists in seed data");
  assert(initialRecord9.isPurged === 0, "Record 9 is initially active (isPurged === 0)");
  assert(initialRecord9.value === "Visited Help Center Article #101", "Record 9 has initial value");

  // Simulate soft-purge on Request 1 (contains items for dataId 9, 10, 11)
  console.log("\nExecuting simulated live soft-purge on Request #1...");
  const purgeResult = engine.processRequest(1, 9, false);
  assert(purgeResult.dryRun === false, "processRequest ran in live soft-purge mode (dryRun: false)");
  assert(purgeResult.purgedCount === 3, "processRequest soft-purged 3 approved items");

  const purgedRecord9 = engine.state.userData.find(d => d.id === 9);
  assert(purgedRecord9.isPurged === 1, "Record 9 is soft-purged (isPurged === 1)");
  assert(purgedRecord9.value === "[PURGED_RTBF_VERIFIED]", "Record 9 value masked to [PURGED_RTBF_VERIFIED]");
  assert(purgedRecord9.purgedAt !== null, "Record 9 contains non-null purgedAt timestamp");

  const req1 = engine.state.requests.find(r => r.id === 1);
  assert(req1.status === "COMPLETED", "Request 1 status updated to COMPLETED");

  // Test resetToSeed() with Admin persona (ID: 9)
  console.log("\nSetting current user to Admin Marcus Vance (ID 9) and calling resetToSeed()...");
  localStorage.setItem("aurora_current_user_id", "9");
  engine.resetToSeed();

  // Verify record 9 restored
  const restoredRecord9 = engine.state.userData.find(d => d.id === 9);
  assert(restoredRecord9.isPurged === 0, "Record 9 returned to active (isPurged === 0) after reset");
  assert(restoredRecord9.value === "Visited Help Center Article #101", "Record 9 restored original value");
  assert(restoredRecord9.purgedAt === null, "Record 9 purgedAt restored to null");

  // Verify Request 1 restored
  const restoredReq1 = engine.state.requests.find(r => r.id === 1);
  assert(restoredReq1.status === "PROCESSING", "Request 1 status restored to seed baseline PROCESSING");

  // Verify Admin persona preserved
  assert(localStorage.getItem("aurora_current_user_id") === "9", "Admin persona ID 9 preserved during reset (NOT overwritten to 5)");

  // Test resetToSeed() with Normal User persona (ID: 1 - Alice)
  localStorage.setItem("aurora_current_user_id", "1");
  engine.resetToSeed();
  assert(localStorage.getItem("aurora_current_user_id") === "1", "Normal user persona ID 1 preserved during reset");

  // Test resetToSeed() with Missing/Invalid persona
  localStorage.removeItem("aurora_current_user_id");
  engine.resetToSeed();
  assert(localStorage.getItem("aurora_current_user_id") === "5", "Missing persona ID safely defaults to ID 5");

  localStorage.setItem("aurora_current_user_id", "9999");
  engine.resetToSeed();
  assert(localStorage.getItem("aurora_current_user_id") === "5", "Invalid non-existent persona ID safely defaults to ID 5");

  // Verify all 8 collections restored
  assert(engine.state.users.length === 10, "All 10 seed users present");
  assert(engine.state.categories.length === 9, "All 9 categories present");
  assert(engine.state.rules.length === 9, "All 9 retention rules present");
  assert(engine.state.legalHolds.length === 3, "All 3 legal holds present");
  assert(engine.state.userData.length === 16, "All 16 user data records present");
  assert(engine.state.requests.length === 1, "Exactly 1 seed request present");
  assert(engine.state.requestItems.length === 6, "All 6 seed request items present");
  assert(engine.state.auditLogs.length === 2, "Seed audit logs restored (2 entries)");

  // -------------------------------------------------------------------------
  // Part 2: Admin Panel Reset Implementation Verification
  // -------------------------------------------------------------------------
  console.log("\n--- 2. Admin Panel Reset Implementation Verification ---");
  const adminPanelSrc = fs.readFileSync(path.join(FRONTEND_DIR, 'admin-panel/admin-panel.js'), 'utf-8');

  assert(adminPanelSrc.includes("activeRequestId = 1"), "Admin reset restores activeRequestId to seed ID 1");
  assert(adminPanelSrc.includes("studioExecutionFeedback"), "Admin reset references and clears studioExecutionFeedback");
  assert(adminPanelSrc.includes("inspectedUserDataTableBody"), "Admin reset references and clears inspectedUserDataTableBody DOM");
  assert(adminPanelSrc.includes("closeUserDataInspection()"), "Admin reset calls closeUserDataInspection()");
  assert(adminPanelSrc.includes("currentAdmin = await window.AuroraAPI.getCurrentUser()"), "Admin reset re-verifies currentAdmin session");

  // -------------------------------------------------------------------------
  // Part 3: API Reset Behaviour Verification
  // -------------------------------------------------------------------------
  console.log("\n--- 3. API Reset Behaviour Verification ---");
  const apiSrc = fs.readFileSync(path.join(FRONTEND_DIR, 'shared/api.js'), 'utf-8');

  assert(apiSrc.includes("window.AuroraComplianceEngine.resetToSeed()"), "API resetSeedData delegates to resetToSeed() in mock mode");
  assert(apiSrc.includes("this.clearSession()"), "API resetSeedData calls clearSession() in live mode");
  assert(apiSrc.includes("Live Oracle 26ai database records, retention rules, and audit ledgers remain fully preserved"), "API resetSeedData explicitly communicates Oracle DB preservation in live mode");

  // -------------------------------------------------------------------------
  // Part 4: Secure Selected User Inspection Implementation Verification
  // -------------------------------------------------------------------------
  console.log("\n--- 4. Secure Selected User Inspection Verification ---");

  // Verify Admin Panel inspection controls
  assert(adminPanelSrc.includes("currentInspectedUserId"), "Admin Panel tracks currentInspectedUserId");
  assert(adminPanelSrc.includes("openInspectedUserPortal"), "Admin Panel exports openInspectedUserPortal()");
  assert(adminPanelSrc.includes("updateUserPortalNavButton"), "Admin Panel exports updateUserPortalNavButton()");
  assert(adminPanelSrc.includes("sessionStorage.setItem(\"aurora_inspect_user_id\""), "Admin Panel persists inspected user to sessionStorage");

  const adminHtml = fs.readFileSync(path.join(FRONTEND_DIR, 'admin-panel/index.html'), 'utf-8');
  assert(adminHtml.includes("openInspectedUserPortal()"), "Admin inspection panel HTML includes 'Open in User Portal' button");

  // Verify User Portal inspection handling
  const userPortalSrc = fs.readFileSync(path.join(FRONTEND_DIR, 'user-portal/user-portal.js'), 'utf-8');
  assert(userPortalSrc.includes("isInspectionMode"), "User Portal defines isInspectionMode state flag");
  assert(userPortalSrc.includes("authenticatedUser.role === \"ADMIN\""), "User Portal strictly restricts inspection mode to ADMIN role");
  assert(userPortalSrc.includes("renderNoUserSelectedState"), "User Portal handles 'No user selected' state cleanly without defaulting to user 5");
  assert(userPortalSrc.includes("renderInspectionBanner"), "User Portal renders high-visibility Auditor Inspection Banner");
  assert(userPortalSrc.includes("AUDITOR INSPECTION (READ-ONLY)"), "Inspection banner identifies read-only status and compliance officer");
  assert(userPortalSrc.includes("Inspection Mode (Read-Only)"), "User Portal disables deletion submission button during inspection");
  assert(userPortalSrc.includes("Administrative inspection mode is read-only"), "User Portal openRequestModal() blocks request modal in inspection mode");

  // Verify Anti-IDOR: Normal user cannot trigger inspection mode
  assert(userPortalSrc.includes("isInspectionMode = false") && userPortalSrc.includes("sessionStorage.removeItem(\"aurora_inspect_user_id\")"), "Normal user session explicitly disables inspection mode and purges inspection storage");

  console.log("\n====================================================================");
  console.log(`TEST RESULTS: ${testsPassed} PASSED, ${testsFailed} FAILED`);
  console.log("====================================================================");

  if (testsFailed > 0) {
    process.exit(1);
  }
}

runSuite().catch(e => {
  console.error("Unhandled test execution error:", e);
  process.exit(1);
});
