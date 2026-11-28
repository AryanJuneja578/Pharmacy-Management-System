package com.pharmacy.model;

import java.io.Serializable;
import java.time.LocalDate;

public record InventoryBatch(long id, String medicineName, String batchNumber,
                             LocalDate mfgDate, LocalDate expiryDate, int quantity) implements Serializable {
    private static final long serialVersionUID = 1L;
}
