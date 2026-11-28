package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.SellableBatch;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SaleDao {
    private final ConnectionProvider connections;

    public SaleDao() { this(com.pharmacy.db.Database::connectApplication); }
    public SaleDao(ConnectionProvider connections) { this.connections = connections; }

    public Transaction beginTransaction() throws SQLException, java.io.IOException {
        Connection connection = connections.open();
        try {
            connection.setAutoCommit(false);
            return new Transaction(connection);
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    public static final class Transaction implements AutoCloseable {
        private final Connection connection;
        private boolean committed;

        private Transaction(Connection connection) { this.connection = connection; }

        public LockedStock lockSellableBatches(long medicineId, LocalDate saleDate) throws SQLException {
            String medicineName;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT name FROM medicine WHERE id=? AND active=TRUE FOR UPDATE")) {
                statement.setLong(1, medicineId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new IllegalArgumentException("Select an active medicine.");
                    medicineName = result.getString("name");
                }
            }

            String sql = "SELECT id,batch_number,expiry_date,quantity,selling_price FROM batch " +
                    "WHERE medicine_id=? AND expiry_date>=? AND quantity>0 ORDER BY expiry_date,id FOR UPDATE";
            List<SellableBatch> batches = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, medicineId);
                statement.setDate(2, Date.valueOf(saleDate));
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        batches.add(new SellableBatch(result.getLong("id"), result.getString("batch_number"),
                                result.getDate("expiry_date").toLocalDate(), result.getInt("quantity"),
                                result.getLong("selling_price")));
                    }
                }
            }
            return new LockedStock(medicineName, batches);
        }

        public long insertSale(LocalDate saleDate, long totalPaise) throws SQLException {
            String sql = "INSERT INTO sale(customer_id,sale_date,total) VALUES (NULL,?,?)";
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setDate(1, Date.valueOf(saleDate));
                statement.setLong(2, totalPaise);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("MySQL did not return the new sale ID.");
                    return keys.getLong(1);
                }
            }
        }

        public void decreaseBatch(long batchId, int quantity) throws SQLException {
            String sql = "UPDATE batch SET quantity=quantity-? WHERE id=? AND quantity>=?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, quantity); statement.setLong(2, batchId); statement.setInt(3, quantity);
                if (statement.executeUpdate() != 1) throw new SQLException("Batch stock changed during the sale; no sale was saved.");
            }
        }

        public void insertSaleItem(long saleId, long batchId, int quantity, long unitPricePaise) throws SQLException {
            String sql = "INSERT INTO sale_item(sale_id,batch_id,quantity,unit_price) VALUES (?,?,?,?)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, saleId); statement.setLong(2, batchId);
                statement.setInt(3, quantity); statement.setLong(4, unitPricePaise);
                statement.executeUpdate();
            }
        }

        public void commit() throws SQLException {
            connection.commit();
            committed = true;
        }

        @Override public void close() throws SQLException {
            try {
                if (!committed) connection.rollback();
            } finally {
                connection.close();
            }
        }
    }

    public record LockedStock(String medicineName, List<SellableBatch> batches) { }
}
