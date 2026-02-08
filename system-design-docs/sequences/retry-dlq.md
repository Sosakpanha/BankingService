# Retry + Dead Letter Queue Flow - Sequence Diagram

## Overview
This diagram shows how the system handles message processing failures with retry logic and Dead Letter Queue (DLQ).

## Flow Description

1. Payment Service publishes an event to the message broker
2. Notification Service subscribes and attempts to process the message
3. If processing fails, the broker automatically retries
4. After max retries (3), message is moved to Dead Letter Queue
5. DLQ messages require manual intervention or automated recovery

---

## Sequence Diagram

```mermaid
sequenceDiagram
    participant PAY as Payment Service
    participant MQ as Message Broker
    participant NOTI as Notification Service
    participant DLQ as Dead Letter Queue
    participant OPS as Ops Team

    PAY->>MQ: Publish PaymentCompleted event
    MQ->>MQ: Store message in queue

    Note over MQ,NOTI: Attempt 1
    MQ->>NOTI: Deliver message
    NOTI->>NOTI: Process message
    NOTI-->>MQ: NACK (failure)

    Note over MQ: Wait 10 seconds

    Note over MQ,NOTI: Attempt 2 (Retry 1)
    MQ->>NOTI: Redeliver message
    NOTI->>NOTI: Process message
    NOTI-->>MQ: NACK (failure)

    Note over MQ: Wait 30 seconds

    Note over MQ,NOTI: Attempt 3 (Retry 2)
    MQ->>NOTI: Redeliver message
    NOTI->>NOTI: Process message
    NOTI-->>MQ: NACK (failure)

    Note over MQ: Wait 90 seconds

    Note over MQ,NOTI: Attempt 4 (Retry 3 - Final)
    MQ->>NOTI: Redeliver message
    NOTI->>NOTI: Process message
    NOTI-->>MQ: NACK (failure)

    Note over MQ: Max retries exceeded
    MQ->>DLQ: Move message to DLQ

    MQ->>OPS: Alert: Message sent to DLQ
    OPS->>DLQ: Investigate message

    alt Manual Retry
        OPS->>MQ: Republish message
        MQ->>NOTI: Deliver message
        NOTI-->>MQ: ACK (success)
    else Discard
        OPS->>DLQ: Mark as resolved/discarded
    end
```

---

## Retry Configuration

### Exponential Backoff Strategy

| Attempt | Delay | Total Elapsed Time |
|---------|-------|-------------------|
| 1 (Initial) | 0s | 0s |
| 2 (Retry 1) | 10s | 10s |
| 3 (Retry 2) | 30s | 40s |
| 4 (Retry 3) | 90s | 130s |
| DLQ | - | 130s |

### Configuration (RabbitMQ Example)
```javascript
const queueConfig = {
  name: 'payment-notifications',
  options: {
    durable: true,
    deadLetterExchange: 'dlx.payment-notifications',
    deadLetterRoutingKey: 'payment-notifications.dlq',
    messageTtl: 300000, // 5 minutes
    arguments: {
      'x-max-retries': 3,
      'x-retry-delay-ms': [10000, 30000, 90000] // Backoff delays
    }
  }
};
```

### Configuration (Kafka Example)
```javascript
const consumerConfig = {
  groupId: 'notification-service',
  retry: {
    maxRetries: 3,
    initialRetryTime: 10000,
    multiplier: 3,
    retries: [
      { delay: 10000 },  // 10s
      { delay: 30000 },  // 30s
      { delay: 90000 }   // 90s
    ]
  },
  dlq: {
    topic: 'payment-notifications.dlq',
    enabled: true
  }
};
```

---

## Message Structure

### Original Message
```json
{
  "messageId": "msg-uuid-123",
  "eventType": "PaymentCompleted",
  "timestamp": "2024-01-15T10:30:00Z",
  "payload": {
    "paymentId": "payment-789",
    "userId": "user-123",
    "amount": 100.00,
    "currency": "USD"
  },
  "metadata": {
    "correlationId": "corr-uuid-456",
    "source": "payment-service",
    "version": "1.0"
  }
}
```

### DLQ Message (Enhanced)
```json
{
  "messageId": "msg-uuid-123",
  "eventType": "PaymentCompleted",
  "timestamp": "2024-01-15T10:30:00Z",
  "payload": {
    "paymentId": "payment-789",
    "userId": "user-123",
    "amount": 100.00,
    "currency": "USD"
  },
  "metadata": {
    "correlationId": "corr-uuid-456",
    "source": "payment-service",
    "version": "1.0"
  },
  "dlqMetadata": {
    "originalQueue": "payment-notifications",
    "failureReason": "SMTPConnectionError: Unable to connect to email server",
    "retryCount": 4,
    "firstAttemptAt": "2024-01-15T10:30:00Z",
    "lastAttemptAt": "2024-01-15T10:32:10Z",
    "movedToDlqAt": "2024-01-15T10:32:10Z",
    "errorStack": "Error: SMTP timeout\n  at SMTPClient.connect...",
    "consumerHost": "notification-service-pod-1"
  }
}
```

---

## Failure Scenarios

### Scenario 1: Transient Network Error
```
Failure: Email server unreachable
Retry 1: Fails
Retry 2: Fails
Retry 3: Server back online → SUCCESS
Result: Message processed, no DLQ
```

### Scenario 2: Invalid Data
```
Failure: Invalid email format in payload
Retry 1: Fails (same error)
Retry 2: Fails (same error)
Retry 3: Fails (same error)
Result: Moved to DLQ for manual review
```

### Scenario 3: Service Bug
```
Failure: NullPointerException in consumer code
Retry 1: Fails (same bug)
Retry 2: Fails (same bug)
Retry 3: Fails (same bug)
Result: Moved to DLQ, ops team alerted to fix bug
```

