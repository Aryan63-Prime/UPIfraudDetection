package app.controller;

import app.model.Transaction;
import app.service.CsvLoader;
import app.service.ModelService;
import app.ml.RuleBasedDetector;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Main controller for the Fraud Detection application UI.
 * Handles user interactions and coordinates between UI and business logic.
 */
public class MainController {
    
    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, String> colId;
    @FXML private TableColumn<Transaction, LocalDateTime> colTimestamp;
    @FXML private TableColumn<Transaction, Double> colAmount;
    @FXML private TableColumn<Transaction, String> colSenderUpi;
    @FXML private TableColumn<Transaction, String> colRecipientUpi;
    @FXML private TableColumn<Transaction, String> colPaymentApp;
    @FXML private TableColumn<Transaction, String> colTransactionType;
    @FXML private TableColumn<Transaction, String> colCity;
    @FXML private TableColumn<Transaction, String> colSimSwap;
    @FXML private TableColumn<Transaction, Integer> colVelocity;
    @FXML private TableColumn<Transaction, Integer> colLabel;
    @FXML private TableColumn<Transaction, String> colPrediction;
    
    @FXML private TextArea metricsArea;
    @FXML private Button btnLoadCsv;
    @FXML private Button btnTrainModel;
    @FXML private Button btnEvaluate;
    @FXML private Button btnPredict;
    @FXML private Button btnRefresh;
    @FXML private ToggleButton btnDarkMode;
    @FXML private Label statusLabel;
    @FXML private ProgressBar progressBar;
    
    private ObservableList<Transaction> transactions;
    private ModelService modelService;
    private Map<String, List<Transaction>> recentTransactionsByUpi;
    private boolean isDarkMode = false;
    
    /**
     * Initializes the controller after FXML loading
     */
    @FXML
    public void initialize() {
        transactions = FXCollections.observableArrayList();
        modelService = new ModelService();
        recentTransactionsByUpi = new HashMap<>();
        
        setupTableColumns();
        transactionTable.setItems(transactions);
        
        progressBar.setVisible(false);
        updateStatus("Ready. Load a CSV file to begin.");
        
        // Check if ML service is available
        checkMlServiceStatus();
    }
    
    /**
     * Sets up the table columns with proper cell value factories for UPI transactions
     */
    private void setupTableColumns() {
        colId.setCellValueFactory(new PropertyValueFactory<>("transactionId"));
        colTimestamp.setCellValueFactory(new PropertyValueFactory<>("timestamp"));
        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colSenderUpi.setCellValueFactory(new PropertyValueFactory<>("senderUpiId"));
        colRecipientUpi.setCellValueFactory(new PropertyValueFactory<>("recipientUpiId"));
        colPaymentApp.setCellValueFactory(new PropertyValueFactory<>("paymentApp"));
        colTransactionType.setCellValueFactory(new PropertyValueFactory<>("transactionType"));
        colCity.setCellValueFactory(new PropertyValueFactory<>("city"));
        colSimSwap.setCellValueFactory(new PropertyValueFactory<>("simSwapRecent"));
        colVelocity.setCellValueFactory(new PropertyValueFactory<>("transactionsLastHour"));
        colLabel.setCellValueFactory(new PropertyValueFactory<>("label"));
        colPrediction.setCellValueFactory(new PropertyValueFactory<>("predictionResult"));
        
        // Format amount column with Indian Rupee symbol
        colAmount.setCellFactory(col -> new TableCell<Transaction, Double>() {
            @Override
            protected void updateItem(Double amount, boolean empty) {
                super.updateItem(amount, empty);
                if (empty || amount == null) {
                    setText(null);
                } else {
                    setText(String.format("₹%.2f", amount));
                }
            }
        });
        
        // Color code the label column
        colLabel.setCellFactory(col -> new TableCell<Transaction, Integer>() {
            @Override
            protected void updateItem(Integer label, boolean empty) {
                super.updateItem(label, empty);
                if (empty || label == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(label == 1 ? "FRAUD" : "LEGIT");
                    setStyle(label == 1 ? "-fx-text-fill: red; -fx-font-weight: bold;" 
                                        : "-fx-text-fill: green;");
                }
            }
        });
    }
    
    /**
     * Handles the Load CSV button click
     */
    @FXML
    private void onLoadCsv() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Transaction CSV File");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        
        // Try to set initial directory to data folder
        File dataDir = new File("data");
        if (dataDir.exists() && dataDir.isDirectory()) {
            fileChooser.setInitialDirectory(dataDir);
        }
        
