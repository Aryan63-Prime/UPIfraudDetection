# Start All Services for Fraud Detection System (Windows)
# This script starts both the Python ML service and the Java application

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "Fraud Detection System - Startup Script" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan

# Check if Python venv exists
if (-not (Test-Path "venv")) {
    Write-Host "Creating Python virtual environment..." -ForegroundColor Yellow
    python -m venv venv
}

# Activate virtual environment
Write-Host "Activating Python virtual environment..." -ForegroundColor Yellow
& ".\venv\Scripts\Activate.ps1"

# Install Python dependencies
Write-Host "Installing Python dependencies..." -ForegroundColor Yellow
pip install -r requirements.txt

# Generate sample data if it doesn't exist
if (-not (Test-Path "data\upi_transactions.csv")) {
    Write-Host "Generating sample UPI transaction data..." -ForegroundColor Yellow
    python generate_upi_dataset.py --n 2000 --fraud-ratio 0.05 --output data\upi_transactions.csv
}

# Train model if it doesn't exist
if (-not (Test-Path "model_lgbm.joblib")) {
    Write-Host "Training initial UPI model..." -ForegroundColor Yellow
    python train_upi_lgbm.py --csv data\upi_transactions.csv --model-output model_lgbm.joblib --metrics-output metrics_lgbm.json
}

# Start Flask ML service in background
Write-Host "Starting Python Flask ML service..." -ForegroundColor Yellow
$flaskJob = Start-Job -ScriptBlock {
    Set-Location $using:PWD
    & ".\venv\Scripts\python.exe" app_lightgbm.py
}
Write-Host "Flask service started (Job ID: $($flaskJob.Id))" -ForegroundColor Green

# Wait for Flask to start
Write-Host "Waiting for ML service to initialize..." -ForegroundColor Yellow
Start-Sleep -Seconds 8

# Start Java application
Write-Host "Starting JavaFX application..." -ForegroundColor Yellow
mvn javafx:run

# Cleanup: Stop Flask when Java app closes
Write-Host "Shutting down Flask service..." -ForegroundColor Yellow
Stop-Job -Id $flaskJob.Id
Remove-Job -Id $flaskJob.Id

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "All services stopped" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
