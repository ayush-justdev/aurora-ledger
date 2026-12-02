/* ====================================================================
   AURORA LEDGER — COMPLIANCE ADMIN PANEL CONTROLLER (LIVE & DEMO MODES)
   ==================================================================== */

document.addEventListener("DOMContentLoaded", async () => {
  await initAdminPanel();
});

let currentAdmin = null;
let activeRequestId = 1; // Default selected request
let currentInspectedUserId = null; // Currently inspected user ID for cross-portal navigation
let cachedUsers = null; // In-memory cache for dynamic inspection context labels

async function initAdminPanel() {
  await window.AuroraAPI.initModeUI();

  const mode = window.AuroraAPI.getMode();
  if (mode === "mock") {
    hideFirebaseAuthGate();
    try {
      currentAdmin = await window.AuroraAPI.getCurrentUser();
    } catch (e) {
      await window.AuroraAPI.setCurrentUser(9);
      currentAdmin = await window.AuroraAPI.getCurrentUser();
    }
    if (!currentAdmin || currentAdmin.role !== "ADMIN") {
      await window.AuroraAPI.setCurrentUser(9);
      currentAdmin = await window.AuroraAPI.getCurrentUser();
    }
    await bootAuthorizedAdminWorkspace();
    return;
  }

  // Live Mode: Strictly require Firebase-authenticated ADMIN session (never fall back to synthetic admin credentials)
  const sessionUser = await window.AuroraAPI.getAuthenticatedSessionInfo();
  if (sessionUser && sessionUser.role === "ADMIN" && sessionUser.authProvider === "FIREBASE") {
    currentAdmin = sessionUser;
    hideFirebaseAuthGate();
    await bootAuthorizedAdminWorkspace();
    return;
  }

  await showFirebaseAuthGate();
}

async function bootAuthorizedAdminWorkspace() {
  const storedInspectId = sessionStorage.getItem("aurora_inspect_user_id");
  if (storedInspectId && /^\d+$/.test(storedInspectId.trim())) {
    currentInspectedUserId = parseInt(storedInspectId.trim(), 10);
  }
  updateUserPortalNavButton();

  renderAdminHeader();
  renderAdminPicker();
  setupTabs();

  await refreshDashboardStats();
  await loadRequests();
  await loadUsersDirectory();
  await loadRetentionRules();
  await loadLegalHolds();
  await loadAuditTrail();
}

async function showFirebaseAuthGate() {
  const gate = document.getElementById("adminFirebaseAuthGate");
  const setupBox = document.getElementById("firebaseSetupNotice");
  const errorBox = document.getElementById("firebaseAuthError");
  const emailBtn = document.getElementById("firebaseEmailSignInBtn");
  const googleBtn = document.getElementById("firebaseGoogleSignInBtn");

  if (errorBox) {
    errorBox.style.display = "none";
    errorBox.textContent = "";
  }
  if (gate) {
    gate.style.display = "flex";
  }

  const cfg = window.AuroraFirebaseAdminAuth
    ? await window.AuroraFirebaseAdminAuth.resolveFirebaseConfig()
    : { configured: false };

  const isConfigured = Boolean(cfg && cfg.configured);
  if (setupBox) {
    setupBox.style.display = isConfigured ? "none" : "block";
  }
  if (emailBtn) emailBtn.disabled = !isConfigured;
  if (googleBtn) googleBtn.disabled = !isConfigured;
}

function hideFirebaseAuthGate() {
  const gate = document.getElementById("adminFirebaseAuthGate");
  if (gate) {
    gate.style.display = "none";
  }
}

function setFirebaseAuthGateError(message) {
  const errorBox = document.getElementById("firebaseAuthError");
  if (!errorBox) return;
  if (message) {
    errorBox.textContent = message;
    errorBox.style.display = "block";
  } else {
    errorBox.textContent = "";
    errorBox.style.display = "none";
  }
}

async function handleFirebaseEmailSignIn(e) {
  e.preventDefault();
  setFirebaseAuthGateError("");
  const emailInput = document.getElementById("firebaseAdminEmail");
  const passInput = document.getElementById("firebaseAdminPassword");
  const emailBtn = document.getElementById("firebaseEmailSignInBtn");
  const email = emailInput ? emailInput.value.trim() : "";
  const password = passInput ? passInput.value : "";

  if (!email || !password) {
    setFirebaseAuthGateError("Administrator email and password are required.");
    return;
  }

  if (emailBtn) {
    emailBtn.disabled = true;
    emailBtn.textContent = "Verifying with Firebase...";
  }
  try {
    const res = await window.AuroraFirebaseAdminAuth.signInWithEmail(email, password);
    currentAdmin = {
      id: res.user.userId,
      userId: res.user.userId,
      name: res.user.fullName,
      fullName: res.user.fullName,
      email: res.user.email,
      role: res.user.role,
      authProvider: res.user.authProvider || "FIREBASE"
    };
    hideFirebaseAuthGate();
    await bootAuthorizedAdminWorkspace();
    showToast(`Authenticated as ${currentAdmin.name} via Firebase`, "success");
  } catch (err) {
    const msg = window.AuroraFirebaseAdminAuth
      ? window.AuroraFirebaseAdminAuth.formatFirebaseError(err)
      : (err.message || "Firebase sign-in failed.");
    setFirebaseAuthGateError(msg);
  } finally {
    if (emailBtn) {
      emailBtn.disabled = false;
      emailBtn.textContent = "Sign In with Firebase Email";
    }
  }
}
window.handleFirebaseEmailSignIn = handleFirebaseEmailSignIn;

