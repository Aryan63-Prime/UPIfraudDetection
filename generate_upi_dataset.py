"""
Indian UPI Transaction Dataset Generator

Generates realistic UPI transaction data with both legitimate and fraudulent patterns.
Specific to India's digital payment ecosystem.
"""

import random
import csv
from datetime import datetime, timedelta
import argparse


class UPITransactionGenerator:
    """Generates synthetic UPI transaction data with Indian payment patterns"""
    
    # UPI Payment Apps in India
    PAYMENT_APPS = [
        'PhonePe', 'GooglePay', 'Paytm', 'BHIM', 'AmazonPay', 
        'WhatsAppPay', 'MobiKwik', 'Freecharge'
    ]
    
    # Transaction Types
    TRANSACTION_TYPES = [
        'P2P',  # Person to Person
        'P2M',  # Person to Merchant
        'Bill_Payment',
        'Mobile_Recharge',
        'Merchant_Payment'
    ]
    
    # Merchant categories for P2M transactions
    MERCHANT_CATEGORIES = [
        'Grocery', 'Restaurant', 'Online_Shopping', 'Pharmacy',
        'Petrol_Pump', 'Clothing', 'Electronics', 'Food_Delivery',
        'Cab_Service', 'Movie_Ticket', 'Utility_Bill', 'DTH_Recharge'
    ]
    
    # Indian cities for location
    CITIES = [
        'Mumbai', 'Delhi', 'Bangalore', 'Hyderabad', 'Chennai',
        'Kolkata', 'Pune', 'Ahmedabad', 'Jaipur', 'Lucknow',
        'Surat', 'Chandigarh', 'Indore', 'Nagpur', 'Kochi'
    ]
    
    # Common Indian names for UPI IDs
    NAMES = [
        'aryan', 'aditya', 'himshikha', 'sneha', 'vivek', 'anjali', 'rohit', 'neha',
        'karan', 'pooja', 'aditya', 'kavya', 'arjun', 'divya', 'varun', 'shreya',
        'nikhil', 'riya', 'sanjay', 'megha', 'deepak', 'swati', 'vishal', 'nikita'
    ]
    
    # Banks in India
    BANKS = [
        'sbi', 'hdfc', 'icici', 'axis', 'kotak', 'pnb', 'bob', 'canara', 'paytm', 'ybl'
    ]
    
    def __init__(self, fraud_ratio=0.001):  # 0.1% fraud ratio (realistic for UPI)
        """
        Initialize UPI transaction generator
        
        Args:
            fraud_ratio: Percentage of fraudulent transactions (default 0.001 = 0.1%)
        """
        self.fraud_ratio = fraud_ratio
        self.transaction_counter = 0
        
    def generate_upi_id(self):
        """Generate realistic Indian UPI ID"""
        name = random.choice(self.NAMES)
        number = random.randint(1, 9999)
        bank = random.choice(self.BANKS)
        return f"{name}{number}@{bank}"
    
    def generate_legitimate_transaction(self, user_id):
        """Generate a legitimate UPI transaction with normal Indian patterns"""
        
        transaction_type = random.choice(self.TRANSACTION_TYPES)
        payment_app = random.choice(self.PAYMENT_APPS)
        
        # Amount patterns based on transaction type
        if transaction_type == 'P2P':
            # Small personal transfers are very common
            if random.random() < 0.7:
                amount = round(random.uniform(10, 500), 2)  # ₹10-500
            else:
                amount = round(random.uniform(500, 5000), 2)  # ₹500-5000
            merchant_category = 'P2P_Transfer'
            
        elif transaction_type == 'Mobile_Recharge':
            # Fixed recharge amounts
            amount = random.choice([99, 149, 199, 299, 399, 499, 599, 999])
            merchant_category = 'Mobile_Recharge'
            
        elif transaction_type == 'Bill_Payment':
            amount = round(random.uniform(200, 3000), 2)
            merchant_category = 'Utility_Bill'
            
        else:  # P2M or Merchant_Payment
            merchant_category = random.choice(self.MERCHANT_CATEGORIES)
            if merchant_category in ['Grocery', 'Restaurant', 'Food_Delivery']:
                amount = round(random.uniform(50, 1500), 2)
            elif merchant_category in ['Electronics', 'Clothing']:
                amount = round(random.uniform(500, 15000), 2)
            else:
                amount = round(random.uniform(100, 2000), 2)
        
        # Legitimate transactions have high trust scores
        device_trust_score = round(random.uniform(0.6, 1.0), 2)
        
        # Normal age distribution in India
        user_age = random.randint(18, 65)
        
        # Account age (days since UPI registration)
        account_age = random.randint(30, 1825)  # 1 month to 5 years
        
        # Transaction time (realistic patterns)
        hour = random.choices(
            range(0, 24),
            weights=[2,1,1,1,2,5,10,15,20,20,18,16,15,14,16,18,20,22,20,15,12,8,5,3]
        )[0]  # More transactions during daytime
        
        # SIM swap - very rare for legitimate
        sim_swap_recent = random.random() < 0.001  # 0.1% chance
        
        # Location
        city = random.choice(self.CITIES)
        
        # Transaction velocity (legit users don't spam)
        transactions_last_hour = random.randint(0, 3)
        
        return {
            'transaction_id': f'UPI{self.transaction_counter:010d}',
            'sender_upi_id': self.generate_upi_id(),
            'recipient_upi_id': self.generate_upi_id(),
            'amount': amount,
            'transaction_type': transaction_type,
            'merchant_category': merchant_category,
            'payment_app': payment_app,
            'device_trust_score': device_trust_score,
            'user_age': user_age,
            'account_age_days': account_age,
            'sim_swap_recent': sim_swap_recent,
            'city': city,
            'transaction_hour': hour,
            'transactions_last_hour': transactions_last_hour,
            'label': 0  # Legitimate
        }
    
    def generate_fraudulent_transaction(self, user_id):
        """Generate a fraudulent UPI transaction with suspicious patterns"""
        
        fraud_type = random.random()
        
        if fraud_type < 0.25:  # SIM Swap Fraud (increased from 0.3)
            amount = round(random.uniform(8000, 50000), 2)  # Higher amounts
            device_trust_score = round(random.uniform(0.0, 0.25), 2)  # Lower trust
            sim_swap_recent = True
            account_age_days = random.randint(180, 1000)  # Older account compromised
            transactions_last_hour = random.randint(6, 20)  # Very high velocity
            
        elif fraud_type < 0.45:  # Phishing/Social Engineering (increased)
            amount = round(random.uniform(1500, 15000), 2)  # Higher amounts
            device_trust_score = round(random.uniform(0.1, 0.4), 2)  # Lower trust
            sim_swap_recent = random.random() < 0.4  # Higher chance of SIM swap
            account_age_days = random.randint(1, 25)  # Very new account
            transactions_last_hour = random.randint(2, 8)  # Moderate velocity
            
        elif fraud_type < 0.65:  # Mule Account Pattern (increased)
            amount = round(random.uniform(3000, 30000), 2)  # Higher amounts
            device_trust_score = round(random.uniform(0.05, 0.35), 2)  # Very low trust
            sim_swap_recent = random.random() < 0.25
            account_age_days = random.randint(5, 60)  # Recently created
            transactions_last_hour = random.randint(15, 40)  # Extremely high velocity
            
        elif fraud_type < 0.85:  # Round Amount Fraud (bot pattern)
            amount = random.choice([1000, 2000, 5000, 10000, 15000, 20000, 25000, 50000])  # More round amounts
            device_trust_score = round(random.uniform(0.10, 0.40), 2)
            sim_swap_recent = random.random() < 0.20
            account_age_days = random.randint(3, 45)  # Very new accounts
            transactions_last_hour = random.randint(10, 25)  # High velocity
            
        else:  # Account Takeover Fraud (NEW fraud type)
            amount = round(random.uniform(10000, 45000), 2)  # Large amounts
            device_trust_score = round(random.uniform(0.0, 0.20), 2)  # Very low trust
            sim_swap_recent = random.random() < 0.6  # High chance of SIM swap
            account_age_days = random.randint(200, 800)  # Mature account taken over
            transactions_last_hour = random.randint(5, 12)  # Sudden spike in activity
        
        transaction_type = random.choice(['P2P', 'P2P', 'P2M', 'Merchant_Payment'])  # More P2P for fraud
        merchant_category = random.choice(self.MERCHANT_CATEGORIES) if transaction_type != 'P2P' else 'P2P_Transfer'
        payment_app = random.choice(self.PAYMENT_APPS)
        user_age = random.randint(18, 40)  # Fraudsters often target younger users
        city = random.choice(self.CITIES)
        
        # Fraud often happens at unusual hours (more weight on night time)
        hour = random.choices(
            range(0, 24),
            weights=[20,18,15,12,10,8,5,4,6,8,6,5,4,5,6,7,9,10,9,7,10,15,18,22]
        )[0]  # Heavy weight on late night/early morning
        
        return {
            'transaction_id': f'UPI{self.transaction_counter:010d}',
            'sender_upi_id': self.generate_upi_id(),
            'recipient_upi_id': self.generate_upi_id(),
            'amount': amount,
            'transaction_type': transaction_type,
            'merchant_category': merchant_category,
            'payment_app': payment_app,
            'device_trust_score': device_trust_score,
            'user_age': user_age,
            'account_age_days': account_age_days,
            'sim_swap_recent': sim_swap_recent,
            'city': city,
            'transaction_hour': hour,
            'transactions_last_hour': transactions_last_hour,
            'label': 1  # Fraud
        }
    
    def generate_dataset(self, num_transactions, start_date=None):
        """Generate a complete UPI dataset"""
        
        if start_date is None:
            start_date = datetime.now() - timedelta(days=30)
        
        transactions = []
        num_fraud = int(num_transactions * self.fraud_ratio)
        num_legit = num_transactions - num_fraud
        
        print(f"Generating {num_legit} legitimate and {num_fraud} fraudulent transactions...")
        
        # Generate legitimate transactions
        for i in range(num_legit):
            user_id = random.randint(1, 10000)
            txn = self.generate_legitimate_transaction(user_id)
            
            # Add timestamp
            time_offset = timedelta(
                minutes=random.randint(0, 30 * 24 * 60)
            )
            txn['timestamp'] = (start_date + time_offset).strftime('%Y-%m-%d %H:%M:%S')
            
            transactions.append(txn)
            self.transaction_counter += 1
        
        # Generate fraudulent transactions
        for i in range(num_fraud):
            user_id = random.randint(1, 10000)
            txn = self.generate_fraudulent_transaction(user_id)
            
            time_offset = timedelta(
                minutes=random.randint(0, 30 * 24 * 60)
            )
            txn['timestamp'] = (start_date + time_offset).strftime('%Y-%m-%d %H:%M:%S')
            
            transactions.append(txn)
            self.transaction_counter += 1
        
        # Shuffle and sort
        random.shuffle(transactions)
        transactions.sort(key=lambda x: x['timestamp'])
        
        return transactions


