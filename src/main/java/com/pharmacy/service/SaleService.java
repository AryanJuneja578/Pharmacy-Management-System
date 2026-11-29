package com.pharmacy.service;

import com.pharmacy.dao.CustomerDao;
import com.pharmacy.dao.JdbcCustomerDao;
import com.pharmacy.dao.SaleDao;
import com.pharmacy.exception.InsufficientStockException;
import com.pharmacy.exception.ValidationException;
import com.pharmacy.model.CartItem;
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
        return completeSale(customerId, List.of(new SaleRequest(medicineId, quantity))).getFirst();
    }

    public List<SaleReceipt> checkout(Long customerId, List<CartItem> items) throws Exception {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Cart is empty. Add at least one medicine before checkout.");
        }
        List<SaleRequest> requests = new ArrayList<>();
        for (CartItem item : items) {
            if (item == null || item.getMedicineId() <= 0) {
                throw new ValidationException("Select a medicine to sell.");
            }
            requests.add(new SaleRequest(item.getMedicineId(), parseQuantity(String.valueOf(item.getQuantity()))));
        }
        return completeSale(customerId, requests);
    }

    private List<SaleReceipt> completeSale(Long customerId, List<SaleRequest> requests) throws Exception {
        LocalDate saleDate = LocalDate.now();
        String customerName = "Walk-in Customer";
        if (customerId != null && customerId > 0) {
            Optional<Customer> customer = customers.findById(customerId);
            if (customer.isPresent()) customerName = customer.get().getName();
        }

        List<SaleReceipt> receipts = new ArrayList<>();
        // Every cart row uses the same transaction (and JDBC connection).
        // Closing without a successful commit rolls back all rows.
        try (SaleDao.SaleTransaction transaction = sales.beginTransaction()) {
            long grandTotal = 0;
            for (SaleRequest request : requests) {
                SaleDao.LockedStock stock = transaction.lockSellableBatches(request.medicineId(), saleDate);
                List<SellableBatch> batches = stock.batches().stream()
                        .sorted(Comparator.comparing(SellableBatch::expiryDate).thenComparingLong(SellableBatch::id))
                        .toList();
                long available = batches.stream().mapToLong(SellableBatch::quantity).sum();
                if (available < request.quantity()) {
                    throw new InsufficientStockException(request.medicineId(), request.quantity(), available);
                }

                List<Allocation> allocations = allocate(batches, request.quantity());
                long totalPaise = allocations.stream().mapToLong(Allocation::totalPaise).reduce(0, Math::addExact);
                grandTotal = Math.addExact(grandTotal, totalPaise);
                long saleId = transaction.insertSale(customerId, saleDate, totalPaise);
                for (Allocation allocation : allocations) {
                    transaction.decreaseBatch(allocation.batch().id(), allocation.quantity());
                    transaction.insertSaleItem(saleId, allocation.batch().id(), allocation.quantity(),
                            allocation.batch().sellingPricePaise());
                }
                List<SaleLine> lines = allocations.stream().map(allocation -> new SaleLine(
                        allocation.batch().batchNumber(), allocation.quantity(),
                        allocation.batch().sellingPricePaise(), allocation.totalPaise())).toList();
                receipts.add(new SaleReceipt(saleId, customerId, customerName, stock.medicineName(),
                        saleDate, lines, totalPaise));
            }
            transaction.commit();
        } catch (ArithmeticException e) {
            throw new ValidationException("Total amount is too large.");
        }
        logger.info("Checkout completed for " + receipts.size() + " cart row(s).");
        return receipts;
    }

    private record SaleRequest(long medicineId, int quantity) { }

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
