package com.pharmacy.service;

import com.pharmacy.dao.PurchaseDao;
import com.pharmacy.model.PurchaseRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class PurchaseService {
    private final PurchaseDao purchases;

    public PurchaseService() { this(new PurchaseDao()); }
    public PurchaseService(PurchaseDao purchases) { this.purchases = purchases; }

    public long create(long supplierId, String invoiceNumber, LocalDate purchaseDate, long medicineId,
                       String batchNumber, LocalDate mfgDate, LocalDate expiryDate, String quantity,
                       String purchasePriceRupees, String sellingPriceRupees) throws Exception {
        if (supplierId <= 0) throw new IllegalArgumentException("Select a supplier.");
        if (medicineId <= 0) throw new IllegalArgumentException("Select a medicine.");
        String cleanInvoice = required(invoiceNumber, "Invoice number", 100);
        String cleanBatch = required(batchNumber, "Batch number", 100);
        if (purchaseDate == null) throw new IllegalArgumentException("Purchase date is required.");
        if (mfgDate == null) throw new IllegalArgumentException("Manufacturing date is required.");
        if (expiryDate == null) throw new IllegalArgumentException("Expiry date is required.");
        if (purchaseDate.isAfter(LocalDate.now())) throw new IllegalArgumentException("Purchase date cannot be in the future.");
        if (mfgDate.isAfter(LocalDate.now())) throw new IllegalArgumentException("Manufacturing date cannot be in the future.");
        if (!expiryDate.isAfter(mfgDate)) throw new IllegalArgumentException("Expiry date must be after manufacturing date.");
        if (expiryDate.isBefore(LocalDate.now())) throw new IllegalArgumentException("This batch is already expired.");
        int parsedQuantity = parseQuantity(quantity);
        long purchasePricePaise = parsePaise(purchasePriceRupees, "Purchase price");
        long sellingPricePaise = parsePaise(sellingPriceRupees, "Selling price");
        PurchaseRequest request = new PurchaseRequest(supplierId, cleanInvoice, purchaseDate, medicineId,
                cleanBatch, mfgDate, expiryDate, parsedQuantity, purchasePricePaise, sellingPricePaise);
        return purchases.create(request);
    }

    private static String required(String value, String label, int maxLength) {
        String clean = value == null ? "" : value.strip();
        if (clean.isEmpty()) throw new IllegalArgumentException(label + " is required.");
        if (clean.codePointCount(0, clean.length()) > maxLength) {
            throw new IllegalArgumentException(label + " must be at most " + maxLength + " characters.");
        }
        return clean;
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

    private static long parsePaise(String value, String label) {
        String clean = value == null ? "" : value.strip();
        if (!clean.matches("[0-9]+(?:\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException(label + " must be a nonnegative amount with up to 2 decimal places.");
        }
        try {
            return new BigDecimal(clean).setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
        } catch (ArithmeticException | NumberFormatException e) {
            throw new IllegalArgumentException(label + " is too large.");
        }
    }
}
