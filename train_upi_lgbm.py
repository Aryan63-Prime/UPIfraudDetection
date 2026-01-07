"""
Enhanced LightGBM Model Training Script for Indian UPI Fraud Detection

Advanced training with UPI-specific features, fraud pattern detection,
and optimized for Indian digital payment ecosystem.
"""

import pandas as pd
import numpy as np
import lightgbm as lgb
from sklearn.model_selection import train_test_split
from sklearn.metrics import (
    accuracy_score, precision_score, recall_score, f1_score,
    roc_auc_score, average_precision_score, confusion_matrix,
    classification_report
)
import joblib
import json
import argparse
from datetime import datetime


class UPIFraudDetectionTrainer:
    """Enhanced trainer for UPI fraud detection with Indian payment patterns"""
    
    def __init__(self, csv_path):
        """
        Initialize UPI fraud detection trainer
        
        Args:
            csv_path: Path to the CSV file containing UPI transactions
        """
        self.csv_path = csv_path
        self.model = None
        self.metrics = {}
        self.feature_columns = []
        self.categorical_mappings = {}
        self.best_threshold = 0.5
        
    def load_and_preprocess_data(self):
        """Load CSV and preprocess with UPI-specific feature engineering"""
        
        print(f"\nLoading UPI transaction data from {self.csv_path}...")
        df = pd.read_csv(self.csv_path)
        
        print(f"Loaded {len(df)} transactions")
        fraud_count = df['label'].sum()
        fraud_pct = df['label'].mean() * 100
        print(f"  Fraud cases: {fraud_count} ({fraud_pct:.2f}%)")
        print(f"  Legitimate cases: {len(df) - fraud_count} ({100-fraud_pct:.2f}%)")
        
        # Convert timestamp to datetime
        df['timestamp'] = pd.to_datetime(df['timestamp'])
        
        # Convert boolean
        df['sim_swap_recent'] = df['sim_swap_recent'].astype(str).map({'true': 1, 'True': 1, '1': 1, 'false': 0, 'False': 0, '0': 0})
        
        # Encode categorical features
        categorical_cols = ['transaction_type', 'merchant_category', 'payment_app', 'city']
        
        for col in categorical_cols:
            codes, uniques = pd.factorize(df[col])
            df[f'{col}_encoded'] = codes
            self.categorical_mappings[col] = {val: idx for idx, val in enumerate(uniques)}
            print(f"Encoded {col}: {len(uniques)} unique values")
        
        # UPI-SPECIFIC FEATURE ENGINEERING
        print("\nCreating UPI fraud detection features...")
        
        # 1. High velocity fraud (too many transactions in short time)
        df['high_velocity'] = (df['transactions_last_hour'] > 5).astype(int)
        print("  Created high_velocity (>5 transactions in last hour)")
        
        # 2. SIM swap + large amount (common UPI fraud)
        df['sim_swap_high_amount'] = ((df['sim_swap_recent'] == 1) & (df['amount'] > 10000)).astype(int)
        print("  Created sim_swap_high_amount (SIM swap with >Rs.10,000)")
        
        # 3. New account risk (new accounts with large transactions)
        df['new_account_large_amount'] = ((df['account_age_days'] < 30) & (df['amount'] > 5000)).astype(int)
        print("  Created new_account_large_amount (account <30 days with >Rs.5,000)")
        
        # 4. Unusual hour transactions (11 PM - 6 AM)
        df['unusual_hour'] = ((df['transaction_hour'] >= 23) | (df['transaction_hour'] < 6)).astype(int)
        print("  Created unusual_hour (transactions between 11 PM - 6 AM)")
        
        # 5. Round amount pattern (bot/automated fraud)
        round_amounts = [1000, 2000, 5000, 10000, 15000, 20000, 25000, 50000]
        df['round_amount_flag'] = df['amount'].isin(round_amounts).astype(int)
        print("  Created round_amount_flag (exact round amounts like Rs.1000, Rs.5000)")
        
        # 6. Suspicious trust score patterns
        df['low_trust_high_amount'] = ((df['device_trust_score'] < 0.3) & (df['amount'] > 5000)).astype(int)
        print("  Created low_trust_high_amount (trust <0.3 with >Rs.5,000)")
        
        # 7. Very new account (< 7 days)
        df['very_new_account'] = (df['account_age_days'] < 7).astype(int)
        print("  Created very_new_account (account age <7 days)")
        
        # 8. Extreme velocity (> 10 transactions)
        df['extreme_velocity'] = (df['transactions_last_hour'] > 10).astype(int)
        print("  Created extreme_velocity (>10 transactions in hour)")
        
        # 9. Young user high amount (age < 25 with > ₹15,000)
        df['young_high_spender'] = ((df['user_age'] < 25) & (df['amount'] > 15000)).astype(int)
        print("  Created young_high_spender (age <25 with >Rs.15,000)")
        
        # 10. Risk score (weighted composite)
        df['risk_score'] = (
            (df['amount'] / 50000) * 0.25 +  # Amount contribution (normalized to ₹50k)
            (1 - df['device_trust_score']) * 0.25 +  # Trust score
            (df['sim_swap_recent']) * 0.20 +  # SIM swap
            (df['transactions_last_hour'] / 20) * 0.15 +  # Velocity
            (1 - (df['account_age_days'] / 365)) * 0.15  # Account age
        )
        print("  Created risk_score (composite UPI fraud risk metric)")
        
        # 11. Amount to age ratio
        df['amount_age_ratio'] = df['amount'] / (df['account_age_days'] + 1)
        print("  Created amount_age_ratio (spending relative to account age)")
        
        # Define all feature columns including engineered ones
        self.feature_columns = [
            # Original UPI features
            'amount',
            'transaction_type_encoded',
            'merchant_category_encoded',
            'payment_app_encoded',
            'device_trust_score',
            'user_age',
            'account_age_days',
            'sim_swap_recent',
            'city_encoded',
            'transaction_hour',
            'transactions_last_hour',
            # Engineered UPI fraud features
            'high_velocity',
            'sim_swap_high_amount',
            'new_account_large_amount',
            'unusual_hour',
            'round_amount_flag',
            'low_trust_high_amount',
            'very_new_account',
            'extreme_velocity',
            'young_high_spender',
            'risk_score',
            'amount_age_ratio'
        ]
        
        print(f"\nTotal features: {len(self.feature_columns)}")
        
        # Prepare features and labels
        X = df[self.feature_columns]
        y = df['label']
        
        return X, y, df
    
    def optimize_threshold(self, y_true, y_pred_proba):
        """Find optimal classification threshold for UPI fraud detection"""
        
        print("\nOptimizing decision threshold for UPI fraud...")
        
        best_f1 = 0
        best_thresh = 0.5
        
        # Test thresholds - for UPI, we want high recall (catch fraud)
        for threshold in np.arange(0.05, 0.95, 0.05):
            y_pred = (y_pred_proba >= threshold).astype(int)
            f1 = f1_score(y_true, y_pred, zero_division=0)
            
            if f1 > best_f1:
                best_f1 = f1
                best_thresh = threshold
        
        self.best_threshold = best_thresh
        print(f"  Best threshold: {best_thresh:.2f} (F1: {best_f1:.4f})")
        
        return best_thresh
    
    def train_model(self, X, y, test_size=0.25, random_state=42):
        """Train enhanced LightGBM model optimized for UPI fraud patterns"""
        
        print("\nSplitting data into train/test sets...")
        X_train, X_test, y_train, y_test = train_test_split(
            X, y, test_size=test_size, random_state=random_state, stratify=y
        )
        
        print(f"  Training set: {len(X_train)} transactions")
        print(f"  Test set: {len(X_test)} transactions")
        
        # Calculate class weights for imbalance (UPI has very low fraud rate)
        fraud_count = y_train.sum()
        legit_count = len(y_train) - fraud_count
        scale_pos_weight = legit_count / fraud_count if fraud_count > 0 else 1.0
        
        print("\nClass imbalance:")
        print(f"  Legitimate: {legit_count} ({legit_count/len(y_train)*100:.1f}%)")
        print(f"  Fraud: {fraud_count} ({fraud_count/len(y_train)*100:.2f}%)")
        print(f"  Scale weight: {scale_pos_weight:.2f}")
        
        # OPTIMIZED LightGBM parameters for UPI fraud detection
        params = {
            'objective': 'binary',
            'metric': ['auc', 'binary_logloss'],
            'boosting_type': 'gbdt',
            'learning_rate': 0.02,  # Lower for better generalization
            'num_leaves': 127,  # Higher for complex UPI fraud patterns
            'max_depth': 12,  # Deeper trees for subtle patterns
            'min_child_samples': 10,  # Lower to catch rare fraud
            'subsample': 0.8,
            'subsample_freq': 1,
            'colsample_bytree': 0.8,
            'reg_alpha': 0.1,  # L1 regularization
            'reg_lambda': 0.1,  # L2 regularization
            'min_split_gain': 0.01,
            'scale_pos_weight': scale_pos_weight * 2.0,  # Extra boost for fraud class
            'random_state': random_state,
            'verbose': -1
        }
        
        print("\nTraining UPI Fraud Detection Model (LightGBM)...")
        print("  Optimized Parameters for Indian UPI Patterns:")
        for key, val in params.items():
            if key not in ['verbose', 'random_state']:
                print(f"    {key}: {val}")
        
        # Create datasets
        train_data = lgb.Dataset(X_train, label=y_train)
        test_data = lgb.Dataset(X_test, label=y_test, reference=train_data)
        
        # Train with early stopping
        evals_result = {}
        self.model = lgb.train(
            params,
            train_data,
            num_boost_round=2000,
            valid_sets=[train_data, test_data],
            valid_names=['train', 'test'],
            callbacks=[
                lgb.early_stopping(stopping_rounds=100, verbose=False),
                lgb.log_evaluation(period=200),
                lgb.record_evaluation(evals_result)
            ]
        )
        
        print(f"\nTraining complete!")
        print(f"  Best iteration: {self.model.best_iteration}")
        print(f"  Best AUC: {evals_result['test']['auc'][self.model.best_iteration-1]:.4f}")
        
        # Optimize threshold
        y_pred_proba = self.model.predict(X_test)
        self.optimize_threshold(y_test, y_pred_proba)
        
        return X_train, X_test, y_train, y_test
    
    def evaluate_model(self, X_test, y_test):
        """Comprehensive model evaluation for UPI fraud detection"""
        
        print("\nEvaluating UPI fraud detection model...")
        
        # Get predictions with optimized threshold
        y_pred_proba = self.model.predict(X_test)
        y_pred = (y_pred_proba >= self.best_threshold).astype(int)
        y_pred_default = (y_pred_proba >= 0.5).astype(int)
        
        # Calculate metrics
        accuracy = accuracy_score(y_test, y_pred)
        precision = precision_score(y_test, y_pred, zero_division=0)
        recall = recall_score(y_test, y_pred, zero_division=0)
        f1 = f1_score(y_test, y_pred, zero_division=0)
        auc = roc_auc_score(y_test, y_pred_proba)
        pr_auc = average_precision_score(y_test, y_pred_proba)
        
        # Default threshold metrics
        accuracy_default = accuracy_score(y_test, y_pred_default)
        precision_default = precision_score(y_test, y_pred_default, zero_division=0)
        recall_default = recall_score(y_test, y_pred_default, zero_division=0)
        f1_default = f1_score(y_test, y_pred_default, zero_division=0)
        
        # Confusion matrix
        cm = confusion_matrix(y_test, y_pred)
        tn, fp, fn, tp = cm.ravel()
        
        # Store metrics
        self.metrics = {
            'model_type': 'UPI_Fraud_Detection',
            'threshold': float(self.best_threshold),
            'accuracy': float(accuracy),
            'precision': float(precision),
            'recall': float(recall),
            'f1_score': float(f1),
            'auc': float(auc),
            'pr_auc': float(pr_auc),
            'confusion_matrix': {
                'true_negative': int(tn),
                'false_positive': int(fp),
                'false_negative': int(fn),
                'true_positive': int(tp)
            },
            'default_threshold_metrics': {
                'threshold': 0.5,
                'accuracy': float(accuracy_default),
                'precision': float(precision_default),
                'recall': float(recall_default),
                'f1_score': float(f1_default)
            },
            'trained_at': datetime.now().isoformat(),
            'num_features': len(self.feature_columns),
            'best_iteration': self.model.best_iteration
        }
        
        # Print results
        print("\n" + "="*70)
        print("UPI FRAUD DETECTION MODEL - EVALUATION RESULTS")
        print("="*70)
        print(f"\nOPTIMIZED THRESHOLD: {self.best_threshold:.2f}")
        print("-" * 70)
        print(f"Accuracy:  {accuracy*100:.2f}% (vs {accuracy_default*100:.2f}% at 0.5)")
        print(f"Precision: {precision*100:.2f}% (vs {precision_default*100:.2f}% at 0.5)")
        print(f"Recall:    {recall*100:.2f}% (vs {recall_default*100:.2f}% at 0.5)")
        print(f"F1 Score:  {f1*100:.2f}% (vs {f1_default*100:.2f}% at 0.5)")
        print(f"AUC-ROC:   {auc:.4f}")
        print(f"PR-AUC:    {pr_auc:.4f}")
        
        print(f"\nConfusion Matrix (Threshold: {self.best_threshold:.2f}):")
        print(f"  True Negatives:  {tn:>4} (Correctly identified legitimate UPI)")
        print(f"  False Positives: {fp:>4} (Legitimate flagged as fraud)")
        print(f"  False Negatives: {fn:>4} (Fraud missed - CRITICAL for UPI)")
        print(f"  True Positives:  {tp:>4} (Successfully caught fraud)")
        
        # Calculate fraud detection rate (most important for UPI)
        if (tp + fn) > 0:
            fraud_detection_rate = tp / (tp + fn) * 100
            print(f"\nFraud Detection Rate: {fraud_detection_rate:.1f}% (caught {tp}/{tp+fn} frauds)")
        
        # False positive rate
        if (tn + fp) > 0:
            false_positive_rate = fp / (tn + fp) * 100
            print(f"False Positive Rate: {false_positive_rate:.2f}% (flagged {fp}/{tn+fp} legitimate)")
        
        print("="*70)
        
        # Detailed classification report
        print(f"\nDetailed Classification Report (Threshold: {self.best_threshold:.2f}):")
        print(classification_report(y_test, y_pred, target_names=['Legitimate', 'Fraud']))
        
        # Feature importance
        self.print_feature_importance()
    
    def print_feature_importance(self):
        """Print feature importance for UPI fraud detection"""
        
        importance = self.model.feature_importance(importance_type='gain')
        feature_importance = pd.DataFrame({
            'feature': self.feature_columns,
            'importance': importance
        }).sort_values('importance', ascending=False)
        
        print("\nTop UPI Fraud Detection Features (by importance):")
        print("-" * 70)
        for idx, row in feature_importance.iterrows():
            bar_length = int(row['importance'] / feature_importance['importance'].max() * 40)
            bar = '#' * bar_length
            print(f"  {row['feature']:<35} {bar} {row['importance']:>10.0f}")
    
    def save_model(self, model_path='model_lgbm.joblib', metrics_path='metrics_lgbm.json'):
        """Save UPI fraud detection model with metadata"""
        
        print(f"\nSaving UPI fraud detection model to {model_path}...")
        
        # Save model with all metadata
        model_data = {
            'model': self.model,
            'feature_columns': self.feature_columns,
            'categorical_mappings': self.categorical_mappings,
            'best_threshold': self.best_threshold,
            'model_type': 'UPI_Fraud_Detection',
            'version': '1.0_india_upi'
        }
        joblib.dump(model_data, model_path)
        print("Model saved with UPI-optimized threshold")
        
        # Save metrics
        print(f"Saving metrics to {metrics_path}...")
        with open(metrics_path, 'w') as f:
            json.dump(self.metrics, f, indent=2)
        print("Metrics saved")
    
    def run_full_pipeline(self, model_path='model_lgbm.joblib', metrics_path='metrics_lgbm.json'):
        """Execute the complete UPI fraud detection training pipeline"""
        
        print("\n" + "="*70)
        print("INDIAN UPI FRAUD DETECTION - MODEL TRAINING PIPELINE")
        print("="*70)
        
        # Load and preprocess with UPI features
        X, y, df = self.load_and_preprocess_data()
        
        # Train UPI fraud detection model
        X_train, X_test, y_train, y_test = self.train_model(X, y)
        
        # Evaluate
        self.evaluate_model(X_test, y_test)
        
        # Save
        self.save_model(model_path=model_path, metrics_path=metrics_path)
        
        print("\nUPI fraud detection training complete!")
        print("="*70 + "\n")


def main():
    parser = argparse.ArgumentParser(
        description='Train LightGBM model for Indian UPI fraud detection'
    )
    parser.add_argument(
        '--csv',
        type=str,
        default='data/upi_transactions.csv',
        help='Path to UPI training data CSV'
    )
    parser.add_argument(
        '--model-output',
        type=str,
        default='model_lgbm.joblib',
        help='Path to save trained model'
    )
    parser.add_argument(
        '--metrics-output',
        type=str,
        default='metrics_lgbm.json',
        help='Path to save metrics JSON'
    )
    
    args = parser.parse_args()
    
    # Create UPI fraud detection trainer and run
    trainer = UPIFraudDetectionTrainer(args.csv)
    trainer.run_full_pipeline(model_path=args.model_output, metrics_path=args.metrics_output)


if __name__ == '__main__':
    main()
