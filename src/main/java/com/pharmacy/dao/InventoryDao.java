package com.pharmacy.dao;

import com.pharmacy.model.InventoryBatch;
import java.util.List;

/**
 * Data Access Object interface for querying inventory batches.
 */
public interface InventoryDao {
    List<InventoryBatch> findAll() throws Exception;
}
