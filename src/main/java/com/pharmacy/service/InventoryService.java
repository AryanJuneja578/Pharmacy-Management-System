package com.pharmacy.service;

import com.pharmacy.dao.InventoryDao;
import com.pharmacy.dao.JdbcInventoryDao;
import com.pharmacy.model.InventoryBatch;
import com.pharmacy.util.AppLogger;

import java.util.List;
import java.util.logging.Logger;

/**
 * Service for querying inventory stock and batches.
 */
public class InventoryService {
    private static final Logger logger = AppLogger.getLogger(InventoryService.class);
    private final InventoryDao inventory;

    public InventoryService() {
        this(com.pharmacy.dao.DaoFactory.getInventoryDao());
    }

    public InventoryService(InventoryDao inventory) {
        this.inventory = inventory;
    }

    public List<InventoryBatch> findAll() throws Exception {
        logger.info("Fetching all inventory batches.");
        return inventory.findAll();
    }
}
