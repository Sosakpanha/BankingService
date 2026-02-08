# Banking Microservices - Infrastructure

Docker Compose setup for local development environment.

## Services Included

### Databases (MySQL 8.0)
| Service | Port | Database | User | Password |
|---------|------|----------|------|----------|
| Auth DB | 3306 | auth_db | auth_user | auth_password |
| Wallet DB | 3307 | wallet_db | wallet_user | wallet_password |
| Payment DB | 3308 | payment_db | payment_user | payment_password |
| Notification DB | 3309 | notification_db | notification_user | notification_password |
| Reporting DB | 3310 | reporting_db | reporting_user | reporting_password |

**Root password for all:** `root_password`

### Cache & Store
| Service | Port | Purpose |
|---------|------|---------|
| Redis | 6379 | Idempotency store, Rate limiting, Caching |

### Message Broker
| Service | Port | Purpose |
|---------|------|---------|
| RabbitMQ | 5672 | AMQP message broker |
| RabbitMQ Management UI | 15672 | Web UI (http://localhost:15672) |

**RabbitMQ Credentials:**
- Username: `admin`
- Password: `admin`

---

## Getting Started

### Start All Services
```bash
cd infrastructure
docker-compose up -d
```

### Check Service Status
```bash
docker-compose ps
```

### View Logs
```bash
# All services
docker-compose logs -f

# Specific service
docker-compose logs -f auth-db
docker-compose logs -f redis
docker-compose logs -f rabbitmq
```

### Stop All Services
```bash
docker-compose down
```

### Stop and Remove Volumes (Clean State)
```bash
docker-compose down -v
```

---

## Health Checks

All services include health checks. Wait for all services to be healthy before starting Spring Boot applications.

### Check MySQL Connection
```bash
# Auth DB
docker exec -it banking-auth-db mysql -u auth_user -pauth_password -e "SELECT 1"

# Wallet DB
docker exec -it banking-wallet-db mysql -u wallet_user -pwallet_password -e "SELECT 1"

# Payment DB
docker exec -it banking-payment-db mysql -u payment_user -ppayment_password -e "SELECT 1"
```

### Check Redis Connection
```bash
docker exec -it banking-redis redis-cli ping
# Expected output: PONG
```

### Check RabbitMQ Connection
```bash
docker exec -it banking-rabbitmq rabbitmq-diagnostics ping
# Expected output: Ping succeeded
```

---

## RabbitMQ Management UI

Access the management interface at: http://localhost:15672

**Login:**
- Username: `admin`
- Password: `admin`

**Features:**
- View queues and exchanges
- Monitor message rates
- Manage connections
- View Dead Letter Queues (DLQ)

---

## Service Connection Strings

### For Spring Boot Applications

**Auth Service (application.yml):**
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/auth_db
    username: auth_user
    password: auth_password
```

**Wallet Service (application.yml):**
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3307/wallet_db
    username: wallet_user
    password: wallet_password
```

**Payment Service (application.yml):**
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3308/payment_db
    username: payment_user
    password: payment_password
  redis:
    host: localhost
    port: 6379
```

**All Services (RabbitMQ):**
```yaml
spring:
  rabbitmq:
    host: localhost
    port: 5672
    username: admin
    password: admin
```

---

## Troubleshooting

### Port Already in Use
If you get port conflicts:

```bash
# Check what's using the port
lsof -i :3306
lsof -i :6379
lsof -i :5672

# Kill the process or change the port in docker-compose.yml
```

### MySQL Connection Refused
Wait for health checks to pass:

```bash
docker-compose ps
# All services should show "healthy"
```

### Reset Everything
```bash
# Stop and remove all containers, networks, and volumes
docker-compose down -v

# Remove all banking images
docker images | grep banking | awk '{print $3}' | xargs docker rmi -f

# Start fresh
docker-compose up -d
```

---

## Data Persistence

All data is persisted in Docker volumes:
- `auth-data`
- `wallet-data`
- `payment-data`
- `notification-data`
- `reporting-data`
- `redis-data`
- `rabbitmq-data`

Data survives container restarts but is removed with `docker-compose down -v`.

---

## Network

All services are connected via `banking-network` bridge network.

Services can communicate using container names:
- `auth-db`
- `wallet-db`
- `payment-db`
- `redis`
- `rabbitmq`

---

## Next Steps

1. Start infrastructure: `docker-compose up -d`
2. Wait for all services to be healthy (30-60 seconds)
3. Start building microservices:
   - API Gateway
   - Auth Service
   - Wallet Service
   - Payment Service
   - Notification Service
   - Reporting Service
