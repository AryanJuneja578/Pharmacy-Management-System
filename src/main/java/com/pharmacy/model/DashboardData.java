package com.pharmacy.model;

import java.util.List;

public record DashboardData(List<LowStockMedicine> lowStock, List<DashboardBatch> expired,
                            List<DashboardBatch> expiringSoon) { }
