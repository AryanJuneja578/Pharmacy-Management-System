package com.pharmacy.dao;

import com.pharmacy.model.Supplier;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object interface for Supplier entities.
 */
public interface SupplierDao {
    List<Supplier> find(String nameSearch) throws Exception;
    List<Supplier> find(String nameSearch, boolean showInactive) throws Exception;
    Optional<Supplier> findById(long id) throws Exception;
    default Optional<Supplier> findById(Long id) throws Exception {
        return id == null ? Optional.empty() : findById(id.longValue());
    }
    boolean duplicate(String name, String phone, long excludedId) throws Exception;
    long insert(String name, String phone, String address) throws Exception;
    void update(long id, String name, String phone, String address) throws Exception;
    void deactivate(long id) throws Exception;
    void reactivate(long id) throws Exception;
}
