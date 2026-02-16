# Payment Service - Banking Microservices

Payment processing with **Idempotency**, **Saga Pattern**, and **Event-Driven Architecture**.

## Overview

The Payment Service is the most complex service, demonstrating enterprise patterns:

1. **Idempotency** - Prevent duplicate payments (Redis)
2. **Saga Pattern** - Distributed transactions with compensation
3. **Event-Driven** - Async communication (RabbitMQ)
4. **Wallet Integration** - REST API calls to Wallet Service

## Technology Stack

- **Spring Boot 3.2.0**
- **Spring Data JPA** (MySQL)
- **Spring Data Redis** (Idempotency)
- **Spring AMQP** (RabbitMQ)
- **Flyway** (Migrations)

## Port & Database

- **Service Port:** 8083
- **Database:** MySQL on port 3308
- **Database Name:** `payment_db`
- **Redis:** localhost:6379
- **RabbitMQ:** localhost:5672

## Payment Flow (Saga Pattern)

### Happy Path
```
1. PENDING          - Payment created, idempotency key stored
2. Reserve funds    - Reserve from sender wallet
3. SENDER_DEBITED   - Debit sender wallet
4. Credit receiver  - Credit receiver wallet
5. COMPLETED        - Publish PaymentCompleted event
6. Release reservation
```

### Failure Path (Compensation)
```
1. PENDING
2. Reserve funds
3. SENDER_DEBITED   - Debit sender (success)
4. Credit receiver  - FAILS (wallet disabled, not found, etc.)
5. COMPENSATING     - Trigger compensation
6. Refund sender    - Credit sender wallet (rollback)
7. FAILED_COMPENSATED - Publish PaymentFailed event
8. Release reservation
```

## Idempotency

Prevents duplicate payments from network retries.

### How It Works

```java
// Frontend generates unique key
String idempotencyKey = UUID.randomUUID().toString();

// Send in header
POST /api/v1/payments
Idempotency-Key: 550e8400-e29b-41d4-a716-446655440000

// If same key sent again within 24 hours:
// - Returns cached response
// - Does NOT process payment again
```

### Redis Structure
```
Key: idempotency:550e8400-e29b-41d4-a716-446655440000
Value: {
  "id": 123,
  "status": "COMPLETED",
  "amount": 100.00,
  ...
}
TTL: 24 hours
```

## API Endpoints

### Create Payment
```http
POST /api/v1/payments
Idempotency-Key: {uuid}
Content-Type: application/json

{
  "fromWalletId": 1,
  "toWalletId": 2,
  "amount": 100.00,
  "description": "Payment for services"
}
```

**Response (200 OK):**
```json
{
  "id": 123,
  "idempotencyKey": "550e8400-e29b-41d4-a716-446655440000",
  "fromWalletId": 1,
  "toWalletId": 2,
  "amount": 100.00,
  "currency": "USD",
  "status": "COMPLETED",
  "description": "Payment for services",
  "createdAt": "2024-01-15T10:30:00",
  "completedAt": "2024-01-15T10:30:01"
}
```

### Get Payment
```http
GET /api/v1/payments/{id}
```

## Saga Pattern Implementation

### Service Layer Pseudo-code

