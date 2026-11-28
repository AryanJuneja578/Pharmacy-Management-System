package com.pharmacy.model;

import java.time.LocalDate;
import java.util.List;

/**
 * Receipt data carrier for completed sales transactions.
 * Supports both customer-linked sales and anonymous walk-in purchases.
 */
public record SaleReceipt(long saleId, Long customerId, String customerName, String medicineName,
                          LocalDate saleDate, List<SaleLine> lines, long totalPaise) {
    // Backwards-compatible constructor for existing tests and single-medicine sales
    public SaleReceipt(long saleId, String medicineName, LocalDate saleDate, List<SaleLine> lines, long totalPaise) {
        this(saleId, null, "Walk-in Customer", medicineName, saleDate, lines, totalPaise);
    }
}
