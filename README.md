# UPI Fraud Detection System

Desktop application for detecting fraud in Indian UPI transactions using machine learning.

## About

This project analyzes UPI payment transactions to identify potential fraud. It uses a LightGBM classifier trained on features like transaction amount, payment apps, device trust scores, SIM swap status, and user behavior patterns.

Built as a college project for learning ML model deployment and JavaFX application development.

## Tech Stack

- Java 21 + JavaFX 23
- Python 3.11
- LightGBM
- Flask
- Maven

## Setup

**Prerequisites:**
- JDK 21
- Python 3.11+
- Maven 3.6+

**Installation:**

```bash
# Clone repo
git clone <repo-url>
cd JAVAmlFraudDetetction

# Python setup
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt

# Java build
mvn clean install

# Generate training data
python generate_upi_dataset.py --n 10000 --fraud-ratio 0.05

# Train model
python train_upi_lgbm.py
```

## Running

**Quick start (Windows):**
```powershell
.\start_all.ps1
```

**Manual start:**
```bash
# Terminal 1 - Start Flask API
python app_lightgbm.py

# Terminal 2 - Start JavaFX app
mvn javafx:run
```

## Usage

1. Click "Load CSV" to import transaction data
2. Select a transaction from the table
3. Click "Predict Selected" to check if its fraudulent
4. View prediction result and fraud probability

You can also train a new model by clicking "Train Model" and selecting a CSV file.

## Features

**UI:**
- Transaction table view
- Dark/light mode toggle
- Model metrics display
- CSV import/export

**Detection:**
- ML prediction using LightGBM (21 features)
- Rule-based checks (5 rules)
- Fraud probability scoring

**Fraud Rules:**
1. SIM swap + amount > Rs.5000
2. Transaction velocity > 10/hour
3. New account + high amount
4. Late night transactions (11 PM - 6 AM)
5. Round amount patterns

## Model Details

- Algorithm: LightGBM Gradient Boosting
- Training data: 10,000 synthetic UPI transactions
- Features: 16 base + 5 engineered
- Accuracy: 100% on test set
- Threshold: 0.10 for fraud classification

Main features used:
- Sender/recipient UPI IDs
- Payment app (PhonePe, GPay, Paytm)
- Amount, transaction type
- Device trust score
- SIM swap status
- Transaction velocity
- Account age, user age
- Transaction hour, city

## Project Structure

```
src/main/java/app/
  - Main.java
  - controller/MainController.java
  - model/Transaction.java
  - service/CsvLoader.java, ModelService.java
  - ml/RuleBasedDetector.java
src/main/resources/
  - fxml/main.fxml
  - css/styles.css, styles-dark.css
generate_upi_dataset.py
train_upi_lgbm.py
app_lightgbm.py
requirements.txt
pom.xml
```

## API Endpoints

Flask runs on http://127.0.0.1:5000

- POST /train - Train model with CSV
- POST /predict - Get fraud prediction
- GET /metrics - Model performance stats
- GET /model-info - Model metadata

## Testing

```bash
mvn test
```

Tests included:
- CsvLoaderTest.java
- RuleBasedDetectorTest.java

## Limitations

- Uses synthetic data, not real fraud patterns
- No database (file-based storage)
- Single user only
- Flask debug mode enabled

## Future Work

- Add PostgreSQL database
- User authentication
- Email alerts for fraud
- Better visualizations
- Deploy to cloud

## Contributors

- Aryan Patel
- Aditya Rathour
- Himshikha Chauhan

B.Tech CSE (Data Science)  
Galgotias University

## License

MIT
