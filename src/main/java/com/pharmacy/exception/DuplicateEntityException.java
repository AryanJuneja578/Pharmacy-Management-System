package com.pharmacy.exception;

/**
 * Thrown when trying to insert an entity that already exists.
 */
public class DuplicateEntityException extends PharmacyException {
    private static final long serialVersionUID = 1L;

    public DuplicateEntityException(String message) {
        super(message);
    }
}