```java
@Transactional
public PaymentResponse createPayment(request, idempotencyKey) {
    // 1. Check idempotency
    if (redis.exists("idempotency:" + idempotencyKey)) {
        return redis.get("idempotency:" + idempotencyKey);
    }

    // 2. Create payment (PENDING)
    Payment payment = Payment.builder()
        .idempotencyKey(idempotencyKey)
        .fromWalletId(request.getFromWalletId())
        .toWalletId(request.getToWalletId())
        .amount(request.getAmount())
        .status(PaymentStatus.PENDING)
        .build();
    payment = paymentRepository.save(payment);

    try {
        // 3. Reserve funds from sender
        walletClient.reserveFunds(
            request.getFromWalletId(),
            request.getAmount(),
            "PAYMENT",
            payment.getId().toString()
        );

        // 4. Debit sender wallet
        walletClient.debit(
            request.getFromWalletId(),
            request.getAmount(),
            "PAYMENT",
            payment.getId().toString(),
            "Payment to wallet " + request.getToWalletId()
        );

        payment.setStatus(PaymentStatus.SENDER_DEBITED);
        payment = paymentRepository.save(payment);

        // 5. Credit receiver wallet
        walletClient.credit(
            request.getToWalletId(),
            request.getAmount(),
            "PAYMENT",
            payment.getId().toString(),
            "Payment from wallet " + request.getFromWalletId()
        );

        // 6. Mark as completed
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setCompletedAt(LocalDateTime.now());
        payment = paymentRepository.save(payment);

        // 7. Publish success event
        publishPaymentCompletedEvent(payment);

        // 8. Release reservation
        walletClient.releaseReservation("PAYMENT", payment.getId().toString());

        // 9. Store in Redis (idempotency)
        PaymentResponse response = buildResponse(payment);
        redis.set("idempotency:" + idempotencyKey, response, 24_HOURS);

        return response;

    } catch (Exception e) {
        // COMPENSATION LOGIC
        log.error("Payment failed, starting compensation", e);
        compensatePayment(payment, e.getMessage());
        throw e;
    }
}

private void compensatePayment(Payment payment, String reason) {
    payment.setStatus(PaymentStatus.COMPENSATING);
    payment.setFailureReason(reason);
    payment = paymentRepository.save(payment);

    try {
        // Refund sender
        if (payment.getStatus() == PaymentStatus.SENDER_DEBITED) {
            walletClient.credit(
                payment.getFromWalletId(),
                payment.getAmount(),
                "REFUND",
                payment.getId().toString(),
                "Payment failed - refund"
            );
        }

        // Mark as compensated
        payment.setStatus(PaymentStatus.FAILED_COMPENSATED);
        payment = paymentRepository.save(payment);

        // Publish failure event
        publishPaymentFailedEvent(payment);

        // Release reservation
        walletClient.releaseReservation("PAYMENT", payment.getId().toString());

    } catch (Exception compensationError) {
        log.error("CRITICAL: Compensation failed!", compensationError);
        // Alert ops team for manual intervention
    }
}
```

## Events Published

### PaymentCompleted Event
```json
{
  "eventId": "evt-123",
  "eventType": "PaymentCompleted",
  "timestamp": "2024-01-15T10:30:01Z",
  "payload": {
    "paymentId": 123,
    "fromWalletId": 1,
    "toWalletId": 2,
    "amount": 100.00,
    "currency": "USD"
  }
}
```

**Subscribers:**
- Notification Service → Send confirmation email/SMS
- Reporting Service → Update analytics
- Wallet Service → Update transaction history

### PaymentFailed Event
```json
{
  "eventId": "evt-124",
  "eventType": "PaymentFailed",
  "timestamp": "2024-01-15T10:30:01Z",
  "payload": {
    "paymentId": 123,
    "fromWalletId": 1,
    "toWalletId": 2,
    "amount": 100.00,
    "failureReason": "Receiver wallet disabled",
    "compensated": true
  }
}
```

## Integration with Wallet Service

Payment Service makes REST calls to Wallet Service:

```java
@Service
public class WalletClient {

    private final RestTemplate restTemplate;
    private final String walletServiceUrl;

    public void reserveFunds(Long walletId, BigDecimal amount,
                            String refType, String refId) {
        String url = walletServiceUrl + "/api/v1/wallets/" + walletId + "/reserve";
        // POST request...
    }

    public void debit(Long walletId, BigDecimal amount,
                     String refType, String refId, String description) {
        String url = walletServiceUrl + "/api/v1/wallets/" + walletId + "/debit";
        // POST request...
    }

    public void credit(Long walletId, BigDecimal amount,
                      String refType, String refId, String description) {
        String url = walletServiceUrl + "/api/v1/wallets/" + walletId + "/credit";
        // POST request...
    }

    public void releaseReservation(String refType, String refId) {
        String url = walletServiceUrl + "/api/v1/reservations/" + refType + "/" + refId + "/release";
        // DELETE request...
    }
}
```

