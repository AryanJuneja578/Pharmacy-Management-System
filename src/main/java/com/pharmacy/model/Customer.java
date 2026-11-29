package com.pharmacy.model;

/**
 * Customer domain entity representing retail buyers.
 * Extends Person to inherit name and phone attributes.
 */
public class Customer extends Person {
    private static final long serialVersionUID = 1L;

    public Customer() {
        super();
    }

    public Customer(long id, String name, String phone, boolean active) {
        super(id, name, phone, active);
    }

    @Override
    public String getDisplaySummary() {
        return "Customer #" + getId() + ": " + getName() + " (" + getPhone() + ")";
    }
}
