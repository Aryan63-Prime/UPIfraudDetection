"""
Simple test script for LightGBM training

Validates that the training pipeline works correctly
"""

import os
import sys
import json


def test_data_generation():
    """Test that dataset generator works"""
    print("Testing dataset generation...")
    
    os.system('python generate_dataset.py --n 100 --output data/test_data.csv')
    
    assert os.path.exists('data/test_data.csv'), "Dataset not created"
    
    # Check file has content
    with open('data/test_data.csv', 'r') as f:
        lines = f.readlines()
        assert len(lines) > 1, "Dataset is empty"
        assert 'transaction_id' in lines[0], "Header missing"
    
    print("Dataset generation test passed")


def test_model_training():
    """Test that model training works"""
    print("\nTesting model training...")
    
    os.system('python train_lightgbm.py --csv data/test_data.csv --model-output test_model.joblib --metrics-output test_metrics.json')
    
    assert os.path.exists('test_model.joblib'), "Model not created"
    assert os.path.exists('test_metrics.json'), "Metrics not created"
    
    # Check metrics are valid
    with open('test_metrics.json', 'r') as f:
        metrics = json.load(f)
        assert 'accuracy' in metrics, "Accuracy metric missing"
        assert 'auc' in metrics, "AUC metric missing"
        assert 0 <= metrics['accuracy'] <= 1, "Invalid accuracy value"
    
    print("Model training test passed")
    
    # Cleanup
    os.remove('test_model.joblib')
    os.remove('test_metrics.json')
    os.remove('data/test_data.csv')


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
