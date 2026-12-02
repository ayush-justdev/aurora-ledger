package com.aurora.ledger.http.handler;

import com.aurora.ledger.auth.AuthMiddleware;
import com.aurora.ledger.auth.AuthPrincipal;
import com.aurora.ledger.auth.SessionManager;
import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.dao.AdminPortalDao;
import com.aurora.ledger.dao.AdminPortalDao.AdminRequestDetail;
import com.aurora.ledger.dao.AdminPortalDao.AdminRequestSummary;
import com.aurora.ledger.dao.AdminPortalDao.AuditLogEntry;
import com.aurora.ledger.dao.AdminPortalDao.DashboardKpis;
import com.aurora.ledger.dao.AdminPortalDao.EvaluationResult;
import com.aurora.ledger.dao.AdminPortalDao.LegalHold;
import com.aurora.ledger.dao.AdminPortalDao.ProcessingResult;
import com.aurora.ledger.dao.AdminPortalDao.RetentionRule;
import com.aurora.ledger.dao.AdminPortalDao.UserDirectoryEntry;
import com.aurora.ledger.dao.UserPortalDao;
import com.aurora.ledger.dao.UserPortalDao.UserDataRecord;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.http.AuroraHttpServer;
import com.aurora.ledger.http.JsonUtil;
import com.aurora.ledger.http.SimpleJsonParser;
import com.aurora.ledger.http.SimpleJsonParser.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * REST HTTP Handler managing Compliance Administrator operations for AURORA LEDGER.
 *
 * <p>Supports both canonical {@code /api/admin/*} endpoints and approved direct client aliases
 * (such as {@code /api/rules}, {@code /api/holds}, {@code /api/audit}, {@code /api/dashboard/kpis}).
 *
 * <p>Security Guarantee:
 * Every administrative operation strictly enforces {@code caller.isAdmin()}.
 * Authoritative actor ID is derived exclusively from {@code AuthPrincipal.getUserId()}.
 */
public class AdminPortalHandler implements HttpHandler {

    private static final Logger LOGGER = Logger.getLogger(AdminPortalHandler.class.getName());
    private static final int MAX_REQUEST_BODY_SIZE = 64 * 1024; // 64 KB

    private final AdminPortalDao adminPortalDao;
    private final UserPortalDao userPortalDao;
    private final AuthMiddleware authMiddleware;
    private final DatabaseConfig config;

    public AdminPortalHandler() {
        this(ConnectionFactory.getInstance());
    }

    public AdminPortalHandler(ConnectionFactory connectionFactory) {
        ConnectionFactory cf = connectionFactory != null ? connectionFactory : ConnectionFactory.getInstance();
        this.adminPortalDao = new AdminPortalDao(cf);
        this.userPortalDao = new UserPortalDao(cf);
        this.authMiddleware = new AuthMiddleware(SessionManager.getInstance());
        this.config = cf.getConfig();
    }

    public AdminPortalHandler(AdminPortalDao adminPortalDao, AuthMiddleware authMiddleware) {
        this(adminPortalDao, new UserPortalDao(ConnectionFactory.getInstance()), authMiddleware);
    }

    public AdminPortalHandler(AdminPortalDao adminPortalDao, UserPortalDao userPortalDao, AuthMiddleware authMiddleware) {
        this.adminPortalDao = adminPortalDao != null ? adminPortalDao : new AdminPortalDao(ConnectionFactory.getInstance());
        this.userPortalDao = userPortalDao != null ? userPortalDao : new UserPortalDao(ConnectionFactory.getInstance());
        this.authMiddleware = authMiddleware != null ? authMiddleware : new AuthMiddleware(SessionManager.getInstance());
        this.config = ConnectionFactory.getInstance().getConfig();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        // 1. CORS Preflight
        if ("OPTIONS".equals(method)) {
            AuroraHttpServer.setCorsHeaders(exchange);
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        // 2. Canonicalize path by stripping trailing slashes
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }

        // 3. Dispatch routes
        try {
            // A. KPI Dashboard
            if ("/api/admin/kpis".equalsIgnoreCase(path) || "/api/dashboard/kpis".equalsIgnoreCase(path)) {
                handleGetKpis(exchange, method);
            }
            // B. Deletion Requests Oversight & Processing
            else if (path.startsWith("/api/admin/requests") || path.startsWith("/api/requests")) {
                handleRequestsRoute(exchange, path, method);
            }
            // C. Statutory Retention Rules
            else if (path.startsWith("/api/admin/retention-rules") || path.startsWith("/api/rules")) {
                handleRetentionRulesRoute(exchange, path, method);
            }
            // D. Legal Holds Governance
            else if (path.startsWith("/api/admin/legal-holds") || path.startsWith("/api/holds")) {
                handleLegalHoldsRoute(exchange, path, method);
            }
            // E. Immutable Compliance Audit Trail
            else if ("/api/admin/audit-logs".equalsIgnoreCase(path) || "/api/audit".equalsIgnoreCase(path)) {
                handleGetAuditLogs(exchange, method);
            }
            // F. Users Directory
            else if ("/api/admin/users".equalsIgnoreCase(path) || "/api/users".equalsIgnoreCase(path)) {
                handleGetUsersDirectory(exchange, method);
            }
            // G. Admin User Data Inspection (GAP-1)
            else if ("/api/admin/user-data".equalsIgnoreCase(path)) {
                handleGetUserData(exchange, method);
            }
            else {
                sendNotFound(exchange, "Unknown admin endpoint: " + path);
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Unexpected error handling admin request to: " + path, e);
            sendInternalError(exchange, "An unexpected server error occurred.");
        }
    }

    // =========================================================================
    // Route Handlers
    // =========================================================================

    /**
     * GET /api/admin/kpis OR /api/dashboard/kpis
     */
    private void handleGetKpis(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported on KPI endpoints.");
            return;
        }

        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        try {
            DashboardKpis kpis = adminPortalDao.getDashboardKpis();
            AuroraHttpServer.sendJsonResponse(exchange, 200, kpis.toJson());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error retrieving dashboard KPIs", e);
            sendInternalError(exchange, "Failed to retrieve compliance KPI metrics.");
        }
    }

    /**
     * Dispatches /api/admin/requests/* and /api/requests/*
     */
    private void handleRequestsRoute(HttpExchange exchange, String path, String method) throws IOException {
        // Strip prefix: "/api/admin/requests" or "/api/requests"
        String sub = path;
        if (sub.startsWith("/api/admin/requests")) {
            sub = sub.substring("/api/admin/requests".length());
        } else if (sub.startsWith("/api/requests")) {
            sub = sub.substring("/api/requests".length());
        }

        // Case 1: GET list of all requests
        if (sub.isEmpty() || "/".equals(sub)) {
            if ("GET".equals(method)) {
                handleGetAllRequests(exchange);
            } else {
                sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported for admin request listing.");
            }
            return;
        }

        // Sub-routes: /{id}, /{id}/evaluate, /{id}/process
        String[] parts = sub.startsWith("/") ? sub.substring(1).split("/") : sub.split("/");
        if (parts.length == 0 || parts[0].isEmpty()) {
            sendNotFound(exchange, "Invalid request path: " + path);
            return;
        }

        long requestId;
        try {
            requestId = Long.parseLong(parts[0]);
            if (requestId <= 0) {
                sendBadRequest(exchange, "Invalid request ID: must be a positive integer.");
                return;
            }
        } catch (NumberFormatException e) {
            sendBadRequest(exchange, "Invalid request ID: expected numeric ID, got '" + parts[0] + "'.");
            return;
        }

        if (parts.length == 1) {
            // GET /requests/{id}
            if ("GET".equals(method)) {
                handleGetRequestDetail(exchange, requestId);
            } else {
                sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported for request inspection.");
            }
        } else if (parts.length == 2) {
            String action = parts[1].toLowerCase();
            if ("evaluate".equals(action)) {
                // POST /requests/{id}/evaluate
                if ("POST".equals(method)) {
                    handleEvaluateRequest(exchange, requestId);
                } else {
                    sendMethodNotAllowed(exchange, "Only POST and OPTIONS methods are supported for item evaluation.");
                }
            } else if ("process".equals(action)) {
                // POST /requests/{id}/process
                if ("POST".equals(method)) {
                    handleProcessRequest(exchange, requestId);
                } else {
                    sendMethodNotAllowed(exchange, "Only POST and OPTIONS methods are supported for request processing.");
                }
            } else {
                sendNotFound(exchange, "Unknown request sub-action: " + action);
            }
        } else {
            sendNotFound(exchange, "Invalid request path depth: " + path);
        }
    }

    private void handleGetAllRequests(HttpExchange exchange) throws IOException {
        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        URI uri = exchange.getRequestURI();
        String query = uri.getQuery();
        Long userIdFilter = null;
        boolean hasInvalidParam = false;

        if (query != null && !query.trim().isEmpty()) {
            for (String param : query.split("&")) {
                String[] pair = param.split("=");
                if (pair.length >= 1) {
                    String k = pair[0].trim();
                    String v = pair.length > 1 ? pair[1].trim() : "";
                    if ("userId".equalsIgnoreCase(k)) {
                        try {
                            long parsed = Long.parseLong(v);
                            if (parsed > 0) {
                                userIdFilter = parsed;
                            } else {
                                hasInvalidParam = true;
                            }
                        } catch (NumberFormatException e) {
                            hasInvalidParam = true;
                        }
                    }
                }
            }
        }

        if (hasInvalidParam) {
            sendBadRequest(exchange, "Invalid userId query parameter: must be a positive integer.");
            return;
        }

        try {
            List<AdminRequestSummary> requests = adminPortalDao.getAllRequests(userIdFilter);
            StringBuilder json = new StringBuilder("[\n");
            for (int i = 0; i < requests.size(); i++) {
                json.append("  ").append(requests.get(i).toJson().replace("\n", "\n  "));
                if (i < requests.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("]");
            AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error retrieving request summary list", e);
            sendInternalError(exchange, "Failed to retrieve deletion requests.");
        }
    }

    private void handleGetRequestDetail(HttpExchange exchange, long requestId) throws IOException {
        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        try {
            AdminRequestDetail detail = adminPortalDao.getRequestDetails(requestId);
            if (detail == null) {
                sendNotFound(exchange, "Deletion request not found with ID: " + requestId);
                return;
            }
            AuroraHttpServer.sendJsonResponse(exchange, 200, detail.toJson());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error retrieving request details for ID: " + requestId, e);
            sendInternalError(exchange, "Failed to retrieve deletion request details.");
        }
    }

    private void handleEvaluateRequest(HttpExchange exchange, long requestId) throws IOException {
        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        try {
            EvaluationResult result = adminPortalDao.evaluateRequest(requestId, caller.getUserId());
            AuroraHttpServer.sendJsonResponse(exchange, 200, result.toJson());
        } catch (SQLException e) {
            handleSqlException(exchange, e, "evaluating request ID " + requestId);
        }
    }

    private void handleProcessRequest(HttpExchange exchange, long requestId) throws IOException {
        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        // 1. Read request body if present
        String body = readRequestBody(exchange);
        boolean dryRun = true; // Default-safe: defaults to simulation

        if (body != null && !body.trim().isEmpty()) {
            Map<String, Object> payload;
            try {
                payload = SimpleJsonParser.parseObject(body);
            } catch (JsonParseException e) {
                sendBadRequest(exchange, "Malformed JSON payload: " + e.getMessage());
                return;
            }

            Object dryRunObj = payload.get("dryRun");
            if (dryRunObj != null) {
                if (dryRunObj instanceof Boolean) {
                    dryRun = (Boolean) dryRunObj;
                } else {
                    sendBadRequest(exchange, "Invalid dryRun value: must be explicit JSON boolean true or false.");
                    return;
                }
            }
        }

        try {
            ProcessingResult result = adminPortalDao.processRequest(requestId, caller.getUserId(), dryRun);
            AuroraHttpServer.sendJsonResponse(exchange, 200, result.toJson());
        } catch (SQLException e) {
            handleSqlException(exchange, e, "processing request ID " + requestId + " (dryRun=" + dryRun + ")");
        }
    }

    /**
     * Dispatches /api/admin/retention-rules/* and /api/rules/*
     */
    private void handleRetentionRulesRoute(HttpExchange exchange, String path, String method) throws IOException {
        String sub = path;
        if (sub.startsWith("/api/admin/retention-rules")) {
            sub = sub.substring("/api/admin/retention-rules".length());
        } else if (sub.startsWith("/api/rules")) {
            sub = sub.substring("/api/rules".length());
        }

        if (sub.isEmpty() || "/".equals(sub)) {
            if ("GET".equals(method)) {
                handleGetRetentionRules(exchange);
            } else {
                sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported for retention rule listing.");
            }
            return;
        }

        // Sub-route: /{categoryCode}
        String[] parts = sub.startsWith("/") ? sub.substring(1).split("/") : sub.split("/");
        if (parts.length == 1 && !parts[0].isEmpty()) {
            String categoryCode = parts[0].trim().toUpperCase();
            if ("PUT".equals(method)) {
                handleUpdateRetentionRule(exchange, categoryCode);
            } else {
                sendMethodNotAllowed(exchange, "Only PUT and OPTIONS methods are supported for updating retention rules.");
            }
        } else {
            sendNotFound(exchange, "Invalid retention rule path: " + path);
        }
    }

    private void handleGetRetentionRules(HttpExchange exchange) throws IOException {
        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        try {
            List<RetentionRule> rules = adminPortalDao.getRetentionRules();
            StringBuilder json = new StringBuilder("[\n");
            for (int i = 0; i < rules.size(); i++) {
                json.append("  ").append(rules.get(i).toJson().replace("\n", "\n  "));
                if (i < rules.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("]");
            AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error retrieving retention rules", e);
            sendInternalError(exchange, "Failed to retrieve statutory retention rules.");
        }
    }

    private void handleUpdateRetentionRule(HttpExchange exchange, String categoryCode) throws IOException {
        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        String body = readRequestBody(exchange);
        if (body == null || body.trim().isEmpty()) {
            sendBadRequest(exchange, "Request body is empty. retentionDays is required.");
            return;
        }

        Map<String, Object> payload;
        try {
            payload = SimpleJsonParser.parseObject(body);
        } catch (JsonParseException e) {
            sendBadRequest(exchange, "Malformed JSON payload: " + e.getMessage());
            return;
        }

        Object daysObj = payload.get("retentionDays");
        if (daysObj == null) {
            sendBadRequest(exchange, "retentionDays is required.");
            return;
        }

        long retentionDays;
        try {
            retentionDays = Long.parseLong(daysObj.toString());
            if (retentionDays <= 0) {
                sendBadRequest(exchange, "retentionDays must be a positive integer.");
                return;
            }
        } catch (NumberFormatException e) {
            sendBadRequest(exchange, "Invalid retentionDays format: expected integer.");
            return;
        }

        int isActive = 1;
        Object activeObj = payload.get("isActive");
        if (activeObj != null) {
            try {
                isActive = Integer.parseInt(activeObj.toString());
            } catch (NumberFormatException ignored) {}
        }

        String reason = payload.containsKey("reason") && payload.get("reason") != null
            ? payload.get("reason").toString().trim()
            : (payload.containsKey("updateReason") && payload.get("updateReason") != null
                ? payload.get("updateReason").toString().trim()
                : "Periodic compliance calibration");

        try {
            adminPortalDao.updateRetentionRule(categoryCode, retentionDays, isActive, caller.getUserId(), reason);
            String json = "{\n"
                + "  " + JsonUtil.stringProp("categoryCode", categoryCode) + ",\n"
                + "  " + JsonUtil.numProp("retentionDays", retentionDays) + ",\n"
                + "  " + JsonUtil.numProp("isActive", isActive) + ",\n"
                + "  " + JsonUtil.stringProp("status", "SUCCESS") + ",\n"
                + "  " + JsonUtil.stringProp("message", "Statutory retention policy for " + categoryCode + " successfully updated to " + retentionDays + " days.") + "\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 200, json);
        } catch (SQLException e) {
            handleSqlException(exchange, e, "updating retention rule for " + categoryCode);
        }
    }

    /**
     * Dispatches /api/admin/legal-holds/* and /api/holds/*
     */
    private void handleLegalHoldsRoute(HttpExchange exchange, String path, String method) throws IOException {
        String sub = path;
        if (sub.startsWith("/api/admin/legal-holds")) {
            sub = sub.substring("/api/admin/legal-holds".length());
        } else if (sub.startsWith("/api/holds")) {
            sub = sub.substring("/api/holds".length());
        }

        if (sub.isEmpty() || "/".equals(sub)) {
            if ("GET".equals(method)) {
                handleGetLegalHolds(exchange);
            } else if ("POST".equals(method)) {
                handleCreateLegalHold(exchange);
            } else {
                sendMethodNotAllowed(exchange, "Only GET, POST, and OPTIONS methods are supported on legal holds.");
            }
            return;
        }

        // Sub-routes: /{id}/release
        String[] parts = sub.startsWith("/") ? sub.substring(1).split("/") : sub.split("/");
        if (parts.length == 2 && "release".equalsIgnoreCase(parts[1])) {
            long holdId;
            try {
                holdId = Long.parseLong(parts[0]);
                if (holdId <= 0) {
                    sendBadRequest(exchange, "Invalid hold ID: must be a positive integer.");
                    return;
                }
            } catch (NumberFormatException e) {
                sendBadRequest(exchange, "Invalid hold ID: expected numeric ID, got '" + parts[0] + "'.");
                return;
            }

            if ("POST".equals(method)) {
                handleReleaseLegalHold(exchange, holdId);
            } else {
                sendMethodNotAllowed(exchange, "Only POST and OPTIONS methods are supported for releasing legal holds.");
            }
        } else {
            sendNotFound(exchange, "Unknown legal hold sub-action: " + path);
        }
    }

    private void handleGetLegalHolds(HttpExchange exchange) throws IOException {
        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        try {
            List<LegalHold> holds = adminPortalDao.getLegalHolds();
            StringBuilder json = new StringBuilder("[\n");
            for (int i = 0; i < holds.size(); i++) {
                json.append("  ").append(holds.get(i).toJson().replace("\n", "\n  "));
                if (i < holds.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("]");
            AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error retrieving legal holds", e);
            sendInternalError(exchange, "Failed to retrieve legal holds registry.");
        }
    }

    private void handleCreateLegalHold(HttpExchange exchange) throws IOException {
        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        String body = readRequestBody(exchange);
        if (body == null || body.trim().isEmpty()) {
            sendBadRequest(exchange, "Request body is empty.");
            return;
        }

        Map<String, Object> payload;
        try {
            payload = SimpleJsonParser.parseObject(body);
        } catch (JsonParseException e) {
            sendBadRequest(exchange, "Malformed JSON payload: " + e.getMessage());
            return;
        }

        // 1. Validate target userId
        Object userIdObj = payload.get("userId");
        if (userIdObj == null) {
            sendBadRequest(exchange, "userId is required for enacting a legal hold.");
            return;
        }
        long userId;
        try {
            userId = Long.parseLong(userIdObj.toString());
            if (userId <= 0) {
                sendBadRequest(exchange, "userId must be a positive integer.");
                return;
            }
        } catch (NumberFormatException e) {
            sendBadRequest(exchange, "Invalid userId format: expected integer.");
            return;
        }

        // 2. Validate scope (prefer canonical "scope", accept "holdScope" fallback)
        Object scopeObj = payload.get("scope");
        if (scopeObj == null || scopeObj.toString().trim().isEmpty()) {
            scopeObj = payload.get("holdScope");
        }
        if (scopeObj == null || scopeObj.toString().trim().isEmpty()) {
            sendBadRequest(exchange, "scope is required (USER_LEVEL, CATEGORY_LEVEL, ITEM_SPECIFIC).");
            return;
        }
        String scope = scopeObj.toString().trim().toUpperCase();
        if (!"USER_LEVEL".equals(scope) && !"CATEGORY_LEVEL".equals(scope) && !"ITEM_SPECIFIC".equals(scope)) {
            sendBadRequest(exchange, "Invalid scope '" + scope + "'. Allowed scopes: USER_LEVEL, CATEGORY_LEVEL, ITEM_SPECIFIC.");
            return;
        }

        // 3. Validate Scope Targets
        String categoryCode = payload.containsKey("categoryCode") && payload.get("categoryCode") != null
            ? payload.get("categoryCode").toString().trim().toUpperCase()
            : null;
        if (categoryCode != null && categoryCode.isEmpty()) categoryCode = null;

        Long dataId = null;
        if (payload.containsKey("dataId") && payload.get("dataId") != null) {
            try {
                dataId = Long.parseLong(payload.get("dataId").toString());
            } catch (NumberFormatException e) {
                sendBadRequest(exchange, "Invalid dataId format: expected integer.");
                return;
            }
        }

        if ("ITEM_SPECIFIC".equals(scope) && dataId == null) {
            sendBadRequest(exchange, "ITEM_SPECIFIC hold requires a valid dataId.");
            return;
        }
        if ("CATEGORY_LEVEL".equals(scope) && categoryCode == null) {
            sendBadRequest(exchange, "CATEGORY_LEVEL hold requires a valid categoryCode.");
            return;
        }
        if ("USER_LEVEL".equals(scope) && (categoryCode != null || dataId != null)) {
            sendBadRequest(exchange, "USER_LEVEL hold must have null categoryCode and null dataId.");
            return;
        }

        // 4. Validate Reason (prefer canonical "reason", accept "holdReason" fallback)
        Object reasonObj = payload.get("reason");
        if (reasonObj == null || reasonObj.toString().trim().isEmpty()) {
            reasonObj = payload.get("holdReason");
        }
        if (reasonObj == null || reasonObj.toString().trim().length() < 5) {
            sendBadRequest(exchange, "A substantive legal reason/docket reference is required (minimum 5 characters).");
            return;
        }
        String reason = reasonObj.toString().trim();

        try {
            long holdId = adminPortalDao.createLegalHold(userId, scope, categoryCode, dataId, reason, caller.getUserId());
            String json = "{\n"
                + "  " + JsonUtil.numProp("id", holdId) + ",\n"
                + "  " + JsonUtil.numProp("holdId", holdId) + ",\n"
                + "  " + JsonUtil.numProp("userId", userId) + ",\n"
                + "  " + JsonUtil.stringProp("scope", scope) + ",\n"
                + "  " + JsonUtil.stringProp("status", "ACTIVE") + ",\n"
                + "  " + JsonUtil.stringProp("message", "Legal hold successfully enacted under statutory judicial freeze.") + "\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 201, json);
        } catch (SQLException e) {
            handleSqlException(exchange, e, "creating legal hold for user " + userId);
        }
    }

    private void handleReleaseLegalHold(HttpExchange exchange, long holdId) throws IOException {
        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        String body = readRequestBody(exchange);
        String reason = "Litigation concluded; subpoena compliance satisfied.";

        if (body != null && !body.trim().isEmpty()) {
            try {
                Map<String, Object> payload = SimpleJsonParser.parseObject(body);
                if (payload.containsKey("releaseReason") && payload.get("releaseReason") != null) {
                    reason = payload.get("releaseReason").toString().trim();
                } else if (payload.containsKey("reason") && payload.get("reason") != null) {
                    reason = payload.get("reason").toString().trim();
                }
            } catch (JsonParseException e) {
                sendBadRequest(exchange, "Malformed JSON payload: " + e.getMessage());
                return;
            }
        }

        if (reason.isEmpty()) {
            sendBadRequest(exchange, "Mandatory justification is required to lift a legal hold.");
            return;
        }

        try {
            adminPortalDao.releaseLegalHold(holdId, caller.getUserId(), reason);
            String json = "{\n"
                + "  " + JsonUtil.numProp("id", holdId) + ",\n"
                + "  " + JsonUtil.numProp("holdId", holdId) + ",\n"
                + "  " + JsonUtil.stringProp("status", "RELEASED") + ",\n"
                + "  " + JsonUtil.stringProp("message", "Legal hold successfully released and logged in audit journal.") + "\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 200, json);
        } catch (SQLException e) {
            handleSqlException(exchange, e, "releasing legal hold ID " + holdId);
        }
    }

    /**
     * GET /api/admin/audit-logs OR /api/audit
     */
    private void handleGetAuditLogs(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported on audit log endpoints.");
            return;
        }

        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        URI uri = exchange.getRequestURI();
        String query = uri.getQuery();
        Long requestIdFilter = null;
        String actionTypeFilter = null;
        int limit = 100;

        if (query != null && !query.trim().isEmpty()) {
            for (String param : query.split("&")) {
                String[] pair = param.split("=");
                if (pair.length == 2) {
                    String k = pair[0].trim();
                    String v = pair[1].trim();
                    if ("requestId".equalsIgnoreCase(k)) {
                        try { requestIdFilter = Long.parseLong(v); } catch (NumberFormatException ignored) {}
                    } else if ("actionType".equalsIgnoreCase(k)) {
                        actionTypeFilter = v;
                    } else if ("limit".equalsIgnoreCase(k)) {
                        try { limit = Integer.parseInt(v); } catch (NumberFormatException ignored) {}
                    }
                }
            }
        }

        try {
            List<AuditLogEntry> logs = adminPortalDao.getAuditLogs(requestIdFilter, actionTypeFilter, limit);
            StringBuilder json = new StringBuilder("[\n");
            for (int i = 0; i < logs.size(); i++) {
                json.append("  ").append(logs.get(i).toJson().replace("\n", "\n  "));
                if (i < logs.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("]");
            AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error retrieving audit logs", e);
            sendInternalError(exchange, "Failed to retrieve compliance audit logs.");
        }
    }

    /**
     * GET /api/admin/users OR /api/users
     */
    private void handleGetUsersDirectory(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported on users directory endpoint.");
            return;
        }

        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        try {
            List<UserDirectoryEntry> users = adminPortalDao.getUsersDirectory();
            StringBuilder json = new StringBuilder("[\n");
            for (int i = 0; i < users.size(); i++) {
                json.append("  ").append(users.get(i).toJson().replace("\n", "\n  "));
                if (i < users.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("]");
            AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error retrieving users directory", e);
            sendInternalError(exchange, "Failed to retrieve user accounts directory.");
        }
    }

    /**
     * GET /api/admin/user-data?userId={id}
     */
    private void handleGetUserData(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported on /api/admin/user-data.");
            return;
        }

        AuthPrincipal caller = requireAdmin(exchange);
        if (caller == null) return;

        URI uri = exchange.getRequestURI();
        String query = uri.getQuery();
        Long targetUserId = null;
        boolean hasInvalidParam = false;

        if (query != null && !query.trim().isEmpty()) {
            for (String param : query.split("&")) {
                String[] pair = param.split("=");
                if (pair.length >= 1) {
                    String k = pair[0].trim();
                    String v = pair.length > 1 ? pair[1].trim() : "";
                    if ("userId".equalsIgnoreCase(k)) {
                        try {
                            long parsed = Long.parseLong(v);
                            if (parsed > 0) {
                                targetUserId = parsed;
                            } else {
                                hasInvalidParam = true;
                            }
                        } catch (NumberFormatException e) {
                            hasInvalidParam = true;
                        }
                    }
                }
            }
        }

        if (hasInvalidParam || targetUserId == null) {
            sendBadRequest(exchange, "Missing or invalid userId query parameter: must be a positive integer.");
            return;
        }

        try {
            Optional<UserDirectoryEntry> userOpt = adminPortalDao.getUserById(targetUserId);
            if (userOpt.isEmpty()) {
                sendNotFound(exchange, "User not found with ID: " + targetUserId);
                return;
            }

            List<UserDataRecord> records = userPortalDao.getUserData(targetUserId);
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  ").append(JsonUtil.numProp("userId", targetUserId)).append(",\n");
            sb.append("  \"records\": [\n");
            for (int i = 0; i < records.size(); i++) {
                sb.append("    ").append(records.get(i).toJson().replace("\n", "\n    "));
                if (i < records.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ]\n");
            sb.append("}");

            AuroraHttpServer.sendJsonResponse(exchange, 200, sb.toString());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error retrieving user data for userId: " + targetUserId, e);
            sendInternalError(exchange, "Failed to retrieve user data.");
        }
    }

    // =========================================================================
    // Security, Authentication & Error Boundaries
    // =========================================================================

    private AuthPrincipal requireAdmin(HttpExchange exchange) throws IOException {
        Optional<AuthPrincipal> callerOpt = authMiddleware.authenticate(exchange);
        if (callerOpt.isEmpty()) {
            AuthMiddleware.sendUnauthorized(exchange, "Authentication required. Valid Bearer token required.");
            return null;
        }

        AuthPrincipal caller = callerOpt.get();
        if (!caller.isAdmin()) {
            AuthMiddleware.sendForbidden(exchange, "Access denied: Compliance Administrator privilege (ADMIN) required.");
            return null;
        }
        if (config != null && config.isAdminRequireFirebase() && !caller.isFirebaseAuthenticated()) {
            AuthMiddleware.sendForbidden(exchange, "Access denied: Admin Panel requires Firebase-authenticated administrator session.");
            return null;
        }

        return caller;
    }

    private void handleSqlException(HttpExchange exchange, SQLException e, String operation) throws IOException {
        int code = e.getErrorCode();
        String msg = e.getMessage() != null ? e.getMessage() : "";

        LOGGER.log(Level.WARNING, "Oracle database error during " + operation + " (code=" + code + "): " + msg);

        // Map known PL/SQL error codes
        if (code == 20019 || msg.contains("ORA-20019") || code == 20029 || msg.contains("ORA-20029")) {
            sendNotFound(exchange, "Deletion request not found.");
        } else if (code == 20020 || msg.contains("ORA-20020")) {
            sendConflict(exchange, "Cannot evaluate request in final completed/rejected status.");
        } else if (code == 20030 || msg.contains("ORA-20030")) {
            sendConflict(exchange, "Request must be in PROCESSING status. Multi-gate evaluation must be executed first.");
        } else if (code == 20021 || msg.contains("ORA-20021") || code == 20031 || msg.contains("ORA-20031")
                   || code == 20044 || msg.contains("ORA-20044") || code == 20046 || msg.contains("ORA-20046")
                   || code == 20057 || msg.contains("ORA-20057")) {
            sendForbidden(exchange, "Access denied: Caller does not hold the ADMIN role in the database.");
        } else if (code == 20040 || msg.contains("ORA-20040")) {
            sendBadRequest(exchange, "Category code must be provided.");
        } else if (code == 20041 || msg.contains("ORA-20041")) {
            sendBadRequest(exchange, "Retention days must be greater than zero.");
        } else if (code == 20042 || msg.contains("ORA-20042")) {
            sendNotFound(exchange, "Data category not found.");
        } else if (code == 20047 || msg.contains("ORA-20047")) {
            sendNotFound(exchange, "Target user not found.");
        } else if (code == 20048 || msg.contains("ORA-20048") || code == 20049 || msg.contains("ORA-20049")
                   || code == 20051 || msg.contains("ORA-20051") || code == 20052 || msg.contains("ORA-20052")
                   || code == 20053 || msg.contains("ORA-20053") || code == 20054 || msg.contains("ORA-20054")
                   || code == 20055 || msg.contains("ORA-20055")) {
            sendUnprocessableEntity(exchange, "Legal hold constraint violation: " + sanitizeOracleMessage(msg));
        } else if (code == 20058 || msg.contains("ORA-20058")) {
            sendNotFound(exchange, "Legal hold not found.");
        } else if (code == 20059 || msg.contains("ORA-20059")) {
            sendConflict(exchange, "Legal hold is already in RELEASED status.");
        } else {
            LOGGER.log(Level.SEVERE, "Unhandled database exception during " + operation, e);
            sendInternalError(exchange, "An unexpected database error occurred during administrative compliance processing.");
        }
    }

    private static String sanitizeOracleMessage(String msg) {
        if (msg == null) return "Constraint violation";
        // Strip ORA-XXXXX: prefix
        int idx = msg.indexOf(':');
        if (idx != -1 && idx < msg.length() - 1) {
            String clean = msg.substring(idx + 1).trim();
            int lineIdx = clean.indexOf("ORA-");
            if (lineIdx != -1) {
                clean = clean.substring(0, lineIdx).trim();
            }
            return clean;
        }
        return msg;
    }

    private String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int read;
            int total = 0;
            while ((read = in.read(buf)) != -1) {
                total += read;
                if (total > MAX_REQUEST_BODY_SIZE) {
                    throw new IOException("Request body exceeds maximum allowed size of 64 KB");
                }
                out.write(buf, 0, read);
            }
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }

    private void sendBadRequest(HttpExchange exchange, String message) throws IOException {
        String json = "{\n  \"error\": \"Bad Request\",\n  \"message\": \"" + JsonUtil.escape(message) + "\"\n}";
        AuroraHttpServer.sendJsonResponse(exchange, 400, json);
    }

    private void sendForbidden(HttpExchange exchange, String message) throws IOException {
        String json = "{\n  \"error\": \"Forbidden\",\n  \"message\": \"" + JsonUtil.escape(message) + "\"\n}";
        AuroraHttpServer.sendJsonResponse(exchange, 403, json);
    }

    private void sendNotFound(HttpExchange exchange, String message) throws IOException {
        String json = "{\n  \"error\": \"Not Found\",\n  \"message\": \"" + JsonUtil.escape(message) + "\"\n}";
        AuroraHttpServer.sendJsonResponse(exchange, 404, json);
    }

    private void sendConflict(HttpExchange exchange, String message) throws IOException {
        String json = "{\n  \"error\": \"Conflict\",\n  \"message\": \"" + JsonUtil.escape(message) + "\"\n}";
        AuroraHttpServer.sendJsonResponse(exchange, 409, json);
    }

    private void sendUnprocessableEntity(HttpExchange exchange, String message) throws IOException {
        String json = "{\n  \"error\": \"Unprocessable Entity\",\n  \"message\": \"" + JsonUtil.escape(message) + "\"\n}";
        AuroraHttpServer.sendJsonResponse(exchange, 422, json);
    }

    private void sendInternalError(HttpExchange exchange, String message) throws IOException {
        String json = "{\n  \"error\": \"Internal Server Error\",\n  \"message\": \"" + JsonUtil.escape(message) + "\"\n}";
        AuroraHttpServer.sendJsonResponse(exchange, 500, json);
    }

    private void sendMethodNotAllowed(HttpExchange exchange, String message) throws IOException {
        String json = "{\n  \"error\": \"Method Not Allowed\",\n  \"message\": \"" + JsonUtil.escape(message) + "\"\n}";
        AuroraHttpServer.sendJsonResponse(exchange, 405, json);
    }
}
