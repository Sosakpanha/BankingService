package com.banking.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Payment Service Application
 * Handles payment transactions with idempotency and saga pattern
 *
 * Responsibilities:
 * - Payment creation with idempotency keys
 * - Saga orchestration (debit sender, credit receiver)
 * - Compensation logic on failure
 * - Event publishing (PaymentCompleted, PaymentFailed)
 * - Integration with Wallet Service
 *
 * Key Patterns:
 * - Idempotency: Redis-based request deduplication
 * - Saga: Distributed transaction with compensation
 * - Event-Driven: RabbitMQ for async communication
 */
@SpringBootApplication
public class PaymentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}
