package com.aurora.ledger.dao;

import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.http.JsonUtil;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for Compliance Administrator operations in AURORA LEDGER.
 *
 * <p>Handles:
 * <ul>
 *   <li>Executive KPI metrics aggregation.</li>
 *   <li>Deletion request directory and detailed snapshot item inspection.</li>
 *   <li>Compliance item multi-gate evaluation via {@code PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS}.</li>
 *   <li>Controlled dry-run and live soft-purge execution via {@code PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING}.</li>
 *   <li>Statutory retention policy management via {@code PKG_RULE_MANAGER.SET_RETENTION_RULE}.</li>
 *   <li>Legal hold creation and release lifecycle via {@code PKG_RULE_MANAGER}.</li>
 *   <li>Immutable compliance audit trail querying via {@code VW_COMPLIANCE_AUDIT_TRAIL}.</li>
 *   <li>User directory lookup from {@code APP_USERS} (excluding secret credentials).</li>
 * </ul>
 */
public class AdminPortalDao {

    private static final String KPI_QUERY_SQL =
        "SELECT "
        + "  (SELECT COUNT(*) FROM DELETION_REQUESTS) AS TOTAL_REQUESTS, "
        + "  (SELECT COUNT(*) FROM DELETION_REQUEST_ITEMS) AS TOTAL_ITEMS, "
        + "  (SELECT COUNT(*) FROM DELETION_REQUEST_ITEMS WHERE ITEM_STATUS = 'APPROVED') AS APPROVED_ITEMS, "
        + "  (SELECT COUNT(*) FROM DELETION_REQUEST_ITEMS WHERE ITEM_STATUS = 'RETAINED') AS RETAINED_ITEMS, "
        + "  (SELECT COUNT(*) FROM DELETION_REQUEST_ITEMS WHERE ITEM_STATUS = 'PURGED') AS PURGED_ITEMS, "
        + "  (SELECT COUNT(*) FROM LEGAL_HOLDS WHERE HOLD_STATUS = 'ACTIVE' "
        + "          AND STARTS_AT <= CURRENT_TIMESTAMP "
        + "          AND (ENDS_AT IS NULL OR ENDS_AT > CURRENT_TIMESTAMP)) AS ACTIVE_HOLDS "
        + "FROM DUAL";

    private static final String SELECT_ALL_REQUESTS_SQL =
        "SELECT REQUEST_ID, USER_ID, USER_NAME, USER_EMAIL, REQUEST_DATE, "
        + "       REQUEST_STATUS, COMPLETED_AT, REQUEST_REASON, PROCESSING_NOTES, "
        + "       TOTAL_ITEMS_COUNT, APPROVED_ITEMS_COUNT, RETAINED_ITEMS_COUNT, "
        + "       PURGED_ITEMS_COUNT, PENDING_ITEMS_COUNT "
        + "FROM VW_DELETION_REQUEST_SUMMARY "
        + "ORDER BY REQUEST_DATE DESC, REQUEST_ID DESC";

    private static final String SELECT_REQUEST_BY_ID_SQL =
        "SELECT r.REQUEST_ID, r.USER_ID, u.FULL_NAME AS USER_NAME, u.EMAIL AS USER_EMAIL, "
        + "       r.REQUEST_DATE, r.REASON, r.REQUEST_STATUS, r.COMPLETED_AT, "
        + "       r.PROCESSED_BY, r.PROCESSING_NOTES "
        + "FROM DELETION_REQUESTS r "
        + "JOIN APP_USERS u ON r.USER_ID = u.USER_ID "
        + "WHERE r.REQUEST_ID = ?";

    private static final String SELECT_ITEMS_WITH_DETAILS_SQL =
        "SELECT i.REQUEST_ITEM_ID, i.REQUEST_ID, i.DATA_ID, i.CATEGORY_CODE, "
        + "       c.CATEGORY_NAME, c.SENSITIVITY_LEVEL, d.DATA_VALUE, d.ANCHOR_DATE, "
        + "       i.ITEM_STATUS, i.DECISION_REASON, i.REVIEWED_BY, i.REVIEWED_AT, i.PURGED_AT "
        + "FROM DELETION_REQUEST_ITEMS i "
        + "LEFT JOIN USER_DATA d ON i.DATA_ID = d.DATA_ID "
        + "LEFT JOIN DATA_CATEGORIES c ON i.CATEGORY_CODE = c.CATEGORY_CODE "
        + "WHERE i.REQUEST_ID = ? "
        + "ORDER BY i.REQUEST_ITEM_ID ASC";

    private static final String EVALUATE_ITEMS_CALL =
        "BEGIN PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS(?, ?); END;";

    private static final String EXECUTE_PROCESSING_CALL =
        "BEGIN PKG_COMPLIANCE_ENGINE.EXECUTE_PROCESSING(?, ?, ?); END;";

    private static final String SELECT_REQUEST_COUNTS_SQL =
        "SELECT REQUEST_STATUS, "
        + "       COUNT(*) AS TOTAL_ITEMS, "
        + "       COUNT(CASE WHEN ITEM_STATUS = 'APPROVED' THEN 1 END) AS APPROVED_ITEMS, "
        + "       COUNT(CASE WHEN ITEM_STATUS = 'RETAINED' THEN 1 END) AS RETAINED_ITEMS, "
        + "       COUNT(CASE WHEN ITEM_STATUS = 'PURGED'   THEN 1 END) AS PURGED_ITEMS, "
        + "       COUNT(CASE WHEN ITEM_STATUS = 'PENDING'  THEN 1 END) AS PENDING_ITEMS "
        + "FROM DELETION_REQUEST_ITEMS i "
        + "JOIN DELETION_REQUESTS r ON i.REQUEST_ID = r.REQUEST_ID "
        + "WHERE r.REQUEST_ID = ? "
        + "GROUP BY r.REQUEST_STATUS";

