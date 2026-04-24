# Banking Microservices Platform

A production-ready, event-driven banking microservices platform built with **Spring Boot 3.4.4**, **Kafka**, **JMS (ActiveMQ)**, **MongoDB**, and **Docker**.

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────────────────────┐
│          API Gateway / Service Discovery             │
│              (Spring Cloud)                          │
└────────────┬─────────────────────┬──────────────────┘
             │                     │
    ┌────────▼─────────┐  ┌────────▼──────────────┐
    │  Account Service │  │ Transaction Service   │
    │  (Port 8081)     │  │ (Port 8082)          │
    └────────┬─────────┘  └────────┬──────────────┘
             │                     │
             └─────────┬───────────┘
                       │
            ┌──────────▼───────────┐
            │  Kafka (Event Bus)   │
            │  Topics:             │
            │  - banking-events    │
            │  - account-events    │
            │  - transaction-events│
            └──────────┬───────────┘
                       │
            ┌──────────▼───────────┐
            │  Notification Service│
            │  (Port 8083)         │
            │  - Email             │
            │  - JMS Queues        │
            └──────────────────────┘

Database Layer:
  - MongoDB (Account Service):       mongodb-accounts:27017
  - MongoDB (Transaction Service):   mongodb-transactions:27018
  - MongoDB (Notification Service):  mongodb-notifications:27019

Messaging:
  - Kafka:     kafka:9092
  - ActiveMQ:  activemq:61616

Configuration:
  - Config Server: config-server:8888
```

## 📋 Project Structure

```
banking-microservices/
├── pom.xml (Parent)
├── docker-compose.yml
├── README.md
├── AGENTS.md (AI Agent Guide)
│
├── account-service/
│   ├── pom.xml
│   ├── Dockerfile
│   ├── src/main/java/com/banking/account/
│   │   ├── AccountServiceApplication.java
│   │   ├── controller/AccountController.java
│   │   ├── service/AccountService.java
│   │   ├── repository/AccountRepository.java
│   │   ├── entity/Account.java
│   │   ├── dto/CreateAccountRequest.java
│   │   ├── dto/AccountResponse.java
│   │   └── config/KafkaConfig.java
│   └── src/main/resources/application.yml
│
├── transaction-service/
│   ├── pom.xml
│   ├── Dockerfile
│   ├── src/main/java/com/banking/transaction/
│   │   ├── TransactionServiceApplication.java
│   │   ├── controller/TransactionController.java
│   │   ├── service/TransactionService.java
│   │   ├── repository/TransactionRepository.java
│   │   ├── entity/Transaction.java
│   │   ├── dto/TransactionRequest.java
│   │   └── config/MessagingConfig.java
│   └── src/main/resources/application.yml
│
├── notification-service/
│   ├── pom.xml
│   ├── Dockerfile
│   ├── src/main/java/com/banking/notification/
│   │   ├── NotificationServiceApplication.java
│   │   ├── listener/EventListener.java
│   │   ├── service/EmailService.java
│   │   └── config/...
│   └── src/main/resources/application.yml
│
└── config-server/
    ├── pom.xml
    ├── Dockerfile
    ├── src/main/java/com/banking/config/
    │   └── ConfigServerApplication.java
    └── src/main/resources/application.yml
```

## 🚀 Quick Start

### Prerequisites
- Java 17+
- Maven 3.8+
- Docker & Docker Compose
- Git

### Local Setup (Without Docker)

#### 1. Start Infrastructure Services

```bash
# Install MongoDB locally or use Docker
docker run -d --name mongodb-accounts -p 27017:27017 mongo:7.0
docker run -d --name mongodb-transactions -p 27018:27017 mongo:7.0
docker run -d --name mongodb-notifications -p 27019:27017 mongo:7.0

# Install Kafka locally or use Docker
docker run -d --name zookeeper -p 2181:2181 confluentinc/cp-zookeeper:7.5.0 \
  -e ZOOKEEPER_CLIENT_PORT=2181

docker run -d --name kafka -p 9092:9092 \
  -e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 \
  -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://kafka:9092 \
  confluentinc/cp-kafka:7.5.0

# Start ActiveMQ
docker run -d --name activemq -p 61616:61616 -p 8161:8161 \
  webcenter/activemq:5.18.3
```

#### 2. Build and Run Services

```bash
# Build all services
mvn clean install

# Terminal 1: Account Service
cd account-service
mvn spring-boot:run

# Terminal 2: Transaction Service
cd transaction-service
mvn spring-boot:run

# Terminal 3: Notification Service
cd notification-service
mvn spring-boot:run

# Terminal 4: Config Server (optional)
cd config-server
mvn spring-boot:run
```

#### 3. Verify Services

```bash
# Check Account Service
curl http://localhost:8081/actuator/health

# Check Transaction Service
curl http://localhost:8082/actuator/health

# Check Notification Service
curl http://localhost:8083/actuator/health
```

### Docker Compose Setup (Recommended)

```bash
# Build and start all services with dependencies
docker-compose up -d

# View logs
docker-compose logs -f

# Stop all services
docker-compose down
```

## 📚 API Documentation

### Account Service (Port 8081)

#### Create Account
```bash
POST /api/accounts/create
Content-Type: application/json

{
  "customerId": "CUST001",
  "accountType": "SAVINGS",
  "initialBalance": 5000.00,
  "currency": "USD"
}
```

#### Get Account Details
```bash
GET /api/accounts/{accountNumber}
```

#### Get Customer Accounts
```bash
GET /api/accounts/customer/{customerId}
```

#### Deposit Money
```bash
POST /api/accounts/{accountNumber}/deposit?amount=1000.00
```

#### Withdraw Money
```bash
POST /api/accounts/{accountNumber}/withdraw?amount=500.00
```

### Transaction Service (Port 8082)

#### Create Transaction
```bash
POST /api/transactions/create
Content-Type: application/json

