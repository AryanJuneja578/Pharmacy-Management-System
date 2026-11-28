package com.pharmacy.model;

import java.time.LocalDate;

public record SellableBatch(long id, String batchNumber, LocalDate expiryDate,
                            int quantity, long sellingPricePaise) { }