    private static final String SELECT_RETENTION_RULES_SQL =
        "SELECT CATEGORY_CODE, CATEGORY_NAME, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, "
        + "       CURRENT_RETENTION_DAYS, IS_ACTIVE, LEGAL_BASIS, POLICY_PURPOSE, "
        + "       UPDATED_AT, UPDATED_BY_NAME "
        + "FROM VW_ACTIVE_RETENTION_POLICIES "
        + "ORDER BY CATEGORY_CODE ASC";

    private static final String SET_RETENTION_RULE_CALL =
        "BEGIN PKG_RULE_MANAGER.SET_RETENTION_RULE(?, ?, ?, ?, ?); END;";

    private static final String SELECT_LEGAL_HOLDS_SQL =
        "SELECT h.HOLD_ID, h.USER_ID, u.FULL_NAME AS USER_NAME, u.EMAIL AS USER_EMAIL, "
        + "       h.HOLD_SCOPE, h.CATEGORY_CODE, h.DATA_ID, h.HOLD_REASON, h.HOLD_STATUS, "
        + "       h.STARTS_AT, h.ENDS_AT, h.CREATED_AT, h.CREATED_BY, "
        + "       admin.FULL_NAME AS CREATOR_NAME, h.RELEASED_AT, h.RELEASED_BY, "
        + "       rel.FULL_NAME AS RELEASER_NAME, h.RELEASE_REASON "
        + "FROM LEGAL_HOLDS h "
        + "JOIN APP_USERS u ON h.USER_ID = u.USER_ID "
        + "LEFT JOIN APP_USERS admin ON h.CREATED_BY = admin.USER_ID "
        + "LEFT JOIN APP_USERS rel ON h.RELEASED_BY = rel.USER_ID "
        + "ORDER BY h.HOLD_ID DESC";

    private static final String CREATE_LEGAL_HOLD_CALL =
        "BEGIN PKG_RULE_MANAGER.CREATE_LEGAL_HOLD(?, ?, ?, ?, ?, ?, ?); END;";

    private static final String RELEASE_LEGAL_HOLD_CALL =
        "BEGIN PKG_RULE_MANAGER.RELEASE_LEGAL_HOLD(?, ?, ?); END;";

    private static final String SELECT_AUDIT_LOGS_SQL =
        "SELECT LOG_ID, ACTION_TIMESTAMP, ACTION_TYPE, ACTION_DETAILS, ACTION_REASON, "
        + "       REQUEST_ID, DATA_ID, ACTOR_USER_ID, ACTOR_NAME, ACTOR_ROLE, "
        + "       AFFECTED_USER_ID, AFFECTED_NAME, AFFECTED_EMAIL "
        + "FROM VW_COMPLIANCE_AUDIT_TRAIL "
        + "ORDER BY LOG_ID DESC";

    private static final String SELECT_USERS_DIRECTORY_SQL =
        "SELECT USER_ID, FULL_NAME, EMAIL, USER_ROLE, ACCOUNT_STATUS, CREATED_AT "
        + "FROM APP_USERS "
        + "ORDER BY USER_ID ASC";

    private final ConnectionFactory connectionFactory;

