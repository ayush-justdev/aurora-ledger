package com.aurora.ledger.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe, in-memory session manager for AURORA LEDGER.
 *
 * <p>Security & Architectural Characteristics:
 * <ul>
 *   <li>Token Generation: 32 cryptographically secure random bytes (256-bit entropy) via {@link SecureRandom}.</li>
 *   <li>Defense-in-Depth Storage: Sessions are indexed server-side by the SHA-256 hash of the token,
 *       preventing token disclosure in heap memory dumps.</li>
 *   <li>Dual Timeout Enforcement:
 *       <ol>
 *         <li>Rolling Idle Timeout (default: 30 minutes)</li>
 *         <li>Absolute Maximum Lifetime (default: 8 hours)</li>
 *       </ol>
 *   </li>
 *   <li>Single-Instance Scope: In-memory session store is designed for this academic single-instance
 *       deployment. In production multi-node clusters, a distributed Redis or JWT mechanism would be used.</li>
 * </ul>
 */
public final class SessionManager {

    public static final long DEFAULT_IDLE_TIMEOUT_SECONDS = 30 * 60; // 30 minutes
    public static final long DEFAULT_MAX_LIFETIME_SECONDS = 8 * 3600; // 8 hours

    private static volatile SessionManager instance;

    private final SecureRandom secureRandom;
    private final long idleTimeoutSeconds;
    private final long maxLifetimeSeconds;
    private final Map<String, SessionRecord> activeSessions;

    public SessionManager() {
        this(DEFAULT_IDLE_TIMEOUT_SECONDS, DEFAULT_MAX_LIFETIME_SECONDS);
    }

    public SessionManager(long idleTimeoutSeconds, long maxLifetimeSeconds) {
        this.secureRandom = new SecureRandom();
        this.idleTimeoutSeconds = idleTimeoutSeconds > 0 ? idleTimeoutSeconds : DEFAULT_IDLE_TIMEOUT_SECONDS;
        this.maxLifetimeSeconds = maxLifetimeSeconds > 0 ? maxLifetimeSeconds : DEFAULT_MAX_LIFETIME_SECONDS;
        this.activeSessions = new ConcurrentHashMap<>();
    }

    public static SessionManager getInstance() {
        if (instance == null) {
            synchronized (SessionManager.class) {
                if (instance == null) {
                    instance = new SessionManager();
                }
            }
        }
        return instance;
    }

    /**
     * Creates a new authenticated session for the principal and returns the raw opaque token.
     *
     * @param principal authenticated user identity
     * @return cryptographically random 64-character hex session token
     */
    public String createSession(AuthPrincipal principal) {
        if (principal == null) {
            throw new IllegalArgumentException("Principal cannot be null");
        }

        // Clean expired sessions periodically during creation
        cleanExpiredSessions();

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = bytesToHex(randomBytes);

        String tokenDigest = hashToken(rawToken);
        Instant now = Instant.now();

        SessionRecord record = new SessionRecord(principal, now, now);
        activeSessions.put(tokenDigest, record);

        return rawToken;
    }

    /**
     * Validates a session token, enforcing idle timeout and maximum lifetime policies.
     * Updates the last accessed timestamp on active sessions.
     *
     * @param rawToken opaque token from Authorization header
     * @return Optional containing AuthPrincipal if active, or empty if invalid/expired
     */
    public Optional<AuthPrincipal> validateSession(String rawToken) {
        if (rawToken == null || rawToken.trim().isEmpty()) {
            return Optional.empty();
        }

        String tokenDigest = hashToken(rawToken.trim());
        SessionRecord record = activeSessions.get(tokenDigest);

        if (record == null) {
            return Optional.empty();
        }

        Instant now = Instant.now();

        // 1. Check absolute maximum lifetime
        if (now.isAfter(record.createdAt.plusSeconds(maxLifetimeSeconds))) {
            activeSessions.remove(tokenDigest);
            return Optional.empty();
        }

        // 2. Check rolling idle timeout
        if (now.isAfter(record.lastAccessedAt.plusSeconds(idleTimeoutSeconds))) {
            activeSessions.remove(tokenDigest);
            return Optional.empty();
        }

        // 3. Update last accessed time
        record.lastAccessedAt = now;
        return Optional.of(record.principal);
    }

    /**
     * Invalidates a session upon logout.
     *
     * @param rawToken the raw session token
     * @return {@code true} if a session was removed, {@code false} otherwise
     */
    public boolean invalidateSession(String rawToken) {
        if (rawToken == null || rawToken.trim().isEmpty()) {
            return false;
        }
        String tokenDigest = hashToken(rawToken.trim());
        return activeSessions.remove(tokenDigest) != null;
    }

    /**
     * Purges expired sessions from memory.
     */
    public void cleanExpiredSessions() {
        Instant now = Instant.now();
        activeSessions.entrySet().removeIf(entry -> {
            SessionRecord rec = entry.getValue();
            boolean maxExpired = now.isAfter(rec.createdAt.plusSeconds(maxLifetimeSeconds));
            boolean idleExpired = now.isAfter(rec.lastAccessedAt.plusSeconds(idleTimeoutSeconds));
            return maxExpired || idleExpired;
        });
    }

    public int getActiveSessionCount() {
        cleanExpiredSessions();
        return activeSessions.size();
    }

    public long getIdleTimeoutSeconds() {
        return idleTimeoutSeconds;
    }

    public long getMaxLifetimeSeconds() {
        return maxLifetimeSeconds;
    }

    /**
     * Computes the SHA-256 hash of a raw token for internal indexing.
     */
    private static String hashToken(String rawToken) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * Internal container storing session metadata.
     */
    private static final class SessionRecord {
        private final AuthPrincipal principal;
        private final Instant createdAt;
        private volatile Instant lastAccessedAt;

        private SessionRecord(AuthPrincipal principal, Instant createdAt, Instant lastAccessedAt) {
            this.principal = principal;
            this.createdAt = createdAt;
            this.lastAccessedAt = lastAccessedAt;
        }
    }
}
