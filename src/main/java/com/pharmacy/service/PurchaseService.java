package com.pharmacy.service;

import com.pharmacy.dao.JdbcPurchaseDao;
import com.pharmacy.dao.PurchaseDao;
import com.pharmacy.exception.ValidationException;
import com.pharmacy.model.PurchaseRequest;
import com.pharmacy.util.AppLogger;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.logging.Logger;

/**
 * Service handling inventory purchases from suppliers.
 */
public class PurchaseService {
    private static final Logger logger = AppLogger.getLogger(PurchaseService.class);
    private final PurchaseDao purchases;

    public PurchaseService() {
        this(com.pharmacy.dao.DaoFactory.getPurchaseDao());
    }

    public PurchaseService(PurchaseDao purchases) {
        this.purchases = purchases;
    }

    public long create(long supplierId, String invoiceNumber, LocalDate purchaseDate, long medicineId,
                       String batchNumber, LocalDate mfgDate, LocalDate expiryDate, String quantity,
                       String purchasePriceRupees, String sellingPriceRupees) throws Exception {
        if (supplierId <= 0) {
            throw new ValidationException("Select a supplier.");
        }
        if (medicineId <= 0) {
            throw new ValidationException("Select a medicine.");
        }
        String cleanInvoice = required(invoiceNumber, "Invoice number", 100);
        String cleanBatch = required(batchNumber, "Batch number", 100);
        if (purchaseDate == null) {
            throw new ValidationException("Purchase date is required.");
        }
        if (mfgDate == null) {
            throw new ValidationException("Manufacturing date is required.");
        }
        if (expiryDate == null) {
            throw new ValidationException("Expiry date is required.");
        }
        if (purchaseDate.isAfter(LocalDate.now())) {
            throw new ValidationException("Purchase date cannot be in the future.");
        }
        if (mfgDate.isAfter(LocalDate.now())) {
            throw new ValidationException("Manufacturing date cannot be in the future.");
        }
        if (!expiryDate.isAfter(mfgDate)) {
            throw new ValidationException("Expiry date must be after manufacturing date.");
        }
        if (expiryDate.isBefore(LocalDate.now())) {
            throw new ValidationException("This batch is already expired.");
        }
        int parsedQuantity = parseQuantity(quantity);
        long purchasePricePaise = parsePaise(purchasePriceRupees, "Purchase price");
        long sellingPricePaise = parsePaise(sellingPriceRupees, "Selling price");

        PurchaseRequest request = new PurchaseRequest(supplierId, cleanInvoice, purchaseDate, medicineId,
                cleanBatch, mfgDate, expiryDate, parsedQuantity, purchasePricePaise, sellingPricePaise);
        logger.info("Executing purchase order: Invoice #" + cleanInvoice + " for medicine #" + medicineId);
        return purchases.create(request);
    }

    private static String required(String value, String label, int maxLength) throws ValidationException {
        String clean = value == null ? "" : value.strip();
        if (clean.isEmpty()) {
            throw new ValidationException(label + " is required.");
        }
        if (clean.codePointCount(0, clean.length()) > maxLength) {
            throw new ValidationException(label + " must be at most " + maxLength + " characters.");
        }
        return clean;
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

    private static long parsePaise(String value, String label) throws ValidationException {
        String clean = value == null ? "" : value.strip();
        if (!clean.matches("[0-9]+(?:\\.[0-9]{1,2})?")) {
            throw new ValidationException(label + " must be a nonnegative amount with up to 2 decimal places.");
        }
        try {
            return new BigDecimal(clean).setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
        } catch (ArithmeticException | NumberFormatException e) {
            throw new ValidationException(label + " is too large.");
        }
    }
}
