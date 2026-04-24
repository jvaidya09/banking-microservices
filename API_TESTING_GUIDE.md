# Banking Microservices - API Testing Guide

## 📝 cURL Examples for Testing All Endpoints

### Prerequisites
```bash
# Ensure services are running
docker-compose up -d

# Wait for services to be healthy
sleep 15

# Verify services are up
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
```

---

## 🏦 Account Service (Port 8081)

### 1. Create Account

```bash
curl -X POST http://localhost:8081/api/accounts/create \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST001",
    "accountType": "SAVINGS",
    "initialBalance": 10000.00,
    "currency": "USD"
  }' | jq .

# Response:
# {
#   "id": "uuid-string",
#   "accountNumber": "ACC1234567890",
#   "accountType": "SAVINGS",
#   "balance": 10000.00,
#   "currency": "USD",
#   "status": "ACTIVE"
# }
```

### 2. Get Account Details

```bash
# Replace with actual account number from creation response
ACCOUNT_NUM="ACC1234567890"

curl -X GET http://localhost:8081/api/accounts/$ACCOUNT_NUM | jq .
```

### 3. Get All Customer Accounts

```bash
curl -X GET http://localhost:8081/api/accounts/customer/CUST001 | jq .

# Response:
# [
#   {
#     "id": "uuid-string",
#     "accountNumber": "ACC1234567890",
#     ...
#   }
# ]
```

### 4. Deposit Money

```bash
curl -X POST "http://localhost:8081/api/accounts/ACC1234567890/deposit?amount=5000.00" | jq .

# Response shows updated balance: 15000.00
```

### 5. Withdraw Money

```bash
curl -X POST "http://localhost:8081/api/accounts/ACC1234567890/withdraw?amount=2000.00" | jq .

# Response shows updated balance: 13000.00
```

### 6. Insufficient Balance Error

```bash
curl -X POST "http://localhost:8081/api/accounts/ACC1234567890/withdraw?amount=20000.00" | jq .

# Response:
# HTTP/1.1 400 Bad Request
# {
#   "error": "Insufficient balance"
# }
```

---

## 💳 Transaction Service (Port 8082)

### 1. Create Deposit Transaction

```bash
curl -X POST http://localhost:8082/api/transactions/create \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "ACC1234567890",
    "transactionType": "DEPOSIT",
    "amount": 1000.00,
    "currency": "USD",
    "description": "Salary deposit"
  }' | jq .

# Response:
# {
#   "id": "uuid",
#   "accountNumber": "ACC1234567890",
#   "transactionType": "DEPOSIT",
#   "amount": 1000.00,
#   "currency": "USD",
#   "status": "PENDING",
#   "description": "Salary deposit",
#   "referenceNumber": "TXN1234567890",
#   "transactionDate": "2026-04-22T10:30:00"
# }
```

### 2. Create Withdrawal Transaction

```bash
curl -X POST http://localhost:8082/api/transactions/create \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "ACC1234567890",
    "transactionType": "WITHDRAWAL",
    "amount": 500.00,
    "currency": "USD",
    "description": "ATM withdrawal"
  }' | jq .
```

### 3. Get Account Transactions

```bash
curl -X GET http://localhost:8082/api/transactions/account/ACC1234567890 | jq .

# Response:
# [
#   {
#     "id": "uuid",
#     "accountNumber": "ACC1234567890",
#     "transactionType": "DEPOSIT",
#     "amount": 1000.00,
#     "status": "PENDING",
#     ...
#   },
#   ...
# ]
```

### 4. Get Transaction by Reference

```bash
curl -X GET http://localhost:8082/api/transactions/TXN1234567890 | jq .
```

### 5. Update Transaction Status

```bash
# First create a transaction to get the ID
TXN_ID="<transaction-id-from-creation>"

# Update status to COMPLETED
curl -X PUT "http://localhost:8082/api/transactions/$TXN_ID/status?status=COMPLETED" | jq .

# Response shows updated status: "COMPLETED"
```

### 6. Update to Failed Status

```bash
curl -X PUT "http://localhost:8082/api/transactions/$TXN_ID/status?status=FAILED" | jq .
```

