package com.pharmacy.service;

import com.pharmacy.dao.JdbcSupplierDao;
import com.pharmacy.dao.SupplierDao;
import com.pharmacy.exception.DuplicateEntityException;
import com.pharmacy.exception.ValidationException;
import com.pharmacy.model.Supplier;
import com.pharmacy.util.AppLogger;

import java.util.List;
import java.util.logging.Logger;

/**
 * Service orchestrating supplier business logic and validation.
 */
public class SupplierService {
    private static final Logger logger = AppLogger.getLogger(SupplierService.class);
    private final SupplierDao suppliers;

    public SupplierService() {
        this(com.pharmacy.dao.DaoFactory.getSupplierDao());
    }

    public SupplierService(SupplierDao suppliers) {
        this.suppliers = suppliers;
    }

    public List<Supplier> find(String nameSearch) throws Exception {
        return suppliers.find(nameSearch == null ? "" : nameSearch.strip());
    }

    public List<Supplier> find(String nameSearch, boolean showInactive) throws Exception {
        return suppliers.find(nameSearch == null ? "" : nameSearch.strip(), showInactive);
    }

    public long add(String name, String phone, String address) throws Exception {
        SupplierInput input = validate(name, phone, address);
        rejectDuplicate(input, 0);
        logger.info("Adding supplier: " + input.name());
        return suppliers.insert(input.name(), input.phone(), input.address());
    }

    public void edit(long id, String name, String phone, String address) throws Exception {
        SupplierInput input = validate(name, phone, address);
        rejectDuplicate(input, id);
        logger.info("Editing supplier #" + id + ": " + input.name());
        suppliers.update(id, input.name(), input.phone(), input.address());
    }

    public void deactivate(long id) throws Exception {
        logger.info("Deactivating supplier #" + id);
        suppliers.deactivate(id);
    }

    public void reactivate(long id) throws Exception {
        logger.info("Reactivating supplier #" + id);
        suppliers.reactivate(id);
    }

    private void rejectDuplicate(SupplierInput input, long excludedId) throws Exception {
        if (suppliers.duplicate(input.name(), input.phone(), excludedId)) {
            throw new DuplicateEntityException("A supplier with this name and phone already exists, including inactive records.");
        }
    }

    private static SupplierInput validate(String name, String phone, String address) throws ValidationException {
        String cleanName = required(name, "Name", 200);
        String cleanPhone = required(phone, "Phone", 50);
        if (!cleanPhone.matches("\\+?[0-9][0-9 -]*")) {
            throw new ValidationException("Phone may contain digits, spaces, hyphens, and an optional leading + only.");
        }
        long digits = cleanPhone.chars().filter(Character::isDigit).count();
        if (digits < 7 || digits > 15) {
            throw new ValidationException("Phone must contain 7 to 15 digits.");
        }
        String cleanAddress = address == null ? "" : address.strip();
        if (cleanAddress.codePointCount(0, cleanAddress.length()) > 500) {
            throw new ValidationException("Address must be at most 500 characters.");
        }
        return new SupplierInput(cleanName, cleanPhone, cleanAddress);
    }

    private static String required(String value, String label, int maxLength) throws ValidationException {
        String clean = value == null ? "" : value.strip();
        if (clean.isEmpty()) {
            throw new ValidationException(label + " is required.");
        }
        if (clean.codePointCount(0, clean.length()) > maxLength) {
            throw new ValidationException(label + " must be at most " + maxLength + " characters.");
        }
        return clean;
    }

    private record SupplierInput(String name, String phone, String address) { }
}
