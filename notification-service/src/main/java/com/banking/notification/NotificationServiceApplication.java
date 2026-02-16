package com.banking.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Notification Service Application
 * Consumes events and sends notifications with retry and DLQ
 *
 * Responsibilities:
 * - Consume events from RabbitMQ (PaymentCompleted, etc.)
 * - Send email/SMS notifications (simulated)
 * - Store notification history
 * - Retry failed notifications with exponential backoff
 * - Move to DLQ after max retries
 *
 * Key Patterns:
 * - Event-Driven: Consumer side
 * - Retry: Exponential backoff (10s, 30s, 90s)
 * - DLQ: Dead Letter Queue for manual review
 */
@SpringBootApplication
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
