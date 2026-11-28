package com.pharmacy.dao.memory;

import com.pharmacy.dao.PurchaseDao;
import com.pharmacy.model.InventoryBatch;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.PurchaseRequest;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory implementation of PurchaseDao for offline demonstration mode.
 */
public class MemoryPurchaseDao implements PurchaseDao {
    private static final MemoryPurchaseDao INSTANCE = new MemoryPurchaseDao();
    private final AtomicLong purchaseIdGen = new AtomicLong(500);
    private final AtomicLong batchIdGen = new AtomicLong(200);

    private MemoryPurchaseDao() {}

    public static MemoryPurchaseDao getInstance() {
        return INSTANCE;
    }

    @Override
    public long create(PurchaseRequest purchase) {
        Medicine medicine = MemoryMedicineDao.getInstance().findById(purchase.medicineId())
                .orElseThrow(() -> new IllegalArgumentException("Selected medicine does not exist."));

        List<InventoryBatch> list = MemoryInventoryDao.getInstance().getInternalList();
        synchronized (list) {
            boolean found = false;
            for (int i = 0; i < list.size(); i++) {
                InventoryBatch b = list.get(i);
                if (b.medicineName().equalsIgnoreCase(medicine.getName()) && b.batchNumber().equalsIgnoreCase(purchase.batchNumber())) {
                    InventoryBatch updated = new InventoryBatch(b.id(), b.medicineName(), b.batchNumber(), b.mfgDate(), b.expiryDate(), b.quantity() + purchase.quantity());
                    list.set(i, updated);
                    found = true;
                    break;
                }
            }
            if (!found) {
                list.add(new InventoryBatch(batchIdGen.incrementAndGet(), medicine.getName(), purchase.batchNumber(),
                        purchase.mfgDate(), purchase.expiryDate(), purchase.quantity()));
            }
        }
        return purchaseIdGen.incrementAndGet();
    }
}
