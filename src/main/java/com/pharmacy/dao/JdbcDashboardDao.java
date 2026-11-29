package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.DashboardBatch;
import com.pharmacy.model.DashboardData;
import com.pharmacy.model.LowStockMedicine;
import com.pharmacy.util.AppLogger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * JDBC implementation of DashboardDao for loading real-time pharmacy operational statistics.
 */
public class JdbcDashboardDao implements DashboardDao {
    private static final Logger logger = AppLogger.getLogger(JdbcDashboardDao.class);
    private final ConnectionProvider connections;

    public JdbcDashboardDao() {
        this(com.pharmacy.db.Database::connectApplication);
    }

    public JdbcDashboardDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public DashboardData load(LocalDate today) throws Exception {
        try (Connection con = connections.open()) {
            List<LowStockMedicine> lowStock = loadLowStock(con, today);
            List<DashboardBatch> expired = loadExpired(con, today);
            List<DashboardBatch> expiringSoon = loadExpiringSoon(con, today);
            logger.info("Dashboard data loaded: " + lowStock.size() + " low stock items, " +
                    expired.size() + " expired batches, " + expiringSoon.size() + " expiring soon batches.");
            return new DashboardData(lowStock, expired, expiringSoon);
        }
    }

    private static List<LowStockMedicine> loadLowStock(Connection con, LocalDate today) throws SQLException {
        String sql = "SELECT m.name,m.unit,m.reorder_level, " +
                "COALESCE(SUM(CASE WHEN b.expiry_date>=? AND b.quantity>0 THEN b.quantity ELSE 0 END),0) AS sellable_qty " +
                "FROM medicine m LEFT JOIN batch b ON b.medicine_id=m.id " +
                "WHERE m.active=TRUE GROUP BY m.id,m.name,m.unit,m.reorder_level " +
                "HAVING sellable_qty<=m.reorder_level ORDER BY m.name";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today));
            try (ResultSet rs = ps.executeQuery()) {
                List<LowStockMedicine> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new LowStockMedicine(
                            rs.getString("name"),
                            rs.getString("unit"),
                            rs.getInt("reorder_level"),
                            rs.getLong("sellable_qty")
                    ));
                }
                return list;
            }
        }
    }

    private static List<DashboardBatch> loadExpired(Connection con, LocalDate today) throws SQLException {
        String sql = "SELECT m.name,b.batch_number,b.expiry_date,b.quantity " +
                "FROM batch b JOIN medicine m ON m.id=b.medicine_id " +
                "WHERE b.expiry_date<? AND b.quantity>0 ORDER BY b.expiry_date,m.name";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today));
            return queryBatches(ps);
        }
    }

    private static List<DashboardBatch> loadExpiringSoon(Connection con, LocalDate today) throws SQLException {
        String sql = "SELECT m.name,b.batch_number,b.expiry_date,b.quantity " +
                "FROM batch b JOIN medicine m ON m.id=b.medicine_id " +
                "WHERE b.expiry_date>=? AND b.expiry_date<=? AND b.quantity>0 ORDER BY b.expiry_date,m.name";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today));
            ps.setDate(2, Date.valueOf(today.plusDays(30)));
            return queryBatches(ps);
        }
    }

    private static List<DashboardBatch> queryBatches(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<DashboardBatch> list = new ArrayList<>();
            while (rs.next()) {
                list.add(new DashboardBatch(
                        rs.getString("name"),
                        rs.getString("batch_number"),
                        rs.getDate("expiry_date").toLocalDate(),
                        rs.getInt("quantity")
                ));
            }
            return list;
        }
    }
}
