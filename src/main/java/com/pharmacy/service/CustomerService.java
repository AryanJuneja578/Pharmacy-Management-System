package com.pharmacy.service;

import com.pharmacy.dao.CustomerDao;
import com.pharmacy.model.Customer;
import java.util.List;

public class CustomerService {
    private final CustomerDao customers;
    public CustomerService() { this(new CustomerDao()); }
    public CustomerService(CustomerDao customers) { this.customers = customers; }

    public List<Customer> find(String search) throws Exception { return customers.find(search == null ? "" : search.strip()); }
    public List<Customer> find(String search, boolean showInactive) throws Exception {
        return customers.find(search == null ? "" : search.strip(), showInactive);
    }
    public long add(String name, String phone) throws Exception {
        Input input = validate(name, phone); rejectDuplicate(input, 0); return customers.insert(input.name(), input.phone());
    }
    public void edit(long id, String name, String phone) throws Exception {
        Input input = validate(name, phone); rejectDuplicate(input, id); customers.update(id, input.name(), input.phone());
    }
    public void deactivate(long id) throws Exception { customers.deactivate(id); }
    public void reactivate(long id) throws Exception { customers.reactivate(id); }
    private void rejectDuplicate(Input input, long excludedId) throws Exception {
        if (customers.duplicate(input.name(), input.phone(), excludedId))
            throw new IllegalArgumentException("A customer with this name and phone already exists, including inactive records.");
    }
    private static Input validate(String name, String phone) {
        String cleanName = required(name, "Name", 200);
        String cleanPhone = required(phone, "Phone", 50);
        if (!cleanPhone.matches("\\+?[0-9][0-9 -]*"))
            throw new IllegalArgumentException("Phone may contain digits, spaces, hyphens, and an optional leading + only.");
        long digits = cleanPhone.chars().filter(Character::isDigit).count();
        if (digits < 7 || digits > 15) throw new IllegalArgumentException("Phone must contain 7 to 15 digits.");
        return new Input(cleanName, cleanPhone);
    }
    private static String required(String value, String label, int maxLength) {
        String clean = value == null ? "" : value.strip();
        if (clean.isEmpty()) throw new IllegalArgumentException(label + " is required.");
        if (clean.codePointCount(0, clean.length()) > maxLength)
            throw new IllegalArgumentException(label + " must be at most " + maxLength + " characters.");
        return clean;
    }
    private record Input(String name, String phone) { }
}
