/**
 * AURORA LEDGER — LEGAL HOLD & RETAINED DATA UI VERIFICATION SUITE
 */
const fs = require('fs');
const path = require('path');
const assert = require('assert');

console.log('====================================================================');
console.log('  AURORA LEDGER — LEGAL HOLD & RETAINED DATA UI VERIFICATION');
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

const htmlPath = path.join(__dirname, '../user-portal/index.html');
const jsPath = path.join(__dirname, '../user-portal/user-portal.js');
const cssPath = path.join(__dirname, '../user-portal/user-portal.css');

const htmlContent = fs.readFileSync(htmlPath, 'utf8');
const jsContent = fs.readFileSync(jsPath, 'utf8');
const cssContent = fs.readFileSync(cssPath, 'utf8');

// --- 1. HTML Modal & Structure Verification ---
console.log('--- 1. HTML Modal & Structure Verification ---');
test('HTML contains #legalHoldDetailsModal with ARIA dialog roles', () => {
  assert(htmlContent.includes('id="legalHoldDetailsModal"'), 'Missing #legalHoldDetailsModal');
  assert(htmlContent.includes('role="dialog"'), 'Missing role="dialog"');
  assert(htmlContent.includes('aria-modal="true"'), 'Missing aria-modal="true"');
  assert(htmlContent.includes('aria-labelledby="legalHoldDetailsTitle"'), 'Missing aria-labelledby');
});

test('HTML modal includes close buttons with accessible labels', () => {
  assert(htmlContent.includes('id="legalHoldDetailsTitle"'), 'Missing title ID');
  assert(htmlContent.includes('id="legalHoldDetailsBody"'), 'Missing body ID');
  assert(htmlContent.includes('onclick="closeLegalHoldDetailsModal()"'), 'Missing close button call');
  assert(htmlContent.includes('aria-label="Close legal hold details"'), 'Missing aria-label on close button');
});

test('HTML contains #activeHoldNoticeContainer container for dynamic banner', () => {
  assert(htmlContent.includes('id="activeHoldNoticeContainer"'), 'Missing #activeHoldNoticeContainer');
});

// --- 2. JavaScript Banner & Logic Verification ---
console.log('\n--- 2. JavaScript Banner & Logic Verification ---');
test('user-portal.js defines renderLegalHoldAdvisory()', () => {
  assert(jsContent.includes('function renderLegalHoldAdvisory'), 'Missing renderLegalHoldAdvisory');
});

test('renderLegalHoldAdvisory() constructs 3 distinct areas: Header, Explanation, and 4-col Detail Grid', () => {
  assert(jsContent.includes('legal-hold-banner-header'), 'Missing banner header');
  assert(jsContent.includes('legal-hold-shield-icon'), 'Missing shield icon');
  assert(jsContent.includes('legal-hold-title'), 'Missing banner title');
  assert(jsContent.includes('Data protected by legal hold'), 'Missing exact title text');
  assert(jsContent.includes('legal-hold-badge'), 'Missing count badge');
  assert(jsContent.includes('legal-hold-explanation'), 'Missing explanation class');
  assert(jsContent.includes('Some of your personal data is temporarily retained'), 'Missing plain explanation text');
  assert(jsContent.includes('legal-hold-detail-grid'), 'Missing 4-col detail grid');
  assert(jsContent.includes('Affected Category'), 'Missing Affected Category column');
  assert(jsContent.includes('Legal Reference'), 'Missing Legal Reference column');
  assert(jsContent.includes('Legal Basis'), 'Missing Legal Basis column');
  assert(jsContent.includes('Hold Identifier'), 'Missing Hold Identifier column');
});

test('user-portal.js defines extractLegalReference helper', () => {
  assert(jsContent.includes('function extractLegalReference'), 'Missing extractLegalReference');
  assert(jsContent.includes('resolveCategoryDisplayName'), 'Missing resolveCategoryDisplayName');
});

