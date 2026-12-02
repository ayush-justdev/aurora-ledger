/* ====================================================================
   AURORA LEDGER — MOCK DATA & COMPLIANCE ENGINE SIMULATOR
   Project: Automated Right to Be Forgotten Compliance Engine
   Standard: Modelled after Oracle AI Database 26ai Schema & Packages
   ==================================================================== */

const SEED_DATA = {
  // 1. Synthetic Application Users (10 Personas)
  users: [
    { id: 1, name: "Abhishek Jadhav", email: "abhishek.jadhav@test.local", role: "USER", status: "ACTIVE", description: "100% Eligible: Wishlist & browsing past retention window" },
    { id: 2, name: "Nilesh Sanap", email: "nilesh.sanap@test.local", role: "USER", status: "ACTIVE", description: "100% Retained: Profile data within 365-day statutory rule" },
    { id: 3, name: "Alijba Pathan", email: "alijba.pathan@test.local", role: "USER", status: "ACTIVE", description: "Legal Hold Frozen: Court Subpoena #LIT-2026-081" },
    { id: 4, name: "Anushka Tambe", email: "anushka.tambe@test.local", role: "USER", status: "ACTIVE", description: "Tax Preserved: 730-day statutory commercial invoices" },
    { id: 5, name: "Rajwardhan Patil", email: "rajwardhan.patil@test.local", role: "USER", status: "ACTIVE", description: "Mixed Test Case: 3 Eligible items + 3 Statutory retained items" },
    { id: 6, name: "Ankush Ikke", email: "ankush.ikke@test.local", role: "USER", status: "SUSPENDED", description: "Suspended Account: Tests submission refusal" },
    { id: 7, name: "Vedant Joshi", email: "vedant.joshi@test.local", role: "USER", status: "ACTIVE", description: "Category Hold: Tax authority freeze on invoices" },
    { id: 8, name: "Pranav Gothwal", email: "pranav.gothwal@test.local", role: "USER", status: "ACTIVE", description: "Released Hold: Hold lifted after audit conclusion" },
    { id: 9, name: "AYUSH THAKUR", email: "ayush.thakur@aurora.local", role: "ADMIN", status: "ACTIVE", description: "Senior Compliance Officer (Lead Auditor)" },
    { id: 10, name: "SRUSHTI VARADE", email: "srushti.varade@aurora.local", role: "ADMIN", status: "ACTIVE", description: "Data Protection Officer (DPO)" }
  ],

  // 2. Standardized Personal Data Categories (9 Categories)
  categories: [
    { code: "PHONE", name: "Telephone Number", sensitivity: "SENSITIVE", defaultRetentionDays: 365, description: "Primary voice and SMS contact number" },
    { code: "ADDRESS", name: "Physical Postal Address", sensitivity: "SENSITIVE", defaultRetentionDays: 365, description: "Residential shipping and billing address" },
    { code: "DATE_OF_BIRTH", name: "Date of Birth", sensitivity: "SENSITIVE", defaultRetentionDays: 365, description: "Identity and age verification parameter" },
    { code: "PURCHASE_HISTORY", name: "Commercial Invoices & Orders", sensitivity: "CONFIDENTIAL", defaultRetentionDays: 730, description: "Commercial invoicing, transaction ledger, and receipts" },
    { code: "BROWSING_HISTORY", name: "Web Page Activity Logs", sensitivity: "STANDARD", defaultRetentionDays: 10, description: "Telemetry of page navigation, clicks, and session views" },
    { code: "SEARCH_HISTORY", name: "In-App Search Queries", sensitivity: "STANDARD", defaultRetentionDays: 10, description: "Keyword search history inside application" },
    { code: "WISHLIST", name: "Saved Consumer Favourites", sensitivity: "STANDARD", defaultRetentionDays: 3, description: "Bookmarked items for potential future purchase" },
    { code: "SESSION_HISTORY", name: "Authentication IP Records", sensitivity: "STANDARD", defaultRetentionDays: 30, description: "Audit trail of login timestamps and client IP address" },
    { code: "NOTIFICATION_PREFERENCES", name: "Messaging Settings", sensitivity: "STANDARD", defaultRetentionDays: 90, description: "User opt-in preferences for marketing and security alerts" }
  ],

  // 3. Statutory Retention Rules (Linked to Categories)
  rules: [
    { id: 1, categoryCode: "PHONE", retentionDays: 365, legalBasis: "Customer Service & Operational Verification", policyPurpose: "Direct contact maintenance", isActive: 1 },
    { id: 2, categoryCode: "ADDRESS", retentionDays: 365, legalBasis: "Fulfillment & Product Warranty Verification", policyPurpose: "Physical dispatch dispute resolution", isActive: 1 },
    { id: 3, categoryCode: "DATE_OF_BIRTH", retentionDays: 365, legalBasis: "Statutory Minor Protection & Age Verification", policyPurpose: "Compliance with minor online safety act", isActive: 1 },
    { id: 4, categoryCode: "PURCHASE_HISTORY", retentionDays: 730, legalBasis: "Statutory Commercial Code & Tax Law (2 Years)", policyPurpose: "Tax inspection defense & commercial financial audit", isActive: 1 },
    { id: 5, categoryCode: "BROWSING_HISTORY", retentionDays: 10, legalBasis: "GDPR Recital 39 (Data Minimization Standard)", policyPurpose: "Website performance analytics & telemetry", isActive: 1 },
    { id: 6, categoryCode: "SEARCH_HISTORY", retentionDays: 10, legalBasis: "GDPR Recital 39 (Data Minimization Standard)", policyPurpose: "Internal search engine relevancy tuning", isActive: 1 },
    { id: 7, categoryCode: "WISHLIST", retentionDays: 3, legalBasis: "Consent-based E-Commerce Privacy Standard", policyPurpose: "Temporary shopping cart state preservation", isActive: 1 },
    { id: 8, categoryCode: "SESSION_HISTORY", retentionDays: 30, legalBasis: "Information Security & Fraud Monitoring Standard", policyPurpose: "Cybersecurity incident defense & forensics", isActive: 1 },
    { id: 9, categoryCode: "NOTIFICATION_PREFERENCES", retentionDays: 90, legalBasis: "Electronic Communications Governance Protocol", policyPurpose: "Dispatch delivery audit and dispute handling", isActive: 1 }
  ],

  // 4. Initial Legal Holds
  legalHolds: [
    {
      id: 1,
      userId: 3,
      scope: "USER_LEVEL",
      categoryCode: null,
      dataId: null,
      reason: "Litigation Hold #LIT-2026-081: Civil Court Subpoena on User Records",
      status: "ACTIVE",
      startsAt: new Date(Date.now() - 5 * 86400000).toISOString(),
      endsAt: null,
      createdBy: 9,
      releasedAt: null,
      releasedBy: null,
      releaseReason: null
    },
    {
      id: 2,
      userId: 7,
      scope: "CATEGORY_LEVEL",
      categoryCode: "PURCHASE_HISTORY",
      dataId: null,
      reason: "Tax Authority Audit Notice #AUD-2026-90: Preserving Financials",
      status: "ACTIVE",
      startsAt: new Date(Date.now() - 10 * 86400000).toISOString(),
      endsAt: null,
      createdBy: 9,
      releasedAt: null,
      releasedBy: null,
      releaseReason: null
    },
    {
      id: 3,
      userId: 8,
      scope: "CATEGORY_LEVEL",
      categoryCode: "BROWSING_HISTORY",
      dataId: null,
      reason: "Routine regulatory compliance review",
      status: "RELEASED",
      startsAt: new Date(Date.now() - 30 * 86400000).toISOString(),
      endsAt: new Date(Date.now() - 2 * 86400000).toISOString(),
      createdBy: 9,
      releasedAt: new Date(Date.now() - 2 * 86400000).toISOString(),
      releasedBy: 10,
      releaseReason: "Review completed; no findings warranting continued preservation"
    }
  ],

  // 5. User Personal Data Records (Synthetic Items)
  userData: [
    // User 1 (Alice): All created 25 days ago -> Past 10-day & 3-day retention -> 100% Eligible
    { id: 1, userId: 1, categoryCode: "BROWSING_HISTORY", value: "Visited Product Page #404 (Wireless Keyboard)", anchorDate: new Date(Date.now() - 25 * 86400000).toISOString(), isPurged: 0, purgedAt: null },
    { id: 2, userId: 1, categoryCode: "SEARCH_HISTORY", value: 'Searched for "mechanical keyboard quiet"', anchorDate: new Date(Date.now() - 25 * 86400000).toISOString(), isPurged: 0, purgedAt: null },
    { id: 3, userId: 1, categoryCode: "WISHLIST", value: "Saved item: USB-C Fast Charger 65W", anchorDate: new Date(Date.now() - 20 * 86400000).toISOString(), isPurged: 0, purgedAt: null },

    // User 2 (Bob): Created 15 days ago -> Within 365-day retention -> 100% Retained
    { id: 4, userId: 2, categoryCode: "PHONE", value: "+1-555-0102", anchorDate: new Date(Date.now() - 15 * 86400000).toISOString(), isPurged: 0, purgedAt: null },
    { id: 5, userId: 2, categoryCode: "ADDRESS", value: "742 Evergreen Terrace, Springfield", anchorDate: new Date(Date.now() - 15 * 86400000).toISOString(), isPurged: 0, purgedAt: null },
    { id: 6, userId: 2, categoryCode: "DATE_OF_BIRTH", value: "1992-08-14", anchorDate: new Date(Date.now() - 15 * 86400000).toISOString(), isPurged: 0, purgedAt: null },

    // User 3 (Charlie): Expired browsing (25 days old) BUT on User-Level Legal Hold -> Retained by Hold
    { id: 7, userId: 3, categoryCode: "BROWSING_HISTORY", value: "Visited Dispute Forum #12", anchorDate: new Date(Date.now() - 25 * 86400000).toISOString(), isPurged: 0, purgedAt: null },

    // User 4 (Diana): Commercial purchase invoices created 150 days ago -> Within 730-day rule -> Retained
    { id: 8, userId: 4, categoryCode: "PURCHASE_HISTORY", value: "Invoice #INV-2026-9021: Enterprise Server License ($1,200.00)", anchorDate: new Date(Date.now() - 150 * 86400000).toISOString(), isPurged: 0, purgedAt: null },

    // User 5 (Evan): MIXED PROFILE (3 Expired Ephemeral + 3 Active Statutory)
    { id: 9, userId: 5, categoryCode: "BROWSING_HISTORY", value: "Visited Help Center Article #101", anchorDate: new Date(Date.now() - 25 * 86400000).toISOString(), isPurged: 0, purgedAt: null },
    { id: 10, userId: 5, categoryCode: "SEARCH_HISTORY", value: 'Searched for "how to export my activity"', anchorDate: new Date(Date.now() - 25 * 86400000).toISOString(), isPurged: 0, purgedAt: null },
    { id: 11, userId: 5, categoryCode: "WISHLIST", value: "Saved item: 4K UltraHD Monitor", anchorDate: new Date(Date.now() - 20 * 86400000).toISOString(), isPurged: 0, purgedAt: null },
    { id: 12, userId: 5, categoryCode: "PHONE", value: "+1-555-0105", anchorDate: new Date(Date.now() - 20 * 86400000).toISOString(), isPurged: 0, purgedAt: null },
    { id: 13, userId: 5, categoryCode: "ADDRESS", value: "100 Market Street, Suite 400, San Francisco, CA", anchorDate: new Date(Date.now() - 20 * 86400000).toISOString(), isPurged: 0, purgedAt: null },
    { id: 14, userId: 5, categoryCode: "PURCHASE_HISTORY", value: "Invoice #INV-2026-9110: Ergonomic Chair ($350.00)", anchorDate: new Date(Date.now() - 20 * 86400000).toISOString(), isPurged: 0, purgedAt: null },

    // User 7 (George): Subject to category hold on purchase history
    { id: 15, userId: 7, categoryCode: "PURCHASE_HISTORY", value: "Invoice #INV-2026-9201: High Performance GPU ($800.00)", anchorDate: new Date(Date.now() - 20 * 86400000).toISOString(), isPurged: 0, purgedAt: null },

    // User 8 (Hannah): Released hold scenario
    { id: 16, userId: 8, categoryCode: "BROWSING_HISTORY", value: "Visited Beta Program Feature Page", anchorDate: new Date(Date.now() - 25 * 86400000).toISOString(), isPurged: 0, purgedAt: null }
  ],

  // 6. Pre-seeded Deletion Requests
  requests: [
    {
      id: 1,
      userId: 5,
      date: new Date(Date.now() - 2 * 86400000).toISOString(),
      reason: "Right to be Forgotten request: I wish to remove my personal digital footprint.",
      status: "PROCESSING",
      completedAt: null,
      processedBy: 9,
      notes: "Automated compliance evaluation completed. 3 items approved for purge, 3 items legally retained."
    }
  ],

  // 7. Pre-seeded Request Items (for Request 1: Evan Mixed)
  requestItems: [
    { id: 1, requestId: 1, dataId: 9, categoryCode: "BROWSING_HISTORY", status: "APPROVED", decisionReason: "Retention period of 10 days has expired; eligible for deletion.", reviewedBy: 9, reviewedAt: new Date(Date.now() - 86400000).toISOString(), purgedAt: null },
    { id: 2, requestId: 1, dataId: 10, categoryCode: "SEARCH_HISTORY", status: "APPROVED", decisionReason: "Retention period of 10 days has expired; eligible for deletion.", reviewedBy: 9, reviewedAt: new Date(Date.now() - 86400000).toISOString(), purgedAt: null },
    { id: 3, requestId: 1, dataId: 11, categoryCode: "WISHLIST", status: "APPROVED", decisionReason: "Retention period of 3 days has expired; eligible for deletion.", reviewedBy: 9, reviewedAt: new Date(Date.now() - 86400000).toISOString(), purgedAt: null },
    { id: 4, requestId: 1, dataId: 12, categoryCode: "PHONE", status: "RETAINED", decisionReason: "Record is within active statutory retention window of 365 days.", reviewedBy: 9, reviewedAt: new Date(Date.now() - 86400000).toISOString(), purgedAt: null },
    { id: 5, requestId: 1, dataId: 13, categoryCode: "ADDRESS", status: "RETAINED", decisionReason: "Record is within active statutory retention window of 365 days.", reviewedBy: 9, reviewedAt: new Date(Date.now() - 86400000).toISOString(), purgedAt: null },
    { id: 6, requestId: 1, dataId: 14, categoryCode: "PURCHASE_HISTORY", status: "RETAINED", decisionReason: "Record is within active statutory retention window of 730 days.", reviewedBy: 9, reviewedAt: new Date(Date.now() - 86400000).toISOString(), purgedAt: null }
  ],

  // 8. Immutable Audit Trail Logs
  auditLogs: [
    {
      id: 1,
      requestId: 1,
      actionType: "REQUEST_RECEIVED",
      actionDetails: "Deletion request submitted by Evan Mixed (User ID: 5)",
      timestamp: new Date(Date.now() - 2 * 86400000).toISOString(),
      actorUserId: 5,
      affectedUserId: 5,
      dataId: null,
      reason: "User exercised GDPR Art. 17 right"
    },
    {
      id: 2,
      requestId: 1,
      actionType: "ITEMS_EVALUATED",
      actionDetails: "Item review completed. Total: 6 (Approved: 3, Retained: 3).",
      timestamp: new Date(Date.now() - 86400000).toISOString(),
      actorUserId: 9,
      affectedUserId: 5,
      dataId: null,
      reason: "Automated item-level rule evaluation"
    }
  ]
};

