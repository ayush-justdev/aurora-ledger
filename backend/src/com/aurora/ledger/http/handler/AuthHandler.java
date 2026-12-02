package com.aurora.ledger.http.handler;

import com.aurora.ledger.auth.AuthMiddleware;
import com.aurora.ledger.auth.AuthPrincipal;
import com.aurora.ledger.auth.FirebaseTokenVerifier;
import com.aurora.ledger.auth.FirebaseTokenVerifier.FirebaseVerificationException;
import com.aurora.ledger.auth.FirebaseTokenVerifier.VerifiedFirebaseToken;
import com.aurora.ledger.auth.PasswordVerifier;
import com.aurora.ledger.auth.RateLimiter;
import com.aurora.ledger.auth.SessionManager;
import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.dao.UserDao;
import com.aurora.ledger.dao.UserDao.UserRecord;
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
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * REST HTTP Handler managing authentication endpoints for AURORA LEDGER.
 *
 * <p>Supported routes:
 * <ul>
 *   <li>{@code POST /api/auth/login} — verifies credentials, enforces rate limits, returns user info and opaque session token.</li>
 *   <li>{@code POST /api/auth/logout} — invalidates session token, returns 204 No Content.</li>
 *   <li>{@code GET /api/auth/me} — returns authenticated caller principal without exposing sensitive fields.</li>
 * </ul>
 */
public final class AuthHandler implements HttpHandler {

    private static final Logger LOGGER = Logger.getLogger(AuthHandler.class.getName());
    private static final int MAX_REQUEST_BODY_SIZE = 64 * 1024; // 64 KB

    private final UserDao userDao;
    private final SessionManager sessionManager;
    private final RateLimiter rateLimiter;
    private final AuthMiddleware authMiddleware;
    private final DatabaseConfig config;
    private final FirebaseTokenVerifier firebaseTokenVerifier;

    public AuthHandler() {
        this(ConnectionFactory.getInstance(), SessionManager.getInstance(), new RateLimiter());
    }

    public AuthHandler(ConnectionFactory connectionFactory) {
        this(connectionFactory, SessionManager.getInstance(), new RateLimiter());
    }

    public AuthHandler(ConnectionFactory connectionFactory, SessionManager sessionManager, RateLimiter rateLimiter) {
        this(new UserDao(connectionFactory != null ? connectionFactory : ConnectionFactory.getInstance()),
             sessionManager != null ? sessionManager : SessionManager.getInstance(),
             rateLimiter != null ? rateLimiter : new RateLimiter(),
             (connectionFactory != null ? connectionFactory : ConnectionFactory.getInstance()).getConfig(),
             null);
    }

    public AuthHandler(UserDao userDao, SessionManager sessionManager, RateLimiter rateLimiter) {
        this(userDao, sessionManager, rateLimiter, ConnectionFactory.getInstance().getConfig(), null);
    }

    public AuthHandler(UserDao userDao, SessionManager sessionManager, RateLimiter rateLimiter,
                       DatabaseConfig config, FirebaseTokenVerifier firebaseTokenVerifier) {
        this.userDao = userDao != null ? userDao : new UserDao(ConnectionFactory.getInstance());
        this.sessionManager = sessionManager != null ? sessionManager : SessionManager.getInstance();
        this.rateLimiter = rateLimiter != null ? rateLimiter : new RateLimiter();
        this.authMiddleware = new AuthMiddleware(this.sessionManager);
        this.config = config != null ? config : ConnectionFactory.getInstance().getConfig();
        if (firebaseTokenVerifier != null) {
            this.firebaseTokenVerifier = firebaseTokenVerifier;
        } else if (this.config.isFirebaseConfigured()) {
            this.firebaseTokenVerifier = new FirebaseTokenVerifier(this.config.getFirebaseProjectId());
        } else {
            this.firebaseTokenVerifier = null;
        }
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
        if ("/api/auth/login".equalsIgnoreCase(path)) {
            handleLogin(exchange, method);
        } else if ("/api/auth/logout".equalsIgnoreCase(path)) {
            handleLogout(exchange, method);
        } else if ("/api/auth/me".equalsIgnoreCase(path)) {
            handleMe(exchange, method);
        } else if ("/api/auth/firebase/config".equalsIgnoreCase(path)) {
            handleFirebaseConfig(exchange, method);
        } else if ("/api/auth/firebase/admin-login".equalsIgnoreCase(path)) {
            handleFirebaseAdminLogin(exchange, method);
        } else {
            String notFound = "{\n"
                + "  \"error\": \"Not Found\",\n"
                + "  \"message\": \"Unknown authentication endpoint: " + JsonUtil.escape(path) + "\"\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 404, notFound);
        }
    }

