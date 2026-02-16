package com.banking.reporting.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionReportResponse {
    private LocalDate reportDate;
    private Long totalTransactions;
    private BigDecimal totalVolume;
    private Long successfulTransactions;
    private Long failedTransactions;
    private BigDecimal totalFees;
    private BigDecimal successRate;
    private BigDecimal averageTransactionSize;
}
