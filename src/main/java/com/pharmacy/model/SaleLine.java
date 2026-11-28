package com.pharmacy.model;

public record SaleLine(String batchNumber, int quantity, long unitPricePaise, long totalPaise) { }
