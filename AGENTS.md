# AGENTS.md - Banking Microservices Platform Guide

## Quick Start
- **Framework**: Spring Boot 3.4.4 with Java 17
- **Architecture**: Event-driven microservices (4 services)
- **Databases**: MongoDB (3 separate instances)
- **Messaging**: Kafka + ActiveMQ (JMS)
- **Build**: `mvn clean install` from project root
- **Run Locally**: `docker-compose up -d` (recommended) or run each service separately
- **Services**: account-service (8081), transaction-service (8082), notification-service (8083), config-server (8888)

---

## Architecture Overview

### Microservices Pattern
Event-driven architecture with 4 independent Spring Boot microservices:

1. **Account Service** (Port 8081)
   - Manages customer accounts
   - MongoDB: `banking_accounts`
   - Publishes: `AccountCreatedEvent`, `MoneyDepositedEvent`, `MoneyWithdrawnEvent`
   - Kafka producer (no consumers)

2. **Transaction Service** (Port 8082)
   - Handles all financial transactions
   - MongoDB: `banking_transactions`
   - Consumes: Events from Account Service
   - Publishes: `TransactionCreatedEvent`, `TransactionStatusChangedEvent`
   - Uses both Kafka (async) and JMS/ActiveMQ (for transaction processing)

3. **Notification Service** (Port 8083)
   - Asynchronous event processing
   - MongoDB: `banking_notifications` (audit trail)
   - Consumes: Kafka topics (`banking-events`) and JMS queues (`transaction.queue`, `transaction.status.queue`)
   - Sends emails via Spring Mail (`@Async`)

4. **Config Server** (Port 8888)
   - Centralized configuration management
   - Spring Cloud Config Server
   - Fetches properties from Git repository (optional)

### Data Flow
```
User Request → REST Controller → Service → MongoDB
                                    ↓
                            Kafka Event Bus
                                    ↓
                        Notification Service
                                    ↓
                            Email (Async)
```

### Why This Architecture
- **Loose Coupling**: Services communicate via Kafka, not direct calls
- **Scalability**: Each service can scale independently
- **Resilience**: Service failures don't cascade (async messaging)
- **Event Sourcing**: Complete audit trail of all events
- **Dual Messaging**: Kafka for broadcast events, JMS for point-to-point reliability

---

## Critical Patterns & Conventions

### Dependency Injection & Configuration
- Use `@RequiredArgsConstructor` (Lombok) for constructor injection (Spring Boot 3+ best practice)
- All services use Spring Data MongoDB with auto-index creation
- KafkaTemplate configured with default topic: `banking-events`
- JmsTemplate auto-wired for ActiveMQ integration

### Entity & Repository Patterns
- **MongoDB Documents**: No @Entity, use @Document(collection = "name")
- **Annotations**: `@Getter @Setter @NoArgsConstructor @AllArgsConstructor` (Lombok)
- **ID**: String id (MongoDB auto-generates ObjectId)
- **Custom Finders**: `findByAccountNumber()`, `findByCustomerId()`, `findByStatus()` patterns

### Service Layer Patterns

#### Account Service Pattern
```java
@Transactional  // MongoDB transactions
public AccountResponse createAccount(CreateAccountRequest request) {
    // 1. Create entity
    Account account = new Account();
    account.setId(UUID.randomUUID().toString());
    // 2. Save to MongoDB
    Account saved = accountRepository.save(account);
    // 3. Publish Kafka event
    kafkaTemplate.sendDefault("AccountCreatedEvent", saved);
    // 4. Return DTO
    return mapToResponse(saved);
}
```

#### Transaction Service Pattern (Kafka + JMS)
```java
@Transactional
public Transaction createTransaction(TransactionRequest request) {
    // 1. Create transaction
    Transaction txn = new Transaction();
    // 2. Save to MongoDB
    Transaction saved = transactionRepository.save(txn);
    // 3. Publish to Kafka (async event bus)
    kafkaTemplate.sendDefault("TransactionCreatedEvent", saved);
    // 4. Send to JMS queue (reliable processing)
    jmsTemplate.convertAndSend("transaction.queue", saved);
    return saved;
}
```

#### Notification Service Pattern (Event Listeners)
```java
@Component
public class EventListener {
    // Kafka listener - async events
    @KafkaListener(topics = "banking-events", groupId = "notification-service-group")
    public void handleBankingEvent(String message) {
        // Process and send notification
    }
    
    // JMS listener - transactional reliability
    @JmsListener(destination = "transaction.queue")
    public void handleTransactionMessage(String message) {
        // Process and respond
    }
}
```

### Messaging Conventions

#### Kafka Configuration
- **Bootstrap Servers**: `localhost:9092` (configurable)
- **Default Topic**: `banking-events`
- **Consumer Groups**: `{service-name}-group` (e.g., `account-service-group`)
- **Serialization**: JSON (JsonSerializer/JsonDeserializer)
- **Auto-create Topics**: Enabled in broker configuration

