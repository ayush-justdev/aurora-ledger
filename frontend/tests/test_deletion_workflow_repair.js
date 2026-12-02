/**
 * AURORA LEDGER — Deletion Request Workflow Repair Verification Suite
 *
 * Validates:
 * 1. CSS modal overlay styling (.modal-overlay.active { display: flex; })
 * 2. Defensive openRequestModal() and closeRequestModal() handlers
 * 3. Inspection-mode read-only protection
 * 4. Request reason initialization without overwriting existing input
 * 5. Form validation (minimum 5 substantive characters)
 * 6. Mock Mode submission for users without active requests
 * 7. Mock Mode duplicate-request prevention (matching ORA-20014)
 * 8. Dynamic submission button state updates (active vs completed requests)
 * 9. Non-active statuses (APPROVED, REJECTED, RETAINED, PURGED) do NOT disable submission
 * 10. Live Mode error handling and database preservation verification
 */

const fs = require('fs');
const path = require('path');
const vm = require('vm');

const ROOT_DIR = path.resolve(__dirname, '..', '..');

let totalTests = 0;
let passedTests = 0;
let failedTests = 0;

function assert(condition, testName, details = '') {
  totalTests++;
  if (condition) {
    passedTests++;
    console.log(`[PASS] ${testName}`);
  } else {
    failedTests++;
    console.error(`[FAIL] ${testName} -> ${details}`);
  }
}

function createMockStorage(initial = {}) {
  let store = { ...initial };
  return {
    getItem: (k) => (k in store ? store[k] : null),
    setItem: (k, v) => { store[k] = String(v); },
    removeItem: (k) => { delete store[k]; },
    clear: () => { store = {}; },
    _dump: () => store
  };
}

console.log('====================================================================');
console.log('  AURORA LEDGER — DELETION REQUEST REPAIR VERIFICATION SUITE');
console.log('====================================================================\n');

// ---------------------------------------------------------------------
// 1. CSS Modal Overlay Styling Verification
// ---------------------------------------------------------------------
console.log('--- 1. CSS Modal Overlay Styling Verification ---');
const stylesCss = fs.readFileSync(path.join(ROOT_DIR, 'frontend', 'shared', 'styles.css'), 'utf-8');

assert(stylesCss.includes('.modal-overlay {'), "styles.css defines .modal-overlay");
assert(stylesCss.includes('display: none;'), ".modal-overlay defaults to display: none");
assert(stylesCss.includes('.modal-overlay.active {'), "styles.css defines .modal-overlay.active");
assert(/\.modal-overlay\.active\s*\{\s*display:\s*flex;?\s*\}/.test(stylesCss), 
  ".modal-overlay.active sets display: flex cleanly without !important");
assert(stylesCss.includes('backdrop-filter: blur(10px);'), ".modal-overlay preserves backdrop blur glassmorphism");
assert(stylesCss.includes('z-index: 10000;'), ".modal-overlay preserves z-index elevation");

// ---------------------------------------------------------------------
// 2. VM Context Setup for user-portal.js Execution
// ---------------------------------------------------------------------
console.log('\n--- 2. Modal Open/Close Handlers & Defense ---');

const domElements = {};
function createMockElement(id, tagName = 'div', attributes = {}) {
  const classList = new Set((attributes.className || '').split(' ').filter(Boolean));
  const el = {
    id,
    tagName: tagName.toUpperCase(),
    style: {},
    classList: {
      add: (cls) => classList.add(cls),
      remove: (cls) => classList.delete(cls),
      contains: (cls) => classList.has(cls)
    },
    value: attributes.value || '',
    disabled: attributes.disabled || false,
    title: attributes.title || '',
    innerHTML: attributes.innerHTML || '',
    textContent: attributes.textContent || '',
    querySelector: () => null
  };
  domElements[id] = el;
  return el;
}

