package com.aurora.ledger.auth;

import java.util.Objects;

/**
 * Immutable authenticated identity representing the caller principal.
 * Established exclusively through server-side verified sessions.
 */
public final class AuthPrincipal {

    private final long userId;
    private final String email;
    private final String fullName;
    private final String role;
    private final String authProvider;

    public AuthPrincipal(long userId, String email, String fullName, String role) {
        this(userId, email, fullName, role, "LOCAL");
    }

    public AuthPrincipal(long userId, String email, String fullName, String role, String authProvider) {
        this.userId = userId;
        this.email = email != null ? email.trim() : "";
        this.fullName = fullName != null ? fullName.trim() : "";
        this.role = role != null ? role.trim().toUpperCase() : "USER";
        this.authProvider = (authProvider != null && !authProvider.trim().isEmpty())
            ? authProvider.trim().toUpperCase()
            : "LOCAL";
    }

    public long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    public String getAuthProvider() {
        return authProvider;
    }

    public boolean isFirebaseAuthenticated() {
        return "FIREBASE".equalsIgnoreCase(authProvider);
    }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }

    public boolean isUser() {
        return "USER".equalsIgnoreCase(role);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AuthPrincipal that = (AuthPrincipal) o;
        return userId == that.userId &&
            Objects.equals(email, that.email) &&
            Objects.equals(role, that.role);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, email, role);
    }

    @Override
    public String toString() {
        return "AuthPrincipal[userId=" + userId + ", email=" + email + ", role=" + role + "]";
    }
}
