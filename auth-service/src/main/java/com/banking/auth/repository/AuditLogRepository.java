package com.banking.auth.repository;

import com.banking.auth.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Audit Log Repository
 * Data access layer for AuditLog entity
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /**
     * Find audit logs by user ID
     *
     * @param userId user ID
     * @return List of audit logs
     */
    List<AuditLog> findByUserIdOrderByCreatedAtDesc(Long userId);

    /**
     * Find recent failed login attempts for a user
     *
     * @param userId user ID
     * @param action action (LOGIN)
     * @param status status (FAILED)
     * @param after timestamp
     * @return count of failed attempts
     */
    long countByUserIdAndActionAndStatusAndCreatedAtAfter(
            Long userId, String action, String status, LocalDateTime after
    );
}
