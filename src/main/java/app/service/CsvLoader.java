package app.service;

import app.model.Transaction;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Service class for loading transaction data from CSV files.
 * Handles malformed rows gracefully and provides detailed error reporting.
 */
public class CsvLoader {
    
    /**
     * Loads transactions from a CSV file.
     * The first line is expected to be a header and will be skipped.
     * Malformed rows are logged but don't stop the loading process.
     * 
     * @param path the file path to the CSV file
     * @return a list of successfully parsed Transaction objects
     * @throws IOException if the file cannot be read
     */
    public static List<Transaction> loadTransactionsFromCsv(String path) throws IOException {
        List<Transaction> transactions = new ArrayList<>();
        int lineNumber = 0;
        int successCount = 0;
        int errorCount = 0;
        
        System.out.println("Loading transactions from: " + path);
        
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            String line;
            
            // Skip header line
            line = reader.readLine();
            lineNumber++;
            
            if (line != null) {
                System.out.println("Header: " + line);
            }
            
            // Process each data line
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                
                // Skip empty lines
                if (line.trim().isEmpty()) {
                    continue;
                }
                
                // Try to parse the transaction
                Transaction transaction = Transaction.fromCsv(line);
                
                if (transaction != null) {
                    transactions.add(transaction);
                    successCount++;
                } else {
                    errorCount++;
                    System.err.println("Skipped line " + lineNumber + " due to parsing error");
                }
            }
        }
        
        // Print summary
        System.out.println("\n=== CSV Loading Summary ===");
        System.out.println("Total lines processed: " + lineNumber);
        System.out.println("Successfully loaded: " + successCount);
        System.out.println("Errors/Skipped: " + errorCount);
        System.out.println("===========================\n");
        
        return transactions;
    }
    
    /**
     * Validates if a file exists and appears to be a CSV file
     * 
     * @param path the file path to validate
     * @return true if the file exists and has a .csv extension
     */
    public static boolean isValidCsvPath(String path) {
        if (path == null || path.trim().isEmpty()) {
            return false;
        }
        
        java.io.File file = new java.io.File(path);
        return file.exists() && file.isFile() && path.toLowerCase().endsWith(".csv");
    }
}