async function handleFirebaseGoogleSignIn() {
  setFirebaseAuthGateError("");
  const googleBtn = document.getElementById("firebaseGoogleSignInBtn");
  if (googleBtn) {
    googleBtn.disabled = true;
    googleBtn.textContent = "Connecting to Google...";
  }
  try {
    const res = await window.AuroraFirebaseAdminAuth.signInWithGoogle();
    currentAdmin = {
      id: res.user.userId,
      userId: res.user.userId,
      name: res.user.fullName,
      fullName: res.user.fullName,
      email: res.user.email,
      role: res.user.role,
      authProvider: res.user.authProvider || "FIREBASE"
    };
    hideFirebaseAuthGate();
    await bootAuthorizedAdminWorkspace();
    showToast(`Authenticated as ${currentAdmin.name} via Firebase Google Sign-In`, "success");
  } catch (err) {
    const msg = window.AuroraFirebaseAdminAuth
      ? window.AuroraFirebaseAdminAuth.formatFirebaseError(err)
      : (err.message || "Google sign-in failed.");
    setFirebaseAuthGateError(msg);
  } finally {
    if (googleBtn) {
      googleBtn.disabled = false;
      googleBtn.textContent = "Sign In with Google (Firebase)";
    }
  }
}
window.handleFirebaseGoogleSignIn = handleFirebaseGoogleSignIn;

async function handleLogout() {
  if (window.AuroraFirebaseAdminAuth) {
    await window.AuroraFirebaseAdminAuth.signOutFirebase();
  }
  await window.AuroraAPI.logout();
  window.location.href = "../index.html";
}
window.handleLogout = handleLogout;

function renderAdminHeader() {
  document.getElementById("adminNameDisplay").textContent = currentAdmin.name;
  document.getElementById("adminEmailDisplay").textContent = currentAdmin.email;
  const providerBadge = document.getElementById("adminAuthProviderBadge");
  if (providerBadge) {
    providerBadge.style.display = (window.AuroraAPI.getMode() === "live" && currentAdmin.authProvider === "FIREBASE")
      ? "inline-flex"
      : "none";
  }
}

function renderAdminPicker() {
  const select = document.getElementById("adminSelect");
  if (!select) return;

  // Disable one-click passwordless persona switching in Live Mode when Firebase Auth is active
  if (window.AuroraAPI.getMode() === "live") {
    select.style.display = "none";
    return;
  }
  select.style.display = "block";
  const admins = [
    { id: 9, name: "AYUSH THAKUR", email: "ayush.thakur@aurora.local" },
    { id: 10, name: "SRUSHTI VARADE", email: "srushti.varade@aurora.local" }
  ];

  select.innerHTML = admins.map(a => `
    <option value="${a.id}" ${a.id === currentAdmin.id ? 'selected' : ''}>
      ${a.name} (${a.email})
    </option>
  `).join("");

  select.addEventListener("change", async (e) => {
    const id = parseInt(e.target.value, 10);
    try {
      await window.AuroraAPI.setCurrentUser(id);
      currentAdmin = await window.AuroraAPI.getCurrentUser();
      renderAdminHeader();
      showToast(`Switched active auditor persona to ${currentAdmin.name}`, "info");
    } catch (err) {
      alert("Error switching auditor persona: " + err.message);
    }
  });
}

function setupTabs() {
  const tabBtns = document.querySelectorAll(".tab-btn");
  tabBtns.forEach(btn => {
    btn.addEventListener("click", () => {
      tabBtns.forEach(b => b.classList.remove("active"));
      document.querySelectorAll(".tab-pane").forEach(p => p.style.display = "none");
      
      btn.classList.add("active");
      const targetPane = document.getElementById(btn.dataset.target);
      if (targetPane) targetPane.style.display = "block";
    });
  });
}

function openResetConfirmModal() {
  const m = document.getElementById("resetConfirmModal");
  if (m) {
    m.style.display = "flex";
  } else {
    if (confirm("Reset application state to initial database seed dataset? This will restore original synthetic user data, requests, and rules.")) {
      executeConfirmedReset();
    }
  }
}
window.openResetConfirmModal = openResetConfirmModal;

function closeResetConfirmModal() {
  const m = document.getElementById("resetConfirmModal");
  if (m) m.style.display = "none";
}
window.closeResetConfirmModal = closeResetConfirmModal;

async function executeConfirmedReset() {
  closeResetConfirmModal();
  window.AuroraAPI.resetSeedData();

  // Reset active studio request to factory seed request ID 1
  activeRequestId = 1;

  // Clear and hide execution feedback banner
  const feedbackBox = document.getElementById("studioExecutionFeedback");
  if (feedbackBox) {
    feedbackBox.style.display = "none";
    feedbackBox.innerHTML = "";
  }

  // Clear stale inspection table DOM contents
  const inspectionBody = document.getElementById("inspectedUserDataTableBody");
  if (inspectionBody) {
    inspectionBody.innerHTML = "";
  }
  closeUserDataInspection();

  // Re-verify and refresh Admin session
  if (window.AuroraAPI.getMode() === "live") {
    currentAdmin = null;
    await showFirebaseAuthGate();
    return;
  }

  try {
    currentAdmin = await window.AuroraAPI.getCurrentUser();
    if (!currentAdmin || currentAdmin.role !== "ADMIN") {
      await window.AuroraAPI.setCurrentUser(9);
      currentAdmin = await window.AuroraAPI.getCurrentUser();
    }
    renderAdminHeader();
  } catch (e) {
    console.warn("Admin session refresh after reset:", e);
  }

  // Refresh all dashboard statistics, requests, and tables
  await refreshDashboardStats();
  await loadRequests();
  await loadUsersDirectory();
  await loadRetentionRules();
  await loadLegalHolds();
  await loadAuditTrail();

  showToast("State successfully reset to seed baseline.", "info");
}
window.executeConfirmedReset = executeConfirmedReset;

