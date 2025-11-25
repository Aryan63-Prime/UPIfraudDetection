package app.ml;

import app.model.Transaction;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rule-based UPI fraud detection system.
 * Applies heuristic rules to identify suspicious UPI transactions
 * before they're processed by the ML model.
 */
public class RuleBasedDetector {
    
    /**
     * Result of a rule-based fraud check
     */
    public static class Result {
        private final boolean suspicious;
        private final String reason;
        private final int ruleTriggered;
        
        public Result(boolean suspicious, String reason, int ruleTriggered) {
            this.suspicious = suspicious;
            this.reason = reason;
            this.ruleTriggered = ruleTriggered;
        }
        
        public boolean isSuspicious() {
            return suspicious;
        }
        
        public String getReason() {
            return reason;
        }
        
        public int getRuleTriggered() {
            return ruleTriggered;
        }
        
        @Override
        public String toString() {
            return suspicious ? "SUSPICIOUS: " + reason : "LEGITIMATE";
        }
    }
    
    // Configuration thresholds for UPI fraud detection
    private static final double SIM_SWAP_HIGH_AMOUNT = 5000.0;
    private static final int VELOCITY_MAX_TRANSACTIONS = 10;
    private static final int NEW_ACCOUNT_DAYS = 30;
    private static final double NEW_ACCOUNT_HIGH_AMOUNT = 5000.0;
    private static final int UNUSUAL_HOUR_START = 23; // 11 PM
    private static final int UNUSUAL_HOUR_END = 6;    // 6 AM
    private static final double UNUSUAL_HOUR_AMOUNT = 10000.0;
    
    /**
     * Checks if a transaction is suspicious based on UPI-specific fraud rules.
     * 
     * @param transaction the UPI transaction to check
     * @param recentByUpi map of UPI IDs to their recent transactions
     * @return Result object containing the analysis
     */
    public static Result check(Transaction transaction, 
                               Map<String, List<Transaction>> recentByUpi) {
        
        // Rule 1: SIM swap + large amount (high-risk fraud pattern)
        if ("Yes".equals(transaction.getSimSwapRecent()) && 
            transaction.getAmount() > SIM_SWAP_HIGH_AMOUNT) {
            return new Result(true, 
                String.format("SIM swap detected with high amount (₹%.2f)", 
                    transaction.getAmount()), 1);
        }
        
        // Rule 2: Very high velocity (>10 transactions per hour)
        if (transaction.getTransactionsLastHour() > VELOCITY_MAX_TRANSACTIONS) {
            return new Result(true,
                String.format("Extremely high velocity: %d transactions in last hour", 
                    transaction.getTransactionsLastHour()), 2);
        }
        
        // Rule 3: New account (<30 days) with large transaction
        if (transaction.getAccountAgeDays() < NEW_ACCOUNT_DAYS && 
            transaction.getAmount() > NEW_ACCOUNT_HIGH_AMOUNT) {
            return new Result(true,
                String.format("New account (%d days) with large amount (₹%.2f)",
                    transaction.getAccountAgeDays(), transaction.getAmount()), 3);
        }
        
        // Rule 4: Large transaction during unusual hours (11 PM - 6 AM)
        int hour = transaction.getTransactionHour();
        if ((hour >= UNUSUAL_HOUR_START || hour < UNUSUAL_HOUR_END) &&
            transaction.getAmount() > UNUSUAL_HOUR_AMOUNT) {
            return new Result(true,
                String.format("Large amount (₹%.2f) during unusual hour (%d:00)",
                    transaction.getAmount(), hour), 4);
        }
        
        // Rule 5: Round amount pattern (potential bot/automated fraud)
        double amount = transaction.getAmount();
        if (isRoundAmount(amount) && amount >= 1000.0) {
            return new Result(true,
                String.format("Suspicious round amount pattern: ₹%.0f", amount), 5);
        }
        
        // No rules triggered - appears legitimate
        return new Result(false, "Passed all UPI rule checks", 0);
    }
    
    /**
     * Checks if an amount is suspiciously round (like ₹1000, ₹5000, ₹10000)
     */
    private static boolean isRoundAmount(double amount) {
        return amount % 1000 == 0 || amount % 5000 == 0;
    }
    
    /**
     * Updates the recent transaction history for a UPI ID.
     * This should be called after processing each transaction.
     * 
     * @param transaction the transaction to add
     * @param recentByUpi the map to update
     */
    public static void updateRecentTransactions(Transaction transaction,
                                                Map<String, List<Transaction>> recentByUpi) {
        String upiId = transaction.getSenderUpiId();
        
        if (upiId == null || upiId.isEmpty()) {
            return;
        }
        
        recentByUpi.putIfAbsent(upiId, new ArrayList<>());
        List<Transaction> history = recentByUpi.get(upiId);
        
        // Add the new transaction
        history.add(transaction);
        
        // Keep only recent transactions (last 24 hours for UPI monitoring)
        LocalDateTime cutoff = transaction.getTimestamp()
            .minus(24, ChronoUnit.HOURS);
        
        history.removeIf(t -> t.getTimestamp().isBefore(cutoff));
    }
}
