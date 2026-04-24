# Banking Microservices - Project Summary & Architecture

## 📋 Project Overview

A **production-ready, event-driven banking microservices platform** demonstrating:
- ✅ Spring Boot 3.4.4 microservices architecture
- ✅ Apache Kafka for asynchronous event streaming
- ✅ ActiveMQ/JMS for reliable message queuing
- ✅ MongoDB for distributed NoSQL persistence
- ✅ Docker & Docker Compose for containerization
- ✅ Spring Cloud Config for centralized configuration
- ✅ Async email notifications via Spring Mail

## 🎯 Key Technologies

```
Java 17 + Spring Boot 3.4.4 + Spring Cloud (2024.0.0)
    ↓
Microservices: Account | Transaction | Notification | Config
    ↓
Messaging: Kafka (Event Bus) + ActiveMQ (Reliable Queues)
    ↓
Data: MongoDB (3 instances) + Spring Data MongoDB
    ↓
Container: Docker + Docker Compose
    ↓
Build: Maven 3.8+
```

## 🏛️ Microservices Architecture

### 1. Account Service (Port 8081)
**Purpose**: Manage customer bank accounts and balance operations

**Responsibilities**:
- Create/retrieve customer accounts
- Deposit and withdrawal operations
- Account balance management
- Publish account-related events to Kafka

**Technology Stack**:
- Spring Boot 3.4.4
- Spring Data MongoDB
- Spring Kafka (Producer)
- MongoDB: `banking_accounts`

**Key Classes**:
- `Account` (Entity/Document)
- `AccountService` (Business Logic)
- `AccountController` (REST API)
- `AccountRepository` (Data Access)

**Events Published**:
- `AccountCreatedEvent` - When account created
- `MoneyDepositedEvent` - When funds added
- `MoneyWithdrawnEvent` - When funds withdrawn

---

### 2. Transaction Service (Port 8082)
**Purpose**: Process and track all financial transactions

**Responsibilities**:
- Record transactions (deposit, withdrawal, transfer)
- Track transaction status lifecycle
- Publish and consume transaction events
- Send transactions to JMS queue for processing

**Technology Stack**:
- Spring Boot 3.4.4
- Spring Data MongoDB
- Spring Kafka (Producer & Consumer)
- Spring JMS with ActiveMQ
- MongoDB: `banking_transactions`

**Key Classes**:
- `Transaction` (Entity/Document)
- `TransactionService` (Business Logic)
- `TransactionController` (REST API)
- `TransactionRepository` (Data Access)

**Message Flow**:
- Create transaction → MongoDB save
- Publish `TransactionCreatedEvent` to Kafka
- Send message to JMS `transaction.queue`
- Update status → Kafka + JMS `transaction.status.queue`

---

### 3. Notification Service (Port 8083)
**Purpose**: Asynchronous event-driven notifications

**Responsibilities**:
- Listen to Kafka events from all services
- Consume JMS messages for transaction processing
- Send email notifications asynchronously
- Maintain audit trail in MongoDB

**Technology Stack**:
- Spring Boot 3.4.4
- Spring Data MongoDB
- Spring Kafka (Consumer only)
- Spring JMS with ActiveMQ (Listener)
- Spring Mail (JavaMailSender)
- @EnableAsync for non-blocking execution
- MongoDB: `banking_notifications`

**Key Classes**:
- `EventListener` (Kafka + JMS message listeners)
- `EmailService` (@Async email sender)
- `NotificationServiceApplication` (@EnableAsync, @EnableJms)

**Listeners**:
```
Kafka Topic: "banking-events" → EventListener.handleBankingEvent()
JMS Queue:   "transaction.queue" → EventListener.handleTransactionMessage()
JMS Queue:   "transaction.status.queue" → EventListener.handleTransactionStatusMessage()
```

---

### 4. Config Server (Port 8888)
**Purpose**: Centralized configuration management

**Responsibilities**:
- Provide centralized application properties
- Version control configuration via Git
- Dynamic property refresh for services
- External configuration management

**Technology Stack**:
- Spring Cloud Config Server
- Git repository backend (optional)
- YAML configuration format

**Note**: Optional in development, recommended for production deployments

---

## 🔄 Event-Driven Data Flow

### Account Creation Workflow
```
REST Request (POST /api/accounts/create)
    ↓
AccountController.createAccount()
    ↓
AccountService.createAccount()
    ├→ Create Account entity
    ├→ Set UUID, timestamps, status
    ├→ Save to MongoDB: banking_accounts
    └→ Publish to Kafka (AccountCreatedEvent)
         ↓
    NotificationService (Kafka Consumer)
         ├→ Receive AccountCreatedEvent
         ├→ Save to MongoDB: banking_notifications
         └→ Send email via EmailService (@Async)
              ↓
           JavaMailSender.send(SimpleMailMessage)
```

