package com.pharmacy.model;

import java.time.LocalDate;

public record DashboardBatch(String medicineName, String batchNumber, LocalDate expiryDate, int quantity) { }
