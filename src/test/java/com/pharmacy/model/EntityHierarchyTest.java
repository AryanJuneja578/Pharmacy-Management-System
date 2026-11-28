package com.pharmacy.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying OOP concepts: Abstraction, Inheritance, Polymorphism,
 * and Encapsulation across domain entities (Unit 1 of UCS553).
 */
public class EntityHierarchyTest {

    @Test
    void testCustomerInheritanceAndPolymorphism() {
        // Person inheritance: Customer inherits name and phone from Person, and id/active from BaseEntity
        Customer customer = new Customer(101L, "Raman Sharma", "+91 9876543210", true);

        assertEquals(101L, customer.getId());
        assertEquals("Raman Sharma", customer.getName());
        assertEquals("+91 9876543210", customer.getPhone());
        assertTrue(customer.isActive());

        // Polymorphic call via BaseEntity reference (Dynamic Method Dispatch)
        BaseEntity entityRef = customer;
        String summary = entityRef.getDisplaySummary();
        assertTrue(summary.contains("Customer #101"));
        assertTrue(summary.contains("Raman Sharma"));
    }

    @Test
    void testSupplierInheritanceAndPolymorphism() {
        Supplier supplier = new Supplier(202L, "Apex Pharma Distributors", "011-23456789", "Sector 17, Chandigarh", true);

        assertEquals(202L, supplier.getId());
        assertEquals("Apex Pharma Distributors", supplier.getName());
        assertEquals("011-23456789", supplier.getPhone());
        assertEquals("Sector 17, Chandigarh", supplier.getAddress());
        assertTrue(supplier.isActive());

        // Polymorphic call via BaseEntity reference
        BaseEntity entityRef = supplier;
        String summary = entityRef.getDisplaySummary();
        assertTrue(summary.contains("Supplier #202"));
        assertTrue(summary.contains("Apex Pharma Distributors"));
        assertTrue(summary.contains("Sector 17, Chandigarh"));
    }

    @Test
    void testMedicineEncapsulationAndValidation() {
        // Negative reorder level should be clamped to 0 defensively
        Medicine medicine = new Medicine(1L, "Paracetamol 500mg", "Cipla Ltd", "Analgesic", "Strip", -5, true);

        assertEquals("Paracetamol 500mg", medicine.getName());
        assertEquals("Cipla Ltd", medicine.getManufacturer());
        assertEquals("Analgesic", medicine.getCategory());
        assertEquals("Strip", medicine.getUnit());
        assertEquals(0, medicine.getReorderLevel(), "Negative reorder level must be clamped to 0");
        assertTrue(medicine.isActive());

        // Test mutating properties through validated setters
        medicine.setReorderLevel(25);
        assertEquals(25, medicine.getReorderLevel());

        medicine.setName("Paracetamol 650mg");
        assertEquals("Paracetamol 650mg", medicine.getName());

        // Polymorphic summary
        BaseEntity entityRef = medicine;
        assertTrue(entityRef.getDisplaySummary().contains("Paracetamol 650mg"));
        assertTrue(entityRef.getDisplaySummary().contains("Cipla Ltd"));
    }

    @Test
    void testEntityIdentityEqualsAndHashCode() {
        Customer c1 = new Customer(50L, "Amit", "9999999999", true);
        Customer c2 = new Customer(50L, "Amit Kumar", "9999999999", true);
        Customer c3 = new Customer(51L, "Amit", "9999999999", true);

        // Two entities with the same ID represent the same underlying database row
        assertEquals(c1, c2);
        assertEquals(c1.hashCode(), c2.hashCode());

        // Different IDs are not equal
        assertNotEquals(c1, c3);
    }
}
