package app.controller;

import app.service.SessionContext;
import app.service.UserService;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.SQLException;

/**
 * Controller for basic username/password authentication.
 */
public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label messageLabel;

    private UserService userService;

    @FXML
    private void initialize() {
        setMessage(null);

        if (usernameField != null) {
            usernameField.textProperty().addListener((obs, oldValue, newValue) -> setMessage(null));
        }
        if (passwordField != null) {
            passwordField.textProperty().addListener((obs, oldValue, newValue) -> setMessage(null));
        }
    }

    /**
     * Sets the user service dependency.
     *
     * @param userService service for authentication/registration
     */
    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    @FXML
    private void onLogin() {
        if (userService == null) {
            setMessage("Authentication service not available");
            return;
        }

        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            setMessage("Enter username and password");
            return;
        }

        try {
            boolean ok = userService.authenticate(username, password);
            if (ok) {
                SessionContext.setCurrentUsername(username.trim().toLowerCase());
                closeWindow();
            } else {
                setMessage("Invalid username or password");
            }
        } catch (SQLException e) {
            setMessage("Database error: " + e.getMessage());
        }
    }

    @FXML
    private void onRegister() {
        if (userService == null) {
            setMessage("Authentication service not available");
            return;
        }

        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            setMessage("Enter username and password");
            return;
        }

        try {
            userService.register(username, password);
            setMessage("Account created. You can login now.");
        } catch (IllegalArgumentException e) {
            setMessage(e.getMessage());
        } catch (SQLException e) {
            setMessage("Registration failed: " + e.getMessage());
        }
    }

    @FXML
    private void onExit() {
        System.exit(0);
    }

    private void closeWindow() {
        Stage stage = (Stage) usernameField.getScene().getWindow();
        stage.close();
    }

    private void setMessage(String msg) {
        String text = msg == null ? "" : msg.trim();
        boolean hasMessage = !text.isBlank();

        messageLabel.setText(text);
        messageLabel.setVisible(hasMessage);
        messageLabel.setManaged(hasMessage);
    }
}
