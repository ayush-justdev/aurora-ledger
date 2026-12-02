package com.aurora.ledger.auth;

import com.aurora.ledger.http.AuroraHttpServer;
import com.aurora.ledger.http.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

/**
 * Middleware component for authenticating HTTP requests and enforcing role-based access control (RBAC).
 */
public final class AuthMiddleware {

    private final SessionManager sessionManager;

    public AuthMiddleware(SessionManager sessionManager) {
        this.sessionManager = Objects.requireNonNull(sessionManager, "SessionManager must not be null");
    }

    /**
     * Extracts and validates the Bearer token from the incoming {@code Authorization} header.
     *
     * @param exchange HTTP request exchange
     * @return Optional containing AuthPrincipal if authentication succeeded, empty otherwise
     */
    public Optional<AuthPrincipal> authenticate(HttpExchange exchange) {
        String token = extractBearerToken(exchange);
        if (token == null || token.isEmpty()) {
            return Optional.empty();
        }
        return sessionManager.validateSession(token);
    }

    /**
     * Extracts the raw Bearer token from the {@code Authorization} header without validation.
     *
     * @param exchange HTTP request exchange
     * @return token string if present and formatted with Bearer prefix, or null
     */
    public static String extractBearerToken(HttpExchange exchange) {
        if (exchange == null) {
            return null;
        }
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader == null) {
            return null;
        }

        authHeader = authHeader.trim();
        if (authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = authHeader.substring(7).trim();
            return token.isEmpty() ? null : token;
        }

        return null;
    }

    /**
     * Checks if the principal holds the specified role.
     *
     * @param principal authenticated principal
     * @param requiredRole expected role (e.g. "USER", "ADMIN")
     * @return {@code true} if principal possesses the role
     */
    public boolean hasRole(AuthPrincipal principal, String requiredRole) {
        if (principal == null || requiredRole == null) {
            return false;
        }
        return principal.getRole().equalsIgnoreCase(requiredRole.trim());
    }

    /**
     * Checks if the principal is an Administrator.
     */
    public boolean isAdmin(AuthPrincipal principal) {
        return principal != null && principal.isAdmin();
    }

    /**
     * Sends a standardized HTTP 401 Unauthorized JSON response.
     */
    public static void sendUnauthorized(HttpExchange exchange, String message) throws IOException {
        String msg = (message != null && !message.isEmpty()) ? message : "Authentication required.";
        String json = "{\n"
            + "  \"error\": \"Unauthorized\",\n"
            + "  \"message\": \"" + JsonUtil.escape(msg) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 401, json);
    }

    /**
     * Sends a standardized HTTP 403 Forbidden JSON response.
     */
    public static void sendForbidden(HttpExchange exchange, String message) throws IOException {
        String msg = (message != null && !message.isEmpty()) ? message : "Access denied. Insufficient permissions.";
        String json = "{\n"
            + "  \"error\": \"Forbidden\",\n"
            + "  \"message\": \"" + JsonUtil.escape(msg) + "\"\n"
            + "}";
        AuroraHttpServer.sendJsonResponse(exchange, 403, json);
    }
}
