package app.service;

/**
 * Simple in-memory session context for the currently logged-in user.
 */
public final class SessionContext {

    private static volatile String currentUsername;

    private SessionContext() {
    }

    /**
     * Gets the username for the current session.
     *
     * @return username or null if not authenticated
     */
    public static String getCurrentUsername() {
        return currentUsername;
    }

    /**
     * Sets the username for the current session.
     *
     * @param username authenticated username
     */
    public static void setCurrentUsername(String username) {
        currentUsername = username;
    }
}
