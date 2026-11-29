package com.pharmacy.exception;

/**
 * Thrown when a low-level database error occurs during an operation.
 */
public class DatabaseOperationException extends PharmacyException {
    private static final long serialVersionUID = 1L;

    public DatabaseOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