        File selectedFile = fileChooser.showOpenDialog(btnLoadCsv.getScene().getWindow());
        
        if (selectedFile != null) {
            loadCsvFile(selectedFile.getAbsolutePath());
        }
    }
    
    /**
     * Loads transactions from a CSV file
     */
    private void loadCsvFile(String path) {
        updateStatus("Loading CSV file...");
        progressBar.setVisible(true);
        
        // Run in background thread
        new Thread(() -> {
            try {
                List<Transaction> loaded = CsvLoader.loadTransactionsFromCsv(path);
                
                Platform.runLater(() -> {
                    transactions.clear();
                    transactions.addAll(loaded);
                    recentTransactionsByUpi.clear();
                    
                    updateStatus(String.format("Loaded %d transactions from %s", 
                        loaded.size(), new File(path).getName()));
                    
                    metricsArea.setText(String.format(
                        "Dataset Summary:\n" +
                        "Total Transactions: %d\n" +
                        "Fraud Cases: %d (%.1f%%)\n" +
                        "Legitimate: %d (%.1f%%)\n",
                        loaded.size(),
                        countFraud(loaded),
                        (countFraud(loaded) * 100.0 / loaded.size()),
                        loaded.size() - countFraud(loaded),
                        ((loaded.size() - countFraud(loaded)) * 100.0 / loaded.size())
                    ));
                    
                    progressBar.setVisible(false);
                });
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showError("CSV Loading Error", "Failed to load CSV file", e.getMessage());
                    progressBar.setVisible(false);
                    updateStatus("Error loading CSV file");
                });
            }
        }).start();
    }
    
    /**
     * Handles the Train Model button click
     */
    @FXML
    private void onTrainModel() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Training Data CSV");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        
        File dataDir = new File("data");
        if (dataDir.exists()) {
            fileChooser.setInitialDirectory(dataDir);
        }
        
        File selectedFile = fileChooser.showOpenDialog(btnTrainModel.getScene().getWindow());
        
        if (selectedFile != null) {
            trainModel(selectedFile.getAbsolutePath());
        }
    }
    
    /**
     * Trains the ML model with the specified CSV file
     */
    private void trainModel(String csvPath) {
        updateStatus("Training model... This may take a minute.");
        progressBar.setVisible(true);
        btnTrainModel.setDisable(true);
        
        new Thread(() -> {
            try {
                Map<String, Object> result = modelService.train(csvPath);
                
                Platform.runLater(() -> {
                    String metrics = formatMetrics(result);
                    metricsArea.setText("Training Complete!\n\n" + metrics);
                    updateStatus("Model training completed successfully");
                    progressBar.setVisible(false);
                    btnTrainModel.setDisable(false);
                    
                    showInfo("Training Complete", 
                        "Model trained successfully!", metrics);
                });
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showError("Training Error", 
                        "Failed to train model", e.getMessage());
                    updateStatus("Model training failed");
                    progressBar.setVisible(false);
                    btnTrainModel.setDisable(false);
                });
            }
        }).start();
    }
    
    /**
     * Handles the Evaluate button click
     */
    @FXML
    private void onEvaluate() {
        updateStatus("Fetching model metrics...");
        progressBar.setVisible(true);
        
        new Thread(() -> {
            try {
                Map<String, Object> metrics = modelService.getMetrics();
                
                Platform.runLater(() -> {
                    String formatted = formatMetrics(metrics);
                    metricsArea.setText("Current Model Metrics:\n\n" + formatted);
                    updateStatus("Metrics retrieved successfully");
                    progressBar.setVisible(false);
                });
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showError("Evaluation Error", 
                        "Failed to get metrics", e.getMessage());
                    updateStatus("Failed to retrieve metrics");
                    progressBar.setVisible(false);
                });
            }
        }).start();
    }
    
    /**
     * Handles the Predict Selected button click
     */
    @FXML
    private void onPredictSelected() {
        Transaction selected = transactionTable.getSelectionModel().getSelectedItem();
        
        if (selected == null) {
            showWarning("No Selection", "Please select a transaction to predict");
            return;
        }
        
        predictTransaction(selected);
    }
    
    /**
     * Runs prediction on a single transaction
     */
    private void predictTransaction(Transaction transaction) {
        updateStatus("Running prediction...");
        progressBar.setVisible(true);
        
        new Thread(() -> {
            try {
                // First check rule-based detector
                RuleBasedDetector.Result ruleResult = RuleBasedDetector.check(
                    transaction, recentTransactionsByUpi);
                
                // Prepare features for ML model (UPI-specific)
                Map<String, Object> features = new HashMap<>();
                features.put("amount", transaction.getAmount());
                features.put("transaction_type", transaction.getTransactionType());
                features.put("merchant_category", transaction.getMerchantCategory());
                features.put("payment_app", transaction.getPaymentApp());
                features.put("device_trust_score", transaction.getDeviceTrustScore());
                features.put("user_age", transaction.getUserAge());
                features.put("city", transaction.getCity());
                features.put("sim_swap_recent", transaction.isSimSwapRecent() ? 1 : 0);
                features.put("account_age_days", transaction.getAccountAgeDays());
                features.put("transaction_hour", transaction.getTransactionHour());
                features.put("transactions_last_hour", transaction.getTransactionsLastHour());
                
                // Get ML prediction
                Map<String, Object> mlResult = modelService.predict(features);
                
                Platform.runLater(() -> {
                    int mlLabel = ((Number) mlResult.get("label")).intValue();
                    double mlProb = ((Number) mlResult.get("probability")).doubleValue();
                    
                    transaction.setFraudProbability(mlProb);
                    
                    String finalDecision;
                    if (ruleResult.isSuspicious()) {
                        finalDecision = String.format("FRAUD (Rule %d: %s)", 
                            ruleResult.getRuleTriggered(), ruleResult.getReason());
                    } else if (mlLabel == 1) {
                        finalDecision = String.format("FRAUD (ML: %.1f%%)", mlProb * 100);
                    } else {
                        finalDecision = String.format("LEGIT (ML: %.1f%% legit)", 
                            (1 - mlProb) * 100);
                    }
                    
                    transaction.setPredictionResult(finalDecision);
                    transactionTable.refresh();
                    
                    updateStatus("Prediction complete");
                    progressBar.setVisible(false);
                    
                    showPredictionDialog(transaction, ruleResult, mlLabel, mlProb);
                });
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showError("Prediction Error", 
                        "Failed to run prediction", e.getMessage());
                    updateStatus("Prediction failed");
                    progressBar.setVisible(false);
                });
            }
        }).start();
    }
    
    /**
     * Shows detailed prediction results in a dialog (UPI transaction)
     */
    private void showPredictionDialog(Transaction t, RuleBasedDetector.Result ruleResult,
                                      int mlLabel, double mlProb) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Prediction Results");
        alert.setHeaderText("Transaction: " + t.getTransactionId());
        
        String content = String.format(
            "Amount: ₹%.2f\n" +
            "Sender UPI: %s\n" +
            "Recipient UPI: %s\n" +
            "Payment App: %s\n" +
            "Transaction Type: %s\n" +
            "City: %s\n" +
            "SIM Swap Recent: %s\n" +
            "Velocity (last hour): %d\n\n" +
            "=== Rule-Based Detection ===\n" +
            "Result: %s\n" +
            "%s\n\n" +
            "=== ML Model Prediction ===\n" +
            "Prediction: %s\n" +
            "Fraud Probability: %.1f%%\n\n" +
            "=== Actual Label ===\n" +
            "%s",
            t.getAmount(),
            t.getSenderUpiId(),
            t.getRecipientUpiId(),
            t.getPaymentApp(),
            t.getTransactionType(),
            t.getCity(),
            t.getSimSwapRecent(),
            t.getTransactionsLastHour(),
            ruleResult.isSuspicious() ? "SUSPICIOUS" : "LEGITIMATE",
            ruleResult.getReason(),
            mlLabel == 1 ? "FRAUD" : "LEGITIMATE",
            mlProb * 100,
            t.getLabel() == 1 ? "FRAUD" : "LEGITIMATE"
        );
        
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    /**
     * Formats metrics map into readable text
     */
    private String formatMetrics(Map<String, Object> metrics) {
        StringBuilder sb = new StringBuilder();
        
        if (metrics.containsKey("accuracy")) {
            sb.append(String.format("Accuracy: %.2f%%\n", 
                ((Number) metrics.get("accuracy")).doubleValue() * 100));
        }
        if (metrics.containsKey("precision")) {
            sb.append(String.format("Precision: %.2f%%\n", 
                ((Number) metrics.get("precision")).doubleValue() * 100));
        }
        if (metrics.containsKey("recall")) {
            sb.append(String.format("Recall: %.2f%%\n", 
                ((Number) metrics.get("recall")).doubleValue() * 100));
        }
        if (metrics.containsKey("auc")) {
            sb.append(String.format("AUC: %.3f\n", 
                ((Number) metrics.get("auc")).doubleValue()));
        }
        if (metrics.containsKey("pr_auc")) {
            sb.append(String.format("PR-AUC: %.3f\n", 
                ((Number) metrics.get("pr_auc")).doubleValue()));
        }
        
        return sb.toString();
    }
    
    /**
     * Counts fraud transactions in a list
     */
    private long countFraud(List<Transaction> list) {
        return list.stream().filter(t -> t.getLabel() == 1).count();
    }
    
    /**
     * Updates the status label
     */
    private void updateStatus(String message) {
        statusLabel.setText(message);
    }
    
    /**
     * Checks if ML service is available and updates UI accordingly
     */
    /**
     * Checks if ML service is available and updates status
     */
    private void checkMlServiceStatus() {
        new Thread(() -> {
            boolean available = modelService.isServiceAvailable();
            Platform.runLater(() -> {
                if (!available) {
                    metricsArea.setText(
                        "ML Service Not Available\n\n" +
                        "Please start the Python Flask service:\n" +
                        "1. Navigate to the project directory\n" +
                        "2. Run: python app_lightgbm.py\n" +
                        "3. Wait for service to start on port 5000\n" +
                        "4. Click 'Reconnect ML' button to retry\n"
                    );
                } else {
                    metricsArea.setText(
                        "ML Service Connected\n\n" +
                        "Ready to train models and make predictions.\n"
                    );
                }
            });
        }).start();
    }
    
    /**
     * Handles the Reconnect ML button click
     * Attempts to reconnect to the Python ML service
     */
    @FXML
    private void onRefreshConnection() {
        updateStatus("Checking ML service connection...");
        progressBar.setVisible(true);
        
        new Thread(() -> {
            try {
                boolean available = modelService.isServiceAvailable();
                
                Platform.runLater(() -> {
                    progressBar.setVisible(false);
                    
                    if (available) {
                        metricsArea.setText(
                            "ML Service Connected Successfully!\n\n" +
                            "Service Status: Online\n" +
                            "Endpoint: http://127.0.0.1:5000\n\n" +
                            "You can now:\n" +
                            "- Train new models\n" +
                            "- View metrics\n" +
                            "- Make predictions\n"
                        );
                        updateStatus("ML service connected successfully");
                        showInfo("Connection Successful", "ML Service Online",
                            "Successfully connected to ML service on port 5000.");
                    } else {
                        metricsArea.setText(
                            "Connection Failed\n\n" +
                            "Could not connect to ML service.\n\n" +
                            "Troubleshooting steps:\n" +
                            "1. Check if Python server is running\n" +
                            "2. Verify port 5000 is not blocked\n" +
                            "3. Start service: python app_lightgbm.py\n" +
                            "4. Try reconnecting again\n"
                        );
                        updateStatus("ML service unavailable");
                        showError("Connection Failed", "ML Service Unavailable",
                            "Unable to connect to ML service on port 5000.\n\n" +
                            "Please ensure the Python Flask service is running.\n" +
                            "Run: python app_lightgbm.py");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    progressBar.setVisible(false);
                    updateStatus("Error checking ML service: " + e.getMessage());
                    showError("Connection Error", "Error Checking Service",
                        "Error while checking ML service: " + e.getMessage());
                });
            }
        }).start();
    }
    
    // Dialog helper methods
    
    private void showError(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    private void showWarning(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    private void showInfo(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    /**
     * Toggles between light and dark mode
     */
    @FXML
    private void onToggleDarkMode() {
        isDarkMode = !isDarkMode;
        
        if (isDarkMode) {
            btnDarkMode.setText("Light Mode");
            transactionTable.getScene().getRoot().getStylesheets().clear();
            transactionTable.getScene().getRoot().getStylesheets().add(
                getClass().getResource("/css/styles-dark.css").toExternalForm()
            );
            updateStatus("Dark mode enabled");
        } else {
            btnDarkMode.setText("Dark Mode");
            transactionTable.getScene().getRoot().getStylesheets().clear();
            transactionTable.getScene().getRoot().getStylesheets().add(
                getClass().getResource("/css/styles.css").toExternalForm()
            );
            updateStatus("Light mode enabled");
        }
    }
}
