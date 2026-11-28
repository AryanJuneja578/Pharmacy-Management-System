package com.pharmacy.model;

import java.time.LocalDate;

public record InventoryBatch(long id, String medicineName, String batchNumber,
                             LocalDate mfgDate, LocalDate expiryDate, int quantity) { }