async function handleResetSeed() {
  openResetConfirmModal();
}
window.handleResetSeed = handleResetSeed;

// 1. KPI Stats
async function refreshDashboardStats() {
  const kpis = await window.AuroraAPI.getDashboardKPIs();
  document.getElementById("kpiTotalRequests").textContent = kpis.totalRequests;
  document.getElementById("kpiApprovedItems").textContent = kpis.approvedItems;
  document.getElementById("kpiRetainedItems").textContent = kpis.retainedItems;
  document.getElementById("kpiPurgedItems").textContent = kpis.purgedItems;
  document.getElementById("kpiActiveHolds").textContent = kpis.activeHolds;

  if (window.AuroraMotion && typeof window.AuroraMotion.initCountUp === 'function') {
    window.AuroraMotion.initCountUp('.stat-value', { duration: 800 });
  }
}

// 2. Deletion Requests & Compliance Studio
async function loadRequests() {
  const requests = await window.AuroraAPI.getAllRequests();
  const tbody = document.getElementById("requestsTableBody");

  if (requests.length === 0) {
    tbody.innerHTML = `
      <tr>
        <td colspan="6" class="empty-state">
          <div class="empty-icon">
            <svg style="width:36px;height:36px;color:var(--text-muted);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>
          </div>
          <div class="empty-title">No Deletion Requests Found</div>
          <p>No synthetic requests exist in the current demo state.</p>
        </td>
      </tr>
    `;
    return;
  }

  tbody.innerHTML = requests.map(req => {
    const date = new Date(req.date).toLocaleDateString();
    let statusClass = "badge-pending";
    if (req.status === "COMPLETED" || req.status === "APPROVED") statusClass = "badge-approved";
    if (req.status === "PROCESSING") statusClass = "badge-processing";
    if (req.status === "REJECTED") statusClass = "badge-rejected";
    if (req.status === "RETAINED") statusClass = "badge-retained";

    const isSelected = req.id === activeRequestId;

    return `
      <tr class="${isSelected ? 'active-studio-row' : ''}">
        <td><strong style="font-family: var(--font-mono); color: var(--brand-primary);">#${req.id}</strong></td>
        <td>
          <strong style="color: var(--text-primary);">${escapeHtml(req.userName)}</strong>
          <div style="font-size: 0.75rem; color: var(--text-muted);">${escapeHtml(req.userEmail)}</div>
        </td>
        <td><span style="font-family: var(--font-mono); font-size: 0.8rem; color: var(--text-secondary);">${date}</span></td>
        <td><span class="badge ${statusClass}">${req.status}</span></td>
        <td>
          <div style="font-size: 0.8rem; display: inline-flex; align-items: center; gap: 0.35rem; background: var(--bg-card); border: 1px solid var(--border-subtle); padding: 0.2rem 0.55rem; border-radius: var(--radius-xs); box-shadow: 0 1px 2px rgba(0,0,0,0.02);">
            <span style="color: var(--status-approved-text); font-weight: 700;">${req.approvedItems} Appr</span> •
            <span style="color: var(--status-retained-text); font-weight: 700;">${req.retainedItems} Ret</span> •
            <span style="color: var(--status-purged-text); font-weight: 700;">${req.purgedItems} Purg</span>
          </div>
        </td>
        <td>
          ${isSelected ? `
            <button class="btn btn-primary btn-sm" onclick="selectRequestForStudio(${req.id})" style="font-weight: 700;">
              <svg style="width:13px;height:13px;margin-right:4px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
              <span>Active in Studio</span>
            </button>
          ` : `
            <button class="btn btn-secondary btn-sm" onclick="selectRequestForStudio(${req.id})">
              <span>Inspect in Studio &rarr;</span>
            </button>
          `}
        </td>
      </tr>
    `;
  }).join("");

  await loadComplianceStudioDetails(activeRequestId);
}

async function selectRequestForStudio(requestId) {
  activeRequestId = requestId;
  await loadRequests();
}
window.selectRequestForStudio = selectRequestForStudio;

