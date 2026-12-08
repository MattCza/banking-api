package com.bank.exception;

public class InsufficientFundsException extends AccountConflictException {
    public InsufficientFundsException(String message) {
        super(message);
    }
}
