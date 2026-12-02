/**
 * AURORA LEDGER — User Portal Navigation Cleanup, Admin Inspection Read-Only Mode & Admin Panel Polish
 * Comprehensive Automated Verification Suite
 */
const fs = require('fs');
const path = require('path');
const assert = require('assert');

console.log('====================================================================');
console.log('  AURORA LEDGER — INSPECTION READ-ONLY & NAVIGATION SUITE');
console.log('====================================================================\n');

let passCount = 0;
let failCount = 0;

function test(description, fn) {
  try {
    fn();
    console.log(`[PASS] ${description}`);
    passCount++;
  } catch (err) {
    console.error(`[FAIL] ${description} -> ${err.message}`);
    failCount++;
  }
}

const FRONTEND_DIR = path.resolve(__dirname, '..');
const userHtmlPath = path.join(FRONTEND_DIR, 'user-portal/index.html');
const userJsPath = path.join(FRONTEND_DIR, 'user-portal/user-portal.js');
const userCssPath = path.join(FRONTEND_DIR, 'user-portal/user-portal.css');
const adminHtmlPath = path.join(FRONTEND_DIR, 'admin-panel/index.html');
const adminJsPath = path.join(FRONTEND_DIR, 'admin-panel/admin-panel.js');
const apiJsPath = path.join(FRONTEND_DIR, 'shared/api.js');
const mockDataJsPath = path.join(FRONTEND_DIR, 'shared/mock-data.js');

const userHtml = fs.readFileSync(userHtmlPath, 'utf8');
const userJs = fs.readFileSync(userJsPath, 'utf8');
const userCss = fs.readFileSync(userCssPath, 'utf8');
const adminHtml = fs.readFileSync(adminHtmlPath, 'utf8');
const adminJs = fs.readFileSync(adminJsPath, 'utf8');
const apiJs = fs.readFileSync(apiJsPath, 'utf8');
const mockDataJs = fs.readFileSync(mockDataJsPath, 'utf8');

// --- 1. User Portal Navigation Cleanup Verification ---
console.log('--- 1. User Portal Navigation Cleanup Verification ---');
test('User Portal index.html does not contain Admin Panel navigation button', () => {
  assert(!userHtml.includes('href="../admin-panel/index.html"'), 'Admin Panel button still found in User Portal HTML');
  assert(!userHtml.includes('Admin Panel &rarr;'), 'Admin Panel text found in User Portal HTML');
});

test('User Portal index.html preserves Sign Out button and Persona badge', () => {
  assert(userHtml.includes('handleLogout()'), 'Sign Out button missing in User Portal HTML');
  assert(userHtml.includes('id="activePersonaBadge"'), 'Active Persona Badge missing in User Portal HTML');
  assert(userHtml.includes('window.AuroraTheme.toggleTheme()'), 'Eclipse Orb theme toggle missing in User Portal HTML');
});

// --- 2. Admin Panel User Portal Navigation Button & Dynamic Labeling ---
console.log('\n--- 2. Admin Panel User Portal Navigation Button ---');
test('Admin Panel retains userPortalNavBtn in sidebar footer', () => {
  assert(adminHtml.includes('id="userPortalNavBtn"'), 'userPortalNavBtn missing from Admin Panel HTML');
  assert(adminHtml.includes('handleNavToUserPortal(event)'), 'handleNavToUserPortal handler missing from Admin Panel HTML');
  assert(adminHtml.includes('id="userPortalNavBtnLabel"'), 'userPortalNavBtnLabel element missing from Admin Panel HTML');
});

test('Admin Panel exports openInspectedUserPortal and updateUserPortalNavButton', () => {
  assert(adminJs.includes('window.openInspectedUserPortal = openInspectedUserPortal'), 'Missing openInspectedUserPortal export');
  assert(adminJs.includes('window.updateUserPortalNavButton = updateUserPortalNavButton'), 'Missing updateUserPortalNavButton export');
});

test('Admin Panel updates navigation label dynamically to User Portal — Inspecting [User Name]', () => {
  assert(adminJs.includes('User Portal — Inspecting ${displayName}'), 'Missing dynamic label format');
  assert(adminJs.includes('sessionStorage.setItem("aurora_inspect_user_id"'), 'Missing session storage inspection tracking');
});

test('Admin Panel handleNavToUserPortal prevents navigation and alerts if no user is selected', () => {
  assert(adminJs.includes('Please select a specific user from Compliance Studio or the Users Directory first'), 'Missing unselected user warning guard');
});

