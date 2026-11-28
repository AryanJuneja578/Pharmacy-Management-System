package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.Medicine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class MedicineDao {
    private final ConnectionProvider connections;

    public MedicineDao() { this(com.pharmacy.db.Database::connectApplication); }
    public MedicineDao(ConnectionProvider connections) { this.connections = connections; }

    public List<Medicine> find(String nameSearch) throws Exception {
        return find(nameSearch, false);
    }

    public List<Medicine> find(String nameSearch, boolean showInactive) throws Exception {
        String sql = "SELECT id,name,manufacturer,category,unit,reorder_level,active FROM medicine " +
                "WHERE (?=TRUE OR active=TRUE) AND LOWER(name) LIKE LOWER(?) ORDER BY name,manufacturer";
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, showInactive); statement.setString(2, "%" + nameSearch.strip() + "%");
            try (ResultSet rows = statement.executeQuery()) {
                List<Medicine> medicines = new ArrayList<>();
                while (rows.next()) medicines.add(map(rows));
                return medicines;
            }
        }
    }

    public boolean duplicate(String name, String manufacturer, long excludedId) throws Exception {
        String sql = "SELECT 1 FROM medicine WHERE LOWER(TRIM(name))=LOWER(?) AND " +
                "LOWER(TRIM(manufacturer))=LOWER(?) AND id<>? LIMIT 1";
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name); statement.setString(2, manufacturer); statement.setLong(3, excludedId);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        }
    }

    public long insert(String name, String manufacturer, String category, String unit, int reorderLevel) throws Exception {
        String sql = "INSERT INTO medicine(name,manufacturer,category,unit,reorder_level) VALUES (?,?,?,?,?)";
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name); statement.setString(2, manufacturer); statement.setString(3, category);
            statement.setString(4, unit); statement.setInt(5, reorderLevel); statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("MySQL did not return the new medicine ID.");
                return keys.getLong(1);
            }
        }
    }

    public void update(long id, String name, String manufacturer, String category, String unit, int reorderLevel) throws Exception {
        String sql = "UPDATE medicine SET name=?,manufacturer=?,category=?,unit=?,reorder_level=? WHERE id=?";
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name); statement.setString(2, manufacturer); statement.setString(3, category);
            statement.setString(4, unit); statement.setInt(5, reorderLevel); statement.setLong(6, id);
            if (statement.executeUpdate() == 0 && !exists(connection, id)) throw new SQLException("The selected medicine no longer exists.");
        }
    }

    public void deactivate(long id) throws Exception {
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement("UPDATE medicine SET active=FALSE WHERE id=?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0 && !exists(connection, id)) throw new SQLException("The selected medicine no longer exists.");
        }
    }

    public void reactivate(long id) throws Exception {
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement("UPDATE medicine SET active=TRUE WHERE id=?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0 && !exists(connection, id)) throw new SQLException("The selected medicine no longer exists.");
        }
    }

    private static boolean exists(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM medicine WHERE id=?")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        }
    }

    private static Medicine map(ResultSet row) throws SQLException {
        return new Medicine(row.getLong("id"), row.getString("name"), row.getString("manufacturer"),
                row.getString("category"), row.getString("unit"), row.getInt("reorder_level"), row.getBoolean("active"));
    }
}
