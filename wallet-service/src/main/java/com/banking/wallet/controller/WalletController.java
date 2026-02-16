package com.banking.wallet.controller;

import com.banking.wallet.dto.CreateWalletRequest;
import com.banking.wallet.dto.DepositRequest;
import com.banking.wallet.dto.TransactionHistoryResponse;
import com.banking.wallet.dto.WalletResponse;
import com.banking.wallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Wallet Controller
 * REST API endpoints for wallet operations
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    /**
     * Create a new wallet
     *
     * POST /api/v1/wallets
     */
    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(@Valid @RequestBody CreateWalletRequest request) {
        log.info("Create wallet request for user: {}", request.getUserId());

        WalletResponse response = walletService.createWallet(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get wallet by ID
     *
     * GET /api/v1/wallets/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<WalletResponse> getWallet(@PathVariable Long id) {
        log.info("Get wallet request: {}", id);

        WalletResponse response = walletService.getWallet(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Get wallet by user ID
     *
     * GET /api/v1/wallets/user/{userId}
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<WalletResponse> getWalletByUserId(@PathVariable Long userId) {
        log.info("Get wallet request for user: {}", userId);

        WalletResponse response = walletService.getWalletByUserId(userId);
        return ResponseEntity.ok(response);
    }

    /**
     * Get wallet balance
     *
     * GET /api/v1/wallets/{id}/balance
     */
    @GetMapping("/{id}/balance")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable Long id) {
        log.info("Get balance request for wallet: {}", id);

        WalletResponse wallet = walletService.getWallet(id);

        BalanceResponse response = BalanceResponse.builder()
                .walletId(wallet.getId())
                .balance(wallet.getBalance())
                .availableBalance(wallet.getAvailableBalance())
                .reservedAmount(wallet.getReservedAmount())
                .currency(wallet.getCurrency())
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * Deposit money
     *
     * POST /api/v1/wallets/{id}/deposit
     */
    @PostMapping("/{id}/deposit")
    public ResponseEntity<WalletResponse> deposit(
            @PathVariable Long id,
            @Valid @RequestBody DepositRequest request) {

        log.info("Deposit request for wallet: {} amount: {}", id, request.getAmount());

        WalletResponse response = walletService.deposit(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Get transaction history
     *
     * GET /api/v1/wallets/{id}/transactions?page=0&size=20
     */
    @GetMapping("/{id}/transactions")
    public ResponseEntity<TransactionHistoryResponse> getTransactionHistory(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.info("Get transaction history for wallet: {} (page: {}, size: {})", id, page, size);

        Pageable pageable = PageRequest.of(page, size);
        TransactionHistoryResponse response = walletService.getTransactionHistory(id, pageable);

        return ResponseEntity.ok(response);
    }

    /**
     * Balance Response DTO
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class BalanceResponse {
        private Long walletId;
        private java.math.BigDecimal balance;
        private java.math.BigDecimal availableBalance;
        private java.math.BigDecimal reservedAmount;
        private String currency;
    }
}