class ComplianceEngineState {
  constructor() {
    this.storageKey = "aurora_ledger_state_v1";
    this.state = this.loadState();
  }

  loadState() {
    try {
      const stored = localStorage.getItem(this.storageKey);
      if (stored) {
        const parsed = JSON.parse(stored);
        if (parsed && Array.isArray(parsed.users)) {
          let migrated = false;
          SEED_DATA.users.forEach(seedUser => {
            const existing = parsed.users.find(u => u.id === seedUser.id);
            if (existing) {
              if (existing.name !== seedUser.name) {
                existing.name = seedUser.name;
                migrated = true;
              }
              if (existing.email !== seedUser.email) {
                existing.email = seedUser.email;
                migrated = true;
              }
            }
          });
          if (migrated) {
            this.saveState(parsed);
          }
        }
        return parsed;
      }
    } catch (e) {
      console.warn("Could not load from localStorage, using fresh seed data.", e);
    }
    const fresh = JSON.parse(JSON.stringify(SEED_DATA));
    this.saveState(fresh);
    return fresh;
  }

  saveState(state = this.state) {
    try {
      localStorage.setItem(this.storageKey, JSON.stringify(state));
    } catch (e) {
      console.error("Failed to save state to localStorage", e);
    }
  }

  resetToSeed() {
    const existingId = localStorage.getItem("aurora_current_user_id");
    this.state = JSON.parse(JSON.stringify(SEED_DATA));
    this.saveState();
    
    // Preserve existing valid current user ID. Default to ID 5 only when missing or invalid.
    if (!existingId || !this.state.users.some(u => u.id === parseInt(existingId, 10))) {
      localStorage.setItem("aurora_current_user_id", "5");
    }
    return this.state;
  }

