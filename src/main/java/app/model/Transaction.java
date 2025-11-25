package app.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents an Indian UPI transaction with all relevant features
 * for fraud detection analysis in digital payments.
 */
public class Transaction {
    
    // UPI-specific fields
    private String transactionId;
    private LocalDateTime timestamp;
    private String senderUpiId;
    private String recipientUpiId;
    private double amount;
    private String transactionType;  // P2P, P2M, Bill_Payment, Mobile_Recharge, Merchant_Payment
    private String merchantCategory;
    private String paymentApp;  // PhonePe, GooglePay, Paytm, etc.
    private double deviceTrustScore;
    private int userAge;
    private int accountAgeDays;
    private boolean simSwapRecent;
    private String city;
    private int transactionHour;
    private int transactionsLastHour;
    private int label; // 0 = legitimate, 1 = fraud
    
    // For displaying prediction results
    private String predictionResult;
    private Double fraudProbability;
    
    private static final DateTimeFormatter FORMATTER = 
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    /**
     * Default constructor
     */
    public Transaction() {
        this.predictionResult = "Not Analyzed";
        this.fraudProbability = null;
    }
    
    /**
     * Full constructor for creating UPI transactions programmatically
     */
    public Transaction(String transactionId, LocalDateTime timestamp, String senderUpiId,
                      String recipientUpiId, double amount, String transactionType,
                      String merchantCategory, String paymentApp, double deviceTrustScore,
                      int userAge, int accountAgeDays, boolean simSwapRecent, String city,
                      int transactionHour, int transactionsLastHour, int label) {
        this.transactionId = transactionId;
        this.timestamp = timestamp;
        this.senderUpiId = senderUpiId;
        this.recipientUpiId = recipientUpiId;
        this.amount = amount;
        this.transactionType = transactionType;
        this.merchantCategory = merchantCategory;
        this.paymentApp = paymentApp;
        this.deviceTrustScore = deviceTrustScore;
        this.userAge = userAge;
        this.accountAgeDays = accountAgeDays;
        this.simSwapRecent = simSwapRecent;
        this.city = city;
        this.transactionHour = transactionHour;
        this.transactionsLastHour = transactionsLastHour;
        this.label = label;
        this.predictionResult = "Not Analyzed";
    }
    
