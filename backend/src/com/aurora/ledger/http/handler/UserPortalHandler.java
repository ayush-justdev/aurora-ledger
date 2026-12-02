package com.aurora.ledger.http.handler;

import com.aurora.ledger.auth.AuthMiddleware;
import com.aurora.ledger.auth.AuthPrincipal;
import com.aurora.ledger.auth.SessionManager;
import com.aurora.ledger.dao.AdminPortalDao;
import com.aurora.ledger.dao.UserPortalDao;
import com.aurora.ledger.dao.UserPortalDao.DeletionRequestRecord;
import com.aurora.ledger.dao.UserPortalDao.RetentionPolicyInfo;
import com.aurora.ledger.dao.UserPortalDao.UserDashboardRecord;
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
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * REST HTTP Handler managing User Portal operations for AURORA LEDGER.
 *
 * <p>Authorized Endpoints:
 * <ul>
 *   <li>{@code GET /api/user/dashboard} — personal privacy dashboard metrics.</li>
 *   <li>{@code GET /api/user/data} &amp; {@code GET /api/users/{userId}/data} — personal data inventory.</li>
 *   <li>{@code POST /api/user/requests} &amp; {@code POST /api/requests} — submit deletion request.</li>
 *   <li>{@code GET /api/user/requests} &amp; {@code GET /api/users/{userId}/requests} — request history.</li>
 *   <li>{@code GET /api/user/requests/{requestId}} — specific request details with item decisions.</li>
 *   <li>{@code GET /api/user/retention-info} — statutory retention policies.</li>
 * </ul>
 */
public final class UserPortalHandler implements HttpHandler {

    private static final Logger LOGGER = Logger.getLogger(UserPortalHandler.class.getName());
    private static final int MAX_REQUEST_BODY_SIZE = 64 * 1024; // 64 KB

    private final UserPortalDao userPortalDao;
    private final AuthMiddleware authMiddleware;
    private final AdminPortalHandler adminPortalHandler;

    public UserPortalHandler() {
        this(new UserPortalDao(ConnectionFactory.getInstance()),
             new AuthMiddleware(SessionManager.getInstance()),
             new AdminPortalHandler());
    }

    public UserPortalHandler(ConnectionFactory connectionFactory) {
        this(new UserPortalDao(connectionFactory != null ? connectionFactory : ConnectionFactory.getInstance()),
             new AuthMiddleware(SessionManager.getInstance()),
             new AdminPortalHandler(connectionFactory));
    }

    public UserPortalHandler(ConnectionFactory connectionFactory, AdminPortalHandler adminPortalHandler) {
        this(new UserPortalDao(connectionFactory != null ? connectionFactory : ConnectionFactory.getInstance()),
             new AuthMiddleware(SessionManager.getInstance()),
             adminPortalHandler != null ? adminPortalHandler : new AdminPortalHandler(connectionFactory));
    }

    public UserPortalHandler(UserPortalDao userPortalDao, AuthMiddleware authMiddleware) {
        this(userPortalDao, authMiddleware, new AdminPortalHandler(new AdminPortalDao(ConnectionFactory.getInstance()), authMiddleware));
    }

