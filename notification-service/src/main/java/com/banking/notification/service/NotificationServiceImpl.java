package com.banking.notification.service;

import com.banking.notification.dto.PaymentEvent;
import com.banking.notification.entity.Notification;
import com.banking.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Notification Service Implementation
 * Simulates sending notifications via Email and SMS
 *
 * In production, this would integrate with:
 * - AWS SES / SendGrid for Email
 * - Twilio / AWS SNS for SMS
 * - Firebase Cloud Messaging for Push notifications
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    @Override
    @Transactional
    public void sendPaymentCompletedNotification(PaymentEvent event) {
        log.info("Sending payment completed notification for payment: {}", event.getPaymentId());

        // In production, fetch user details from User Service
        // For now, simulate with mock recipient
        String recipient = "user" + event.getFromWalletId() + "@bank.com";

        // Create notification record
        Notification notification = Notification.builder()
                .userId(event.getFromWalletId()) // Simulating userId as walletId
                .type(Notification.NotificationType.PAYMENT_COMPLETED)
                .channel(Notification.NotificationChannel.EMAIL)
                .recipient(recipient)
                .subject("Payment Completed Successfully")
                .body(buildPaymentCompletedBody(event))
                .status(Notification.NotificationStatus.PENDING)
                .eventType(event.getEventType())
                .eventId(event.getEventId())
                .retryCount(0)
                .build();

        try {
            // Simulate sending email
            sendEmail(notification);

            // Mark as sent
            notification.setStatus(Notification.NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());

            log.info("Successfully sent payment completed notification to: {}", recipient);

        } catch (Exception e) {
            log.error("Failed to send notification: {}", e.getMessage());
            notification.setStatus(Notification.NotificationStatus.FAILED);
            notification.setErrorMessage(e.getMessage());
            throw e; // Trigger retry mechanism
        } finally {
            notificationRepository.save(notification);
        }
    }

    @Override
    @Transactional
    public void sendPaymentFailedNotification(PaymentEvent event) {
        log.info("Sending payment failed notification for payment: {}", event.getPaymentId());

        // In production, fetch user details from User Service
        String recipient = "user" + event.getFromWalletId() + "@bank.com";

        // Create notification record
        Notification notification = Notification.builder()
                .userId(event.getFromWalletId())
                .type(Notification.NotificationType.PAYMENT_FAILED)
                .channel(Notification.NotificationChannel.EMAIL)
                .recipient(recipient)
                .subject("Payment Failed")
                .body(buildPaymentFailedBody(event))
                .status(Notification.NotificationStatus.PENDING)
                .eventType(event.getEventType())
                .eventId(event.getEventId())
                .retryCount(0)
                .build();

        try {
            // Simulate sending email
            sendEmail(notification);

            // Mark as sent
            notification.setStatus(Notification.NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());

            log.info("Successfully sent payment failed notification to: {}", recipient);

        } catch (Exception e) {
            log.error("Failed to send notification: {}", e.getMessage());
            notification.setStatus(Notification.NotificationStatus.FAILED);
            notification.setErrorMessage(e.getMessage());
            throw e; // Trigger retry mechanism
        } finally {
            notificationRepository.save(notification);
        }
    }

    @Override
    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    public NotificationStats getNotificationStats() {
        long totalSent = notificationRepository.countByStatus(Notification.NotificationStatus.SENT);
        long totalFailed = notificationRepository.countByStatus(Notification.NotificationStatus.FAILED);
        long totalPending = notificationRepository.countByStatus(Notification.NotificationStatus.PENDING);

        return new NotificationStats(totalSent, totalFailed, totalPending);
    }

    /**
     * Simulate sending email
     * In production, integrate with AWS SES, SendGrid, etc.
     */
    private void sendEmail(Notification notification) {
        log.info("=".repeat(60));
        log.info("EMAIL NOTIFICATION");
        log.info("=".repeat(60));
        log.info("To: {}", notification.getRecipient());
        log.info("Subject: {}", notification.getSubject());
        log.info("Body:");
        log.info("{}", notification.getBody());
        log.info("=".repeat(60));

        // Simulate network delay
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Simulate occasional failures for testing retry mechanism
        // Uncomment to test: if (Math.random() < 0.3) throw new RuntimeException("Simulated email failure");
    }

    /**
     * Build email body for payment completed
     */
    private String buildPaymentCompletedBody(PaymentEvent event) {
        return String.format("""
                Dear Customer,

                Your payment has been completed successfully.

                Payment Details:
                - Payment ID: %s
                - Amount: %s %s
                - From Wallet: %d
                - To Wallet: %d

                Thank you for using our banking services.

                Best regards,
                Banking Service Team
                """,
                event.getPaymentId(),
                event.getAmount(),
                event.getCurrency(),
                event.getFromWalletId(),
                event.getToWalletId()
        );
    }

    /**
     * Build email body for payment failed
     */
    private String buildPaymentFailedBody(PaymentEvent event) {
        return String.format("""
                Dear Customer,

                We regret to inform you that your payment has failed.

                Payment Details:
                - Payment ID: %s
                - Amount: %s %s
                - From Wallet: %d
                - To Wallet: %d
                - Reason: %s

                If you have any questions, please contact our support team.

                Best regards,
                Banking Service Team
                """,
                event.getPaymentId(),
                event.getAmount(),
                event.getCurrency(),
                event.getFromWalletId(),
                event.getToWalletId(),
                event.getFailureReason() != null ? event.getFailureReason() : "Unknown error"
        );
    }
}
