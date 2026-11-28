package com.pharmacy.dao;

import com.pharmacy.model.Customer;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object interface for Customer entities.
 */
public interface CustomerDao {
    List<Customer> find(String search) throws Exception;
    List<Customer> find(String search, boolean showInactive) throws Exception;
    Optional<Customer> findById(long id) throws Exception;
    default Optional<Customer> findById(Long id) throws Exception {
        return id == null ? Optional.empty() : findById(id.longValue());
    }
    boolean duplicate(String name, String phone, long excludedId) throws Exception;
    long insert(String name, String phone) throws Exception;
    void update(long id, String name, String phone) throws Exception;
    void deactivate(long id) throws Exception;
    void reactivate(long id) throws Exception;
}
