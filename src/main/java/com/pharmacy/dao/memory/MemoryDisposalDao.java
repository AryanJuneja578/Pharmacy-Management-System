package com.pharmacy.dao.memory;

import com.pharmacy.dao.DisposalDao;
import com.pharmacy.model.DisposalRecord;
import com.pharmacy.model.InventoryBatch;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory implementation of DisposalDao for offline demonstration mode.
 */
public class MemoryDisposalDao implements DisposalDao {
    private static final MemoryDisposalDao INSTANCE = new MemoryDisposalDao();
    private final List<DisposalRecord> disposals = Collections.synchronizedList(new ArrayList<>());
    private final AtomicLong disposalIdGen = new AtomicLong(300);

    private MemoryDisposalDao() {}

    public static MemoryDisposalDao getInstance() {
        return INSTANCE;
    }

    @Override
    public long recordDisposal(long batchId, int quantity, LocalDate disposalDate, String reason) {
        List<InventoryBatch> list = MemoryInventoryDao.getInstance().getInternalList();
        String medicineName = "Medicine";
        String batchNumber = "B-000";

        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                InventoryBatch b = list.get(i);
                if (b.id() == batchId) {
                    medicineName = b.medicineName();
                    batchNumber = b.batchNumber();
                    int newQty = Math.max(0, b.quantity() - quantity);
                    list.set(i, new InventoryBatch(b.id(), b.medicineName(), b.batchNumber(), b.mfgDate(), b.expiryDate(), newQty));
                    break;
                }
            }
        }

        long newId = disposalIdGen.incrementAndGet();
        disposals.add(new DisposalRecord(newId, batchId, medicineName, batchNumber, quantity, disposalDate, reason));
        return newId;
    }

    @Override
    public List<DisposalRecord> findAll() {
        synchronized (disposals) {
            return new ArrayList<>(disposals);
        }
    }
}
