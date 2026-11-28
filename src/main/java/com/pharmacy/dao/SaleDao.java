package com.pharmacy.dao;

import com.pharmacy.model.SellableBatch;
import java.time.LocalDate;
import java.util.List;

/**
 * Data Access Object interface for processing retail sales transactions.
 * Manages atomic inventory reductions and sale records.
 */
public interface SaleDao {
    SaleTransaction beginTransaction() throws Exception;

    interface SaleTransaction extends AutoCloseable {
        LockedStock lockSellableBatches(long medicineId, LocalDate saleDate) throws Exception;
        long insertSale(LocalDate saleDate, long totalPaise) throws Exception;
        long insertSale(Long customerId, LocalDate saleDate, long totalPaise) throws Exception;
        void decreaseBatch(long batchId, int quantity) throws Exception;
        void insertSaleItem(long saleId, long batchId, int quantity, long unitPricePaise) throws Exception;
        void commit() throws Exception;
        @Override
        void close() throws Exception;
    }

    // Alias interface for backwards compatibility with existing callers
    interface Transaction extends SaleTransaction { }

    record LockedStock(String medicineName, List<SellableBatch> batches) { }
}
