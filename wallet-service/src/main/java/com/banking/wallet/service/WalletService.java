package com.banking.wallet.service;

import com.banking.wallet.dto.CreateWalletRequest;
import com.banking.wallet.dto.DepositRequest;
import com.banking.wallet.dto.TransactionHistoryResponse;
import com.banking.wallet.dto.WalletResponse;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

/**
 * Wallet Service Interface
 */
public interface WalletService {

    /**
     * Create a new wallet for a user
     */
    WalletResponse createWallet(CreateWalletRequest request);

    /**
     * Get wallet by ID
     */
    WalletResponse getWallet(Long walletId);

    /**
     * Get wallet by user ID
     */
    WalletResponse getWalletByUserId(Long userId);

    /**
     * Deposit money into wallet
     */
    WalletResponse deposit(Long walletId, DepositRequest request);

    /**
     * Debit money from wallet (used by payment service)
     */
    void debit(Long walletId, BigDecimal amount, String referenceType, String referenceId, String description);

    /**
     * Credit money to wallet (used by payment service)
     */
    void credit(Long walletId, BigDecimal amount, String referenceType, String referenceId, String description);

    /**
     * Reserve funds for pending transaction
     */
    void reserveFunds(Long walletId, BigDecimal amount, String referenceType, String referenceId);

    /**
     * Release reserved funds
     */
    void releaseReservation(String referenceType, String referenceId);

    /**
     * Get transaction history
     */
    TransactionHistoryResponse getTransactionHistory(Long walletId, Pageable pageable);
}
