package com.pharmacy.model;

import java.time.LocalDate;

public record PurchaseRequest(long supplierId, String invoiceNumber, LocalDate purchaseDate,
                              long medicineId, String batchNumber, LocalDate mfgDate,
                              LocalDate expiryDate, int quantity, long purchasePricePaise,
                              long sellingPricePaise) { }
