package com.pharmacy.dao.memory;

import com.pharmacy.dao.SaleDao;
import com.pharmacy.model.InventoryBatch;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.SellableBatch;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory implementation of SaleDao for offline demonstration mode.
 */
public class MemorySaleDao implements SaleDao {
    private static final MemorySaleDao INSTANCE = new MemorySaleDao();
    private final AtomicLong saleIdGen = new AtomicLong(1000);

    private MemorySaleDao() {}

    public static MemorySaleDao getInstance() {
        return INSTANCE;
    }

    @Override
    public SaleTransaction beginTransaction() {
        return new MemorySaleTransaction();
    }

    private class MemorySaleTransaction implements Transaction {
        private final List<Runnable> rollbackActions = new ArrayList<>();
        private boolean committed = false;

        @Override
        public LockedStock lockSellableBatches(long medicineId, LocalDate saleDate) {
            Medicine medicine = MemoryMedicineDao.getInstance().findById(medicineId)
                    .orElseThrow(() -> new IllegalArgumentException("Selected medicine does not exist."));

            List<InventoryBatch> allBatches = MemoryInventoryDao.getInstance().findAll();
            List<SellableBatch> sellable = new ArrayList<>();
            for (InventoryBatch b : allBatches) {
                if (b.medicineName().equalsIgnoreCase(medicine.getName()) &&
                        !b.expiryDate().isBefore(saleDate) && b.quantity() > 0) {
                    // Default demo selling price: Rs 45.00 (4500 paise)
                    sellable.add(new SellableBatch(b.id(), b.batchNumber(), b.expiryDate(), b.quantity(), 4500L));
                }
            }
            return new LockedStock(medicine.getName(), sellable);
        }

        @Override
        public long insertSale(LocalDate saleDate, long totalPaise) {
            return insertSale(null, saleDate, totalPaise);
        }

        @Override
        public long insertSale(Long customerId, LocalDate saleDate, long totalPaise) {
            return saleIdGen.incrementAndGet();
        }

        @Override
        public void decreaseBatch(long batchId, int quantity) {
            List<InventoryBatch> list = MemoryInventoryDao.getInstance().getInternalList();
            synchronized (list) {
                for (int i = 0; i < list.size(); i++) {
                    InventoryBatch b = list.get(i);
                    if (b.id() == batchId) {
                        int oldQty = b.quantity();
                        InventoryBatch updated = new InventoryBatch(b.id(), b.medicineName(), b.batchNumber(), b.mfgDate(), b.expiryDate(), oldQty - quantity);
                        list.set(i, updated);
                        rollbackActions.add(() -> {
                            synchronized (list) {
                                for (int j = 0; j < list.size(); j++) {
                                    if (list.get(j).id() == batchId) {
                                        list.set(j, b);
                                        break;
                                    }
                                }
                            }
                        });
                        break;
                    }
                }
            }
        }

        @Override
        public void insertSaleItem(long saleId, long batchId, int quantity, long unitPricePaise) {
            // No-op for in-memory ledger
        }

        @Override
        public void commit() {
            committed = true;
            rollbackActions.clear();
        }

        @Override
        public void close() {
            if (!committed) {
                // Undo the latest change first when a batch appears in multiple cart rows.
                for (int i = rollbackActions.size() - 1; i >= 0; i--) {
                    rollbackActions.get(i).run();
                }
            }
        }
    }
}
