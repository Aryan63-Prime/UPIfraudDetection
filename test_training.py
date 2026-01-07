"""
Simple test script for LightGBM training

Validates that the training pipeline works correctly
"""

import os
import sys
import json
import subprocess
from pathlib import Path


def test_data_generation():
    """Test that dataset generator works"""
    print("Testing dataset generation...")

    Path("data").mkdir(parents=True, exist_ok=True)
    out_csv = Path("data") / "test_data.csv"

    cmd = [
        sys.executable,
        "generate_upi_dataset.py",
        "--n",
        "200",
        "--fraud-ratio",
        "0.05",
        "--output",
        str(out_csv),
    ]
    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.returncode != 0:
        raise AssertionError(
            "Dataset generation failed:\n"
            + (result.stdout or "")
            + (result.stderr or "")
        )

    assert out_csv.exists(), "Dataset not created"
    
    # Check file has content
    with out_csv.open('r', encoding='utf-8') as f:
        lines = f.readlines()
        assert len(lines) > 1, "Dataset is empty"
        assert 'transaction_id' in lines[0], "Header missing"
    
    print("Dataset generation test passed")


def test_model_training():
    """Test that model training works"""
    print("\nTesting model training...")

    test_csv = Path("data") / "test_data.csv"
    model_out = Path("data") / "test_model_lgbm.joblib"
    metrics_out = Path("data") / "test_metrics_lgbm.json"

    cmd = [
        sys.executable,
        "train_upi_lgbm.py",
        "--csv",
        str(test_csv),
        "--model-output",
        str(model_out),
        "--metrics-output",
        str(metrics_out),
    ]
    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.returncode != 0:
        raise AssertionError(
            "Model training failed:\n"
            + (result.stdout or "")
            + (result.stderr or "")
        )
    
    assert model_out.exists(), "Model not created"
    assert metrics_out.exists(), "Metrics not created"
    
    # Check metrics are valid
    with metrics_out.open('r', encoding='utf-8') as f:
        metrics = json.load(f)
        assert 'accuracy' in metrics, "Accuracy metric missing"
        assert 'auc' in metrics, "AUC metric missing"
        assert 'pr_auc' in metrics, "PR-AUC metric missing"
        assert 0 <= metrics['accuracy'] <= 1, "Invalid accuracy value"
    
    print("Model training test passed")
    
    # Cleanup
    model_out.unlink(missing_ok=True)
    metrics_out.unlink(missing_ok=True)
    test_csv.unlink(missing_ok=True)


def main():
    print("="*60)
    print("LIGHTGBM TRAINING VALIDATION TESTS")
    print("="*60)
    
    try:
        test_data_generation()
        test_model_training()
        
        print("\n" + "="*60)
        print("✅ ALL TESTS PASSED!")
        print("="*60)
        
    except AssertionError as e:
        print(f"\n❌ TEST FAILED: {e}")
        sys.exit(1)
    except Exception as e:
        print(f"\n❌ UNEXPECTED ERROR: {e}")
        sys.exit(1)


if __name__ == '__main__':
    main()