## Database Schema

```sql
CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    from_wallet_id BIGINT NOT NULL,
    to_wallet_id BIGINT NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    status VARCHAR(20) NOT NULL,
    description TEXT,
    failure_reason TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    completed_at TIMESTAMP NULL
);
```

## Status Flow

```
         ┌─────────┐
         │ PENDING │
         └────┬────┘
              │
              ▼
      ┌──────────────┐
      │SENDER_DEBITED│
      └──────┬───────┘
         ┌───┴───┐
         │       │
    Success   Failure
         │       │
         ▼       ▼
   ┌─────────┐ ┌─────────────┐
   │COMPLETED│ │COMPENSATING │
   └─────────┘ └──────┬──────┘
                      │
                      ▼
              ┌──────────────────┐
              │FAILED_COMPENSATED│
              └──────────────────┘
```

## Error Scenarios

### 1. Insufficient Balance
```
Status: 400 Bad Request
{
  "error": "Insufficient Balance",
  "message": "Insufficient balance. Available: 50.00, Required: 100.00"
}
```

### 2. Wallet Not Found
```
Status: 404 Not Found
{
  "error": "Wallet Not Found",
  "message": "Wallet not found: 999"
}
```

### 3. Duplicate Request
```
Status: 200 OK
{
  "id": 123,
  "status": "COMPLETED",
  ...
}
// Same response as original request
// Payment NOT processed again
```

## Testing

### Happy Path Test
```bash
# 1. Create payment
curl -X POST http://localhost:8083/api/v1/payments \
  -H "Idempotency-Key: $(uuidgen)" \
  -H "Content-Type: application/json" \
  -d '{
    "fromWalletId": 1,
    "toWalletId": 2,
    "amount": 100.00,
    "description": "Test payment"
  }'

# 2. Verify payment completed
curl http://localhost:8083/api/v1/payments/1

# 3. Check sender wallet (should be -100)
curl http://localhost:8082/api/v1/wallets/1/balance

# 4. Check receiver wallet (should be +100)
curl http://localhost:8082/api/v1/wallets/2/balance
```

### Idempotency Test
```bash
KEY=$(uuidgen)

# Send same request twice
curl -X POST http://localhost:8083/api/v1/payments \
  -H "Idempotency-Key: $KEY" \
  -d '{"fromWalletId": 1, "toWalletId": 2, "amount": 100.00}'

# Same key again - should return cached response
curl -X POST http://localhost:8083/api/v1/payments \
  -H "Idempotency-Key: $KEY" \
  -d '{"fromWalletId": 1, "toWalletId": 2, "amount": 100.00}'

# Result: Only ONE payment processed
```

## Architecture

```
┌──────────────────┐
│  Payment API     │
│  (Controller)    │
└────────┬─────────┘
         │
    ┌────▼────┐
    │ Service │
    │  Layer  │
    └────┬────┘
         │
    ┌────▼────────────────────┐
    │ Saga Orchestrator       │
    │ - Reserve funds         │
    │ - Debit sender          │
    │ - Credit receiver       │
    │ - Compensation on fail  │
    └─┬──────┬────────┬───────┘
      │      │        │
      ▼      ▼        ▼
   Wallet  Redis  RabbitMQ
   Client  Cache  Publisher
```

## Monitoring

Key metrics to track:
- Payment success rate (should be > 99%)
- Compensation rate (should be < 1%)
- Average payment duration (< 500ms)
- Idempotency cache hit rate

## Production Considerations

1. **Timeouts:** Set aggressive timeouts (30s) to fail fast
2. **Retries:** Don't retry on client errors (4xx), only network errors
3. **Alerting:** Alert on any compensation failure (critical)
4. **Idempotency:** 24h TTL balances safety vs. storage
5. **Testing:** Test all failure scenarios in staging

## Next Steps

1. Start infrastructure
2. Start Wallet Service
3. Start this service
4. Test payment flow
5. Monitor events in RabbitMQ

---

This service demonstrates **production-grade distributed transaction handling** used by companies like Stripe, PayPal, and Uber.
