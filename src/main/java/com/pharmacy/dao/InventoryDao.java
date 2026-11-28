package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.InventoryBatch;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class InventoryDao {
    private final ConnectionProvider connections;

    public InventoryDao() { this(com.pharmacy.db.Database::connectApplication); }
    public InventoryDao(ConnectionProvider connections) { this.connections = connections; }

    public List<InventoryBatch> findAll() throws Exception {
        String sql = "SELECT b.id,m.name,b.batch_number,b.mfg_date,b.expiry_date,b.quantity " +
                "FROM batch b JOIN medicine m ON m.id=b.medicine_id ORDER BY b.expiry_date,m.name,b.batch_number";
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<InventoryBatch> batches = new ArrayList<>();
            while (rows.next()) {
                batches.add(new InventoryBatch(rows.getLong("id"), rows.getString("name"),
                        rows.getString("batch_number"), rows.getDate("mfg_date").toLocalDate(),
                        rows.getDate("expiry_date").toLocalDate(), rows.getInt("quantity")));
            }
            return batches;
        }
    }
}
