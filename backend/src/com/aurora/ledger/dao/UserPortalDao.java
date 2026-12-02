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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for User Portal operations in AURORA LEDGER.
 *
 * <p>Handles:
 * <ul>
 *   <li>Personal data footprint retrieval from {@code USER_DATA}, {@code DATA_CATEGORIES}, and {@code RETENTION_RULES}.</li>
 *   <li>Right to Be Forgotten deletion request submission via {@code PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST}.</li>
 *   <li>Deletion request status and item breakdown retrieval from {@code DELETION_REQUESTS} and {@code DELETION_REQUEST_ITEMS}.</li>
 * </ul>
 */
public class UserPortalDao {

    private static final String SELECT_USER_DATA_SQL =
        "SELECT d.DATA_ID, d.USER_ID, d.CATEGORY_CODE, c.CATEGORY_NAME, c.SENSITIVITY_LEVEL, "
        + "       d.DATA_VALUE, d.ANCHOR_DATE, d.IS_PURGED, d.PURGED_AT, "
        + "       COALESCE(r.RETENTION_DAYS, c.DEFAULT_RETENTION_DAYS) AS RETENTION_DAYS, "
        + "       COALESCE(r.LEGAL_BASIS, 'Default Category Standard') AS LEGAL_BASIS "
        + "FROM USER_DATA d "
        + "JOIN DATA_CATEGORIES c ON d.CATEGORY_CODE = c.CATEGORY_CODE "
        + "LEFT JOIN RETENTION_RULES r "
        + "       ON d.CATEGORY_CODE = r.CATEGORY_CODE AND r.IS_ACTIVE = 1 "
        + "WHERE d.USER_ID = ? "
        + "ORDER BY d.DATA_ID ASC";

    private static final String SUBMIT_REQUEST_CALL =
        "BEGIN PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST(?, ?, ?); END;";

    private static final String SELECT_USER_REQUESTS_SQL =
        "SELECT REQUEST_ID, USER_ID, REQUEST_DATE, REASON, REQUEST_STATUS, "
        + "       COMPLETED_AT, PROCESSED_BY, PROCESSING_NOTES "
        + "FROM DELETION_REQUESTS "
        + "WHERE USER_ID = ? "
        + "ORDER BY REQUEST_ID DESC";

    private static final String SELECT_REQUEST_ITEMS_FOR_USER_SQL =
        "SELECT i.REQUEST_ITEM_ID, i.REQUEST_ID, i.DATA_ID, i.CATEGORY_CODE, i.ITEM_STATUS, "
        + "       i.DECISION_REASON, i.REVIEWED_BY, i.REVIEWED_AT, i.PURGED_AT "
        + "FROM DELETION_REQUEST_ITEMS i "
        + "JOIN DELETION_REQUESTS r ON i.REQUEST_ID = r.REQUEST_ID "
        + "WHERE r.USER_ID = ? "
        + "ORDER BY i.REQUEST_ID DESC, i.REQUEST_ITEM_ID ASC";

    private final ConnectionFactory connectionFactory;

