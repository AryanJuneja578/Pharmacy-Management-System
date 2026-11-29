package com.pharmacy.dao.memory;

import com.pharmacy.dao.DashboardDao;
import com.pharmacy.model.DashboardBatch;
import com.pharmacy.model.DashboardData;
import com.pharmacy.model.InventoryBatch;
import com.pharmacy.model.LowStockMedicine;
import com.pharmacy.model.Medicine;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * In-memory implementation of DashboardDao computing statistics dynamically.
 */
public class MemoryDashboardDao implements DashboardDao {
    private static final MemoryDashboardDao INSTANCE = new MemoryDashboardDao();

    private MemoryDashboardDao() {}

    public static MemoryDashboardDao getInstance() {
        return INSTANCE;
    }

    @Override
    public DashboardData load(LocalDate today) {
        List<Medicine> medicines = MemoryMedicineDao.getInstance().find("", false);
        List<InventoryBatch> batches = MemoryInventoryDao.getInstance().findAll();

        List<LowStockMedicine> lowStock = new ArrayList<>();
        for (Medicine m : medicines) {
            long totalStock = batches.stream()
                    .filter(b -> b.medicineName().equalsIgnoreCase(m.getName()) && b.expiryDate().isAfter(today))
                    .mapToLong(InventoryBatch::quantity)
                    .sum();
            if (totalStock <= m.getReorderLevel()) {
                lowStock.add(new LowStockMedicine(m.getName(), m.getUnit(), m.getReorderLevel(), totalStock));
            }
        }

        List<DashboardBatch> expired = batches.stream()
                .filter(b -> b.expiryDate().isBefore(today) && b.quantity() > 0)
                .map(b -> new DashboardBatch(b.medicineName(), b.batchNumber(), b.expiryDate(), b.quantity()))
                .toList();

        List<DashboardBatch> expiringSoon = batches.stream()
                .filter(b -> !b.expiryDate().isBefore(today) && !b.expiryDate().isAfter(today.plusDays(30)) && b.quantity() > 0)
                .map(b -> new DashboardBatch(b.medicineName(), b.batchNumber(), b.expiryDate(), b.quantity()))
                .toList();

        return new DashboardData(lowStock, expired, expiringSoon);
    }
}
