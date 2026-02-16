# Notification Service

Event-driven notification service with **Retry + Dead Letter Queue (DLQ)** pattern for reliable message delivery.

## Features

- **Event-Driven Architecture**: RabbitMQ-based async messaging
- **Retry Mechanism**: Exponential backoff (10s → 30s → 90s)
- **Dead Letter Queue**: Failed messages after max retries
- **Multi-Channel Support**: Email, SMS, Push (simulated)
- **Notification Tracking**: Complete audit trail with status tracking
- **Idempotent Processing**: Prevents duplicate notifications

## Architecture

```
Payment Service → RabbitMQ → Notification Service
                     ↓
            [Retry 10s, 30s, 90s]
                     ↓
              Dead Letter Queue
```

## Retry Strategy

| Attempt | Delay | Cumulative Time |
|---------|-------|-----------------|
| 1       | 0s    | 0s              |
| 2       | 10s   | 10s             |
| 3       | 30s   | 40s             |
| 4       | 90s   | 130s            |
| Failed  | DLQ   | Message moves to DLQ |

**Configuration** (application.yml):
```yaml
spring:
  rabbitmq:
    listener:
      simple:
        retry:
          enabled: true
          initial-interval: 10000    # 10 seconds
          multiplier: 3.0             # Exponential backoff
          max-attempts: 3             # Max retries before DLQ
```

## RabbitMQ Setup

### Queues
- **payment.notifications**: Main queue for payment events
- **payment.notifications.dlq**: Dead Letter Queue for failed messages

### Exchanges
- **payment.exchange**: Topic exchange for payment events
- **dlx.exchange**: Direct exchange for DLQ routing

### Bindings
- `payment.notifications` bound to `payment.exchange` with routing key `payment.#`
- `payment.notifications.dlq` bound to `dlx.exchange` with routing key `payment.notifications.dlq`

## Database Schema

```sql
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    type VARCHAR(20) NOT NULL,           -- PAYMENT_COMPLETED, PAYMENT_FAILED
    channel VARCHAR(20) NOT NULL,        -- EMAIL, SMS, PUSH
    recipient VARCHAR(255) NOT NULL,     -- Email or phone number
    subject VARCHAR(255),
    body TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,         -- PENDING, SENT, FAILED
    event_type VARCHAR(50),              -- PaymentCompleted, PaymentFailed
    event_id VARCHAR(255),               -- Idempotency key
    retry_count INT DEFAULT 0,
    error_message TEXT,
    sent_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL,
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_event (event_type, event_id)
);
```

## Event Processing Flow

```
1. PaymentEvent published to RabbitMQ
   ↓
2. PaymentEventConsumer receives event
   ↓
3. NotificationService creates notification record (PENDING)
   ↓
4. Send email/SMS (simulated)
   ↓
5a. Success → Mark as SENT, update sent_at
5b. Failure → Mark as FAILED, retry with backoff
   ↓
6. After 3 retries → Move to DLQ
```

## Key Classes

### Entity Layer
- **Notification**: JPA entity with status tracking
  - `NotificationType`: PAYMENT_COMPLETED, PAYMENT_FAILED
  - `NotificationChannel`: EMAIL, SMS, PUSH
  - `NotificationStatus`: PENDING, SENT, FAILED

### Repository Layer
- **NotificationRepository**: JPA repository for notification persistence

### Service Layer
- **NotificationService**: Interface for notification operations
- **NotificationServiceImpl**: Implementation with email/SMS simulation

### Messaging Layer
- **PaymentEventConsumer**: RabbitMQ listener with retry configuration
- **PaymentEvent**: DTO for payment events

### Configuration
- **RabbitMQConfig**: Queue, Exchange, and DLQ setup

## Error Handling

### Transient Errors (Retry)
- Network timeouts
- External service unavailable
- Rate limiting

### Permanent Errors (DLQ)
- Invalid recipient (malformed email)
- Missing required fields
- Service quota exceeded

### DLQ Monitoring
Monitor the DLQ for messages that need manual intervention:
```bash
# Check DLQ message count
curl -u guest:guest http://localhost:15672/api/queues/%2F/payment.notifications.dlq

# Requeue messages from DLQ (after fixing the issue)
# Use RabbitMQ Management UI or custom admin tool
```

## Local Development

### Prerequisites
- Docker and Docker Compose running
- RabbitMQ on port 5672 (management UI on 15672)
- MySQL on port 3309

### Run Service
```bash
cd notification-service
mvn spring-boot:run
```

### Test RabbitMQ Connection
```bash
# Access RabbitMQ Management UI
open http://localhost:15672
# Credentials: guest / guest

# Publish test message
curl -X POST http://localhost:8084/api/test/publish
```

## Production Considerations

### Email Integration
Replace simulation with real providers:
- **AWS SES**: Cost-effective, good for transactional emails
- **SendGrid**: Rich features, webhook support
- **Mailgun**: Developer-friendly API

### SMS Integration
- **Twilio**: Most popular, global coverage
- **AWS SNS**: AWS ecosystem integration
- **MessageBird**: European focus

### Push Notifications
- **Firebase Cloud Messaging (FCM)**: Cross-platform
- **AWS SNS**: Mobile push support
- **OneSignal**: Feature-rich, easy setup

### Monitoring
- Track notification delivery rates
- Alert on DLQ message accumulation
- Monitor retry patterns for optimization
- Track per-channel success rates

### Scaling
- Horizontal scaling: Multiple consumer instances
- Rate limiting: Respect provider limits
- Circuit breaker: Prevent cascade failures
- Bulking: Batch notifications where possible

## API Endpoints

### Get User Notifications
```bash
GET /api/notifications/user/{userId}
```

### Get Notification Stats
```bash
GET /api/notifications/stats

Response:
{
  "totalSent": 1234,
  "totalFailed": 56,
  "totalPending": 12
}
```

## Testing

### Unit Tests
```bash
mvn test
```

### Integration Tests
Test the complete flow with RabbitMQ:
1. Start infrastructure: `./infrastructure/start.sh`
2. Publish payment event from Payment Service
3. Verify notification created and sent
4. Test retry mechanism by simulating failures
5. Verify DLQ receives messages after max retries

### Manual Testing
```bash
# Publish test event to RabbitMQ
docker exec -it rabbitmq rabbitmqadmin publish \
  exchange=payment.exchange \
  routing_key=payment.completed \
  payload='{"eventId":"test-123","eventType":"PaymentCompleted","paymentId":1,"fromWalletId":1,"toWalletId":2,"amount":100.00,"currency":"USD"}'
```

## Configuration

### application.yml
```yaml
spring:
  application:
    name: notification-service
  datasource:
    url: jdbc:mysql://localhost:3309/notification_db
    username: root
    password: rootpassword
  rabbitmq:
    host: localhost
    port: 5672
    username: guest
    password: guest
    listener:
      simple:
        retry:
          enabled: true
          initial-interval: 10000
          multiplier: 3.0
          max-attempts: 3

server:
  port: 8084

logging:
  level:
    com.banking.notification: DEBUG
```

## Why Retry + DLQ?

### Problem
External services (email, SMS providers) can fail temporarily due to:
- Network issues
- Rate limiting
- Service downtime

### Solution
- **Retry**: Automatically retry with exponential backoff
- **DLQ**: Preserve failed messages for manual intervention
- **Audit Trail**: Track all attempts in database

### Benefits
- **Reliability**: Don't lose notifications due to transient failures
- **Observability**: Clear visibility into failures
- **Recovery**: Failed messages can be reprocessed
- **Debuggability**: Complete history of retry attempts

## License

Banking Service - Notification Service
