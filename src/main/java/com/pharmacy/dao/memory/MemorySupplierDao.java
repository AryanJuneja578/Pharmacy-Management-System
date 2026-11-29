package com.pharmacy.dao.memory;

import com.pharmacy.dao.GenericDao;
import com.pharmacy.dao.SupplierDao;
import com.pharmacy.model.Supplier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory implementation of SupplierDao for offline demonstration mode.
 */
public class MemorySupplierDao implements SupplierDao, GenericDao<Supplier, Long> {
    private static final MemorySupplierDao INSTANCE = new MemorySupplierDao();
    private final List<Supplier> suppliers = Collections.synchronizedList(new ArrayList<>());
    private final AtomicLong idGenerator = new AtomicLong(100);

    private MemorySupplierDao() {
        suppliers.add(new Supplier(1L, "Apollo Med Distributors", "011-23456789", "Connaught Place, New Delhi", true));
        suppliers.add(new Supplier(2L, "MedSource Wholesale", "022-87654321", "Andheri East, Mumbai", true));
    }

    public static MemorySupplierDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<Supplier> find(String nameSearch) {
        return find(nameSearch, false);
    }

    @Override
    public List<Supplier> find(String nameSearch, boolean showInactive) {
        String query = nameSearch == null ? "" : nameSearch.trim().toLowerCase();
        synchronized (suppliers) {
            return suppliers.stream()
                    .filter(s -> (showInactive || s.isActive()))
                    .filter(s -> query.isEmpty() || s.getName().toLowerCase().contains(query))
                    .toList();
        }
    }

    @Override
    public Optional<Supplier> findById(long id) {
        synchronized (suppliers) {
            return suppliers.stream().filter(s -> s.getId() == id).findFirst();
        }
    }

    @Override
    public Optional<Supplier> findById(Long id) {
        return id == null ? Optional.empty() : findById(id.longValue());
    }

    @Override
    public List<Supplier> findAll() {
        return find("", true);
    }

    @Override
    public boolean duplicate(String name, String phone, long excludedId) {
        synchronized (suppliers) {
            return suppliers.stream()
                    .anyMatch(s -> s.getId() != excludedId &&
                            s.getName().equalsIgnoreCase(name.trim()) &&
                            s.getPhone().equalsIgnoreCase(phone.trim()));
        }
    }

    @Override
    public long insert(String name, String phone, String address) {
        long newId = idGenerator.incrementAndGet();
        suppliers.add(new Supplier(newId, name, phone, address, true));
        return newId;
    }

    @Override
    public void update(long id, String name, String phone, String address) {
        findById(id).ifPresent(s -> {
            s.setName(name);
            s.setPhone(phone);
            s.setAddress(address);
        });
    }

    @Override
    public void deactivate(long id) {
        findById(id).ifPresent(s -> s.setActive(false));
    }

    @Override
    public void reactivate(long id) {
        findById(id).ifPresent(s -> s.setActive(true));
    }
}
