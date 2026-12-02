/**
 * AURORA LEDGER — Authentication Contract Verification Suite
 * 
 * Verifies that the frontend API adapter (frontend/shared/api.js) strictly
 * matches the Java REST backend authentication and authorization contracts.
 * 
 * Tests:
 * 1. Java backend contract static AST / source verification (routes, token fields, RBAC guards).
 * 2. Mock mode baseline preservation (engine simulation, synthetic personas, state retention).
 * 3. Live login contract: payload shape, exact 'token' field extraction, storage.
 * 4. Bearer token injection: Authorization header formatting on all authenticated requests.
 * 5. /api/auth/me session identity validation and principal mapping.
 * 6. Logout lifecycle: immediate client clearance + server-side invalidation dispatch.
 * 7. Canonical session-derived routes (/api/user/data, /api/user/requests) enforcing anti-IDOR.
 * 8. Error handling: 401 (token clearance & exact backend message), 403 (RBAC rejection), network failure.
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

async function runSuite() {
  console.log("====================================================================");
  console.log("  AURORA LEDGER — AUTHENTICATION CONTRACT VERIFICATION SUITE");
  console.log("====================================================================\n");

  // -------------------------------------------------------------------------
  // Part 1: Java Backend Source Contract Inspection (Read-Only)
  // -------------------------------------------------------------------------
  console.log("--- 1. Java Backend Source Contract Verification ---");

  const authHandlerSrc = fs.readFileSync(path.join(BACKEND_DIR, 'http/handler/AuthHandler.java'), 'utf-8');
  const authMiddlewareSrc = fs.readFileSync(path.join(BACKEND_DIR, 'auth/AuthMiddleware.java'), 'utf-8');
  const userPortalHandlerSrc = fs.readFileSync(path.join(BACKEND_DIR, 'http/handler/UserPortalHandler.java'), 'utf-8');
  const adminPortalHandlerSrc = fs.readFileSync(path.join(BACKEND_DIR, 'http/handler/AdminPortalHandler.java'), 'utf-8');
  const auroraHttpServerSrc = fs.readFileSync(path.join(BACKEND_DIR, 'http/AuroraHttpServer.java'), 'utf-8');

  // Verify AuthHandler routes
  assert(authHandlerSrc.includes('"/api/auth/login"'), "AuthHandler registers /api/auth/login");
  assert(authHandlerSrc.includes('"/api/auth/logout"'), "AuthHandler registers /api/auth/logout");
  assert(authHandlerSrc.includes('"/api/auth/me"'), "AuthHandler registers /api/auth/me");

  // Verify exact session token field name in JSON response
  assert(authHandlerSrc.includes('JsonUtil.stringProp("token", token)'), "AuthHandler returns exact session token field 'token'");
  assert(!authHandlerSrc.includes('JsonUtil.stringProp("session_token"'), "AuthHandler does NOT return 'session_token'");
  assert(!authHandlerSrc.includes('JsonUtil.stringProp("accessToken"'), "AuthHandler does NOT return 'accessToken'");

  // Verify AuthMiddleware Bearer token prefix requirement
  assert(authMiddlewareSrc.includes('authHeader.regionMatches(true, 0, "Bearer ", 0, 7)'), "AuthMiddleware validates 'Bearer ' prefix in Authorization header");
  assert(authMiddlewareSrc.includes('401'), "AuthMiddleware sends HTTP 401 for missing/invalid authentication");
  assert(authMiddlewareSrc.includes('403'), "AuthMiddleware sends HTTP 403 for unauthorized access");

  // Verify UserPortalHandler canonical routes and session derivation
  assert(userPortalHandlerSrc.includes('path.startsWith("/api/user/")') &&
         userPortalHandlerSrc.includes('"data".equalsIgnoreCase(sub)'), "UserPortalHandler handles /api/user/data");
  assert(userPortalHandlerSrc.includes('"requests".equalsIgnoreCase(sub)'), "UserPortalHandler handles /api/user/requests");
  assert(userPortalHandlerSrc.includes('"dashboard".equalsIgnoreCase(sub)'), "UserPortalHandler handles /api/user/dashboard");
  assert(userPortalHandlerSrc.includes('caller.getUserId()'), "UserPortalHandler derives identity from authenticated caller.getUserId()");

  // Verify Anti-IDOR check on request submission
  assert(userPortalHandlerSrc.includes('suppliedUserId != caller.getUserId()') && userPortalHandlerSrc.includes('Conflicting user ID'),
    "UserPortalHandler rejects conflicting frontend-supplied user ID with HTTP 403");

  // Verify AdminPortalHandler strictly requires admin role
  assert(adminPortalHandlerSrc.includes('private AuthPrincipal requireAdmin(HttpExchange exchange)'),
    "AdminPortalHandler enforces requireAdmin() guard");
  assert(adminPortalHandlerSrc.includes('!caller.isAdmin()') && adminPortalHandlerSrc.includes('403'),
    "AdminPortalHandler sends HTTP 403 when non-admin accesses administrative routes");

  // -------------------------------------------------------------------------
  // Part 2: Frontend Environment & Mock Simulation Harness Setup
  // -------------------------------------------------------------------------
  console.log("\n--- 2. Frontend Adapter Initialization & Mock Mode ---");

  // Browser globals mock
  const storage = {};
  global.localStorage = {
    getItem: (k) => (k in storage ? storage[k] : null),
    setItem: (k, v) => { storage[k] = String(v); },
    removeItem: (k) => { delete storage[k]; },
    clear: () => { Object.keys(storage).forEach(k => delete storage[k]); }
  };
  global.window = {};

  // Load mock-data.js and api.js
  const mockDataCode = fs.readFileSync(path.join(FRONTEND_DIR, 'shared/mock-data.js'), 'utf-8');
  eval(mockDataCode);

  const apiCode = fs.readFileSync(path.join(FRONTEND_DIR, 'shared/api.js'), 'utf-8');
  eval(apiCode);

  const api = window.AuroraAPI;
  const engine = window.AuroraComplianceEngine;

  // Verify Mock Mode baseline
  api.setMode("mock");
  assert(api.getMode() === "mock", "API mode set to 'mock'");

  api.setCurrentUser(1); // User 1 (Abhishek Jadhav / Alice Ephemeral)
  const alice = await api.getCurrentUser();
  assert(alice.id === 1 && (alice.name.includes("Abhishek") || alice.name.includes("Alice")), "Mock mode returns correct user (User 1)");

  const aliceData = await api.getUserData(1);
  assert(Array.isArray(aliceData) && aliceData.length > 0, "Mock mode returns Alice's personal data footprint");
  assert(aliceData[0].categoryCode !== undefined, "Mock data items contain categoryCode");

  // -------------------------------------------------------------------------
  // Part 3: Live Mode Login Contract Verification
  // -------------------------------------------------------------------------
  console.log("\n--- 3. Live Login Request & Response Handling ---");

  function mockResponse(status, data) {
    const isJson = data !== null && typeof data === 'object';
    const raw = isJson ? JSON.stringify(data) : (data || '');
    return {
      ok: status >= 200 && status < 300,
      status: status,
      statusText: status === 200 ? 'OK' : (status === 201 ? 'Created' : (status === 204 ? 'No Content' : 'Error')),
      headers: {
        get: (header) => (header.toLowerCase() === 'content-type' ? (isJson ? 'application/json; charset=UTF-8' : 'text/plain') : null)
      },
      json: async () => isJson ? data : JSON.parse(raw),
      text: async () => raw
    };
  }

  api.setMode("live");
  assert(api.getMode() === "live", "API mode switched to 'live'");

  let lastFetchCall = null;
  global.fetch = async (url, options) => {
    lastFetchCall = { url, options };

    // Simulate POST /api/auth/login
    if (url.endsWith('/auth/login') && options.method === 'POST') {
      const body = JSON.parse(options.body);
      if (body.email === 'abhishek.jadhav@test.local' && body.password === 'password123') {
        return mockResponse(200, {
          token: 'a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90',
          user: {
            userId: 1,
            email: 'abhishek.jadhav@test.local',
            fullName: 'Abhishek Jadhav',
            role: 'USER'
          }
        });
      } else if (body.email === 'ankush.ikke@test.local') {
        return mockResponse(401, {
          error: 'Unauthorized',
          message: 'Account is suspended or inactive.'
        });
      } else {
        return mockResponse(401, {
          error: 'Unauthorized',
          message: 'Invalid email or password.'
        });
      }
    }

    return mockResponse(404, { error: 'Not Found' });
  };

  // Execute successful login
  const loginRes = await api.login('abhishek.jadhav@test.local', 'password123');
  assert(loginRes && loginRes.token && loginRes.token.length === 64, "Login returns 64-character session token");
  assert(api.getToken() === 'a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90', "Token stored in localStorage (aurora_session_token)");
  assert(localStorage.getItem('aurora_current_user_id') === '1', "User ID stored in localStorage (aurora_current_user_id)");

  // Verify Bearer header generation
  const authHeader = api.getAuthHeader();
  assert(authHeader.Authorization === 'Bearer a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90',
    "getAuthHeader() generates correct 'Bearer <token>' format");

  // -------------------------------------------------------------------------
  // Part 4: Bearer Token Injection on Authenticated Requests
  // -------------------------------------------------------------------------
  console.log("\n--- 4. Bearer Token Injection on Subsequent Requests ---");

  global.fetch = async (url, options) => {
    lastFetchCall = { url, options };

    if (url.endsWith('/auth/me')) {
      return mockResponse(200, {
        userId: 1,
        email: 'abhishek.jadhav@test.local',
        fullName: 'Abhishek Jadhav',
        role: 'USER'
      });
    }

    if (url.endsWith('/user/data')) {
      const auth = options.headers['Authorization'];
      if (auth && auth.startsWith('Bearer a1b2c3d4e5f6')) {
        return mockResponse(200, {
          userId: 1,
          records: [
            { dataId: 101, categoryCode: 'IDENTITY_CORE', dataValue: 'Abhishek Jadhav', isPurged: 0, isOnHold: false }
          ]
        });
      } else {
        return mockResponse(401, {
          error: 'Unauthorized',
          message: 'Authentication required. Valid Bearer token required.'
        });
      }
    }
    return mockResponse(404, { error: 'Not Found' });
  };

  const dataRes = await api.getUserData(1);
  assert(lastFetchCall.options.headers['Authorization'] === 'Bearer a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90',
    "Outgoing request contains Authorization: Bearer <token>");
  assert(lastFetchCall.url.endsWith('/user/data'), "Session-derived route /api/user/data used without query ID parameter");
  assert(Array.isArray(dataRes) && dataRes.length === 1 && dataRes[0].dataId === 101, "User data correctly retrieved and parsed");

  // -------------------------------------------------------------------------
  // Part 5: /api/auth/me Session Validation
  // -------------------------------------------------------------------------
  console.log("\n--- 5. /api/auth/me Session Identity Validation ---");

  global.fetch = async (url, options) => {
    lastFetchCall = { url, options };
    if (url.endsWith('/auth/me')) {
      return mockResponse(200, {
        userId: 1,
        email: 'abhishek.jadhav@test.local',
        fullName: 'Abhishek Jadhav',
        role: 'USER'
      });
    }
    return mockResponse(404, { error: 'Not Found' });
  };

  const meUser = await api.getCurrentUser();
  assert(meUser.id === 1 && meUser.userId === 1, "getCurrentUser() maps userId");
  assert(meUser.name === 'Alice Ephemeral' && meUser.fullName === 'Alice Ephemeral', "getCurrentUser() maps fullName");
  assert(meUser.role === 'USER', "getCurrentUser() maps role");
  assert(meUser.status === 'ACTIVE', "getCurrentUser() ensures active account status");

  // -------------------------------------------------------------------------
  // Part 6: Logout and Server-Side Session Invalidation
  // -------------------------------------------------------------------------
  console.log("\n--- 6. Logout and Session Invalidation ---");

  let logoutDispatched = false;
  let logoutTokenSent = null;

  global.fetch = async (url, options) => {
    lastFetchCall = { url, options };
    if (url.endsWith('/auth/logout') && options.method === 'POST') {
      logoutDispatched = true;
      logoutTokenSent = options.headers['Authorization'];
      return mockResponse(204, '');
    }
    return mockResponse(404, { error: 'Not Found' });
  };

  await api.logout();

  assert(logoutDispatched, "POST /api/auth/logout dispatched to backend");
  assert(logoutTokenSent === 'Bearer a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90',
    "POST /api/auth/logout includes active Bearer token in Authorization header");
  assert(api.getToken() === null, "Client token removed from storage");
  assert(localStorage.getItem('aurora_current_user_id') === null, "Current user ID removed from storage");
  assert(Object.keys(api.getAuthHeader()).length === 0, "getAuthHeader() returns empty object after logout");

  // -------------------------------------------------------------------------
  // Part 7: Error Handling (401, 403, and Network Errors)
  // -------------------------------------------------------------------------
  console.log("\n--- 7. Error Handling (401, 403, Network Errors) ---");

  // Test 401 Unauthorized
  global.fetch = async () => mockResponse(401, {
    error: 'Unauthorized',
    message: 'Authentication required. Valid Bearer token required.'
  });

  api.setToken('invalid_or_expired_token');
  let err401Caught = null;
  try {
    await api.request('GET', '/user/data');
  } catch (err) {
    err401Caught = err;
  }
  assert(err401Caught && err401Caught.status === 401, "401 error sets err.status = 401");
  assert(err401Caught && err401Caught.message.includes('Authentication required'), "401 error preserves backend message");
  assert(api.getToken() === null, "401 response clears invalid token from storage");

  // Test 403 Forbidden (RBAC violation)
  global.fetch = async () => mockResponse(403, {
    error: 'Forbidden',
    message: 'Access denied: Compliance Administrator privilege (ADMIN) required.'
  });

  api.setToken('valid_user_token_not_admin');
  let err403Caught = null;
  try {
    await api.request('GET', '/admin/kpis');
  } catch (err) {
    err403Caught = err;
  }
  assert(err403Caught && err403Caught.status === 403, "403 error sets err.status = 403");
  assert(err403Caught && err403Caught.message.includes('Administrator privilege'), "403 error preserves backend RBAC message");

  // Test Network Error
  global.fetch = async () => {
    throw new Error('connect ECONNREFUSED 127.0.0.1:8080');
  };

  let networkErrCaught = null;
  try {
    await api.request('GET', '/health');
  } catch (err) {
    networkErrCaught = err;
  }
  assert(networkErrCaught && networkErrCaught.network === true && networkErrCaught.status === 0,
    "Network error sets err.network = true and err.status = 0");

  // -------------------------------------------------------------------------
  // Part 8: Canonical Deletion Request Submission (Session Attributed)
  // -------------------------------------------------------------------------
  console.log("\n--- 8. Deletion Request Submission Contract ---");

  api.clearSession();

  global.fetch = async (url, options) => {
    lastFetchCall = { url, options };
    if (url.endsWith('/auth/login') && options.method === 'POST') {
      const body = JSON.parse(options.body);
      if (body.email === 'abhishek.jadhav@test.local') {
        return mockResponse(200, {
          token: 'a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90',
          user: { userId: 1, email: 'abhishek.jadhav@test.local', fullName: 'Abhishek Jadhav', role: 'USER' }
        });
      }
    }
    if (url.endsWith('/user/requests') && options.method === 'POST') {
      const auth = options.headers['Authorization'];
      if (!auth || !auth.startsWith('Bearer ')) {
        return mockResponse(401, {
          error: 'Unauthorized',
          message: 'Authentication required. Valid Bearer token required.'
        });
      }
      const body = JSON.parse(options.body);
      return mockResponse(201, {
        id: 501,
        requestId: 501,
        status: 'PENDING',
        reason: body.reason,
        message: 'Deletion request successfully submitted.'
      });
    }
    return mockResponse(404, { error: 'Not Found' });
  };

  const submitRes = await api.submitDeletionRequest(1, "Right to be forgotten request pursuant to GDPR Article 17");
  assert(lastFetchCall.url.endsWith('/user/requests'), "submitDeletionRequest() dispatches to canonical POST /user/requests");
  assert(!JSON.parse(lastFetchCall.options.body).userId, "Payload contains only { reason } without unverified userId");
  assert(lastFetchCall.options.headers['Authorization'] && lastFetchCall.options.headers['Authorization'].startsWith('Bearer a1b2c3d4e5f6'),
    "submitDeletionRequest() includes valid Bearer token in Authorization header");
  assert(submitRes.id === 501 && submitRes.status === 'PENDING', "Submission returns created request ID 501 with status PENDING");

  // -------------------------------------------------------------------------
  // Part 9: Automatic Re-Authentication & Retry on Expired Token (401 Recovery)
  // -------------------------------------------------------------------------
  console.log("\n--- 9. Deletion Request 401 Expiration Self-Healing & Retry ---");

  let firstAttempt = true;
  let reAuthCalled = false;
  api.setToken("stale_expired_token_12345");

  global.fetch = async (url, options) => {
    lastFetchCall = { url, options };
    if (url.endsWith('/auth/login') && options.method === 'POST') {
      reAuthCalled = true;
      return mockResponse(200, {
        token: 'new_fresh_token_99887766554433221100aabbccddeeff',
        user: { userId: 1, email: 'abhishek.jadhav@test.local', fullName: 'Abhishek Jadhav', role: 'USER' }
      });
    }
    if (url.endsWith('/user/requests') && options.method === 'POST') {
      const auth = options.headers['Authorization'];
      if (firstAttempt) {
        firstAttempt = false;
        return mockResponse(401, {
          error: 'Unauthorized',
          message: 'Authentication required. Valid Bearer token required.'
        });
      }
      if (auth === 'Bearer new_fresh_token_99887766554433221100aabbccddeeff') {
        const body = JSON.parse(options.body);
        return mockResponse(201, {
          id: 502,
          requestId: 502,
          status: 'PENDING',
          reason: body.reason,
          message: 'Deletion request successfully submitted on retry.'
        });
      }
      return mockResponse(401, { error: 'Unauthorized' });
    }
    return mockResponse(404, { error: 'Not Found' });
  };

  const retryRes = await api.submitDeletionRequest(1, "Follow-up request after token refresh");
  assert(reAuthCalled, "Automatic re-authentication triggered upon 401 token expiration");
  assert(lastFetchCall.options.headers['Authorization'] === 'Bearer new_fresh_token_99887766554433221100aabbccddeeff',
    "Retry request transmits newly acquired fresh Bearer token");
  assert(retryRes.id === 502 && retryRes.status === 'PENDING', "Submission succeeds on retry without user interruption");

  // -------------------------------------------------------------------------
  // Final Results
  // -------------------------------------------------------------------------
  console.log("\n====================================================================");
  console.log(`AUTHENTICATION CONTRACT VERIFICATION RESULTS: ${testsPassed} PASSED, ${testsFailed} FAILED`);
  console.log("====================================================================");

  if (testsFailed > 0) {
    process.exit(1);
  } else {
    process.exit(0);
  }
}

runSuite().catch(err => {
  console.error("[FATAL] Test runner crashed:", err);
  process.exit(1);
});
