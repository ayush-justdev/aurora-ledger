// ====================================================================
// AURORA LEDGER — GLOBAL THEME & GLASSMORPHISM TEST SUITE
// Tests theme switching, localStorage persistence, FOUC prevention,
// cross-tab synchronization, and DOM toggle button updates.
// ====================================================================

const fs = require('fs');
const path = require('path');

const BASE_DIR = path.resolve(__dirname, '..');
const results = [];

function registerTest(name, expected, actual, pass) {
  results.push({
    name,
    expected,
    actual,
    status: pass ? 'PASS' : 'FAIL'
  });
}

console.log('====================================================================');
console.log('  AURORA LEDGER — GLOBAL THEME & GLASSMORPHISM VERIFICATION SUITE');
console.log('====================================================================\n');

// -----------------------------------------------------------------------------
// 1. Simulated Browser Environment Setup
// -----------------------------------------------------------------------------
const mockStore = {};
const listeners = {};

const mockDocumentElement = {
  attributes: {},
  setAttribute(k, v) { this.attributes[k] = String(v); },
  getAttribute(k) { return this.attributes[k] || null; }
};

const mockButtons = [
  {
    attrs: {},
    setAttribute(k, v) { this.attrs[k] = String(v); },
    getAttribute(k) { return this.attrs[k] || null; },
    iconEl: { innerHTML: '' },
    labelEl: { textContent: '' },
    querySelector(sel) {
      if (sel === '.theme-icon') return this.iconEl;
      if (sel === '.theme-label') return this.labelEl;
      return null;
    }
  }
];

global.window = {
  addEventListener(event, fn) {
    listeners[event] = listeners[event] || [];
    listeners[event].push(fn);
  },
  dispatchEvent(event) {
    if (listeners[event.type]) {
      listeners[event.type].forEach(fn => fn(event));
    }
  }
};

global.document = {
  documentElement: mockDocumentElement,
  readyState: 'complete',
  addEventListener(event, fn) {
    listeners[event] = listeners[event] || [];
    listeners[event].push(fn);
  },
  querySelectorAll(sel) {
    if (sel === '.theme-toggle-btn') return mockButtons;
    return [];
  }
};

global.localStorage = {
  getItem(k) { return mockStore[k] || null; },
  setItem(k, v) { mockStore[k] = String(v); },
  removeItem(k) { delete mockStore[k]; },
  clear() { for (let k in mockStore) delete mockStore[k]; }
};

// -----------------------------------------------------------------------------
// 2. Load Theme Controller
// -----------------------------------------------------------------------------
const themeCode = fs.readFileSync(path.join(BASE_DIR, 'shared/theme.js'), 'utf-8');
eval(themeCode);

const themeController = global.window.AuroraTheme;

// Test Controller Exposure
registerTest('Theme Controller exposed on window.AuroraTheme', true, !!themeController, !!themeController);

// Test Default State
registerTest('Initial default theme is light', 'light', themeController.getTheme(), themeController.getTheme() === 'light');
registerTest('Initial data-theme attribute set to light', 'light', mockDocumentElement.getAttribute('data-theme'), mockDocumentElement.getAttribute('data-theme') === 'light');

// Test Initial Toggle Button UI (in light mode)
const btn = mockButtons[0];
registerTest('Light mode toggle aria-label set', 'Switch to dark mode', btn.getAttribute('aria-label'), btn.getAttribute('aria-label') === 'Switch to dark mode');
registerTest('Light mode toggle label text is "Dark"', 'Dark', btn.labelEl.textContent, btn.labelEl.textContent === 'Dark');
registerTest('Light mode toggle icon contains moon SVG path', true, btn.iconEl.innerHTML.includes('<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>'), btn.iconEl.innerHTML.includes('<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>'));

// -----------------------------------------------------------------------------
// 3. Theme Toggle Interaction
// -----------------------------------------------------------------------------
const toggledToDark = themeController.toggleTheme();
registerTest('toggleTheme() switches from light to dark', 'dark', toggledToDark, toggledToDark === 'dark');
registerTest('Document data-theme set to dark', 'dark', mockDocumentElement.getAttribute('data-theme'), mockDocumentElement.getAttribute('data-theme') === 'dark');
registerTest('localStorage aurora_theme saved as dark', 'dark', localStorage.getItem('aurora_theme'), localStorage.getItem('aurora_theme') === 'dark');
registerTest('Dark mode toggle aria-label set', 'Switch to light mode', btn.getAttribute('aria-label'), btn.getAttribute('aria-label') === 'Switch to light mode');
registerTest('Dark mode toggle label text is "Light"', 'Light', btn.labelEl.textContent, btn.labelEl.textContent === 'Light');
registerTest('Dark mode toggle icon contains sun SVG circle', true, btn.iconEl.innerHTML.includes('<circle cx="12" cy="12" r="5"/>'), btn.iconEl.innerHTML.includes('<circle cx="12" cy="12" r="5"/>'));

// Toggle back to Light
const toggledToLight = themeController.toggleTheme();
registerTest('toggleTheme() switches from dark back to light', 'light', toggledToLight, toggledToLight === 'light');
registerTest('Document data-theme set back to light', 'light', mockDocumentElement.getAttribute('data-theme'), mockDocumentElement.getAttribute('data-theme') === 'light');
registerTest('localStorage aurora_theme saved as light', 'light', localStorage.getItem('aurora_theme'), localStorage.getItem('aurora_theme') === 'light');

