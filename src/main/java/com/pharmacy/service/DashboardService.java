package com.pharmacy.service;

import com.pharmacy.dao.DashboardDao;
import com.pharmacy.model.DashboardData;
import java.time.LocalDate;

public class DashboardService {
    private final DashboardDao dashboard;
    public DashboardService() { this(new DashboardDao()); }
    public DashboardService(DashboardDao dashboard) { this.dashboard = dashboard; }
    public DashboardData load() throws Exception { return dashboard.load(LocalDate.now()); }
}
