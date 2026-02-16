package com.banking.wallet.repository;

import com.banking.wallet.entity.LedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

/**
 * Ledger Entry Repository
 * Data access layer for LedgerEntry entity
 */
@Repository
public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    /**
     * Calculate balance by summing all ledger entries for a wallet
     * This is the CRITICAL query for ledger-based accounting
     *
     * @param walletId wallet ID
     * @return total balance (sum of all amounts)
     */
    @Query("SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntry l WHERE l.walletId = :walletId")
    BigDecimal calculateBalance(@Param("walletId") Long walletId);

    /**
     * Get transaction history for a wallet
     *
     * @param walletId wallet ID
     * @param pageable pagination
     * @return Page of ledger entries
     */
    Page<LedgerEntry> findByWalletIdOrderByCreatedAtDesc(Long walletId, Pageable pageable);

    /**
     * Get all entries for a wallet
     *
     * @param walletId wallet ID
     * @return List of ledger entries
     */
    List<LedgerEntry> findByWalletIdOrderByCreatedAtDesc(Long walletId);

    /**
     * Get the latest entry for a wallet (for balanceAfter validation)
     *
     * @param walletId wallet ID
     * @return Latest ledger entry
     */
    LedgerEntry findFirstByWalletIdOrderByCreatedAtDesc(Long walletId);
}
