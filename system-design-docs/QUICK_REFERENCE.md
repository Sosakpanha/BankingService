# Quick Reference - Banking Microservices

A one-page cheat sheet for interview preparation.

---

## System Architecture

```
Frontend → API Gateway → [Auth, Wallet, Payment, Notification, Reporting]
                          ↓       ↓        ↓          ↓            ↓
                       [Auth DB][Wallet][Payment]   (Events)   [Reports]
                                  DB      DB + Redis
                                          ↓
                                    Kafka/RabbitMQ → DLQ
```

---

## Services Quick Reference

| Service | Port | Database | Key Features |
|---------|------|----------|--------------|
| **API Gateway** | 3000 | Redis | Rate limiting, JWT auth, routing |
| **Auth Service** | 3001 | PostgreSQL | Login, register, JWT tokens |
| **Wallet Service** | 3002 | PostgreSQL | Balance, credit/debit, history |
| **Payment Service** | 3003 | PostgreSQL + Redis | Idempotency, saga, events |
| **Notification** | 3004 | - | Email/SMS, event consumer |
| **Reporting** | 3005 | PostgreSQL | Analytics, reports |

---

## Key Patterns (Interview Gold)

### 1. Idempotency (Payment Service)
**Problem:** Network retries cause duplicate charges
**Solution:** Redis store with request ID
```
Key: idempotency:{uuid}
Value: { status, response }
TTL: 24 hours
```

### 2. Saga Pattern (Payment Service)
**Problem:** Distributed transaction (debit sender + credit receiver)
**Solution:** Compensation on failure
```
1. Debit sender → SUCCESS
2. Credit receiver → FAIL
3. Compensation: Refund sender
4. Final state: FAILED_COMPENSATED
```

### 3. Retry + DLQ (Notification Service)
**Problem:** Message processing failures
**Solution:** Exponential backoff + Dead Letter Queue
```
Retry 1: 10s
Retry 2: 30s
Retry 3: 90s
Then: Move to DLQ
```

### 4. Rate Limiting (API Gateway)
**Problem:** Protect from abuse
**Solution:** Token bucket algorithm in Redis
```
User: 100 req/min
IP: 1000 req/min
Response: 429 Too Many Requests
```

### 5. JWT Authentication (Auth Service)
**Problem:** Stateless authentication
**Solution:** JWT tokens
```
Access Token: 1 hour
Refresh Token: 90 days
Stored in: HTTP-only cookies
```

---

## Sequence Flows (Interview Ready)

### Login Flow
```
User → Frontend → Gateway → Auth Service → DB
                             ↓
                    Generate JWT tokens
                             ↓
                    Return access + refresh tokens
```

### Payment Flow (Happy Path)
```
User → Frontend → Gateway → Payment Service
                             ↓
                    Check idempotency (Redis)
                             ↓
                    Debit sender (Wallet Service)
                             ↓
                    Credit receiver (Wallet Service)
                             ↓
                    Publish event (Kafka)
                             ↓
                    Return success
```

### Payment Flow (Failure + Saga)
```
Payment Service: Debit sender → SUCCESS
                 Credit receiver → FAIL
                 Compensation: Refund sender
                 Publish PaymentFailed event
                 Return error to user
```

### Retry + DLQ Flow
```
Payment → Kafka → Notification Service
                  Attempt 1: FAIL (wait 10s)
                  Attempt 2: FAIL (wait 30s)
                  Attempt 3: FAIL (wait 90s)
                  Move to DLQ
                  Alert ops team
```

---

## Technology Decisions (Why?)

### Why Microservices?
- **Scalability:** Scale services independently
- **Team Autonomy:** Different teams, different services
- **Fault Isolation:** One service failure ≠ system crash
- **Technology Flexibility:** Best tool for each job

### Why Event-Driven?
- **Loose Coupling:** Services don't know about each other
- **Scalability:** Handle high throughput
- **Reliability:** Messages persisted, not lost
- **Async Processing:** Non-blocking operations

