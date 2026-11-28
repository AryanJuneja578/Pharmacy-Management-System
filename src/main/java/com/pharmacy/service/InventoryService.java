package com.pharmacy.service;

import com.pharmacy.dao.InventoryDao;
import com.pharmacy.model.InventoryBatch;

import java.util.List;

public class InventoryService {
    private final InventoryDao inventory;

    public InventoryService() { this(new InventoryDao()); }
    public InventoryService(InventoryDao inventory) { this.inventory = inventory; }

    public List<InventoryBatch> findAll() throws Exception { return inventory.findAll(); }
}
