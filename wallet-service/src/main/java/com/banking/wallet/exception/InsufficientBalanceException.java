package com.banking.wallet.exception;

/**
 * Insufficient Balance Exception
 * Thrown when wallet doesn't have enough funds
 */
public class InsufficientBalanceException extends WalletException {

    public InsufficientBalanceException(String message) {
        super(message);
    }
}
