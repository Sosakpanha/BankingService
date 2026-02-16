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
public class WalletSnapshotResponse {
    private Long walletId;
    private LocalDate snapshotDate;
    private BigDecimal balance;
    private BigDecimal totalCredits;
    private BigDecimal totalDebits;
    private Long transactionCount;
    private BigDecimal netChange;
}
