package com.pharmacy.service;

import com.pharmacy.dao.MedicineDao;
import com.pharmacy.model.Medicine;

import java.util.List;

public class MedicineService {
    private final MedicineDao medicines;

    public MedicineService() { this(new MedicineDao()); }
    public MedicineService(MedicineDao medicines) { this.medicines = medicines; }

    public List<Medicine> find(String nameSearch) throws Exception {
        return medicines.find(nameSearch == null ? "" : nameSearch.strip());
    }

    public List<Medicine> find(String nameSearch, boolean showInactive) throws Exception {
        return medicines.find(nameSearch == null ? "" : nameSearch.strip(), showInactive);
    }

    public long add(String name, String manufacturer, String category, String unit, String reorderLevel) throws Exception {
        MedicineInput input = validate(name, manufacturer, category, unit, reorderLevel);
        rejectDuplicate(input, 0);
        return medicines.insert(input.name(), input.manufacturer(), input.category(), input.unit(), input.reorderLevel());
    }

    public void edit(long id, String name, String manufacturer, String category, String unit, String reorderLevel) throws Exception {
        MedicineInput input = validate(name, manufacturer, category, unit, reorderLevel);
        rejectDuplicate(input, id);
        medicines.update(id, input.name(), input.manufacturer(), input.category(), input.unit(), input.reorderLevel());
    }

    public void deactivate(long id) throws Exception { medicines.deactivate(id); }
    public void reactivate(long id) throws Exception { medicines.reactivate(id); }

    private void rejectDuplicate(MedicineInput input, long excludedId) throws Exception {
        if (medicines.duplicate(input.name(), input.manufacturer(), excludedId)) {
            throw new IllegalArgumentException("A medicine with this name and manufacturer already exists, including inactive records.");
        }
    }

    private static MedicineInput validate(String name, String manufacturer, String category, String unit, String reorderLevel) {
        String cleanName = required(name, "Name", 200);
        String cleanManufacturer = required(manufacturer, "Manufacturer", 200);
        String cleanCategory = required(category, "Category", 100);
        String cleanUnit = required(unit, "Unit", 50);
        String number = reorderLevel == null ? "" : reorderLevel.strip();
        if (!number.matches("[0-9]+")) throw new IllegalArgumentException("Reorder level must be a whole number of 0 or more.");
        int parsed;
        try { parsed = Integer.parseInt(number); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Reorder level is too large."); }
        return new MedicineInput(cleanName, cleanManufacturer, cleanCategory, cleanUnit, parsed);
    }

    private static String required(String value, String label, int maxLength) {
        String clean = value == null ? "" : value.strip();
        if (clean.isEmpty()) throw new IllegalArgumentException(label + " is required.");
        if (clean.codePointCount(0, clean.length()) > maxLength) throw new IllegalArgumentException(label + " must be at most " + maxLength + " characters.");
        return clean;
    }

    private record MedicineInput(String name, String manufacturer, String category, String unit, int reorderLevel) { }
}
