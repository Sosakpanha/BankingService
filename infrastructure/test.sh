#!/bin/bash

echo "🧪 Testing Banking Microservices Infrastructure..."
echo ""

# Test MySQL Auth DB
echo "1️⃣ Testing Auth DB (port 3306)..."
docker exec banking-auth-db mysqladmin ping -h localhost -u root -proot_password
if [ $? -eq 0 ]; then
    echo "   ✅ Auth DB is healthy"
else
    echo "   ❌ Auth DB is not responding"
fi
echo ""

# Test MySQL Wallet DB
echo "2️⃣ Testing Wallet DB (port 3307)..."
docker exec banking-wallet-db mysqladmin ping -h localhost -u root -proot_password
if [ $? -eq 0 ]; then
    echo "   ✅ Wallet DB is healthy"
else
    echo "   ❌ Wallet DB is not responding"
fi
echo ""

# Test MySQL Payment DB
echo "3️⃣ Testing Payment DB (port 3308)..."
docker exec banking-payment-db mysqladmin ping -h localhost -u root -proot_password
if [ $? -eq 0 ]; then
    echo "   ✅ Payment DB is healthy"
else
    echo "   ❌ Payment DB is not responding"
fi
echo ""

# Test MySQL Notification DB
echo "4️⃣ Testing Notification DB (port 3309)..."
docker exec banking-notification-db mysqladmin ping -h localhost -u root -proot_password
if [ $? -eq 0 ]; then
    echo "   ✅ Notification DB is healthy"
else
    echo "   ❌ Notification DB is not responding"
fi
echo ""

# Test MySQL Reporting DB
echo "5️⃣ Testing Reporting DB (port 3310)..."
docker exec banking-reporting-db mysqladmin ping -h localhost -u root -proot_password
if [ $? -eq 0 ]; then
    echo "   ✅ Reporting DB is healthy"
else
    echo "   ❌ Reporting DB is not responding"
fi
echo ""

# Test Redis
echo "6️⃣ Testing Redis (port 6379)..."
docker exec banking-redis redis-cli ping
if [ $? -eq 0 ]; then
    echo "   ✅ Redis is healthy"
else
    echo "   ❌ Redis is not responding"
fi
echo ""

# Test RabbitMQ
echo "7️⃣ Testing RabbitMQ (port 5672, 15672)..."
docker exec banking-rabbitmq rabbitmq-diagnostics ping
if [ $? -eq 0 ]; then
    echo "   ✅ RabbitMQ is healthy"
else
    echo "   ❌ RabbitMQ is not responding"
fi
echo ""

echo "🎉 All tests complete!"
echo ""
echo "📊 View detailed status:"
echo "   docker-compose ps"
echo ""
echo "📝 View logs:"
echo "   docker-compose logs -f"
echo ""
echo "🌐 RabbitMQ Management UI:"
echo "   http://localhost:15672 (admin/admin)"
echo ""