// --- 3. Strict Read-Only Admin Inspection Mode Verification ---
console.log('\n--- 3. Strict Read-Only Admin Inspection Mode Verification ---');
test('User Portal defines isInspectionMode and restricts strictly to ADMIN role', () => {
  assert(userJs.includes('let isInspectionMode = false'), 'Missing isInspectionMode flag');
  assert(userJs.includes('authenticatedUser.role === "ADMIN"'), 'Inspection mode not restricted to ADMIN role');
});

test('Normal user session explicitly disables inspection mode and purges inspection storage (Anti-IDOR)', () => {
  assert(userJs.includes('isInspectionMode = false;'), 'Missing normal user inspection mode reset');
  assert(userJs.includes('sessionStorage.removeItem("aurora_inspect_user_id");'), 'Missing session storage purge for normal users');
});

test('Inspection banner prominently displays ADMINISTRATOR INSPECTION MODE and READ ONLY notice', () => {
  assert(userJs.includes('ADMINISTRATOR INSPECTION MODE'), 'Missing ADMINISTRATOR INSPECTION MODE header');
  assert(userJs.includes('READ ONLY'), 'Missing READ ONLY warning');
  assert(userJs.includes('inspectedUser.name'), 'Inspected user name missing from banner');
  assert(userJs.includes('inspectedUser.id'), 'Inspected user ID missing from banner');
  assert(userJs.includes('Return to Admin Panel'), 'Missing Return to Admin Panel link in banner');
});

test('User Portal disables erasure submission button during inspection mode', () => {
  assert(userJs.includes('Inspection Mode (Read-Only)'), 'Submission button does not display Read-Only label');
  assert(userJs.includes('submitBtn.disabled = true;'), 'Submission button not disabled during inspection');
});

test('User Portal openRequestModal() and handleRequestSubmission() reject actions in inspection mode', () => {
  assert(userJs.includes('if (isInspectionMode) {') && userJs.includes('Administrative inspection mode is read-only. Deletion requests cannot be filed on behalf of the inspected user.'), 'openRequestModal does not block inspection mode');
});

test('User Portal openResetConfirmModal() blocks database reset during inspection mode', () => {
  assert(userJs.includes('if (isInspectionMode) {') && userJs.includes('Database resets must be performed from the Admin Panel.'), 'openResetConfirmModal does not block inspection mode');
});

// --- 4. Backend & API Read-Only Enforcement Verification ---
console.log('\n--- 4. Backend & API Read-Only Enforcement Verification ---');
test('AuroraAPI submitDeletionRequest rejects admin requests with read-only error', () => {
  assert(apiJs.includes('activeCaller.role === "ADMIN"') && apiJs.includes('Administrator inspection sessions are strictly READ-ONLY'), 'AuroraAPI does not reject admin erasure submission');
});

test('AuroraComplianceEngine submitDeletionRequest blocks admin callers in mock mode', () => {
  assert(mockDataJs.includes('activeUser.role === "ADMIN"') && mockDataJs.includes('Administrator inspection sessions are strictly READ-ONLY'), 'Mock compliance engine does not reject admin erasure submission');
});

test('UserPortalHandler.java rejects admin deletion requests on /api/requests with 403 Forbidden', () => {
  const javaHandlerPath = path.join(FRONTEND_DIR, '../backend/src/com/aurora/ledger/http/handler/UserPortalHandler.java');
  const javaSrc = fs.readFileSync(javaHandlerPath, 'utf8');
  assert(javaSrc.includes('caller.isAdmin()'), 'Missing caller.isAdmin check in UserPortalHandler');
  assert(javaSrc.includes('Administrator inspection sessions are strictly READ-ONLY'), 'Missing read-only explanation in UserPortalHandler');
  assert(javaSrc.includes('AuthMiddleware.sendForbidden'), 'Missing 403 Forbidden send in UserPortalHandler');
});

// --- 5. CSS Tokens & Theme Compatibility Verification ---
console.log('\n--- 5. CSS Tokens & Theme Compatibility Verification ---');
test('user-portal.css defines .admin-inspection-banner with subtle gradient and hairline border', () => {
  assert(userCss.includes('.admin-inspection-banner'), 'Missing .admin-inspection-banner CSS class');
  assert(userCss.includes('border-left: 3px solid var(--brand-primary)'), 'Missing border-left accent on inspection banner');
});

test('user-portal.css defines [data-theme="dark"] rules for .admin-inspection-banner', () => {
  assert(userCss.includes('[data-theme="dark"] .admin-inspection-banner'), 'Missing dark theme override for inspection banner');
});

console.log('\n====================================================================');
console.log(`TOTAL TESTS: ${passCount + failCount} | PASSED: ${passCount} | FAILED: ${failCount}`);
console.log('====================================================================');

if (failCount > 0) {
  process.exit(1);
}
