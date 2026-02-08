# Banking Microservices - System Architecture

## Overview

This document describes the architecture of a production-grade banking microservices system, featuring:

- **API Gateway** with rate limiting and JWT authentication
- **Microservices** (Auth, Wallet, Payment, Notification, Reporting)
- **Database per Service** pattern
- **Event-driven Architecture** with messaging and DLQ
- **Idempotency** for payment operations
- **Saga Pattern** for distributed transactions

---

## Master Architecture Diagram

```mermaid
flowchart LR

%% Frontend
FE[React Frontend]

%% Gateway
GW[API Gateway<br>Rate Limiting + JWT Filter]

%% Services
AUTH[Auth Service]
WALLET[Wallet Service]
PAY[Payment Service]
NOTI[Notification Service]
REPORT[Reporting Service]

%% Databases
AUTHDB[(Auth DB)]
WALLETDB[(Wallet DB)]
PAYDB[(Payment DB)]
IDEMP[(Idempotency Store)]

%% Messaging
MQ[(Kafka / RabbitMQ)]
DLQ[(Dead Letter Queue)]

%% Connections
FE --> GW

GW --> AUTH
GW --> WALLET
GW --> PAY
GW --> REPORT

AUTH --> AUTHDB
WALLET --> WALLETDB
PAY --> PAYDB
PAY --> IDEMP

PAY --> MQ
MQ --> WALLET
MQ --> NOTI
MQ --> REPORT

MQ --> DLQ
```

---

## Components

### 1. API Gateway
- **Responsibilities:**
  - JWT authentication and validation
  - Rate limiting (per user/IP)
  - Request routing to microservices
  - Response aggregation (if needed)
- **Technology:** Kong, Nginx, or Express Gateway

### 2. Auth Service
- **Responsibilities:**
  - User registration and login
  - JWT token generation and refresh
  - Password hashing and validation
- **Database:** PostgreSQL (users, sessions)
- **Port:** 3001

### 3. Wallet Service
- **Responsibilities:**
  - Wallet balance management
  - Credit/Debit operations
  - Transaction history
- **Database:** PostgreSQL (wallets, transactions)
- **Port:** 3002

### 4. Payment Service
- **Responsibilities:**
  - Payment orchestration
  - Idempotency check
  - Saga coordination
  - Event emission
- **Database:** PostgreSQL (payments)
- **Idempotency Store:** Redis
- **Port:** 3003

### 5. Notification Service
- **Responsibilities:**
  - Email/SMS notifications
  - Push notifications
  - Event consumption from message broker
- **Port:** 3004

### 6. Reporting Service
- **Responsibilities:**
  - Transaction reports
  - Analytics
  - Data aggregation from events
- **Database:** PostgreSQL (read-optimized)
- **Port:** 3005

---

## Key Patterns

### Idempotency
- **Implementation:** Redis store with request ID as key
- **TTL:** 24 hours
- **Used in:** Payment Service

### Saga Pattern
- **Type:** Choreography-based (event-driven)
- **Compensation:** Automatic rollback on failure
- **Example:** If crediting receiver fails, refund sender

### Event-Driven Architecture
- **Broker:** Kafka or RabbitMQ
- **Events:**
  - `PaymentInitiated`
  - `PaymentCompleted`
  - `PaymentFailed`
  - `WalletDebited`
  - `WalletCredited`

### Dead Letter Queue (DLQ)
- **Purpose:** Handle failed message processing
- **Retry Strategy:** Exponential backoff (3 retries)
- **Manual Intervention:** Required for DLQ messages

### Rate Limiting
- **Algorithm:** Token bucket or sliding window
- **Limits:**
  - 100 requests/minute per user
  - 1000 requests/minute per IP
- **Response:** 429 Too Many Requests

---

## Technology Stack

| Component | Technology |
|-----------|------------|
| Frontend | React, TypeScript |
| API Gateway | Kong / Express Gateway |
| Services | Node.js, TypeScript, Express |
| Databases | PostgreSQL |
| Cache/Idempotency | Redis |
| Message Broker | Kafka / RabbitMQ |
| Containerization | Docker, Docker Compose |
| Orchestration | Kubernetes (production) |

---

## Security

1. **Authentication:** JWT tokens (access + refresh)
2. **Authorization:** Role-based access control (RBAC)
3. **Encryption:** TLS for all inter-service communication
4. **Secrets Management:** Environment variables, Vault
5. **Rate Limiting:** Per user and per IP

---

## Scalability

1. **Horizontal Scaling:** All services are stateless
2. **Database:** Read replicas for reporting
3. **Caching:** Redis for frequently accessed data
4. **Load Balancing:** Nginx or cloud load balancer
5. **Message Broker:** Kafka partitions for parallelism

---

## Monitoring & Observability

1. **Logging:** Centralized logging (ELK Stack)
2. **Metrics:** Prometheus + Grafana
3. **Tracing:** Jaeger or Zipkin
4. **Health Checks:** `/health` endpoint per service
5. **Alerts:** PagerDuty or Opsgenie

---

## Repository Structure

```
banking-microservices/
│
├── api-gateway/
├── auth-service/
├── wallet-service/
├── payment-service/
├── notification-service/
├── reporting-service/
├── docker-compose.yml
└── system-design-docs/
    ├── architecture.md (this file)
    └── sequences/
        ├── login.md
        ├── payment.md
        ├── saga.md
        ├── retry-dlq.md
        └── rate-limit.md
```

---

## Getting Started

See individual service repositories for setup instructions.

Each service includes:
- README.md with setup instructions
- Dockerfile
- Environment variables template
- Database migrations
- Unit and integration tests
