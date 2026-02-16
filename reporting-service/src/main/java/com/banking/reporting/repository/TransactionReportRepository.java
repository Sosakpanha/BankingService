package com.banking.reporting.repository;

import com.banking.reporting.entity.TransactionReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionReportRepository extends JpaRepository<TransactionReport, Long> {

    /**
     * Find report by specific date
     */
    Optional<TransactionReport> findByReportDate(LocalDate reportDate);

    /**
     * Find reports within date range
     */
    List<TransactionReport> findByReportDateBetweenOrderByReportDateDesc(
            LocalDate startDate, LocalDate endDate);

    /**
     * Get summary statistics for a date range
     */
    @Query("SELECT SUM(t.totalTransactions) FROM TransactionReport t " +
           "WHERE t.reportDate BETWEEN :startDate AND :endDate")
    Long sumTotalTransactions(LocalDate startDate, LocalDate endDate);

    @Query("SELECT SUM(t.totalVolume) FROM TransactionReport t " +
           "WHERE t.reportDate BETWEEN :startDate AND :endDate")
    java.math.BigDecimal sumTotalVolume(LocalDate startDate, LocalDate endDate);
}
