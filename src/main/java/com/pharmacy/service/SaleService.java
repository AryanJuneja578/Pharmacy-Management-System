package com.pharmacy.service;

import com.pharmacy.dao.SaleDao;
import com.pharmacy.model.SaleLine;
import com.pharmacy.model.SaleReceipt;
import com.pharmacy.model.SellableBatch;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SaleService {
    private final SaleDao sales;

    public SaleService() { this(new SaleDao()); }
    public SaleService(SaleDao sales) { this.sales = sales; }

    public SaleReceipt sell(long medicineId, String requestedQuantity) throws Exception {
        if (medicineId <= 0) throw new IllegalArgumentException("Select a medicine.");
        int quantity = parseQuantity(requestedQuantity);
        LocalDate saleDate = LocalDate.now();

        try (SaleDao.Transaction transaction = sales.beginTransaction()) {
            SaleDao.LockedStock stock = transaction.lockSellableBatches(medicineId, saleDate);
            List<SellableBatch> batches = stock.batches().stream()
                    .sorted(Comparator.comparing(SellableBatch::expiryDate).thenComparingLong(SellableBatch::id))
                    .toList();
            long available = batches.stream().mapToLong(SellableBatch::quantity).sum();
            if (available < quantity) {
                throw new IllegalArgumentException("Not enough sellable stock. Available: " + available + ".");
            }

            List<Allocation> allocations = allocate(batches, quantity);
            long totalPaise = allocations.stream().mapToLong(Allocation::totalPaise).reduce(0, Math::addExact);
            long saleId = transaction.insertSale(saleDate, totalPaise);
            for (Allocation allocation : allocations) {
                transaction.decreaseBatch(allocation.batch().id(), allocation.quantity());
                transaction.insertSaleItem(saleId, allocation.batch().id(), allocation.quantity(),
                        allocation.batch().sellingPricePaise());
            }
            transaction.commit();

            List<SaleLine> lines = allocations.stream().map(allocation -> new SaleLine(
                    allocation.batch().batchNumber(), allocation.quantity(),
                    allocation.batch().sellingPricePaise(), allocation.totalPaise())).toList();
            return new SaleReceipt(saleId, stock.medicineName(), saleDate, lines, totalPaise);
        }
    }

    private static List<Allocation> allocate(List<SellableBatch> batches, int requested) {
        int remaining = requested;
        List<Allocation> allocations = new ArrayList<>();
        for (SellableBatch batch : batches) {
            if (remaining == 0) break;
            int quantity = Math.min(batch.quantity(), remaining);
            long lineTotal = Math.multiplyExact((long) quantity, batch.sellingPricePaise());
            allocations.add(new Allocation(batch, quantity, lineTotal));
            remaining -= quantity;
        }
        if (remaining != 0) throw new IllegalStateException("Stock allocation did not cover the requested quantity.");
        return allocations;
    }

    private static int parseQuantity(String value) {
        String clean = value == null ? "" : value.strip();
        if (!clean.matches("[0-9]+")) throw new IllegalArgumentException("Quantity must be a whole number greater than 0.");
        try {
            int quantity = Integer.parseInt(clean);
            if (quantity < 1) throw new IllegalArgumentException("Quantity must be a whole number greater than 0.");
            return quantity;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Quantity is too large.");
        }
    }

    private record Allocation(SellableBatch batch, int quantity, long totalPaise) { }
}
