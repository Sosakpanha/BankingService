package com.banking.notification.service;

import com.banking.notification.dto.PaymentEvent;
import com.banking.notification.entity.Notification;

import java.util.List;

/**
 * Notification Service Interface
 * Handles sending notifications via different channels (Email, SMS, Push)
 */
public interface NotificationService {

    /**
     * Send notification for completed payment
     */
    void sendPaymentCompletedNotification(PaymentEvent event);

    /**
     * Send notification for failed payment
     */
    void sendPaymentFailedNotification(PaymentEvent event);

    /**
     * Get user notifications
     */
    List<Notification> getUserNotifications(Long userId);

    /**
     * Get notification statistics
     */
    NotificationStats getNotificationStats();

    /**
     * Notification statistics DTO
     */
    record NotificationStats(
            long totalSent,
            long totalFailed,
            long totalPending
    ) {}
}
