package com.pharmacy.service;

import com.pharmacy.dao.JdbcMedicineDao;
import com.pharmacy.dao.MedicineDao;
import com.pharmacy.exception.DuplicateEntityException;
import com.pharmacy.exception.ValidationException;
import com.pharmacy.model.Medicine;
import com.pharmacy.util.AppLogger;

import java.util.List;
import java.util.logging.Logger;

/**
 * Service managing medicines, categories, and inventory reorder levels.
 */
public class MedicineService {
    private static final Logger logger = AppLogger.getLogger(MedicineService.class);
    private final MedicineDao medicines;

    public MedicineService() {
        this(com.pharmacy.dao.DaoFactory.getMedicineDao());
    }

    public MedicineService(MedicineDao medicines) {
        this.medicines = medicines;
    }

    public List<Medicine> find(String nameSearch) throws Exception {
        return medicines.find(nameSearch == null ? "" : nameSearch.strip());
    }

    public List<Medicine> find(String nameSearch, boolean showInactive) throws Exception {
        return medicines.find(nameSearch == null ? "" : nameSearch.strip(), showInactive);
    }

    public long add(String name, String manufacturer, String category, String unit, String reorderLevel) throws Exception {
        MedicineInput input = validate(name, manufacturer, category, unit, reorderLevel);
        rejectDuplicate(input, 0);
        logger.info("Adding medicine: " + input.name() + " (" + input.manufacturer() + ")");
        return medicines.insert(input.name(), input.manufacturer(), input.category(), input.unit(), input.reorderLevel());
    }

    public void edit(long id, String name, String manufacturer, String category, String unit, String reorderLevel) throws Exception {
        MedicineInput input = validate(name, manufacturer, category, unit, reorderLevel);
        rejectDuplicate(input, id);
        logger.info("Editing medicine #" + id + ": " + input.name());
        medicines.update(id, input.name(), input.manufacturer(), input.category(), input.unit(), input.reorderLevel());
    }

    public void deactivate(long id) throws Exception {
        logger.info("Deactivating medicine #" + id);
        medicines.deactivate(id);
    }

    public void reactivate(long id) throws Exception {
        logger.info("Reactivating medicine #" + id);
        medicines.reactivate(id);
    }

    private void rejectDuplicate(MedicineInput input, long excludedId) throws Exception {
        if (medicines.duplicate(input.name(), input.manufacturer(), excludedId)) {
            throw new DuplicateEntityException("A medicine with this name and manufacturer already exists, including inactive records.");
        }
    }

    private static MedicineInput validate(String name, String manufacturer, String category, String unit, String reorderLevel) throws ValidationException {
        String cleanName = required(name, "Name", 200);
        String cleanManufacturer = required(manufacturer, "Manufacturer", 200);
        String cleanCategory = required(category, "Category", 100);
        String cleanUnit = required(unit, "Unit", 50);
        String number = reorderLevel == null ? "" : reorderLevel.strip();
        if (!number.matches("[0-9]+")) {
            throw new ValidationException("Reorder level must be a whole number of 0 or more.");
        }
        int parsed;
        try {
            parsed = Integer.parseInt(number);
        } catch (NumberFormatException e) {
            throw new ValidationException("Reorder level is too large.");
        }
        return new MedicineInput(cleanName, cleanManufacturer, cleanCategory, cleanUnit, parsed);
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

    private record MedicineInput(String name, String manufacturer, String category, String unit, int reorderLevel) { }
}
