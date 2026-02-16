package com.banking.reporting.repository;

import com.banking.reporting.entity.UserActivityReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserActivityReportRepository extends JpaRepository<UserActivityReport, Long> {

    /**
     * Find report for specific user and date
     */
    Optional<UserActivityReport> findByUserIdAndReportDate(Long userId, LocalDate reportDate);

    /**
     * Find all reports for a user within date range
     */
    List<UserActivityReport> findByUserIdAndReportDateBetweenOrderByReportDateDesc(
            Long userId, LocalDate startDate, LocalDate endDate);

    /**
     * Find most active users on a specific date
     */
    @Query("SELECT u FROM UserActivityReport u WHERE u.reportDate = :reportDate " +
           "ORDER BY u.transactionCount DESC")
    List<UserActivityReport> findMostActiveUsers(LocalDate reportDate);

    /**
     * Count total active users on a date
     */
    long countByReportDate(LocalDate reportDate);
}