  // Current session persona
  getCurrentUser() {
    const id = localStorage.getItem("aurora_current_user_id");
    if (!id) return this.state.users[4]; // Default to User 5 (Evan Mixed)
    return this.state.users.find(u => u.id === parseInt(id, 10)) || this.state.users[4];
  }

  setCurrentUser(userId) {
    localStorage.setItem("aurora_current_user_id", userId.toString());
  }

  // --- TWO-GATE COMPLIANCE EVALUATION LOGIC (From PKG_COMPLIANCE_ENGINE) ---
  
  // Gate 1: Check if an item is under active legal hold
  isItemOnHold(dataId, userId, categoryCode) {
    const now = new Date();
    const activeHolds = this.state.legalHolds.filter(h => {
      if (h.status !== "ACTIVE") return false;
      const start = new Date(h.startsAt);
      if (start > now) return false;
      if (h.endsAt && new Date(h.endsAt) <= now) return false;
      return true;
    });

    for (const hold of activeHolds) {
      // 1. Item-specific hold
      if (hold.scope === "ITEM_SPECIFIC" && hold.dataId === dataId) {
        return { onHold: true, reason: `Active Item-Specific Hold #${hold.id}: ${hold.reason}` };
      }
      // 2. Category-level hold for this user
      if (hold.scope === "CATEGORY_LEVEL" && hold.userId === userId && hold.categoryCode === categoryCode) {
        return { onHold: true, reason: `Active Category Hold #${hold.id} (${categoryCode}): ${hold.reason}` };
      }
      // 3. User-level blanket hold
      if (hold.scope === "USER_LEVEL" && hold.userId === userId) {
        return { onHold: true, reason: `Active User-Level Legal Freeze #${hold.id}: ${hold.reason}` };
      }
    }
    return { onHold: false };
  }