    /**
     * Handles POST /api/auth/login
     */
    private void handleLogin(HttpExchange exchange, String method) throws IOException {
        if (!"POST".equals(method)) {
            sendMethodNotAllowed(exchange, "Only POST and OPTIONS methods are supported on /api/auth/login.");
            return;
        }

        String clientIp = getClientIp(exchange);

        // 1. Rate Limiting Check
        if (rateLimiter.isBlocked(clientIp)) {
            String limitJson = "{\n"
                + "  \"error\": \"Too Many Requests\",\n"
                + "  \"message\": \"Too many failed login attempts. Please try again later.\"\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 429, limitJson);
            return;
        }

        // 2. Read Request Body
        String body = readRequestBody(exchange);
        if (body == null || body.trim().isEmpty()) {
            sendBadRequest(exchange, "Request body is empty. Email and password are required.");
            return;
        }

        // 3. Parse JSON Body
        Map<String, Object> payload;
        try {
            payload = SimpleJsonParser.parseObject(body);
        } catch (JsonParseException e) {
            sendBadRequest(exchange, "Malformed JSON payload: " + e.getMessage());
            return;
        }

        Object emailObj = payload.get("email");
        Object passObj = payload.get("password");

        if (emailObj == null || passObj == null) {
            sendBadRequest(exchange, "Email and password are required fields.");
            return;
        }

        String email = emailObj.toString().trim();
        String password = passObj.toString();

        if (email.isEmpty() || password.isEmpty()) {
            sendBadRequest(exchange, "Email and password cannot be empty.");
            return;
        }

        // 4. Database Identity Lookup
        Optional<UserRecord> userOpt;
        try {
            userOpt = userDao.findByEmail(email);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error during authentication lookup", e);
            String errJson = "{\n"
                + "  \"error\": \"Service Unavailable\",\n"
                + "  \"message\": \"Authentication database service is currently unavailable.\"\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 503, errJson);
            return;
        }

        // Generic error message to prevent user enumeration
        String invalidCredentialsMsg = "Invalid email or password.";

        if (userOpt.isEmpty()) {
            rateLimiter.recordFailure(clientIp);
            sendUnauthorized(exchange, invalidCredentialsMsg);
            return;
        }

        UserRecord user = userOpt.get();

        // 5. Check Account Status
        if (!user.isActive()) {
            rateLimiter.recordFailure(clientIp);
            sendUnauthorized(exchange, "Account is suspended or inactive.");
            return;
        }

        // 6. Verify Password Hash
        boolean passwordMatches = PasswordVerifier.verifyPassword(password, user.getPasswordHash(), user.getPasswordSalt());
        if (!passwordMatches) {
            rateLimiter.recordFailure(clientIp);
            sendUnauthorized(exchange, invalidCredentialsMsg);
            return;
        }

        // 7. Successful Authentication
        rateLimiter.reset(clientIp);

        AuthPrincipal principal = new AuthPrincipal(user.getUserId(), user.getEmail(), user.getFullName(), user.getUserRole());
        String token = sessionManager.createSession(principal);

        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  ").append(JsonUtil.stringProp("token", token)).append(",\n");
        json.append("  \"user\": {\n");
        json.append("    ").append(JsonUtil.numProp("userId", principal.getUserId())).append(",\n");
        json.append("    ").append(JsonUtil.stringProp("email", principal.getEmail())).append(",\n");
        json.append("    ").append(JsonUtil.stringProp("fullName", principal.getFullName())).append(",\n");
        json.append("    ").append(JsonUtil.stringProp("role", principal.getRole())).append("\n");
        json.append("  }\n");
        json.append("}");

        AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
    }

