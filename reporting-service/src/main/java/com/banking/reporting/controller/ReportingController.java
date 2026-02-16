package com.banking.reporting.controller;

import com.banking.reporting.dto.DashboardResponse;
import com.banking.reporting.dto.TransactionReportResponse;
import com.banking.reporting.dto.WalletSnapshotResponse;
import com.banking.reporting.service.ReportingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportingController {

    private final ReportingService reportingService;

    /**
     * Get dashboard overview
     * GET /api/reports/dashboard?date=2024-01-15
     */
    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        LocalDate reportDate = date != null ? date : LocalDate.now();
        log.info("GET /api/reports/dashboard - date: {}", reportDate);

        DashboardResponse response = reportingService.getDashboard(reportDate);
        return ResponseEntity.ok(response);
    }

    /**
     * Get transaction report for a specific date
     * GET /api/reports/transactions/2024-01-15
     */
    @GetMapping("/transactions/{date}")
    public ResponseEntity<TransactionReportResponse> getTransactionReport(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        log.info("GET /api/reports/transactions/{}", date);

        TransactionReportResponse response = reportingService.getTransactionReport(date);
        return ResponseEntity.ok(response);
    }

    /**
     * Get transaction reports for date range
     * GET /api/reports/transactions?startDate=2024-01-01&endDate=2024-01-31
     */
    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionReportResponse>> getTransactionReports(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        log.info("GET /api/reports/transactions - from: {} to: {}", startDate, endDate);

        List<TransactionReportResponse> response = reportingService.getTransactionReports(startDate, endDate);
        return ResponseEntity.ok(response);
    }

    /**
     * Get wallet snapshot for a specific date
     * GET /api/reports/wallets/1/snapshot?date=2024-01-15
     */
    @GetMapping("/wallets/{walletId}/snapshot")
    public ResponseEntity<WalletSnapshotResponse> getWalletSnapshot(
            @PathVariable Long walletId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        LocalDate snapshotDate = date != null ? date : LocalDate.now();
        log.info("GET /api/reports/wallets/{}/snapshot - date: {}", walletId, snapshotDate);

        WalletSnapshotResponse response = reportingService.getWalletSnapshot(walletId, snapshotDate);
        return ResponseEntity.ok(response);
    }

    /**
     * Get wallet balance history
     * GET /api/reports/wallets/1/history?startDate=2024-01-01&endDate=2024-01-31
     */
    @GetMapping("/wallets/{walletId}/history")
    public ResponseEntity<List<WalletSnapshotResponse>> getWalletHistory(
            @PathVariable Long walletId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        log.info("GET /api/reports/wallets/{}/history - from: {} to: {}", walletId, startDate, endDate);

        List<WalletSnapshotResponse> response = reportingService.getWalletHistory(walletId, startDate, endDate);
        return ResponseEntity.ok(response);
    }

    /**
     * Generate sample data for testing
     * POST /api/reports/generate-sample-data
     */
    @PostMapping("/generate-sample-data")
    public ResponseEntity<String> generateSampleData() {
        log.info("POST /api/reports/generate-sample-data");

        reportingService.generateSampleData();
        return ResponseEntity.ok("Sample data generated successfully for last 30 days");
    }
}
