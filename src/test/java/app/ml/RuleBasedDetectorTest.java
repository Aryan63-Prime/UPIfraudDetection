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
    void testRule1_SimSwapHighAmount() {
        Transaction txn = new Transaction(
            "TXN_001",
            LocalDateTime.now(),
            "alice@upi",
            "merchant@upi",
            6000.00,
            "P2M",
            "Electronics",
            "PhonePe",
            0.75,
            35,
            365,
            true,
            "Delhi",
            10,
            1,
            0
        );

        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);

        assertTrue(result.isSuspicious());
        assertEquals(1, result.getRuleTriggered());
        assertTrue(result.getReason().toLowerCase().contains("sim swap"));
    }

    @Test
    void testRule2_ExtremeVelocity() {
        Transaction txn = new Transaction(
            "TXN_002",
            LocalDateTime.now(),
            "alice@upi",
            "bob@upi",
            500.00,
            "P2P",
            "Grocery",
            "GPay",
            0.85,
            30,
            200,
            false,
            "Mumbai",
            12,
            11,
            0
        );

        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);

        assertTrue(result.isSuspicious());
        assertEquals(2, result.getRuleTriggered());
        assertTrue(result.getReason().toLowerCase().contains("velocity"));
    }

    @Test
    void testRule3_NewAccountLargeAmount() {
        Transaction txn = new Transaction(
            "TXN_003",
            LocalDateTime.now(),
            "newuser@upi",
            "merchant@upi",
            7000.00,
            "P2M",
            "Mobile_Recharge",
            "Paytm",
            0.60,
            22,
            10,
            false,
            "Pune",
            14,
            1,
            0
        );

        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);

        assertTrue(result.isSuspicious());
        assertEquals(3, result.getRuleTriggered());
        assertTrue(result.getReason().toLowerCase().contains("new account"));
    }

    @Test
    void testRule4_UnusualHourLargeAmount() {
        Transaction txn = new Transaction(
            "TXN_004",
            LocalDateTime.now(),
            "alice@upi",
            "bob@upi",
            15000.00,
            "P2P",
            "Transfer",
            "GPay",
            0.90,
            28,
            365,
            false,
            "Noida",
            1,
            1,
            0
        );

        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);

        assertTrue(result.isSuspicious());
        assertEquals(4, result.getRuleTriggered());
        assertTrue(result.getReason().toLowerCase().contains("unusual"));
    }

    @Test
    void testRule5_RoundAmountPattern() {
        Transaction txn = new Transaction(
            "TXN_005",
            LocalDateTime.now(),
            "alice@upi",
            "bob@upi",
            5000.00,
            "P2P",
            "Transfer",
            "PhonePe",
            0.90,
            28,
            365,
            false,
            "Delhi",
            12,
            1,
            0
        );

        RuleBasedDetector.Result result = RuleBasedDetector.check(txn, recentTransactions);

        assertTrue(result.isSuspicious());
        assertEquals(5, result.getRuleTriggered());
        assertTrue(result.getReason().toLowerCase().contains("round"));
    }
    
    @Test
    void testLegitimateTransaction() {
        Transaction txn = new Transaction(
            "TXN_006",
            LocalDateTime.now(),
            "alice@upi",
            "bob@upi",
            999.00,
            "P2P",
            "Grocery",
            "PhonePe",
            0.90,
            32,
            365,
            false,
            "Delhi",
            12,
            1,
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
            "TXN_007",
            LocalDateTime.now(),
            "alice@upi",
            "bob@upi",
            100.00,
            "P2P",
            "Grocery",
            "GPay",
            0.85,
            30,
            365,
            false,
            "Delhi",
            12,
            1,
            0
        );
        
        Map<String, List<Transaction>> recent = new HashMap<>();
        
        RuleBasedDetector.updateRecentTransactions(txn, recent);

        assertTrue(recent.containsKey("alice@upi"));
        assertEquals(1, recent.get("alice@upi").size());
    }
}
