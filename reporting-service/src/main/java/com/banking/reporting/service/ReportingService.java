package com.banking.reporting.service;

import com.banking.reporting.dto.DashboardResponse;
import com.banking.reporting.dto.TransactionReportResponse;
import com.banking.reporting.dto.WalletSnapshotResponse;

import java.time.LocalDate;
import java.util.List;

/**
 * Reporting Service Interface
 * Provides analytics and reporting capabilities
 */
public interface ReportingService {

    /**
     * Get dashboard overview for a specific date
     */
    DashboardResponse getDashboard(LocalDate date);

    /**
     * Get transaction report for a specific date
     */
    TransactionReportResponse getTransactionReport(LocalDate date);

    /**
     * Get transaction reports for a date range
     */
    List<TransactionReportResponse> getTransactionReports(LocalDate startDate, LocalDate endDate);

    /**
     * Get wallet snapshot for a specific wallet and date
     */
    WalletSnapshotResponse getWalletSnapshot(Long walletId, LocalDate date);

    /**
     * Get wallet balance history
     */
    List<WalletSnapshotResponse> getWalletHistory(Long walletId, LocalDate startDate, LocalDate endDate);

    /**
     * Generate sample data for testing
     * In production, this would be replaced with actual data aggregation
     */
    void generateSampleData();
}
