package app.ml;

import app.model.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RuleBasedDetector
 */
class RuleBasedDetectorTest {
    
    private Map<String, List<Transaction>> recentTransactions;
    
    @BeforeEach
    void setUp() {
        recentTransactions = new HashMap<>();
    }
    
    @Test
    void testRule1_HighAmountWithoutCardPresent() {
        Transaction txn = new Transaction(
            "TXN_001",
            LocalDateTime.now(),
            2500.00,  // High amount
            "Electronics",
            "USA",
            false,    // Card NOT present
            0.75,
            false,
            35,
            0
        );
        
        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);
        
        assertTrue(result.isSuspicious());
        assertEquals(1, result.getRuleTriggered());
        assertTrue(result.getReason().contains("High amount"));
    }
    
    @Test
    void testRule1_HighAmountWithCardPresent() {
        Transaction txn = new Transaction(
            "TXN_002",
            LocalDateTime.now(),
            2500.00,  // High amount
            "Electronics",
            "USA",
            true,     // Card IS present
            0.75,
            false,
            35,
            0
        );
        
        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);
        
        // Should NOT trigger rule 1 because card is present
        assertFalse(result.isSuspicious());
    }
    
    @Test
    void testRule2_InternationalWithLowTrust() {
        Transaction txn = new Transaction(
            "TXN_003",
            LocalDateTime.now(),
            500.00,
            "Online_Retail",
            "China",
            true,
            0.15,     // Low trust score
            true,     // International
            40,
            0
        );
        
        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);
        
        assertTrue(result.isSuspicious());
        assertEquals(2, result.getRuleTriggered());
        assertTrue(result.getReason().contains("International"));
    }
    
    @Test
    void testRule2_InternationalWithHighTrust() {
        Transaction txn = new Transaction(
            "TXN_004",
            LocalDateTime.now(),
            500.00,
            "Online_Retail",
            "Canada",
            true,
            0.85,     // High trust score
            true,     // International
            40,
            0
        );
        
        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);
        
        // Should NOT trigger because trust is high
        assertFalse(result.isSuspicious());
    }
    
    @Test
    void testLegitimateTransaction() {
        Transaction txn = new Transaction(
            "TXN_005",
            LocalDateTime.now(),
            75.50,     // Normal amount
            "Grocery",
            "USA",
            true,      // Card present
            0.90,      // High trust
            false,     // Domestic
            32,
            0
        );
        
        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);
        
        assertFalse(result.isSuspicious());
        assertEquals(0, result.getRuleTriggered());
        assertTrue(result.getReason().contains("Passed all"));
    }
    
    @Test
    void testUpdateRecentTransactions() {
        Transaction txn = new Transaction(
            "CARD_0001_TXN_000001",
            LocalDateTime.now(),
            100.00,
            "Grocery",
            "USA",
            true,
            0.85,
            false,
            30,
            0
        );
        
        Map<String, List<Transaction>> recent = new HashMap<>();
        
        RuleBasedDetector.updateRecentTransactions(txn, recent);
        
        assertTrue(recent.containsKey("CARD"));
        assertEquals(1, recent.get("CARD").size());
    }
}