---

## 📧 Notification Service (Port 8083)

**Note**: Notification service has **no REST endpoints**. It only listens to Kafka events and JMS messages.

### Monitor Kafka Events

```bash
# Watch events in real-time
docker exec banking-kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic banking-events \
  --from-beginning

# You'll see JSON messages like:
# {"id":"uuid","accountNumber":"ACC1234567890","status":"ACTIVE",...}
```

### Monitor JMS Queue (ActiveMQ Web Console)

```bash
# Access ActiveMQ web console
# URL: http://localhost:8161
# Login: admin/admin

# Navigate to: Queues → transaction.queue → View Messages
```

### Monitor Notification MongoDB

```bash
docker exec -it mongodb-notifications mongosh

# In mongosh shell:
> use banking_notifications
> db.notifications.find().pretty()
```

---

## 🔗 Complete Workflow - Fund Transfer Simulation

```bash
#!/bin/bash

echo "=== Banking Microservices Workflow Test ==="

# 1. Create two accounts
echo "Step 1: Creating accounts..."
ACCOUNT1=$(curl -s -X POST http://localhost:8081/api/accounts/create \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST001",
    "accountType": "SAVINGS",
    "initialBalance": 10000,
    "currency": "USD"
  }' | jq -r '.accountNumber')

ACCOUNT2=$(curl -s -X POST http://localhost:8081/api/accounts/create \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST002",
    "accountType": "SAVINGS",
    "initialBalance": 5000,
    "currency": "USD"
  }' | jq -r '.accountNumber')

echo "Account 1: $ACCOUNT1"
echo "Account 2: $ACCOUNT2"

# 2. Deposit money to account 1
echo -e "\nStep 2: Depositing money..."
curl -s -X POST "http://localhost:8081/api/accounts/$ACCOUNT1/deposit?amount=5000" \
  | jq '.balance'

# 3. Create transaction from account 1
echo -e "\nStep 3: Creating transaction..."
TXN=$(curl -s -X POST http://localhost:8082/api/transactions/create \
  -H "Content-Type: application/json" \
  -d "{
    \"accountNumber\": \"$ACCOUNT1\",
    \"transactionType\": \"WITHDRAWAL\",
    \"amount\": 1000,
    \"currency\": \"USD\",
    \"description\": \"Transfer to Account 2\"
  }" | jq -r '.referenceNumber')

echo "Transaction Reference: $TXN"

# 4. Get transaction details
echo -e "\nStep 4: Transaction details..."
curl -s -X GET http://localhost:8082/api/transactions/$TXN \
  | jq '{transactionType, amount, status, referenceNumber}'

# 5. Update transaction status
echo -e "\nStep 5: Completing transaction..."
curl -s -X PUT "http://localhost:8082/api/transactions/$(curl -s -X GET http://localhost:8082/api/transactions/$TXN | jq -r '.id')/status?status=COMPLETED" \
  | jq '.status'

# 6. Check final balances
echo -e "\nStep 6: Final balances..."
echo "Account 1 balance:"
curl -s -X GET http://localhost:8081/api/accounts/$ACCOUNT1 | jq '.balance'

echo "Account 2 balance:"
curl -s -X GET http://localhost:8081/api/accounts/$ACCOUNT2 | jq '.balance'

echo -e "\n=== Workflow Complete ==="
```

---

## 📊 Monitoring & Debugging

### Check Service Health

```bash
# Account Service
curl -s http://localhost:8081/actuator/health | jq .

# Transaction Service
curl -s http://localhost:8082/actuator/health | jq .

# Notification Service
curl -s http://localhost:8083/actuator/health | jq .
```

### View Metrics

```bash
# Account Service Metrics
curl -s http://localhost:8081/actuator/metrics | jq .

# Specific metric (e.g., JVM memory)
curl -s http://localhost:8081/actuator/metrics/jvm.memory.used | jq .
```

### Check Kafka Topics

