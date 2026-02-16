package com.banking.reporting.repository;

import com.banking.reporting.entity.WalletSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface WalletSnapshotRepository extends JpaRepository<WalletSnapshot, Long> {

    /**
     * Find snapshot for specific wallet and date
     */
    Optional<WalletSnapshot> findByWalletIdAndSnapshotDate(Long walletId, LocalDate snapshotDate);

    /**
     * Find all snapshots for a wallet within date range
     */
    List<WalletSnapshot> findByWalletIdAndSnapshotDateBetweenOrderBySnapshotDateDesc(
            Long walletId, LocalDate startDate, LocalDate endDate);

    /**
     * Find latest snapshot for a wallet
     */
    Optional<WalletSnapshot> findFirstByWalletIdOrderBySnapshotDateDesc(Long walletId);

    /**
     * Get top wallets by balance on a specific date
     */
    @Query("SELECT w FROM WalletSnapshot w WHERE w.snapshotDate = :date " +
           "ORDER BY w.balance DESC")
    List<WalletSnapshot> findTopWalletsByBalance(@Param("date") LocalDate date);
}
