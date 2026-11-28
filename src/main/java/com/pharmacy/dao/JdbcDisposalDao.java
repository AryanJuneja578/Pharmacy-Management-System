package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.DisposalRecord;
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
 * JDBC implementation of DisposalDao.
 * Writes off expired/damaged medicine batches and decrements batch quantity atomically.
 */
public class JdbcDisposalDao implements DisposalDao {
    private static final Logger logger = AppLogger.getLogger(JdbcDisposalDao.class);
    private final ConnectionProvider connections;

    public JdbcDisposalDao() {
        this(com.pharmacy.db.Database::connectApplication);
    }

    public JdbcDisposalDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public long recordDisposal(long batchId, int quantity, LocalDate disposalDate, String reason) throws Exception {
        try (Connection con = connections.open()) {
            con.setAutoCommit(false);
            try {
                // Verify batch exists and has sufficient quantity to dispose
                String checkSql = "SELECT quantity FROM batch WHERE id=? FOR UPDATE";
                int currentQty;
                try (PreparedStatement ps = con.prepareStatement(checkSql)) {
                    ps.setLong(1, batchId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("Selected batch does not exist.");
                        currentQty = rs.getInt("quantity");
                    }
                }

                if (currentQty < quantity) {
                    throw new IllegalArgumentException("Cannot dispose " + quantity + " units; batch only has " + currentQty + ".");
                }

                // Decrement batch stock
                String updateSql = "UPDATE batch SET quantity=quantity-? WHERE id=?";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setInt(1, quantity);
                    ps.setLong(2, batchId);
                    ps.executeUpdate();
                }

                // Insert into stock_disposal
                String insertSql = "INSERT INTO stock_disposal(batch_id,quantity,disposal_date,reason) VALUES (?,?,?,?)";
                long disposalId;
                try (PreparedStatement ps = con.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, batchId);
                    ps.setInt(2, quantity);
                    ps.setDate(3, Date.valueOf(disposalDate));
                    ps.setString(4, reason);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("MySQL did not return new disposal ID.");
                        disposalId = keys.getLong(1);
                    }
                }

                con.commit();
                logger.info("Recorded disposal #" + disposalId + " of " + quantity + " units for batch #" + batchId);
                return disposalId;
            } catch (Exception e) {
                con.rollback();
                logger.severe("Disposal transaction failed and was rolled back: " + e.getMessage());
                throw e;
            }
        }
    }

    @Override
    public List<DisposalRecord> findAll() throws Exception {
        String sql = "SELECT sd.id,sd.batch_id,m.name AS medicine_name,b.batch_number,sd.quantity,sd.disposal_date,sd.reason " +
                "FROM stock_disposal sd " +
                "JOIN batch b ON b.id=sd.batch_id " +
                "JOIN medicine m ON m.id=b.medicine_id " +
                "ORDER BY sd.disposal_date DESC, sd.id DESC";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<DisposalRecord> list = new ArrayList<>();
            while (rs.next()) {
                list.add(new DisposalRecord(
                        rs.getLong("id"),
                        rs.getLong("batch_id"),
                        rs.getString("medicine_name"),
                        rs.getString("batch_number"),
                        rs.getInt("quantity"),
                        rs.getDate("disposal_date").toLocalDate(),
                        rs.getString("reason")
                ));
            }
            return list;
        }
    }
}
