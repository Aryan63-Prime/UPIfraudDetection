package app.service;

import app.model.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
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
            "transaction_id,timestamp,amount,merchant_category,country,card_present,device_trust_score,is_international,card_holder_age,label\n" +
            "TXN_001,2024-11-20 10:30:00,150.50,Grocery,USA,true,0.85,false,35,0\n" +
            "TXN_002,2024-11-20 11:45:00,2500.00,Electronics,UK,false,0.25,true,42,1\n";
        
        File csvFile = createTestCsv(csvContent);
        List<Transaction> transactions = CsvLoader.loadTransactionsFromCsv(csvFile.getAbsolutePath());
        
        assertEquals(2, transactions.size());
        
        Transaction t1 = transactions.get(0);
        assertEquals("TXN_001", t1.getTransactionId());
        assertEquals(150.50, t1.getAmount(), 0.01);
        assertEquals("Grocery", t1.getMerchantCategory());
        assertTrue(t1.isCardPresent());
        assertEquals(0, t1.getLabel());
        
        Transaction t2 = transactions.get(1);
        assertEquals("TXN_002", t2.getTransactionId());
        assertEquals(2500.00, t2.getAmount(), 0.01);
        assertFalse(t2.isCardPresent());
        assertTrue(t2.isInternational());
        assertEquals(1, t2.getLabel());
    }
    
    @Test
    void testLoadCsvWithMalformedRows() throws IOException {
        String csvContent = 
            "transaction_id,timestamp,amount,merchant_category,country,card_present,device_trust_score,is_international,card_holder_age,label\n" +
            "TXN_001,2024-11-20 10:30:00,150.50,Grocery,USA,true,0.85,false,35,0\n" +
            "INVALID_ROW_MISSING_FIELDS\n" +
            "TXN_003,2024-11-20 12:00:00,75.00,Gas_Station,USA,true,0.90,false,28,0\n";
        
        File csvFile = createTestCsv(csvContent);
        List<Transaction> transactions = CsvLoader.loadTransactionsFromCsv(csvFile.getAbsolutePath());
        
        // Should load valid rows and skip malformed ones
        assertEquals(2, transactions.size());
    }
    
    @Test
    void testLoadEmptyCsv() throws IOException {
        String csvContent = 
            "transaction_id,timestamp,amount,merchant_category,country,card_present,device_trust_score,is_international,card_holder_age,label\n";
        
        File csvFile = createTestCsv(csvContent);
        List<Transaction> transactions = CsvLoader.loadTransactionsFromCsv(csvFile.getAbsolutePath());
        
        assertEquals(0, transactions.size());
    }
    
    @Test
    void testIsValidCsvPath() {
        assertTrue(CsvLoader.isValidCsvPath("data/test.csv"));
        assertFalse(CsvLoader.isValidCsvPath("data/test.txt"));
        assertFalse(CsvLoader.isValidCsvPath(""));
        assertFalse(CsvLoader.isValidCsvPath(null));
    }
}
