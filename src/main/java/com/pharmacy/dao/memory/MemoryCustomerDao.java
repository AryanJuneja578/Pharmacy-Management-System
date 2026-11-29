package com.pharmacy.dao.memory;

import com.pharmacy.dao.CustomerDao;
import com.pharmacy.dao.GenericDao;
import com.pharmacy.model.Customer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory implementation of CustomerDao for offline demonstration mode.
 */
public class MemoryCustomerDao implements CustomerDao, GenericDao<Customer, Long> {
    private static final MemoryCustomerDao INSTANCE = new MemoryCustomerDao();
    private final List<Customer> customers = Collections.synchronizedList(new ArrayList<>());
    private final AtomicLong idGenerator = new AtomicLong(100);

    private MemoryCustomerDao() {
        customers.add(new Customer(1L, "Rahul Sharma", "+91 9876543210", true));
        customers.add(new Customer(2L, "Priya Verma", "+91 9812345678", true));
        customers.add(new Customer(3L, "Amit Patel", "+91 9823456789", true));
    }

    public static MemoryCustomerDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<Customer> find(String search) {
        return find(search, false);
    }

    @Override
    public List<Customer> find(String search, boolean showInactive) {
        String query = search == null ? "" : search.trim().toLowerCase();
        synchronized (customers) {
            return customers.stream()
                    .filter(c -> (showInactive || c.isActive()))
                    .filter(c -> query.isEmpty() || c.getName().toLowerCase().contains(query))
                    .toList();
        }
    }

    @Override
    public Optional<Customer> findById(long id) {
        synchronized (customers) {
            return customers.stream().filter(c -> c.getId() == id).findFirst();
        }
    }

    @Override
    public Optional<Customer> findById(Long id) {
        return id == null ? Optional.empty() : findById(id.longValue());
    }

    @Override
    public List<Customer> findAll() {
        return find("", true);
    }

    @Override
    public boolean duplicate(String name, String phone, long excludedId) {
        synchronized (customers) {
            return customers.stream()
                    .anyMatch(c -> c.getId() != excludedId &&
                            c.getName().equalsIgnoreCase(name.trim()) &&
                            c.getPhone().equalsIgnoreCase(phone.trim()));
        }
    }

    @Override
    public long insert(String name, String phone) {
        long newId = idGenerator.incrementAndGet();
        customers.add(new Customer(newId, name, phone, true));
        return newId;
    }

    @Override
    public void update(long id, String name, String phone) {
        findById(id).ifPresent(c -> {
            c.setName(name);
            c.setPhone(phone);
        });
    }

    @Override
    public void deactivate(long id) {
        findById(id).ifPresent(c -> c.setActive(false));
    }

    @Override
    public void reactivate(long id) {
        findById(id).ifPresent(c -> c.setActive(true));
    }
}
