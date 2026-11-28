package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.DashboardBatch;
import com.pharmacy.model.DashboardData;
import com.pharmacy.model.LowStockMedicine;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DashboardDao {
    private final ConnectionProvider connections;
    public DashboardDao() { this(com.pharmacy.db.Database::connectApplication); }
    public DashboardDao(ConnectionProvider connections) { this.connections = connections; }

    public DashboardData load(LocalDate today) throws Exception {
        List<LowStockMedicine> low = new ArrayList<>();
        String lowSql = "SELECT m.name,m.unit,m.reorder_level,COALESCE(SUM(CASE WHEN b.expiry_date>=? THEN b.quantity ELSE 0 END),0) AS sellable " +
                "FROM medicine m LEFT JOIN batch b ON b.medicine_id=m.id WHERE m.active=TRUE " +
                "GROUP BY m.id,m.name,m.unit,m.reorder_level " +
                "HAVING sellable<=m.reorder_level ORDER BY m.name";
        List<DashboardBatch> expired = new ArrayList<>();
        List<DashboardBatch> expiring = new ArrayList<>();
        try (var connection = connections.open(); PreparedStatement statement = connection.prepareStatement(lowSql)) {
            statement.setDate(1, Date.valueOf(today));
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) low.add(new LowStockMedicine(rows.getString("name"), rows.getString("unit"),
                        rows.getInt("reorder_level"), rows.getLong("sellable")));
            }
        }
        String batchSql = "SELECT m.name,b.batch_number,b.expiry_date,b.quantity FROM batch b JOIN medicine m ON m.id=b.medicine_id " +
                "WHERE b.expiry_date<? AND b.quantity>0 ORDER BY b.expiry_date,m.name,b.batch_number";
        try (var connection = connections.open(); PreparedStatement statement = connection.prepareStatement(batchSql)) {
            statement.setDate(1, Date.valueOf(today));
            try (ResultSet rows = statement.executeQuery()) { while (rows.next()) expired.add(mapBatch(rows)); }
        }
        String soonSql = "SELECT m.name,b.batch_number,b.expiry_date,b.quantity FROM batch b JOIN medicine m ON m.id=b.medicine_id " +
                "WHERE b.expiry_date>=? AND b.expiry_date<=? AND b.quantity>0 ORDER BY b.expiry_date,m.name,b.batch_number";
        try (var connection = connections.open(); PreparedStatement statement = connection.prepareStatement(soonSql)) {
            statement.setDate(1, Date.valueOf(today)); statement.setDate(2, Date.valueOf(today.plusDays(60)));
            try (ResultSet rows = statement.executeQuery()) { while (rows.next()) expiring.add(mapBatch(rows)); }
        }
        return new DashboardData(List.copyOf(low), List.copyOf(expired), List.copyOf(expiring));
    }

    private static DashboardBatch mapBatch(ResultSet row) throws Exception {
        return new DashboardBatch(row.getString("name"), row.getString("batch_number"),
                row.getDate("expiry_date").toLocalDate(), row.getInt("quantity"));
    }
}
