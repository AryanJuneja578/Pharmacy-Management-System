package com.pharmacy.model;

import java.time.LocalDate;
import java.util.List;

public record SaleReceipt(long saleId, String medicineName, LocalDate saleDate,
                          List<SaleLine> lines, long totalPaise) { }