```bash
# List all topics
docker exec banking-kafka kafka-topics \
  --bootstrap-server localhost:9092 \
  --list

# Describe topic
docker exec banking-kafka kafka-topics \
  --bootstrap-server localhost:9092 \
  --describe \
  --topic banking-events

# Consumer groups
docker exec banking-kafka kafka-consumer-groups \
  --bootstrap-server localhost:9092 \
  --list
```

### MongoDB Query Examples

```bash
# Connect to MongoDB
docker exec -it mongodb-accounts mongosh

# In mongosh:
use banking_accounts
db.accounts.find()
db.accounts.findOne({accountNumber: "ACC1234567890"})
db.accounts.find({status: "ACTIVE"})
db.accounts.aggregate([{$group: {_id: null, total: {$sum: "$balance"}}}])
```

### View Logs

```bash
# All services
docker-compose logs -f

# Specific service
docker-compose logs -f account-service
docker-compose logs -f transaction-service
docker-compose logs -f notification-service

# Last 100 lines
docker-compose logs --tail=100 account-service
```

---

## ⚠️ Error Scenarios to Test

### 1. Non-existent Account

```bash
curl -X GET http://localhost:8081/api/accounts/INVALID123

# Expected: 400 Bad Request
# {
#   "error": "Account not found: INVALID123"
# }
```

### 2. Non-existent Transaction

```bash
curl -X GET http://localhost:8082/api/transactions/TXN_FAKE

# Expected: 400 Bad Request
# {
#   "error": "Transaction not found"
# }
```

### 3. Negative Amount

```bash
curl -X POST "http://localhost:8081/api/accounts/ACC1234567890/withdraw?amount=-100"

# Expected: Negative amount handling (depends on validation)
```

### 4. Service Down

```bash
# Stop notification service
docker-compose stop notification-service

# Account service should still work
curl -X GET http://localhost:8081/api/accounts/ACC1234567890

# But events won't be processed
# (Check Kafka topic for queued events)

# Restart service
docker-compose up -d notification-service
```

---

## 🧪 Load Testing with Apache JMeter

```bash
# Install JMeter
brew install jmeter  # macOS
# or download from https://jmeter.apache.org/

# Create test plan:
# 1. 10 threads
# 2. Ramp-up: 10 seconds
# 3. Loop count: 100
# 4. HTTP requests to:
#    - POST /api/accounts/create
#    - GET /api/accounts/{accountNumber}
#    - POST /api/transactions/create

# Run test
jmeter -n -t test-plan.jmx -l results.jtl -e -o report/
```

---

## 📈 Performance Benchmarks

```bash
# Test account creation throughput
ab -n 1000 -c 10 -p account-data.json \
  -T application/json \
  http://localhost:8081/api/accounts/create

# Test get account latency
ab -n 100 -c 5 \
  http://localhost:8081/api/accounts/ACC1234567890
```

---

## 🔍 Debugging Tips

1. **Enable Debug Logging**:
   - Update application.yml: `logging.level.com.banking: TRACE`
   - Restart service and check logs

2. **Check Kafka Lag**:
   ```bash
   docker exec banking-kafka kafka-consumer-groups \
     --bootstrap-server localhost:9092 \
     --group notification-service-group \
     --describe
   ```

3. **Monitor Database**:
   ```bash
   docker exec mongodb-accounts mongosh \
     --eval "db.accounts.stats()"
   ```

4. **Verify JMS Messages**:
   - Check ActiveMQ console at http://localhost:8161
   - Login: admin/admin
   - Navigate to Queues tab

---

## 📚 Useful Commands Cheat Sheet

```bash
# Docker Compose
docker-compose up -d                 # Start all
docker-compose down                  # Stop all
docker-compose logs -f               # Watch logs
docker-compose ps                    # List containers

# Kafka
kafka-topics                          # Manage topics
kafka-console-consumer               # Read messages
kafka-consumer-groups                # Consumer management

# MongoDB
mongosh                              # Interactive shell
db.collection.find()                 # Query documents

# cURL with JSON
curl -X POST url \
  -H "Content-Type: application/json" \
  -d '{"key": "value"}' \
  | jq .                             # Pretty print JSON
```

---

**Last Updated**: April 2026
**Version**: 1.0.0