async function loadComplianceStudioDetails(requestId) {
  const details = await window.AuroraAPI.getRequestDetails(requestId);
  const container = document.getElementById("studioDetailsContainer");

  if (!details) {
    container.innerHTML = `<div class="empty-state">Select a request from the table above to open Compliance Studio.</div>`;
    return;
  }

  const items = details.items;
  const approvedCount = items.filter(i => i.status === "APPROVED").length;
  const isCompleted = details.status === "COMPLETED";

  const selectedUserId = (details.user && details.user.id) || details.userId;
  if (selectedUserId) {
    currentInspectedUserId = selectedUserId;
    sessionStorage.setItem("aurora_inspect_user_id", currentInspectedUserId.toString());
    const userName = (details.user && details.user.name) || (cachedUsers && (cachedUsers.find(u => u.id === selectedUserId) || {}).name);
    updateUserPortalNavButton(userName);
  }

  container.innerHTML = `
    <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 1rem; flex-wrap: wrap; gap: 0.75rem;">
      <div>
        <h3 style="font-size: 1.2rem; font-weight: 800; color: var(--text-primary);">
          Compliance Studio: Request #${details.id} (${escapeHtml(details.user.name)})
        </h3>
        <p style="font-size: 0.875rem; color: var(--text-secondary); margin-top: 0.25rem;">
          Consumer Justification: <em>"${escapeHtml(details.reason)}"</em>
        </p>
      </div>
      <div style="display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap;">
        <span class="badge ${details.status === 'COMPLETED' ? 'badge-approved' : 'badge-pending'}">${details.status}</span>
        <button class="btn btn-secondary btn-sm" onclick="openInspectedUserPortal(${selectedUserId})" title="Open User Portal for inspected user #${selectedUserId}" style="display: inline-flex; align-items: center; gap: 0.35rem; font-weight: 600;">
          <svg style="width:13px;height:13px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>
          <span>Open in User Portal</span>
          <span>&rarr;</span>
        </button>
      </div>
    </div>

    <div class="table-responsive">
      <table class="data-table" style="font-size: 0.85rem;">
        <thead>
          <tr>
            <th>Data ID</th>
            <th>Category</th>
            <th>Record Value (GDPR Footprint)</th>
            <th>Anchor Date</th>
            <th>Decision Status</th>
            <th>Multi-Gate Legal Rationale</th>
          </tr>
        </thead>
        <tbody>
          ${items.map(item => {
            let badge = "badge-pending";
            if (item.status === "APPROVED") badge = "badge-approved";
            if (item.status === "RETAINED") badge = "badge-retained";
            if (item.status === "PURGED") badge = "badge-purged";

            const anchor = new Date(item.anchorDate).toLocaleDateString();

            return `
              <tr>
                <td><code>#${item.dataId}</code></td>
                <td>
                  <span class="category-pill">
                    ${item.categoryCode}
                  </span>
                </td>
                <td>
                  <strong style="color: ${item.status === 'PURGED' ? 'var(--text-muted)' : 'var(--text-primary)'};">
                    ${escapeHtml(item.dataValue)}
                  </strong>
                </td>
                <td><span style="font-family: var(--font-mono); font-size: 0.8rem;">${anchor}</span></td>
                <td><span class="badge ${badge}">${item.status}</span></td>
                <td style="color: var(--text-secondary); font-size: 0.8rem;">
                  ${escapeHtml(item.decisionReason || 'Awaiting rule gate evaluation')}
                </td>
              </tr>
            `;
          }).join("")}
        </tbody>
      </table>
    </div>

    <!-- Compliance Actions Bar -->
    <div class="studio-actions-bar">
      <div style="font-size: 0.85rem; color: var(--text-muted); flex-grow: 1;">
        Status: <strong>${details.status}</strong> • Purge candidates: <strong>${approvedCount}</strong>
      </div>
      <button class="btn btn-secondary" onclick="handleEvaluateItems(${details.id})" ${isCompleted ? 'disabled' : ''}>
        <svg style="width:14px;height:14px;margin-right:4px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/></svg>
        <span>Step 1: Run Multi-Gate Evaluation</span>
      </button>
      <button class="btn btn-accent" onclick="handleDryRun(${details.id})" ${isCompleted ? 'disabled' : ''}>
        <svg style="width:14px;height:14px;margin-right:4px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <span>Step 2: Simulate Dry-Run (Risk-Free)</span>
      </button>
      <button class="btn btn-danger" onclick="handleLivePurge(${details.id})" ${isCompleted ? 'disabled' : ''}>
        <svg style="width:14px;height:14px;margin-right:4px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><polyline points="9 12 11 14 15 10"/></svg>
        <span>Step 3: Execute Soft-Purge</span>
      </button>
    </div>

    <div id="studioExecutionFeedback" style="display: none;" class="dry-run-preview-box"></div>
  `;
}

async function handleEvaluateItems(requestId) {
  try {
    const res = await window.AuroraAPI.evaluateRequest(requestId, currentAdmin.id);
    const approved = res.approvedCount !== undefined ? res.approvedCount : (res.approvedItems || 0);
    const retained = res.retainedCount !== undefined ? res.retainedCount : (res.retainedItems || 0);
    showToast(`Items evaluated: ${approved} Approved, ${retained} Retained`, "success");
    await refreshDashboardStats();
    await loadRequests();
    await loadAuditTrail();
  } catch (err) {
    const msg = (err.data && (err.data.message || err.data.error)) || err.message;
    alert("Evaluation failed: " + msg);
  }
}
window.handleEvaluateItems = handleEvaluateItems;

async function handleDryRun(requestId) {
  try {
    const res = await window.AuroraAPI.processRequest(requestId, currentAdmin.id, true);
    const box = document.getElementById("studioExecutionFeedback");
    box.style.display = "block";
    const candidates = res.purgeCandidates !== undefined ? res.purgeCandidates : (res.purgedItems || 0);
    const retained = res.retainedItems !== undefined ? res.retainedItems : (res.preservedItems || 0);
    box.innerHTML = `
      <div style="display: flex; align-items: center; gap: 0.5rem; color: var(--status-pending-text); font-weight: 700; margin-bottom: 0.25rem;">
        <svg style="width:16px;height:16px;color:var(--brand-primary);flex-shrink:0;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <span>DRY-RUN AUDIT SIMULATION COMPLETE (DRY_RUN = 'TRUE')</span>
      </div>
      <p style="font-size: 0.85rem; color: var(--text-secondary);">
        Simulated candidate evaluation: <strong>${candidates} items</strong> verified eligible for purge. 
        <strong>${retained} items</strong> verified retained pursuant to statutory law or legal hold. 
        <br><strong style="color: var(--status-approved-text);">ZERO records altered in database.</strong> Simulated dry-run verification only.
      </p>
    `;
    showToast("Dry-run preview simulation completed without modifying records", "info");
    await refreshDashboardStats();
    await loadAuditTrail();
  } catch (err) {
    const msg = (err.data && (err.data.message || err.data.error)) || err.message;
    alert("Dry-run failed: " + msg);
  }
}
window.handleDryRun = handleDryRun;