---

## DLQ Processing

### Automated DLQ Monitoring
```javascript
// DLQ Monitor Service
class DlqMonitor {
  async checkDlq() {
    const messages = await this.getDlqMessages();

    for (const msg of messages) {
      // Categorize failure
      const category = this.categorizeFailure(msg);

      switch (category) {
        case 'TRANSIENT':
          // Auto-retry after cooldown
          await this.scheduleRetry(msg, '5 minutes');
          break;

        case 'INVALID_DATA':
          // Alert data team
          await this.alertDataTeam(msg);
          break;

        case 'SERVICE_DOWN':
          // Wait for service recovery
          await this.checkServiceHealth();
          break;

        case 'BUG':
          // Alert dev team
          await this.createJiraTicket(msg);
          break;
      }
    }
  }

  categorizeFailure(message) {
    const error = message.dlqMetadata.failureReason;

    if (error.includes('timeout') || error.includes('connection')) {
      return 'TRANSIENT';
    }
    if (error.includes('validation') || error.includes('invalid')) {
      return 'INVALID_DATA';
    }
    if (error.includes('503') || error.includes('unavailable')) {
      return 'SERVICE_DOWN';
    }
    return 'BUG';
  }
}
```

### Manual DLQ Dashboard
```
DLQ Dashboard
-------------
Total Messages: 15
Categories:
  - Transient Errors: 5
  - Invalid Data: 3
  - Service Bugs: 7

Actions:
  [ Retry All ]  [ Retry Selected ]  [ Discard ]  [ Export ]

Filters:
  Event Type: [ All ]
  Time Range: [ Last 24h ]
  Error Type: [ All ]
```

---

## Monitoring & Alerts

### Key Metrics

1. **DLQ Size** - Number of messages in DLQ
2. **DLQ Growth Rate** - Messages/hour entering DLQ
3. **Retry Success Rate** - % of retries that succeed
4. **Average Retry Count** - Before success or DLQ
5. **DLQ Age** - Time since oldest message entered DLQ

### Alert Rules

| Metric | Threshold | Severity |
|--------|-----------|----------|
| DLQ Size | > 100 messages | High |
| DLQ Growth Rate | > 10 messages/hour | Medium |
| DLQ Age (oldest) | > 24 hours | High |
| Retry Success Rate | < 50% | Medium |
| Same error pattern | > 10 similar errors | High |

### Alert Example
```json
{
  "alertId": "alert-123",
  "severity": "HIGH",
  "title": "DLQ Size Exceeded Threshold",
  "message": "payment-notifications.dlq has 127 messages (threshold: 100)",
  "timestamp": "2024-01-15T10:35:00Z",
  "metrics": {
    "dlqSize": 127,
    "growthRate": "15 messages/hour",
    "oldestMessageAge": "2 hours"
  },
  "recommendedAction": "Investigate recent failures and check service health"
}
```

---

## Consumer Code Example

### RabbitMQ Consumer
```javascript
const amqp = require('amqplib');

async function consumeMessages() {
  const connection = await amqp.connect('amqp://localhost');
  const channel = await connection.createChannel();

  await channel.assertQueue('payment-notifications', {
    durable: true,
    deadLetterExchange: 'dlx',
    deadLetterRoutingKey: 'payment-notifications.dlq'
  });

  channel.consume('payment-notifications', async (msg) => {
    try {
      const event = JSON.parse(msg.content.toString());

      // Process message
      await sendNotification(event);

      // Acknowledge success
      channel.ack(msg);

    } catch (error) {
      logger.error('Message processing failed', {
        messageId: msg.properties.messageId,
        error: error.message,
        retryCount: msg.properties.headers['x-retry-count'] || 0
      });

      // Reject message (will trigger retry)
      channel.nack(msg, false, false);
    }
  });
}
```

### Kafka Consumer
```javascript
const { Kafka } = require('kafkajs');

const kafka = new Kafka({ brokers: ['localhost:9092'] });
const consumer = kafka.consumer({ groupId: 'notification-service' });

async function consumeMessages() {
  await consumer.connect();
  await consumer.subscribe({ topic: 'payment-notifications' });

  await consumer.run({
    eachMessage: async ({ topic, partition, message }) => {
      try {
        const event = JSON.parse(message.value.toString());

        // Process message
        await sendNotification(event);

        // Auto-commit (success)

      } catch (error) {
        logger.error('Message processing failed', {
          offset: message.offset,
          error: error.message
        });

        // Determine if should retry or send to DLQ
        const retryCount = parseInt(message.headers['retry-count'] || '0');

        if (retryCount < 3) {
          // Publish to retry topic with delay
          await producer.send({
            topic: `payment-notifications.retry`,
            messages: [{
              ...message,
              headers: {
                ...message.headers,
                'retry-count': (retryCount + 1).toString()
              }
            }]
          });
        } else {
          // Send to DLQ
          await producer.send({
            topic: 'payment-notifications.dlq',
            messages: [{
              ...message,
              headers: {
                ...message.headers,
                'failure-reason': error.message,
                'moved-to-dlq-at': new Date().toISOString()
              }
            }]
          });
        }
      }
    }
  });
}
```

---

## Best Practices

1. **Idempotency:** Always make consumers idempotent
2. **Timeouts:** Set reasonable timeouts to avoid blocking
3. **Logging:** Log every retry with full context
4. **Categorization:** Automatically categorize DLQ failures
5. **Monitoring:** Set up dashboards for DLQ metrics
6. **Auto-recovery:** Implement automated retry for transient errors
7. **Testing:** Test retry and DLQ flows in staging
8. **Documentation:** Document common DLQ scenarios and fixes