  // Gate 2: Check if statutory retention has expired
  isRetentionExpired(anchorDateStr, categoryCode) {
    const rule = this.state.rules.find(r => r.categoryCode === categoryCode && r.isActive === 1);
    const category = this.state.categories.find(c => c.code === categoryCode);
    const retentionDays = rule ? rule.retentionDays : (category ? category.defaultRetentionDays : 365);
    
    const anchor = new Date(anchorDateStr);
    const expirationDate = new Date(anchor.getTime() + retentionDays * 86400000);
    const now = new Date();

    const isExpired = now >= expirationDate;
    const daysElapsed = Math.floor((now - anchor) / 86400000);

    return {
      expired: isExpired,
      retentionDays,
      daysElapsed,
      legalBasis: rule ? rule.legalBasis : "Default category statutory retention"
    };
  }

  // Submit Deletion Request (User Portal)
  submitDeletionRequest(userId, reason) {
    const activeUser = this.getCurrentUser();
    if (activeUser && activeUser.role === "ADMIN") {
      throw new Error("Access denied: Administrator inspection sessions are strictly READ-ONLY. Administrators cannot submit erasure requests.");
    }

    const user = this.state.users.find(u => u.id === userId);
    if (!user || user.status !== "ACTIVE") {
      throw new Error("Only active users may submit Article 17 erasure requests.");
    }

    // Check for existing active deletion request (single-active-request GDPR compliance)
    const activeRequest = this.state.requests.find(
      r => r.userId === userId && (r.status === "PENDING" || r.status === "PROCESSING")
    );
    if (activeRequest) {
      throw new Error("An active deletion request already exists for this user.");
    }

    // Snapshot user's active personal data items into request items
    const userItems = this.state.userData.filter(d => d.userId === userId && d.isPurged === 0);
    if (userItems.length === 0) {
      throw new Error("Cannot submit deletion request: user has no active personal data records subject to erasure.");
    }

    const newReqId = (this.state.requests.reduce((max, r) => Math.max(max, r.id), 0) || 0) + 1;
    const newRequest = {
      id: newReqId,
      userId,
      date: new Date().toISOString(),
      reason: reason || "Standard Right to be Forgotten request.",
      status: "PENDING",
      completedAt: null,
      processedBy: null,
      notes: "Request submitted; pending item snapshot and compliance gate evaluation."
    };
    this.state.requests.unshift(newRequest);

    let nextItemId = (this.state.requestItems.reduce((max, i) => Math.max(max, i.id), 0) || 0) + 1;

    for (const item of userItems) {
      this.state.requestItems.push({
        id: nextItemId++,
        requestId: newReqId,
        dataId: item.id,
        categoryCode: item.categoryCode,
        status: "PENDING",
        decisionReason: "Pending automated compliance review.",
        reviewedBy: null,
        reviewedAt: null,
        purgedAt: null
      });
    }

    // Immutable Audit Log
    this.logAuditEvent({
      requestId: newReqId,
      actionType: "REQUEST_RECEIVED",
      actionDetails: `Deletion request #${newReqId} registered for ${user.name} (${user.email}). Snapshot ${userItems.length} items.`,
      actorUserId: userId,
      affectedUserId: userId,
      reason: reason || "GDPR Article 17 Erasure Exercised"
    });

    this.saveState();
    return newRequest;
  }