    public UserPortalHandler(UserPortalDao userPortalDao, AuthMiddleware authMiddleware, AdminPortalHandler adminPortalHandler) {
        this.userPortalDao = userPortalDao != null ? userPortalDao : new UserPortalDao(ConnectionFactory.getInstance());
        this.authMiddleware = authMiddleware != null ? authMiddleware : new AuthMiddleware(SessionManager.getInstance());
        this.adminPortalHandler = adminPortalHandler != null ? adminPortalHandler : new AdminPortalHandler(new AdminPortalDao(ConnectionFactory.getInstance()), this.authMiddleware);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        // 1. Handle CORS Preflight OPTIONS requests
        if ("OPTIONS".equals(method)) {
            AuroraHttpServer.setCorsHeaders(exchange);
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        // 2. Dispatch routes
        try {
            if (path.startsWith("/api/user/")) {
                handleSessionUserSubroute(exchange, path, method);
            } else if (path.equals("/api/users") || path.equals("/api/users/")) {
                adminPortalHandler.handle(exchange);
            } else if (path.startsWith("/api/users/")) {
                handleUsersSubroute(exchange, path, method);
            } else if ("/api/requests".equalsIgnoreCase(path) || "/api/requests/".equalsIgnoreCase(path)) {
                if ("POST".equals(method)) {
                    handlePostRequest(exchange, method);
                } else if ("GET".equals(method)) {
                    adminPortalHandler.handle(exchange);
                } else {
                    sendMethodNotAllowed(exchange, "Only GET, POST, and OPTIONS are supported on /api/requests.");
                }
            } else if (path.startsWith("/api/requests/")) {
                adminPortalHandler.handle(exchange);
            } else {
                sendNotFound(exchange, "Unknown endpoint: " + path);
            }
        } catch (SQLException e) {
            handleSqlException(exchange, e);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Unhandled exception in UserPortalHandler for path: " + path, e);
            sendInternalError(exchange, "An unexpected server error occurred.");
        }
    }

    // =========================================================================
    // Canonical /api/user/* Subroutes (Session-Derived Identity)
    // =========================================================================

    private void handleSessionUserSubroute(HttpExchange exchange, String path, String method) throws IOException, SQLException {
        // Authenticate caller first
        Optional<AuthPrincipal> callerOpt = authMiddleware.authenticate(exchange);
        if (callerOpt.isEmpty()) {
            AuthMiddleware.sendUnauthorized(exchange, "Authentication required. Valid Bearer token required.");
            return;
        }
        AuthPrincipal caller = callerOpt.get();

        String sub = path.substring("/api/user/".length());
        if (sub.endsWith("/")) {
            sub = sub.substring(0, sub.length() - 1);
        }

        if ("dashboard".equalsIgnoreCase(sub)) {
            handleSessionDashboard(exchange, method, caller);
        } else if ("data".equalsIgnoreCase(sub)) {
            handleSessionUserData(exchange, method, caller);
        } else if ("requests".equalsIgnoreCase(sub)) {
            if ("GET".equals(method)) {
                handleSessionUserRequests(exchange, caller);
            } else if ("POST".equals(method)) {
                handlePostRequestWithCaller(exchange, caller);
            } else {
                sendMethodNotAllowed(exchange, "Only GET, POST, and OPTIONS are supported on /api/user/requests.");
            }
        } else if (sub.startsWith("requests/")) {
            String reqIdStr = sub.substring("requests/".length());
            handleSessionRequestDetails(exchange, reqIdStr, method, caller);
        } else if ("retention-info".equalsIgnoreCase(sub)) {
            handleRetentionInfo(exchange, method);
        } else {
            sendNotFound(exchange, "Unknown user endpoint: " + path);
        }
    }

    private void handleSessionDashboard(HttpExchange exchange, String method, AuthPrincipal caller) throws IOException, SQLException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS are supported on /api/user/dashboard.");
            return;
        }
        UserDashboardRecord record = userPortalDao.getUserDashboard(caller.getUserId());
        AuroraHttpServer.sendJsonResponse(exchange, 200, record.toJson());
    }

    private void handleSessionUserData(HttpExchange exchange, String method, AuthPrincipal caller) throws IOException, SQLException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS are supported on /api/user/data.");
            return;
        }
        List<UserDataRecord> dataItems = userPortalDao.getUserData(caller.getUserId());
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  ").append(JsonUtil.numProp("userId", caller.getUserId())).append(",\n");
        sb.append("  \"records\": [\n");
        for (int i = 0; i < dataItems.size(); i++) {
            sb.append("    ").append(dataItems.get(i).toJson().replace("\n", "\n    "));
            if (i < dataItems.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n");
        sb.append("}");
        AuroraHttpServer.sendJsonResponse(exchange, 200, sb.toString());
    }

    private void handleSessionUserRequests(HttpExchange exchange, AuthPrincipal caller) throws IOException, SQLException {
        List<DeletionRequestRecord> requests = userPortalDao.getUserRequests(caller.getUserId());
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  ").append(JsonUtil.numProp("userId", caller.getUserId())).append(",\n");
        sb.append("  \"requests\": [\n");
        for (int i = 0; i < requests.size(); i++) {
            sb.append("    ").append(requests.get(i).toJson().replace("\n", "\n    "));
            if (i < requests.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n");
        sb.append("}");
        AuroraHttpServer.sendJsonResponse(exchange, 200, sb.toString());
    }

    private void handleSessionRequestDetails(HttpExchange exchange, String reqIdStr, String method, AuthPrincipal caller) throws IOException, SQLException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS are supported on /api/user/requests/{requestId}.");
            return;
        }
        long requestId;
        try {
            requestId = Long.parseLong(reqIdStr);
        } catch (NumberFormatException e) {
            sendBadRequest(exchange, "Invalid requestId: " + reqIdStr);
            return;
        }

        // Strictly verify that the request belongs to the authenticated user
        Optional<DeletionRequestRecord> detailOpt = userPortalDao.getUserRequestDetails(requestId, caller.getUserId());
        if (detailOpt.isPresent()) {
            AuroraHttpServer.sendJsonResponse(exchange, 200, detailOpt.get().toJson());
        } else {
            sendNotFound(exchange, "Deletion request not found with ID: " + requestId);
        }
    }

    private void handleRetentionInfo(HttpExchange exchange, String method) throws IOException, SQLException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS are supported on /api/user/retention-info.");
            return;
        }
        List<RetentionPolicyInfo> policies = userPortalDao.getRetentionPolicies();
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"policies\": [\n");
        for (int i = 0; i < policies.size(); i++) {
            sb.append("    ").append(policies.get(i).toJson().replace("\n", "\n    "));
            if (i < policies.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n");
        sb.append("}");
        AuroraHttpServer.sendJsonResponse(exchange, 200, sb.toString());
    }

    // =========================================================================
    // Legacy /api/users/{userId}/* Subroutes
    // =========================================================================

    private void handleUsersSubroute(HttpExchange exchange, String path, String method) throws IOException, SQLException {
        String[] segments = path.split("/");
        // ["", "api", "users", "{userId}", "{action}"]
        if (segments.length != 5 || !"api".equalsIgnoreCase(segments[1]) || !"users".equalsIgnoreCase(segments[2])) {
            sendNotFound(exchange, "Invalid user endpoint path: " + path);
            return;
        }

        String userIdStr = segments[3];
        String action = segments[4];

        long targetUserId;
        try {
            targetUserId = Long.parseLong(userIdStr);
            if (targetUserId <= 0) {
                sendBadRequest(exchange, "Invalid user ID in request path: user ID must be a positive integer.");
                return;
            }
        } catch (NumberFormatException e) {
            sendBadRequest(exchange, "Invalid user ID in request path: expected numeric ID, got '" + userIdStr + "'.");
            return;
        }

        // Authenticate caller
        Optional<AuthPrincipal> callerOpt = authMiddleware.authenticate(exchange);
        if (callerOpt.isEmpty()) {
            AuthMiddleware.sendUnauthorized(exchange, "Authentication required. Valid Bearer token required.");
            return;
        }
        AuthPrincipal caller = callerOpt.get();

        // Strict Server-Side Identity Isolation: Normal users access only their own data
        if (!caller.isAdmin() && caller.getUserId() != targetUserId) {
            AuthMiddleware.sendForbidden(exchange, "Access denied: You are not authorized to view another user's data.");
            return;
        }

        if ("data".equalsIgnoreCase(action)) {
            if (!"GET".equals(method)) {
                sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported on /api/users/{userId}/data.");
                return;
            }
            List<UserDataRecord> dataItems = userPortalDao.getUserData(targetUserId);
            StringBuilder json = new StringBuilder();
            json.append("[\n");
            for (int i = 0; i < dataItems.size(); i++) {
                json.append("  ").append(dataItems.get(i).toJson().replace("\n", "\n  "));
                if (i < dataItems.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("]");
            AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());

        } else if ("requests".equalsIgnoreCase(action)) {
            if (!"GET".equals(method)) {
                sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported on /api/users/{userId}/requests.");
                return;
            }
            List<DeletionRequestRecord> requests = userPortalDao.getUserRequests(targetUserId);
            StringBuilder json = new StringBuilder();
            json.append("[\n");
            for (int i = 0; i < requests.size(); i++) {
                json.append("  ").append(requests.get(i).toJson().replace("\n", "\n  "));
                if (i < requests.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("]");
            AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());

        } else {
            sendNotFound(exchange, "Unknown action '" + action + "' under /api/users/{userId}");
        }
    }

    // =========================================================================
    // Request Submission: POST /api/requests or POST /api/user/requests
    // =========================================================================

    private void handlePostRequest(HttpExchange exchange, String method) throws IOException, SQLException {
        if (!"POST".equals(method)) {
            sendMethodNotAllowed(exchange, "Only POST and OPTIONS methods are supported on /api/requests.");
            return;
        }

        Optional<AuthPrincipal> callerOpt = authMiddleware.authenticate(exchange);
        if (callerOpt.isEmpty()) {
            AuthMiddleware.sendUnauthorized(exchange, "Authentication required. Valid Bearer token required.");
            return;
        }
        handlePostRequestWithCaller(exchange, callerOpt.get());
    }

    private void handlePostRequestWithCaller(HttpExchange exchange, AuthPrincipal caller) throws IOException, SQLException {
        // Strict Read-Only Administrator Inspection Mode Guard:
        // Administrators entering User Portal in inspection mode cannot submit erasure requests or mutate data.
        if (caller.isAdmin()) {
            AuthMiddleware.sendForbidden(exchange, "Access denied: Administrator inspection sessions are strictly READ-ONLY. Administrators cannot submit erasure requests or mutate personal data from the User Portal.");
            return;
        }

        String body = readRequestBody(exchange);
        if (body == null || body.trim().isEmpty()) {
            sendBadRequest(exchange, "Request body is empty. Request reason is required.");
            return;
        }

        Map<String, Object> payload;
        try {
            payload = SimpleJsonParser.parseObject(body);
        } catch (JsonParseException e) {
            sendBadRequest(exchange, "Malformed JSON payload: " + e.getMessage());
            return;
        }

        // Strict Server-Side Identity Enforcement: Normal user requests are strictly attributed to caller
        Object suppliedUserIdObj = payload.get("userId");
        if (suppliedUserIdObj != null && !caller.isAdmin()) {
            try {
                long suppliedUserId = Long.parseLong(suppliedUserIdObj.toString());
                if (suppliedUserId != caller.getUserId()) {
                    AuthMiddleware.sendForbidden(exchange, "Access denied: Conflicting user ID in request body.");
                    return;
                }
            } catch (NumberFormatException e) {
                sendBadRequest(exchange, "Invalid userId supplied in request body.");
                return;
            }
        }

        Object reasonObj = payload.get("reason");
        if (reasonObj == null || reasonObj.toString().trim().isEmpty()) {
            sendBadRequest(exchange, "Request reason cannot be blank.");
            return;
        }
        String reason = reasonObj.toString().trim();

        long requestId = userPortalDao.submitDeletionRequest(caller.getUserId(), reason);
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  ").append(JsonUtil.stringProp("status", "PENDING")).append(",\n");
        json.append("  ").append(JsonUtil.numProp("id", requestId)).append(",\n");
        json.append("  ").append(JsonUtil.numProp("requestId", requestId)).append(",\n");
        json.append("  ").append(JsonUtil.numProp("userId", caller.getUserId())).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("requestStatus", "PENDING")).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("reason", reason)).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("message", "Deletion request successfully submitted and personal data items snapshotted for evaluation.")).append("\n");
        json.append("}");
        AuroraHttpServer.sendJsonResponse(exchange, 201, json.toString());
    }

    // =========================================================================
    // Error Handling & Utilities
    // =========================================================================

    private void handleSqlException(HttpExchange exchange, SQLException e) throws IOException {
        int code = e.getErrorCode();
        LOGGER.log(Level.WARNING, "Oracle database error ORA-" + code + ": " + e.getMessage());

        switch (code) {
            case 20014:
                // Active request already in progress
                sendConflict(exchange, "An active deletion request already exists for this user.");
                break;
            case 20015:
                sendUnprocessableEntity(exchange, "Cannot submit deletion request: user has no active personal data records subject to erasure.");
                break;
            case 20013:
                sendBadRequest(exchange, "Cannot submit deletion request: user account is inactive or suspended.");
                break;
            case 20002:
                sendBadRequest(exchange, "User account is not eligible for erasure request submission.");
                break;
            case 20003:
                sendBadRequest(exchange, "Request reason must be provided.");
                break;
            case 20004:
                sendNotFound(exchange, "Deletion request not found.");
                break;
            default:
                sendInternalError(exchange, "An unexpected database error occurred while processing the compliance request.");
                break;
        }
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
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
            return out.toString(StandardCharsets.UTF_8);
        }
    }

    private static void sendBadRequest(HttpExchange exchange, String message) throws IOException {
        String json = "{\n"
            + "  \"error\": \"Bad Request\",\n"
            + "  \"message\": \"" + JsonUtil.escape(message) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 400, json);
    }

    private static void sendNotFound(HttpExchange exchange, String message) throws IOException {
        String json = "{\n"
            + "  \"error\": \"Not Found\",\n"
            + "  \"message\": \"" + JsonUtil.escape(message) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 404, json);
    }

    private static void sendConflict(HttpExchange exchange, String message) throws IOException {
        String json = "{\n"
            + "  \"error\": \"Conflict\",\n"
            + "  \"message\": \"" + JsonUtil.escape(message) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 409, json);
    }

    private static void sendUnprocessableEntity(HttpExchange exchange, String message) throws IOException {
        String json = "{\n"
            + "  \"error\": \"Unprocessable Entity\",\n"
            + "  \"message\": \"" + JsonUtil.escape(message) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 422, json);
    }

    private static void sendMethodNotAllowed(HttpExchange exchange, String message) throws IOException {
        String json = "{\n"
            + "  \"error\": \"Method Not Allowed\",\n"
            + "  \"message\": \"" + JsonUtil.escape(message) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 405, json);
    }

    private static void sendInternalError(HttpExchange exchange, String message) throws IOException {
        String json = "{\n"
            + "  \"error\": \"Internal Server Error\",\n"
            + "  \"message\": \"" + JsonUtil.escape(message) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 500, json);
    }
}
