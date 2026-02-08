# Saga Compensation Flow - Sequence Diagram

## Overview
This diagram shows how the system handles failures in distributed transactions using the Saga pattern with compensation.

## Flow Description

1. Payment Service initiates a payment by debiting the sender's wallet
2. If debit succeeds, attempt to credit the receiver's wallet
3. If credit fails, execute compensation logic to refund the sender
4. This ensures data consistency across services

---

## Sequence Diagram

```mermaid
sequenceDiagram
    participant PAY as Payment Service
    participant WALLET as Wallet Service
    participant MQ as Message Broker

    Note over PAY,WALLET: Happy Path - Success
    PAY->>WALLET: POST /debit (sender, $100)
    WALLET->>WALLET: Check balance
    WALLET->>WALLET: Deduct $100
    WALLET-->>PAY: 200 OK - Debit successful

    PAY->>WALLET: POST /credit (receiver, $100)
    WALLET->>WALLET: Add $100 to receiver
    WALLET-->>PAY: 200 OK - Credit successful

    PAY->>PAY: Mark payment as COMPLETED
    PAY->>MQ: Publish PaymentCompleted event

    Note over PAY,WALLET: Failure Path - Compensation
    PAY->>WALLET: POST /debit (sender, $100)
    WALLET-->>PAY: 200 OK - Debit successful

    PAY->>WALLET: POST /credit (receiver, $100)
    WALLET-->>PAY: 400 BAD REQUEST - Wallet disabled

    Note over PAY: Trigger Compensation
    PAY->>PAY: Mark payment as COMPENSATING

    PAY->>WALLET: POST /credit (sender, $100) [COMPENSATION]
    WALLET->>WALLET: Refund $100 to sender
    WALLET-->>PAY: 200 OK - Refund successful

    PAY->>PAY: Mark payment as FAILED_COMPENSATED
    PAY->>MQ: Publish PaymentFailed event
```

---

## Saga States

### State Diagram
```
INITIATED
    ↓
SENDER_DEBITED
    ↓
    ├─→ COMPLETED (success)
    └─→ COMPENSATING (failure)
           ↓
        FAILED_COMPENSATED
```

### State Descriptions

| State | Description |
|-------|-------------|
| `INITIATED` | Payment request received |
| `SENDER_DEBITED` | Sender's wallet debited successfully |
| `COMPLETED` | Receiver credited, payment successful |
| `COMPENSATING` | Failure detected, rolling back |
| `FAILED_COMPENSATED` | Sender refunded, transaction cancelled |

---

## Compensation Logic

### When to Compensate

1. **Receiver wallet not found** - Refund sender
2. **Receiver wallet disabled** - Refund sender
3. **Credit operation failed** - Refund sender
4. **Timeout on credit operation** - Refund sender (after 30 seconds)

### Compensation Steps

```javascript
async function compensatePayment(paymentId) {
  const payment = await getPayment(paymentId);

  // Update status
  await updatePaymentStatus(paymentId, 'COMPENSATING');

  try {
    // Refund sender
    await walletService.credit({
      walletId: payment.fromWalletId,
      amount: payment.amount,
      reference: `REFUND-${paymentId}`,
      reason: 'Payment failed - compensation'
    });

    // Update status
    await updatePaymentStatus(paymentId, 'FAILED_COMPENSATED');

    // Publish event
    await publishEvent('PaymentFailed', {
      paymentId,
      reason: payment.failureReason,
      compensated: true
    });

  } catch (error) {
    // Log error and alert ops team
    logger.error('Compensation failed', { paymentId, error });
    await alertOpsTeam('CRITICAL: Manual intervention required', { paymentId });

    // Update status to require manual review
    await updatePaymentStatus(paymentId, 'COMPENSATION_FAILED');
  }
}
```

---

## Failure Scenarios

### Scenario 1: Receiver Wallet Not Found
```
1. Debit sender: SUCCESS
2. Credit receiver: FAIL (404 Not Found)
3. Compensation: Refund sender
4. Final state: FAILED_COMPENSATED
```

