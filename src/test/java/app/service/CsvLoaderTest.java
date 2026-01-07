package app.service;

import app.model.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CsvLoader
 */
class CsvLoaderTest {
    
    @TempDir
    Path tempDir;
    
    private File createTestCsv(String content) throws IOException {
        File csvFile = tempDir.resolve("test_transactions.csv").toFile();
        try (FileWriter writer = new FileWriter(csvFile)) {
            writer.write(content);
        }
        return csvFile;
    }
    
    @Test
    void testLoadValidCsv() throws IOException {
        String csvContent = 
            "transaction_id,timestamp,sender_upi_id,recipient_upi_id,amount,transaction_type,merchant_category,payment_app,device_trust_score,user_age,account_age_days,sim_swap_recent,city,transaction_hour,transactions_last_hour,label\n" +
            "TXN_001,2024-11-20 10:30:00,alice@upi,bob@upi,150.50,P2P,Grocery,PhonePe,0.85,35,365,false,Delhi,10,1,0\n" +
            "TXN_002,2024-11-20 11:45:00,charlie@upi,merchant@upi,2500.00,P2M,Electronics,GPay,0.25,42,20,true,Mumbai,23,12,1\n";
        
        File csvFile = createTestCsv(csvContent);
        List<Transaction> transactions = CsvLoader.loadTransactionsFromCsv(csvFile.getAbsolutePath());
        
        assertEquals(2, transactions.size());
        
        Transaction t1 = transactions.get(0);
        assertEquals("TXN_001", t1.getTransactionId());
        assertEquals(150.50, t1.getAmount(), 0.01);
        assertEquals("Grocery", t1.getMerchantCategory());
        assertEquals("PhonePe", t1.getPaymentApp());
        assertEquals("No", t1.getSimSwapRecent());
        assertEquals(0, t1.getLabel());
        
        Transaction t2 = transactions.get(1);
        assertEquals("TXN_002", t2.getTransactionId());
        assertEquals(2500.00, t2.getAmount(), 0.01);
        assertEquals("GPay", t2.getPaymentApp());
        assertEquals("Yes", t2.getSimSwapRecent());
        assertEquals(1, t2.getLabel());
    }
    
    @Test
    void testLoadCsvWithMalformedRows() throws IOException {
        String csvContent = 
            "transaction_id,timestamp,sender_upi_id,recipient_upi_id,amount,transaction_type,merchant_category,payment_app,device_trust_score,user_age,account_age_days,sim_swap_recent,city,transaction_hour,transactions_last_hour,label\n" +
            "TXN_001,2024-11-20 10:30:00,alice@upi,bob@upi,150.50,P2P,Grocery,PhonePe,0.85,35,365,false,Delhi,10,1,0\n" +
            "INVALID_ROW_MISSING_FIELDS\n" +
            "TXN_003,2024-11-20 12:00:00,dev@upi,store@upi,75.00,P2M,Gas_Station,Paytm,0.90,28,100,false,Pune,12,0,0\n";
        
        File csvFile = createTestCsv(csvContent);
        List<Transaction> transactions = CsvLoader.loadTransactionsFromCsv(csvFile.getAbsolutePath());
        
        // Should load valid rows and skip malformed ones
        assertEquals(2, transactions.size());
    }
    
    @Test
    void testLoadEmptyCsv() throws IOException {
        String csvContent = 
            "transaction_id,timestamp,sender_upi_id,recipient_upi_id,amount,transaction_type,merchant_category,payment_app,device_trust_score,user_age,account_age_days,sim_swap_recent,city,transaction_hour,transactions_last_hour,label\n";
        
        File csvFile = createTestCsv(csvContent);
        List<Transaction> transactions = CsvLoader.loadTransactionsFromCsv(csvFile.getAbsolutePath());
        
        assertEquals(0, transactions.size());
    }
    
    @Test
    void testIsValidCsvPath() {
        File csvFile = tempDir.resolve("valid.csv").toFile();
        File txtFile = tempDir.resolve("invalid.txt").toFile();

        try {
            assertTrue(csvFile.createNewFile());
            assertTrue(txtFile.createNewFile());
        } catch (IOException e) {
            fail("Failed to create temp files for test: " + e.getMessage());
        }

        assertTrue(CsvLoader.isValidCsvPath(csvFile.getAbsolutePath()));
        assertFalse(CsvLoader.isValidCsvPath(txtFile.getAbsolutePath()));
        assertFalse(CsvLoader.isValidCsvPath(""));
        assertFalse(CsvLoader.isValidCsvPath(null));
    }
}