{
  "accountNumber": "ACC1234567890",
  "transactionType": "DEPOSIT",
  "amount": 1000.00,
  "currency": "USD",
  "description": "Salary deposit"
}
```

#### Get Account Transactions
```bash
GET /api/transactions/account/{accountNumber}
```

#### Get Transaction by Reference
```bash
GET /api/transactions/{referenceNumber}
```

#### Update Transaction Status
```bash
PUT /api/transactions/{transactionId}/status?status=COMPLETED
```

### Notification Service (Port 8083)

- **No REST endpoints** - Listens to Kafka events and JMS messages
- Sends email notifications asynchronously
- Receives messages from:
  - Kafka topic: `banking-events`
  - JMS queues: `transaction.queue`, `transaction.status.queue`

## 🔄 Event Flow

### Account Creation Flow
```
1. POST /api/accounts/create
   ↓
2. AccountService.createAccount()
   ↓
3. Account saved to MongoDB
   ↓
4. Event published to Kafka: "AccountCreatedEvent"
   ↓
5. NotificationService listens on Kafka
   ↓
6. Email notification sent asynchronously
```

### Transaction Processing Flow
```
1. POST /api/transactions/create
   ↓
2. TransactionService.createTransaction()
   ↓
3. Transaction saved to MongoDB (status: PENDING)
   ↓
4. Event published to Kafka: "TransactionCreatedEvent"
   ↓
5. Message sent to JMS: transaction.queue
   ↓
6. NotificationService consumes and processes
   ↓
7. Email notification sent
```

## 🔧 Configuration

### Environment Variables

```bash
# Email Configuration
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-app-password  # Gmail App Password

# Kafka
SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092

# MongoDB
SPRING_DATA_MONGODB_URI=mongodb://admin:password@host:port/database

# ActiveMQ
SPRING_ACTIVEMQ_BROKER_URL=tcp://activemq:61616
```

### Kafka Topics

**Auto-created topics:**
- `banking-events` - Main event bus for all banking events
- `account-service-group` - Consumer group for account service
- `transaction-service-group` - Consumer group for transaction service
- `notification-service-group` - Consumer group for notification service

### JMS Queues

- `transaction.queue` - Incoming transactions
- `transaction.status.queue` - Transaction status updates

## 📊 Technology Stack

| Component | Version | Purpose |
|-----------|---------|---------|
| Java | 17 | Runtime |
| Spring Boot | 3.4.4 | Framework |
| Spring Cloud | 2024.0.0 | Microservices |
| Kafka | 3.7.0 | Event streaming |
| ActiveMQ | 5.18.3 | JMS broker |
| MongoDB | 7.0 | NoSQL database |
| Docker | Latest | Containerization |
| Maven | 3.9.0 | Build tool |

## 🧪 Testing

### Manual Testing with cURL

```bash
# Create account
curl -X POST http://localhost:8081/api/accounts/create \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST001",
    "accountType": "SAVINGS",
    "initialBalance": 5000,
    "currency": "USD"
  }'

# Create transaction
curl -X POST http://localhost:8082/api/transactions/create \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "ACC1234567890",
    "transactionType": "DEPOSIT",
    "amount": 1000,
    "currency": "USD",
    "description": "Test deposit"
  }'

# Monitor Kafka events
docker exec banking-kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic banking-events \
  --from-beginning

# Monitor JMS queue
# Access ActiveMQ console at http://localhost:8161
```

## 🐛 Troubleshooting

### Services Won't Start
```bash
# Check logs
docker-compose logs -f account-service

# Verify databases are running
docker ps | grep mongodb

# Check port availability
netstat -an | grep LISTEN
```

### Kafka Connection Issues
```bash
# Verify Kafka is running
docker exec banking-kafka kafka-broker-api-versions \
  --bootstrap-server localhost:9092

# Test producer
docker exec banking-kafka kafka-console-producer \
  --broker-list localhost:9092 \
  --topic banking-events
```

### MongoDB Connection Issues
```bash
# Connect to MongoDB
docker exec -it mongodb-accounts mongosh

# Check databases
show databases;
```

## 📈 Scaling Considerations

- **Horizontal Scaling**: Deploy multiple instances of each service behind a load balancer
- **Kafka Partitioning**: Increase partitions for higher throughput
- **MongoDB Sharding**: Enable sharding for large datasets
- **Caching**: Add Redis for session/cache layer
- **Circuit Breakers**: Implement with Spring Cloud Circuit Breaker

## 🔐 Security Enhancements

- Implement JWT authentication on all endpoints
- Add Spring Security with OAuth2
- Encrypt sensitive data in transit and at rest
- Implement API rate limiting
- Add request validation and sanitization
- Use encrypted environment variables

## 📝 Future Enhancements

- [ ] API Gateway (Spring Cloud Gateway)
- [ ] Service Discovery (Eureka/Consul)
- [ ] Distributed Tracing (Sleuth + Zipkin)
- [ ] Circuit Breaker Pattern (Resilience4j)
- [ ] Centralized Logging (ELK Stack)
- [ ] Monitoring (Prometheus + Grafana)
- [ ] Saga Pattern for distributed transactions
- [ ] Payment Gateway Integration
- [ ] Multi-tenant support
- [ ] Analytics dashboard

## 📞 Support & Contributing

For issues, questions, or contributions, please refer to the project repository.

## 📄 License

MIT License - See LICENSE file for details.

---

**Created**: April 2026  
**Version**: 1.0.0  
**Maintained By**: Your Team