### Scenario 2: Receiver Wallet Disabled
```
1. Debit sender: SUCCESS
2. Credit receiver: FAIL (400 Wallet Disabled)
3. Compensation: Refund sender
4. Final state: FAILED_COMPENSATED
```

### Scenario 3: Network Timeout on Credit
```
1. Debit sender: SUCCESS
2. Credit receiver: TIMEOUT (after 30s)
3. Query receiver wallet state: No transaction found
4. Compensation: Refund sender
5. Final state: FAILED_COMPENSATED
```

### Scenario 4: Compensation Fails (Critical)
```
1. Debit sender: SUCCESS
2. Credit receiver: FAIL
3. Compensation (Refund sender): FAIL
4. Alert ops team immediately
5. Final state: COMPENSATION_FAILED (requires manual review)
```

---

## Events Published

### PaymentFailed Event
```json
{
  "eventId": "event-uuid",
  "eventType": "PaymentFailed",
  "timestamp": "2024-01-15T10:30:05Z",
  "payload": {
    "paymentId": "payment-789",
    "fromWalletId": "wallet-sender-123",
    "toWalletId": "wallet-receiver-456",
    "amount": 100.00,
    "currency": "USD",
    "failureReason": "Receiver wallet disabled",
    "compensated": true,
    "compensatedAt": "2024-01-15T10:30:06Z"
  }
}
```

---

## Database Transactions

### Payment Service Table
```sql
CREATE TABLE payments (
  id UUID PRIMARY KEY,
  from_wallet_id UUID NOT NULL,
  to_wallet_id UUID NOT NULL,
  amount DECIMAL(19,4) NOT NULL,
  currency VARCHAR(3) NOT NULL,
  status VARCHAR(50) NOT NULL,
  failure_reason TEXT,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL,
  compensated_at TIMESTAMP
);
```

### Wallet Service Transactions
```sql
CREATE TABLE wallet_transactions (
  id UUID PRIMARY KEY,
  wallet_id UUID NOT NULL,
  type VARCHAR(20) NOT NULL, -- DEBIT, CREDIT, REFUND
  amount DECIMAL(19,4) NOT NULL,
  balance_after DECIMAL(19,4) NOT NULL,
  reference VARCHAR(255),
  created_at TIMESTAMP NOT NULL,
  FOREIGN KEY (wallet_id) REFERENCES wallets(id)
);
```

---

## Monitoring & Alerts

### Metrics to Track
1. **Compensation rate** - Should be < 1%
2. **Compensation failures** - Should be 0 (alert immediately)
3. **Average compensation time** - Should be < 2 seconds
4. **Stuck transactions** - Payments in COMPENSATING state > 5 minutes

### Alerts
- **Critical:** Compensation failed
- **High:** Compensation rate > 2%
- **Medium:** Compensation time > 5 seconds
- **Low:** Transaction stuck in COMPENSATING > 2 minutes

---

## Testing

### Unit Tests
```javascript
describe('Saga Compensation', () => {
  test('should refund sender when receiver credit fails', async () => {
    // Arrange
    const payment = createMockPayment();
    walletService.debit.mockResolvedValue({ success: true });
    walletService.credit.mockRejectedValue(new Error('Wallet disabled'));

    // Act
    await processPayment(payment);

    // Assert
    expect(walletService.debit).toHaveBeenCalledTimes(1);
    expect(walletService.credit).toHaveBeenCalledTimes(2); // Initial + compensation
    expect(payment.status).toBe('FAILED_COMPENSATED');
  });
});
```

---

## Best Practices

1. **Idempotency:** All wallet operations must be idempotent
2. **Timeouts:** Set aggressive timeouts (30s max) to fail fast
3. **Logging:** Log every state transition with full context
4. **Alerting:** Alert on any compensation failure immediately
5. **Audit Trail:** Keep complete history of all operations
6. **Testing:** Test all failure scenarios in staging