### Transaction Processing Workflow
```
REST Request (POST /api/transactions/create)
    ↓
TransactionController.createTransaction()
    ↓
TransactionService.createTransaction()
    ├→ Create Transaction entity
    ├→ Set reference number, timestamps
    ├→ Save to MongoDB: banking_transactions (status: PENDING)
    ├→ Publish to Kafka (TransactionCreatedEvent) [Broadcast]
    └→ Send to JMS Queue: "transaction.queue" [Reliable]
         ├→ Kafka Consumer (NotificationService)
         │   └→ Send email notification
         │
         └→ JMS Listener (NotificationService)
             └→ Process transaction
             └→ Update status → Kafka + JMS
```

---

## 🗄️ Database Schema (MongoDB)

### banking_accounts Collection
```json
{
  "_id": ObjectId,
  "id": "uuid-string",
  "customerId": "CUST001",
  "accountNumber": "ACC1234567890",
  "accountType": "SAVINGS|CHECKING|BUSINESS",
  "balance": 5000.00,
  "currency": "USD",
  "status": "ACTIVE|INACTIVE|FROZEN",
  "createdAt": ISODate(),
  "updatedAt": ISODate()
}
```

### banking_transactions Collection
```json
{
  "_id": ObjectId,
  "id": "uuid-string",
  "accountNumber": "ACC1234567890",
  "transactionType": "DEPOSIT|WITHDRAWAL|TRANSFER",
  "amount": 1000.00,
  "currency": "USD",
  "status": "PENDING|COMPLETED|FAILED",
  "description": "Salary deposit",
  "referenceNumber": "TXN1234567890",
  "transactionDate": ISODate()
}
```

### banking_notifications Collection
```json
{
  "_id": ObjectId,
  "id": "uuid-string",
  "eventType": "ACCOUNT_CREATED|TRANSACTION_CREATED|TRANSACTION_STATUS_CHANGED",
  "recipientEmail": "customer@example.com",
  "message": "Your transaction has been processed",
  "status": "SENT|FAILED|PENDING",
  "createdAt": ISODate(),
  "sentAt": ISODate()
}
```

---

## 📡 Messaging Architecture

### Kafka Topics

| Topic | Purpose | Producer | Consumers |
|-------|---------|----------|-----------|
| `banking-events` | Main event bus for all events | Account, Transaction Services | Notification Service |
| `account-service-group` | Account service consumer group | N/A | Notification Service |
| `transaction-service-group` | Transaction service consumer group | N/A | Notification Service |
| `notification-service-group` | Notification service consumer group | N/A | Notification Service |

### ActiveMQ Queues

| Queue | Purpose | Sender | Listener |
|-------|---------|--------|----------|
| `transaction.queue` | Incoming transactions for processing | Transaction Service | Notification Service |
| `transaction.status.queue` | Transaction status updates | Transaction Service | Notification Service |

---

## 🐳 Docker Compose Architecture

### Services (4 Spring Boot Applications)
1. **account-service:8081** - Account management microservice
2. **transaction-service:8082** - Transaction processing microservice
3. **notification-service:8083** - Notification and event handler
4. **config-server:8888** - Centralized configuration server

### Infrastructure Components (3)
1. **Kafka Cluster**
   - Broker: `kafka:9092` (Docker) / `localhost:9092` (Host)
   - Zookeeper: `zookeeper:2181`
   - 3 topics auto-created

2. **MongoDB Instances (3)**
   - Accounts: `mongodb-accounts:27017`
   - Transactions: `mongodb-transactions:27018`
   - Notifications: `mongodb-notifications:27019`

3. **Message Brokers (2)**
   - Kafka: Event streaming (loose coupling)
   - ActiveMQ: Reliable queuing (guaranteed delivery)

### Network
- **Bridge Network**: `banking-network`
- Services communicate via container hostnames (not IP)
- Ports exposed to host machine for development

---

## 🔧 Configuration Files

### Parent POM (pom.xml)
- Spring Boot 3.4.4 parent
- Spring Cloud 2024.0.0 dependency management
- 4 module declarations
- Common build plugins

### Service POMs
Each service includes:
- Spring Boot Web Starter
- Spring Data MongoDB
- Spring Kafka (Producer/Consumer as needed)
- Spring JMS + ActiveMQ (Transaction/Notification)
- Spring Mail (Notification)
- Jackson for JSON processing
- Lombok for annotations

### application.yml (Per Service)
Configuration includes:
- **Server port**: 8081-8083
- **MongoDB URI**: Service-specific database
- **Kafka**: Bootstrap servers, serialization, consumer groups
- **ActiveMQ**: Broker URL, credentials
- **Mail**: SMTP configuration (production via env vars)
- **Management**: Actuator health/metrics endpoints
- **Logging**: DEBUG level for com.banking package

---

## 🚀 Deployment Modes

### Mode 1: Local Development (No Docker)
```bash
# Start infrastructure locally
docker run mongodb:7.0 (accounts database)
docker run kafka:7.5.0 (event bus)
docker run activemq:5.18.3 (message broker)

# Build and run services
mvn clean install
mvn spring-boot:run (each service separately)
```