def save_to_csv(transactions, filename):
    """Save UPI transactions to CSV file"""
    
    fieldnames = [
        'transaction_id', 'timestamp', 'sender_upi_id', 'recipient_upi_id',
        'amount', 'transaction_type', 'merchant_category', 'payment_app',
        'device_trust_score', 'user_age', 'account_age_days', 'sim_swap_recent',
        'city', 'transaction_hour', 'transactions_last_hour', 'label'
    ]
    
    with open(filename, 'w', newline='', encoding='utf-8') as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        
        for txn in transactions:
            txn_copy = txn.copy()
            txn_copy['sim_swap_recent'] = str(txn['sim_swap_recent']).lower()
            writer.writerow(txn_copy)
    
    print(f"Saved {len(transactions)} transactions to {filename}")


def print_statistics(transactions):
    """Print dataset statistics"""
    
    total = len(transactions)
    fraud = sum(1 for t in transactions if t['label'] == 1)
    legit = total - fraud
    
    avg_amount = sum(t['amount'] for t in transactions) / total
    fraud_avg = sum(t['amount'] for t in transactions if t['label'] == 1) / fraud if fraud > 0 else 0
    legit_avg = sum(t['amount'] for t in transactions if t['label'] == 0) / legit if legit > 0 else 0
    
    print("\n" + "="*60)
    print("UPI TRANSACTION DATASET STATISTICS")
    print("="*60)
    print(f"Total Transactions: {total:,}")
    print(f"Legitimate: {legit:,} ({legit/total*100:.1f}%)")
    print(f"Fraudulent: {fraud:,} ({fraud/total*100:.2f}%)")
    print(f"\nAverage Amount:")
    print(f"  Overall: Rs.{avg_amount:,.2f}")
    print(f"  Legitimate: Rs.{legit_avg:,.2f}")
    print(f"  Fraudulent: Rs.{fraud_avg:,.2f}")
    
    # Payment app distribution
    apps = {}
    for t in transactions:
        app = t['payment_app']
        apps[app] = apps.get(app, 0) + 1
    print(f"\nTop Payment Apps:")
    for app, count in sorted(apps.items(), key=lambda x: x[1], reverse=True)[:5]:
        print(f"  {app}: {count} ({count/total*100:.1f}%)")
    
    print("="*60 + "\n")


