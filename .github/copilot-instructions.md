# GitHub Copilot Instructions for Fraud Detection Project

## Project Context
This is a fraud detection system with JavaFX frontend and Python ML backend.

## Language Preferences
- **Java**: Use for frontend, models, services, controllers
- **Python**: Use for ML training, Flask API, data generation

## Code Style

### Java
- **Package structure**: Strictly follow app.controller, app.model, app.service, app.ml
- **Naming**: PascalCase for classes, camelCase for methods/variables
- **One class per file**: Never combine multiple classes
- **Documentation**: Include Javadoc for all public methods
- **Error handling**: Use try-catch blocks, log errors clearly

### Python
- **PEP 8**: Follow Python style guide
- **Docstrings**: Use triple quotes for function documentation
- **Type hints**: Preferred but not required
- **Comments**: Explain complex logic

## Architecture Rules

### Separation of Concerns
- **Controllers**: Thin, only handle UI events
- **Services**: Heavy business logic
- **Models**: Data classes only, minimal logic
- **ML**: Keep ML code in Python, communicate via REST

### File Organization
```
Java:
src/main/java/app/
  - Main.java (entry point)
  - controller/ (UI logic)
  - model/ (data classes)
  - service/ (business logic)
  - ml/ (rule-based detection)

Python:
- generate_dataset.py (data creation)
- train_lightgbm.py (model training)
- app_lightgbm.py (Flask API)
```

## When Generating Code

### Always Include
- Clear comments explaining purpose
- Error handling
- Input validation
- Logging/print statements for debugging
- Simple, readable variable names

### Avoid
- Overly complex one-liners
- Magic numbers (use constants)
- Deep nesting (keep flat)
- Unused imports
- Hardcoded paths (make configurable)

## Specific Guidelines

### JavaFX
- Use FXML for UI layout
- Controllers should be @FXML annotated
- Keep UI updates on JavaFX Application Thread
- Use PropertyValueFactory for TableView columns

### REST API
- Always return proper HTTP status codes
- Use JSON for request/response
- Include error messages in responses
- Validate input before processing

### Machine Learning
- Always handle imbalanced data
- Use appropriate metrics (PR-AUC, not just accuracy)
- Save models with metadata (feature names, encodings)
- Log training progress

## Examples

### Good Java Method
```java
/**
 * Loads transactions from CSV file
 * @param path file path to CSV
 * @return list of transactions
 * @throws IOException if file cannot be read
 */
public static List<Transaction> loadFromCsv(String path) throws IOException {
    // Implementation with error handling
}
```

### Good Python Function
```python
def train_model(csv_path: str) -> dict:
    """
    Train LightGBM model on transaction data
    
    Args:
        csv_path: Path to training data CSV
        
    Returns:
        Dictionary with training metrics
    """
    # Implementation
```

## Testing
- Write unit tests for all services
- Test edge cases (empty input, malformed data)
- Mock external dependencies
- Use descriptive test names

## When I Ask for Help
- Show relevant code snippets
- Explain the logic, not just syntax
- Suggest improvements
- Point out potential issues