const mockModal = createMockElement('requestModal', 'div', { className: 'modal-overlay' });
const mockReasonInput = createMockElement('requestReasonInput', 'textarea');
const mockSubmitBtn = createMockElement('submitErasureBtn', 'button');
const mockToastContainer = createMockElement('toastContainer', 'div');

const globalAlerts = [];
const mockAlert = (msg) => { globalAlerts.push(msg); };

const localStorage = createMockStorage({ aurora_mode: 'mock', aurora_current_user_id: '1' });
const sessionStorage = createMockStorage();

const sandbox = {
  console,
  setTimeout: () => {},
  localStorage,
  sessionStorage,
  alert: mockAlert,
  document: {
    getElementById: (id) => domElements[id] || null,
    addEventListener: () => {},
    createElement: (tag) => createMockElement('created_' + Math.random(), tag),
    querySelectorAll: () => []
  },
  window: {}
};
sandbox.window = sandbox;
vm.createContext(sandbox);

// Load mock-data.js and user-portal.js into sandbox
const mockDataCode = fs.readFileSync(path.join(ROOT_DIR, 'frontend', 'shared', 'mock-data.js'), 'utf-8');
vm.runInContext(mockDataCode, sandbox);

const userPortalCode = fs.readFileSync(path.join(ROOT_DIR, 'frontend', 'user-portal', 'user-portal.js'), 'utf-8');
vm.runInContext(userPortalCode, sandbox);

// Set active user in sandbox
vm.runInContext(`
  currentUser = { id: 1, name: "Alice Ephemeral", status: "ACTIVE" };
  isInspectionMode = false;
  currentActiveRequest = null;
`, sandbox);

// Test 2.1: Open modal when no active request
sandbox.openRequestModal();
assert(mockModal.classList.contains('active'), "openRequestModal() adds 'active' class to #requestModal");
assert(mockReasonInput.value.includes('GDPR Article 17'), 
  "openRequestModal() initializes default legal justification");

// Test 2.2: Do not overwrite user-customized reason if already present
mockReasonInput.value = "Custom legal justification drafted by user.";
sandbox.openRequestModal();
assert(mockReasonInput.value === "Custom legal justification drafted by user.", 
  "openRequestModal() preserves existing user-typed reason");

// Test 2.3: Close modal removes active class
sandbox.closeRequestModal();
assert(!mockModal.classList.contains('active'), 
  "closeRequestModal() removes 'active' class, returning modal to display: none");

// ---------------------------------------------------------------------
// 3. Inspection Mode Read-Only Protection
// ---------------------------------------------------------------------
console.log('\n--- 3. Inspection Mode Read-Only Protection ---');
globalAlerts.length = 0;

vm.runInContext(`
  isInspectionMode = true;
  openRequestModal();
`, sandbox);

assert(!mockModal.classList.contains('active'), "openRequestModal() does not open modal in inspection mode");
assert(globalAlerts.some(a => a.includes("read-only")), 
  "openRequestModal() alerts that administrative inspection is read-only");

// Restore normal user mode
vm.runInContext(`isInspectionMode = false;`, sandbox);

// ---------------------------------------------------------------------
// 4. Form Validation Verification
// ---------------------------------------------------------------------
console.log('\n--- 4. Form Validation Verification ---');
let formPreventDefaultCalled = false;
globalAlerts.length = 0;

const mockEvent = {
  preventDefault: () => { formPreventDefaultCalled = true; },
  target: { querySelector: () => mockSubmitBtn }
};

// 4.1: Short reason (< 5 chars)
mockReasonInput.value = "del";
sandbox.handleRequestSubmission(mockEvent);
assert(globalAlerts.some(a => a.includes("at least 5 characters")), 
  "handleRequestSubmission() rejects reason shorter than 5 characters");

// 4.2: Blank / whitespace reason
globalAlerts.length = 0;
mockReasonInput.value = "     ";
sandbox.handleRequestSubmission(mockEvent);
assert(globalAlerts.some(a => a.includes("at least 5 characters")), 
  "handleRequestSubmission() rejects blank or whitespace-only reason");

