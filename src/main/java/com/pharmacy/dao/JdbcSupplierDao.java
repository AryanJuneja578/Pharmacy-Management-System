package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.Supplier;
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
 * JDBC implementation of SupplierDao using PreparedStatement.
 */
public class JdbcSupplierDao implements SupplierDao, GenericDao<Supplier, Long> {
    private static final Logger logger = AppLogger.getLogger(JdbcSupplierDao.class);
    private final ConnectionProvider connections;

    public JdbcSupplierDao() {
        this(com.pharmacy.db.Database::connectApplication);
    }

    public JdbcSupplierDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public List<Supplier> find(String nameSearch) throws Exception {
        return find(nameSearch, false);
    }

    @Override
    public List<Supplier> find(String nameSearch, boolean showInactive) throws Exception {
        String sql = "SELECT id,name,phone,address,active FROM supplier " +
                "WHERE (?=TRUE OR active=TRUE) AND LOWER(name) LIKE LOWER(?) ORDER BY name";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, showInactive);
            ps.setString(2, "%" + nameSearch.strip() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                List<Supplier> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    @Override
    public Optional<Supplier> findById(Long id) throws Exception {
        if (id == null) return Optional.empty();
        return findById(id.longValue());
    }

    @Override
    public Optional<Supplier> findById(long id) throws Exception {
        String sql = "SELECT id,name,phone,address,active FROM supplier WHERE id=?";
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
    public List<Supplier> findAll() throws Exception {
        return find("", true);
    }

    @Override
    public boolean duplicate(String name, String phone, long excludedId) throws Exception {
        String sql = "SELECT 1 FROM supplier WHERE LOWER(TRIM(name))=LOWER(?) AND " +
                "LOWER(TRIM(phone))=LOWER(?) AND id<>? LIMIT 1";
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
    public long insert(String name, String phone, String address) throws Exception {
        String sql = "INSERT INTO supplier(name,phone,address) VALUES (?,?,?)";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, address);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("MySQL did not return the new supplier ID.");
                }
                long newId = keys.getLong(1);
                logger.info("Inserted new supplier #" + newId + ": " + name);
                return newId;
            }
        }
    }

    @Override
    public void update(long id, String name, String phone, String address) throws Exception {
        String sql = "UPDATE supplier SET name=?,phone=?,address=? WHERE id=?";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, address);
            ps.setLong(4, id);
            if (ps.executeUpdate() == 0 && !exists(con, id)) {
                throw new SQLException("The selected supplier no longer exists.");
            }
            logger.info("Updated supplier #" + id + ": " + name);
        }
    }

    @Override
    public void deactivate(long id) throws Exception {
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement("UPDATE supplier SET active=FALSE WHERE id=?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0 && !exists(con, id)) {
                throw new SQLException("The selected supplier no longer exists.");
            }
            logger.info("Deactivated supplier #" + id);
        }
    }

    @Override
    public void reactivate(long id) throws Exception {
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement("UPDATE supplier SET active=TRUE WHERE id=?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0 && !exists(con, id)) {
                throw new SQLException("The selected supplier no longer exists.");
            }
            logger.info("Reactivated supplier #" + id);
        }
    }

    private static boolean exists(Connection con, long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM supplier WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Supplier map(ResultSet rs) throws SQLException {
        return new Supplier(rs.getLong("id"), rs.getString("name"), rs.getString("phone"), rs.getString("address"), rs.getBoolean("active"));
    }
}