#### JMS/ActiveMQ Configuration
- **Broker URL**: `tcp://localhost:61616`
- **Queues**:
  - `transaction.queue` - New transactions
  - `transaction.status.queue` - Status updates
- **Message Type**: Java Objects (convertAndSend)

### REST Controller Pattern
```java
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AccountController {
    private final AccountService accountService;
    
    @PostMapping("/create")
    public ResponseEntity<AccountResponse> createAccount(@RequestBody CreateAccountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(accountService.createAccount(request));
    }
}
```

**Key conventions:**
- All endpoints under `/api/{service-name}`
- Use `@RequiredArgsConstructor` for dependency injection
- Return `ResponseEntity<T>` with appropriate HTTP status
- @CrossOrigin for development (restrict in production)

### Configuration Management
- **application.yml** in each service
- **Spring Cloud Config Server** for centralized management (optional)
- **Environment variables** override properties (production)
- **MongoDB URIs** with authentication required in production

---

## API Endpoints & Data Flows

### Account Service - `/api/accounts`
- `POST /create` - Create account, publish event to Kafka
- `GET /{accountNumber}` - Fetch account details
- `GET /customer/{customerId}` - Get all customer accounts
- `POST /{accountNumber}/deposit?amount={value}` - Add funds, publish event
- `POST /{accountNumber}/withdraw?amount={value}` - Remove funds, publish event

### Transaction Service - `/api/transactions`
- `POST /create` - Create transaction, publish to Kafka + send to JMS queue
- `GET /account/{accountNumber}` - List account transactions
- `GET /{referenceNumber}` - Get specific transaction
- `PUT /{transactionId}/status?status={value}` - Update status, publish event

### Notification Service
- **No REST endpoints** - Event-driven only
- Listens on Kafka topic: `banking-events`
- Listens on JMS queues: `transaction.queue`, `transaction.status.queue`

---

## Build & Deployment

### Local Development (No Docker)

```bash
# 1. Start infrastructure (separate terminals)
docker run -d --name mongodb-accounts -p 27017:27017 mongo:7.0
docker run -d --name kafka -p 9092:9092 confluentinc/cp-kafka:7.5.0
docker run -d --name activemq -p 61616:61616 webcenter/activemq:5.18.3

# 2. Build all services
mvn clean install

# 3. Run services (separate terminals)
cd account-service && mvn spring-boot:run
cd transaction-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
```

### Docker Compose (Recommended)

```bash
# Build and start everything
docker-compose up -d

# Verify all services
docker-compose ps

# View logs
docker-compose logs -f account-service

# Scale a service
docker-compose up -d --scale transaction-service=3

# Stop everything
docker-compose down
```

### Environment Variables (Production)

```env
SPRING_DATA_MONGODB_URI=mongodb://user:pass@host:27017/database?authSource=admin
SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka-broker.domain.com:9092
SPRING_ACTIVEMQ_BROKER_URL=tcp://activemq.domain.com:61616
MAIL_USERNAME=banking@domain.com
MAIL_PASSWORD=app-password-here
```

---

## Key Files Quick Reference

| File | Purpose |
|------|---------|
| `pom.xml` (parent) | Parent POM with dependency management |
| `docker-compose.yml` | Orchestrates 4 services + 7 infrastructure components |
| `account-service/pom.xml` | Kafka producer, MongoDB, Spring Web |
| `transaction-service/pom.xml` | Kafka producer/consumer, MongoDB, JMS, Spring Web |
| `notification-service/pom.xml` | Kafka consumer, JMS listener, Spring Mail, @Async |
| `config-server/pom.xml` | Spring Cloud Config Server |
| `*/src/main/resources/application.yml` | Service-specific configuration |
| `*/Dockerfile` | Multi-stage Docker builds for each service |

---

## Common Development Tasks

### Adding a New Event
1. Create event class (or use service object as event)
2. In service: `kafkaTemplate.sendDefault("EventName", eventObject)`
3. In listener: Add `@KafkaListener` method to consume
4. Send email in `EmailService` via `@Async` method

### Adding a JMS Queue Listener
1. Create queue name in active MQ broker (or auto-create)
2. Send message: `jmsTemplate.convertAndSend("queue.name", object)`
3. In service: Create method with `@JmsListener(destination = "queue.name")`

### Adding a New MongoDB Collection
1. Create @Document entity with MongoDB field types
2. Create repository extending MongoRepository<T, String>
3. Update application.yml with new database URI
4. Create service layer for business logic

### Querying MongoDB (Common Patterns)
```java
// Find by custom field
Optional<Account> account = repository.findByAccountNumber(accountNumber);

// Find all by customer
List<Account> accounts = repository.findByCustomerId(customerId);

// Pagination (Spring Data)
Page<Transaction> txns = repository.findAll(PageRequest.of(0, 10, Sort.by("transactionDate").descending()));

// Custom query
@Query("{ 'status': ?0, 'amount': { $gte: ?1 } }")
List<Transaction> findLargeTransactions(String status, BigDecimal minAmount);
```

