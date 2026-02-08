# Payment Flow - Sequence Diagram

## Overview
This diagram shows the payment flow with idempotency handling to prevent duplicate transactions.

## Flow Description

1. User initiates a payment from the frontend
2. Frontend generates a unique Idempotency-Key (UUID)
3. API Gateway forwards the request to Payment Service
4. Payment Service checks if this request was already processed
5. If new, process the payment and store the result
6. If duplicate, return the cached response

---

## Sequence Diagram

```mermaid
sequenceDiagram
    participant U as User
    participant FE as Frontend
    participant GW as Gateway
    participant PAY as Payment Service
    participant IDEMP as Idempotency Store
    participant WALLET as Wallet Service
    participant MQ as Message Broker

    U->>FE: Send $100 to John
    FE->>FE: Generate Idempotency-Key (UUID)
    FE->>GW: POST /payments (Idempotency-Key header)
    GW->>GW: Validate JWT
    GW->>PAY: Forward request

    PAY->>IDEMP: Check if key exists

    alt New request (key not found)
        PAY->>IDEMP: Save key with status "PROCESSING"
        PAY->>WALLET: POST /debit (sender account)
        WALLET-->>PAY: 200 OK - Debit successful

        PAY->>WALLET: POST /credit (receiver account)
        WALLET-->>PAY: 200 OK - Credit successful

        PAY->>PAY: Update payment status to COMPLETED
        PAY->>IDEMP: Update key with status "COMPLETED" + response

        PAY->>MQ: Publish PaymentCompleted event
        MQ-->>PAY: ACK

        PAY-->>GW: 200 OK + payment details
        GW-->>FE: 200 OK
        FE-->>U: Payment successful

    else Duplicate request (key exists)
        IDEMP-->>PAY: Return cached response
        PAY-->>GW: 200 OK (cached response)
        GW-->>FE: 200 OK
        FE-->>U: Payment already processed
    end
```

---

## API Contract

### Request
```http
POST /api/v1/payments
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
Idempotency-Key: 550e8400-e29b-41d4-a716-446655440000
Content-Type: application/json

{
  "fromWalletId": "wallet-sender-123",
  "toWalletId": "wallet-receiver-456",
  "amount": 100.00,
  "currency": "USD",
  "description": "Payment for services"
}
```

### Response (Success)
```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "paymentId": "payment-789",
  "status": "COMPLETED",
  "amount": 100.00,
  "currency": "USD",
  "fromWalletId": "wallet-sender-123",
  "toWalletId": "wallet-receiver-456",
  "createdAt": "2024-01-15T10:30:00Z",
  "completedAt": "2024-01-15T10:30:01Z"
}
```

---

## Idempotency Implementation

### Redis Store Structure
```
Key: idempotency:{idempotency-key}
Value: {
  "status": "COMPLETED",
  "response": { ... },
  "createdAt": "2024-01-15T10:30:00Z"
}
TTL: 24 hours
```

### Status States
1. **PROCESSING** - Payment in progress
2. **COMPLETED** - Payment successful
3. **FAILED** - Payment failed

### Retry Behavior
- If status is `PROCESSING` and request is retried within 30 seconds, return 409 Conflict
- If status is `COMPLETED` or `FAILED`, return cached response

---

## Event Published

### PaymentCompleted Event
```json
{
  "eventId": "event-uuid",
  "eventType": "PaymentCompleted",
  "timestamp": "2024-01-15T10:30:01Z",
  "payload": {
    "paymentId": "payment-789",
    "fromWalletId": "wallet-sender-123",
    "toWalletId": "wallet-receiver-456",
    "amount": 100.00,
    "currency": "USD"
  }
}
```

### Subscribers
1. **Notification Service** - Send confirmation email/SMS
2. **Reporting Service** - Update analytics
3. **Wallet Service** - Update transaction history

---

## Error Handling

| Error | HTTP Code | Description |
|-------|-----------|-------------|
| Insufficient funds | 400 | Sender wallet balance too low |
| Invalid wallet | 404 | Wallet not found |
| Duplicate request (processing) | 409 | Payment still in progress |
| Service unavailable | 503 | Wallet service timeout |

---

## Performance Considerations

1. **Idempotency Check:** O(1) lookup in Redis (~1ms)
2. **Payment Processing:** 50-200ms average
3. **Event Publishing:** Async, non-blocking
4. **Throughput:** 1000+ TPS per service instance
