# UPI Fraud Detection System

A JavaFX desktop app that flags suspicious Indian UPI transactions using:
- a LightGBM model (served via a small Flask API), and
- a simple rule-based detector for quick, explainable checks.

The goal is to demonstrate an end-to-end ML workflow (data → training → evaluation → serving → UI) with a clean, reproducible setup.

## Tech stack

- Java 21, JavaFX 23, Maven
- Python 3.11, Flask, LightGBM
- PostgreSQL (user accounts)

## Quick start (recommended)

This starts PostgreSQL + the Flask ML service using Docker Compose, then you run the JavaFX app.

First run note: the Flask container trains a small model automatically if no model is present (so the first `docker compose up` can take a little longer).

```powershell
copy .env.example .env
docker compose up -d --build
mvn javafx:run
```

Stop services:

```powershell
docker compose down
```

## Setup (no Docker)

Prerequisites:
- JDK 21
- Maven 3.6+
- Python 3.11+
- PostgreSQL (local install)

Python environment:

```powershell
python -m venv venv
./venv/Scripts/activate
pip install -r requirements.txt
```

Database (defaults used by the app):
- `FRAUD_DB_URL=jdbc:postgresql://localhost:5432/fraud_detection`
- `FRAUD_DB_USER=postgres`
- `FRAUD_DB_PASSWORD=postgres`

Tip: You can keep these values in a local `.env` file (see `.env.example`) and export them in your shell before running the app.

Then run:

```powershell
# Terminal 1
./venv/Scripts/python.exe app_lightgbm.py

# Terminal 2
mvn javafx:run
```

## User authentication

On startup the app shows a login screen. Users are stored in PostgreSQL.

First run behavior:
- the app creates the `app_users` table (if missing)
- a default admin user is seeded:
  - Username: `admin`
  - Password: `admin123`

## Training + evaluation (ML)

Generate synthetic data and train the model:

```powershell
./venv/Scripts/python.exe generate_upi_dataset.py --n 10000 --fraud-ratio 0.05
./venv/Scripts/python.exe train_upi_lgbm.py
```

Evaluation outputs are written to `metrics_lgbm.json` and exposed via `GET /metrics`:
- PR-AUC (Average Precision) and ROC-AUC
- confusion matrix
- precision / recall / F1 at the chosen threshold

Example shape of the metrics file:

```json
{
  "threshold": 0.10,
  "pr_auc": 0.00,
  "auc": 0.00,
  "precision": 0.00,
  "recall": 0.00,
  "f1_score": 0.00,
  "confusion_matrix": {
    "true_negative": 0,
    "false_positive": 0,
    "false_negative": 0,
    "true_positive": 0
  }
}
```

Note: Because the dataset is synthetic and imbalanced, accuracy can be misleading; PR-AUC + precision/recall and the confusion matrix are more informative.

## Using the app

1. Load a CSV of UPI transactions
2. Select a transaction
3. Run ML prediction and rule-based checks
4. Review the fraud probability and reason flags

## API endpoints

Flask runs on `http://127.0.0.1:5000`:
- `GET /` health
- `POST /train` train with a CSV path
- `POST /predict` predict fraud for a transaction
- `GET /metrics` current evaluation metrics
- `GET /model-info` model metadata

## Tests

Java:

```powershell
mvn test
```

Python:

```powershell
./venv/Scripts/python.exe test_training.py
```

## Project layout

- `src/main/java/app/` JavaFX app, services, models
- `src/main/resources/` FXML + CSS
- `app_lightgbm.py` Flask ML service
- `train_upi_lgbm.py` training + evaluation
- `generate_upi_dataset.py` synthetic dataset generator

## Limitations

- Model is trained on synthetic data (use a realistic holdout set for stronger validation)
- PostgreSQL must be available for login

## Contributors

- Aryan Patel
- Aditya Rathour
- Himshikha Chauhan

B.Tech CSE (Data Science), Galgotias University

## License

MIT