### Testing Event Publishing
```bash
# Monitor Kafka topic
docker exec banking-kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic banking-events \
  --from-beginning

# Monitor JMS queue (via ActiveMQ web console)
# http://localhost:8161 (admin/admin)
```

### Working with MongoDB Transactions
```java
@Transactional  // MongoDB transaction
public void transferFunds(String fromAccount, String toAccount, BigDecimal amount) {
    Account from = repository.findByAccountNumber(fromAccount).orElseThrow();
    Account to = repository.findByAccountNumber(toAccount).orElseThrow();
    
    from.setBalance(from.getBalance().subtract(amount));
    to.setBalance(to.getBalance().add(amount));
    
    repository.saveAll(List.of(from, to));  // Atomic save
}
```

---

## Known Project-Specific Gotchas

1. **MongoDB vs JPA**: Uses MongoDB, not SQL
   - No @Entity, use @Document
   - String id instead of UUID
   - Methods return Optional, not direct objects
   - Page-based pagination different from JPA

2. **Kafka vs JMS Trade-offs**:
   - Kafka: Fire-and-forget, broadcast to many consumers, slower
   - JMS: Guaranteed delivery, point-to-point, must be processed
   - Use both: Kafka for events, JMS for critical transactions

3. **@Transactional with MongoDB**: 
   - Works but requires MongoDB replica set in production
   - Local dev uses single instance (transactions not fully ACID)
   - Spring Boot 3.4.4 handles this automatically

4. **Docker Networking**:
   - Services can't connect to localhost:9092 from Docker
   - Use internal hostname: kafka:29092 or kafka:9092
   - application.yml uses container names (environment-specific)

5. **Event Deserialization**:
   - Kafka JsonDeserializer needs trusted packages
   - Set: `spring.json.trusted.packages: "*"` (dev only, restrict in prod)
   - Messages sent as JSON strings, must match expected type

6. **ActiveMQ Credentials**:
   - Default: admin/admin
   - Change in docker-compose.yml environment variables
   - Web console: http://localhost:8161

7. **Async Email Service**:
   - @Async requires @EnableAsync in main class
   - Emails sent in separate thread, may have delays
   - Monitor with: `@Async(value = "taskExecutor")` for custom executor

---

## Testing & Validation

### Service Health Checks
```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
```

### Create Test Account & Transaction
```bash
# Create account
ACCOUNT=$(curl -s -X POST http://localhost:8081/api/accounts/create \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "TEST001",
    "accountType": "SAVINGS",
    "initialBalance": 5000,
    "currency": "USD"
  }' | jq -r '.accountNumber')

# Create transaction
curl -X POST http://localhost:8082/api/transactions/create \
  -H "Content-Type: application/json" \
  -d "{
    \"accountNumber\": \"$ACCOUNT\",
    \"transactionType\": \"DEPOSIT\",
    \"amount\": 1000,
    \"currency\": \"USD\",
    \"description\": \"Test\"
  }"

# Check Kafka event
docker exec banking-kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic banking-events \
  --max-messages 5 --from-beginning
```

### MongoDB Validation
```bash
docker exec -it mongodb-accounts mongosh
> use banking_accounts
> db.accounts.find()
```

---

## Integration & Future Enhancements

### Declared Dependencies (Unused)
- **Spring Cloud** - Ready for Eureka/Consul service discovery
- **Spring Cloud Config** - Config server included but optional

### Future Patterns to Implement
- **Saga Pattern**: Distributed transactions across services
- **Circuit Breaker**: Resilience4j for fault tolerance
- **API Gateway**: Spring Cloud Gateway for routing
- **Distributed Tracing**: Sleuth + Zipkin for debugging
- **Monitoring**: Prometheus + Grafana for observability

### Scalability Considerations
- **Kafka Partitions**: Increase for parallel processing
- **MongoDB Sharding**: For large datasets
- **Service Instances**: Use docker-compose scale or Kubernetes
- **Load Balancing**: Add reverse proxy (Nginx) in front

---

## Deployment Checklist
- ✅ Java 17+ installed
- ✅ Maven 3.8+ configured
- ✅ Docker & Docker Compose installed
- ✅ Git repository for config server (optional)
- ✅ Kafka/MongoDB/ActiveMQ running
- ✅ `mvn clean install` succeeds
- ✅ `docker-compose up -d` starts all services
- ✅ All services healthy: `/actuator/health`
- ✅ Kafka topics created and verified
- ✅ Test API endpoints respond correctly
- ✅ Monitor logs for errors: `docker-compose logs -f`
- ✅ Email credentials configured (production)