  // Evaluate Request Items (Admin Panel)
  evaluateRequest(requestId, adminId) {
    const req = this.state.requests.find(r => r.id === requestId);
    if (!req) throw new Error("Request not found");

    const items = this.state.requestItems.filter(i => i.requestId === requestId);
    let approvedCount = 0;
    let retainedCount = 0;

    for (const item of items) {
      const dataRecord = this.state.userData.find(d => d.id === item.dataId);
      if (!dataRecord) continue;

      // Gate 1: Check Legal Hold
      const holdCheck = this.isItemOnHold(item.dataId, req.userId, item.categoryCode);
      if (holdCheck.onHold) {
        item.status = "RETAINED";
        item.decisionReason = holdCheck.reason;
        retainedCount++;
      } else {
        // Gate 2: Check Retention Duration
        const retCheck = this.isRetentionExpired(dataRecord.anchorDate, item.categoryCode);
        if (retCheck.expired) {
          item.status = "APPROVED";
          item.decisionReason = `Statutory retention window (${retCheck.retentionDays} days) has expired (${retCheck.daysElapsed} days elapsed). Approved for purge.`;
          approvedCount++;
        } else {
          item.status = "RETAINED";
          item.decisionReason = `Preserved pursuant to ${retCheck.legalBasis}. Retention window is ${retCheck.retentionDays} days (${retCheck.daysElapsed} days elapsed).`;
          retainedCount++;
        }
      }
      item.reviewedBy = adminId;
      item.reviewedAt = new Date().toISOString();
    }

    req.status = "PROCESSING";
    req.notes = `Evaluation completed by Admin ID ${adminId}. Approved items: ${approvedCount}, Retained items: ${retainedCount}.`;

    this.logAuditEvent({
      requestId,
      actionType: "ITEMS_EVALUATED",
      actionDetails: `Compliance evaluation for request #${requestId}: Total ${items.length} items evaluated. Approved: ${approvedCount}, Retained: ${retainedCount}.`,
      actorUserId: adminId,
      affectedUserId: req.userId,
      reason: "Automated multi-gate statutory compliance evaluation"
    });

    this.saveState();
    return { approvedCount, retainedCount, total: items.length };
  }

