package com.banking.wallet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Wallet Service Application
 * Manages wallet balances using ledger-based accounting
 *
 * Responsibilities:
 * - Wallet creation
 * - Ledger-based accounting (immutable entries)
 * - Balance calculation (from ledger sum)
 * - Deposit/Withdraw operations
 * - Balance reservation for pending payments
 * - Transaction history
 * - RabbitMQ event consumer
 *
 * Key Design:
 * - Balance is NEVER stored directly
 * - Balance = SUM(ledger_entries) for wallet
 * - Ledger entries are immutable (no updates/deletes)
 * - Ensures data integrity and complete audit trail
 */
@SpringBootApplication
public class WalletServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(WalletServiceApplication.java, args);
    }
}
