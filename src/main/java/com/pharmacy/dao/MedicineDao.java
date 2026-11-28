package com.pharmacy.dao;

import com.pharmacy.model.Medicine;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object interface for Medicine entities.
 * Defines database contract according to the DAO pattern taught in Unit 4.
 */
public interface MedicineDao {
    List<Medicine> find(String nameSearch) throws Exception;
    List<Medicine> find(String nameSearch, boolean showInactive) throws Exception;
    Optional<Medicine> findById(long id) throws Exception;
    default Optional<Medicine> findById(Long id) throws Exception {
        return id == null ? Optional.empty() : findById(id.longValue());
    }
    boolean duplicate(String name, String manufacturer, long excludedId) throws Exception;
    long insert(String name, String manufacturer, String category, String unit, int reorderLevel) throws Exception;
    void update(long id, String name, String manufacturer, String category, String unit, int reorderLevel) throws Exception;
    void deactivate(long id) throws Exception;
    void reactivate(long id) throws Exception;
}
