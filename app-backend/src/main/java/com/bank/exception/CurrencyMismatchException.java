package com.bank.exception;

public class CurrencyMismatchException extends AccountConflictException {
    public CurrencyMismatchException(String message) {
        super(message);
    }
}
