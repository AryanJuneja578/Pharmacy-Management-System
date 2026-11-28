package com.pharmacy.dao.memory;

import com.pharmacy.dao.GenericDao;
import com.pharmacy.dao.MedicineDao;
import com.pharmacy.model.Medicine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory implementation of MedicineDao for offline demonstration mode.
 */
public class MemoryMedicineDao implements MedicineDao, GenericDao<Medicine, Long> {
    private static final MemoryMedicineDao INSTANCE = new MemoryMedicineDao();
    private final List<Medicine> medicines = Collections.synchronizedList(new ArrayList<>());
    private final AtomicLong idGenerator = new AtomicLong(100);

    private MemoryMedicineDao() {
        medicines.add(new Medicine(1L, "Paracetamol 500mg", "Cipla Ltd", "Analgesic", "Strip", 20, true));
        medicines.add(new Medicine(2L, "Amoxicillin 500mg", "Sun Pharma", "Antibiotic", "Capsule", 15, true));
        medicines.add(new Medicine(3L, "Cetirizine 10mg", "Dr. Reddy's", "Antihistamine", "Tablet", 10, true));
        medicines.add(new Medicine(4L, "Metformin 500mg", "Lupin Ltd", "Antidiabetic", "Tablet", 25, true));
        medicines.add(new Medicine(5L, "Ibuprofen 400mg", "Abbott Healthcare", "NSAID", "Tablet", 15, true));
    }

    public static MemoryMedicineDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<Medicine> find(String nameSearch) {
        return find(nameSearch, false);
    }

    @Override
    public List<Medicine> find(String nameSearch, boolean showInactive) {
        String query = nameSearch == null ? "" : nameSearch.trim().toLowerCase();
        synchronized (medicines) {
            return medicines.stream()
                    .filter(m -> (showInactive || m.isActive()))
                    .filter(m -> query.isEmpty() || m.getName().toLowerCase().contains(query))
                    .toList();
        }
    }

    @Override
    public Optional<Medicine> findById(long id) {
        synchronized (medicines) {
            return medicines.stream().filter(m -> m.getId() == id).findFirst();
        }
    }

    @Override
    public Optional<Medicine> findById(Long id) {
        return id == null ? Optional.empty() : findById(id.longValue());
    }

    @Override
    public List<Medicine> findAll() {
        return find("", true);
    }

    @Override
    public boolean duplicate(String name, String manufacturer, long excludedId) {
        synchronized (medicines) {
            return medicines.stream()
                    .anyMatch(m -> m.getId() != excludedId &&
                            m.getName().equalsIgnoreCase(name.trim()) &&
                            m.getManufacturer().equalsIgnoreCase(manufacturer.trim()));
        }
    }

    @Override
    public long insert(String name, String manufacturer, String category, String unit, int reorderLevel) {
        long newId = idGenerator.incrementAndGet();
        Medicine medicine = new Medicine(newId, name, manufacturer, category, unit, reorderLevel, true);
        medicines.add(medicine);
        return newId;
    }

    @Override
    public void update(long id, String name, String manufacturer, String category, String unit, int reorderLevel) {
        findById(id).ifPresent(m -> {
            m.setName(name);
            m.setManufacturer(manufacturer);
            m.setCategory(category);
            m.setUnit(unit);
            m.setReorderLevel(reorderLevel);
        });
    }

    @Override
    public void deactivate(long id) {
        findById(id).ifPresent(m -> m.setActive(false));
    }

    @Override
    public void reactivate(long id) {
        findById(id).ifPresent(m -> m.setActive(true));
    }
}