async function handleLivePurge(requestId) {
  const isLive = window.AuroraAPI.getMode() === "live";
  const confirmMsg = isLive
    ? "CRITICAL COMPLIANCE ACTION REQUIRED (ORACLE AI DATABASE 26ai)\n\n" +
      `You are about to execute live soft-purge on Request #${requestId}.\n\n` +
      "Eligible personal data records approved by statutory evaluation will be permanently soft-purged to [PURGED_RTBF_VERIFIED].\n" +
      "Records protected by statutory retention windows or active legal holds will be preserved.\n" +
      "An immutable audit trail will be logged to AURORA_APP.AUDIT_LOGS.\n\n" +
      "Are you sure you want to execute permanent compliance processing?"
    : "Notice: This is a simulated compliance operation in Demo Mode.\n\n" +
      "Confirming will overwrite eligible synthetic records in local browser storage with [PURGED_RTBF_VERIFIED] " +
      "and create a simulated immutable audit entry.\n\n" +
      "Proceed with simulated soft-purge?";

  const confirmed = confirm(confirmMsg);
  if (!confirmed) {
    return;
  }

  try {
    // Ensure request is evaluated through statutory multi-gate rules first if still pending
    const currentDetails = await window.AuroraAPI.getRequestDetails(requestId);
    if (currentDetails && (currentDetails.status === "PENDING" || (currentDetails.items && currentDetails.items.some(i => i.status === "PENDING")))) {
      showToast("Evaluating statutory retention gates prior to soft-purge...", "info");
      await window.AuroraAPI.evaluateRequest(requestId, currentAdmin.id);
    }

    const res = await window.AuroraAPI.processRequest(requestId, currentAdmin.id, false);
    const box = document.getElementById("studioExecutionFeedback");
    box.style.display = "block";
    box.innerHTML = `
      <div style="display: flex; align-items: center; gap: 0.5rem; color: var(--status-approved-text); font-weight: 700; margin-bottom: 0.25rem;">
        <svg style="width:16px;height:16px;color:var(--status-approved-text);flex-shrink:0;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><polyline points="9 12 11 14 15 10"/></svg>
        <span>${isLive ? 'ORACLE COMPLIANCE SOFT-PURGE COMPLETE (LIVE)' : 'SIMULATED COMPLIANCE SOFT-PURGE COMPLETE'}</span>
      </div>
      <p style="font-size: 0.85rem; color: var(--text-secondary);">
        ${escapeHtml(res.message || "Eligible records soft-purged successfully.")} 
        Records updated to [PURGED_RTBF_VERIFIED]. Immutable audit ledger entry recorded.
      </p>
    `;
    showToast("Compliance soft-purge successfully executed.", "success");
    await refreshDashboardStats();
    await loadRequests();
    await loadAuditTrail();
  } catch (err) {
    const msg = (err.data && (err.data.message || err.data.error)) || err.message;
    alert("Purge failed: " + msg);
  }
}
window.handleLivePurge = handleLivePurge;

// 3. Registered Users & Personal Data Inventory
async function loadUsersDirectory() {
  const users = await window.AuroraAPI.getAllUsers();
  cachedUsers = users;
  if (currentInspectedUserId) {
    const u = users.find(x => x.id === currentInspectedUserId);
    if (u) updateUserPortalNavButton(u.name);
  }
  const tbody = document.getElementById("usersDirectoryTableBody");
  if (!tbody) return;

  tbody.innerHTML = users.map(u => {
    const isSusp = u.status === "SUSPENDED";
    const isAdmin = u.role === "ADMIN";

    return `
      <tr>
        <td><code>#${u.id}</code></td>
        <td>
          <strong>${escapeHtml(u.name)}</strong>
        </td>
        <td><span style="font-family: var(--font-mono); font-size: 0.8rem; color: var(--text-secondary);">${escapeHtml(u.email)}</span></td>
        <td><span class="role-pill ${u.role.toLowerCase()}">${u.role}</span></td>
        <td><span class="badge ${isSusp ? 'badge-hold' : 'badge-approved'}">${u.status}</span></td>
        <td style="font-size: 0.825rem; color: var(--text-secondary); max-width: 320px;">
          ${escapeHtml(u.description)}
        </td>
        <td>
          ${!isAdmin ? `
            <button class="btn btn-secondary btn-sm" onclick="inspectUserData(${u.id})">
              Inspect Data Footprint &rarr;
            </button>
          ` : `
            <span style="font-size: 0.75rem; color: var(--text-muted);">Auditor Account</span>
          `}
        </td>
      </tr>
    `;
  }).join("");
}
window.loadUsersDirectory = loadUsersDirectory;