### Mode 2: Docker Compose (Recommended)
```bash
docker-compose up -d
# Starts all 7 containers in isolated banking-network
```

### Mode 3: Kubernetes (Production)
- Use Helm charts for service deployment
- StatefulSets for MongoDB instances
- ConfigMaps for application properties
- Secrets for credentials

---

## 🔐 Security Considerations

### Current Implementation
- CORS enabled broadly: `allowedOrigins("*")` (development only)
- No authentication on endpoints
- MongoDB credentials in plain text (development)
- Email credentials via environment variables

### Production Hardening
- [ ] Implement Spring Security with OAuth2/JWT
- [ ] Restrict CORS to specific origins
- [ ] Encrypt MongoDB connections (TLS)
- [ ] Use Vault/Secrets Manager for credentials
- [ ] Add API rate limiting
- [ ] Implement request validation
- [ ] Enable HTTPS/TLS on all services
- [ ] Add circuit breaker patterns

---

## 📈 Performance & Scalability

### Horizontal Scaling
```
Account Service (Port 8081)
├─ Instance 1 (Container)
├─ Instance 2 (Container)
└─ Instance N (Load Balanced)

Same for other services...
```

### Kafka Partitioning
```
banking-events topic
├─ Partition 0 (Account Service Instance 1)
├─ Partition 1 (Account Service Instance 2)
└─ Partition N (Balanced across instances)
```

### MongoDB Sharding (Large Scale)
```
banking_accounts collection
├─ Shard 1: Customers A-M
├─ Shard 2: Customers N-Z
└─ Shard N: Based on hash
```

---

## 🧪 Testing Strategy

### Unit Tests
- Service layer with MockRepository
- Business logic validation
- Error condition handling

### Integration Tests
- Spring Boot Test with @DataMongoTest
- MongoDB test container
- Kafka test container

### End-to-End Tests
- Full docker-compose stack
- API health checks
- Event flow validation
- JMS queue consumption

### Load Testing
- Apache JMeter for stress testing
- Kafka producer benchmarks
- MongoDB query optimization

---

## 📊 Monitoring & Observability

### Built-in
- Spring Boot Actuator endpoints (/actuator/health, /actuator/metrics)
- Logging (SLF4J + Logback)

### Recommended Additions
- **Prometheus**: Metrics collection
- **Grafana**: Metrics visualization
- **ELK Stack**: Centralized logging
- **Sleuth**: Distributed tracing
- **Zipkin**: Trace visualization

---

## 🚧 Future Enhancements

### Phase 2: Enterprise Features
- [ ] API Gateway (Spring Cloud Gateway)
- [ ] Service Discovery (Eureka/Consul)
- [ ] Distributed Transactions (Saga Pattern)
- [ ] Circuit Breaker (Resilience4j)
- [ ] Service Mesh (Istio)

### Phase 3: Business Features
- [ ] Payment Gateway Integration
- [ ] Loan Management Module
- [ ] Customer Analytics
- [ ] Fraud Detection System
- [ ] Compliance Reporting

### Phase 4: Operations
- [ ] Kubernetes Deployment
- [ ] Multi-region Support
- [ ] Disaster Recovery
- [ ] Auto-scaling based on metrics
- [ ] Blue-green deployments

---

## 📚 Documentation

| Document | Purpose |
|----------|---------|
| README.md | Quick start, setup, API reference |
| AGENTS.md | AI-focused architecture and patterns |
| ARCHITECTURE.md | This file - detailed design |
| docker-compose.yml | Infrastructure as Code |
| pom.xml files | Build and dependencies |
| application.yml files | Service configuration |

---

## ✅ Implementation Checklist

- ✅ Parent POM with dependency management
- ✅ 4 microservices with distinct responsibilities
- ✅ MongoDB integration (3 databases)
- ✅ Kafka event streaming
- ✅ ActiveMQ/JMS message queuing
- ✅ REST API endpoints with proper HTTP status codes
- ✅ DTOs for request/response mapping
- ✅ Service layer business logic
- ✅ Repository pattern with custom queries
- ✅ Async email notifications
- ✅ Docker containerization (4 Dockerfiles)
- ✅ Docker Compose orchestration
- ✅ Comprehensive README and documentation
- ✅ AGENTS.md for AI developers
- ✅ Health check endpoints
- ✅ Proper error handling

---

## 🎓 Learning Outcomes

By studying this project, you'll learn:
1. **Microservices Architecture**: Service decomposition, boundaries, communication
2. **Event-Driven Design**: Kafka, event publishing, eventual consistency
3. **Reliable Messaging**: JMS, queues, message processing guarantees
4. **NoSQL Databases**: MongoDB, document model, queries, indexing
5. **Container Orchestration**: Docker, Compose, networking
6. **Spring Cloud Ecosystem**: Config server, Kafka, JMS integration
7. **Async Processing**: @Async, thread pools, email notifications
8. **Production Patterns**: Health checks, logging, metrics

---

**Version**: 1.0.0  
**Last Updated**: April 2026  
**Status**: Production Ready (with security hardening recommended)