### Why Database per Service?
- **Data Ownership:** Each service owns its data
- **Independent Scaling:** Scale databases separately
- **Technology Choice:** Use best DB for each service
- **Deployment Independence:** Schema changes don't affect others

### Why Redis for Idempotency?
- **Fast:** O(1) lookups (~1ms)
- **TTL Support:** Auto-expire old keys
- **Atomic Operations:** Lua scripts for race-free checks
- **Distributed:** Shared state across instances

### Why Saga over 2PC?
- **No Locking:** Better performance
- **Resilience:** Works even if coordinator fails
- **Scalability:** No global locks
- **Flexibility:** Each service handles its own compensation

---

## Common Interview Questions

### Q: How do you prevent duplicate payments?
**A:** Idempotency keys stored in Redis
- Frontend generates UUID for each request
- Payment service checks Redis before processing
- If key exists, return cached response
- If new, process and store result with 24h TTL

### Q: How do you handle distributed transactions?
**A:** Saga pattern with compensation
- Break transaction into steps (debit → credit)
- If any step fails, run compensation (refund)
- No distributed locks or 2PC
- Each service manages its own data

### Q: What if notification service is down?
**A:** Retry with exponential backoff + DLQ
- Kafka/RabbitMQ retries 3 times (10s, 30s, 90s)
- After max retries, move to Dead Letter Queue
- Ops team investigates DLQ messages
- Can manually retry or discard

### Q: How do you protect APIs from abuse?
**A:** Rate limiting with token bucket algorithm
- Gateway checks Redis before forwarding
- Track requests per user and per IP
- 100 req/min per user, 1000 req/min per IP
- Return 429 if exceeded, with Retry-After header

### Q: How do you scale the system?
**A:** Multiple strategies
- **Horizontal Scaling:** Multiple instances of each service
- **Load Balancing:** Nginx or cloud LB
- **Database:** Read replicas for reporting
- **Caching:** Redis for hot data
- **Message Broker:** Kafka partitions for parallelism

### Q: How do you ensure data consistency?
**A:** Eventual consistency with events
- Payment emits events after state change
- Other services consume events and update
- Compensation logic for failures
- Idempotency ensures exactly-once processing

---

## Performance Numbers (Know These)

| Metric | Value |
|--------|-------|
| **Payment Latency (P95)** | < 500ms |
| **Login Latency (P95)** | < 200ms |
| **Wallet Query (P95)** | < 100ms |
| **Throughput** | 1000+ TPS per instance |
| **Availability** | 99.9% (8.76h downtime/year) |
| **Idempotency Check** | ~1ms (Redis) |
| **Event Processing** | 5000+ events/sec |

---

## Error Handling (Examples)

### Payment Errors
| Error | HTTP Code | Action |
|-------|-----------|--------|
| Insufficient funds | 400 | Reject immediately |
| Wallet not found | 404 | Reject immediately |
| Duplicate request | 409 | Return cached response |
| Service timeout | 503 | Retry + compensation |

### Authentication Errors
| Error | HTTP Code | Action |
|-------|-----------|--------|
| Invalid credentials | 401 | Reject, log attempt |
| Account locked | 403 | Reject, alert user |
| Token expired | 401 | Refresh token flow |
| Rate limit exceeded | 429 | Reject with Retry-After |

---

## Monitoring (What to Track)

### Service Health
- Request rate, latency, error rate (RED metrics)
- CPU, memory, disk usage
- Database connection pool
- Thread pool usage

### Business Metrics
- Payments per second
- Payment success rate
- Average payment amount
- Top users by transaction volume

### Reliability Metrics
- DLQ size and growth rate
- Saga compensation rate (should be < 1%)
- Idempotency cache hit rate
- Rate limit hit rate

### Alerts
- Error rate > 1% → High
- Latency P95 > 1s → Medium
- DLQ size > 100 → High
- Compensation failures → Critical

---