    public AdminPortalDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory, "ConnectionFactory must not be null");
    }

    // -------------------------------------------------------------------------
    // 1. Dashboard Governance KPIs
    // -------------------------------------------------------------------------

    public DashboardKpis getDashboardKpis() throws SQLException {
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(KPI_QUERY_SQL)) {
            stmt.setQueryTimeout(5);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new DashboardKpis(
                        rs.getLong("TOTAL_REQUESTS"),
                        rs.getLong("TOTAL_ITEMS"),
                        rs.getLong("APPROVED_ITEMS"),
                        rs.getLong("RETAINED_ITEMS"),
                        rs.getLong("PURGED_ITEMS"),
                        rs.getLong("ACTIVE_HOLDS")
                    );
                }
            }
        }
        return new DashboardKpis(0, 0, 0, 0, 0, 0);
    }

    // -------------------------------------------------------------------------
    // 2. Request Directory & Details
    // -------------------------------------------------------------------------

    public List<AdminRequestSummary> getAllRequests() throws SQLException {
        return getAllRequests(null);
    }

    public List<AdminRequestSummary> getAllRequests(Long userIdFilter) throws SQLException {
        List<AdminRequestSummary> list = new ArrayList<>();
        String sql;
        if (userIdFilter != null && userIdFilter > 0) {
            sql = "SELECT REQUEST_ID, USER_ID, USER_NAME, USER_EMAIL, REQUEST_DATE, "
                + "       REQUEST_STATUS, COMPLETED_AT, REQUEST_REASON, PROCESSING_NOTES, "
                + "       TOTAL_ITEMS_COUNT, APPROVED_ITEMS_COUNT, RETAINED_ITEMS_COUNT, "
                + "       PURGED_ITEMS_COUNT, PENDING_ITEMS_COUNT "
                + "FROM VW_DELETION_REQUEST_SUMMARY "
                + "WHERE USER_ID = ? "
                + "ORDER BY REQUEST_DATE DESC, REQUEST_ID DESC";
        } else {
            sql = SELECT_ALL_REQUESTS_SQL;
        }

        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setQueryTimeout(5);
            if (userIdFilter != null && userIdFilter > 0) {
                stmt.setLong(1, userIdFilter);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    long requestId = rs.getLong("REQUEST_ID");
                    long userId = rs.getLong("USER_ID");
                    String userName = rs.getString("USER_NAME");
                    String userEmail = rs.getString("USER_EMAIL");
                    Timestamp reqTs = rs.getTimestamp("REQUEST_DATE");
                    String status = rs.getString("REQUEST_STATUS");
                    Timestamp compTs = rs.getTimestamp("COMPLETED_AT");
                    String reason = rs.getString("REQUEST_REASON");
                    String notes = rs.getString("PROCESSING_NOTES");
                    int totalItems = rs.getInt("TOTAL_ITEMS_COUNT");
                    int approvedItems = rs.getInt("APPROVED_ITEMS_COUNT");
                    int retainedItems = rs.getInt("RETAINED_ITEMS_COUNT");
                    int purgedItems = rs.getInt("PURGED_ITEMS_COUNT");
                    int pendingItems = rs.getInt("PENDING_ITEMS_COUNT");

                    Instant requestDate = reqTs != null ? reqTs.toInstant() : null;
                    Instant completedAt = compTs != null ? compTs.toInstant() : null;

                    list.add(new AdminRequestSummary(
                        requestId, userId, userName, userEmail, requestDate,
                        reason, status, completedAt, notes,
                        totalItems, approvedItems, retainedItems, purgedItems, pendingItems
                    ));
                }
            }
        }
        return list;
    }

    public AdminRequestDetail getRequestDetails(long requestId) throws SQLException {
        AdminRequestDetail detail = null;

        try (Connection conn = connectionFactory.getConnection()) {
            // 1. Master Request Header & Requester Info
            try (PreparedStatement stmt = conn.prepareStatement(SELECT_REQUEST_BY_ID_SQL)) {
                stmt.setLong(1, requestId);
                stmt.setQueryTimeout(5);

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        long reqId = rs.getLong("REQUEST_ID");
                        long uId = rs.getLong("USER_ID");
                        String uName = rs.getString("USER_NAME");
                        String uEmail = rs.getString("USER_EMAIL");
                        Timestamp reqTs = rs.getTimestamp("REQUEST_DATE");
                        String reason = rs.getString("REASON");
                        String status = rs.getString("REQUEST_STATUS");
                        Timestamp compTs = rs.getTimestamp("COMPLETED_AT");
                        long procByVal = rs.getLong("PROCESSED_BY");
                        Long procBy = rs.wasNull() ? null : procByVal;
                        String notes = rs.getString("PROCESSING_NOTES");

                        Instant requestDate = reqTs != null ? reqTs.toInstant() : null;
                        Instant completedAt = compTs != null ? compTs.toInstant() : null;

                        detail = new AdminRequestDetail(
                            reqId, uId, uName, uEmail, requestDate,
                            reason, status, completedAt, procBy, notes
                        );
                    }
                }
            }

            if (detail == null) {
                return null;
            }

            // 2. Snapshotted Item Records
            try (PreparedStatement stmt = conn.prepareStatement(SELECT_ITEMS_WITH_DETAILS_SQL)) {
                stmt.setLong(1, requestId);
                stmt.setQueryTimeout(5);

                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        long itemId = rs.getLong("REQUEST_ITEM_ID");
                        long reqId = rs.getLong("REQUEST_ID");
                        long dataId = rs.getLong("DATA_ID");
                        String catCode = rs.getString("CATEGORY_CODE");
                        String catName = rs.getString("CATEGORY_NAME");
                        String sensitivity = rs.getString("SENSITIVITY_LEVEL");
                        String dataVal = rs.getString("DATA_VALUE");
                        Timestamp anchorTs = rs.getTimestamp("ANCHOR_DATE");
                        String itemStatus = rs.getString("ITEM_STATUS");
                        String decisionReason = rs.getString("DECISION_REASON");
                        long revByVal = rs.getLong("REVIEWED_BY");
                        Long revBy = rs.wasNull() ? null : revByVal;
                        Timestamp revTs = rs.getTimestamp("REVIEWED_AT");
                        Timestamp purTs = rs.getTimestamp("PURGED_AT");

                        Instant anchorDate = anchorTs != null ? anchorTs.toInstant() : null;
                        Instant reviewedAt = revTs != null ? revTs.toInstant() : null;
                        Instant purgedAt = purTs != null ? purTs.toInstant() : null;

                        detail.addItem(new AdminRequestItem(
                            itemId, reqId, dataId, catCode, catName, sensitivity,
                            dataVal, anchorDate, itemStatus, decisionReason, revBy, reviewedAt, purgedAt
                        ));
                    }
                }
            }
        }

        return detail;
    }

    // -------------------------------------------------------------------------
    // 3. Multi-Gate Item Evaluation & Processing
    // -------------------------------------------------------------------------

    public EvaluationResult evaluateRequest(long requestId, long adminId) throws SQLException {
        try (Connection conn = connectionFactory.getConnection()) {
            // 1. Invoke authoritative PL/SQL procedure
            try (CallableStatement cs = conn.prepareCall(EVALUATE_ITEMS_CALL)) {
                cs.setLong(1, requestId);
                cs.setLong(2, adminId);
                cs.setQueryTimeout(10);
                cs.execute();
            }

            // 2. Query updated item metrics post-evaluation
            try (PreparedStatement stmt = conn.prepareStatement(SELECT_REQUEST_COUNTS_SQL)) {
                stmt.setLong(1, requestId);
                stmt.setQueryTimeout(5);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        String status = rs.getString("REQUEST_STATUS");
                        int total = rs.getInt("TOTAL_ITEMS");
                        int approved = rs.getInt("APPROVED_ITEMS");
                        int retained = rs.getInt("RETAINED_ITEMS");

                        return new EvaluationResult(
                            requestId, status, total, approved, retained,
                            "Item review completed. Evaluated against active legal holds and category retention rules."
                        );
                    }
                }
            }
        }
        return new EvaluationResult(requestId, "PROCESSING", 0, 0, 0, "Evaluation complete.");
    }

    public ProcessingResult processRequest(long requestId, long adminId, boolean dryRun) throws SQLException {
        try (Connection conn = connectionFactory.getConnection()) {
            // 1. Invoke authoritative PL/SQL procedure
            String dryRunParam = dryRun ? "TRUE" : "FALSE";
            try (CallableStatement cs = conn.prepareCall(EXECUTE_PROCESSING_CALL)) {
                cs.setLong(1, requestId);
                cs.setLong(2, adminId);
                cs.setString(3, dryRunParam);
                cs.setQueryTimeout(15);
                cs.execute();
            }

            // 2. Query updated counts post-execution
            try (PreparedStatement stmt = conn.prepareStatement(SELECT_REQUEST_COUNTS_SQL)) {
                stmt.setLong(1, requestId);
                stmt.setQueryTimeout(5);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        String status = rs.getString("REQUEST_STATUS");
                        int total = rs.getInt("TOTAL_ITEMS");
                        int approved = rs.getInt("APPROVED_ITEMS");
                        int retained = rs.getInt("RETAINED_ITEMS");
                        int purged = rs.getInt("PURGED_ITEMS");

                        String message = dryRun
                            ? "DRY-RUN SIMULATION COMPLETE: Verified " + approved + " eligible for purge, " + retained + " retained. Zero records altered."
                            : "LIVE SOFT-PURGE COMPLETE: " + purged + " items permanently redacted, " + retained + " items retained. Account deactivated.";

                        int candidateOrPurged = dryRun ? approved : purged;
                        return new ProcessingResult(requestId, status, dryRun, total, candidateOrPurged, retained, message);
                    }
                }
            }
        }
        return new ProcessingResult(requestId, dryRun ? "PROCESSING" : "COMPLETED", dryRun, 0, 0, 0, "Processing complete.");
    }

    // -------------------------------------------------------------------------
    // 4. Statutory Retention Rules
    // -------------------------------------------------------------------------

    public List<RetentionRule> getRetentionRules() throws SQLException {
        List<RetentionRule> rules = new ArrayList<>();
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_RETENTION_RULES_SQL)) {
            stmt.setQueryTimeout(5);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String catCode = rs.getString("CATEGORY_CODE");
                    String catName = rs.getString("CATEGORY_NAME");
                    String sens = rs.getString("SENSITIVITY_LEVEL");
                    long defDays = rs.getLong("DEFAULT_RETENTION_DAYS");
                    long curDays = rs.getLong("CURRENT_RETENTION_DAYS");
                    int active = rs.getInt("IS_ACTIVE");
                    String legalBasis = rs.getString("LEGAL_BASIS");
                    String purpose = rs.getString("POLICY_PURPOSE");
                    Timestamp upTs = rs.getTimestamp("UPDATED_AT");
                    String updatedByName = rs.getString("UPDATED_BY_NAME");

                    Instant updatedAt = upTs != null ? upTs.toInstant() : null;

                    rules.add(new RetentionRule(
                        catCode, catName, sens, defDays, curDays, active,
                        legalBasis, purpose, updatedAt, updatedByName
                    ));
                }
            }
        }
        return rules;
    }

    public void updateRetentionRule(String categoryCode, long retentionDays, int isActive, long adminId, String reason) throws SQLException {
        try (Connection conn = connectionFactory.getConnection();
             CallableStatement cs = conn.prepareCall(SET_RETENTION_RULE_CALL)) {
            cs.setString(1, categoryCode);
            cs.setLong(2, retentionDays);
            cs.setInt(3, isActive);
            cs.setLong(4, adminId);
            cs.setString(5, reason);
            cs.setQueryTimeout(10);
            cs.execute();
        }
    }

    // -------------------------------------------------------------------------
    // 5. Legal Holds Governance
    // -------------------------------------------------------------------------

    public List<LegalHold> getLegalHolds() throws SQLException {
        List<LegalHold> list = new ArrayList<>();
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_LEGAL_HOLDS_SQL)) {
            stmt.setQueryTimeout(5);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    long holdId = rs.getLong("HOLD_ID");
                    long userId = rs.getLong("USER_ID");
                    String userName = rs.getString("USER_NAME");
                    String userEmail = rs.getString("USER_EMAIL");
                    String scope = rs.getString("HOLD_SCOPE");
                    String catCode = rs.getString("CATEGORY_CODE");
                    long dataIdVal = rs.getLong("DATA_ID");
                    Long dataId = rs.wasNull() ? null : dataIdVal;
                    String reason = rs.getString("HOLD_REASON");
                    String status = rs.getString("HOLD_STATUS");
                    Timestamp startTs = rs.getTimestamp("STARTS_AT");
                    Timestamp endTs = rs.getTimestamp("ENDS_AT");
                    long createdByVal = rs.getLong("CREATED_BY");
                    Long createdBy = rs.wasNull() ? null : createdByVal;
                    String creatorName = rs.getString("CREATOR_NAME");
                    Timestamp relTs = rs.getTimestamp("RELEASED_AT");
                    long relByVal = rs.getLong("RELEASED_BY");
                    Long releasedBy = rs.wasNull() ? null : relByVal;
                    String releaserName = rs.getString("RELEASER_NAME");
                    String releaseReason = rs.getString("RELEASE_REASON");

                    Instant startsAt = startTs != null ? startTs.toInstant() : null;
                    Instant endsAt = endTs != null ? endTs.toInstant() : null;
                    Instant releasedAt = relTs != null ? relTs.toInstant() : null;

                    list.add(new LegalHold(
                        holdId, userId, userName, userEmail, scope, catCode, dataId,
                        reason, status, startsAt, endsAt, createdBy, creatorName,
                        releasedAt, releasedBy, releaserName, releaseReason
                    ));
                }
            }
        }
        return list;
    }

    public long createLegalHold(long userId, String scope, String categoryCode, Long dataId, String reason, long adminId) throws SQLException {
        try (Connection conn = connectionFactory.getConnection();
             CallableStatement cs = conn.prepareCall(CREATE_LEGAL_HOLD_CALL)) {
            cs.setLong(1, userId);
            cs.setString(2, scope);
            if (categoryCode != null && !categoryCode.trim().isEmpty()) {
                cs.setString(3, categoryCode.trim());
            } else {
                cs.setNull(3, Types.VARCHAR);
            }
            if (dataId != null && dataId > 0) {
                cs.setLong(4, dataId);
            } else {
                cs.setNull(4, Types.NUMERIC);
            }
            cs.setString(5, reason);
            cs.setLong(6, adminId);
            cs.registerOutParameter(7, Types.NUMERIC);
            cs.setQueryTimeout(10);

            cs.execute();
            return cs.getLong(7);
        }
    }

    public void releaseLegalHold(long holdId, long adminId, String releaseReason) throws SQLException {
        try (Connection conn = connectionFactory.getConnection();
             CallableStatement cs = conn.prepareCall(RELEASE_LEGAL_HOLD_CALL)) {
            cs.setLong(1, holdId);
            cs.setLong(2, adminId);
            cs.setString(3, releaseReason);
            cs.setQueryTimeout(10);
            cs.execute();
        }
    }

    // -------------------------------------------------------------------------
    // 6. Immutable Compliance Audit Trail
    // -------------------------------------------------------------------------

    public List<AuditLogEntry> getAuditLogs(Long requestIdFilter, String actionTypeFilter, int limit) throws SQLException {
        List<AuditLogEntry> logs = new ArrayList<>();
        StringBuilder sql = new StringBuilder(SELECT_AUDIT_LOGS_SQL);
        List<Object> params = new ArrayList<>();

        boolean hasWhere = false;
        if (requestIdFilter != null && requestIdFilter > 0) {
            sql.append(" WHERE REQUEST_ID = ?");
            params.add(requestIdFilter);
            hasWhere = true;
        }
        if (actionTypeFilter != null && !actionTypeFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(actionTypeFilter.trim())) {
            sql.append(hasWhere ? " AND ACTION_TYPE = ?" : " WHERE ACTION_TYPE = ?");
            params.add(actionTypeFilter.trim().toUpperCase());
        }

        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Long) {
                    stmt.setLong(i + 1, (Long) p);
                } else {
                    stmt.setString(i + 1, (String) p);
                }
            }

            stmt.setQueryTimeout(5);
            try (ResultSet rs = stmt.executeQuery()) {
                int count = 0;
                while (rs.next() && (limit <= 0 || count < limit)) {
                    long logId = rs.getLong("LOG_ID");
                    Timestamp ts = rs.getTimestamp("ACTION_TIMESTAMP");
                    String actionType = rs.getString("ACTION_TYPE");
                    String details = rs.getString("ACTION_DETAILS");
                    String reason = rs.getString("ACTION_REASON");
                    long reqIdVal = rs.getLong("REQUEST_ID");
                    Long reqId = rs.wasNull() ? null : reqIdVal;
                    long dIdVal = rs.getLong("DATA_ID");
                    Long dId = rs.wasNull() ? null : dIdVal;
                    long actorIdVal = rs.getLong("ACTOR_USER_ID");
                    Long actorId = rs.wasNull() ? null : actorIdVal;
                    String actorName = rs.getString("ACTOR_NAME");
                    String actorRole = rs.getString("ACTOR_ROLE");
                    long affIdVal = rs.getLong("AFFECTED_USER_ID");
                    Long affectedId = rs.wasNull() ? null : affIdVal;
                    String affName = rs.getString("AFFECTED_NAME");
                    String affEmail = rs.getString("AFFECTED_EMAIL");

                    Instant timestamp = ts != null ? ts.toInstant() : null;

                    logs.add(new AuditLogEntry(
                        logId, timestamp, actionType, details, reason,
                        reqId, dId, actorId, actorName, actorRole,
                        affectedId, affName, affEmail
                    ));
                    count++;
                }
            }
        }
        return logs;
    }

    // -------------------------------------------------------------------------
    // 7. Users Directory (Excludes Secrets)
    // -------------------------------------------------------------------------

    public List<UserDirectoryEntry> getUsersDirectory() throws SQLException {
        List<UserDirectoryEntry> list = new ArrayList<>();
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_USERS_DIRECTORY_SQL)) {
            stmt.setQueryTimeout(5);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    long userId = rs.getLong("USER_ID");
                    String name = rs.getString("FULL_NAME");
                    String email = rs.getString("EMAIL");
                    String role = rs.getString("USER_ROLE");
                    String status = rs.getString("ACCOUNT_STATUS");
                    Timestamp crTs = rs.getTimestamp("CREATED_AT");

                    Instant createdAt = crTs != null ? crTs.toInstant() : null;
                    list.add(new UserDirectoryEntry(userId, name, email, role, status, createdAt));
                }
            }
        }
        return list;
    }

    public Optional<UserDirectoryEntry> getUserById(long userId) throws SQLException {
        String sql = "SELECT USER_ID, FULL_NAME, EMAIL, USER_ROLE, ACCOUNT_STATUS, CREATED_AT "
                   + "FROM APP_USERS WHERE USER_ID = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, userId);
            stmt.setQueryTimeout(3);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    long id = rs.getLong("USER_ID");
                    String name = rs.getString("FULL_NAME");
                    String email = rs.getString("EMAIL");
                    String role = rs.getString("USER_ROLE");
                    String status = rs.getString("ACCOUNT_STATUS");
                    Timestamp crTs = rs.getTimestamp("CREATED_AT");

                    Instant createdAt = crTs != null ? crTs.toInstant() : null;
                    return Optional.of(new UserDirectoryEntry(id, name, email, role, status, createdAt));
                }
            }
        }
        return Optional.empty();
    }

    // =========================================================================
    // Immutable Data Transfer Objects & Dual-Key Serializers
    // =========================================================================

    public static final class DashboardKpis {
        private final long totalRequests;
        private final long totalItems;
        private final long approvedItems;
        private final long retainedItems;
        private final long purgedItems;
        private final long activeHolds;

        public DashboardKpis(long totalRequests, long totalItems, long approvedItems,
                             long retainedItems, long purgedItems, long activeHolds) {
            this.totalRequests = totalRequests;
            this.totalItems = totalItems;
            this.approvedItems = approvedItems;
            this.retainedItems = retainedItems;
            this.purgedItems = purgedItems;
            this.activeHolds = activeHolds;
        }

        public long getTotalRequests() { return totalRequests; }
        public long getTotalItems() { return totalItems; }
        public long getApprovedItems() { return approvedItems; }
        public long getRetainedItems() { return retainedItems; }
        public long getPurgedItems() { return purgedItems; }
        public long getActiveHolds() { return activeHolds; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("totalRequests", totalRequests)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("totalItems", totalItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("approvedItems", approvedItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retainedItems", retainedItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("purgedItems", purgedItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("activeHolds", activeHolds)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }

    public static final class AdminRequestSummary {
        private final long requestId;
        private final long userId;
        private final String userName;
        private final String userEmail;
        private final Instant requestDate;
        private final String reason;
        private final String status;
        private final Instant completedAt;
        private final String processingNotes;
        private final int totalItems;
        private final int approvedItems;
        private final int retainedItems;
        private final int purgedItems;
        private final int pendingItems;

        public AdminRequestSummary(long requestId, long userId, String userName, String userEmail,
                                   Instant requestDate, String reason, String status, Instant completedAt,
                                   String processingNotes, int totalItems, int approvedItems,
                                   int retainedItems, int purgedItems, int pendingItems) {
            this.requestId = requestId;
            this.userId = userId;
            this.userName = userName != null ? userName : "Unknown User";
            this.userEmail = userEmail != null ? userEmail : "N/A";
            this.requestDate = requestDate;
            this.reason = reason != null ? reason : "";
            this.status = status != null ? status : "PENDING";
            this.completedAt = completedAt;
            this.processingNotes = processingNotes;
            this.totalItems = totalItems;
            this.approvedItems = approvedItems;
            this.retainedItems = retainedItems;
            this.purgedItems = purgedItems;
            this.pendingItems = pendingItems;
        }

        public long getRequestId() { return requestId; }
        public long getUserId() { return userId; }
        public String getUserName() { return userName; }
        public String getUserEmail() { return userEmail; }
        public String getStatus() { return status; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("id", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("requestId", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("userId", userId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("userName", userName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("userEmail", userEmail)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("date", requestDate != null ? requestDate.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("requestDate", requestDate != null ? requestDate.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("reason", reason)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("status", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("requestStatus", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("completedAt", completedAt != null ? completedAt.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("notes", processingNotes)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("processingNotes", processingNotes)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("totalItems", totalItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("totalItemsCount", totalItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("approvedItems", approvedItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("approvedItemsCount", approvedItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retainedItems", retainedItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retainedItemsCount", retainedItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("purgedItems", purgedItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("purgedItemsCount", purgedItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("pendingItems", pendingItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("pendingItemsCount", pendingItems)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }

    public static final class AdminRequestDetail {
        private final long requestId;
        private final long userId;
        private final String userName;
        private final String userEmail;
        private final Instant requestDate;
        private final String reason;
        private final String status;
        private final Instant completedAt;
        private final Long processedBy;
        private final String processingNotes;
        private final List<AdminRequestItem> items = new ArrayList<>();

        public AdminRequestDetail(long requestId, long userId, String userName, String userEmail,
                                  Instant requestDate, String reason, String status,
                                  Instant completedAt, Long processedBy, String processingNotes) {
            this.requestId = requestId;
            this.userId = userId;
            this.userName = userName != null ? userName : "Unknown User";
            this.userEmail = userEmail != null ? userEmail : "N/A";
            this.requestDate = requestDate;
            this.reason = reason != null ? reason : "";
            this.status = status != null ? status : "PENDING";
            this.completedAt = completedAt;
            this.processedBy = processedBy;
            this.processingNotes = processingNotes;
        }

        public void addItem(AdminRequestItem item) {
            if (item != null) items.add(item);
        }

        public long getRequestId() { return requestId; }
        public String getStatus() { return status; }
        public List<AdminRequestItem> getItems() { return items; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("id", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("requestId", requestId)).append(",\n");
            sb.append("  \"user\": {\n");
            sb.append("    ").append(JsonUtil.numProp("id", userId)).append(",\n");
            sb.append("    ").append(JsonUtil.numProp("userId", userId)).append(",\n");
            sb.append("    ").append(JsonUtil.stringProp("name", userName)).append(",\n");
            sb.append("    ").append(JsonUtil.stringProp("email", userEmail)).append("\n");
            sb.append("  },\n");
            sb.append("  ").append(JsonUtil.stringProp("userName", userName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("userEmail", userEmail)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("date", requestDate != null ? requestDate.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("requestDate", requestDate != null ? requestDate.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("reason", reason)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("status", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("requestStatus", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("completedAt", completedAt != null ? completedAt.toString() : null)).append(",\n");
            if (processedBy != null) {
                sb.append("  ").append(JsonUtil.numProp("processedBy", processedBy)).append(",\n");
            } else {
                sb.append("  \"processedBy\": null,\n");
            }
            sb.append("  ").append(JsonUtil.stringProp("notes", processingNotes)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("processingNotes", processingNotes)).append(",\n");
            sb.append("  \"items\": [\n");
            for (int i = 0; i < items.size(); i++) {
                sb.append("    ").append(items.get(i).toJson().replace("\n", "\n    "));
                if (i < items.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ]\n");
            sb.append("}");
            return sb.toString();
        }
    }

    public static final class AdminRequestItem {
        private final long requestItemId;
        private final long requestId;
        private final long dataId;
        private final String categoryCode;
        private final String categoryName;
        private final String sensitivity;
        private final String dataValue;
        private final Instant anchorDate;
        private final String itemStatus;
        private final String decisionReason;
        private final Long reviewedBy;
        private final Instant reviewedAt;
        private final Instant purgedAt;

        public AdminRequestItem(long requestItemId, long requestId, long dataId,
                                String categoryCode, String categoryName, String sensitivity,
                                String dataValue, Instant anchorDate, String itemStatus,
                                String decisionReason, Long reviewedBy, Instant reviewedAt, Instant purgedAt) {
            this.requestItemId = requestItemId;
            this.requestId = requestId;
            this.dataId = dataId;
            this.categoryCode = categoryCode != null ? categoryCode : "";
            this.categoryName = categoryName != null ? categoryName : "";
            this.sensitivity = sensitivity != null ? sensitivity : "STANDARD";
            this.dataValue = dataValue != null ? dataValue : "";
            this.anchorDate = anchorDate;
            this.itemStatus = itemStatus != null ? itemStatus : "PENDING";
            this.decisionReason = decisionReason;
            this.reviewedBy = reviewedBy;
            this.reviewedAt = reviewedAt;
            this.purgedAt = purgedAt;
        }

        public long getRequestItemId() { return requestItemId; }
        public String getItemStatus() { return itemStatus; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("id", requestItemId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("requestItemId", requestItemId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("requestId", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("dataId", dataId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryCode", categoryCode)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryName", categoryName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("sensitivity", sensitivity)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("value", dataValue)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("dataValue", dataValue)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("anchorDate", anchorDate != null ? anchorDate.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("status", itemStatus)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("itemStatus", itemStatus)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("decisionReason", decisionReason != null ? decisionReason : "Awaiting rule gate evaluation")).append(",\n");
            if (reviewedBy != null) {
                sb.append("  ").append(JsonUtil.numProp("reviewedBy", reviewedBy)).append(",\n");
            } else {
                sb.append("  \"reviewedBy\": null,\n");
            }
            sb.append("  ").append(JsonUtil.stringProp("reviewedAt", reviewedAt != null ? reviewedAt.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("purgedAt", purgedAt != null ? purgedAt.toString() : null)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }

    public static final class EvaluationResult {
        private final long requestId;
        private final String status;
        private final int totalItems;
        private final int approvedCount;
        private final int retainedCount;
        private final String message;

        public EvaluationResult(long requestId, String status, int totalItems,
                                int approvedCount, int retainedCount, String message) {
            this.requestId = requestId;
            this.status = status;
            this.totalItems = totalItems;
            this.approvedCount = approvedCount;
            this.retainedCount = retainedCount;
            this.message = message;
        }

        public long getRequestId() { return requestId; }
        public int getApprovedCount() { return approvedCount; }
        public int getRetainedCount() { return retainedCount; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("requestId", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("id", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("status", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("requestStatus", status)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("totalItems", totalItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("approvedCount", approvedCount)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("approvedItems", approvedCount)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retainedCount", retainedCount)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retainedItems", retainedCount)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("message", message)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }

    public static final class ProcessingResult {
        private final long requestId;
        private final String status;
        private final boolean dryRun;
        private final int totalItems;
        private final int candidateOrPurgedCount;
        private final int retainedCount;
        private final String message;

        public ProcessingResult(long requestId, String status, boolean dryRun, int totalItems,
                                int candidateOrPurgedCount, int retainedCount, String message) {
            this.requestId = requestId;
            this.status = status;
            this.dryRun = dryRun;
            this.totalItems = totalItems;
            this.candidateOrPurgedCount = candidateOrPurgedCount;
            this.retainedCount = retainedCount;
            this.message = message;
        }

        public long getRequestId() { return requestId; }
        public boolean isDryRun() { return dryRun; }
        public int getCandidateOrPurgedCount() { return candidateOrPurgedCount; }
        public int getRetainedCount() { return retainedCount; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("requestId", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("id", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("status", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("requestStatus", status)).append(",\n");
            sb.append("  ").append(JsonUtil.boolProp("dryRun", dryRun)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("totalItems", totalItems)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("purgeCandidates", candidateOrPurgedCount)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("purgedCount", candidateOrPurgedCount)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("purgedItems", candidateOrPurgedCount)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retainedCount", retainedCount)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retainedItems", retainedCount)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("message", message)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }

    public static final class RetentionRule {
        private final String categoryCode;
        private final String categoryName;
        private final String sensitivity;
        private final long defaultDays;
        private final long retentionDays;
        private final int isActive;
        private final String legalBasis;
        private final String policyPurpose;
        private final Instant updatedAt;
        private final String updatedByName;

        public RetentionRule(String categoryCode, String categoryName, String sensitivity,
                             long defaultDays, long retentionDays, int isActive,
                             String legalBasis, String policyPurpose, Instant updatedAt, String updatedByName) {
            this.categoryCode = categoryCode;
            this.categoryName = categoryName != null ? categoryName : categoryCode;
            this.sensitivity = sensitivity != null ? sensitivity : "STANDARD";
            this.defaultDays = defaultDays;
            this.retentionDays = retentionDays;
            this.isActive = isActive;
            this.legalBasis = legalBasis != null ? legalBasis : "";
            this.policyPurpose = policyPurpose != null ? policyPurpose : "";
            this.updatedAt = updatedAt;
            this.updatedByName = updatedByName != null ? updatedByName : "System Default";
        }

        public String getCategoryCode() { return categoryCode; }
        public long getRetentionDays() { return retentionDays; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryCode", categoryCode)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("code", categoryCode)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryName", categoryName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("name", categoryName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("description", policyPurpose)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("sensitivity", sensitivity)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("defaultDays", defaultDays)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("defaultRetentionDays", defaultDays)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retentionDays", retentionDays)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("currentRetentionDays", retentionDays)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("isActive", isActive)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("legalBasis", legalBasis)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("policyPurpose", policyPurpose)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("updatedAt", updatedAt != null ? updatedAt.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("updatedByName", updatedByName)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }

    public static final class LegalHold {
        private final long holdId;
        private final long userId;
        private final String userName;
        private final String userEmail;
        private final String scope;
        private final String categoryCode;
        private final Long dataId;
        private final String reason;
        private final String status;
        private final Instant startsAt;
        private final Instant endsAt;
        private final Long createdBy;
        private final String creatorName;
        private final Instant releasedAt;
        private final Long releasedBy;
        private final String releaserName;
        private final String releaseReason;

        public LegalHold(long holdId, long userId, String userName, String userEmail,
                         String scope, String categoryCode, Long dataId, String reason,
                         String status, Instant startsAt, Instant endsAt, Long createdBy,
                         String creatorName, Instant releasedAt, Long releasedBy,
                         String releaserName, String releaseReason) {
            this.holdId = holdId;
            this.userId = userId;
            this.userName = userName != null ? userName : "User #" + userId;
            this.userEmail = userEmail != null ? userEmail : "N/A";
            this.scope = scope != null ? scope : "USER_LEVEL";
            this.categoryCode = categoryCode;
            this.dataId = dataId;
            this.reason = reason != null ? reason : "";
            this.status = status != null ? status : "ACTIVE";
            this.startsAt = startsAt;
            this.endsAt = endsAt;
            this.createdBy = createdBy;
            this.creatorName = creatorName != null ? creatorName : "Admin";
            this.releasedAt = releasedAt;
            this.releasedBy = releasedBy;
            this.releaserName = releaserName;
            this.releaseReason = releaseReason;
        }

        public long getHoldId() { return holdId; }
        public String getStatus() { return status; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("id", holdId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("holdId", holdId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("userId", userId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("userName", userName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("userEmail", userEmail)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("scope", scope)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryCode", categoryCode)).append(",\n");
            if (dataId != null) {
                sb.append("  ").append(JsonUtil.numProp("dataId", dataId)).append(",\n");
            } else {
                sb.append("  \"dataId\": null,\n");
            }
            sb.append("  ").append(JsonUtil.stringProp("reason", reason)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("status", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("holdStatus", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("startsAt", startsAt != null ? startsAt.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("endsAt", endsAt != null ? endsAt.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("creatorName", creatorName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("releasedAt", releasedAt != null ? releasedAt.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("releaserName", releaserName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("releaseReason", releaseReason)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }

    public static final class AuditLogEntry {
        private final long logId;
        private final Instant timestamp;
        private final String actionType;
        private final String actionDetails;
        private final String reason;
        private final Long requestId;
        private final Long dataId;
        private final Long actorUserId;
        private final String actorName;
        private final String actorRole;
        private final Long affectedUserId;
        private final String affectedName;
        private final String affectedEmail;

        public AuditLogEntry(long logId, Instant timestamp, String actionType,
                             String actionDetails, String reason, Long requestId,
                             Long dataId, Long actorUserId, String actorName,
                             String actorRole, Long affectedUserId, String affectedName,
                             String affectedEmail) {
            this.logId = logId;
            this.timestamp = timestamp;
            this.actionType = actionType != null ? actionType : "UNKNOWN";
            this.actionDetails = actionDetails != null ? actionDetails : "";
            this.reason = reason;
            this.requestId = requestId;
            this.dataId = dataId;
            this.actorUserId = actorUserId;
            this.actorName = actorName != null ? actorName : (actorUserId != null ? "User #" + actorUserId : "System");
            this.actorRole = actorRole != null ? actorRole : "SYSTEM";
            this.affectedUserId = affectedUserId;
            this.affectedName = affectedName != null ? affectedName : (affectedUserId != null ? "User #" + affectedUserId : "None");
            this.affectedEmail = affectedEmail;
        }

        public long getLogId() { return logId; }
        public String getActionType() { return actionType; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("id", logId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("logId", logId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("timestamp", timestamp != null ? timestamp.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("actionType", actionType)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("actionDetails", actionDetails)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("reason", reason)).append(",\n");
            if (requestId != null) {
                sb.append("  ").append(JsonUtil.numProp("requestId", requestId)).append(",\n");
            } else {
                sb.append("  \"requestId\": null,\n");
            }
            if (dataId != null) {
                sb.append("  ").append(JsonUtil.numProp("dataId", dataId)).append(",\n");
            } else {
                sb.append("  \"dataId\": null,\n");
            }
            if (actorUserId != null) {
                sb.append("  ").append(JsonUtil.numProp("actorUserId", actorUserId)).append(",\n");
            } else {
                sb.append("  \"actorUserId\": null,\n");
            }
            sb.append("  ").append(JsonUtil.stringProp("actorName", actorName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("actorRole", actorRole)).append(",\n");
            if (affectedUserId != null) {
                sb.append("  ").append(JsonUtil.numProp("affectedUserId", affectedUserId)).append(",\n");
            } else {
                sb.append("  \"affectedUserId\": null,\n");
            }
            sb.append("  ").append(JsonUtil.stringProp("affectedName", affectedName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("affectedEmail", affectedEmail)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }

    public static final class UserDirectoryEntry {
        private final long userId;
        private final String fullName;
        private final String email;
        private final String role;
        private final String status;
        private final Instant createdAt;

        public UserDirectoryEntry(long userId, String fullName, String email,
                                  String role, String status, Instant createdAt) {
            this.userId = userId;
            this.fullName = fullName != null ? fullName : "";
            this.email = email != null ? email : "";
            this.role = role != null ? role : "USER";
            this.status = status != null ? status : "ACTIVE";
            this.createdAt = createdAt;
        }

        public long getUserId() { return userId; }
        public String getRole() { return role; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("id", userId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("userId", userId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("name", fullName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("fullName", fullName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("email", email)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("role", role)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("userRole", role)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("status", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("accountStatus", status)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("description", "Registered " + role + " Account")).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("createdAt", createdAt != null ? createdAt.toString() : null)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }
}