  // Execute Processing (Dry-Run Preview OR Live Soft-Purge)
  processRequest(requestId, adminId, dryRun = true) {
    const req = this.state.requests.find(r => r.id === requestId);
    if (!req) throw new Error("Request not found");

    const items = this.state.requestItems.filter(i => i.requestId === requestId);
    const approvedItems = items.filter(i => i.status === "APPROVED");

    if (dryRun) {
      // Dry-run simulation only
      this.logAuditEvent({
        requestId,
        actionType: "DRY_RUN_PROCESSED",
        actionDetails: `Dry-run compliance simulation executed for request #${requestId}. Verified ${approvedItems.length} purgeable candidates; ZERO database rows altered.`,
        actorUserId: adminId,
        affectedUserId: req.userId,
        reason: "Simulated verification check prior to physical purge"
      });
      this.saveState();
      return {
        dryRun: true,
        purgeCandidates: approvedItems.length,
        retainedItems: items.length - approvedItems.length,
        message: "Dry-run execution simulated successfully. No user data was altered."
      };
    } else {
      // Live Soft-Purge Execution
      // If request has un-evaluated items, perform multi-gate statutory evaluation first
      if (items.some(i => i.status === "PENDING")) {
        this.evaluateRequest(requestId, adminId);
      }

      const activeItems = this.state.requestItems.filter(i => i.requestId === requestId);
      const purgeCandidates = activeItems.filter(i => i.status === "APPROVED");

      let purgedCount = 0;
      const nowStr = new Date().toISOString();

      for (const item of purgeCandidates) {
        const dataRecord = this.state.userData.find(d => d.id === item.dataId);
        if (dataRecord) {
          dataRecord.isPurged = 1;
          dataRecord.value = "[PURGED_RTBF_VERIFIED]";
          dataRecord.purgedAt = nowStr;
        }
        item.status = "PURGED";
        item.purgedAt = nowStr;
        item.decisionReason = "Retention period expired; record soft-purged & anonymized [PURGED_RTBF_VERIFIED].";
        purgedCount++;
      }

      req.status = "COMPLETED";
      req.completedAt = nowStr;
      req.processedBy = adminId;
      req.notes = `Execution finalized. ${purgedCount} items irreversibly soft-purged & anonymized. Relational audit trails preserved.`;

      this.logAuditEvent({
        requestId,
        actionType: "REQUEST_COMPLETED",
        actionDetails: `Execution finalized for request #${requestId}: ${purgedCount} items soft-purged to [PURGED_RTBF_VERIFIED].`,
        actorUserId: adminId,
        affectedUserId: req.userId,
        reason: "Right to be Forgotten verified execution"
      });

      this.saveState();
      return {
        dryRun: false,
        purgedCount,
        message: `Successfully purged ${purgedCount} personal data records according to GDPR Article 17.`
      };
    }
  }

