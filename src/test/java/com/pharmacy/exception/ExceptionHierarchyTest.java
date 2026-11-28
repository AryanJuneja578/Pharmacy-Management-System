package com.pharmacy.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying custom exception hierarchy and properties (Unit 2 of UCS553).
 */
public class ExceptionHierarchyTest {

    @Test
    void testPharmacyExceptionIsCheckedException() {
        // Verified: PharmacyException inherits from java.lang.Exception, NOT RuntimeException
        PharmacyException ex = new PharmacyException("General pharmacy error");
        assertTrue(ex instanceof Exception);
        assertFalse(RuntimeException.class.isAssignableFrom(ex.getClass()), "Must be a checked exception, not an unchecked RuntimeException");
        assertEquals("General pharmacy error", ex.getMessage());
    }

    @Test
    void testInsufficientStockExceptionProperties() {
        InsufficientStockException ex = new InsufficientStockException(105L, 20, 8);

        assertEquals(105L, ex.getMedicineId());
        assertEquals(20, ex.getRequested());
        assertEquals(8, ex.getAvailable());
        assertTrue(ex.getMessage().contains("Requested: 20"));
        assertTrue(ex.getMessage().contains("Available: 8"));
        assertTrue(ex instanceof PharmacyException, "Must inherit from PharmacyException");
    }

    @Test
    void testValidationExceptionMessage() {
        ValidationException ex = new ValidationException("Medicine name cannot be blank.");
        assertTrue(ex instanceof PharmacyException);
        assertEquals("Medicine name cannot be blank.", ex.getMessage());
    }

    @Test
    void testDuplicateEntityException() {
        DuplicateEntityException ex = new DuplicateEntityException("A customer with this phone number already exists.");
        assertTrue(ex instanceof PharmacyException);
        assertEquals("A customer with this phone number already exists.", ex.getMessage());
    }
}
