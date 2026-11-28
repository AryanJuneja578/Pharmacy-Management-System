package com.pharmacy.exception;

/**
 * Thrown when an operation involves an expired medicine batch.
 */
public class ExpiredBatchException extends PharmacyException {
    private static final long serialVersionUID = 1L;

    public ExpiredBatchException(String message) {
        super(message);
    }
}
