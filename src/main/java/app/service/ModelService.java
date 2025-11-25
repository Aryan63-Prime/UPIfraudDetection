package app.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Service for communicating with the Python Flask ML backend.
 * Handles predictions and training requests.
 */
public class ModelService {
    
    private static final String BASE_URL = "http://127.0.0.1:5000";
    private static final int TIMEOUT_SECONDS = 30;
    
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    
    public ModelService() {
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
            .build();
        this.objectMapper = new ObjectMapper();
    }
    
    /**
     * Sends a prediction request to the ML service.
     * 
     * @param features map of feature names to values
     * @return map containing "label" (0 or 1) and "probability" (0.0 to 1.0)
     * @throws Exception if the request fails or service is unavailable
     */
    public Map<String, Object> predict(Map<String, Object> features) throws Exception {
        String jsonPayload = objectMapper.writeValueAsString(features);
        
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(BASE_URL + "/predict"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
            .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
            .build();
        
        try {
            HttpResponse<String> response = httpClient.send(request, 
                HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                @SuppressWarnings("unchecked")
                Map<String, Object> result = objectMapper.readValue(
                    response.body(), Map.class);
                return result;
            } else {
                throw new Exception("Prediction failed with status: " + 
                    response.statusCode() + " - " + response.body());
            }
            
        } catch (java.net.ConnectException e) {
            throw new Exception("Cannot connect to ML service. Is it running on " + 
                BASE_URL + "?", e);
        }
    }
    
    /**
     * Sends a training request to the ML service.
     * 
     * @param csvPath path to the CSV file for training
     * @return map containing training metrics and status
     * @throws Exception if the request fails
     */
    public Map<String, Object> train(String csvPath) throws Exception {
        Map<String, String> payload = new HashMap<>();
        payload.put("csv_path", csvPath);
        
        String jsonPayload = objectMapper.writeValueAsString(payload);
        
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(BASE_URL + "/train"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
            .timeout(Duration.ofSeconds(120)) // Training takes longer
            .build();
        
        try {
            HttpResponse<String> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                @SuppressWarnings("unchecked")
                Map<String, Object> result = objectMapper.readValue(
                    response.body(), Map.class);
                return result;
            } else {
                throw new Exception("Training failed with status: " + 
                    response.statusCode() + " - " + response.body());
            }
            
        } catch (java.net.ConnectException e) {
            throw new Exception("Cannot connect to ML service at " + BASE_URL, e);
        }
    }
    
    /**
     * Gets the current training metrics from the ML service.
     * 
     * @return map containing accuracy, precision, recall, AUC, etc.
     * @throws Exception if the request fails
     */
    public Map<String, Object> getMetrics() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(BASE_URL + "/metrics"))
            .GET()
            .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
            .build();
        
        try {
            HttpResponse<String> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                @SuppressWarnings("unchecked")
                Map<String, Object> result = objectMapper.readValue(
                    response.body(), Map.class);
                return result;
            } else {
                throw new Exception("Failed to get metrics: " + response.statusCode());
            }
            
        } catch (java.net.ConnectException e) {
            throw new Exception("ML service not available at " + BASE_URL, e);
        }
    }
    
    /**
     * Checks if the ML service is running and responsive.
     * 
     * @return true if service is available, false otherwise
     */
    public boolean isServiceAvailable() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/metrics"))
                .GET()
                .timeout(Duration.ofSeconds(5))
                .build();
            
            HttpResponse<String> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofString());
            
            return response.statusCode() == 200;
            
        } catch (Exception e) {
            return false;
        }
    }
}
