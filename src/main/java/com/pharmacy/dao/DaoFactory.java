package com.pharmacy.dao;

import com.pharmacy.dao.memory.MemoryCustomerDao;
import com.pharmacy.dao.memory.MemoryDashboardDao;
import com.pharmacy.dao.memory.MemoryDisposalDao;
import com.pharmacy.dao.memory.MemoryInventoryDao;
import com.pharmacy.dao.memory.MemoryMedicineDao;
import com.pharmacy.dao.memory.MemoryPurchaseDao;
import com.pharmacy.dao.memory.MemorySaleDao;
import com.pharmacy.dao.memory.MemorySupplierDao;
import com.pharmacy.util.AppLogger;

import java.util.logging.Logger;

/**
 * Factory class providing DAO instances based on application runtime mode (MySQL vs Demo/Offline).
 * Directly demonstrates Factory Pattern and polymorphism with DAO interfaces.
 */
public final class DaoFactory {
    private static final Logger logger = AppLogger.getLogger(DaoFactory.class);
    private static boolean demoMode = false;

    private DaoFactory() {}

    public static boolean isDemoMode() {
        return demoMode;
    }

    public static void setDemoMode(boolean mode) {
        demoMode = mode;
        if (mode) {
            logger.warning("Application running in DEMO / OFFLINE mode with in-memory storage.");
        } else {
            logger.info("Application running in standard MYSQL database mode.");
        }
    }

    public static MedicineDao getMedicineDao() {
        return demoMode ? MemoryMedicineDao.getInstance() : new JdbcMedicineDao();
    }

    public static CustomerDao getCustomerDao() {
        return demoMode ? MemoryCustomerDao.getInstance() : new JdbcCustomerDao();
    }

    public static SupplierDao getSupplierDao() {
        return demoMode ? MemorySupplierDao.getInstance() : new JdbcSupplierDao();
    }

    public static InventoryDao getInventoryDao() {
        return demoMode ? MemoryInventoryDao.getInstance() : new JdbcInventoryDao();
    }

    public static DashboardDao getDashboardDao() {
        return demoMode ? MemoryDashboardDao.getInstance() : new JdbcDashboardDao();
    }

    public static SaleDao getSaleDao() {
        return demoMode ? MemorySaleDao.getInstance() : new JdbcSaleDao();
    }

    public static PurchaseDao getPurchaseDao() {
        return demoMode ? MemoryPurchaseDao.getInstance() : new JdbcPurchaseDao();
    }

    public static DisposalDao getDisposalDao() {
        return demoMode ? MemoryDisposalDao.getInstance() : new JdbcDisposalDao();
    }
}
