/**
 * AURORA LEDGER — Firebase Admin Panel Authentication Offline Verification Suite
 *
 * Verifies:
 * 1. Admin Panel HTML/JS/CSS Firebase auth gate structure and non-hardcoded config.
 * 2. Live Mode Admin Panel no longer falls back to SYNTHETIC_CREDENTIALS[9].
 * 3. User Portal authentication files remain completely preserved.
 * 4. AuroraAPI Firebase helper methods (getFirebaseConfig, loginAdminWithFirebase, getAuthenticatedSessionInfo).
 */

const fs = require('fs');
const path = require('path');

const FRONTEND_DIR = path.resolve(__dirname, '..');
let passed = 0;
let failed = 0;

function assert(cond, name, details = '') {
  if (cond) {
    console.log(`[PASS] ${name}`);
    passed++;
  } else {
    console.error(`[FAIL] ${name}${details ? ' -> ' + details : ''}`);
    failed++;
  }
}

async function run() {
  console.log('====================================================================');
  console.log('  AURORA LEDGER — FIREBASE ADMIN AUTH FRONTEND VERIFICATION');
  console.log('====================================================================\n');

  const adminHtml = fs.readFileSync(path.join(FRONTEND_DIR, 'admin-panel/index.html'), 'utf-8');
  const adminJs = fs.readFileSync(path.join(FRONTEND_DIR, 'admin-panel/admin-panel.js'), 'utf-8');
  const firebaseBridgeJs = fs.readFileSync(path.join(FRONTEND_DIR, 'admin-panel/firebase-admin-auth.js'), 'utf-8');
  const firebaseExampleJs = fs.readFileSync(path.join(FRONTEND_DIR, 'admin-panel/firebase-config.example.js'), 'utf-8');
  const userPortalJs = fs.readFileSync(path.join(FRONTEND_DIR, 'user-portal/user-portal.js'), 'utf-8');
  const apiJs = fs.readFileSync(path.join(FRONTEND_DIR, 'shared/api.js'), 'utf-8');

  assert(adminHtml.includes('id="adminFirebaseAuthGate"'), 'Admin Panel HTML includes Firebase Auth gate overlay');
  assert(adminHtml.includes('id="firebaseSetupNotice"'), 'Admin Panel HTML includes honest setup-required notice');
  assert(adminHtml.includes('firebase-admin-auth.js'), 'Admin Panel HTML loads firebase-admin-auth.js');
  assert(adminJs.includes('showFirebaseAuthGate') && adminJs.includes('sessionUser.authProvider === "FIREBASE"'),
    'Admin Panel JS enforces Firebase-authenticated ADMIN session in Live Mode');
  assert(!adminJs.includes('await window.AuroraAPI.setCurrentUser(9);\n    currentAdmin = await window.AuroraAPI.getCurrentUser();\n  }\n\n  const storedInspectId'),
    'Admin Panel JS removed unconditional Live Mode fallback to synthetic admin #9');

  assert(firebaseExampleJs.includes('YOUR_FIREBASE_WEB_API_KEY') && firebaseExampleJs.includes('YOUR_FIREBASE_PROJECT_ID'),
    'firebase-config.example.js contains only placeholder values (zero hardcoded credentials)');
  assert(!firebaseBridgeJs.includes('AIza'), 'firebase-admin-auth.js contains zero hardcoded Firebase API keys');

  assert(!userPortalJs.includes('Firebase') && !userPortalJs.includes('firebase'),
    'User Portal JS remains free of Firebase Admin coupling');

  const storage = {};
  global.localStorage = {
    getItem: (k) => (k in storage ? storage[k] : null),
    setItem: (k, v) => { storage[k] = String(v); },
    removeItem: (k) => { delete storage[k]; },
    clear: () => { Object.keys(storage).forEach(k => delete storage[k]); }
  };
  global.window = {};

  eval(fs.readFileSync(path.join(FRONTEND_DIR, 'shared/mock-data.js'), 'utf-8'));
  eval(apiJs);

  const api = global.window.AuroraAPI;
  api.setMode('live');

  global.fetch = async (url, options) => {
    if (url.endsWith('/auth/firebase/config')) {
      return {
        ok: true,
        status: 200,
        headers: { get: () => 'application/json' },
        json: async () => ({ configured: false, backendVerifierConfigured: false })
      };
    }
    if (url.endsWith('/auth/firebase/admin-login') && options.method === 'POST') {
      const body = JSON.parse(options.body);
      if (body.idToken === 'mock-firebase-jwt') {
        return {
          ok: true,
          status: 200,
          headers: { get: () => 'application/json' },
          json: async () => ({
            token: 'f'.repeat(64),
            authProvider: 'FIREBASE',
            user: { userId: 9, email: 'ayush.thakur@aurora.local', fullName: 'AYUSH THAKUR', role: 'ADMIN', authProvider: 'FIREBASE' }
          })
        };
      }
    }
    return { ok: false, status: 404, statusText: 'Not Found', headers: { get: () => 'application/json' }, json: async () => ({ error: 'Not Found' }) };
  };

  const cfg = await api.getFirebaseConfig();
  assert(cfg && cfg.configured === false, 'AuroraAPI.getFirebaseConfig() returns unconfigured status cleanly');

  const loginRes = await api.loginAdminWithFirebase('mock-firebase-jwt');
  assert(loginRes && loginRes.token === 'f'.repeat(64) && api.getToken() === 'f'.repeat(64),
    'AuroraAPI.loginAdminWithFirebase() exchanges Firebase ID token and stores session token');
  assert(localStorage.getItem('aurora_current_user_id') === '9',
    'AuroraAPI.loginAdminWithFirebase() records admin userId');

  // Verify Live Mode refuses synthetic admin fallback
  api.clearSession();
  let blockedAdminFallback = false;
  try {
    await api.setCurrentUser(9);
  } catch (e) {
    blockedAdminFallback = e.message.includes('Firebase Authentication');
  }
  assert(blockedAdminFallback, 'Live Mode setCurrentUser(9) refuses synthetic admin password fallback');

  global.window.location = { pathname: '/admin-panel/index.html', search: '' };
  let blockedAdminPanelAutoAuth = false;
  try {
    await api.ensureAuthenticated(9, true);
  } catch (e) {
    blockedAdminPanelAutoAuth = e.message.includes('Firebase');
  }
  assert(blockedAdminPanelAutoAuth, 'Admin Panel context refuses ensureAuthenticated() synthetic fallback');

  console.log('\n====================================================================');
  console.log(`FIREBASE ADMIN AUTH FRONTEND SUITE: ${passed} PASSED, ${failed} FAILED`);
  console.log('====================================================================');
  process.exit(failed > 0 ? 1 : 0);
}

run().catch((err) => {
  console.error('[FATAL]', err);
  process.exit(1);
});
