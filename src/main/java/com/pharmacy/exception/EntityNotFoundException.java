package com.pharmacy.exception;

/**
 * Thrown when an entity cannot be found by its identifier.
 */
public class EntityNotFoundException extends PharmacyException {
    private static final long serialVersionUID = 1L;

    public EntityNotFoundException(String message) {
        super(message);
    }
}
