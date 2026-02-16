package com.banking.notification.repository;

import com.banking.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /**
     * Find notifications by user ID
     */
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);

    /**
     * Find notification by event ID
     */
    Optional<Notification> findByEventId(String eventId);

    /**
     * Find notifications by status
     */
    List<Notification> findByStatusOrderByCreatedAtDesc(Notification.NotificationStatus status);

    /**
     * Count failed notifications
     */
    long countByStatus(Notification.NotificationStatus status);
}
