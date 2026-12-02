package com.aurora.ledger.http.handler;

import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.db.ConnectionFactory.ConnectionStatus;
import com.aurora.ledger.http.AuroraHttpServer;
import com.aurora.ledger.http.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;

/**
 * Health verification endpoint (GET /api/health).
 *
 * <p>Executes a live probe query ({@code SELECT 1 FROM DUAL}) via {@link ConnectionFactory}.
 * Returns sanitized JSON with HTTP 200 on healthy connectivity or HTTP 503 on database unavailability.
 * Guarantees zero credential, path, or stack trace exposure.
 */
public final class HealthHandler implements HttpHandler {

    private final ConnectionFactory connectionFactory;

    public HealthHandler() {
        this(ConnectionFactory.getInstance());
    }

    public HealthHandler(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory != null ? connectionFactory : ConnectionFactory.getInstance();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        // 1. Handle CORS OPTIONS preflight
        if ("OPTIONS".equalsIgnoreCase(method)) {
            AuroraHttpServer.setCorsHeaders(exchange);
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        // 2. Reject unsupported HTTP verbs
        if (!"GET".equalsIgnoreCase(method)) {
            String errJson = "{\n"
                + "  \"error\": \"Method Not Allowed\",\n"
                + "  \"message\": \"Only GET and OPTIONS methods are supported on /api/health.\"\n"
                + "}";
            AuroraHttpServer.sendJsonResponse(exchange, 405, errJson);
            return;
        }

        // 3. Perform live database connectivity probe
        ConnectionStatus status = connectionFactory.testConnection();

        if (status.isConnected()) {
            // Success response: HTTP 200 OK
            StringBuilder json = new StringBuilder();
            json.append("{\n");
            json.append("  ").append(JsonUtil.stringProp("status", "UP")).append(",\n");
            json.append("  ").append(JsonUtil.stringProp("database", "CONNECTED")).append(",\n");
            json.append("  ").append(JsonUtil.stringProp("application", "AURORA LEDGER")).append(",\n");
            json.append("  ").append(JsonUtil.numProp("responseTimeMs", status.getResponseTimeMs())).append("\n");
            json.append("}");

            AuroraHttpServer.sendJsonResponse(exchange, 200, json.toString());
        } else {
            // Failure response: HTTP 503 Service Unavailable (Sanitized, zero secret leakage)
            StringBuilder json = new StringBuilder();
            json.append("{\n");
            json.append("  ").append(JsonUtil.stringProp("status", "DOWN")).append(",\n");
            json.append("  ").append(JsonUtil.stringProp("database", "DISCONNECTED")).append(",\n");
            json.append("  ").append(JsonUtil.stringProp("application", "AURORA LEDGER")).append(",\n");
            json.append("  ").append(JsonUtil.stringProp("message", "Database service is unavailable. Please verify Oracle listener and credentials.")).append("\n");
            json.append("}");

            AuroraHttpServer.sendJsonResponse(exchange, 503, json.toString());
        }
    }
}