    public UserPortalDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory, "ConnectionFactory must not be null");
    }

    /**
     * Retrieves all personal data records for the specified user.
     *
     * @param userId target user ID
     * @return list of UserDataRecord objects (empty if no data found)
     * @throws SQLException on database connectivity or query execution failure
     */
    public List<UserDataRecord> getUserData(long userId) throws SQLException {
        List<UserDataRecord> list = new ArrayList<>();

        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_USER_DATA_SQL)) {

            stmt.setLong(1, userId);
            stmt.setQueryTimeout(5);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    long dataId = rs.getLong("DATA_ID");
                    long uId = rs.getLong("USER_ID");
                    String catCode = rs.getString("CATEGORY_CODE");
                    String catName = rs.getString("CATEGORY_NAME");
                    String sensitivity = rs.getString("SENSITIVITY_LEVEL");
                    String dataValue = rs.getString("DATA_VALUE");
                    Timestamp anchorTs = rs.getTimestamp("ANCHOR_DATE");
                    int isPurged = rs.getInt("IS_PURGED");
                    Timestamp purgedTs = rs.getTimestamp("PURGED_AT");
                    long retentionDays = rs.getLong("RETENTION_DAYS");
                    String legalBasis = rs.getString("LEGAL_BASIS");

                    Instant anchorDate = anchorTs != null ? anchorTs.toInstant() : null;
                    Instant purgedAt = purgedTs != null ? purgedTs.toInstant() : null;

                    list.add(new UserDataRecord(
                        dataId, uId, catCode, catName, sensitivity,
                        dataValue, anchorDate, isPurged, purgedAt,
                        retentionDays, legalBasis
                    ));
                }
            }
        }

        return list;
    }

    /**
     * Submits a Right to Be Forgotten deletion request using the authoritative Oracle PL/SQL package procedure.
     *
     * @param userId user ID submitting the request
     * @param reason non-blank reason for requesting erasure
     * @return generated REQUEST_ID
     * @throws SQLException on constraint violation or Oracle error
     */
    public long submitDeletionRequest(long userId, String reason) throws SQLException {
        try (Connection conn = connectionFactory.getConnection();
             CallableStatement cs = conn.prepareCall(SUBMIT_REQUEST_CALL)) {

            cs.setLong(1, userId);
            cs.setString(2, reason != null ? reason.trim() : "");
            cs.registerOutParameter(3, Types.NUMERIC);
            cs.setQueryTimeout(10);

            cs.execute();

            return cs.getLong(3);
        }
    }

    /**
     * Retrieves the history of deletion requests submitted by the specified user, including item aggregates and breakdowns.
     *
     * @param userId target user ID
     * @return list of DeletionRequestRecord objects (empty if no requests found)
     * @throws SQLException on database connectivity or query execution failure
     */
    public List<DeletionRequestRecord> getUserRequests(long userId) throws SQLException {
        List<DeletionRequestRecord> requests = new ArrayList<>();
        Map<Long, DeletionRequestRecord> requestMap = new LinkedHashMap<>();

        try (Connection conn = connectionFactory.getConnection()) {

            // 1. Fetch master deletion requests
            try (PreparedStatement stmt = conn.prepareStatement(SELECT_USER_REQUESTS_SQL)) {
                stmt.setLong(1, userId);
                stmt.setQueryTimeout(5);

                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        long requestId = rs.getLong("REQUEST_ID");
                        long uId = rs.getLong("USER_ID");
                        Timestamp reqTs = rs.getTimestamp("REQUEST_DATE");
                        String reason = rs.getString("REASON");
                        String status = rs.getString("REQUEST_STATUS");
                        Timestamp compTs = rs.getTimestamp("COMPLETED_AT");
                        long procByVal = rs.getLong("PROCESSED_BY");
                        Long processedBy = rs.wasNull() ? null : procByVal;
                        String notes = rs.getString("PROCESSING_NOTES");

                        Instant requestDate = reqTs != null ? reqTs.toInstant() : null;
                        Instant completedAt = compTs != null ? compTs.toInstant() : null;

                        DeletionRequestRecord record = new DeletionRequestRecord(
                            requestId, uId, requestDate, reason, status, completedAt, processedBy, notes
                        );
                        requests.add(record);
                        requestMap.put(requestId, record);
                    }
                }
            }

            // 2. Fetch all request items for user's requests if any exist
            if (!requests.isEmpty()) {
                try (PreparedStatement stmt = conn.prepareStatement(SELECT_REQUEST_ITEMS_FOR_USER_SQL)) {
                    stmt.setLong(1, userId);
                    stmt.setQueryTimeout(5);

                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            long requestItemId = rs.getLong("REQUEST_ITEM_ID");
                            long reqId = rs.getLong("REQUEST_ID");
                            long dataId = rs.getLong("DATA_ID");
                            String catCode = rs.getString("CATEGORY_CODE");
                            String itemStatus = rs.getString("ITEM_STATUS");
                            String decisionReason = rs.getString("DECISION_REASON");
                            long revByVal = rs.getLong("REVIEWED_BY");
                            Long reviewedBy = rs.wasNull() ? null : revByVal;
                            Timestamp revTs = rs.getTimestamp("REVIEWED_AT");
                            Timestamp purTs = rs.getTimestamp("PURGED_AT");

                            Instant reviewedAt = revTs != null ? revTs.toInstant() : null;
                            Instant purgedAt = purTs != null ? purTs.toInstant() : null;

                            RequestItemRecord item = new RequestItemRecord(
                                requestItemId, reqId, dataId, catCode, itemStatus,
                                decisionReason, reviewedBy, reviewedAt, purgedAt
                            );

                            DeletionRequestRecord parent = requestMap.get(reqId);
                            if (parent != null) {
                                parent.addItem(item);
                            }
                        }
                    }
                }
            }
        }

        return requests;
    }

    /**
     * Retrieves high-level personal privacy metrics for the user's dashboard.
     *
     * @param userId target user ID
     * @return UserDashboardRecord containing personal data and request metrics
     * @throws SQLException on database connectivity or query execution failure
     */
    public UserDashboardRecord getUserDashboard(long userId) throws SQLException {
        String sql = "SELECT "
            + "  (SELECT COUNT(*) FROM USER_DATA WHERE USER_ID = ?) AS TOTAL_RECORDS, "
            + "  (SELECT COUNT(*) FROM USER_DATA WHERE USER_ID = ? AND IS_PURGED = 0) AS ACTIVE_RECORDS, "
            + "  (SELECT COUNT(*) FROM USER_DATA WHERE USER_ID = ? AND IS_PURGED = 1) AS PURGED_RECORDS, "
            + "  (SELECT COUNT(*) FROM LEGAL_HOLDS WHERE USER_ID = ? AND HOLD_STATUS = 'ACTIVE' "
            + "      AND (STARTS_AT <= CURRENT_TIMESTAMP) AND (ENDS_AT IS NULL OR ENDS_AT > CURRENT_TIMESTAMP)) AS ACTIVE_HOLDS, "
            + "  (SELECT COUNT(*) FROM DELETION_REQUESTS WHERE USER_ID = ? AND REQUEST_STATUS IN ('PENDING', 'PROCESSING')) AS ACTIVE_REQUESTS "
            + "FROM DUAL";

        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, userId);
            stmt.setLong(2, userId);
            stmt.setLong(3, userId);
            stmt.setLong(4, userId);
            stmt.setLong(5, userId);
            stmt.setQueryTimeout(5);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    long totalRecords = rs.getLong("TOTAL_RECORDS");
                    long activeRecords = rs.getLong("ACTIVE_RECORDS");
                    long purgedRecords = rs.getLong("PURGED_RECORDS");
                    long activeHolds = rs.getLong("ACTIVE_HOLDS");
                    long activeRequests = rs.getLong("ACTIVE_REQUESTS");
                    return new UserDashboardRecord(userId, totalRecords, activeRecords, purgedRecords, activeHolds, activeRequests);
                }
            }
        }
        return new UserDashboardRecord(userId, 0, 0, 0, 0, 0);
    }

    /**
     * Retrieves specific deletion request details and item-level decisions strictly verifying caller ownership.
     *
     * @param requestId deletion request identifier
     * @param userId user identifier claiming ownership
     * @return Optional containing DeletionRequestRecord if found and owned by user, empty otherwise
     * @throws SQLException on database connectivity or query execution failure
     */
    public Optional<DeletionRequestRecord> getUserRequestDetails(long requestId, long userId) throws SQLException {
        String reqSql = "SELECT REQUEST_ID, USER_ID, REQUEST_DATE, REASON, REQUEST_STATUS, "
            + "       COMPLETED_AT, PROCESSED_BY, PROCESSING_NOTES "
            + "FROM DELETION_REQUESTS "
            + "WHERE REQUEST_ID = ? AND USER_ID = ?";

        String itemSql = "SELECT REQUEST_ITEM_ID, REQUEST_ID, DATA_ID, CATEGORY_CODE, ITEM_STATUS, "
            + "       DECISION_REASON, REVIEWED_BY, REVIEWED_AT, PURGED_AT "
            + "FROM DELETION_REQUEST_ITEMS "
            + "WHERE REQUEST_ID = ? "
            + "ORDER BY REQUEST_ITEM_ID ASC";

        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(reqSql)) {
            stmt.setLong(1, requestId);
            stmt.setLong(2, userId);
            stmt.setQueryTimeout(5);

            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }

                long rId = rs.getLong("REQUEST_ID");
                long uId = rs.getLong("USER_ID");
                Timestamp reqTs = rs.getTimestamp("REQUEST_DATE");
                String reason = rs.getString("REASON");
                String status = rs.getString("REQUEST_STATUS");
                Timestamp compTs = rs.getTimestamp("COMPLETED_AT");
                long procByVal = rs.getLong("PROCESSED_BY");
                Long procBy = rs.wasNull() ? null : procByVal;
                String notes = rs.getString("PROCESSING_NOTES");

                DeletionRequestRecord record = new DeletionRequestRecord(
                    rId, uId, reqTs != null ? reqTs.toInstant() : null,
                    reason, status, compTs != null ? compTs.toInstant() : null,
                    procBy, notes
                );

                try (PreparedStatement itemStmt = conn.prepareStatement(itemSql)) {
                    itemStmt.setLong(1, requestId);
                    itemStmt.setQueryTimeout(5);
                    try (ResultSet itemRs = itemStmt.executeQuery()) {
                        while (itemRs.next()) {
                            long itemId = itemRs.getLong("REQUEST_ITEM_ID");
                            long dataId = itemRs.getLong("DATA_ID");
                            String catCode = itemRs.getString("CATEGORY_CODE");
                            String itemStatus = itemRs.getString("ITEM_STATUS");
                            String decReason = itemRs.getString("DECISION_REASON");
                            long revByVal = itemRs.getLong("REVIEWED_BY");
                            Long revBy = itemRs.wasNull() ? null : revByVal;
                            Timestamp revTs = itemRs.getTimestamp("REVIEWED_AT");
                            Timestamp purgedTs = itemRs.getTimestamp("PURGED_AT");

                            record.addItem(new RequestItemRecord(
                                itemId, rId, dataId, catCode, itemStatus, decReason,
                                revBy, revTs != null ? revTs.toInstant() : null,
                                purgedTs != null ? purgedTs.toInstant() : null
                            ));
                        }
                    }
                }
                return Optional.of(record);
            }
        }
    }

    /**
     * Retrieves active category retention policies and statutory justifications for public/user inspection.
     *
     * @return list of RetentionPolicyInfo records
     * @throws SQLException on database connectivity or query execution failure
     */
    public List<RetentionPolicyInfo> getRetentionPolicies() throws SQLException {
        String sql = "SELECT CATEGORY_CODE, CATEGORY_NAME, SENSITIVITY_LEVEL, DEFAULT_RETENTION_DAYS, "
            + "CURRENT_RETENTION_DAYS, IS_ACTIVE, LEGAL_BASIS, POLICY_PURPOSE "
            + "FROM VW_ACTIVE_RETENTION_POLICIES ORDER BY CATEGORY_CODE ASC";

        List<RetentionPolicyInfo> list = new ArrayList<>();
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setQueryTimeout(5);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new RetentionPolicyInfo(
                        rs.getString("CATEGORY_CODE"),
                        rs.getString("CATEGORY_NAME"),
                        rs.getString("SENSITIVITY_LEVEL"),
                        rs.getLong("DEFAULT_RETENTION_DAYS"),
                        rs.getLong("CURRENT_RETENTION_DAYS"),
                        rs.getInt("IS_ACTIVE"),
                        rs.getString("LEGAL_BASIS"),
                        rs.getString("POLICY_PURPOSE")
                    ));
                }
            }
        }
        return list;
    }

    // -------------------------------------------------------------------------
    // Immutable Data Model Records
    // -------------------------------------------------------------------------

    /**
     * Immutable representation of a personal data record in {@code USER_DATA}.
     */
    public static final class UserDataRecord {
        private final long dataId;
        private final long userId;
        private final String categoryCode;
        private final String categoryName;
        private final String sensitivity;
        private final String dataValue;
        private final Instant anchorDate;
        private final int isPurged;
        private final Instant purgedAt;
        private final long retentionDays;
        private final String legalBasis;

        public UserDataRecord(long dataId, long userId, String categoryCode, String categoryName,
                              String sensitivity, String dataValue, Instant anchorDate,
                              int isPurged, Instant purgedAt, long retentionDays, String legalBasis) {
            this.dataId = dataId;
            this.userId = userId;
            this.categoryCode = categoryCode != null ? categoryCode : "";
            this.categoryName = categoryName != null ? categoryName : "";
            this.sensitivity = sensitivity != null ? sensitivity : "STANDARD";
            this.dataValue = dataValue != null ? dataValue : "";
            this.anchorDate = anchorDate;
            this.isPurged = isPurged;
            this.purgedAt = purgedAt;
            this.retentionDays = retentionDays;
            this.legalBasis = legalBasis != null ? legalBasis : "";
        }

        public long getDataId() { return dataId; }
        public long getUserId() { return userId; }
        public String getCategoryCode() { return categoryCode; }
        public String getCategoryName() { return categoryName; }
        public String getSensitivity() { return sensitivity; }
        public String getDataValue() { return dataValue; }
        public Instant getAnchorDate() { return anchorDate; }
        public int getIsPurged() { return isPurged; }
        public Instant getPurgedAt() { return purgedAt; }
        public long getRetentionDays() { return retentionDays; }
        public String getLegalBasis() { return legalBasis; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("id", dataId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("dataId", dataId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("userId", userId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryCode", categoryCode)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryName", categoryName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("sensitivity", sensitivity)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("value", dataValue)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("dataValue", dataValue)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("anchorDate", anchorDate != null ? anchorDate.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("isPurged", isPurged)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("purgedAt", purgedAt != null ? purgedAt.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retentionDays", retentionDays)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("legalBasis", legalBasis)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }

    /**
     * Representation of a deletion request master record in {@code DELETION_REQUESTS}.
     */
    public static final class DeletionRequestRecord {
        private final long requestId;
        private final long userId;
        private final Instant requestDate;
        private final String reason;
        private final String requestStatus;
        private final Instant completedAt;
        private final Long processedBy;
        private final String processingNotes;
        private final List<RequestItemRecord> items = new ArrayList<>();

        public DeletionRequestRecord(long requestId, long userId, Instant requestDate,
                                     String reason, String requestStatus, Instant completedAt,
                                     Long processedBy, String processingNotes) {
            this.requestId = requestId;
            this.userId = userId;
            this.requestDate = requestDate;
            this.reason = reason != null ? reason : "";
            this.requestStatus = requestStatus != null ? requestStatus : "PENDING";
            this.completedAt = completedAt;
            this.processedBy = processedBy;
            this.processingNotes = processingNotes;
        }

        public void addItem(RequestItemRecord item) {
            if (item != null) {
                this.items.add(item);
            }
        }

        public long getRequestId() { return requestId; }
        public long getUserId() { return userId; }
        public Instant getRequestDate() { return requestDate; }
        public String getReason() { return reason; }
        public String getRequestStatus() { return requestStatus; }
        public Instant getCompletedAt() { return completedAt; }
        public Long getProcessedBy() { return processedBy; }
        public String getProcessingNotes() { return processingNotes; }
        public List<RequestItemRecord> getItems() { return items; }

        public int getTotalItems() { return items.size(); }
        public int getApprovedItems() {
            return (int) items.stream().filter(i -> "APPROVED".equalsIgnoreCase(i.getItemStatus())).count();
        }
        public int getRetainedItems() {
            return (int) items.stream().filter(i -> "RETAINED".equalsIgnoreCase(i.getItemStatus())).count();
        }
        public int getPurgedItems() {
            return (int) items.stream().filter(i -> "PURGED".equalsIgnoreCase(i.getItemStatus())).count();
        }
        public int getPendingItems() {
            return (int) items.stream().filter(i -> "PENDING".equalsIgnoreCase(i.getItemStatus())).count();
        }
        public int getRejectedItems() {
            return (int) items.stream().filter(i -> "REJECTED".equalsIgnoreCase(i.getItemStatus())).count();
        }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("id", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("requestId", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("userId", userId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("date", requestDate != null ? requestDate.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("requestDate", requestDate != null ? requestDate.toString() : null)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("reason", reason)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("status", requestStatus)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("requestStatus", requestStatus)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("completedAt", completedAt != null ? completedAt.toString() : null)).append(",\n");
            if (processedBy != null) {
                sb.append("  ").append(JsonUtil.numProp("processedBy", processedBy)).append(",\n");
            } else {
                sb.append("  \"processedBy\": null,\n");
            }
            sb.append("  ").append(JsonUtil.stringProp("notes", processingNotes)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("processingNotes", processingNotes)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("totalItems", getTotalItems())).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("approvedItems", getApprovedItems())).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retainedItems", getRetainedItems())).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("purgedItems", getPurgedItems())).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("pendingItems", getPendingItems())).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("rejectedItems", getRejectedItems())).append(",\n");

            sb.append("  \"items\": [\n");
            for (int i = 0; i < items.size(); i++) {
                sb.append("    ").append(items.get(i).toJson().replace("\n", "\n    "));
                if (i < items.size() - 1) {
                    sb.append(",");
                }
                sb.append("\n");
            }
            sb.append("  ]\n");
            sb.append("}");
            return sb.toString();
        }
    }

    /**
     * Representation of an individual item in {@code DELETION_REQUEST_ITEMS}.
     */
    public static final class RequestItemRecord {
        private final long requestItemId;
        private final long requestId;
        private final long dataId;
        private final String categoryCode;
        private final String itemStatus;
        private final String decisionReason;
        private final Long reviewedBy;
        private final Instant reviewedAt;
        private final Instant purgedAt;

        public RequestItemRecord(long requestItemId, long requestId, long dataId,
                                 String categoryCode, String itemStatus, String decisionReason,
                                 Long reviewedBy, Instant reviewedAt, Instant purgedAt) {
            this.requestItemId = requestItemId;
            this.requestId = requestId;
            this.dataId = dataId;
            this.categoryCode = categoryCode != null ? categoryCode : "";
            this.itemStatus = itemStatus != null ? itemStatus : "PENDING";
            this.decisionReason = decisionReason;
            this.reviewedBy = reviewedBy;
            this.reviewedAt = reviewedAt;
            this.purgedAt = purgedAt;
        }

        public long getRequestItemId() { return requestItemId; }
        public long getRequestId() { return requestId; }
        public long getDataId() { return dataId; }
        public String getCategoryCode() { return categoryCode; }
        public String getItemStatus() { return itemStatus; }
        public String getDecisionReason() { return decisionReason; }
        public Long getReviewedBy() { return reviewedBy; }
        public Instant getReviewedAt() { return reviewedAt; }
        public Instant getPurgedAt() { return purgedAt; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("id", requestItemId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("requestItemId", requestItemId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("requestId", requestId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("dataId", dataId)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryCode", categoryCode)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("status", itemStatus)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("itemStatus", itemStatus)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("decisionReason", decisionReason)).append(",\n");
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

    /**
     * Personal user privacy dashboard metrics summary.
     */
    public static final class UserDashboardRecord {
        private final long userId;
        private final long totalPersonalRecords;
        private final long activeRecords;
        private final long purgedRecords;
        private final long activeLegalHolds;
        private final long activeRequests;

        public UserDashboardRecord(long userId, long totalPersonalRecords, long activeRecords,
                                   long purgedRecords, long activeLegalHolds, long activeRequests) {
            this.userId = userId;
            this.totalPersonalRecords = totalPersonalRecords;
            this.activeRecords = activeRecords;
            this.purgedRecords = purgedRecords;
            this.activeLegalHolds = activeLegalHolds;
            this.activeRequests = activeRequests;
        }

        public long getUserId() { return userId; }
        public long getTotalPersonalRecords() { return totalPersonalRecords; }
        public long getActiveRecords() { return activeRecords; }
        public long getPurgedRecords() { return purgedRecords; }
        public long getActiveLegalHolds() { return activeLegalHolds; }
        public long getActiveRequests() { return activeRequests; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("userId", userId)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("totalPersonalRecords", totalPersonalRecords)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("activeRecords", activeRecords)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("purgedRecords", purgedRecords)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("activeLegalHolds", activeLegalHolds)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("activeRequests", activeRequests)).append(",\n");
            sb.append("  \"recentRequests\": []\n");
            sb.append("}");
            return sb.toString();
        }
    }

    /**
     * Category retention policy description for public and user inspection.
     */
    public static final class RetentionPolicyInfo {
        private final String categoryCode;
        private final String categoryName;
        private final String sensitivityLevel;
        private final long defaultRetentionDays;
        private final long currentRetentionDays;
        private final int isActive;
        private final String legalBasis;
        private final String policyPurpose;

        public RetentionPolicyInfo(String categoryCode, String categoryName, String sensitivityLevel,
                                   long defaultRetentionDays, long currentRetentionDays, int isActive,
                                   String legalBasis, String policyPurpose) {
            this.categoryCode = categoryCode != null ? categoryCode : "";
            this.categoryName = categoryName != null ? categoryName : "";
            this.sensitivityLevel = sensitivityLevel != null ? sensitivityLevel : "STANDARD";
            this.defaultRetentionDays = defaultRetentionDays;
            this.currentRetentionDays = currentRetentionDays;
            this.isActive = isActive;
            this.legalBasis = legalBasis != null ? legalBasis : "";
            this.policyPurpose = policyPurpose != null ? policyPurpose : "";
        }

        public String getCategoryCode() { return categoryCode; }
        public String getCategoryName() { return categoryName; }
        public String getSensitivityLevel() { return sensitivityLevel; }
        public long getDefaultRetentionDays() { return defaultRetentionDays; }
        public long getCurrentRetentionDays() { return currentRetentionDays; }
        public int getIsActive() { return isActive; }
        public String getLegalBasis() { return legalBasis; }
        public String getPolicyPurpose() { return policyPurpose; }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryCode", categoryCode)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("categoryName", categoryName)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("sensitivity", sensitivityLevel)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("defaultDays", defaultRetentionDays)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("retentionDays", currentRetentionDays)).append(",\n");
            sb.append("  ").append(JsonUtil.numProp("isActive", isActive)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("legalBasis", legalBasis)).append(",\n");
            sb.append("  ").append(JsonUtil.stringProp("policyPurpose", policyPurpose)).append("\n");
            sb.append("}");
            return sb.toString();
        }
    }
}
