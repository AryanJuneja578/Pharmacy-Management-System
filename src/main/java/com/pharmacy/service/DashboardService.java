package com.pharmacy.service;

import com.pharmacy.dao.DashboardDao;
import com.pharmacy.dao.JdbcDashboardDao;
import com.pharmacy.model.DashboardData;
import com.pharmacy.util.AppLogger;

import java.time.LocalDate;
import java.util.logging.Logger;

/**
 * Service loading live dashboard metrics: low stock alerts, expired and expiring batches.
 */
public class DashboardService {
    private static final Logger logger = AppLogger.getLogger(DashboardService.class);
    private final DashboardDao dashboard;

    public DashboardService() {
        this(com.pharmacy.dao.DaoFactory.getDashboardDao());
    }

    public DashboardService(DashboardDao dashboard) {
        this.dashboard = dashboard;
    }

    public DashboardData load() throws Exception {
        logger.info("Loading dashboard operational data for today: " + LocalDate.now());
        return dashboard.load(LocalDate.now());
    }
}
