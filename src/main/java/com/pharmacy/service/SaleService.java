package com.pharmacy.service;

import com.pharmacy.dao.CustomerDao;
import com.pharmacy.dao.JdbcCustomerDao;
import com.pharmacy.dao.JdbcSaleDao;
import com.pharmacy.dao.SaleDao;
import com.pharmacy.exception.InsufficientStockException;
import com.pharmacy.exception.ValidationException;
import com.pharmacy.model.Customer;
import com.pharmacy.model.SaleLine;
import com.pharmacy.model.SaleReceipt;
import com.pharmacy.model.SellableBatch;
import com.pharmacy.util.AppLogger;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Service managing retail sales, inventory depletion using FEFO (First-Expiry, First-Out),
 * and transactional integrity.
 */
public class SaleService {
    private static final Logger logger = AppLogger.getLogger(SaleService.class);
    private final SaleDao sales;
    private final CustomerDao customers;

    public SaleService() {
        this(com.pharmacy.dao.DaoFactory.getSaleDao(), com.pharmacy.dao.DaoFactory.getCustomerDao());
    }

    public SaleService(SaleDao sales) {
        this(sales, new JdbcCustomerDao());
    }

    public SaleService(SaleDao sales, CustomerDao customers) {
        this.sales = sales;
        this.customers = customers;
    }

    public SaleReceipt sell(long medicineId, String requestedQuantity) throws Exception {
        return sell(null, medicineId, requestedQuantity);
    }

    public SaleReceipt sell(Long customerId, long medicineId, String requestedQuantity) throws Exception {
        if (medicineId <= 0) {
            throw new ValidationException("Select a medicine to sell.");
        }
        int quantity = parseQuantity(requestedQuantity);
        LocalDate saleDate = LocalDate.now();

        String customerName = "Walk-in Customer";
        if (customerId != null && customerId > 0) {
            Optional<Customer> cust = customers.findById(customerId);
            if (cust.isPresent()) {
                customerName = cust.get().getName();
            }
        }

        try (SaleDao.SaleTransaction transaction = sales.beginTransaction()) {
            SaleDao.LockedStock stock = transaction.lockSellableBatches(medicineId, saleDate);

            // Sort batches strictly by earliest expiry date (FEFO rule)
            List<SellableBatch> batches = stock.batches().stream()
                    .sorted(Comparator.comparing(SellableBatch::expiryDate).thenComparingLong(SellableBatch::id))
                    .toList();

            long available = batches.stream().mapToLong(SellableBatch::quantity).sum();
            if (available < quantity) {
                logger.warning("Insufficient stock for medicine #" + medicineId + ": requested " + quantity + ", available " + available);
                throw new InsufficientStockException(medicineId, quantity, available);
            }

            List<Allocation> allocations = allocate(batches, quantity);
            long totalPaise = allocations.stream().mapToLong(Allocation::totalPaise).reduce(0, Math::addExact);

            long saleId = transaction.insertSale(customerId, saleDate, totalPaise);
            for (Allocation allocation : allocations) {
                transaction.decreaseBatch(allocation.batch().id(), allocation.quantity());
                transaction.insertSaleItem(saleId, allocation.batch().id(), allocation.quantity(),
                        allocation.batch().sellingPricePaise());
            }
            transaction.commit();

            List<SaleLine> lines = allocations.stream().map(allocation -> new SaleLine(
                    allocation.batch().batchNumber(), allocation.quantity(),
                    allocation.batch().sellingPricePaise(), allocation.totalPaise())).toList();

            logger.info("Sale #" + saleId + " completed for medicine '" + stock.medicineName() + "', customer: " + customerName);
            return new SaleReceipt(saleId, customerId, customerName, stock.medicineName(), saleDate, lines, totalPaise);
        }
    }

    public List<SaleReceipt> checkout(Long customerId, List<com.pharmacy.model.CartItem> items) throws Exception {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Cart is empty. Add at least one medicine before checkout.");
        }
        List<SaleReceipt> receipts = new ArrayList<>();
        for (com.pharmacy.model.CartItem item : items) {
            SaleReceipt receipt = sell(customerId, item.getMedicineId(), String.valueOf(item.getQuantity()));
            receipts.add(receipt);
        }
        return receipts;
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
        if (remaining != 0) {
            throw new IllegalStateException("Stock allocation could not fulfill requested quantity.");
        }
        return allocations;
    }

    private static int parseQuantity(String value) throws ValidationException {
        String clean = value == null ? "" : value.strip();
        if (!clean.matches("[0-9]+")) {
            throw new ValidationException("Quantity must be a whole number greater than 0.");
        }
        try {
            int quantity = Integer.parseInt(clean);
            if (quantity < 1) {
                throw new ValidationException("Quantity must be a whole number greater than 0.");
            }
            return quantity;
        } catch (NumberFormatException e) {
            throw new ValidationException("Quantity is too large.");
        }
    }

    private record Allocation(SellableBatch batch, int quantity, long totalPaise) { }
}
