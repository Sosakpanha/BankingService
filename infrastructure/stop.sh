#!/bin/bash

echo "🛑 Stopping Banking Microservices Infrastructure..."
echo ""

# Stop all services
docker-compose down

echo ""
echo "✅ Infrastructure stopped!"
echo ""
echo "💡 To remove all data (clean state), run:"
echo "   docker-compose down -v"
echo ""
