package com.aurora.ledger.auth;

import com.aurora.ledger.http.SimpleJsonParser;
import com.aurora.ledger.http.SimpleJsonParser.JsonParseException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure Java 11 Firebase ID Token (RS256 JWT) verifier for Admin Panel authentication.
 *
 * <p>Validates cryptographic signatures against Google's official X.509 certificate endpoint
 * ({@code https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com})
 * and enforces all Firebase ID Token claims ({@code alg}, {@code kid}, {@code aud}, {@code iss},
 * {@code sub}, {@code exp}, {@code iat}, {@code auth_time}, {@code email}, {@code email_verified})
 * using zero external dependencies.
 */
public final class FirebaseTokenVerifier {

    public static final String GOOGLE_CERTS_URL =
        "https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com";
    private static final String ISSUER_PREFIX = "https://securetoken.google.com/";
    private static final long DEFAULT_CLOCK_SKEW_SECONDS = 30L;

    private final String projectId;
    private final CertificateProvider certificateProvider;
    private final LongSupplier epochSecondsClock;

    public FirebaseTokenVerifier(String projectId) {
        this(projectId, new GoogleX509CertificateProvider(GOOGLE_CERTS_URL), () -> Instant.now().getEpochSecond());
    }

    public FirebaseTokenVerifier(String projectId, CertificateProvider certificateProvider, LongSupplier epochSecondsClock) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("Firebase projectId must not be empty");
        }
        this.projectId = projectId.trim();
        this.certificateProvider = Objects.requireNonNull(certificateProvider, "CertificateProvider must not be null");
        this.epochSecondsClock = Objects.requireNonNull(epochSecondsClock, "Clock must not be null");
    }

    public String getProjectId() {
        return projectId;
    }

    /**
     * Verifies a Firebase ID Token string and returns validated identity claims.
     *
     * @param idToken compact JWT string ({@code header.payload.signature})
     * @return verified token claims
     * @throws FirebaseVerificationException if token syntax, signature, or claims are invalid
     * @throws IOException if fetching Google's public signing certificates fails
     */
    public VerifiedFirebaseToken verify(String idToken) throws FirebaseVerificationException, IOException {
        if (idToken == null || idToken.trim().isEmpty()) {
            throw new FirebaseVerificationException("Firebase ID token is required.");
        }

        String trimmed = idToken.trim();
        String[] parts = trimmed.split("\\.", -1);
        if (parts.length != 3 || parts[0].isEmpty() || parts[1].isEmpty() || parts[2].isEmpty()) {
            throw new FirebaseVerificationException("Malformed Firebase ID token format.");
        }

        String headerJson = decodeBase64UrlToUtf8(parts[0], "header");
        String payloadJson = decodeBase64UrlToUtf8(parts[1], "payload");
        byte[] signatureBytes = decodeBase64UrlBytes(parts[2], "signature");

        Map<String, Object> header = parseJsonObject(headerJson, "header");
        Map<String, Object> claims = parseJsonObject(payloadJson, "payload");

        String alg = asNonEmptyString(header.get("alg"));
        if (!"RS256".equals(alg)) {
            throw new FirebaseVerificationException("Unsupported JWT algorithm: expected RS256.");
        }

        String kid = asNonEmptyString(header.get("kid"));
        if (kid == null) {
            throw new FirebaseVerificationException("Firebase ID token header missing key identifier (kid).");
        }

        PublicKey publicKey = resolvePublicKey(kid);
        byte[] signedContent = (parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII);
        if (!verifyRs256Signature(publicKey, signedContent, signatureBytes)) {
            throw new FirebaseVerificationException("Invalid Firebase ID token signature.");
        }

        long nowSec = epochSecondsClock.getAsLong();
        validateClaims(claims, nowSec);

        String uid = asNonEmptyString(claims.get("sub"));
        String email = asNonEmptyString(claims.get("email"));
        String name = asNonEmptyString(claims.get("name"));
        long issuedAt = asLong(claims.get("iat"), "iat");
        long expiresAt = asLong(claims.get("exp"), "exp");
        boolean emailVerified = Boolean.TRUE.equals(claims.get("email_verified"));

        return new VerifiedFirebaseToken(uid, email, emailVerified, name, issuedAt, expiresAt);
    }

    private PublicKey resolvePublicKey(String kid) throws FirebaseVerificationException, IOException {
        Map<String, PublicKey> keys = certificateProvider.getPublicKeys(false);
        PublicKey key = keys != null ? keys.get(kid) : null;
        if (key == null) {
            keys = certificateProvider.getPublicKeys(true);
            key = keys != null ? keys.get(kid) : null;
        }
        if (key == null) {
            throw new FirebaseVerificationException("Firebase ID token references unknown signing key (kid).");
        }
        return key;
    }

    private void validateClaims(Map<String, Object> claims, long nowSec) throws FirebaseVerificationException {
        long exp = asLong(claims.get("exp"), "exp");
        if (nowSec >= exp + DEFAULT_CLOCK_SKEW_SECONDS) {
            throw new FirebaseVerificationException("Firebase ID token has expired.");
        }

        long iat = asLong(claims.get("iat"), "iat");
        if (iat > nowSec + DEFAULT_CLOCK_SKEW_SECONDS) {
            throw new FirebaseVerificationException("Firebase ID token issued-at (iat) claim is in the future.");
        }

        if (claims.containsKey("auth_time")) {
            long authTime = asLong(claims.get("auth_time"), "auth_time");
            if (authTime > nowSec + DEFAULT_CLOCK_SKEW_SECONDS) {
                throw new FirebaseVerificationException("Firebase ID token auth_time claim is in the future.");
            }
        }

        String aud = asNonEmptyString(claims.get("aud"));
        if (!projectId.equals(aud)) {
            throw new FirebaseVerificationException("Firebase ID token audience (aud) does not match configured project.");
        }

        String expectedIssuer = ISSUER_PREFIX + projectId;
        String iss = asNonEmptyString(claims.get("iss"));
        if (!expectedIssuer.equals(iss)) {
            throw new FirebaseVerificationException("Firebase ID token issuer (iss) does not match configured project.");
        }

        String sub = asNonEmptyString(claims.get("sub"));
        if (sub == null || sub.length() > 128) {
            throw new FirebaseVerificationException("Firebase ID token subject (sub) is invalid.");
        }

        String email = asNonEmptyString(claims.get("email"));
        if (email == null) {
            throw new FirebaseVerificationException("Firebase ID token does not include an email claim.");
        }

        if (!Boolean.TRUE.equals(claims.get("email_verified"))) {
            throw new FirebaseVerificationException("Firebase administrator email must be verified.");
        }
    }

    private static boolean verifyRs256Signature(PublicKey publicKey, byte[] content, byte[] signatureBytes)
            throws FirebaseVerificationException {
        try {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initVerify(publicKey);
            sig.update(content);
            return sig.verify(signatureBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA256withRSA algorithm unavailable", e);
        } catch (InvalidKeyException | SignatureException e) {
            throw new FirebaseVerificationException("Unable to verify Firebase ID token signature.");
        }
    }

    private static String decodeBase64UrlToUtf8(String encoded, String segmentName) throws FirebaseVerificationException {
        return new String(decodeBase64UrlBytes(encoded, segmentName), StandardCharsets.UTF_8);
    }

    private static byte[] decodeBase64UrlBytes(String encoded, String segmentName) throws FirebaseVerificationException {
        try {
            return Base64.getUrlDecoder().decode(encoded);
        } catch (IllegalArgumentException e) {
            throw new FirebaseVerificationException("Invalid Base64URL encoding in Firebase ID token " + segmentName + ".");
        }
    }

    private static Map<String, Object> parseJsonObject(String json, String segmentName) throws FirebaseVerificationException {
        try {
            return SimpleJsonParser.parseObject(json);
        } catch (JsonParseException e) {
            throw new FirebaseVerificationException("Malformed JSON in Firebase ID token " + segmentName + ".");
        }
    }

    private static String asNonEmptyString(Object value) {
        if (!(value instanceof String)) {
            return null;
        }
        String str = ((String) value).trim();
        return str.isEmpty() ? null : str;
    }

    private static long asLong(Object value, String fieldName) throws FirebaseVerificationException {
        if (!(value instanceof Number)) {
            throw new FirebaseVerificationException("Firebase ID token missing numeric claim: " + fieldName + ".");
        }
        return ((Number) value).longValue();
    }

    /**
     * Parses a PEM-encoded X.509 certificate into a {@link PublicKey}.
     */
    public static PublicKey parseX509PemPublicKey(String pem) throws CertificateException {
        if (pem == null || pem.trim().isEmpty()) {
            throw new CertificateException("Empty X.509 PEM certificate");
        }
        byte[] certBytes = pem.getBytes(StandardCharsets.UTF_8);
        CertificateFactory factory = CertificateFactory.getInstance("X.509");
        X509Certificate certificate = (X509Certificate) factory.generateCertificate(new ByteArrayInputStream(certBytes));
        return certificate.getPublicKey();
    }

    /**
     * Abstraction for supplying Google X.509 signing public keys keyed by {@code kid}.
     */
    @FunctionalInterface
    public interface CertificateProvider {
        Map<String, PublicKey> getPublicKeys(boolean forceRefresh) throws IOException;
    }

    /**
     * Cached HTTP fetcher for Google's Firebase securetoken X.509 public key endpoint.
     */
    public static final class GoogleX509CertificateProvider implements CertificateProvider {

        private static final Pattern MAX_AGE_PATTERN = Pattern.compile("max-age=(\\d+)", Pattern.CASE_INSENSITIVE);
        private static final long DEFAULT_TTL_SECONDS = 3600L;
        private static final long MIN_TTL_SECONDS = 60L;

        private final String certsUrl;
        private final HttpClient httpClient;
        private volatile Map<String, PublicKey> cachedKeys = Collections.emptyMap();
        private volatile long cacheExpiresAtEpochSec = 0L;

        public GoogleX509CertificateProvider(String certsUrl) {
            this.certsUrl = Objects.requireNonNull(certsUrl, "certsUrl must not be null");
            this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        }

        @Override
        public synchronized Map<String, PublicKey> getPublicKeys(boolean forceRefresh) throws IOException {
            long now = Instant.now().getEpochSecond();
            if (!forceRefresh && !cachedKeys.isEmpty() && now < cacheExpiresAtEpochSec) {
                return cachedKeys;
            }

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(certsUrl))
                .timeout(Duration.ofSeconds(8))
                .GET()
                .build();

            HttpResponse<String> response;
            try {
                response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while fetching Firebase public certificates", e);
            }

            if (response.statusCode() != 200) {
                throw new IOException("Failed to fetch Firebase public certificates: HTTP " + response.statusCode());
            }

            Map<String, Object> rawMap;
            try {
                rawMap = SimpleJsonParser.parseObject(response.body());
            } catch (JsonParseException e) {
                throw new IOException("Invalid JSON returned by Firebase certificate endpoint", e);
            }

            Map<String, PublicKey> parsed = new HashMap<>();
            for (Map.Entry<String, Object> entry : rawMap.entrySet()) {
                if (entry.getValue() instanceof String) {
                    try {
                        parsed.put(entry.getKey(), parseX509PemPublicKey((String) entry.getValue()));
                    } catch (CertificateException e) {
                        throw new IOException("Invalid X.509 certificate for key id " + entry.getKey(), e);
                    }
                }
            }

            if (parsed.isEmpty()) {
                throw new IOException("No valid X.509 certificates returned by Firebase certificate endpoint");
            }

            long ttl = parseMaxAgeSeconds(response.headers().firstValue("cache-control").orElse(""));
            this.cachedKeys = Collections.unmodifiableMap(parsed);
            this.cacheExpiresAtEpochSec = now + ttl;
            return this.cachedKeys;
        }

        private static long parseMaxAgeSeconds(String cacheControl) {
            if (cacheControl != null) {
                Matcher matcher = MAX_AGE_PATTERN.matcher(cacheControl);
                if (matcher.find()) {
                    try {
                        return Math.max(MIN_TTL_SECONDS, Long.parseLong(matcher.group(1)));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            return DEFAULT_TTL_SECONDS;
        }
    }

    /**
     * Verified Firebase ID token payload attributes.
     */
    public static final class VerifiedFirebaseToken {
        private final String uid;
        private final String email;
        private final boolean emailVerified;
        private final String name;
        private final long issuedAt;
        private final long expiresAt;

        public VerifiedFirebaseToken(String uid, String email, boolean emailVerified, String name, long issuedAt, long expiresAt) {
            this.uid = uid;
            this.email = email;
            this.emailVerified = emailVerified;
            this.name = name;
            this.issuedAt = issuedAt;
            this.expiresAt = expiresAt;
        }

        public String getUid() {
            return uid;
        }

        public String getEmail() {
            return email;
        }

        public boolean isEmailVerified() {
            return emailVerified;
        }

        public String getName() {
            return name;
        }

        public long getIssuedAt() {
            return issuedAt;
        }

        public long getExpiresAt() {
            return expiresAt;
        }
    }

    /**
     * Exception thrown when a Firebase ID token fails validation.
     */
    public static final class FirebaseVerificationException extends Exception {
        public FirebaseVerificationException(String message) {
            super(message);
        }
    }
}
