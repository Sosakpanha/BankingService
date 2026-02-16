#!/bin/bash

echo "🚀 Starting Banking Microservices Infrastructure..."
echo ""

# Start all services
docker-compose up -d

echo ""
echo "⏳ Waiting for services to be healthy..."
echo ""

# Wait for services to be ready
sleep 10

# Check status
docker-compose ps

echo ""
echo "✅ Infrastructure started!"
echo ""
echo "📊 Service Endpoints:"
echo "   - MySQL Auth DB:        localhost:3306"
echo "   - MySQL Wallet DB:      localhost:3307"
echo "   - MySQL Payment DB:     localhost:3308"
echo "   - MySQL Notification DB: localhost:3309"
echo "   - MySQL Reporting DB:   localhost:3310"
echo "   - Redis:                localhost:6379"
echo "   - RabbitMQ AMQP:        localhost:5672"
echo "   - RabbitMQ Management:  http://localhost:15672 (admin/admin)"
echo ""
echo "🧪 To test connections, run: ./test.sh"
echo ""
