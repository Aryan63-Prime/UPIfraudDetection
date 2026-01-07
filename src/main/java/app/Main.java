package app;

import app.controller.LoginController;
import app.service.DatabaseService;
import app.service.SessionContext;
import app.service.UserService;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;

/**
 * Main entry point for the Fraud Detection System.
 * This application combines rule-based detection with machine learning
 * to identify potentially fraudulent transactions in real-time.
 */
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // Initialize DB + auth
            DatabaseService databaseService = new DatabaseService();
            UserService userService = new UserService(databaseService);
            userService.initialize();

            boolean authenticated = showLoginDialog(primaryStage, userService);
            if (!authenticated) {
                System.exit(0);
                return;
            }

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, 1200, 700);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            String username = SessionContext.getCurrentUsername();
            String titleUser = (username == null || username.isBlank()) ? "" : (" - " + username);
            primaryStage.setTitle("Fraud Detection System - Real-time Transaction Monitor" + titleUser);
            primaryStage.setScene(scene);
            primaryStage.show();

        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            e.printStackTrace();
        } catch (IOException e) {
            System.err.println("Error loading FXML: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private boolean showLoginDialog(Stage owner, UserService userService) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
        Parent root = loader.load();

        LoginController controller = loader.getController();
        controller.setUserService(userService);

        Stage loginStage = new Stage();
        loginStage.initOwner(owner);
        loginStage.initModality(Modality.APPLICATION_MODAL);
        loginStage.setTitle("Login");

        Scene scene = new Scene(root, 420, 260);
        scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
        loginStage.setScene(scene);

        // If user closes the window without logging in, treat as exit.
        loginStage.setOnCloseRequest(evt -> {
            if (SessionContext.getCurrentUsername() == null) {
                System.exit(0);
            }
        });

        loginStage.showAndWait();
        return SessionContext.getCurrentUsername() != null;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
