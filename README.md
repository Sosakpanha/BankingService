# Banking Microservices Platform

A production-grade banking microservices system demonstrating enterprise architecture patterns, event-driven design, and distributed systems best practices.

---

## Overview

This repository contains comprehensive system design documentation for a scalable banking platform built with microservices architecture.

**Key Features:**
- 6 microservices (Auth, Wallet, Payment, Notification, Reporting)
- API Gateway with rate limiting
- Event-driven architecture (Kafka/RabbitMQ)
- Saga pattern for distributed transactions
- Idempotency for payment safety
- Dead Letter Queue for reliability
- JWT authentication
- Database per service

---

## Documentation

All system design documentation is in the [`system-design-docs/`](./system-design-docs/) directory:

### Core Documentation
- **[Architecture Overview](./system-design-docs/architecture.md)** - Master architecture diagram and components
- **[README](./system-design-docs/README.md)** - Complete guide with repository strategy

### Sequence Diagrams
1. **[Login Flow](./system-design-docs/sequences/login.md)** - JWT authentication
2. **[Payment Flow](./system-design-docs/sequences/payment.md)** - Idempotency pattern
3. **[Saga Compensation](./system-design-docs/sequences/saga.md)** - Distributed transactions
4. **[Retry + DLQ](./system-design-docs/sequences/retry-dlq.md)** - Message reliability
5. **[Rate Limiting](./system-design-docs/sequences/rate-limit.md)** - API protection

---

## Architecture Diagram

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

## Technology Stack

| Component | Technology |
|-----------|------------|
| **Services** | Node.js, TypeScript, Express |
| **Databases** | PostgreSQL |
| **Cache** | Redis (idempotency, rate limiting) |
| **Message Broker** | Kafka or RabbitMQ |
| **API Gateway** | Kong / Express Gateway |
| **Frontend** | React, TypeScript |
| **Containerization** | Docker, Docker Compose |
| **Orchestration** | Kubernetes |
| **Monitoring** | Prometheus, Grafana |
| **Logging** | ELK Stack |
| **Tracing** | Jaeger |

---

## Key Patterns

### 1. Microservices Architecture
- **Database per service** for data independence
- **Service independence** for scalability
- **API-driven communication** for loose coupling

### 2. Event-Driven Architecture
- **Asynchronous messaging** for decoupling
- **Publish-subscribe** for event distribution
- **Event sourcing** for audit trail

### 3. Resilience Patterns
- **Idempotency** - Prevent duplicate payments (Redis)
- **Saga Pattern** - Distributed transaction management
- **Retry Logic** - Exponential backoff (10s → 30s → 90s)
- **Dead Letter Queue** - Handle persistent failures
- **Rate Limiting** - Token bucket algorithm

### 4. Security
- **JWT Tokens** - Access + refresh tokens
- **Rate Limiting** - Per user and per IP
- **TLS** - Encrypted inter-service communication
- **RBAC** - Role-based access control

---

## Repository Strategy

This project follows a **separate repositories per service** approach:

```
banking-microservices/ (GitHub Organization)
├── api-gateway/
├── auth-service/
├── wallet-service/
├── payment-service/
├── notification-service/
├── reporting-service/
├── docker-compose/
└── system-design-docs/ (THIS REPO)
```

**Benefits:**
- Clean service boundaries
- Independent deployment cycles
- Mirrors industry standards (Netflix, Uber, Amazon)
- Easy to demonstrate in interviews

---

## Getting Started

### Prerequisites
- Node.js v18+ or v20+
- Docker & Docker Compose
- PostgreSQL 14+
- Redis 7+
- Kafka or RabbitMQ

### Quick Start

```bash
# 1. Clone this repository
git clone https://github.com/your-org/system-design-docs.git
cd system-design-docs

# 2. Read the documentation
cat system-design-docs/README.md
cat system-design-docs/architecture.md

# 3. View sequence diagrams
ls system-design-docs/sequences/
```

For implementation setup, see individual service repositories.

---

## Services

### API Gateway (Port 3000)
- JWT authentication
- Rate limiting
- Request routing
- Load balancing

### Auth Service (Port 3001)
- User registration/login
- JWT token generation
- Password hashing
- Session management

### Wallet Service (Port 3002)
- Wallet balance management
- Credit/debit operations
- Transaction history

### Payment Service (Port 3003)
- Payment orchestration
- Idempotency handling
- Saga coordination
- Event emission

### Notification Service (Port 3004)
- Email/SMS notifications
- Push notifications
- Event-driven processing

### Reporting Service (Port 3005)
- Transaction analytics
- Report generation
- Data aggregation

---

## Performance Targets

| Metric | Target |
|--------|--------|
| **Payment Latency (P95)** | < 500ms |
| **Login Latency (P95)** | < 200ms |
| **Throughput** | 1000+ TPS per instance |
| **Availability** | 99.9% uptime |
| **Error Rate** | < 0.1% |

---

## Interview Highlights

This project demonstrates:

1. **System Design Thinking** - Scalable, fault-tolerant architecture
2. **Microservices Best Practices** - Service independence, database per service
3. **Event-Driven Architecture** - Async messaging, loose coupling
4. **Resilience Patterns** - Saga, idempotency, retry, DLQ
5. **Production-Ready Code** - Logging, monitoring, testing
6. **Comprehensive Documentation** - Architecture diagrams, sequence diagrams

**Key Talking Points:**
- Why microservices over monolith?
- How do you handle distributed transactions? (Saga)
- How do you prevent duplicate payments? (Idempotency)
- How do you handle message failures? (Retry + DLQ)
- How do you protect APIs? (Rate limiting)

---

## Testing

- **Unit Tests:** 80%+ code coverage
- **Integration Tests:** Database + message broker
- **E2E Tests:** Complete user flows
- **Load Tests:** k6/Gatling for 10,000+ concurrent users

---

## Monitoring & Observability

### Metrics (Prometheus)
- Request rate, latency, error rate
- Database connection pool usage
- Message queue depth
- Cache hit/miss ratio

### Logging (ELK Stack)
- Structured JSON logs
- Correlation IDs
- Error stack traces

### Tracing (Jaeger)
- End-to-end request tracing
- Service dependency mapping
- Latency breakdown

---

## Future Enhancements

- [ ] Circuit breaker pattern
- [ ] Service mesh (Istio/Linkerd)
- [ ] GraphQL federation
- [ ] Multi-region deployment
- [ ] Blue-green deployments
- [ ] Feature flags

---

## Resources

### Documentation
- [System Design Docs](./system-design-docs/)
- [Architecture Diagram](./system-design-docs/architecture.md)
- [Sequence Diagrams](./system-design-docs/sequences/)

### References
- [Microservices.io](https://microservices.io/)
- [12-Factor App](https://12factor.net/)
- [AWS Architecture Center](https://aws.amazon.com/architecture/)

---

## Contributing

This is a portfolio project. Contributions and suggestions are welcome!

---

## License

MIT License - Free to use for learning and portfolio purposes.

---

## Contact

**Author:** [Your Name]
- **GitHub:** [@your-username](https://github.com/your-username)
- **LinkedIn:** [Your LinkedIn](https://linkedin.com/in/your-profile)
- **Email:** your.email@example.com

---

**⭐ If you find this helpful, please star this repository!**

Built as a demonstration of enterprise-grade microservices architecture for portfolio and interview preparation.
