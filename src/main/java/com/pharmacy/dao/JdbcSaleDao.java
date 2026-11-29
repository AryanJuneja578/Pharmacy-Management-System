package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.SellableBatch;
import com.pharmacy.util.AppLogger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * JDBC implementation of SaleDao managing retail sales transactions.
 * Supports associate customers, locking stock FOR UPDATE, and rolling back on failure.
 */
public class JdbcSaleDao implements SaleDao {
    private static final Logger logger = AppLogger.getLogger(JdbcSaleDao.class);
    private final ConnectionProvider connections;

    public JdbcSaleDao() {
        this(com.pharmacy.db.Database::connectApplication);
    }

    public JdbcSaleDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public SaleTransaction beginTransaction() throws Exception {
        Connection con = connections.open();
        try {
            con.setAutoCommit(false);
            return new JdbcSaleTransaction(con);
        } catch (SQLException e) {
            con.close();
            logger.severe("Could not start sale transaction: " + e.getMessage());
            throw e;
        }
    }

    public static final class JdbcSaleTransaction implements Transaction {
        private final Connection connection;
        private boolean committed;

        public JdbcSaleTransaction(Connection connection) {
            this.connection = connection;
        }

        @Override
        public LockedStock lockSellableBatches(long medicineId, LocalDate saleDate) throws Exception {
            String medicineName;
            try (PreparedStatement ps = connection.prepareStatement("SELECT name FROM medicine WHERE id=? AND active=TRUE FOR UPDATE")) {
                ps.setLong(1, medicineId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Select an active medicine.");
                    medicineName = rs.getString("name");
                }
            }

            String sql = "SELECT id,batch_number,expiry_date,quantity,selling_price FROM batch " +
                    "WHERE medicine_id=? AND expiry_date>=? AND quantity>0 ORDER BY expiry_date,id FOR UPDATE";
            List<SellableBatch> batches = new ArrayList<>();
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, medicineId);
                ps.setDate(2, Date.valueOf(saleDate));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        batches.add(new SellableBatch(
                                rs.getLong("id"),
                                rs.getString("batch_number"),
                                rs.getDate("expiry_date").toLocalDate(),
                                rs.getInt("quantity"),
                                rs.getLong("selling_price")
                        ));
                    }
                }
            }
            return new LockedStock(medicineName, batches);
        }

        @Override
        public long insertSale(LocalDate saleDate, long totalPaise) throws Exception {
            return insertSale(null, saleDate, totalPaise);
        }

        @Override
        public long insertSale(Long customerId, LocalDate saleDate, long totalPaise) throws Exception {
            String sql = "INSERT INTO sale(customer_id,sale_date,total) VALUES (?,?,?)";
            try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                if (customerId != null && customerId > 0) {
                    ps.setLong(1, customerId);
                } else {
                    ps.setNull(1, java.sql.Types.BIGINT);
                }
                ps.setDate(2, Date.valueOf(saleDate));
                ps.setLong(3, totalPaise);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("MySQL did not return the new sale ID.");
                    return keys.getLong(1);
                }
            }
        }

        @Override
        public void decreaseBatch(long batchId, int quantity) throws Exception {
            String sql = "UPDATE batch SET quantity=quantity-? WHERE id=? AND quantity>=?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setInt(1, quantity);
                ps.setLong(2, batchId);
                ps.setInt(3, quantity);
                if (ps.executeUpdate() != 1) {
                    throw new SQLException("Batch stock changed during the sale; no sale was saved.");
                }
            }
        }

        @Override
        public void insertSaleItem(long saleId, long batchId, int quantity, long unitPricePaise) throws Exception {
            String sql = "INSERT INTO sale_item(sale_id,batch_id,quantity,unit_price) VALUES (?,?,?,?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, saleId);
                ps.setLong(2, batchId);
                ps.setInt(3, quantity);
                ps.setLong(4, unitPricePaise);
                ps.executeUpdate();
            }
        }

        @Override
        public void commit() throws Exception {
            connection.commit();
            committed = true;
            logger.info("Sale transaction committed successfully.");
        }

        @Override
        public void close() throws Exception {
            try {
                if (!committed) {
                    connection.rollback();
                    logger.warning("Uncommitted sale transaction rolled back.");
                }
            } finally {
                connection.close();
            }
        }
    }
}
