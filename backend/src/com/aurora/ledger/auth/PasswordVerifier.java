package com.aurora.ledger.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Authoritative password verification service for AURORA LEDGER.
 *
 * <p>Hashing Specification (verified against database seed assets and live instance):
 * <ul>
 *   <li>Algorithm: SHA-256 (256-bit cryptographic digest)</li>
 *   <li>Concatenation order: {@code password + saltHex} (UTF-8 bytes of password followed by UTF-8 bytes of salt)</li>
 *   <li>Output encoding: Lowercase hexadecimal (64 characters)</li>
 *   <li>Comparison: Constant-time byte array comparison via {@link MessageDigest#isEqual(byte[], byte[])}</li>
 * </ul>
 *
 * <p><b>Security Note & Migration Recommendation:</b> Single-iteration SHA-256 with salt is vulnerable to
 * high-speed GPU dictionary attacks. In enterprise production, migration to PBKDF2WithHmacSHA256 (minimum
 * 600,000 iterations), Argon2id, or BCrypt is strongly recommended. The current format is preserved to maintain
 * strict binary compatibility with existing database seeds and test personas.
 */
public final class PasswordVerifier {

    private static final String HASH_ALGORITHM = "SHA-256";

    private PasswordVerifier() {
    }

    /**
     * Verifies a raw plaintext password against a stored SHA-256 hash and salt.
     *
     * @param rawPassword the raw password supplied by the user
     * @param expectedHash the stored hex hash from {@code APP_USERS.PASSWORD_HASH}
     * @param saltHex the stored hex salt from {@code APP_USERS.PASSWORD_SALT}
     * @return {@code true} if the computed hash matches the expected hash using constant-time comparison
     */
    public static boolean verifyPassword(String rawPassword, String expectedHash, String saltHex) {
        if (rawPassword == null || expectedHash == null) {
            return false;
        }

        String computedHash = hashPassword(rawPassword, saltHex);
        if (computedHash == null) {
            return false;
        }

        byte[] expectedBytes = expectedHash.trim().toLowerCase().getBytes(StandardCharsets.UTF_8);
        byte[] computedBytes = computedHash.getBytes(StandardCharsets.UTF_8);

        return MessageDigest.isEqual(expectedBytes, computedBytes);
    }

    /**
     * Computes the lowercase hex SHA-256 hash for a given password and salt.
     *
     * @param rawPassword raw password string
     * @param saltHex hex salt string (if null, treated as empty string)
     * @return 64-character lowercase hex digest, or null on digest failure
     */
    public static String hashPassword(String rawPassword, String saltHex) {
        if (rawPassword == null) {
            return null;
        }
        String safeSalt = saltHex != null ? saltHex.trim() : "";
        String input = rawPassword + safeSalt;

        try {
            MessageDigest md = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] digestBytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(digestBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available in current JVM", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
