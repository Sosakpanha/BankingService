# API Gateway - Banking Microservices

Single entry point for all client requests. Built with Spring Cloud Gateway.

## Overview

The API Gateway is responsible for:
- **Routing** - Forward requests to appropriate microservices
- **Authentication** - JWT token validation
- **Rate Limiting** - Protect services from abuse
- **CORS** - Cross-Origin Resource Sharing configuration
- **Logging** - Request/response logging for monitoring

## Technology Stack

- **Spring Boot 3.2.0**
- **Spring Cloud Gateway**
- **Spring Data Redis Reactive** (for rate limiting)
- **JWT (JJWT 0.12.3)** (for authentication)
- **Spring Boot Actuator** (for health checks)

## Port

- **8080** - API Gateway

## Routes

All client requests go through the gateway at `http://localhost:8080`

| Route | Target Service | Port |
|-------|---------------|------|
| `/api/v1/auth/**` | Auth Service | 8081 |
| `/api/v1/wallets/**` | Wallet Service | 8082 |
| `/api/v1/payments/**` | Payment Service | 8083 |
| `/api/v1/reports/**` | Reporting Service | 8085 |

**Note:** Notification Service (8084) is NOT exposed - it's internal only.

## Authentication

### Public Endpoints (No Authentication Required)
- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`

### Protected Endpoints (JWT Required)
All other endpoints require a valid JWT token in the `Authorization` header:

```http
Authorization: Bearer <jwt-token>
```

## Rate Limiting

Rate limiting is implemented using Redis:

| Limit Type | Default |
|------------|---------|
| Per User | 100 requests/minute |
| Per IP | 1000 requests/minute |

Response when limit exceeded:
```http
HTTP/1.1 429 Too Many Requests
```

## CORS Configuration

Allowed origins:
- `http://localhost:3000` (React frontend)

Allowed methods:
- GET, POST, PUT, DELETE, PATCH, OPTIONS

## Running the Gateway

### Prerequisites
- Java 17+
- Maven 3.6+
- Redis running on `localhost:6379`
- Backend services running (auth, wallet, payment, reporting)

### Start the Gateway

```bash
cd api-gateway
mvn clean install
mvn spring-boot:run
```

Or using the JAR:
```bash
mvn clean package
java -jar target/api-gateway-1.0.0.jar
```

### Verify Gateway is Running

```bash
# Health check
curl http://localhost:8080/actuator/health

# Expected response:
{
  "status": "UP"
}
```

## Testing Routes

### Register a User (Public)
```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "Password123!",
    "firstName": "John",
    "lastName": "Doe"
  }'
```

### Login (Public)
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "Password123!"
  }'
```

### Access Protected Endpoint
```bash
# Get wallet (requires JWT)
curl -X GET http://localhost:8080/api/v1/wallets/123 \
  -H "Authorization: Bearer <your-jwt-token>"
```

## Configuration

Key configuration in `application.yml`:

```yaml
server:
  port: 8080

spring:
  cloud:
    gateway:
      routes:
        - id: auth-service
          uri: http://localhost:8081
          predicates:
            - Path=/api/v1/auth/**

jwt:
  secret: your-secret-key
  expiration: 3600000

rate-limit:
  enabled: true
  default-limit: 100
```

## Monitoring

### Actuator Endpoints

- **Health:** `http://localhost:8080/actuator/health`
- **Metrics:** `http://localhost:8080/actuator/metrics`
- **Prometheus:** `http://localhost:8080/actuator/prometheus`

### Logs

Logs are output to console with DEBUG level for gateway-specific logs.

## Environment Variables

Can override configuration using environment variables:

```bash
export SERVER_PORT=8080
export SPRING_DATA_REDIS_HOST=localhost
export SPRING_DATA_REDIS_PORT=6379
export JWT_SECRET=your-secret-key
```

## Next Steps

1. Start infrastructure: `cd ../infrastructure && ./start.sh`
2. Start auth-service on port 8081
3. Start wallet-service on port 8082
4. Start payment-service on port 8083
5. Start reporting-service on port 8085
6. Start this gateway: `mvn spring-boot:run`
7. Access via: `http://localhost:8080`

## Architecture Diagram

```
Client (Browser/Mobile)
        ↓
API Gateway (8080) ← YOU ARE HERE
        ↓
    ┌───┴───┬───────┬─────────┐
    ↓       ↓       ↓         ↓
  Auth   Wallet  Payment  Reporting
  8081    8082    8083      8085
```

**Key Rule:** Clients NEVER call services directly!
