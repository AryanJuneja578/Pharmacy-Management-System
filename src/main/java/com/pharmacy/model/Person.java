package com.pharmacy.model;

/**
 * Abstract person entity representing contacts in the pharmacy system.
 * Inherited by Customer and Supplier to demonstrate code reuse through inheritance.
 */
public abstract class Person extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private String name;
    private String phone;

    public Person() {
        super();
    }

    public Person(long id, String name, String phone, boolean active) {
        super(id, active);
        this.name = name == null ? "" : name.trim();
        this.phone = phone == null ? "" : phone.trim();
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? "" : name.trim(); }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone == null ? "" : phone.trim(); }

    // Compatibility accessors
    public String name() { return getName(); }
    public String phone() { return getPhone(); }

    @Override
    public String toString() {
        return name;
    }
}
