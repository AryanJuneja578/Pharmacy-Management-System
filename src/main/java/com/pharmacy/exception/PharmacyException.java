package com.pharmacy.exception;

/**
 * Base checked exception for all business and domain errors in the Pharmacy system.
 * Extends java.lang.Exception to enforce explicit compiler checking as taught in Unit 2.
 */
public class PharmacyException extends Exception {
    private static final long serialVersionUID = 1L;

    public PharmacyException(String message) {
        super(message);
    }

    public PharmacyException(String message, Throwable cause) {
        super(message, cause);
    }
}