// --- 3. Retained Data Table Refinement Verification ---
console.log('\n--- 3. Retained Data Table Refinement Verification ---');
test('loadPersonalDataFootprint renders compact Retained badge and View details trigger', () => {
  assert(jsContent.includes('badge badge-retained'), 'Missing badge-retained class');
  assert(jsContent.includes('table-status-cell'), 'Missing table-status-cell class');
  assert(jsContent.includes('legal-hold-context'), 'Missing legal-hold-context class');
  assert(jsContent.includes('btn-link-details'), 'Missing btn-link-details button');
  assert(jsContent.includes('openLegalHoldDetails'), 'Missing openLegalHoldDetails call in table');
});

test('loadPersonalDataFootprint caches currentFootprintItems for modal lookup', () => {
  assert(jsContent.includes('currentFootprintItems = items'), 'Missing currentFootprintItems assignment');
});

test('user-portal.js implements openLegalHoldDetails and closeLegalHoldDetailsModal', () => {
  assert(jsContent.includes('function openLegalHoldDetails'), 'Missing openLegalHoldDetails');
  assert(jsContent.includes('function closeLegalHoldDetailsModal'), 'Missing closeLegalHoldDetailsModal');
  assert(jsContent.includes('Escape'), 'Missing Escape key handler');
});

// --- 4. CSS Design & Theme Architecture Verification ---
console.log('\n--- 4. CSS Design & Theme Architecture Verification ---');
test('user-portal.css defines .legal-hold-banner with refined border-left accent', () => {
  assert(cssContent.includes('.legal-hold-banner'), 'Missing .legal-hold-banner');
  assert(cssContent.includes('border-left: 3px solid #D97706'), 'Missing warm amber border-left');
});

test('user-portal.css defines .legal-hold-detail-grid with 4-column responsive layout', () => {
  assert(cssContent.includes('.legal-hold-detail-grid'), 'Missing .legal-hold-detail-grid');
  assert(cssContent.includes('grid-template-columns: repeat(4, 1fr)'), 'Missing 4-col repeat grid');
  assert(cssContent.includes('.legal-detail-label'), 'Missing .legal-detail-label');
  assert(cssContent.includes('.legal-detail-value'), 'Missing .legal-detail-value');
});

test('user-portal.css defines retained table indicators and button', () => {
  assert(cssContent.includes('.table-status-cell'), 'Missing .table-status-cell');
  assert(cssContent.includes('.legal-hold-context'), 'Missing .legal-hold-context');
  assert(cssContent.includes('.btn-link-details'), 'Missing .btn-link-details');
});

test('user-portal.css defines modal details layout classes', () => {
  assert(cssContent.includes('.hold-details-grid'), 'Missing .hold-details-grid');
  assert(cssContent.includes('.hold-details-row'), 'Missing .hold-details-row');
  assert(cssContent.includes('.hold-details-key'), 'Missing .hold-details-key');
  assert(cssContent.includes('.hold-details-val'), 'Missing .hold-details-val');
  assert(cssContent.includes('.hold-details-reason-box'), 'Missing .hold-details-reason-box');
  assert(cssContent.includes('.hold-details-reason-text'), 'Missing .hold-details-reason-text');
});

test('user-portal.css defines [data-theme="dark"] rules for legal hold & modal', () => {
  assert(cssContent.includes('[data-theme="dark"] .legal-hold-banner'), 'Missing dark banner override');
  assert(cssContent.includes('[data-theme="dark"] .legal-hold-shield-icon'), 'Missing dark shield override');
  assert(cssContent.includes('[data-theme="dark"] .legal-hold-detail-grid'), 'Missing dark grid override');
  assert(cssContent.includes('[data-theme="dark"] .btn-link-details'), 'Missing dark button override');
  assert(cssContent.includes('[data-theme="dark"] .hold-details-grid'), 'Missing dark modal grid override');
});

console.log('\n====================================================================');
console.log(`TOTAL TESTS: ${passCount + failCount} | PASSED: ${passCount} | FAILED: ${failCount}`);
console.log('====================================================================');

if (failCount > 0) {
  process.exit(1);
}
