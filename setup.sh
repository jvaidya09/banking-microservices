#!/bin/bash

echo "🚀 Banking Microservices Platform - Setup Script"
echo "=================================================="

# Check prerequisites
echo "✓ Checking prerequisites..."

if ! command -v docker &> /dev/null; then
    echo "❌ Docker not found. Please install Docker."
    exit 1
fi

if ! command -v docker-compose &> /dev/null; then
    echo "❌ Docker Compose not found. Please install Docker Compose."
    exit 1
fi

if ! command -v mvn &> /dev/null; then
    echo "⚠️  Maven not found. Will try to build with Docker."
fi

echo "✓ Prerequisites check passed"

# Build option
read -p "Build services locally with Maven? (y/n): " BUILD_LOCAL

if [ "$BUILD_LOCAL" = "y" ]; then
    echo "🔨 Building services with Maven..."
    mvn clean install
    if [ $? -ne 0 ]; then
        echo "❌ Maven build failed"
        exit 1
    fi
fi

# Start Docker Compose
echo "🐳 Starting Docker Compose..."
docker-compose up -d

if [ $? -ne 0 ]; then
    echo "❌ Docker Compose failed to start"
    exit 1
fi

echo "⏳ Waiting for services to start..."
sleep 10

# Health checks
echo "🏥 Performing health checks..."

for service in "account-service:8081" "transaction-service:8082" "notification-service:8083"; do
    IFS=':' read -r name port <<< "$service"
    if curl -s http://localhost:$port/actuator/health | grep -q "UP"; then
        echo "✓ $name is healthy"
    else
        echo "⚠️  $name may not be ready yet"
    fi
done

echo ""
echo "=================================================="
echo "✓ Banking Microservices Platform is running!"
echo "=================================================="
echo ""
echo "📊 Service URLs:"
echo "  Account Service:       http://localhost:8081"
echo "  Transaction Service:   http://localhost:8082"
echo "  Notification Service:  http://localhost:8083"
echo "  Config Server:         http://localhost:8888"
echo ""
echo "📝 Infrastructure:"
echo "  MongoDB (Accounts):    mongodb://localhost:27017"
echo "  MongoDB (Transactions): mongodb://localhost:27018"
echo "  MongoDB (Notifications): mongodb://localhost:27019"
echo "  Kafka:                 kafka:9092"
echo "  ActiveMQ:              tcp://localhost:61616"
echo "  ActiveMQ Console:      http://localhost:8161"
echo ""
echo "📚 Documentation:"
echo "  README:     ./README.md"
echo "  AGENTS:     ./AGENTS.md"
echo ""
echo "🛑 To stop all services: docker-compose down"
echo ""

