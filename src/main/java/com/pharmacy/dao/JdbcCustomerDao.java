package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.Customer;
import com.pharmacy.util.AppLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * JDBC implementation of CustomerDao using PreparedStatement.
 */
public class JdbcCustomerDao implements CustomerDao, GenericDao<Customer, Long> {
    private static final Logger logger = AppLogger.getLogger(JdbcCustomerDao.class);
    private final ConnectionProvider connections;

    public JdbcCustomerDao() {
        this(com.pharmacy.db.Database::connectApplication);
    }

    public JdbcCustomerDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public List<Customer> find(String search) throws Exception {
        return find(search, false);
    }

    @Override
    public List<Customer> find(String search, boolean showInactive) throws Exception {
        String sql = "SELECT id,name,phone,active FROM customer WHERE (?=TRUE OR active=TRUE) AND LOWER(name) LIKE LOWER(?) ORDER BY name";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, showInactive);
            ps.setString(2, "%" + search.strip() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                List<Customer> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    @Override
    public Optional<Customer> findById(Long id) throws Exception {
        if (id == null) return Optional.empty();
        return findById(id.longValue());
    }

    @Override
    public Optional<Customer> findById(long id) throws Exception {
        String sql = "SELECT id,name,phone,active FROM customer WHERE id=?";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public List<Customer> findAll() throws Exception {
        return find("", true);
    }

    @Override
    public boolean duplicate(String name, String phone, long excludedId) throws Exception {
        String sql = "SELECT 1 FROM customer WHERE LOWER(TRIM(name))=LOWER(?) AND LOWER(TRIM(phone))=LOWER(?) AND id<>? LIMIT 1";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setLong(3, excludedId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public long insert(String name, String phone) throws Exception {
        String sql = "INSERT INTO customer(name,phone) VALUES (?,?)";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("MySQL did not return the new customer ID.");
                }
                long newId = keys.getLong(1);
                logger.info("Inserted new customer #" + newId + ": " + name);
                return newId;
            }
        }
    }

    @Override
    public void update(long id, String name, String phone) throws Exception {
        String sql = "UPDATE customer SET name=?,phone=? WHERE id=?";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setLong(3, id);
            if (ps.executeUpdate() == 0 && !exists(con, id)) {
                throw new SQLException("The selected customer no longer exists.");
            }
            logger.info("Updated customer #" + id + ": " + name);
        }
    }

    @Override
    public void deactivate(long id) throws Exception {
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement("UPDATE customer SET active=FALSE WHERE id=?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0 && !exists(con, id)) {
                throw new SQLException("The selected customer no longer exists.");
            }
            logger.info("Deactivated customer #" + id);
        }
    }

    @Override
    public void reactivate(long id) throws Exception {
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement("UPDATE customer SET active=TRUE WHERE id=?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0 && !exists(con, id)) {
                throw new SQLException("The selected customer no longer exists.");
            }
            logger.info("Reactivated customer #" + id);
        }
    }

    private static boolean exists(Connection con, long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM customer WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Customer map(ResultSet rs) throws SQLException {
        return new Customer(rs.getLong("id"), rs.getString("name"), rs.getString("phone"), rs.getBoolean("active"));
    }
}