function updateUserPortalNavButton(targetName) {
  const btn = document.getElementById("userPortalNavBtn");
  if (!btn) return;
  const label = document.getElementById("userPortalNavBtnLabel") || btn.querySelector("span:first-child");
  if (currentInspectedUserId) {
    let displayName = targetName;
    if (!displayName && cachedUsers) {
      const u = cachedUsers.find(user => user.id === currentInspectedUserId);
      if (u) displayName = u.name;
    }
    btn.href = `../user-portal/index.html?inspectUserId=${currentInspectedUserId}`;
    btn.title = displayName
      ? `Open User Portal for inspected user ${displayName} (#${currentInspectedUserId})`
      : `Open User Portal for inspected user #${currentInspectedUserId}`;
    btn.classList.add("btn-primary");
    btn.classList.remove("btn-secondary");
    if (label) {
      label.textContent = displayName
        ? `User Portal — Inspecting ${displayName}`
        : `User Portal — Inspecting User #${currentInspectedUserId}`;
    }
  } else {
    btn.href = "#";
    btn.title = "Open User Privacy Portal (Select a user from Compliance Studio or Directory first)";
    btn.classList.remove("btn-primary");
    btn.classList.add("btn-secondary");
    if (label) {
      label.textContent = "User Portal";
    }
  }
}
window.updateUserPortalNavButton = updateUserPortalNavButton;

function handleNavToUserPortal(e) {
  if (e) e.preventDefault();
  if (currentInspectedUserId) {
    openInspectedUserPortal(currentInspectedUserId);
  } else {
    alert("Please select a specific user from Compliance Studio or the Users Directory first to inspect their User Portal.");
  }
}
window.handleNavToUserPortal = handleNavToUserPortal;

function openInspectedUserPortal(userId) {
  const targetId = userId || currentInspectedUserId;
  if (!targetId) {
    alert("Please select a specific user from Compliance Studio or the Users Directory first to inspect their User Portal.");
    return;
  }
  sessionStorage.setItem("aurora_inspect_user_id", targetId.toString());
  window.location.href = `../user-portal/index.html?inspectUserId=${targetId}`;
}
window.openInspectedUserPortal = openInspectedUserPortal;

async function inspectUserData(userId) {
  const users = await window.AuroraAPI.getAllUsers();
  const targetUser = users.find(u => u.id === userId);
  if (!targetUser) return;

  currentInspectedUserId = userId;
  sessionStorage.setItem("aurora_inspect_user_id", userId.toString());
  updateUserPortalNavButton();

  const items = await window.AuroraAPI.getUserData(userId);
  const panel = document.getElementById("userDataInspectionPanel");
  const tbody = document.getElementById("inspectedUserDataTableBody");
  const nameEl = document.getElementById("inspectedUserName");
  const countEl = document.getElementById("inspectedUserDataCount");

  nameEl.textContent = `${targetUser.name} (${targetUser.email})`;
  countEl.textContent = `${items.length} records`;

  if (items.length === 0) {
    tbody.innerHTML = `
      <tr>
        <td colspan="7" class="empty-state">
          <div class="empty-icon">
            <svg style="width:36px;height:36px;color:var(--text-muted);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M4 20h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.93a2 2 0 0 1-1.66-.9l-.82-1.2A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13c0 1.1.9 2 2 2Z"/><path d="M2 10h20"/></svg>
          </div>
          <div class="empty-title">No Personal Data Records</div>
          <p>No synthetic records exist for this persona.</p>
        </td>
      </tr>
    `;
  } else {
    tbody.innerHTML = items.map(item => {
      const isPurged = item.isPurged === 1;
      const anchor = new Date(item.anchorDate).toLocaleDateString();

      return `
        <tr>
          <td><code>#${item.id}</code></td>
          <td><span class="category-pill">${item.categoryCode}</span></td>
          <td><strong style="color: ${isPurged ? 'var(--text-muted)' : 'var(--text-primary)'};">${escapeHtml(item.value)}</strong></td>
          <td><span style="font-family: var(--font-mono); font-size: 0.8rem;">${anchor}</span></td>
          <td>
            <span style="font-family: var(--font-mono); font-weight: 700;">${item.retentionDays} Days</span>
            <div style="font-size: 0.725rem; color: var(--text-muted);">${escapeHtml(item.legalBasis)}</div>
          </td>
          <td>
            <span class="badge ${isPurged ? 'badge-purged' : 'badge-approved'}">
              ${isPurged ? 'SOFT-PURGED' : 'ACTIVE'}
            </span>
          </td>
          <td>
            ${item.isOnHold && !isPurged ? `
              <span class="badge badge-hold" title="${escapeHtml(item.holdReason || '')}">ACTIVE HOLD</span>
              <div style="font-size: 0.7rem; color: var(--status-hold-text); margin-top: 2px;">${escapeHtml(item.holdReason)}</div>
            ` : `
              <span style="font-size: 0.75rem; color: var(--text-muted);">None (Free)</span>
            `}
          </td>
        </tr>
      `;
    }).join("");
  }

  panel.style.display = "block";
  panel.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}
window.inspectUserData = inspectUserData;

function closeUserDataInspection() {
  const panel = document.getElementById("userDataInspectionPanel");
  if (panel) panel.style.display = "none";
  currentInspectedUserId = null;
  sessionStorage.removeItem("aurora_inspect_user_id");
  updateUserPortalNavButton();
}
window.closeUserDataInspection = closeUserDataInspection;

// 4. Retention Rules Manager
async function loadRetentionRules() {
  const rules = await window.AuroraAPI.getRetentionRules();
  const tbody = document.getElementById("rulesTableBody");

  tbody.innerHTML = rules.map(rule => `
    <tr>
      <td><code>${rule.categoryCode}</code></td>
      <td>
        <strong>${rule.categoryName}</strong>
        <div style="font-size: 0.75rem; color: var(--text-muted);">${escapeHtml(rule.description)}</div>
      </td>
      <td>
        <span class="badge ${rule.sensitivity === 'CONFIDENTIAL' ? 'badge-hold' : (rule.sensitivity === 'SENSITIVE' ? 'badge-retained' : 'badge-pending')}">
          ${rule.sensitivity}
        </span>
      </td>
      <td>
        <strong style="font-family: var(--font-mono); color: var(--brand-primary); font-size: 1rem;">
          ${rule.retentionDays} Days
        </strong>
      </td>
      <td style="font-size: 0.825rem; color: var(--text-secondary);">${escapeHtml(rule.legalBasis)}</td>
      <td style="font-size: 0.825rem; color: var(--text-muted);">${escapeHtml(rule.policyPurpose)}</td>
      <td>
        <button class="btn btn-secondary btn-sm" onclick="openEditRuleModal('${rule.categoryCode}', ${rule.retentionDays})">
          Edit Policy
        </button>
      </td>
    </tr>
  `).join("");
}