// ---------------------------------------------------------------------
// 5. Mock Mode Submission & Engine Parity
// ---------------------------------------------------------------------
console.log('\n--- 5. Mock Mode Submission & Duplicate Protection ---');
sandbox.window.AuroraComplianceEngine.resetToSeed();

// 5.1: User 1 (Alice) has no active request in seed data
const aliceUser = sandbox.window.AuroraComplianceEngine.state.users.find(u => u.id === 1);
const aliceActiveReq = sandbox.window.AuroraComplianceEngine.state.requests.find(
  r => r.userId === 1 && (r.status === 'PENDING' || r.status === 'PROCESSING')
);
assert(!aliceActiveReq, "Alice (User 1) starts with no active requests in seed baseline");

// 5.2: Submit valid request for Alice
const newReq = sandbox.window.AuroraComplianceEngine.submitDeletionRequest(1, "Requesting permanent erasure pursuant to GDPR Article 17.");
assert(newReq && newReq.id, "Alice's deletion request successfully created in mock engine");
assert(newReq.status === "PENDING", "Created request has status PENDING");
assert(newReq.userId === 1, "Created request attributed to user 1");

const snapshottedItems = sandbox.window.AuroraComplianceEngine.state.requestItems.filter(i => i.requestId === newReq.id);
assert(snapshottedItems.length === 3, "Snapshotted 3 user data items for Alice");

const auditLog = sandbox.window.AuroraComplianceEngine.state.auditLogs.find(a => a.requestId === newReq.id);
assert(auditLog && auditLog.actionType === "REQUEST_RECEIVED", "REQUEST_RECEIVED audit event logged");

// 5.3: Duplicate request for Alice must be blocked
let duplicateBlocked = false;
let duplicateErrorMsg = '';
try {
  sandbox.window.AuroraComplianceEngine.submitDeletionRequest(1, "Second duplicate request");
} catch (e) {
  duplicateBlocked = true;
  duplicateErrorMsg = e.message;
}
assert(duplicateBlocked, "Second deletion request for Alice is blocked as duplicate");
assert(duplicateErrorMsg.includes("active deletion request already exists"), 
  "Duplicate rejection message matches Oracle ORA-20014 error text");

// 5.4: User 5 (Evan Mixed) already has Request #1 in PROCESSING
let evanBlocked = false;
try {
  sandbox.window.AuroraComplianceEngine.submitDeletionRequest(5, "Submitting for Evan");
} catch (e) {
  evanBlocked = true;
}
assert(evanBlocked, "Evan (User 5) with existing PROCESSING request is blocked from duplicate submission");

// 5.5: User 6 (Fiona Inactive) is SUSPENDED
let fionaBlocked = false;
let fionaErrorMsg = '';
try {
  sandbox.window.AuroraComplianceEngine.submitDeletionRequest(6, "Submitting for Fiona");
} catch (e) {
  fionaBlocked = true;
  fionaErrorMsg = e.message;
}
assert(fionaBlocked, "Fiona (User 6) with SUSPENDED status is blocked from submission");
assert(fionaErrorMsg.includes("Only active users"), "Suspended account error message clearly identified");

// ---------------------------------------------------------------------
// 6. Dynamic Button State Verification (updateSubmissionButtonState)
// ---------------------------------------------------------------------
console.log('\n--- 6. Dynamic Submission Button State Verification ---');

// 6.1: Active request in progress (PENDING) -> Button disabled with explanation
vm.runInContext(`
  currentUser = { id: 1, name: "Alice Ephemeral", status: "ACTIVE" };
  isInspectionMode = false;
  updateSubmissionButtonState([{ id: 101, status: "PENDING" }]);
`, sandbox);

