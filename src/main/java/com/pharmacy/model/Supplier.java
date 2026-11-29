package com.pharmacy.model;

/**
 * Supplier domain entity representing medicine vendors/distributors.
 * Extends Person to inherit name and phone attributes, adding business address.
 */
public class Supplier extends Person {
    private static final long serialVersionUID = 1L;

    private String address;

    public Supplier() {
        super();
    }

    public Supplier(long id, String name, String phone, String address, boolean active) {
        super(id, name, phone, active);
        this.address = address == null ? "" : address.trim();
    }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address == null ? "" : address.trim(); }

    // Compatibility accessor
    public String address() { return getAddress(); }

    @Override
    public String getDisplaySummary() {
        return "Supplier #" + getId() + ": " + getName() + " (" + address + ")";
    }
}