function openEditRuleModal(categoryCode, currentDays) {
  document.getElementById("editRuleCategoryCode").value = categoryCode;
  document.getElementById("editRuleDaysInput").value = currentDays;
  document.getElementById("editRuleReasonInput").value = "Periodic compliance calibration";
  document.getElementById("ruleModalTitle").textContent = `Configure Statutory Retention — ${categoryCode}`;
  document.getElementById("editRuleModal").classList.add("active");
}
window.openEditRuleModal = openEditRuleModal;

function closeEditRuleModal() {
  document.getElementById("editRuleModal").classList.remove("active");
}
window.closeEditRuleModal = closeEditRuleModal;

async function handleSaveRetentionRule(e) {
  e.preventDefault();
  const categoryCode = document.getElementById("editRuleCategoryCode").value;
  const days = parseInt(document.getElementById("editRuleDaysInput").value, 10);
  const reason = document.getElementById("editRuleReasonInput").value.trim();

  if (isNaN(days) || days <= 0) {
    alert("Retention days must be a positive number.");
    return;
  }

  try {
    await window.AuroraAPI.updateRetentionRule(categoryCode, days, currentAdmin.id, reason);
    closeEditRuleModal();
    showToast(`Updated ${categoryCode} statutory retention to ${days} days in demo state`, "success");
    await loadRetentionRules();
    await loadAuditTrail();
  } catch (err) {
    alert("Failed to update rule: " + err.message);
  }
}
window.handleSaveRetentionRule = handleSaveRetentionRule;

// 4. Legal Holds
async function loadLegalHolds() {
  const holds = await window.AuroraAPI.getLegalHolds();
  const tbody = document.getElementById("holdsTableBody");

  if (holds.length === 0) {
    tbody.innerHTML = `
      <tr>
        <td colspan="8" class="empty-state">
          <div class="empty-icon">
            <svg style="width:36px;height:36px;color:var(--text-muted);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
          </div>
          <div class="empty-title">No Legal Holds Recorded</div>
          <p>No active or released legal holds exist in the current demo state.</p>
        </td>
      </tr>
    `;
    return;
  }

  tbody.innerHTML = holds.map(hold => {
    const isAct = hold.status === "ACTIVE";
    const startDate = new Date(hold.startsAt).toLocaleDateString();

    return `
      <tr>
        <td><code>#${hold.id}</code></td>
        <td>
          <strong>${escapeHtml(hold.userName)}</strong>
          <div style="font-size: 0.75rem; color: var(--text-muted);">${escapeHtml(hold.userEmail)}</div>
        </td>
        <td><span class="badge badge-pending">${hold.scope}</span></td>
        <td><code>${hold.categoryCode || hold.dataId ? (hold.categoryCode || 'Item #' + hold.dataId) : 'All Categories'}</code></td>
        <td style="font-size: 0.825rem; color: var(--text-secondary);">${escapeHtml(hold.reason)}</td>
        <td><span style="font-family: var(--font-mono); font-size: 0.8rem;">${startDate}</span></td>
        <td>
          <span class="badge ${isAct ? 'badge-hold' : 'badge-purged'}">${hold.status}</span>
        </td>
        <td>
          ${isAct ? `
            <button class="btn btn-danger btn-sm" onclick="openReleaseHoldModal(${hold.id})">
              Lift Hold
            </button>
          ` : `
            <span style="font-size: 0.75rem; color: var(--text-muted);">
              Lifted by ${escapeHtml(hold.releaserName)}
            </span>
          `}
        </td>
      </tr>
    `;
  }).join("");
}

async function openCreateHoldModal() {
  const userSelect = document.getElementById("holdUserSelect");
  let users = [];
  try {
    users = await window.AuroraAPI.getAllUsers();
  } catch (e) {
    users = (window.AuroraComplianceEngine && window.AuroraComplianceEngine.state.users) || [];
  }
  const regularUsers = users.filter(u => u.role === "USER");
  userSelect.innerHTML = regularUsers.map(u => `<option value="${u.id}">${u.name} (${u.email})</option>`).join("");

  const scopeSelect = document.getElementById("holdScopeSelect");
  const categoryGroup = document.getElementById("holdCategoryGroup");
  const categorySelect = document.getElementById("holdCategorySelect");
  const categories = (window.AuroraComplianceEngine && window.AuroraComplianceEngine.state.categories) || [
    { code: "PURCHASE_HISTORY", name: "Invoices & Orders" },
    { code: "BROWSING_HISTORY", name: "Browsing History" },
    { code: "SEARCH_HISTORY", name: "Search Queries" },
    { code: "PHONE", name: "Telephone Number" },
    { code: "ADDRESS", name: "Postal Address" },
    { code: "DATE_OF_BIRTH", name: "Date of Birth" },
    { code: "WISHLIST", name: "Saved Wishlist" },
    { code: "SESSION_HISTORY", name: "Session IP Logs" },
    { code: "NOTIFICATION_PREFERENCES", name: "Notification Preferences" }
  ];

  categorySelect.innerHTML = `
    <option value="">-- Select Category --</option>
    ${categories.map(c => `<option value="${c.code}">${c.code} (${c.name})</option>`).join("")}
  `;

  function syncScopeUI() {
    if (scopeSelect.value === "CATEGORY_LEVEL") {
      categoryGroup.style.display = "block";
      categorySelect.required = true;
    } else {
      categoryGroup.style.display = "none";
      categorySelect.required = false;
      categorySelect.value = "";
    }
  }

  scopeSelect.onchange = syncScopeUI;
  syncScopeUI();

  document.getElementById("createHoldModal").classList.add("active");
}
window.openCreateHoldModal = openCreateHoldModal;

