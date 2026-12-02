package com.aurora.ledger.http;

import com.aurora.ledger.config.DatabaseConfig;
import com.aurora.ledger.db.ConnectionFactory;
import com.aurora.ledger.http.handler.AdminPortalHandler;
import com.aurora.ledger.http.handler.AuthHandler;
import com.aurora.ledger.http.handler.HealthHandler;
import com.aurora.ledger.http.handler.UserPortalHandler;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Built-in lightweight HTTP server for the Aurora Ledger REST API.
 * Uses JDK standard library com.sun.net.httpserver with zero external dependencies.
 */
public final class AuroraHttpServer {

    private static final Logger LOGGER = Logger.getLogger(AuroraHttpServer.class.getName());

    private final int port;
    private final ConnectionFactory connectionFactory;
    private final DatabaseConfig config;
    private HttpServer server;
    private ThreadPoolExecutor executor;
    private boolean running = false;

    public AuroraHttpServer(int port) {
        this(port, ConnectionFactory.getInstance());
    }

    public AuroraHttpServer(int port, ConnectionFactory connectionFactory) {
        this.port = port;
        this.connectionFactory = connectionFactory != null ? connectionFactory : ConnectionFactory.getInstance();
        this.config = this.connectionFactory.getConfig();
    }

    /**
     * Initializes and starts the HTTP server.
     */
    public synchronized void start() throws IOException {
        if (running) {
            return;
        }

        server = HttpServer.create(new InetSocketAddress(port), 0);
        executor = (ThreadPoolExecutor) Executors.newFixedThreadPool(8);
        server.setExecutor(executor);

        // Register core & system endpoints
        server.createContext("/api/health", new HealthHandler(connectionFactory));
        server.createContext("/api/auth", new AuthHandler(connectionFactory));

        // Register handlers for business endpoints
        AdminPortalHandler adminPortalHandler = new AdminPortalHandler(connectionFactory);
        UserPortalHandler userPortalHandler = new UserPortalHandler(connectionFactory, adminPortalHandler);

        // User & Privacy Routes
        server.createContext("/api/user", userPortalHandler);
        server.createContext("/api/users", userPortalHandler);
        server.createContext("/api/requests", userPortalHandler);

        // Admin & Governance Routes
        server.createContext("/api/admin", adminPortalHandler);
        server.createContext("/api/rules", adminPortalHandler);
        server.createContext("/api/holds", adminPortalHandler);
        server.createContext("/api/audit", adminPortalHandler);
        server.createContext("/api/dashboard", adminPortalHandler);

        // Root fallback / information context
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if ("/".equals(path) || path.isEmpty()) {
                String welcomeJson = "{\n"
                    + "  \"name\": \"AURORA LEDGER API\",\n"
                    + "  \"version\": \"1.0.0\",\n"
                    + "  \"status\": \"RUNNING\",\n"
                    + "  \"endpoints\": [\n"
                    + "    \"/api/health\",\n"
                    + "    \"/api/auth/login\",\n"
                    + "    \"/api/auth/logout\",\n"
                    + "    \"/api/auth/me\",\n"
                    + "    \"/api/auth/firebase/config\",\n"
                    + "    \"/api/auth/firebase/admin-login\",\n"
                    + "    \"/api/user/dashboard\",\n"
                    + "    \"/api/user/data\",\n"
                    + "    \"/api/user/requests\",\n"
                    + "    \"/api/user/retention-info\",\n"
                    + "    \"/api/admin/kpis\",\n"
                    + "    \"/api/admin/requests\",\n"
                    + "    \"/api/admin/retention-rules\",\n"
                    + "    \"/api/admin/legal-holds\",\n"
                    + "    \"/api/admin/audit-logs\",\n"
                    + "    \"/api/admin/users\",\n"
                    + "    \"/api/admin/user-data\"\n"
                    + "  ]\n"
                    + "}";
                sendJsonResponse(exchange, 200, welcomeJson);
            } else {
                String notFoundJson = "{\"error\": \"Not Found\", \"path\": \"" + JsonUtil.escape(path) + "\"}";
                sendJsonResponse(exchange, 404, notFoundJson);
            }
        });

        server.start();
        running = true;
        LOGGER.info("AuroraHttpServer started on port " + port);
    }

    /**
     * Gracefully stops the HTTP server.
     */
    public synchronized void stop(int delaySeconds) {
        if (!running || server == null) {
            return;
        }
        server.stop(Math.max(0, delaySeconds));
        if (executor != null) {
            executor.shutdown();
        }
        running = false;
        LOGGER.info("AuroraHttpServer stopped.");
    }

    public int getPort() {
        return port;
    }

    public boolean isRunning() {
        return running;
    }

    /**
     * Applies hardened CORS headers to allow cross-origin browser access for allowed origins.
     */
    public static void setCorsHeaders(HttpExchange exchange) {
        setCorsHeaders(exchange, ConnectionFactory.getInstance().getConfig());
    }

    /**
     * Applies hardened CORS headers with specific database configuration.
     */
    public static void setCorsHeaders(HttpExchange exchange, DatabaseConfig config) {
        if (exchange == null) {
            return;
        }

        String requestOrigin = exchange.getRequestHeaders().getFirst("Origin");
        DatabaseConfig cfg = config != null ? config : ConnectionFactory.getInstance().getConfig();

        if (requestOrigin != null && !requestOrigin.trim().isEmpty()) {
            if (cfg.isOriginAllowed(requestOrigin)) {
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", requestOrigin.trim());
                exchange.getResponseHeaders().set("Access-Control-Allow-Credentials", "true");
            }
        } else {
            if (cfg.isOriginAllowed("*")) {
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            }
        }

        exchange.getResponseHeaders().set("Vary", "Origin");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
        exchange.getResponseHeaders().set("Access-Control-Max-Age", "86400");
    }

    /**
     * Sends a standardized JSON HTTP response with security and CORS headers.
     */
    public static void sendJsonResponse(HttpExchange exchange, int statusCode, String jsonBody) throws IOException {
        setCorsHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("X-Frame-Options", "DENY");

        byte[] rawBytes = jsonBody != null ? jsonBody.getBytes(StandardCharsets.UTF_8) : new byte[0];
        exchange.sendResponseHeaders(statusCode, rawBytes.length);

        if (rawBytes.length > 0) {
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(rawBytes);
                os.flush();
            }
        } else {
            exchange.getResponseBody().close();
        }
    }
}