    /**
     * Handles POST /api/auth/logout
     */
    private void handleLogout(HttpExchange exchange, String method) throws IOException {
        if (!"POST".equals(method)) {
            sendMethodNotAllowed(exchange, "Only POST and OPTIONS methods are supported on /api/auth/logout.");
            return;
        }

        String token = AuthMiddleware.extractBearerToken(exchange);
        if (token != null) {
            sessionManager.invalidateSession(token);
        }

        // HTTP 204 No Content with standard CORS headers
        AuroraHttpServer.setCorsHeaders(exchange);
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    /**
     * Handles GET /api/auth/me
     */
    private void handleMe(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported on /api/auth/me.");
            return;
        }

        Optional<AuthPrincipal> principalOpt = authMiddleware.authenticate(exchange);
        if (principalOpt.isEmpty()) {
            AuthMiddleware.sendUnauthorized(exchange, "Authentication required. Valid Bearer token required.");
            return;
        }

        AuthPrincipal principal = principalOpt.get();

        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  ").append(JsonUtil.numProp("userId", principal.getUserId())).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("email", principal.getEmail())).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("fullName", principal.getFullName())).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("role", principal.getRole())).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("authProvider", principal.getAuthProvider())).append("\n");
        json.append("}");

        AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
    }

    /**
     * Handles GET /api/auth/firebase/config
     * Returns non-secret public Firebase Web Client configuration status for the Admin Panel.
     */
    private void handleFirebaseConfig(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange, "Only GET and OPTIONS methods are supported on /api/auth/firebase/config.");
            return;
        }

        boolean configured = config.isFirebaseWebClientConfigured();
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  ").append(JsonUtil.boolProp("configured", configured)).append(",\n");
        json.append("  ").append(JsonUtil.boolProp("backendVerifierConfigured", firebaseTokenVerifier != null)).append(",\n");
        json.append("  ").append(JsonUtil.boolProp("adminRequireFirebase", config.isAdminRequireFirebase())).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("projectId", configured ? config.getFirebaseProjectId() : "")).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("apiKey", configured ? config.getFirebaseApiKey() : "")).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("authDomain", configured ? config.getFirebaseAuthDomain() : "")).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("appId", configured ? config.getFirebaseAppId() : "")).append("\n");
        json.append("}");

        AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
    }

    /**
     * Handles POST /api/auth/firebase/admin-login
     * Verifies a Firebase ID token and issues an AURORA ADMIN session token exclusively for authorized administrators.
     */
    private void handleFirebaseAdminLogin(HttpExchange exchange, String method) throws IOException {
        if (!"POST".equals(method)) {
            sendMethodNotAllowed(exchange, "Only POST and OPTIONS methods are supported on /api/auth/firebase/admin-login.");
            return;
        }

        if (firebaseTokenVerifier == null) {
            String notConfiguredJson = "{\n"
                + "  \"error\": \"Service Unavailable\",\n"
                + "  \"message\": \"Firebase Admin Authentication is not configured on the backend (AURORA_FIREBASE_PROJECT_ID is unset).\"\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 503, notConfiguredJson);
            return;
        }

        String clientIp = getClientIp(exchange);
        if (rateLimiter.isBlocked(clientIp)) {
            String limitJson = "{\n"
                + "  \"error\": \"Too Many Requests\",\n"
                + "  \"message\": \"Too many failed login attempts. Please try again later.\"\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 429, limitJson);
            return;
        }

        String body = readRequestBody(exchange);
        if (body == null || body.trim().isEmpty()) {
            sendBadRequest(exchange, "Request body is empty. Firebase idToken is required.");
            return;
        }

        Map<String, Object> payload;
        try {
            payload = SimpleJsonParser.parseObject(body);
        } catch (JsonParseException e) {
            sendBadRequest(exchange, "Malformed JSON payload: " + e.getMessage());
            return;
        }

        Object idTokenObj = payload.get("idToken");
        String idToken = idTokenObj != null ? idTokenObj.toString().trim() : "";
        if (idToken.isEmpty()) {
            sendBadRequest(exchange, "Firebase idToken is required.");
            return;
        }

        VerifiedFirebaseToken verified;
        try {
            verified = firebaseTokenVerifier.verify(idToken);
        } catch (FirebaseVerificationException e) {
            rateLimiter.recordFailure(clientIp);
            sendUnauthorized(exchange, e.getMessage());
            return;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to verify Firebase ID token with Google public certificates", e);
            String errJson = "{\n"
                + "  \"error\": \"Service Unavailable\",\n"
                + "  \"message\": \"Unable to fetch Google Firebase public verification keys.\"\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 503, errJson);
            return;
        }

        String email = verified.getEmail().trim();
        Optional<UserRecord> userOpt;
        try {
            userOpt = userDao.findByEmail(email);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error during Firebase admin authorization lookup", e);
            String errJson = "{\n"
                + "  \"error\": \"Service Unavailable\",\n"
                + "  \"message\": \"Authentication database service is currently unavailable.\"\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 503, errJson);
            return;
        }

        AuthPrincipal principal = null;
        if (userOpt.isPresent()) {
            UserRecord user = userOpt.get();
            if (!user.isActive()) {
                rateLimiter.recordFailure(clientIp);
                sendUnauthorized(exchange, "Account is suspended or inactive.");
                return;
            }
            if (!user.isAdmin()) {
                rateLimiter.recordFailure(clientIp);
                AuthMiddleware.sendForbidden(exchange, "Access denied: Compliance Administrator privilege (ADMIN) required.");
                return;
            }
            principal = new AuthPrincipal(user.getUserId(), user.getEmail(), user.getFullName(), "ADMIN", "FIREBASE");
        } else if (config.getFirebaseAdminEmails().contains(email.toLowerCase())) {
            String actorEmail = config.getFirebaseAdminActorEmail();
            if (actorEmail == null || actorEmail.trim().isEmpty()) {
                actorEmail = "ayush.thakur@aurora.local";
            }
            Optional<UserRecord> actorOpt;
            try {
                actorOpt = userDao.findByEmail(actorEmail);
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "Database error resolving configured Firebase admin actor account", e);
                String errJson = "{\n"
                    + "  \"error\": \"Service Unavailable\",\n"
                    + "  \"message\": \"Authentication database service is currently unavailable.\"\n"
                    + "}";
                AuroraHttpServer.sendJsonResponse(exchange, 503, errJson);
                return;
            }
            if (actorOpt.isEmpty() || !actorOpt.get().isActive() || !actorOpt.get().isAdmin()) {
                rateLimiter.recordFailure(clientIp);
                AuthMiddleware.sendForbidden(exchange, "Access denied: Configured admin actor account is unavailable.");
                return;
            }
            UserRecord actor = actorOpt.get();
            String displayName = (verified.getName() != null && !verified.getName().isEmpty())
                ? verified.getName()
                : actor.getFullName();
            principal = new AuthPrincipal(actor.getUserId(), email, displayName, "ADMIN", "FIREBASE");
        } else {
            rateLimiter.recordFailure(clientIp);
            AuthMiddleware.sendForbidden(exchange, "Access denied: Firebase account is not authorized as an AURORA LEDGER administrator.");
            return;
        }

        rateLimiter.reset(clientIp);
        String token = sessionManager.createSession(principal);

        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  ").append(JsonUtil.stringProp("token", token)).append(",\n");
        json.append("  ").append(JsonUtil.stringProp("authProvider", principal.getAuthProvider())).append(",\n");
        json.append("  \"user\": {\n");
        json.append("    ").append(JsonUtil.numProp("userId", principal.getUserId())).append(",\n");
        json.append("    ").append(JsonUtil.stringProp("email", principal.getEmail())).append(",\n");
        json.append("    ").append(JsonUtil.stringProp("fullName", principal.getFullName())).append(",\n");
        json.append("    ").append(JsonUtil.stringProp("role", principal.getRole())).append(",\n");
        json.append("    ").append(JsonUtil.stringProp("authProvider", principal.getAuthProvider())).append("\n");
        json.append("  }\n");
        json.append("}");

        AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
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

    private String getClientIp(HttpExchange exchange) {
        if (ConnectionFactory.getInstance().getConfig().isTrustProxy()) {
            String xff = exchange.getRequestHeaders().getFirst("X-Forwarded-For");
            if (xff != null && !xff.trim().isEmpty()) {
                int commaIdx = xff.indexOf(',');
                if (commaIdx > 0) {
                    return xff.substring(0, commaIdx).trim();
                }
                return xff.trim();
            }
        }
        if (exchange.getRemoteAddress() != null && exchange.getRemoteAddress().getAddress() != null) {
            return exchange.getRemoteAddress().getAddress().getHostAddress();
        }
        return "127.0.0.1";
    }

    private void sendBadRequest(HttpExchange exchange, String message) throws IOException {
        String json = "{\n"
            + "  \"error\": \"Bad Request\",\n"
            + "  \"message\": \"" + JsonUtil.escape(message) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 400, json);
    }

    private void sendUnauthorized(HttpExchange exchange, String message) throws IOException {
        AuthMiddleware.sendUnauthorized(exchange, message);
    }

    private void sendMethodNotAllowed(HttpExchange exchange, String message) throws IOException {
        String json = "{\n"
            + "  \"error\": \"Method Not Allowed\",\n"
            + "  \"message\": \"" + JsonUtil.escape(message) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 405, json);
    }
}
