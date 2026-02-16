package com.banking.reporting.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_activity_reports",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "report_date"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserActivityReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "login_count")
    private Integer loginCount = 0;

    @Column(name = "transaction_count")
    private Integer transactionCount = 0;

    @Column(name = "total_sent", precision = 19, scale = 4)
    private BigDecimal totalSent = BigDecimal.ZERO;

    @Column(name = "total_received", precision = 19, scale = 4)
    private BigDecimal totalReceived = BigDecimal.ZERO;

    @Column(name = "last_activity_at")
    private LocalDateTime lastActivityAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
