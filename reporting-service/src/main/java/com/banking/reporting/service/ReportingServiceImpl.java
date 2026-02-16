package com.banking.reporting.service;

import com.banking.reporting.dto.DashboardResponse;
import com.banking.reporting.dto.TransactionReportResponse;
import com.banking.reporting.dto.WalletSnapshotResponse;
import com.banking.reporting.entity.TransactionReport;
import com.banking.reporting.entity.UserActivityReport;
import com.banking.reporting.entity.WalletSnapshot;
import com.banking.reporting.repository.TransactionReportRepository;
import com.banking.reporting.repository.UserActivityReportRepository;
import com.banking.reporting.repository.WalletSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Reporting Service Implementation
 *
 * In production, this service would:
 * - Aggregate data from other services via read replicas or event sourcing
 * - Use scheduled jobs to generate daily reports
 * - Implement caching for frequently accessed reports
 * - Provide real-time analytics via streaming data pipelines
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportingServiceImpl implements ReportingService {

    private final TransactionReportRepository transactionReportRepository;
    private final WalletSnapshotRepository walletSnapshotRepository;
    private final UserActivityReportRepository userActivityReportRepository;

    @Override
    public DashboardResponse getDashboard(LocalDate date) {
        log.info("Generating dashboard for date: {}", date);

        // Get transaction stats
        TransactionReport txReport = transactionReportRepository.findByReportDate(date)
                .orElse(TransactionReport.builder()
                        .reportDate(date)
                        .totalTransactions(0L)
                        .totalVolume(BigDecimal.ZERO)
                        .build());

        BigDecimal successRate = calculateSuccessRate(
                txReport.getSuccessfulTransactions(),
                txReport.getTotalTransactions()
        );

        DashboardResponse.TransactionStats txStats = DashboardResponse.TransactionStats.builder()
                .totalTransactions(txReport.getTotalTransactions())
                .totalVolume(txReport.getTotalVolume())
                .successfulTransactions(txReport.getSuccessfulTransactions())
                .failedTransactions(txReport.getFailedTransactions())
                .successRate(successRate)
                .build();

        // Get wallet stats
        List<WalletSnapshot> snapshots = walletSnapshotRepository.findTopWalletsByBalance(date);
        BigDecimal totalBalance = snapshots.stream()
                .map(WalletSnapshot::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal averageBalance = snapshots.isEmpty() ? BigDecimal.ZERO :
                totalBalance.divide(BigDecimal.valueOf(snapshots.size()), 4, RoundingMode.HALF_UP);

        DashboardResponse.WalletStats walletStats = DashboardResponse.WalletStats.builder()
                .totalWallets((long) snapshots.size())
                .totalBalance(totalBalance)
                .averageBalance(averageBalance)
                .build();

        // Get user stats
        long activeUsers = userActivityReportRepository.countByReportDate(date);
        List<UserActivityReport> userReports = userActivityReportRepository.findMostActiveUsers(date);

        long transactingUsers = userReports.stream()
                .filter(u -> u.getTransactionCount() > 0)
                .count();

        int avgTransactions = userReports.isEmpty() ? 0 :
                (int) userReports.stream()
                        .mapToInt(UserActivityReport::getTransactionCount)
                        .average()
                        .orElse(0);

        DashboardResponse.UserStats userStats = DashboardResponse.UserStats.builder()
                .totalActiveUsers(activeUsers)
                .totalTransactingUsers(transactingUsers)
                .averageTransactionsPerUser(avgTransactions)
                .build();

        return DashboardResponse.builder()
                .date(date)
                .transactionStats(txStats)
                .walletStats(walletStats)
                .userStats(userStats)
                .build();
    }

    @Override
    public TransactionReportResponse getTransactionReport(LocalDate date) {
        log.info("Getting transaction report for date: {}", date);

        TransactionReport report = transactionReportRepository.findByReportDate(date)
                .orElseThrow(() -> new RuntimeException("Report not found for date: " + date));

        return mapToTransactionReportResponse(report);
    }

    @Override
    public List<TransactionReportResponse> getTransactionReports(LocalDate startDate, LocalDate endDate) {
        log.info("Getting transaction reports from {} to {}", startDate, endDate);

        List<TransactionReport> reports = transactionReportRepository
                .findByReportDateBetweenOrderByReportDateDesc(startDate, endDate);

        return reports.stream()
                .map(this::mapToTransactionReportResponse)
                .collect(Collectors.toList());
    }

    @Override
    public WalletSnapshotResponse getWalletSnapshot(Long walletId, LocalDate date) {
        log.info("Getting wallet snapshot for wallet: {} on date: {}", walletId, date);

        WalletSnapshot snapshot = walletSnapshotRepository
                .findByWalletIdAndSnapshotDate(walletId, date)
                .orElseThrow(() -> new RuntimeException("Snapshot not found for wallet: " + walletId));

        return mapToWalletSnapshotResponse(snapshot);
    }

    @Override
    public List<WalletSnapshotResponse> getWalletHistory(Long walletId, LocalDate startDate, LocalDate endDate) {
        log.info("Getting wallet history for wallet: {} from {} to {}", walletId, startDate, endDate);

        List<WalletSnapshot> snapshots = walletSnapshotRepository
                .findByWalletIdAndSnapshotDateBetweenOrderBySnapshotDateDesc(walletId, startDate, endDate);

        return snapshots.stream()
                .map(this::mapToWalletSnapshotResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void generateSampleData() {
        log.info("Generating sample reporting data for testing...");

        Random random = new Random();
        LocalDate today = LocalDate.now();

        // Generate data for last 30 days
        for (int i = 0; i < 30; i++) {
            LocalDate date = today.minusDays(i);

            // Generate transaction report
            long totalTx = 100 + random.nextInt(900);
            long successfulTx = (long) (totalTx * (0.85 + random.nextDouble() * 0.10));
            long failedTx = totalTx - successfulTx;

            TransactionReport txReport = TransactionReport.builder()
                    .reportDate(date)
                    .totalTransactions(totalTx)
                    .totalVolume(BigDecimal.valueOf(10000 + random.nextInt(90000)))
                    .successfulTransactions(successfulTx)
                    .failedTransactions(failedTx)
                    .totalFees(BigDecimal.valueOf(100 + random.nextInt(900)))
                    .build();

            transactionReportRepository.save(txReport);

            // Generate wallet snapshots (5 sample wallets)
            for (long walletId = 1; walletId <= 5; walletId++) {
                BigDecimal balance = BigDecimal.valueOf(1000 + random.nextInt(49000));
                BigDecimal credits = BigDecimal.valueOf(500 + random.nextInt(9500));
                BigDecimal debits = BigDecimal.valueOf(500 + random.nextInt(9500));

                WalletSnapshot snapshot = WalletSnapshot.builder()
                        .walletId(walletId)
                        .snapshotDate(date)
                        .balance(balance)
                        .totalCredits(credits)
                        .totalDebits(debits)
                        .transactionCount((long) (10 + random.nextInt(90)))
                        .build();

                walletSnapshotRepository.save(snapshot);
            }

            // Generate user activity reports (10 sample users)
            for (long userId = 1; userId <= 10; userId++) {
                UserActivityReport userReport = UserActivityReport.builder()
                        .userId(userId)
                        .reportDate(date)
                        .loginCount(random.nextInt(10))
                        .transactionCount(random.nextInt(50))
                        .totalSent(BigDecimal.valueOf(random.nextInt(10000)))
                        .totalReceived(BigDecimal.valueOf(random.nextInt(10000)))
                        .lastActivityAt(date.atTime(random.nextInt(24), random.nextInt(60)))
                        .build();

                userActivityReportRepository.save(userReport);
            }
        }

        log.info("Sample data generation complete! Created reports for last 30 days.");
    }

    // Helper methods

    private TransactionReportResponse mapToTransactionReportResponse(TransactionReport report) {
        BigDecimal successRate = calculateSuccessRate(
                report.getSuccessfulTransactions(),
                report.getTotalTransactions()
        );

        BigDecimal avgSize = report.getTotalTransactions() > 0 ?
                report.getTotalVolume().divide(
                        BigDecimal.valueOf(report.getTotalTransactions()),
                        4,
                        RoundingMode.HALF_UP
                ) : BigDecimal.ZERO;

        return TransactionReportResponse.builder()
                .reportDate(report.getReportDate())
                .totalTransactions(report.getTotalTransactions())
                .totalVolume(report.getTotalVolume())
                .successfulTransactions(report.getSuccessfulTransactions())
                .failedTransactions(report.getFailedTransactions())
                .totalFees(report.getTotalFees())
                .successRate(successRate)
                .averageTransactionSize(avgSize)
                .build();
    }

    private WalletSnapshotResponse mapToWalletSnapshotResponse(WalletSnapshot snapshot) {
        BigDecimal netChange = snapshot.getTotalCredits().subtract(snapshot.getTotalDebits());

        return WalletSnapshotResponse.builder()
                .walletId(snapshot.getWalletId())
                .snapshotDate(snapshot.getSnapshotDate())
                .balance(snapshot.getBalance())
                .totalCredits(snapshot.getTotalCredits())
                .totalDebits(snapshot.getTotalDebits())
                .transactionCount(snapshot.getTransactionCount())
                .netChange(netChange)
                .build();
    }

    private BigDecimal calculateSuccessRate(Long successful, Long total) {
        if (total == null || total == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(successful)
                .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }
}