def main():
    parser = argparse.ArgumentParser(
        description='Generate synthetic Indian UPI fraud detection dataset'
    )
    parser.add_argument(
        '--n', 
        type=int, 
        default=1000,
        help='Number of transactions to generate (default: 1000)'
    )
    parser.add_argument(
        '--fraud-ratio',
        type=float,
        default=0.05,  # 5% fraud ratio for robust testing
        help='Ratio of fraudulent transactions (default: 0.05 = 5%%)'
    )
    parser.add_argument(
        '--output',
        type=str,
        default='data/upi_transactions.csv',
        help='Output CSV file path (default: data/upi_transactions.csv)'
    )
    
    args = parser.parse_args()
    
    print(f"\nGenerating {args.n} UPI transactions with {args.fraud_ratio*100}% fraud ratio...")
    
    # Create data directory if it doesn't exist
    import os
    os.makedirs('data', exist_ok=True)
    
    # Generate dataset
    generator = UPITransactionGenerator(fraud_ratio=args.fraud_ratio)
    transactions = generator.generate_dataset(args.n)
    
    # Print statistics
    print_statistics(transactions)
    
    # Save to file
    save_to_csv(transactions, args.output)
    
    print(f"\nDataset generation complete.")
    print(f"Output file: {args.output}")


if __name__ == '__main__':
    main()