    /**
     * Parses a CSV line into a UPI Transaction object.
     * Expected format: transaction_id,timestamp,sender_upi_id,recipient_upi_id,amount,
     *                  transaction_type,merchant_category,payment_app,device_trust_score,
     *                  user_age,account_age_days,sim_swap_recent,city,transaction_hour,
     *                  transactions_last_hour,label
     * 
     * @param csvLine the CSV line to parse
     * @return a new Transaction object, or null if parsing fails
     */
    public static Transaction fromCsv(String csvLine) {
        if (csvLine == null || csvLine.trim().isEmpty()) {
            return null;
        }
        
        try {
            String[] parts = csvLine.split(",");
            if (parts.length < 16) {
                System.err.println("Invalid CSV line (not enough fields): " + csvLine);
                return null;
            }
            
            Transaction t = new Transaction();
            t.transactionId = parts[0].trim();
            t.timestamp = LocalDateTime.parse(parts[1].trim(), FORMATTER);
            t.senderUpiId = parts[2].trim();
            t.recipientUpiId = parts[3].trim();
            t.amount = Double.parseDouble(parts[4].trim());
            t.transactionType = parts[5].trim();
            t.merchantCategory = parts[6].trim();
            t.paymentApp = parts[7].trim();
            t.deviceTrustScore = Double.parseDouble(parts[8].trim());
            t.userAge = Integer.parseInt(parts[9].trim());
            t.accountAgeDays = Integer.parseInt(parts[10].trim());
            t.simSwapRecent = parseBoolean(parts[11].trim());
            t.city = parts[12].trim();
            t.transactionHour = Integer.parseInt(parts[13].trim());
            t.transactionsLastHour = Integer.parseInt(parts[14].trim());
            t.label = Integer.parseInt(parts[15].trim());
            
            return t;
            
        } catch (Exception e) {
            System.err.println("Error parsing CSV line: " + csvLine);
            System.err.println("Error: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Helper method to parse boolean values from CSV
     * Accepts: true/false, 1/0, yes/no (case-insensitive)
     */
    private static boolean parseBoolean(String value) {
        String v = value.toLowerCase();
        return v.equals("true") || v.equals("1") || v.equals("yes");
    }
    
    /**
     * Converts transaction to CSV format for export
     */
    public String toCsv() {
        return String.format("%s,%s,%s,%s,%.2f,%s,%s,%s,%.2f,%d,%d,%s,%s,%d,%d,%d",
            transactionId,
            timestamp.format(FORMATTER),
            senderUpiId,
            recipientUpiId,
            amount,
            transactionType,
            merchantCategory,
            paymentApp,
            deviceTrustScore,
            userAge,
            accountAgeDays,
            simSwapRecent ? "true" : "false",
            city,
            transactionHour,
            transactionsLastHour,
            label);
    }
    
    @Override
    public String toString() {
        return String.format("UPI Transaction[id=%s, amount=₹%.2f, type=%s, app=%s, fraud=%s]",
            transactionId, amount, transactionType, paymentApp,
            label == 1 ? "YES" : "NO");
    }
    
    // Getters and Setters
    
    public String getTransactionId() {
        return transactionId;
    }
    
    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }
    
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
    
    public String getSenderUpiId() {
        return senderUpiId;
    }
    
    public void setSenderUpiId(String senderUpiId) {
        this.senderUpiId = senderUpiId;
    }
    
    public String getRecipientUpiId() {
        return recipientUpiId;
    }
    
    public void setRecipientUpiId(String recipientUpiId) {
        this.recipientUpiId = recipientUpiId;
    }
    
    public double getAmount() {
        return amount;
    }
    
    public void setAmount(double amount) {
        this.amount = amount;
    }
    
    public String getTransactionType() {
        return transactionType;
    }
    
    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }
    
    public String getMerchantCategory() {
        return merchantCategory;
    }
    
    public void setMerchantCategory(String merchantCategory) {
        this.merchantCategory = merchantCategory;
    }
    
    public String getPaymentApp() {
        return paymentApp;
    }
    
    public void setPaymentApp(String paymentApp) {
        this.paymentApp = paymentApp;
    }
    
    public double getDeviceTrustScore() {
        return deviceTrustScore;
    }
    
    public void setDeviceTrustScore(double deviceTrustScore) {
        this.deviceTrustScore = deviceTrustScore;
    }
    
    public int getUserAge() {
        return userAge;
    }
    
    public void setUserAge(int userAge) {
        this.userAge = userAge;
    }
    
    public int getAccountAgeDays() {
        return accountAgeDays;
    }
    
    public void setAccountAgeDays(int accountAgeDays) {
        this.accountAgeDays = accountAgeDays;
    }
    
    public boolean isSimSwapRecent() {
        return simSwapRecent;
    }
    
    /**
     * Returns SIM swap status as "Yes" or "No" for display
     */
    public String getSimSwapRecent() {
        return simSwapRecent ? "Yes" : "No";
    }
    
    public void setSimSwapRecent(boolean simSwapRecent) {
        this.simSwapRecent = simSwapRecent;
    }
    
    public String getCity() {
        return city;
    }
    
    public void setCity(String city) {
        this.city = city;
    }
    
    public int getTransactionHour() {
        return transactionHour;
    }
    
    public void setTransactionHour(int transactionHour) {
        this.transactionHour = transactionHour;
    }
    
    public int getTransactionsLastHour() {
        return transactionsLastHour;
    }
    
    public void setTransactionsLastHour(int transactionsLastHour) {
        this.transactionsLastHour = transactionsLastHour;
    }
    
    public int getLabel() {
        return label;
    }
    
    public void setLabel(int label) {
        this.label = label;
    }
    
    public String getPredictionResult() {
        return predictionResult;
    }
    
    public void setPredictionResult(String predictionResult) {
        this.predictionResult = predictionResult;
    }
    
    public Double getFraudProbability() {
        return fraudProbability;
    }
    
    public void setFraudProbability(Double fraudProbability) {
        this.fraudProbability = fraudProbability;
    }
    
    /**
     * Returns formatted timestamp string
     */
    public String getFormattedTimestamp() {
        return timestamp != null ? timestamp.format(FORMATTER) : "";
    }
    
    /**
     * Returns label as string (LEGIT/FRAUD)
     */
    public String getLabelString() {
        return label == 1 ? "FRAUD" : "LEGIT";
    }
    
    /**
     * Returns formatted amount with rupee symbol
     */
    public String getFormattedAmount() {
        return String.format("₹%.2f", amount);
    }
}
