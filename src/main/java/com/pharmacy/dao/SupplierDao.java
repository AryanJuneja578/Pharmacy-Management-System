package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.Supplier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SupplierDao {
    private final ConnectionProvider connections;

    public SupplierDao() { this(com.pharmacy.db.Database::connectApplication); }
    public SupplierDao(ConnectionProvider connections) { this.connections = connections; }

    public List<Supplier> find(String nameSearch) throws Exception {
        return find(nameSearch, false);
    }

    public List<Supplier> find(String nameSearch, boolean showInactive) throws Exception {
        String sql = "SELECT id,name,phone,address,active FROM supplier " +
                "WHERE (?=TRUE OR active=TRUE) AND LOWER(name) LIKE LOWER(?) ORDER BY name";
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, showInactive); statement.setString(2, "%" + nameSearch.strip() + "%");
            try (ResultSet rows = statement.executeQuery()) {
                List<Supplier> suppliers = new ArrayList<>();
                while (rows.next()) suppliers.add(map(rows));
                return suppliers;
            }
        }
    }

    public boolean duplicate(String name, String phone, long excludedId) throws Exception {
        String sql = "SELECT 1 FROM supplier WHERE LOWER(TRIM(name))=LOWER(?) AND " +
                "LOWER(TRIM(phone))=LOWER(?) AND id<>? LIMIT 1";
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name); statement.setString(2, phone); statement.setLong(3, excludedId);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        }
    }

    public long insert(String name, String phone, String address) throws Exception {
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO supplier(name,phone,address) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name); statement.setString(2, phone); statement.setString(3, address); statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("MySQL did not return the new supplier ID.");
                return keys.getLong(1);
            }
        }
    }

    public void update(long id, String name, String phone, String address) throws Exception {
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement(
                "UPDATE supplier SET name=?,phone=?,address=? WHERE id=?")) {
            statement.setString(1, name); statement.setString(2, phone); statement.setString(3, address); statement.setLong(4, id);
            if (statement.executeUpdate() == 0 && !exists(connection, id)) throw new SQLException("The selected supplier no longer exists.");
        }
    }

    public void deactivate(long id) throws Exception {
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement("UPDATE supplier SET active=FALSE WHERE id=?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0 && !exists(connection, id)) throw new SQLException("The selected supplier no longer exists.");
        }
    }

    public void reactivate(long id) throws Exception {
        try (Connection connection = connections.open(); PreparedStatement statement = connection.prepareStatement("UPDATE supplier SET active=TRUE WHERE id=?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0 && !exists(connection, id)) throw new SQLException("The selected supplier no longer exists.");
        }
    }

    private static boolean exists(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM supplier WHERE id=?")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        }
    }

    private static Supplier map(ResultSet row) throws SQLException {
        return new Supplier(row.getLong("id"), row.getString("name"), row.getString("phone"), row.getString("address"), row.getBoolean("active"));
    }
}
