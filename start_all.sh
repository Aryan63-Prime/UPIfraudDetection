#!/bin/bash

# Start All Services for Fraud Detection System
# This script starts both the Python ML service and the Java application

echo "=========================================="
echo "Fraud Detection System - Startup Script"
echo "=========================================="

# Check if Python venv exists
if [ ! -d "venv" ]; then
    echo "Creating Python virtual environment..."
    python -m venv venv
fi

# Activate virtual environment
echo "Activating Python virtual environment..."
source venv/bin/activate

# Install Python dependencies
echo "Installing Python dependencies..."
pip install -r requirements.txt

# Generate sample data if it doesn't exist
if [ ! -f "data/sample_transactions.csv" ]; then
    echo "Generating sample transaction data..."
    python generate_dataset.py --n 2000
fi

# Train model if it doesn't exist
if [ ! -f "model_lgbm.joblib" ]; then
    echo "Training initial model..."
    python train_lightgbm.py --csv data/sample_transactions.csv
fi

# Start Flask ML service in background
echo "Starting Python Flask ML service..."
python app_lightgbm.py &
FLASK_PID=$!
echo "Flask service started (PID: $FLASK_PID)"

# Wait for Flask to start
echo "Waiting for ML service to initialize..."
sleep 5

# Start Java application
echo "Starting JavaFX application..."
mvn javafx:run

# Cleanup: Kill Flask when Java app closes
echo "Shutting down Flask service..."
kill $FLASK_PID

echo "=========================================="
echo "All services stopped"
echo "=========================================="