## Testing Strategy

### Unit Tests (80%+ coverage)
- Service logic
- Business rules
- Fast execution (< 5s)

### Integration Tests
- Database interactions
- Message broker
- External APIs
- Mock dependencies

### E2E Tests
- Login → Payment flow
- Saga compensation
- Retry + DLQ
- Real DB + broker

### Load Tests
- k6 or Gatling
- 10,000+ concurrent users
- Identify bottlenecks
- Validate auto-scaling

---

## Repository Structure (For Portfolio)

```
banking-microservices/ (GitHub Org)
│
├── api-gateway/          # Kong or Express
├── auth-service/         # Node.js + PostgreSQL
├── wallet-service/       # Node.js + PostgreSQL
├── payment-service/      # Node.js + PostgreSQL + Redis
├── notification-service/ # Node.js + email/SMS
├── reporting-service/    # Node.js + PostgreSQL
├── docker-compose/       # Local dev environment
└── system-design-docs/   # THIS REPO ⭐
    ├── architecture.md
    ├── sequences/
    │   ├── login.md
    │   ├── payment.md
    │   ├── saga.md
    │   ├── retry-dlq.md
    │   └── rate-limit.md
    └── QUICK_REFERENCE.md (this file)
```

---

## One-Liner Explanations (Elevator Pitch)

**API Gateway:** "Entry point that authenticates, rate-limits, and routes requests to microservices"

**Auth Service:** "Handles user login and JWT token generation for stateless authentication"

**Wallet Service:** "Manages account balances with credit/debit operations and transaction history"

**Payment Service:** "Orchestrates payments using idempotency, saga pattern, and event emission"

**Notification Service:** "Consumes events to send emails/SMS with retry and DLQ for reliability"

**Reporting Service:** "Aggregates transaction data from events for analytics and reports"

**Idempotency:** "Redis-based request deduplication to prevent duplicate payments"

**Saga Pattern:** "Distributed transaction with compensation to ensure data consistency"

**Event-Driven:** "Async messaging for loose coupling, scalability, and audit trail"

**Rate Limiting:** "Token bucket algorithm in Redis to protect APIs from abuse"

---

## Trade-offs Made (Be Ready to Discuss)

### Eventual Consistency vs Strong Consistency
- **Chose:** Eventual consistency
- **Why:** Better performance and availability
- **Trade-off:** Data might be temporarily inconsistent
- **Mitigation:** Events + idempotency ensure eventual consistency

### Saga vs 2-Phase Commit
- **Chose:** Saga
- **Why:** No distributed locks, better performance
- **Trade-off:** More complex compensation logic
- **Mitigation:** Thorough testing of failure scenarios

### Separate Repos vs Monorepo
- **Chose:** Separate repos per service
- **Why:** Clean boundaries, independent deployment
- **Trade-off:** More repos to manage
- **Mitigation:** Consistent templates, CI/CD automation

### REST vs GraphQL
- **Chose:** REST
- **Why:** Simple, well-understood, cacheable
- **Trade-off:** Multiple requests for complex queries
- **Mitigation:** API Gateway can aggregate if needed

---

## Next Steps for Portfolio

1. ✅ System design docs (this repo)
2. Implement each service
3. Docker Compose setup
4. Write comprehensive tests
5. Add monitoring (Prometheus + Grafana)
6. Deploy to cloud (AWS/GCP)
7. Write blog post about learnings
8. Record demo video

---

**🎯 Interview Strategy:**

1. **Start with architecture diagram** - Show big picture first
2. **Walk through payment flow** - Most complex, shows all patterns
3. **Explain saga compensation** - Demonstrates distributed systems knowledge
4. **Discuss trade-offs** - Shows architectural maturity
5. **Talk numbers** - Performance, scaling, availability
6. **Mention monitoring** - Production readiness

**💡 Remember:** Every decision has a trade-off. Be ready to explain why you chose one approach over another!

---

Good luck with your interviews! 🚀
