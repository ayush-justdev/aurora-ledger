/* ====================================================================
   AURORA LEDGER — USER PORTAL CLIENT CONTROLLER (LIVE & DEMO MODES)
   ==================================================================== */

document.addEventListener("DOMContentLoaded", async () => {
  await initUserPortal();
});

let currentUser = null;
let authenticatedUser = null;
let inspectedUser = null;
let isInspectionMode = false;
let currentActiveRequest = null;

async function initUserPortal() {
  await window.AuroraAPI.initModeUI();

  try {
    authenticatedUser = await window.AuroraAPI.getCurrentUser();
  } catch (e) {
    console.warn("Could not get authenticated user, defaulting to persona 1", e);
    await window.AuroraAPI.setCurrentUser(1);
    authenticatedUser = await window.AuroraAPI.getCurrentUser();
  }

  // Handle Admin Inspection Mode vs Normal User session
  if (authenticatedUser.role === "ADMIN") {
    // Check URL search parameter or sessionStorage for target user ID
    const urlParams = new URLSearchParams(window.location.search);
    let targetIdStr = urlParams.get("inspectUserId") || sessionStorage.getItem("aurora_inspect_user_id");

    if (targetIdStr && /^\d+$/.test(targetIdStr.trim())) {
      const targetId = parseInt(targetIdStr.trim(), 10);
      const allUsers = await window.AuroraAPI.getAllUsers();
      const foundUser = allUsers.find(u => u.id === targetId);

      if (foundUser) {
        isInspectionMode = true;
        inspectedUser = foundUser;
        currentUser = foundUser;
        sessionStorage.setItem("aurora_inspect_user_id", targetId.toString());
      } else {
        renderNoUserSelectedState(`Selected user #${targetId} was not found in the directory.`);
        return;
      }
    } else {
      // Admin entered without selecting a specific user: Show clear message rather than defaulting to user 5
      renderNoUserSelectedState();
      return;
    }
  } else {
    // Normal User session: Never allow inspection mode; clear any stored inspection ID
    isInspectionMode = false;
    inspectedUser = null;
    currentUser = authenticatedUser;
    sessionStorage.removeItem("aurora_inspect_user_id");
  }

  if (isInspectionMode) {
    const resetBtn = document.querySelector('button[onclick="openResetConfirmModal()"]');
    if (resetBtn) {
      resetBtn.disabled = true;
      resetBtn.title = "Database reset is disabled during read-only inspection mode.";
      resetBtn.style.opacity = "0.5";
      resetBtn.style.cursor = "not-allowed";
    }
  }

  renderInspectionBanner();
  renderUserProfileHeader();
  renderActivePersonaDetails();
  await renderLegalHoldAdvisory();
  await loadPersonalDataFootprint();
  await loadUserRequests();
}

function renderInspectionBanner() {
  let banner = document.getElementById("auditorInspectionBanner");
  if (!isInspectionMode) {
    if (banner) banner.remove();
    return;
  }

  if (!banner) {
    banner = document.createElement("div");
    banner.id = "auditorInspectionBanner";
    const mainWrapper = document.querySelector(".main-wrapper");
    if (mainWrapper) {
      mainWrapper.insertBefore(banner, mainWrapper.firstChild);
    }
  }

  banner.className = "admin-inspection-banner";
  banner.innerHTML = `
    <div style="display: flex; align-items: center; gap: 0.75rem; flex-wrap: wrap;">
      <span class="badge badge-hold" style="font-size: 0.72rem; letter-spacing: 0.04em; font-weight: 700; text-transform: uppercase;">
        ADMINISTRATOR INSPECTION MODE &bull; AUDITOR INSPECTION (READ-ONLY)
      </span>
      <span style="font-size: 0.875rem; color: var(--text-primary); font-weight: 500;">
        Reviewing <strong>${escapeHtml(inspectedUser.name)}</strong>'s account &mdash; <strong style="color: var(--brand-warning);">READ ONLY</strong>
        <code style="font-size: 0.775rem; margin-left: 0.35rem; font-family: var(--font-mono); background: var(--bg-subtle); padding: 0.15rem 0.4rem; border-radius: var(--radius-xs); border: 1px solid var(--border-card);">(Account #${inspectedUser.id})</code>
      </span>
      <span style="font-size: 0.775rem; color: var(--text-muted);">
        &bull; Authorized Officer: <strong>${escapeHtml(authenticatedUser.name)}</strong>
      </span>
    </div>
    <div style="display: flex; align-items: center; gap: 0.5rem;">
      <a href="../admin-panel/index.html" class="btn btn-secondary btn-sm" style="font-weight: 600; display: inline-flex; align-items: center; gap: 0.35rem;">
        <span>&larr; Return to Admin Panel</span>
      </a>
    </div>
  `;
}

