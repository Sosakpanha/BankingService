package com.banking.notification.messaging;

import com.banking.notification.dto.PaymentEvent;
import com.banking.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Payment Event Consumer
 * Listens to payment events and sends notifications
 *
 * Retry mechanism:
 * - Attempt 1: Immediate (0s delay)
 * - Attempt 2: After 10 seconds
 * - Attempt 3: After 30 seconds (10s * 3.0 multiplier)
 * - Attempt 4: After 90 seconds (30s * 3.0 multiplier)
 * - If still fails: Move to DLQ
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final NotificationService notificationService;

    /**
     * Handle PaymentCompleted events
     */
    @RabbitListener(queues = "payment.notifications")
    public void handlePaymentEvent(PaymentEvent event) {
        log.info("Received payment event: {} for payment: {}", event.getEventType(), event.getPaymentId());

        try {
            // Process based on event type
            switch (event.getEventType()) {
                case "PaymentCompleted":
                    notificationService.sendPaymentCompletedNotification(event);
                    break;

                case "PaymentFailed":
                    notificationService.sendPaymentFailedNotification(event);
                    break;

                default:
                    log.warn("Unknown event type: {}", event.getEventType());
            }

            log.info("Successfully processed payment event: {}", event.getPaymentId());

        } catch (Exception e) {
            log.error("Failed to process payment event: {}. Error: {}",
                    event.getPaymentId(), e.getMessage());
            // Exception will trigger retry mechanism
            throw e;
        }
    }
}
