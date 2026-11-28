package com.pharmacy.exception;

/**
 * Thrown when user input fails domain validation rules.
 */
public class ValidationException extends PharmacyException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