function renderNoUserSelectedState(customMessage) {
  const mainWrapper = document.querySelector(".main-wrapper");
  if (!mainWrapper) return;
  mainWrapper.innerHTML = `
    <div class="content-card" style="text-align: center; padding: 3.5rem 1.5rem; margin-top: 2rem; max-width: 650px; margin-left: auto; margin-right: auto;">
      <div style="width: 56px; height: 56px; margin: 0 auto 1.25rem; border-radius: 50%; background: rgba(59, 130, 246, 0.1); display: flex; align-items: center; justify-content: center; color: var(--brand-primary);">
        <svg style="width: 28px; height: 28px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>
      </div>
      <h3 style="font-size: 1.35rem; font-weight: 700; color: var(--text-primary); margin-bottom: 0.5rem;">
        No Data Subject Selected for Inspection
      </h3>
      <p style="color: var(--text-secondary); margin: 0 auto 1.5rem; font-size: 0.925rem; line-height: 1.6;">
        ${customMessage ? escapeHtml(customMessage) : `You are authenticated as Compliance Officer <strong>${escapeHtml(authenticatedUser.name)}</strong>. To inspect a personal data footprint, please select a specific user from the Users Directory in the Admin Compliance Panel.`}
      </p>
      <div style="display: flex; justify-content: center; gap: 0.75rem;">
        <a href="../admin-panel/index.html" class="btn btn-primary" style="display: inline-flex; align-items: center; gap: 0.5rem; font-weight: 600;">
          <span>&larr; Return to Admin Compliance Panel</span>
        </a>
      </div>
    </div>
  `;
}

async function handleLogout() {
  await window.AuroraAPI.logout();
  window.location.href = "../index.html";
}
window.handleLogout = handleLogout;

function renderUserProfileHeader() {
  document.getElementById("userAvatar").textContent = currentUser.name.charAt(0);
  document.getElementById("userName").textContent = currentUser.name;
  document.getElementById("userEmail").textContent = currentUser.email;
  document.getElementById("userStatusBadge").innerHTML = `
    <span class="badge ${currentUser.status === 'ACTIVE' ? 'badge-approved' : 'badge-hold'}">
      ${currentUser.status}
    </span>
  `;

  // Initialize submission button state based on persona and inspection status
  updateSubmissionButtonState(null);
}

function updateSubmissionButtonState(requests) {
  const submitBtn = document.getElementById("submitErasureBtn");
  if (!submitBtn) return;

  // 1. Administrative inspection mode guard
  if (isInspectionMode) {
    submitBtn.disabled = true;
    submitBtn.title = "Submission disabled during read-only administrative inspection.";
    submitBtn.innerHTML = `<svg style="width:16px;height:16px;margin-right:4px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg><span>Inspection Mode (Read-Only)</span>`;
    currentActiveRequest = null;
    return;
  }

  // 2. Suspended or inactive user guard
  if (!currentUser || currentUser.status !== "ACTIVE") {
    submitBtn.disabled = true;
    submitBtn.title = "Account is suspended. Article 17 deletion requests cannot be filed.";
    submitBtn.innerHTML = `<svg style="width:16px;height:16px;margin-right:4px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="4.93" y1="4.93" x2="19.07" y2="19.07"/></svg><span>Submissions Blocked (Suspended)</span>`;
    currentActiveRequest = null;
    return;
  }

  // 3. Active deletion request guard (PENDING or PROCESSING)
  const activeReq = (requests || []).find(r => r.status === "PENDING" || r.status === "PROCESSING");
  currentActiveRequest = activeReq || null;

  if (activeReq) {
    submitBtn.disabled = true;
    submitBtn.title = `Request #${activeReq.id} is currently under compliance evaluation (${activeReq.status}). Under GDPR Article 17, concurrent active requests are prohibited.`;
    submitBtn.innerHTML = `<svg style="width:16px;height:16px;margin-right:4px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg><span>Active Request Under Review (#${activeReq.id})</span>`;
    return;
  }

  // 4. Eligible: No active request (0 requests, or only APPROVED, REJECTED, RETAINED, PURGED, COMPLETED)
  submitBtn.disabled = false;
  submitBtn.title = "Submit Article 17 Erasure Request";
  submitBtn.innerHTML = `<svg style="width:16px;height:16px;margin-right:4px;" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18"/><path d="M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"/><path d="M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"/><line x1="10" y1="11" x2="10" y2="17"/><line x1="14" y1="11" x2="14" y2="17"/></svg><span>Submit Erasure Request</span>`;
}

