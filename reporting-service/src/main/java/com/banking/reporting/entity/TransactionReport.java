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
@Table(name = "transaction_reports")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "report_date", nullable = false, unique = true)
    private LocalDate reportDate;

    @Column(name = "total_transactions")
    private Long totalTransactions = 0L;

    @Column(name = "total_volume", precision = 19, scale = 4)
    private BigDecimal totalVolume = BigDecimal.ZERO;

    @Column(name = "successful_transactions")
    private Long successfulTransactions = 0L;

    @Column(name = "failed_transactions")
    private Long failedTransactions = 0L;

    @Column(name = "total_fees", precision = 19, scale = 4)
    private BigDecimal totalFees = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