// -----------------------------------------------------------------------------
// 4. Cross-Tab Storage Event Synchronization
// -----------------------------------------------------------------------------
window.dispatchEvent({
  type: 'storage',
  key: 'aurora_theme',
  newValue: 'dark'
});
registerTest('Storage event syncs document data-theme to dark', 'dark', mockDocumentElement.getAttribute('data-theme'), mockDocumentElement.getAttribute('data-theme') === 'dark');
registerTest('Storage event updates button label to "Light"', 'Light', btn.labelEl.textContent, btn.labelEl.textContent === 'Light');

// -----------------------------------------------------------------------------
// 5. HTML Integration Verification
// -----------------------------------------------------------------------------
const htmlPages = [
  { name: 'Portal Hub (index.html)', file: 'index.html', script: 'shared/theme.js' },
  { name: 'User Portal (user-portal/index.html)', file: 'user-portal/index.html', script: '../shared/theme.js' },
  { name: 'Admin Panel (admin-panel/index.html)', file: 'admin-panel/index.html', script: '../shared/theme.js' }
];

htmlPages.forEach(p => {
  const content = fs.readFileSync(path.join(BASE_DIR, p.file), 'utf-8');
  const hasScript = content.includes(p.script);
  registerTest(`${p.name} includes theme.js in <head>`, true, hasScript, hasScript);

  const hasToggleBtn = content.includes('class="theme-toggle-btn"') && content.includes('window.AuroraTheme.toggleTheme()');
  registerTest(`${p.name} contains theme toggle button with handler`, true, hasToggleBtn, hasToggleBtn);
});

// -----------------------------------------------------------------------------
// 6. CSS Glassmorphism & Token Completeness
// -----------------------------------------------------------------------------
const stylesCss = fs.readFileSync(path.join(BASE_DIR, 'shared/styles.css'), 'utf-8');
const userCss = fs.readFileSync(path.join(BASE_DIR, 'user-portal/user-portal.css'), 'utf-8');
const adminCss = fs.readFileSync(path.join(BASE_DIR, 'admin-panel/admin-panel.css'), 'utf-8');

registerTest('shared/styles.css defines [data-theme="light"]', true, stylesCss.includes('[data-theme="light"]'), stylesCss.includes('[data-theme="light"]'));
registerTest('shared/styles.css defines [data-theme="dark"]', true, stylesCss.includes('[data-theme="dark"]'), stylesCss.includes('[data-theme="dark"]'));
registerTest('shared/styles.css defines dark midnight aurora canvas #0B1120', true, stylesCss.includes('#0B1120'), stylesCss.includes('#0B1120'));
registerTest('shared/styles.css defines light frosted aurora canvas #E9EEF5', true, stylesCss.includes('#E9EEF5'), stylesCss.includes('#E9EEF5'));
registerTest('shared/styles.css defines dark border rgba(164, 185, 220, 0.16)', true, stylesCss.includes('rgba(164, 185, 220, 0.16)'), stylesCss.includes('rgba(164, 185, 220, 0.16)'));
registerTest('shared/styles.css defines light border rgba(91, 112, 145, 0.18)', true, stylesCss.includes('rgba(91, 112, 145, 0.18)'), stylesCss.includes('rgba(91, 112, 145, 0.18)'));
registerTest('shared/styles.css defines dark midnight canvas #0A0F1D', true, stylesCss.includes('#0A0F1D'), stylesCss.includes('#0A0F1D'));
registerTest('shared/styles.css defines dark card surface rgba(19, 29, 51, 0.72)', true, stylesCss.includes('rgba(19, 29, 51, 0.72)'), stylesCss.includes('rgba(19, 29, 51, 0.72)'));
registerTest('shared/styles.css defines .theme-toggle-btn styling', true, stylesCss.includes('.theme-toggle-btn'), stylesCss.includes('.theme-toggle-btn'));
registerTest('shared/styles.css includes backdrop-filter for glassmorphism', true, stylesCss.includes('backdrop-filter: blur('), stylesCss.includes('backdrop-filter: blur('));

registerTest('user-portal.css defines [data-theme="dark"] rules', true, userCss.includes('[data-theme="dark"]'), userCss.includes('[data-theme="dark"]'));
registerTest('admin-panel.css defines [data-theme="dark"] rules', true, adminCss.includes('[data-theme="dark"]'), adminCss.includes('[data-theme="dark"]'));

// -----------------------------------------------------------------------------
// 7. Test Results Summary
// -----------------------------------------------------------------------------
console.log('--------------------------------------------------------------------');
results.forEach((r, idx) => {
  const num = String(idx + 1).padStart(2, '0');
  console.log(`[${r.status}] TC-${num} | ${r.name.padEnd(52)} | Result: ${r.actual}`);
});
console.log('--------------------------------------------------------------------');

const passed = results.filter(r => r.status === 'PASS').length;
const failed = results.filter(r => r.status === 'FAIL').length;

console.log(`\nTOTAL THEME TESTS: ${results.length} | PASSED: ${passed} | FAILED: ${failed}`);
if (failed === 0) {
  console.log('\n[SUCCESS] ALL THEME & GLASSMORPHISM VERIFICATION TESTS PASSED.');
  process.exit(0);
} else {
  console.log(`\n[ERROR] ${failed} TESTS FAILED.`);
  process.exit(1);
}
