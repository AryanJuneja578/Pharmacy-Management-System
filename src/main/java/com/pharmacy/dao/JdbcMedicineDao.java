package com.pharmacy.dao;

import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.model.Medicine;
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
 * JDBC implementation of MedicineDao using PreparedStatement for safe SQL execution.
 */
public class JdbcMedicineDao implements MedicineDao, GenericDao<Medicine, Long> {
    private static final Logger logger = AppLogger.getLogger(JdbcMedicineDao.class);
    private final ConnectionProvider connections;

    public JdbcMedicineDao() {
        this(com.pharmacy.db.Database::connectApplication);
    }

    public JdbcMedicineDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public List<Medicine> find(String nameSearch) throws Exception {
        return find(nameSearch, false);
    }

    @Override
    public List<Medicine> find(String nameSearch, boolean showInactive) throws Exception {
        String sql = "SELECT id,name,manufacturer,category,unit,reorder_level,active FROM medicine " +
                "WHERE (?=TRUE OR active=TRUE) AND LOWER(name) LIKE LOWER(?) ORDER BY name,manufacturer";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, showInactive);
            ps.setString(2, "%" + nameSearch.strip() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                List<Medicine> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    @Override
    public Optional<Medicine> findById(Long id) throws Exception {
        if (id == null) return Optional.empty();
        return findById(id.longValue());
    }

    @Override
    public Optional<Medicine> findById(long id) throws Exception {
        String sql = "SELECT id,name,manufacturer,category,unit,reorder_level,active FROM medicine WHERE id=?";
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
    public List<Medicine> findAll() throws Exception {
        return find("", true);
    }

    @Override
    public boolean duplicate(String name, String manufacturer, long excludedId) throws Exception {
        String sql = "SELECT 1 FROM medicine WHERE LOWER(TRIM(name))=LOWER(?) AND " +
                "LOWER(TRIM(manufacturer))=LOWER(?) AND id<>? LIMIT 1";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, manufacturer);
            ps.setLong(3, excludedId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public long insert(String name, String manufacturer, String category, String unit, int reorderLevel) throws Exception {
        String sql = "INSERT INTO medicine(name,manufacturer,category,unit,reorder_level) VALUES (?,?,?,?,?)";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, manufacturer);
            ps.setString(3, category);
            ps.setString(4, unit);
            ps.setInt(5, reorderLevel);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("MySQL did not return the new medicine ID.");
                }
                long newId = keys.getLong(1);
                logger.info("Inserted new medicine #" + newId + ": " + name);
                return newId;
            }
        }
    }

    @Override
    public void update(long id, String name, String manufacturer, String category, String unit, int reorderLevel) throws Exception {
        String sql = "UPDATE medicine SET name=?,manufacturer=?,category=?,unit=?,reorder_level=? WHERE id=?";
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, manufacturer);
            ps.setString(3, category);
            ps.setString(4, unit);
            ps.setInt(5, reorderLevel);
            ps.setLong(6, id);
            if (ps.executeUpdate() == 0 && !exists(con, id)) {
                throw new SQLException("The selected medicine no longer exists.");
            }
            logger.info("Updated medicine #" + id + ": " + name);
        }
    }

    @Override
    public void deactivate(long id) throws Exception {
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement("UPDATE medicine SET active=FALSE WHERE id=?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0 && !exists(con, id)) {
                throw new SQLException("The selected medicine no longer exists.");
            }
            logger.info("Deactivated medicine #" + id);
        }
    }

    @Override
    public void reactivate(long id) throws Exception {
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement("UPDATE medicine SET active=TRUE WHERE id=?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0 && !exists(con, id)) {
                throw new SQLException("The selected medicine no longer exists.");
            }
            logger.info("Reactivated medicine #" + id);
        }
    }

    private static boolean exists(Connection con, long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM medicine WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Medicine map(ResultSet rs) throws SQLException {
        return new Medicine(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("manufacturer"),
                rs.getString("category"),
                rs.getString("unit"),
                rs.getInt("reorder_level"),
                rs.getBoolean("active")
        );
    }
}
