package com.banking.wallet.exception;

/**
 * Wallet Exception
 * Base exception for wallet operations
 */
public class WalletException extends RuntimeException {

    public WalletException(String message) {
        super(message);
    }

    public WalletException(String message, Throwable cause) {
        super(message, cause);
    }
}
