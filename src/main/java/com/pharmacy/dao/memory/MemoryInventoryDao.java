package com.pharmacy.dao.memory;

import com.pharmacy.dao.InventoryDao;
import com.pharmacy.model.InventoryBatch;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * In-memory implementation of InventoryDao with pre-loaded demo batches.
 */
public class MemoryInventoryDao implements InventoryDao {
    private static final MemoryInventoryDao INSTANCE = new MemoryInventoryDao();
    private final List<InventoryBatch> batches = Collections.synchronizedList(new ArrayList<>());

    private MemoryInventoryDao() {
        batches.add(new InventoryBatch(1L, "Paracetamol 500mg", "PARA-2025", LocalDate.of(2025, 1, 15), LocalDate.of(2027, 6, 30), 150));
        batches.add(new InventoryBatch(2L, "Amoxicillin 500mg", "AMOX-2024", LocalDate.of(2024, 6, 1), LocalDate.of(2026, 12, 15), 80));
        batches.add(new InventoryBatch(3L, "Cetirizine 10mg", "CET-EXPIRED", LocalDate.of(2023, 1, 1), LocalDate.of(2024, 5, 10), 20));
        batches.add(new InventoryBatch(4L, "Metformin 500mg", "MET-SOON", LocalDate.of(2024, 10, 1), LocalDate.now().plusDays(15), 15));
        batches.add(new InventoryBatch(5L, "Ibuprofen 400mg", "IBU-2025", LocalDate.of(2025, 2, 1), LocalDate.of(2027, 8, 20), 120));
    }

    public static MemoryInventoryDao getInstance() {
        return INSTANCE;
    }

    public List<InventoryBatch> getInternalList() {
        return batches;
    }

    @Override
    public List<InventoryBatch> findAll() {
        synchronized (batches) {
            return new ArrayList<>(batches);
        }
    }
}
