/* ====================================================================
   AURORA LEDGER — UNIFIED API CLIENT ARCHITECTURE
   Project: Automated Right to Be Forgotten Compliance Engine
   Supports: 
     1. Live Java 11 HTTP REST Service Bridge & Oracle AI Database 26ai (Schema AURORA_APP)
     2. In-Memory Mock Compliance Engine Simulator (Fallback)
   ==================================================================== */

const SYNTHETIC_CREDENTIALS = {
  1: { email: "abhishek.jadhav@test.local", password: "password123" },
  2: { email: "nilesh.sanap@test.local", password: "password123" },
  3: { email: "alijba.pathan@test.local", password: "password123" },
  4: { email: "anushka.tambe@test.local", password: "password123" },
  5: { email: "rajwardhan.patil@test.local", password: "password123" },
  6: { email: "ankush.ikke@test.local", password: "password123" },
  7: { email: "vedant.joshi@test.local", password: "password123" },
  8: { email: "pranav.gothwal@test.local", password: "password123" },
  9: { email: "ayush.thakur@aurora.local", password: "Admin@123" },
  10: { email: "srushti.varade@aurora.local", password: "Admin@123" }
};

const AuroraAPI = {
  // Mode configuration: 'live' (default) or 'mock'
  mode: (function () {
    try {
      if (typeof window !== "undefined" && window.location && window.location.search) {
        const params = new URLSearchParams(window.location.search);
        const urlMode = params.get("mode");
        if (urlMode === "mock" || urlMode === "live") return urlMode;
        if (params.has("mock")) return "mock";
      }
    } catch (e) {}
    try {
      return localStorage.getItem("aurora_api_mode") || "live";
    } catch (e) {
      return "live";
    }
  })(),
  baseUrl: "http://localhost:8080/api",
  tokenKey: "aurora_session_token",
  currentUserKey: "aurora_current_user_id",

  getMode() {
    return this.mode;
  },

  setMode(mode) {
    this.mode = mode;
    localStorage.setItem("aurora_api_mode", mode);
    this.initModeUI();
  },

  toggleMode() {
    const nextMode = this.mode === "live" ? "mock" : "live";
    this.setMode(nextMode);
    window.location.reload();
  },

  getToken() {
    return localStorage.getItem(this.tokenKey);
  },

  setToken(token) {
    if (token) {
      localStorage.setItem(this.tokenKey, token);
    } else {
      localStorage.removeItem(this.tokenKey);
    }
  },

  clearSession() {
    localStorage.removeItem(this.tokenKey);
    localStorage.removeItem(this.currentUserKey);
  },

  // Centralized HTTP Fetch Dispatcher
  async request(method, path, body = null) {
    const headers = {};
    if (body) {
      headers["Content-Type"] = "application/json; charset=UTF-8";
    }

    const token = this.getToken();
    if (token && !path.startsWith("/auth/login")) {
      headers["Authorization"] = `Bearer ${token}`;
    }

    const options = {
      method: method.toUpperCase(),
      headers
    };

    if (body) {
      options.body = typeof body === "string" ? body : JSON.stringify(body);
    }

    let response;
    try {
      response = await fetch(`${this.baseUrl}${path}`, options);
    } catch (networkError) {
      const err = new Error(`Network failure connecting to Aurora backend: ${networkError.message}`);
      err.status = 0;
      err.network = true;
      throw err;
    }

    const contentType = response.headers.get("content-type") || "";
    let data = null;
    if (contentType.includes("application/json")) {
      try {
        data = await response.json();
      } catch (parseError) {
        data = null;
      }
    } else {
      try {
        const text = await response.text();
        data = text ? { rawText: text } : null;
      } catch (textError) {
        data = null;
      }
    }

    // 401 Unauthorized handling (token invalid / expired session / bad credentials)
    if (response.status === 401) {
      this.setToken(null);
      const msg = (data && (data.message || data.error)) || "Session expired or invalid credentials. Please log in again.";
      const err = new Error(msg);
      err.status = 401;
      err.data = data;
      throw err;
    }

    // 403 Forbidden handling (insufficient role / IDOR violation)
    if (response.status === 403) {
      const msg = (data && (data.message || data.error)) || "Access denied. Insufficient permissions.";
      const err = new Error(msg);
      err.status = 403;
      err.data = data;
      throw err;
    }

    if (!response.ok) {
      const msg = (data && (data.message || data.error)) || `HTTP Error ${response.status}: ${response.statusText}`;
      const error = new Error(msg);
      error.status = response.status;
      error.data = data;
      throw error;
    }

    return data;
  },

  // -------------------------------------------------------------------
  // 1. Authentication & Session Management
  // -------------------------------------------------------------------
  async checkBackendHealth() {
    try {
      const res = await fetch(`${this.baseUrl}/health`);
      if (res.ok) {
        return await res.json();
      }
      return { status: "DOWN", database: "DISCONNECTED", httpStatus: res.status };
    } catch (err) {
      return { status: "UNREACHABLE", database: "DISCONNECTED", error: err.message };
    }
  },

  async login(email, password) {
    const res = await this.request("POST", "/auth/login", { email, password });
    if (res && res.token) {
      this.setToken(res.token);
      if (res.user && res.user.userId) {
        localStorage.setItem(this.currentUserKey, res.user.userId);
      }
    }
    return res;
  },

  async getFirebaseConfig() {
    try {
      return await this.request("GET", "/auth/firebase/config");
    } catch (err) {
      return { configured: false, error: err.message };
    }
  },

  async loginAdminWithFirebase(idToken) {
    const res = await this.request("POST", "/auth/firebase/admin-login", { idToken });
    if (res && res.token) {
      this.setToken(res.token);
      if (res.user && res.user.userId) {
        localStorage.setItem(this.currentUserKey, res.user.userId);
      }
    }
    return res;
  },

  async getAuthenticatedSessionInfo() {
    const token = this.getToken();
    if (!token) return null;
    try {
      const u = await this.request("GET", "/auth/me");
      return {
        id: u.userId,
        userId: u.userId,
        name: u.fullName,
        fullName: u.fullName,
        email: u.email,
        role: u.role,
        authProvider: u.authProvider || "LOCAL",
        status: u.accountStatus || u.status || "ACTIVE",
        accountStatus: u.accountStatus || u.status || "ACTIVE"
      };
    } catch (err) {
      return null;
    }
  },

  getAuthHeader() {
    const token = this.getToken();
    return token ? { "Authorization": `Bearer ${token}` } : {};
  },

  async logout() {
    const token = this.getToken();
    this.clearSession();
    if (this.mode === "live" && token) {
      try {
        await fetch(`${this.baseUrl}/auth/logout`, {
          method: "POST",
          headers: {
            "Authorization": `Bearer ${token}`
          }
        });
      } catch (e) {
        // Ignore logout network errors
      }
    }
  },

  isAdminPanelContext() {
    try {
      return typeof window !== "undefined" &&
        window.location &&
        typeof window.location.pathname === "string" &&
        window.location.pathname.includes("admin-panel");
    } catch (e) {
      return false;
    }
  },

  async ensureAuthenticated(targetUserId = null, forceRefresh = false) {
    if (this.mode === "mock") return null;

    let token = this.getToken();
    const storedId = parseInt(localStorage.getItem(this.currentUserKey) || "1", 10);
    const resolvedId = targetUserId || storedId || 1;

    if (this.isAdminPanelContext()) {
      if (!token || forceRefresh) {
        throw new Error("Administrator authentication required via Firebase.");
      }
      return token;
    }

    // Refresh if token is absent, forced refresh requested, or explicit user target differs from stored user
    if (!token || forceRefresh || (targetUserId && targetUserId !== storedId)) {
      if (resolvedId >= 9) {
        throw new Error("Compliance Administrators must sign in via Firebase Authentication in the Admin Panel.");
      }
      const cred = SYNTHETIC_CREDENTIALS[resolvedId] || SYNTHETIC_CREDENTIALS[1];
      if (cred) {
        const loginRes = await this.login(cred.email, cred.password);
        token = loginRes ? loginRes.token : this.getToken();
      }
    }

    if (!token) {
      throw new Error("Authentication required. Valid Bearer token required.");
    }
    return token;
  },

  async getCurrentUser() {
    if (this.mode === "mock") {
      return window.AuroraComplianceEngine.getCurrentUser();
    }

    if (this.isAdminPanelContext()) {
      const adminSession = await this.getAuthenticatedSessionInfo();
      if (!adminSession || adminSession.role !== "ADMIN" || adminSession.authProvider !== "FIREBASE") {
        throw new Error("Firebase administrator authentication required.");
      }
      return adminSession;
    }

    // In Live mode, verify active token
    try {
      await this.ensureAuthenticated();
    } catch (e) {
      // If login fails (e.g. suspended user), return mock user or rethrow
      if (window.AuroraComplianceEngine) {
        return window.AuroraComplianceEngine.getCurrentUser();
      }
      throw e;
    }

    try {
      const u = await this.request("GET", "/auth/me");
      return {
        id: u.userId,
        userId: u.userId,
        name: u.fullName,
        fullName: u.fullName,
        email: u.email,
        role: u.role,
        authProvider: u.authProvider || "LOCAL",
        status: u.accountStatus || u.status || "ACTIVE",
        accountStatus: u.accountStatus || u.status || "ACTIVE",
        createdAt: u.createdAt
      };
    } catch (err) {
      // If 401 or network error, fallback to persona credentials
      if (err.status === 401) {
        await this.ensureAuthenticated(null, true);
        const u = await this.request("GET", "/auth/me");
        return {
          id: u.userId,
          userId: u.userId,
          name: u.fullName,
          fullName: u.fullName,
          email: u.email,
          role: u.role,
          authProvider: u.authProvider || "LOCAL",
          status: u.accountStatus || u.status || "ACTIVE",
          accountStatus: u.accountStatus || u.status || "ACTIVE",
          createdAt: u.createdAt
        };
      }
      throw err;
    }
  },

  async setCurrentUser(userId) {
    if (this.mode === "mock") {
      localStorage.setItem(this.currentUserKey, userId);
      if (window.AuroraComplianceEngine) {
        window.AuroraComplianceEngine.setCurrentUser(userId);
      }
      return;
    }

    if (this.isAdminPanelContext() || userId >= 9) {
      throw new Error("Compliance Administrators must sign in via Firebase Authentication in the Admin Panel.");
    }

    localStorage.setItem(this.currentUserKey, userId);

    // In Live Mode: Authenticate persona with real Oracle database
    const cred = SYNTHETIC_CREDENTIALS[userId];
    if (cred) {
      await this.login(cred.email, cred.password);
    }
  },

  async getAllUsers() {
    if (this.mode === "mock") {
      return window.AuroraComplianceEngine.state.users;
    }
    const res = await this.request("GET", "/admin/users");
    const rawList = res && res.users ? res.users : (Array.isArray(res) ? res : []);
    return rawList.map(u => ({
      id: u.userId || u.id,
      userId: u.userId || u.id,
      name: u.fullName || u.name,
      fullName: u.fullName || u.name,
      email: u.email,
      role: u.role,
      status: u.accountStatus || u.status,
      accountStatus: u.accountStatus || u.status,
      recordCount: u.recordCount || 0,
      activeRecords: u.activeRecords || 0,
      purgedRecords: u.purgedRecords || 0,
      description: u.role === "ADMIN" ? "Compliance Officer" : `Data Subject (${u.recordCount || 0} personal records)`
    }));
  },

  // -------------------------------------------------------------------
  // 2. User Privacy Portal Operations
  // -------------------------------------------------------------------
  async getUserData(userId) {
    if (this.mode === "mock") {
      const allData = window.AuroraComplianceEngine.state.userData.filter(d => d.userId === userId);
      const categories = window.AuroraComplianceEngine.state.categories;
      const rules = window.AuroraComplianceEngine.state.rules;

      return allData.map(item => {
        const cat = categories.find(c => c.code === item.categoryCode) || {};
        const rule = rules.find(r => r.categoryCode === item.categoryCode) || {};
        const holdCheck = window.AuroraComplianceEngine.isItemOnHold(item.id, userId, item.categoryCode);
        return {
          ...item,
          categoryName: cat.name || item.categoryCode,
          sensitivity: cat.sensitivity || "STANDARD",
          retentionDays: rule.retentionDays || cat.defaultRetentionDays || 365,
          legalBasis: rule.legalBasis || "Default Category Standard",
          isOnHold: holdCheck.onHold,
          holdReason: holdCheck.reason || null
        };
      });
    }

    // In Live Mode:
    // Check if caller is admin inspecting another user vs normal user inspecting own data
    let res;
    const currentUser = await this.getCurrentUser();
    if (currentUser.role === "ADMIN" && userId && userId !== currentUser.id) {
      res = await this.request("GET", `/admin/user-data?userId=${userId}`);
    } else {
      // Normal user uses session-derived identity (anti-IDOR)
      res = await this.request("GET", "/user/data");
    }

    const records = res && res.records ? res.records : (Array.isArray(res) ? res : []);
    return records.map(r => ({
      id: r.dataId || r.id,
      dataId: r.dataId || r.id,
      userId: r.userId || userId,
      categoryCode: r.categoryCode,
      categoryName: r.categoryName || r.categoryCode,
      value: r.dataValue || r.value || "",
      dataValue: r.dataValue || r.value || "",
      anchorDate: r.anchorDate,
      retentionDays: r.retentionDays || 365,
      legalBasis: r.legalBasis || "Statutory Compliance Window",
      policyPurpose: r.policyPurpose || "Compliance standard",
      isPurged: (r.isPurged === 1 || r.isPurged === true) ? 1 : 0,
      isOnHold: r.isOnHold === true || r.isOnHold === 1 || r.holdStatus === "ACTIVE",
      holdReason: r.holdReason || null,
      sensitivity: r.sensitivityLevel || r.sensitivity || "STANDARD"
    }));
  },

  async getUserLegalHolds(userId) {
    if (this.mode === "mock") {
      const now = new Date();
      return window.AuroraComplianceEngine.state.legalHolds.filter(h => {
        if (h.status !== "ACTIVE") return false;
        if (h.userId !== userId) return false;
        const start = new Date(h.startsAt);
        if (start > now) return false;
        if (h.endsAt && new Date(h.endsAt) <= now) return false;
        return true;
      });
    }

    // Live mode: For admin, query /admin/legal-holds. For users, derive from user data records
    try {
      const currentUser = await this.getCurrentUser();
      if (currentUser.role === "ADMIN") {
        const holds = await this.getLegalHolds();
        return holds.filter(h => h.userId === userId && h.status === "ACTIVE");
      } else {
        const data = await this.getUserData(userId);
        const heldItems = data.filter(d => d.isOnHold);
        if (heldItems.length === 0) return [];
        return heldItems.map((d, index) => ({
          id: index + 1,
          userId,
          scope: "RECORD_LEVEL",
          categoryCode: d.categoryCode,
          reason: d.holdReason || "Statutory Judicial Freeze",
          status: "ACTIVE"
        }));
      }
    } catch (e) {
      return [];
    }
  },

  async getUserRequests(userId) {
    if (this.mode === "mock") {
      const requests = window.AuroraComplianceEngine.state.requests.filter(r => r.userId === userId);
      return requests.map(req => {
        const items = window.AuroraComplianceEngine.state.requestItems.filter(i => i.requestId === req.id);
        return {
          ...req,
          totalItems: items.length,
          approvedItems: items.filter(i => i.status === "APPROVED").length,
          retainedItems: items.filter(i => i.status === "RETAINED").length,
          purgedItems: items.filter(i => i.status === "PURGED").length,
          items
        };
      });
    }

    // Live mode: Normal user uses canonical /user/requests; Admin uses /admin/requests?userId=
    let rawRequests;
    const currentUser = await this.getCurrentUser();
    if (currentUser.role === "ADMIN" && userId && userId !== currentUser.id) {
      const res = await this.request("GET", `/admin/requests?userId=${userId}`);
      const list = res && res.requests ? res.requests : (Array.isArray(res) ? res : []);
      // Enrich each request with item decisions if items are not included in summary
      rawRequests = await Promise.all(list.map(async (r) => {
        if (!r.items || r.items.length === 0) {
          try {
            const detail = await this.getRequestDetails(r.requestId || r.id);
            if (detail && detail.items && detail.items.length > 0) {
              return { ...r, items: detail.items };
            }
          } catch (e) {
            // fallback gracefully
          }
        }
        return r;
      }));
    } else {
      const res = await this.request("GET", "/user/requests");
      rawRequests = res && res.requests ? res.requests : (Array.isArray(res) ? res : []);
    }
    return rawRequests.map(r => ({
      id: r.requestId || r.id,
      requestId: r.requestId || r.id,
      userId: r.userId,
      date: r.requestedAt || r.requestDate || r.date,
      requestedAt: r.requestedAt || r.requestDate,
      status: r.status || r.requestStatus,
      reason: r.reason,
      notes: r.processingNotes || r.notes || null,
      totalItems: r.totalItems || (r.items ? r.items.length : 0),
      approvedItems: r.approvedItems || 0,
      retainedItems: r.retainedItems || 0,
      purgedItems: r.purgedItems || 0,
      pendingItems: r.pendingItems || 0,
      items: (r.items || []).map(i => ({
        id: i.requestItemId || i.id,
        requestItemId: i.requestItemId || i.id,
        dataId: i.dataId,
        categoryCode: i.categoryCode,
        status: i.status || i.itemStatus || i.complianceDecision,
        decisionReason: i.decisionReason || "Evaluated by compliance rules"
      }))
    }));
  },

  async submitDeletionRequest(userId, reason) {
    const activeCaller = await this.getCurrentUser();
    if (activeCaller && activeCaller.role === "ADMIN") {
      throw new Error("Access denied: Administrator inspection sessions are strictly READ-ONLY. Administrators cannot submit erasure requests from the User Portal.");
    }

    if (this.mode === "mock") {
      return window.AuroraComplianceEngine.submitDeletionRequest(userId, reason);
    }

    // Ensure valid, active session token for the requesting persona
    await this.ensureAuthenticated(userId);

    try {
      // Live mode: Call canonical POST /user/requests (session-derived identity)
      const res = await this.request("POST", "/user/requests", { reason });
      return {
        id: res.requestId || res.id,
        requestId: res.requestId || res.id,
        status: res.status || "PENDING",
        ...res
      };
    } catch (err) {
      // If session expired or invalidated (401), re-authenticate and retry once
      if (err.status === 401) {
        await this.ensureAuthenticated(userId, true);
        const retryRes = await this.request("POST", "/user/requests", { reason });
        return {
          id: retryRes.requestId || retryRes.id,
          requestId: retryRes.requestId || retryRes.id,
          status: retryRes.status || "PENDING",
          ...retryRes
        };
      }
      throw err;
    }
  },

  // -------------------------------------------------------------------
  // 3. Compliance Admin Panel Operations
  // -------------------------------------------------------------------
  async getAllRequests() {
    if (this.mode === "mock") {
      const requests = window.AuroraComplianceEngine.state.requests;
      const users = window.AuroraComplianceEngine.state.users;
      const items = window.AuroraComplianceEngine.state.requestItems;

      return requests.map(req => {
        const user = users.find(u => u.id === req.userId) || { name: "Unknown", email: "N/A" };
        const reqItems = items.filter(i => i.requestId === req.id);
        return {
          ...req,
          userName: user.name,
          userEmail: user.email,
          totalItems: reqItems.length,
          approvedItems: reqItems.filter(i => i.status === "APPROVED").length,
          retainedItems: reqItems.filter(i => i.status === "RETAINED").length,
          purgedItems: reqItems.filter(i => i.status === "PURGED").length,
          pendingItems: reqItems.filter(i => i.status === "PENDING").length
        };
      });
    }

    const res = await this.request("GET", "/admin/requests");
    const rawList = Array.isArray(res) ? res : (res && res.requests ? res.requests : []);
    return rawList.map(r => ({
      id: r.requestId || r.id,
      requestId: r.requestId || r.id,
      userId: r.userId,
      userName: r.userName || `User #${r.userId}`,
      userEmail: r.userEmail || "N/A",
      date: r.requestDate || r.requestedAt,
      requestDate: r.requestDate || r.requestedAt,
      status: r.status || r.requestStatus,
      reason: r.reason,
      totalItems: r.totalItems || 0,
      approvedItems: r.approvedItems || 0,
      retainedItems: r.retainedItems || 0,
      purgedItems: r.purgedItems || 0,
      pendingItems: r.pendingItems || 0
    }));
  },

  async getRequestDetails(requestId) {
    if (this.mode === "mock") {
      const req = window.AuroraComplianceEngine.state.requests.find(r => r.id === requestId);
      if (!req) return null;
      const user = window.AuroraComplianceEngine.state.users.find(u => u.id === req.userId);
      const items = window.AuroraComplianceEngine.state.requestItems.filter(i => i.requestId === requestId);
      const userData = window.AuroraComplianceEngine.state.userData;
      const categories = window.AuroraComplianceEngine.state.categories;

      const itemsWithDetails = items.map(item => {
        const raw = userData.find(d => d.id === item.dataId) || {};
        const cat = categories.find(c => c.code === item.categoryCode) || {};
        return {
          ...item,
          dataValue: raw.value,
          anchorDate: raw.anchorDate,
          categoryName: cat.name,
          sensitivity: cat.sensitivity
        };
      });

      return {
        ...req,
        user,
        items: itemsWithDetails
      };
    }

    const res = await this.request("GET", `/admin/requests/${requestId}`);
    if (!res) return null;

    const rawItems = res.items || [];
    return {
      id: res.requestId || res.id,
      requestId: res.requestId || res.id,
      userId: res.userId,
      user: {
        id: res.userId,
        name: res.userName || `User #${res.userId}`,
        email: res.userEmail || "N/A"
      },
      status: res.status || res.requestStatus,
      reason: res.reason,
      date: res.requestDate || res.requestedAt,
      requestedAt: res.requestedAt || res.requestDate,
      notes: res.processingNotes || res.notes,
      items: rawItems.map(i => ({
        id: i.requestItemId || i.id,
        requestItemId: i.requestItemId || i.id,
        dataId: i.dataId,
        categoryCode: i.categoryCode,
        categoryName: i.categoryName || i.categoryCode,
        dataValue: i.dataValue || i.value || "",
        value: i.dataValue || i.value || "",
        anchorDate: i.anchorDate,
        status: i.status || i.itemStatus,
        decisionReason: i.decisionReason || "Awaiting multi-gate evaluation",
        sensitivity: i.sensitivity || "STANDARD"
      }))
    };
  },

  async evaluateRequest(requestId, adminId) {
    if (this.mode === "mock") {
      return window.AuroraComplianceEngine.evaluateRequest(requestId, adminId);
    }
    // Live mode: POST /admin/requests/{id}/evaluate (admin session-derived)
    const res = await this.request("POST", `/admin/requests/${requestId}/evaluate`);
    return {
      ...res,
      approvedCount: res.approvedItems !== undefined ? res.approvedItems : res.approvedCount,
      retainedCount: res.retainedItems !== undefined ? res.retainedItems : res.retainedCount
    };
  },

  async processRequest(requestId, adminId, dryRun = true) {
    if (this.mode === "mock") {
      return window.AuroraComplianceEngine.processRequest(requestId, adminId, dryRun);
    }
    // Live mode: POST /admin/requests/{id}/process with explicit dryRun boolean
    const res = await this.request("POST", `/admin/requests/${requestId}/process`, {
      dryRun: Boolean(dryRun)
    });
    return {
      ...res,
      dryRun: res.dryRun,
      purgeCandidates: res.purgedItems !== undefined ? res.purgedItems : res.purgeCandidates,
      retainedItems: res.preservedItems !== undefined ? res.preservedItems : res.retainedItems,
      message: res.message
    };
  },

  // -------------------------------------------------------------------
  // 4. Statutory Retention Policies (9 Categories)
  // -------------------------------------------------------------------
  async getRetentionRules() {
    if (this.mode === "mock") {
      const rules = window.AuroraComplianceEngine.state.rules;
      const categories = window.AuroraComplianceEngine.state.categories;
      return rules.map(rule => {
        const cat = categories.find(c => c.code === rule.categoryCode) || {};
        return {
          ...rule,
          categoryName: cat.name,
          sensitivity: cat.sensitivity,
          description: cat.description,
          defaultDays: cat.defaultRetentionDays
        };
      });
    }

    const res = await this.request("GET", "/admin/retention-rules");
    const rawList = Array.isArray(res) ? res : (res && res.rules ? res.rules : []);
    return rawList.map(r => ({
      categoryCode: r.categoryCode,
      categoryName: r.categoryName || r.categoryCode,
      sensitivity: r.sensitivityLevel || r.sensitivity || "STANDARD",
      retentionDays: r.currentRetentionDays !== undefined ? r.currentRetentionDays : (r.retentionDays || 365),
      defaultDays: r.defaultRetentionDays || 365,
      legalBasis: r.legalBasis || "Statutory Mandate",
      policyPurpose: r.policyPurpose || "Compliance policy",
      description: r.policyPurpose || r.legalBasis,
      isActive: r.isActive !== undefined ? r.isActive : 1,
      updatedAt: r.updatedAt,
      updatedByName: r.updatedByName || "Compliance Officer"
    }));
  },

  async updateRetentionRule(categoryCode, retentionDays, adminId, reason) {
    if (this.mode === "mock") {
      return window.AuroraComplianceEngine.updateRetentionRule(categoryCode, retentionDays, adminId, reason);
    }
    return await this.request("PUT", `/admin/retention-rules/${categoryCode}`, {
      retentionDays: Number(retentionDays),
      isActive: 1,
      updateReason: reason
    });
  },

  // -------------------------------------------------------------------
  // 5. Judicial & Regulatory Legal Holds
  // -------------------------------------------------------------------
  async getLegalHolds() {
    if (this.mode === "mock") {
      const holds = window.AuroraComplianceEngine.state.legalHolds;
      const users = window.AuroraComplianceEngine.state.users;
      return holds.map(hold => {
        const user = users.find(u => u.id === hold.userId) || { name: "User #" + hold.userId, email: "N/A" };
        const creator = users.find(u => u.id === hold.createdBy) || { name: "Admin #" + hold.createdBy };
        const releaser = hold.releasedBy ? (users.find(u => u.id === hold.releasedBy) || { name: "Admin #" + hold.releasedBy }) : null;
        return {
          ...hold,
          userName: user.name,
          userEmail: user.email,
          creatorName: creator.name,
          releaserName: releaser ? releaser.name : null
        };
      });
    }

    const res = await this.request("GET", "/admin/legal-holds");
    const rawList = Array.isArray(res) ? res : (res && res.holds ? res.holds : []);
    return rawList.map(h => ({
      id: h.holdId || h.id,
      holdId: h.holdId || h.id,
      userId: h.userId,
      userName: h.userName || `User #${h.userId}`,
      userEmail: h.userEmail || "",
      scope: h.holdScope || h.scope,
      categoryCode: h.categoryCode || null,
      dataId: h.dataId || null,
      reason: h.holdReason || h.reason,
      status: h.holdStatus || h.status,
      startsAt: h.startsAt,
      endsAt: h.endsAt,
      creatorName: h.createdByName || `Admin #${h.createdBy}`,
      releaserName: h.releasedByName || (h.releasedBy ? `Admin #${h.releasedBy}` : null)
    }));
  },

  async createLegalHold(userId, scope, categoryCode, dataId, reason, adminId) {
    if (this.mode === "mock") {
      return window.AuroraComplianceEngine.createLegalHold(userId, scope, categoryCode, dataId, reason, adminId);
    }
    return await this.request("POST", "/admin/legal-holds", {
      userId: Number(userId),
      scope: scope,
      holdScope: scope,
      categoryCode: categoryCode || null,
      dataId: dataId ? Number(dataId) : null,
      reason: reason,
      holdReason: reason
    });
  },

  async releaseLegalHold(holdId, adminId, releaseReason) {
    if (this.mode === "mock") {
      return window.AuroraComplianceEngine.releaseLegalHold(holdId, adminId, releaseReason);
    }
    return await this.request("POST", `/admin/legal-holds/${holdId}/release`, {
      releaseReason,
      reason: releaseReason
    });
  },

  // -------------------------------------------------------------------
  // 6. Immutable Compliance Audit Trail
  // -------------------------------------------------------------------
  async getAuditLogs() {
    if (this.mode === "mock") {
      const logs = window.AuroraComplianceEngine.state.auditLogs;
      const users = window.AuroraComplianceEngine.state.users;
      return logs.map(log => {
        const actor = users.find(u => u.id === log.actorUserId) || { name: log.actorUserId ? "User #" + log.actorUserId : "System", role: "SYSTEM" };
        const affected = users.find(u => u.id === log.affectedUserId) || { name: log.affectedUserId ? "User #" + log.affectedUserId : "None" };
        return {
          ...log,
          actorName: actor.name,
          actorRole: actor.role,
          affectedName: affected.name
        };
      });
    }

    const res = await this.request("GET", "/admin/audit-logs?limit=150");
    const rawList = res && res.logs ? res.logs : (Array.isArray(res) ? res : []);
    return rawList.map(l => ({
      id: l.logId || l.id,
      timestamp: l.timestamp || l.actionTimestamp,
      actionType: l.actionType,
      actorName: l.actorName || (l.actorUserId ? `User #${l.actorUserId}` : "SYSTEM"),
      actorRole: l.actorRole || "SYSTEM",
      affectedName: l.affectedName || (l.affectedUserId ? `User #${l.affectedUserId}` : "N/A"),
      actionDetails: l.actionDetails || "",
      reason: l.actionReason || l.reason || ""
    }));
  },

  // -------------------------------------------------------------------
  // 7. Executive Dashboard KPIs
  // -------------------------------------------------------------------
  async getDashboardKPIs() {
    if (this.mode === "mock") {
      const state = window.AuroraComplianceEngine.state;
      const totalRequests = state.requests.length;
      const totalItems = state.requestItems.length;
      const approvedItems = state.requestItems.filter(i => i.status === "APPROVED").length;
      const retainedItems = state.requestItems.filter(i => i.status === "RETAINED").length;
      const purgedItems = state.requestItems.filter(i => i.status === "PURGED").length;
      const activeHolds = state.legalHolds.filter(h => h.status === "ACTIVE").length;

      return {
        totalRequests,
        totalItems,
        approvedItems,
        retainedItems,
        purgedItems,
        activeHolds
      };
    }

    const res = await this.request("GET", "/admin/kpis");
    return {
      totalRequests: res.totalRequests || 0,
      totalItems: res.totalItems || 0,
      approvedItems: res.approvedItems || 0,
      retainedItems: res.retainedItems || 0,
      purgedItems: res.purgedItems || 0,
      activeHolds: res.activeHolds !== undefined ? res.activeHolds : (res.activeLegalHolds || 0)
    };
  },

  resetSeedData() {
    if (this.mode === "mock") {
      window.AuroraComplianceEngine.resetToSeed();
    } else {
      this.clearSession();
      if (typeof showToast === "function") {
        showToast("Client session tokens cleared. Live Oracle 26ai database records, retention rules, and audit ledgers remain fully preserved.", "info");
      }
    }
  },

  // -------------------------------------------------------------------
  // 8. Universal Mode UI Mount & Health Synchronization
  // -------------------------------------------------------------------
  async initModeUI() {
    const strip = document.querySelector(".demo-top-strip");
    if (!strip) return;

    const isLive = this.mode === "live";
    if (isLive) {
      strip.classList.add("live-mode");
    } else {
      strip.classList.remove("live-mode");
    }

    const indicatorHtml = isLive
      ? `<div style="display: flex; align-items: center; gap: 0.65rem;">
           <span class="demo-indicator live-mode">LIVE ORACLE 26ai</span>
           <span class="demo-strip-desc" style="color: #A7F3D0;">Java REST Service • Oracle FREEPDB1 (AURORA_APP)</span>
         </div>`
      : `<div style="display: flex; align-items: center; gap: 0.65rem;">
           <span class="demo-indicator">DEMO MODE</span>
           <span class="demo-strip-desc" style="color: #94A3B8;">In-Memory Compliance Engine Simulator • Zero DB Mutation</span>
         </div>`;

    const rightHtml = `
      <div style="display: flex; align-items: center; gap: 0.75rem;">
        <span id="backendHealthBadge" class="backend-status-pill ${isLive ? 'up' : 'simulated'}">
          ${isLive ? 'Probing Oracle...' : 'Simulated Active'}
        </span>
        <button class="mode-toggle-btn" onclick="window.AuroraAPI.toggleMode()" title="Toggle between live Oracle database backend and in-memory mock simulator">
          ${isLive ? 'Switch to Mock Mode' : 'Switch to Live Mode'}
        </button>
      </div>
    `;

    strip.innerHTML = indicatorHtml + rightHtml;

    if (isLive) {
      const health = await this.checkBackendHealth();
      const badge = document.getElementById("backendHealthBadge");
      if (badge) {
        if (health.status === "UP" && health.database === "CONNECTED") {
          badge.className = "backend-status-pill up";
          badge.textContent = "Oracle: Connected";
        } else {
          badge.className = "backend-status-pill down";
          badge.textContent = `Backend: ${health.status || 'Offline'}`;
        }
      }
    }
  }
};

window.AuroraAPI = AuroraAPI;
window.SYNTHETIC_CREDENTIALS = SYNTHETIC_CREDENTIALS;
