"""
Flask ML Service for Fraud Detection

Provides REST API endpoints for training and prediction using LightGBM model.
Integrates with the JavaFX frontend application.
"""

from flask import Flask, request, jsonify
import joblib
import pandas as pd
import numpy as np
import json
import os
from datetime import datetime


app = Flask(__name__)

# Global variables for model and metrics
model_data = None
current_metrics = {}


def load_model_if_exists():
    """Load model at startup if it exists"""
    global model_data, current_metrics
    
    model_path = 'model_lgbm.joblib'
    metrics_path = 'metrics_lgbm.json'
    
    if os.path.exists(model_path):
        print(f"Loading existing model from {model_path}...")
        model_data = joblib.load(model_path)
        print("Model loaded successfully")
        
        if os.path.exists(metrics_path):
            with open(metrics_path, 'r') as f:
                current_metrics = json.load(f)
            print("Metrics loaded successfully")
    else:
        print("No pre-trained model found. Please train a model first.")


def preprocess_features(features_dict):
    """
    Preprocess incoming UPI features for prediction with feature engineering
    
    Args:
        features_dict: Dictionary with raw UPI transaction feature values
        
    Returns:
        DataFrame with encoded and engineered features
    """
    if model_data is None:
        raise ValueError("Model not loaded. Please train a model first.")
    
    # Get categorical mappings from model
    mappings = model_data['categorical_mappings']
    
    # Encode UPI categorical features
    transaction_type_encoded = mappings.get('transaction_type', {}).get(
        features_dict.get('transaction_type'), -1
    )
    merchant_category_encoded = mappings.get('merchant_category', {}).get(
        features_dict.get('merchant_category'), -1
    )
    payment_app_encoded = mappings.get('payment_app', {}).get(
        features_dict.get('payment_app'), -1
    )
    city_encoded = mappings.get('city', {}).get(
        features_dict.get('city'), -1
    )
    
    # Extract raw UPI features
    amount = float(features_dict.get('amount', 0))
    device_trust_score = float(features_dict.get('device_trust_score', 0.5))
    user_age = int(features_dict.get('user_age', 30))
    account_age_days = int(features_dict.get('account_age_days', 365))
    sim_swap_recent = int(features_dict.get('sim_swap_recent', 0))
    transaction_hour = int(features_dict.get('transaction_hour', 12))
    transactions_last_hour = int(features_dict.get('transactions_last_hour', 0))
    
    # Create base UPI features
    feature_values = {
        'amount': amount,
        'transaction_type_encoded': transaction_type_encoded,
        'merchant_category_encoded': merchant_category_encoded,
        'payment_app_encoded': payment_app_encoded,
        'device_trust_score': device_trust_score,
        'user_age': user_age,
        'account_age_days': account_age_days,
        'sim_swap_recent': sim_swap_recent,
        'city_encoded': city_encoded,
        'transaction_hour': transaction_hour,
        'transactions_last_hour': transactions_last_hour
    }
    
    # Add UPI-specific engineered features (if model uses them)
    if 'high_velocity' in model_data['feature_columns']:
        feature_values['high_velocity'] = int(transactions_last_hour > 5)
        feature_values['sim_swap_high_amount'] = int((sim_swap_recent == 1) and (amount > 10000))
        feature_values['new_account_large_amount'] = int((account_age_days < 30) and (amount > 5000))
        feature_values['unusual_hour'] = int((transaction_hour >= 23) or (transaction_hour < 6))
        
        # Round amount detection
        round_amounts = [1000, 2000, 5000, 10000, 15000, 20000, 25000, 50000]
        feature_values['round_amount_flag'] = int(amount in round_amounts)
        
        feature_values['low_trust_high_amount'] = int((device_trust_score < 0.3) and (amount > 5000))
        feature_values['very_new_account'] = int(account_age_days < 7)
        feature_values['extreme_velocity'] = int(transactions_last_hour > 10)
        feature_values['young_high_spender'] = int((user_age < 25) and (amount > 15000))
        
        # UPI risk score
        feature_values['risk_score'] = (
            (amount / 50000) * 0.25 +
            (1 - device_trust_score) * 0.25 +
            sim_swap_recent * 0.20 +
            (transactions_last_hour / 20) * 0.15 +
            (1 - (account_age_days / 365)) * 0.15
        )
        
        feature_values['amount_age_ratio'] = amount / (account_age_days + 1)
    
    # Convert to DataFrame with correct column order
    df = pd.DataFrame([feature_values], columns=model_data['feature_columns'])
    
    return df


