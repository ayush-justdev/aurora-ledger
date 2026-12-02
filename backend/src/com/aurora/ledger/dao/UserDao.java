package com.aurora.ledger.dao;

import com.aurora.ledger.db.ConnectionFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for identity and user credentials in {@code APP_USERS}.
 *
 * <p>Operational & Security Policies:
 * <ul>
 *   <li>Strictly read-only operations for Milestone B2 to preserve database integrity.</li>
 *   <li>Parameterized SQL queries exclusively to eliminate SQL injection vulnerabilities.</li>
 *   <li>Proper connection lifecycle management via try-with-resources.</li>
 *   <li>Case-insensitive email lookups via {@code LOWER(EMAIL) = LOWER(?)}.</li>
 * </ul>
 */
public class UserDao {

    private static final String SELECT_BY_EMAIL_SQL =
        "SELECT USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS "
        + "FROM APP_USERS "
        + "WHERE LOWER(EMAIL) = LOWER(?)";

    private static final String SELECT_BY_ID_SQL =
        "SELECT USER_ID, FULL_NAME, EMAIL, USER_ROLE, PASSWORD_HASH, PASSWORD_SALT, ACCOUNT_STATUS "
        + "FROM APP_USERS "
        + "WHERE USER_ID = ?";

    private final ConnectionFactory connectionFactory;

    public UserDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory, "ConnectionFactory must not be null");
    }

    /**
     * Finds a user record by email address (case-insensitive).
     *
     * @param email user email
     * @return Optional containing UserRecord if found, empty otherwise
     * @throws SQLException on database connectivity or query execution failure
     */
    public Optional<UserRecord> findByEmail(String email) throws SQLException {
        if (email == null || email.trim().isEmpty()) {
            return Optional.empty();
        }

        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_EMAIL_SQL)) {

            stmt.setString(1, email.trim());
            stmt.setQueryTimeout(3);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Finds a user record by primary key ID.
     *
     * @param userId user identifier
     * @return Optional containing UserRecord if found, empty otherwise
     * @throws SQLException on database connectivity or query execution failure
     */
    public Optional<UserRecord> findById(long userId) throws SQLException {
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID_SQL)) {

            stmt.setLong(1, userId);
            stmt.setQueryTimeout(3);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }

        return Optional.empty();
    }

    private UserRecord mapRow(ResultSet rs) throws SQLException {
        long userId = rs.getLong("USER_ID");
        String fullName = rs.getString("FULL_NAME");
        String email = rs.getString("EMAIL");
        String userRole = rs.getString("USER_ROLE");
        String passwordHash = rs.getString("PASSWORD_HASH");
        String passwordSalt = rs.getString("PASSWORD_SALT");
        String accountStatus = rs.getString("ACCOUNT_STATUS");

        return new UserRecord(userId, fullName, email, userRole, passwordHash, passwordSalt, accountStatus);
    }

    /**
     * Immutable user record loaded from {@code APP_USERS}.
     */
    public static final class UserRecord {
        private final long userId;
        private final String fullName;
        private final String email;
        private final String userRole;
        private final String passwordHash;
        private final String passwordSalt;
        private final String accountStatus;

        public UserRecord(long userId, String fullName, String email, String userRole,
                          String passwordHash, String passwordSalt, String accountStatus) {
            this.userId = userId;
            this.fullName = fullName != null ? fullName.trim() : "";
            this.email = email != null ? email.trim() : "";
            this.userRole = userRole != null ? userRole.trim().toUpperCase() : "USER";
            this.passwordHash = passwordHash != null ? passwordHash.trim() : "";
            this.passwordSalt = passwordSalt != null ? passwordSalt.trim() : "";
            this.accountStatus = accountStatus != null ? accountStatus.trim().toUpperCase() : "ACTIVE";
        }

        public long getUserId() {
            return userId;
        }

        public String getFullName() {
            return fullName;
        }

        public String getEmail() {
            return email;
        }

        public String getUserRole() {
            return userRole;
        }

        public String getPasswordHash() {
            return passwordHash;
        }

        public String getPasswordSalt() {
            return passwordSalt;
        }

        public String getAccountStatus() {
            return accountStatus;
        }

        public boolean isActive() {
            return "ACTIVE".equalsIgnoreCase(accountStatus);
        }

        public boolean isAdmin() {
            return "ADMIN".equalsIgnoreCase(userRole);
        }

        @Override
        public String toString() {
            return "UserRecord[userId=" + userId + ", email=" + email + ", role=" + userRole + ", status=" + accountStatus + "]";
        }
    }
}
