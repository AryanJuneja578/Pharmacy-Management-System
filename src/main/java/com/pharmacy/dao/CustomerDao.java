package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.Customer;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CustomerDao {
    private final ConnectionProvider connections;
    public CustomerDao() { this(com.pharmacy.db.Database::connectApplication); }
    public CustomerDao(ConnectionProvider connections) { this.connections = connections; }

    public List<Customer> find(String search) throws Exception {
        return find(search, false);
    }

    public List<Customer> find(String search, boolean showInactive) throws Exception {
        String sql = "SELECT id,name,phone,active FROM customer WHERE (?=TRUE OR active=TRUE) AND LOWER(name) LIKE LOWER(?) ORDER BY name";
        try (var connection = connections.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, showInactive); statement.setString(2, "%" + search.strip() + "%");
            try (ResultSet rows = statement.executeQuery()) {
                List<Customer> customers = new ArrayList<>();
                while (rows.next()) customers.add(map(rows));
                return customers;
            }
        }
    }

    public boolean duplicate(String name, String phone, long excludedId) throws Exception {
        String sql = "SELECT 1 FROM customer WHERE LOWER(TRIM(name))=LOWER(?) AND LOWER(TRIM(phone))=LOWER(?) AND id<>? LIMIT 1";
        try (var connection = connections.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name); statement.setString(2, phone); statement.setLong(3, excludedId);
            try (ResultSet rows = statement.executeQuery()) { return rows.next(); }
        }
    }

    public long insert(String name, String phone) throws Exception {
        try (var connection = connections.open(); PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO customer(name,phone) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name); statement.setString(2, phone); statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("MySQL did not return the new customer ID.");
                return keys.getLong(1);
            }
        }
    }

    public void update(long id, String name, String phone) throws Exception {
        try (var connection = connections.open(); PreparedStatement statement = connection.prepareStatement(
                "UPDATE customer SET name=?,phone=? WHERE id=?")) {
            statement.setString(1, name); statement.setString(2, phone); statement.setLong(3, id);
            if (statement.executeUpdate() == 0 && !exists(connection, id)) throw new SQLException("The selected customer no longer exists.");
        }
    }

    public void deactivate(long id) throws Exception {
        try (var connection = connections.open(); PreparedStatement statement = connection.prepareStatement("UPDATE customer SET active=FALSE WHERE id=?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0 && !exists(connection, id)) throw new SQLException("The selected customer no longer exists.");
        }
    }

    public void reactivate(long id) throws Exception {
        try (var connection = connections.open(); PreparedStatement statement = connection.prepareStatement("UPDATE customer SET active=TRUE WHERE id=?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0 && !exists(connection, id)) throw new SQLException("The selected customer no longer exists.");
        }
    }

    private static boolean exists(java.sql.Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM customer WHERE id=?")) {
            statement.setLong(1, id); try (ResultSet rows = statement.executeQuery()) { return rows.next(); }
        }
    }
    private static Customer map(ResultSet row) throws SQLException {
        return new Customer(row.getLong("id"), row.getString("name"), row.getString("phone"), row.getBoolean("active"));
    }
}
