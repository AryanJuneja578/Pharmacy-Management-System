package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.PurchaseRequest;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

public class PurchaseDao {
    private final ConnectionProvider connections;

    public PurchaseDao() { this(com.pharmacy.db.Database::connectApplication); }
    public PurchaseDao(ConnectionProvider connections) { this.connections = connections; }

    public long create(PurchaseRequest purchase) throws Exception {
        long totalPaise = Math.multiplyExact((long) purchase.quantity(), purchase.purchasePricePaise());
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                requireActive(connection, "supplier", purchase.supplierId());
                requireActive(connection, "medicine", purchase.medicineId());

                ExistingBatch existing = findBatch(connection, purchase.medicineId(), purchase.batchNumber());
                if (existing != null) verifyBatchMatches(existing, purchase);

                long purchaseId = insertPurchase(connection, purchase, totalPaise);
                long batchId;
                if (existing == null) {
                    batchId = insertBatch(connection, purchase);
                } else {
                    // Do this after the header insert so overflow exercises the transaction rollback path.
                    int newQuantity = Math.addExact(existing.quantity(), purchase.quantity());
                    updateBatchQuantity(connection, existing.id(), newQuantity);
                    batchId = existing.id();
                }
                insertPurchaseItem(connection, purchaseId, batchId, purchase);
                connection.commit();
                return purchaseId;
            } catch (Exception error) {
                try { connection.rollback(); }
                catch (SQLException rollbackError) { error.addSuppressed(rollbackError); }
                throw error;
            }
        }
    }

    private static void requireActive(Connection connection, String table, long id) throws SQLException {
        String sql = "SELECT 1 FROM " + table + " WHERE id=? AND active=TRUE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("Select an active " + table + ".");
            }
        }
    }

    private static ExistingBatch findBatch(Connection connection, long medicineId, String batchNumber) throws SQLException {
        String sql = "SELECT id,mfg_date,expiry_date,quantity,purchase_price,selling_price " +
                "FROM batch WHERE medicine_id=? AND batch_number=? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, medicineId); statement.setString(2, batchNumber);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                return new ExistingBatch(result.getLong("id"), result.getDate("mfg_date").toLocalDate(),
                        result.getDate("expiry_date").toLocalDate(), result.getInt("quantity"),
                        result.getLong("purchase_price"), result.getLong("selling_price"));
            }
        }
    }

    private static void verifyBatchMatches(ExistingBatch existing, PurchaseRequest purchase) {
        if (!existing.mfgDate().equals(purchase.mfgDate()) || !existing.expiryDate().equals(purchase.expiryDate())
                || existing.purchasePricePaise() != purchase.purchasePricePaise()
                || existing.sellingPricePaise() != purchase.sellingPricePaise()) {
            throw new IllegalArgumentException("This batch number already exists with different dates or prices. Match the existing batch details to restock it.");
        }
    }

    private static long insertPurchase(Connection connection, PurchaseRequest purchase, long totalPaise) throws SQLException {
        String sql = "INSERT INTO purchase(supplier_id,invoice_number,purchase_date,total) VALUES (?,?,?,?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, purchase.supplierId()); statement.setString(2, purchase.invoiceNumber());
            statement.setDate(3, Date.valueOf(purchase.purchaseDate())); statement.setLong(4, totalPaise);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("MySQL did not return the new purchase ID.");
                return keys.getLong(1);
            }
        }
    }

    private static long insertBatch(Connection connection, PurchaseRequest purchase) throws SQLException {
        String sql = "INSERT INTO batch(medicine_id,batch_number,mfg_date,expiry_date,quantity,purchase_price,selling_price) VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, purchase.medicineId()); statement.setString(2, purchase.batchNumber());
            statement.setDate(3, Date.valueOf(purchase.mfgDate())); statement.setDate(4, Date.valueOf(purchase.expiryDate()));
            statement.setInt(5, purchase.quantity()); statement.setLong(6, purchase.purchasePricePaise());
            statement.setLong(7, purchase.sellingPricePaise()); statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("MySQL did not return the new batch ID.");
                return keys.getLong(1);
            }
        }
    }

    private static void updateBatchQuantity(Connection connection, long batchId, int quantity) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE batch SET quantity=? WHERE id=?")) {
            statement.setInt(1, quantity); statement.setLong(2, batchId);
            if (statement.executeUpdate() == 0) throw new SQLException("The batch no longer exists.");
        }
    }

    private static void insertPurchaseItem(Connection connection, long purchaseId, long batchId, PurchaseRequest purchase) throws SQLException {
        String sql = "INSERT INTO purchase_item(purchase_id,batch_id,quantity,unit_price) VALUES (?,?,?,?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, purchaseId); statement.setLong(2, batchId);
            statement.setInt(3, purchase.quantity()); statement.setLong(4, purchase.purchasePricePaise());
            statement.executeUpdate();
        }
    }

    private record ExistingBatch(long id, LocalDate mfgDate, LocalDate expiryDate, int quantity,
                                 long purchasePricePaise, long sellingPricePaise) { }
}
