package com.bank.exception;

public class DuplicateEmailException extends AccountConflictException {
    public DuplicateEmailException(String message) {
        super(message);
    }
}
