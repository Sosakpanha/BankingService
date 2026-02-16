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
public class DashboardResponse {
    private LocalDate date;
    private TransactionStats transactionStats;
    private WalletStats walletStats;
    private UserStats userStats;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransactionStats {
        private Long totalTransactions;
        private BigDecimal totalVolume;
        private Long successfulTransactions;
        private Long failedTransactions;
        private BigDecimal successRate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WalletStats {
        private Long totalWallets;
        private BigDecimal totalBalance;
        private BigDecimal averageBalance;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserStats {
        private Long totalActiveUsers;
        private Long totalTransactingUsers;
        private Integer averageTransactionsPerUser;
    }
}