  // Legal Hold Management
  createLegalHold(userId, scope, categoryCode, dataId, reason, adminId) {
    const newId = (this.state.legalHolds.reduce((max, h) => Math.max(max, h.id), 0) || 0) + 1;
    const newHold = {
      id: newId,
      userId,
      scope,
      categoryCode: scope === "CATEGORY_LEVEL" ? categoryCode : null,
      dataId: scope === "ITEM_SPECIFIC" ? dataId : null,
      reason,
      status: "ACTIVE",
      startsAt: new Date().toISOString(),
      endsAt: null,
      createdBy: adminId,
      releasedAt: null,
      releasedBy: null,
      releaseReason: null
    };
    this.state.legalHolds.unshift(newHold);

    this.logAuditEvent({
      actionType: "HOLD_ENACTED",
      actionDetails: `Legal Hold #${newId} (${scope}) enacted on User #${userId}. Reason: ${reason}`,
      actorUserId: adminId,
      affectedUserId: userId,
      reason
    });

    this.saveState();
    return newHold;
  }

  releaseLegalHold(holdId, adminId, releaseReason) {
    const hold = this.state.legalHolds.find(h => h.id === holdId);
    if (!hold) throw new Error("Legal Hold not found");

    hold.status = "RELEASED";
    hold.releasedAt = new Date().toISOString();
    hold.releasedBy = adminId;
    hold.releaseReason = releaseReason;

    this.logAuditEvent({
      actionType: "HOLD_RELEASED",
      actionDetails: `Legal Hold #${holdId} lifted by Admin #${adminId}. Justification: ${releaseReason}`,
      actorUserId: adminId,
      affectedUserId: hold.userId,
      reason: releaseReason
    });

    this.saveState();
    return hold;
  }