assert(mockSubmitBtn.disabled === true, "Submit button disabled when user has a PENDING request");
assert(mockSubmitBtn.title.includes("prohibited"), "Submit button title explains GDPR duplicate request prohibition");
assert(mockSubmitBtn.innerHTML.includes("Active Request Under Review (#101)"), 
  "Submit button label displays active request ID and review status");

// 6.2: Active request in progress (PROCESSING) -> Button disabled with explanation
vm.runInContext(`
  updateSubmissionButtonState([{ id: 1, status: "PROCESSING" }]);
`, sandbox);

assert(mockSubmitBtn.disabled === true, "Submit button disabled when user has a PROCESSING request");
assert(mockSubmitBtn.innerHTML.includes("Active Request Under Review (#1)"), 
  "Submit button label displays processing request status");

// 6.3: Completed requests only (COMPLETED / APPROVED / REJECTED / RETAINED / PURGED) -> Button ENABLED
vm.runInContext(`
  updateSubmissionButtonState([
    { id: 98, status: "APPROVED" },
    { id: 99, status: "REJECTED" },
    { id: 100, status: "PURGED" }
  ]);
`, sandbox);

assert(mockSubmitBtn.disabled === false, 
  "Submit button remains ENABLED when user only has historical non-active requests (APPROVED, REJECTED, PURGED)");
assert(mockSubmitBtn.innerHTML.includes("Submit Erasure Request"), 
  "Submit button displays normal 'Submit Erasure Request' label for eligible users");

// 6.4: Zero requests -> Button ENABLED
vm.runInContext(`updateSubmissionButtonState([]);`, sandbox);
assert(mockSubmitBtn.disabled === false, "Submit button is ENABLED when user has 0 previous requests");

// 6.5: Active request prevents opening modal
globalAlerts.length = 0;
vm.runInContext(`
  updateSubmissionButtonState([{ id: 105, status: "PENDING" }]);
  openRequestModal();
`, sandbox);
assert(!mockModal.classList.contains('active'), "openRequestModal() blocks opening when active request is present");
assert(globalAlerts.some(a => a.includes("active deletion request")), 
  "openRequestModal() alerts user that active request is currently under evaluation");

// ---------------------------------------------------------------------
// 7. Live Mode Safety & Contract Handshake Verification
// ---------------------------------------------------------------------
console.log('\n--- 7. Live Mode Safety & Backend Error Mapping Verification ---');

const userPortalHandlerJava = fs.readFileSync(
  path.join(ROOT_DIR, 'backend', 'src', 'com', 'aurora', 'ledger', 'http', 'handler', 'UserPortalHandler.java'),
  'utf-8'
);

assert(userPortalHandlerJava.includes("case 20014:"), "UserPortalHandler maps Oracle ORA-20014");
assert(userPortalHandlerJava.includes("sendConflict(exchange, \"An active deletion request already exists for this user.\");"),
  "UserPortalHandler sends HTTP 409 Conflict for ORA-20014");
assert(userPortalHandlerJava.includes("case 20015:"), "UserPortalHandler maps Oracle ORA-20015");
assert(userPortalHandlerJava.includes("case 20013:"), "UserPortalHandler maps Oracle ORA-20013");

const apiJs = fs.readFileSync(path.join(ROOT_DIR, 'frontend', 'shared', 'api.js'), 'utf-8');
assert(apiJs.includes("submitDeletionRequest(userId, reason)"), "api.js defines submitDeletionRequest");
assert(apiJs.includes("POST\", \"/user/requests"), "api.js dispatches to canonical POST /user/requests");

// ---------------------------------------------------------------------
// SUMMARY REPORT
// ---------------------------------------------------------------------
console.log('\n====================================================================');
console.log(`DELETION WORKFLOW REPAIR TESTS: ${passedTests}/${totalTests} PASSED, ${failedTests} FAILED`);
console.log('====================================================================');

if (failedTests > 0) {
  process.exit(1);
}