function extractLegalReference(reason) {
  if (!reason) return "AUD-2026-90";
  const hashMatch = reason.match(/#([A-Za-z0-9\-]+)/);
  if (hashMatch) return hashMatch[1];
  const refMatch = reason.match(/\b([A-Z]{2,6}-\d{4}-\d+)\b/);
  if (refMatch) return refMatch[1];
  return "AUD-2026-90";
}

function resolveCategoryDisplayName(categoryCode) {
  if (!categoryCode) return "All Categories (Account-Wide)";
  const knownMap = {
    "PHONE": "Telephone Number",
    "ADDRESS": "Physical Postal Address",
    "DATE_OF_BIRTH": "Date of Birth",
    "PURCHASE_HISTORY": "Purchase History",
    "BROWSING_HISTORY": "Browsing History",
    "SEARCH_HISTORY": "Search History",
    "WISHLIST": "Saved Favourites",
    "SESSION_HISTORY": "Authentication Records",
    "NOTIFICATION_PREFERENCES": "Messaging Settings"
  };
  return knownMap[categoryCode] || categoryCode;
}

async function renderLegalHoldAdvisory() {
  const container = document.getElementById("activeHoldNoticeContainer");
  if (!container) return;

  const holds = await window.AuroraAPI.getUserLegalHolds(currentUser.id);

  if (!holds || holds.length === 0) {
    container.innerHTML = "";
    return;
  }

  container.innerHTML = `
    <div class="legal-hold-banner" role="region" aria-label="Legal Hold Advisory">
      <div class="legal-hold-banner-header">
        <div class="legal-hold-header-left">
          <svg class="legal-hold-shield-icon" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
          </svg>
          <h4 class="legal-hold-title">Data protected by legal hold</h4>
        </div>
        <span class="legal-hold-badge">${holds.length} active hold${holds.length > 1 ? 's' : ''}</span>
      </div>
      <p class="legal-hold-explanation">
        Some of your personal data is temporarily retained due to a legal or regulatory obligation.
      </p>
      <div class="legal-hold-cards-container">
        ${holds.map(h => {
          const catName = resolveCategoryDisplayName(h.categoryCode);
          const legalRef = extractLegalReference(h.reason);
          const legalBasis = h.legalBasis || "GDPR Article 17(3)(e)";
          return `
            <div class="legal-hold-detail-grid">
              <div class="legal-detail-field">
                <span class="legal-detail-label">Affected Category</span>
                <span class="legal-detail-value" title="${escapeHtml(catName)}">${escapeHtml(catName)}</span>
              </div>
              <div class="legal-detail-field">
                <span class="legal-detail-label">Legal Reference</span>
                <span class="legal-detail-value font-mono">${escapeHtml(legalRef)}</span>
              </div>
              <div class="legal-detail-field">
                <span class="legal-detail-label">Legal Basis</span>
                <span class="legal-detail-value">${escapeHtml(legalBasis)}</span>
              </div>
              <div class="legal-detail-field">
                <span class="legal-detail-label">Hold Identifier</span>
                <span class="legal-detail-value font-mono">Hold #${h.id}</span>
              </div>
            </div>
          `;
        }).join("")}
      </div>
    </div>
  `;
}

function renderActivePersonaDetails() {
  const badgeContainer = document.getElementById("activePersonaBadge");
  if (!badgeContainer) return;
  if (isInspectionMode) {
    badgeContainer.innerHTML = `
      <span style="color: var(--text-muted);">Inspecting Subject:</span>
      <strong style="color: var(--brand-primary); margin: 0 0.25rem;">${escapeHtml(inspectedUser.name)}</strong>
      <span class="role-pill user">USER #${inspectedUser.id}</span>
      <span style="color: var(--text-muted); margin-left: 0.5rem;">Auditor:</span>
      <strong style="color: var(--text-primary); margin-left: 0.25rem;">${escapeHtml(authenticatedUser.name)}</strong>
      <span class="role-pill admin">ADMIN</span>
    `;
  } else {
    badgeContainer.innerHTML = `
      <span style="color: var(--text-muted);">Active Demo Persona:</span>
      <strong style="color: var(--text-primary); margin: 0 0.25rem;">${escapeHtml(currentUser.name)}</strong>
      <span class="role-pill ${currentUser.role.toLowerCase()}">${escapeHtml(currentUser.role)}</span>
    `;
  }
}

function openResetConfirmModal() {
  if (isInspectionMode) {
    alert("Administrative inspection mode is read-only. Database resets must be performed from the Admin Panel.");
    return;
  }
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

  if (isInspectionMode) {
    // Re-fetch inspected user from fresh seed
    const allUsers = await window.AuroraAPI.getAllUsers();
    const foundUser = allUsers.find(u => u.id === inspectedUser.id);
    if (foundUser) {
      inspectedUser = foundUser;
      currentUser = foundUser;
    }
    if (isInspectionMode) {
    const resetBtn = document.querySelector('button[onclick="openResetConfirmModal()"]');
    if (resetBtn) {
      resetBtn.disabled = true;
      resetBtn.title = "Database reset is disabled during read-only inspection mode.";
      resetBtn.style.opacity = "0.5";
      resetBtn.style.cursor = "not-allowed";
    }
  }

  renderInspectionBanner();
  } else {
    authenticatedUser = await window.AuroraAPI.getCurrentUser();
    currentUser = authenticatedUser;
  }

  renderUserProfileHeader();
  renderActivePersonaDetails();
  await renderLegalHoldAdvisory();
  await loadPersonalDataFootprint();
  await loadUserRequests();
  showToast("State successfully reset to seed baseline.", "info");
}
window.executeConfirmedReset = executeConfirmedReset;

async function handleResetSeed() {
  openResetConfirmModal();
}
window.handleResetSeed = handleResetSeed;

let currentFootprintItems = [];

async function loadPersonalDataFootprint() {
  const tbody = document.getElementById("userDataTableBody");
  const countEl = document.getElementById("userDataCount");
  tbody.innerHTML = `<tr><td colspan="6" class="loading-state">Retrieving personal data records...</td></tr>`;

  try {
    const items = await window.AuroraAPI.getUserData(currentUser.id);
    currentFootprintItems = items;
    countEl.textContent = `${items.length} records`;

    if (items.length === 0) {
      tbody.innerHTML = `
        <tr>
          <td colspan="6" class="empty-state">
            <div class="empty-icon">
              <svg style="width:36px;height:36px;color:var(--text-muted);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M4 20h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.93a2 2 0 0 1-1.66-.9l-.82-1.2A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13c0 1.1.9 2 2 2Z"/><path d="M2 10h20"/></svg>
            </div>
            <div class="empty-title">No Personal Data Found</div>
            <p>No active personal data records found for this account.</p>
          </td>
        </tr>
      `;
      return;
    }

    tbody.innerHTML = items.map(item => {
      const isPurged = item.isPurged === 1;
      const anchor = item.anchorDate ? new Date(item.anchorDate).toLocaleDateString() : 'N/A';
      
      let statusBadge = `<span class="badge badge-approved">ACTIVE</span>`;
      let statusContext = '';

      if (isPurged) {
        statusBadge = `<span class="badge badge-purged">PURGED</span>`;
      } else if (item.isOnHold) {
        statusBadge = `<span class="badge badge-retained">Retained</span>`;
        const holdMatch = item.holdReason && item.holdReason.match(/Hold #(\d+)/);
        const holdId = item.holdId || (holdMatch ? holdMatch[1] : '1');
        statusContext = `
          <div class="legal-hold-context">Protected by Legal Hold #${escapeHtml(String(holdId))}</div>
          <button type="button" class="btn-link-details" onclick="openLegalHoldDetails(${item.id})" aria-label="View legal hold details for record #${item.id}">
            View details
          </button>
        `;
      }

      return `
        <tr>
          <td><code>#${item.id}</code></td>
          <td>
            <span class="category-pill">${item.categoryCode}</span>
            <div style="font-size: 0.75rem; color: var(--text-muted); margin-top: 2px;">${item.categoryName}</div>
          </td>
          <td>
            <span style="color: ${isPurged ? 'var(--text-muted)' : 'var(--text-primary)'}; font-weight: 500;">
              ${escapeHtml(item.value)}
            </span>
          </td>
          <td>
            <span style="font-family: var(--font-mono); font-size: 0.8rem;">${anchor}</span>
          </td>
          <td>
            <span style="font-weight: 600; font-family: var(--font-mono);">${item.retentionDays} Days</span>
            <div style="font-size: 0.725rem; color: var(--text-muted);">${escapeHtml(item.legalBasis)}</div>
          </td>
          <td>
            <div class="table-status-cell">
              ${statusBadge}
              ${statusContext}
            </div>
          </td>
        </tr>
      `;
    }).join("");
  } catch (err) {
    countEl.textContent = "Error";
    tbody.innerHTML = `
      <tr>
        <td colspan="6" class="empty-state">
          <div class="empty-icon">
            <svg style="width:36px;height:36px;color:var(--brand-danger);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
          </div>
          <div class="empty-title">Unable to Load Personal Data</div>
          <p>${escapeHtml(err.message)}</p>
        </td>
      </tr>
    `;
  }
}

async function openLegalHoldDetails(dataId) {
  const modal = document.getElementById("legalHoldDetailsModal");
  const body = document.getElementById("legalHoldDetailsBody");
  if (!modal || !body) return;

  const item = currentFootprintItems.find(i => i.id === dataId) || {};
  let holds = [];
  try {
    holds = await window.AuroraAPI.getUserLegalHolds(currentUser.id);
  } catch (e) {
    holds = [];
  }

  // Find matching hold
  let matchingHold = holds.find(h => h.categoryCode === item.categoryCode) || holds.find(h => h.scope === "USER_LEVEL") || holds[0] || {};
  
  const holdId = matchingHold.id || (item.holdReason && item.holdReason.match(/Hold #(\d+)/)?.[1]) || '1';
  const legalRef = extractLegalReference(matchingHold.reason || item.holdReason);
  const legalBasis = matchingHold.legalBasis || "GDPR Article 17(3)(e)";
  const categoryDisplay = resolveCategoryDisplayName(item.categoryCode || matchingHold.categoryCode);
  const scopeDisplay = matchingHold.scope === "USER_LEVEL" ? "Account-Wide (User Level)" : "Category Level";
  const reasonText = matchingHold.reason || item.holdReason || "Active judicial freeze supersedes statutory deletion request.";

  body.innerHTML = `
    <p style="color: var(--text-secondary); font-size: 0.875rem; line-height: 1.55; margin-bottom: 1rem;">
      This record is temporarily retained under an active statutory preservation hold and cannot be permanently erased until the hold is officially released.
    </p>
    <div class="hold-details-grid">
      <div class="hold-details-row">
        <span class="hold-details-key">Hold Identifier</span>
        <span class="hold-details-val font-mono">Hold #${escapeHtml(String(holdId))}</span>
      </div>
      <div class="hold-details-row">
        <span class="hold-details-key">Affected Category</span>
        <span class="hold-details-val">${escapeHtml(categoryDisplay)}</span>
      </div>
      <div class="hold-details-row">
        <span class="hold-details-key">Hold Scope</span>
        <span class="hold-details-val">${escapeHtml(scopeDisplay)}</span>
      </div>
      <div class="hold-details-row">
        <span class="hold-details-key">Legal Reference</span>
        <span class="hold-details-val font-mono">${escapeHtml(legalRef)}</span>
      </div>
      <div class="hold-details-row">
        <span class="hold-details-key">Legal Basis</span>
        <span class="hold-details-val">${escapeHtml(legalBasis)}</span>
      </div>
      <div class="hold-details-row">
        <span class="hold-details-key">Record Identifier</span>
        <span class="hold-details-val font-mono">Record #${escapeHtml(String(dataId))}</span>
      </div>
    </div>
    <div class="hold-details-reason-box">
      <div style="font-size: 0.72rem; text-transform: uppercase; font-weight: 600; letter-spacing: 0.04em; color: var(--brand-warning); margin-bottom: 0.25rem;">
        Preservation Mandate
      </div>
      <div>${escapeHtml(reasonText)}</div>
    </div>
  `;

  modal.style.display = "flex";
  modal.setAttribute("aria-hidden", "false");
  
  modal._escapeHandler = (e) => {
    if (e.key === "Escape") closeLegalHoldDetailsModal();
  };
  window.addEventListener("keydown", modal._escapeHandler);
}
window.openLegalHoldDetails = openLegalHoldDetails;

function closeLegalHoldDetailsModal() {
  const modal = document.getElementById("legalHoldDetailsModal");
  if (!modal) return;
  modal.style.display = "none";
  modal.setAttribute("aria-hidden", "true");
  if (modal._escapeHandler) {
    window.removeEventListener("keydown", modal._escapeHandler);
  }
}
window.closeLegalHoldDetailsModal = closeLegalHoldDetailsModal;

async function loadUserRequests() {
  const container = document.getElementById("userRequestsContainer");
  const countBadge = document.getElementById("requestsCountBadge");
  container.innerHTML = `<div class="loading-state">Loading deletion requests...</div>`;

  try {
    const requests = await window.AuroraAPI.getUserRequests(currentUser.id);
    countBadge.textContent = `${requests.length} Requests`;

    // Update submission button state based on loaded request history
    updateSubmissionButtonState(requests);

    if (requests.length === 0) {
      container.innerHTML = `
        <div class="empty-state">
          <div class="empty-icon">
            <svg style="width:36px;height:36px;color:var(--text-muted);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><rect x="8" y="2" width="8" height="4" rx="1" ry="1"/><path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"/><path d="M9 12h6"/><path d="M9 16h6"/></svg>
          </div>
          <div class="empty-title">No Deletion Requests Filed</div>
          <p>You have not submitted any Right to be Forgotten requests yet for this account.</p>
        </div>
      `;
      return;
    }

    container.innerHTML = requests.map(req => {
      const reqDate = req.date ? new Date(req.date).toLocaleDateString() : 'N/A';
      let statusClass = "badge-pending";
      if (req.status === "COMPLETED" || req.status === "APPROVED") statusClass = "badge-approved";
      if (req.status === "PROCESSING") statusClass = "badge-processing";
      if (req.status === "REJECTED") statusClass = "badge-rejected";
      if (req.status === "RETAINED") statusClass = "badge-retained";

      const items = req.items || [];

      return `
        <div class="request-card glass-card-rose">
          <div class="request-card-header">
            <div>
              <strong style="font-size: 1.05rem; color: var(--text-primary);">Request #${req.id}</strong>
              <span style="color: var(--text-muted); font-size: 0.825rem; margin-left: 0.5rem;">Submitted on ${reqDate}</span>
            </div>
            <span class="badge ${statusClass}">${req.status}</span>
          </div>

          <div style="margin: 0.5rem 0; font-size: 0.9rem; color: var(--text-secondary);">
            <strong>Reason:</strong> <em>"${escapeHtml(req.reason)}"</em>
          </div>

          ${req.notes ? `
            <div style="font-size: 0.825rem; color: var(--status-pending-text); background-color: var(--accent-soft-blue); padding: 0.5rem 0.75rem; border-radius: var(--radius-sm); border: 1px solid var(--status-pending-border); margin: 0.75rem 0;">
              <strong>Compliance Note:</strong> ${escapeHtml(req.notes)}
            </div>
          ` : ''}

          <div style="margin-top: 1rem;">
            <h4 style="font-size: 0.85rem; font-weight: 700; text-transform: uppercase; color: var(--text-secondary); margin-bottom: 0.5rem;">
              Item Decision Breakdown (${items.length} items)
            </h4>
            <div class="table-responsive">
              <table class="data-table" style="font-size: 0.8rem;">
                <thead>
                  <tr>
                    <th>Item Code</th>
                    <th>Status</th>
                    <th>Statutory Decision Rationale</th>
                  </tr>
                </thead>
                <tbody>
                  ${items.length === 0 ? `
                    <tr><td colspan="3" style="text-align: center; color: var(--text-muted);">Snapshotted items undergoing evaluation</td></tr>
                  ` : items.map(item => {
                    let badge = "badge-pending";
                    if (item.status === "APPROVED") badge = "badge-approved";
                    if (item.status === "RETAINED") badge = "badge-retained";
                    if (item.status === "PURGED") badge = "badge-purged";

                    return `
                      <tr>
                        <td><span class="category-pill">${item.categoryCode}</span></td>
                        <td><span class="badge ${badge}">${item.status}</span></td>
                        <td style="color: var(--text-secondary);">${escapeHtml(item.decisionReason || 'Under automated evaluation')}</td>
                      </tr>
                    `;
                  }).join("")}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      `;
    }).join("");
  } catch (err) {
    countBadge.textContent = "Error";
    container.innerHTML = `
      <div class="empty-state">
        <div class="empty-icon">
          <svg style="width:36px;height:36px;color:var(--brand-danger);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
        </div>
        <div class="empty-title">Error Loading Requests</div>
        <p>${escapeHtml(err.message)}</p>
      </div>
    `;
  }
}

// Request Modal Controls
function openRequestModal() {
  if (isInspectionMode) {
    alert("Administrative inspection mode is read-only. Deletion requests cannot be filed on behalf of the inspected user.");
    return;
  }
  if (!currentUser || currentUser.status !== "ACTIVE") {
    alert("Account is suspended or inactive. Article 17 erasure requests cannot be filed.");
    return;
  }
  if (currentActiveRequest) {
    alert(`An active deletion request (#${currentActiveRequest.id} - ${currentActiveRequest.status}) is currently under compliance evaluation. Under GDPR Article 17, concurrent active requests are prohibited.`);
    return;
  }
  const modal = document.getElementById("requestModal");
  if (!modal) return;

  const reasonInput = document.getElementById("requestReasonInput");
  if (reasonInput && !reasonInput.value.trim()) {
    reasonInput.value = "I am formally requesting the erasure of all personal data eligible under GDPR Article 17.";
  }

  modal.classList.add("active");
}
window.openRequestModal = openRequestModal;

function closeRequestModal() {
  const modal = document.getElementById("requestModal");
  if (!modal) return;
  modal.classList.remove("active");
}
window.closeRequestModal = closeRequestModal;

async function handleRequestSubmission(e) {
  e.preventDefault();
  if (isInspectionMode) {
    alert("Administrative inspection mode is read-only. Deletion requests cannot be filed on behalf of the inspected user.");
    return;
  }
  const reasonInput = document.getElementById("requestReasonInput");
  const submitBtn = e.target.querySelector("button[type='submit']");
  const reason = reasonInput ? reasonInput.value.trim() : "";

  if (!reason || reason.length < 5) {
    alert("Please enter a substantive legal reason or justification (at least 5 characters).");
    return;
  }

  // Prevent double submissions
  if (submitBtn) {
    submitBtn.disabled = true;
    submitBtn.textContent = "Submitting to Oracle...";
  }

  try {
    if (!currentUser || !currentUser.id) {
      currentUser = await window.AuroraAPI.getCurrentUser();
    }
    if (currentUser.status !== "ACTIVE") {
      alert("Account is suspended or inactive. Article 17 erasure requests cannot be filed.");
      return;
    }
    if (currentActiveRequest) {
      alert("Deletion Request Refused:\n\nAn active deletion request already exists for this user.");
      return;
    }
    const newReq = await window.AuroraAPI.submitDeletionRequest(currentUser.id, reason);
    closeRequestModal();
    showToast(`Request #${newReq.id} successfully registered! Snapshotted for evaluation.`, "success");
    await loadUserRequests();
  } catch (err) {
    const msg = (err.data && (err.data.message || err.data.error)) || err.message;
    alert("Deletion Request Refused:\n\n" + msg);
  } finally {
    if (submitBtn) {
      submitBtn.disabled = false;
      submitBtn.textContent = "Confirm Submission";
    }
  }
}
window.handleRequestSubmission = handleRequestSubmission;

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
