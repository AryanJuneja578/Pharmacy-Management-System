package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.InventoryBatch;
import com.pharmacy.util.AppLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * JDBC implementation of InventoryDao for fetching all stock batches.
 */
public class JdbcInventoryDao implements InventoryDao {
    private static final Logger logger = AppLogger.getLogger(JdbcInventoryDao.class);
    private final ConnectionProvider connections;

    public JdbcInventoryDao() {
        this(com.pharmacy.db.Database::connectApplication);
    }

    public JdbcInventoryDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public List<InventoryBatch> findAll() throws Exception {
        String sql = "SELECT b.id,m.name,b.batch_number,b.mfg_date,b.expiry_date,b.quantity " +
                "FROM batch b JOIN medicine m ON m.id=b.medicine_id ORDER BY b.expiry_date,m.name,b.batch_number";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<InventoryBatch> batches = new ArrayList<>();
            while (rs.next()) {
                batches.add(new InventoryBatch(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getString("batch_number"),
                        rs.getDate("mfg_date").toLocalDate(),
                        rs.getDate("expiry_date").toLocalDate(),
                        rs.getInt("quantity")
                ));
            }
            logger.info("Loaded " + batches.size() + " inventory batches from database.");
            return batches;
        }
    }
}