  // Retention Rules Management
  updateRetentionRule(categoryCode, retentionDays, adminId, reason) {
    const rule = this.state.rules.find(r => r.categoryCode === categoryCode);
    if (!rule) throw new Error("Retention rule not found");

    const oldDays = rule.retentionDays;
    rule.retentionDays = parseInt(retentionDays, 10);
    rule.updatedAt = new Date().toISOString();
    rule.updatedBy = adminId;

    this.logAuditEvent({
      actionType: "RULE_UPDATED",
      actionDetails: `Retention duration for category ${categoryCode} updated from ${oldDays} to ${retentionDays} days. Reason: ${reason || "Policy adjustment"}`,
      actorUserId: adminId,
      reason: reason || "Compliance policy calibration"
    });

    this.saveState();
    return rule;
  }

  // Centralized Audit Logger
  logAuditEvent({ requestId = null, actionType, actionDetails, actorUserId = null, affectedUserId = null, dataId = null, reason = null }) {
    const nextId = (this.state.auditLogs.reduce((max, l) => Math.max(max, l.id), 0) || 0) + 1;
    this.state.auditLogs.unshift({
      id: nextId,
      requestId,
      actionType,
      actionDetails,
      timestamp: new Date().toISOString(),
      actorUserId,
      affectedUserId,
      dataId,
      reason
    });
  }
}

// Global simulator instance
window.AuroraComplianceEngine = new ComplianceEngineState();
