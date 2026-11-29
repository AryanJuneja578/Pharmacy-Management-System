package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.PurchaseRequest;
import com.pharmacy.util.AppLogger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.logging.Logger;

/**
 * JDBC implementation of PurchaseDao executing multi-table purchase transactions.
 * Demonstrates JDBC transactions (con.setAutoCommit(false), commit, rollback) from Unit 4.
 */
public class JdbcPurchaseDao implements PurchaseDao {
    private static final Logger logger = AppLogger.getLogger(JdbcPurchaseDao.class);
    private final ConnectionProvider connections;

    public JdbcPurchaseDao() {
        this(com.pharmacy.db.Database::connectApplication);
    }

    public JdbcPurchaseDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public long create(PurchaseRequest purchase) throws Exception {
        long totalPaise = Math.multiplyExact((long) purchase.quantity(), purchase.purchasePricePaise());
        try (Connection con = connections.open()) {
            con.setAutoCommit(false);
            try {
                verifyActiveEntity(con, "supplier", purchase.supplierId());
                verifyActiveEntity(con, "medicine", purchase.medicineId());

                ExistingBatch existing = findBatch(con, purchase.medicineId(), purchase.batchNumber());
                long batchId;
                if (existing != null) {
                    verifyBatchMatches(existing, purchase);
                    int newQuantity = Math.addExact(existing.quantity(), purchase.quantity());
                    updateBatchQuantity(con, existing.id(), newQuantity);
                    batchId = existing.id();
                } else {
                    batchId = insertBatch(con, purchase);
                }

                long purchaseId = insertPurchase(con, purchase, totalPaise);
                insertPurchaseItem(con, purchaseId, batchId, purchase);
                con.commit();
                logger.info("Purchase transaction #" + purchaseId + " committed successfully. Batch ID: " + batchId);
                return purchaseId;
            } catch (Exception e) {
                con.rollback();
                logger.severe("Purchase transaction rolled back due to error: " + e.getMessage());
                throw e;
            }
        }
    }

    private static void verifyActiveEntity(Connection con, String table, long id) throws SQLException {
        String sql = "SELECT 1 FROM " + ("supplier".equals(table) ? "supplier" : "medicine") + " WHERE id=? AND active=TRUE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Select an active " + table + ".");
                }
            }
        }
    }

    private static ExistingBatch findBatch(Connection con, long medicineId, String batchNumber) throws SQLException {
        String sql = "SELECT id,mfg_date,expiry_date,quantity,purchase_price,selling_price " +
                "FROM batch WHERE medicine_id=? AND batch_number=? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, medicineId);
            ps.setString(2, batchNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new ExistingBatch(
                        rs.getLong("id"),
                        rs.getDate("mfg_date").toLocalDate(),
                        rs.getDate("expiry_date").toLocalDate(),
                        rs.getInt("quantity"),
                        rs.getLong("purchase_price"),
                        rs.getLong("selling_price")
                );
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

    private static long insertPurchase(Connection con, PurchaseRequest purchase, long totalPaise) throws SQLException {
        String sql = "INSERT INTO purchase(supplier_id,invoice_number,purchase_date,total) VALUES (?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, purchase.supplierId());
            ps.setString(2, purchase.invoiceNumber());
            ps.setDate(3, Date.valueOf(purchase.purchaseDate()));
            ps.setLong(4, totalPaise);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("MySQL did not return the new purchase ID.");
                return keys.getLong(1);
            }
        }
    }

    private static long insertBatch(Connection con, PurchaseRequest purchase) throws SQLException {
        String sql = "INSERT INTO batch(medicine_id,batch_number,mfg_date,expiry_date,quantity,purchase_price,selling_price) VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, purchase.medicineId());
            ps.setString(2, purchase.batchNumber());
            ps.setDate(3, Date.valueOf(purchase.mfgDate()));
            ps.setDate(4, Date.valueOf(purchase.expiryDate()));
            ps.setInt(5, purchase.quantity());
            ps.setLong(6, purchase.purchasePricePaise());
            ps.setLong(7, purchase.sellingPricePaise());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("MySQL did not return the new batch ID.");
                return keys.getLong(1);
            }
        }
    }

    private static void updateBatchQuantity(Connection con, long batchId, int quantity) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE batch SET quantity=? WHERE id=?")) {
            ps.setInt(1, quantity);
            ps.setLong(2, batchId);
            if (ps.executeUpdate() == 0) throw new SQLException("The batch no longer exists.");
        }
    }

    private static void insertPurchaseItem(Connection con, long purchaseId, long batchId, PurchaseRequest purchase) throws SQLException {
        String sql = "INSERT INTO purchase_item(purchase_id,batch_id,quantity,unit_price) VALUES (?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, purchaseId);
            ps.setLong(2, batchId);
            ps.setInt(3, purchase.quantity());
            ps.setLong(4, purchase.purchasePricePaise());
            ps.executeUpdate();
        }
    }

    private record ExistingBatch(long id, LocalDate mfgDate, LocalDate expiryDate, int quantity,
                                 long purchasePricePaise, long sellingPricePaise) { }
}