function closeCreateHoldModal() {
  document.getElementById("createHoldModal").classList.remove("active");
}
window.closeCreateHoldModal = closeCreateHoldModal;

async function handleCreateHold(e) {
  e.preventDefault();
  const userId = parseInt(document.getElementById("holdUserSelect").value, 10);
  const scope = document.getElementById("holdScopeSelect").value;
  const categoryCode = document.getElementById("holdCategorySelect").value || null;
  const reason = document.getElementById("holdReasonInput").value.trim();

  if (!reason || reason.length < 5) {
    alert("A substantive legal justification / subpoena docket reference is required (min 5 characters).");
    return;
  }

  if (scope === "CATEGORY_LEVEL" && !categoryCode) {
    alert("Please select a target category for a Category-Level hold.");
    return;
  }

  try {
    await window.AuroraAPI.createLegalHold(userId, scope, categoryCode, null, reason, currentAdmin.id);
    closeCreateHoldModal();
    showToast("Legal Hold enacted successfully!", "success");
    await refreshDashboardStats();
    await loadLegalHolds();
    await loadAuditTrail();
  } catch (err) {
    const msg = (err.data && (err.data.message || err.data.error)) || err.message;
    alert("Failed to enact hold: " + msg);
  }
}
window.handleCreateHold = handleCreateHold;

let targetHoldToRelease = null;
function openReleaseHoldModal(holdId) {
  targetHoldToRelease = holdId;
  document.getElementById("releaseHoldReasonInput").value = "Litigation concluded; subpoena compliance satisfied.";
  document.getElementById("releaseHoldModal").classList.add("active");
}
window.openReleaseHoldModal = openReleaseHoldModal;

function closeReleaseHoldModal() {
  document.getElementById("releaseHoldModal").classList.remove("active");
}
window.closeReleaseHoldModal = closeReleaseHoldModal;

async function handleReleaseHold(e) {
  e.preventDefault();
  const reason = document.getElementById("releaseHoldReasonInput").value.trim();
  if (!reason) {
    alert("Mandatory justification is required to lift a legal hold.");
    return;
  }

  try {
    await window.AuroraAPI.releaseLegalHold(targetHoldToRelease, currentAdmin.id, reason);
    closeReleaseHoldModal();
    showToast("Legal Hold lifted and logged in audit trail.", "info");
    await refreshDashboardStats();
    await loadLegalHolds();
    await loadAuditTrail();
  } catch (err) {
    const msg = (err.data && (err.data.message || err.data.error)) || err.message;
    alert("Failed to release hold: " + msg);
  }
}
window.handleReleaseHold = handleReleaseHold;

// 5. Immutable Audit Trail
async function loadAuditTrail() {
  const logs = await window.AuroraAPI.getAuditLogs();
  const filterType = document.getElementById("auditFilterSelect").value;
  const tbody = document.getElementById("auditTableBody");

  const filtered = filterType === "ALL" ? logs : logs.filter(l => l.actionType === filterType);

  if (filtered.length === 0) {
    tbody.innerHTML = `
      <tr>
        <td colspan="7" class="empty-state">
          <div class="empty-icon">
            <svg style="width:36px;height:36px;color:var(--text-muted);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><polyline points="9 12 11 14 15 10"/></svg>
          </div>
          <div class="empty-title">No Audit Logs Match Filter</div>
          <p>No compliance journal entries match the selected action filter "${filterType}".</p>
        </td>
      </tr>
    `;
    return;
  }

  tbody.innerHTML = filtered.map(log => {
    const time = new Date(log.timestamp).toLocaleString();
    return `
      <tr>
        <td><code>#${log.id}</code></td>
        <td><span style="font-family: var(--font-mono); font-size: 0.775rem;">${time}</span></td>
        <td>
          <span class="audit-badge">${log.actionType}</span>
        </td>
        <td>
          <strong>${escapeHtml(log.actorName)}</strong>
          <span class="role-pill ${log.actorRole.toLowerCase()}">${log.actorRole}</span>
        </td>
        <td>${escapeHtml(log.affectedName)}</td>
        <td style="font-size: 0.825rem; color: var(--text-primary); max-width: 320px;">
          ${escapeHtml(log.actionDetails)}
        </td>
        <td style="font-size: 0.8rem; color: var(--text-muted); font-style: italic;">
          ${escapeHtml(log.reason || 'N/A')}
        </td>
      </tr>
    `;
  }).join("");
}

function showToast(message, type = "info") {
  const container = document.getElementById("toastContainer");
  const toast = document.createElement("div");
  toast.className = `toast toast-${type}`;
  toast.innerHTML = `<span>${message}</span>`;
  container.appendChild(toast);
  setTimeout(() => {
    toast.remove();
  }, 4000);
}
window.showToast = showToast;

function escapeHtml(str) {
  if (!str) return "";
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}