@app.route('/')
def home():
    """Health check endpoint"""
    return jsonify({
        'status': 'running',
        'service': 'Fraud Detection ML Service',
        'model_loaded': model_data is not None,
        'timestamp': datetime.now().isoformat()
    })


@app.route('/train', methods=['POST'])
def train():
    """
    Train the model with new data
    
    Expected JSON:
    {
        "csv_path": "path/to/training/data.csv"
    }
    """
    global model_data, current_metrics
    
    try:
        data = request.get_json()
        csv_path = data.get('csv_path')
        
        if not csv_path:
            return jsonify({'error': 'csv_path is required'}), 400
        
        if not os.path.exists(csv_path):
            return jsonify({'error': f'File not found: {csv_path}'}), 404
        
        print(f"\nStarting training with {csv_path}...")
        
        # Import trainer (avoid circular import)
        from train_upi_lgbm import UPIFraudDetectionTrainer
        
        # Train model
        trainer = UPIFraudDetectionTrainer(csv_path)
        trainer.run_full_pipeline()
        
        # Load the newly trained model
        model_data = joblib.load('model_lgbm.joblib')
        current_metrics = trainer.metrics
        
        print("Training complete and model reloaded")
        
        return jsonify({
            'status': 'success',
            'message': 'Model trained successfully',
            'metrics': current_metrics
        }), 200
        
    except Exception as e:
        print(f"❌ Training error: {str(e)}")
        return jsonify({
            'status': 'error',
            'message': str(e)
        }), 500


@app.route('/predict', methods=['POST'])
def predict():
    """
    Make a fraud prediction
    
    Expected JSON:
    {
        "amount": 1500.00,
        "transaction_type": "P2M",
        "merchant_category": "Electronics",
        "payment_app": "GPay",
        "device_trust_score": 0.45,
        "user_age": 35,
        "account_age_days": 180,
        "sim_swap_recent": 0,
        "city": "Delhi",
        "transaction_hour": 14,
        "transactions_last_hour": 2
    }
    
    Returns:
    {
        "label": 0 or 1,
        "probability": 0.0 to 1.0
    }
    """
    
    if model_data is None:
        return jsonify({
            'error': 'Model not loaded. Please train a model first.'
        }), 503
    
    try:
        features = request.get_json()
        
        if not features:
            return jsonify({'error': 'No features provided'}), 400
        
        # Preprocess features
        X = preprocess_features(features)
        
        # Make prediction with optimized threshold
        model = model_data['model']
        probability = float(model.predict(X)[0])
        
        # Use optimized threshold if available
        threshold = model_data.get('best_threshold', 0.5)
        label = int(probability >= threshold)
        
        result = {
            'label': label,
            'probability': probability,
            'prediction': 'fraud' if label == 1 else 'legitimate',
            'threshold': threshold
        }
        
        print(f"Prediction: {result['prediction']} (prob: {probability:.3f})")
        
        return jsonify(result), 200
        
    except Exception as e:
        print(f"❌ Prediction error: {str(e)}")
        return jsonify({
            'error': f'Prediction failed: {str(e)}'
        }), 500


@app.route('/metrics', methods=['GET'])
def metrics():
    """Get current model metrics"""
    
    if not current_metrics:
        return jsonify({
            'message': 'No metrics available. Model not trained yet.'
        }), 200
    
    return jsonify(current_metrics), 200


@app.route('/model-info', methods=['GET'])
def model_info():
    """Get information about the loaded model"""
    
    if model_data is None:
        return jsonify({
            'loaded': False,
            'message': 'No model loaded'
        }), 200
    
    info = {
        'loaded': True,
        'feature_columns': model_data['feature_columns'],
        'num_features': len(model_data['feature_columns']),
        'categorical_features': list(model_data['categorical_mappings'].keys()),
        'num_boost_rounds': model_data['model'].num_trees() if hasattr(model_data['model'], 'num_trees') else 'N/A'
    }
    
    return jsonify(info), 200


if __name__ == '__main__':
    print("\n" + "="*60)
    print("FRAUD DETECTION ML SERVICE")
    print("="*60)
    print("Starting Flask server on http://127.0.0.1:5000")
    print("\nAvailable endpoints:")
    print("  GET  /              - Health check")
    print("  POST /train         - Train model with CSV data")
    print("  POST /predict       - Predict fraud for transaction")
    print("  GET  /metrics       - Get model performance metrics")
    print("  GET  /model-info    - Get loaded model information")
    print("="*60 + "\n")
    
    # Load existing model if available
    load_model_if_exists()
    
    # Start Flask server
    app.run(host='127.0.0.1', port=5000, debug=False)
