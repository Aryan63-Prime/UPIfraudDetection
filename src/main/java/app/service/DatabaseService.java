package app.service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * PostgreSQL database service for the desktop application.
 * Creates required tables on startup.
 */
public class DatabaseService {

    private final String jdbcUrl;
    private final String dbUser;
    private final String dbPassword;

    public DatabaseService() {
        this.jdbcUrl = getEnvOrDefault("FRAUD_DB_URL", "jdbc:postgresql://localhost:5432/fraud_detection");
        this.dbUser = getEnvOrDefault("FRAUD_DB_USER", "postgres");
        this.dbPassword = getEnvOrDefault("FRAUD_DB_PASSWORD", "postgres");
    }

    /**
     * Opens a new JDBC connection.
     *
     * @return connection
     * @throws SQLException if connection fails
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, dbUser, dbPassword);
    }

    /**
     * Initializes database schema.
     */
    public void initializeSchema() throws SQLException {
        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                "CREATE TABLE IF NOT EXISTS app_users (" +
                    "id BIGSERIAL PRIMARY KEY," +
                    "username VARCHAR(64) UNIQUE NOT NULL," +
                    "password_hash TEXT NOT NULL," +
                    "created_at TIMESTAMP NOT NULL DEFAULT NOW()" +
                ")"
            );
        }
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    private static String getEnvOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}
