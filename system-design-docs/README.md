# System Design Documentation

Navigation guide for the banking microservices system design documentation.

---

## 📚 Documentation Files

### Quick Start
- **[QUICK_REFERENCE.md](./QUICK_REFERENCE.md)** ⭐ - One-page interview cheat sheet with all key patterns and flows

### Core Documentation
- **[architecture.md](./architecture.md)** - Complete system architecture, components, and technology decisions

### Sequence Diagrams
1. **[login.md](./sequences/login.md)** - JWT authentication flow
2. **[payment.md](./sequences/payment.md)** - Payment processing with idempotency
3. **[saga.md](./sequences/saga.md)** - Saga pattern for distributed transactions
4. **[retry-dlq.md](./sequences/retry-dlq.md)** - Retry logic and Dead Letter Queue
5. **[rate-limit.md](./sequences/rate-limit.md)** - Rate limiting implementation

---

## 🎯 Where to Start

### For Interviews
1. Read [QUICK_REFERENCE.md](./QUICK_REFERENCE.md) first
2. Study the sequence diagrams in order
3. Review [architecture.md](./architecture.md) for deep dives

### For Implementation
1. Start with [architecture.md](./architecture.md)
2. Reference sequence diagrams for each feature
3. Use [QUICK_REFERENCE.md](./QUICK_REFERENCE.md) as a checklist

---

## 📋 What Each File Contains

| File | Content | Best For |
|------|---------|----------|
| **QUICK_REFERENCE.md** | One-page cheat sheet with all patterns | Interview prep, quick review |
| **architecture.md** | Full architecture, components, tech stack | Deep understanding, implementation |
| **sequences/login.md** | Auth flow with JWT tokens | Understanding authentication |
| **sequences/payment.md** | Payment flow with idempotency | Core business logic |
| **sequences/saga.md** | Distributed transaction handling | Resilience patterns |
| **sequences/retry-dlq.md** | Message reliability patterns | Event-driven architecture |
| **sequences/rate-limit.md** | API protection strategy | Security and performance |

---

## 🏗️ System Overview

This documentation covers a production-grade banking microservices system with:

- **6 Microservices** - Auth, Wallet, Payment, Notification, Reporting
- **API Gateway** - Rate limiting + JWT authentication
- **Event-Driven** - Kafka/RabbitMQ for async messaging
- **Resilience Patterns** - Idempotency, Saga, Retry, DLQ
- **Database per Service** - Data independence

---

## 💡 Key Patterns Documented

1. **Idempotency** - Prevent duplicate payments (Redis-based)
2. **Saga Pattern** - Distributed transactions with compensation
3. **Retry + DLQ** - Reliable message processing
4. **Rate Limiting** - Token bucket algorithm
5. **JWT Authentication** - Stateless auth with refresh tokens

---

## 🔗 Related Repositories

This is the system design documentation repo. For implementation:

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

---

For project overview, see the [root README](../README.md).
