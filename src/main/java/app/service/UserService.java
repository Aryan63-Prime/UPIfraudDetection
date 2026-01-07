package app.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * User authentication and registration backed by PostgreSQL.
 */
public class UserService {

    private final DatabaseService databaseService;
    private final PasswordService passwordService;

    public UserService(DatabaseService databaseService) {
        this.databaseService = databaseService;
        this.passwordService = new PasswordService();
    }

    /**
     * Initializes database schema and ensures a default admin account exists.
     *
     * @throws SQLException if database operations fail
     */
    public void initialize() throws SQLException {
        databaseService.initializeSchema();
        ensureDefaultAdmin();
    }

    /**
     * Registers a new user.
     *
     * @param username desired username
     * @param plainPassword plain-text password
     * @throws SQLException if DB write fails
     * @throws IllegalArgumentException for invalid input
     */
    public void register(String username, String plainPassword) throws SQLException {
        validateUsername(username);
        if (plainPassword == null || plainPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }

        String hash = passwordService.hash(plainPassword);

        try (Connection connection = databaseService.getConnection();
             PreparedStatement ps = connection.prepareStatement(
                 "INSERT INTO app_users (username, password_hash) VALUES (?, ?)")) {
            ps.setString(1, username.trim().toLowerCase());
            ps.setString(2, hash);
            ps.executeUpdate();
        }
    }

    /**
     * Authenticates a user.
     *
     * @param username username
     * @param plainPassword password
     * @return true if valid
     * @throws SQLException if DB read fails
     */
    public boolean authenticate(String username, String plainPassword) throws SQLException {
        if (username == null || plainPassword == null) {
            return false;
        }

        String normalized = username.trim().toLowerCase();
        String hash = null;

        try (Connection connection = databaseService.getConnection();
             PreparedStatement ps = connection.prepareStatement(
                 "SELECT password_hash FROM app_users WHERE username = ?")) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    hash = rs.getString("password_hash");
                }
            }
        }

        return passwordService.verify(plainPassword, hash);
    }

    private void ensureDefaultAdmin() throws SQLException {
        if (hasAnyUsers()) {
            return;
        }

        // Default credentials for first-time setup.
        // User should change them after first login.
        register("admin", "admin123");
        System.out.println("Created default admin user (username: admin, password: admin123)");
    }

    private boolean hasAnyUsers() throws SQLException {
        try (Connection connection = databaseService.getConnection();
             PreparedStatement ps = connection.prepareStatement(
                 "SELECT 1 FROM app_users LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }

    private static void validateUsername(String username) {
        if (username == null) {
            throw new IllegalArgumentException("Username is required");
        }
        String u = username.trim();
        if (u.length() < 3 || u.length() > 64) {
            throw new IllegalArgumentException("Username must be 3-64 characters");
        }
        if (!u.matches("[a-zA-Z0-9._-]+")) {
            throw new IllegalArgumentException("Username may contain letters, numbers, dot, underscore, dash");
        }
    }
}
