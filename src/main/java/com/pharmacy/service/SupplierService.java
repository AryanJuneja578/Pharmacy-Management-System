package com.pharmacy.service;

import com.pharmacy.dao.SupplierDao;
import com.pharmacy.model.Supplier;

import java.util.List;

public class SupplierService {
    private final SupplierDao suppliers;

    public SupplierService() { this(new SupplierDao()); }
    public SupplierService(SupplierDao suppliers) { this.suppliers = suppliers; }

    public List<Supplier> find(String nameSearch) throws Exception {
        return suppliers.find(nameSearch == null ? "" : nameSearch.strip());
    }

    public List<Supplier> find(String nameSearch, boolean showInactive) throws Exception {
        return suppliers.find(nameSearch == null ? "" : nameSearch.strip(), showInactive);
    }

    public long add(String name, String phone, String address) throws Exception {
        SupplierInput input = validate(name, phone, address);
        rejectDuplicate(input, 0);
        return suppliers.insert(input.name(), input.phone(), input.address());
    }

    public void edit(long id, String name, String phone, String address) throws Exception {
        SupplierInput input = validate(name, phone, address);
        rejectDuplicate(input, id);
        suppliers.update(id, input.name(), input.phone(), input.address());
    }

    public void deactivate(long id) throws Exception { suppliers.deactivate(id); }
    public void reactivate(long id) throws Exception { suppliers.reactivate(id); }

    private void rejectDuplicate(SupplierInput input, long excludedId) throws Exception {
        if (suppliers.duplicate(input.name(), input.phone(), excludedId)) {
            throw new IllegalArgumentException("A supplier with this name and phone already exists, including inactive records.");
        }
    }

    private static SupplierInput validate(String name, String phone, String address) {
        String cleanName = required(name, "Name", 200);
        String cleanPhone = required(phone, "Phone", 50);
        if (!cleanPhone.matches("\\+?[0-9][0-9 -]*")) {
            throw new IllegalArgumentException("Phone may contain digits, spaces, hyphens, and an optional leading + only.");
        }
        long digits = cleanPhone.chars().filter(Character::isDigit).count();
        if (digits < 7 || digits > 15) throw new IllegalArgumentException("Phone must contain 7 to 15 digits.");
        String cleanAddress = address == null ? "" : address.strip();
        if (cleanAddress.codePointCount(0, cleanAddress.length()) > 500) {
            throw new IllegalArgumentException("Address must be at most 500 characters.");
        }
        return new SupplierInput(cleanName, cleanPhone, cleanAddress);
    }

    private static String required(String value, String label, int maxLength) {
        String clean = value == null ? "" : value.strip();
        if (clean.isEmpty()) throw new IllegalArgumentException(label + " is required.");
        if (clean.codePointCount(0, clean.length()) > maxLength) throw new IllegalArgumentException(label + " must be at most " + maxLength + " characters.");
        return clean;
    }

    private record SupplierInput(String name, String phone, String address) { }
}
