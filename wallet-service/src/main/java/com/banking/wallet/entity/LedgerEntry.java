package com.banking.wallet.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Ledger Entry Entity
 * Immutable record of a wallet transaction
 *
 * CRITICAL DESIGN:
 * - Ledger entries are NEVER updated or deleted
 * - Balance is calculated as SUM(amount) for wallet
 * - Each entry records balance_after for quick reference
 * - Provides complete audit trail
 */
@Entity
@Table(name = "ledger_entries")
@Immutable
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wallet_id", nullable = false)
    private Long walletId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 20)
    private EntryType entryType;

    /**
     * Amount: positive for CREDIT, negative for DEBIT
     */
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    /**
     * Snapshot of balance after this entry
     * For quick reference and validation
     */
    @Column(name = "balance_after", nullable = false, precision = 19, scale = 4)
    private BigDecimal balanceAfter;

    @Column(name = "reference_type", length = 50)
    private String referenceType;

    @Column(name = "reference_id")
    private String referenceId;

    @Column(columnDefinition = "TEXT")
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Entry types
     */
    public enum EntryType {
        CREDIT,  // Add money to wallet
        DEBIT    // Remove money from wallet
    }
}
