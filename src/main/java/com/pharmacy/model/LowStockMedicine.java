package com.pharmacy.model;

public record LowStockMedicine(String name, String unit, int reorderLevel, long sellableQuantity) { }
