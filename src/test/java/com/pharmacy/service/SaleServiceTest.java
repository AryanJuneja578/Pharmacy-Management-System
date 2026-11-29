package com.pharmacy.service;

import com.pharmacy.dao.DashboardDao;
import com.pharmacy.dao.JdbcDashboardDao;
import com.pharmacy.dao.JdbcSaleDao;
import com.pharmacy.dao.SaleDao;
import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.db.Database;
import com.pharmacy.model.DashboardData;
import com.pharmacy.model.SaleReceipt;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SaleServiceTest {
    private static String testUrl;
    private static String username;
    private static String password;
    private static SaleService sales;
    private static DashboardDao dashboard;
    private String marker;
    private long medicineId;
    private final List<Long> batchIds = new ArrayList<>();
    private final List<Long> saleIds = new ArrayList<>();

    @BeforeAll static void configureTestDatabase() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(Database.isTestDatabaseAvailable(),
                "Skipping MySQL sale test: db.properties missing or database server unreachable.");
        Properties settings = Database.loadSettings();
        testUrl = Database.requiredSetting(settings, "db.test.url");
        username = Database.requiredSetting(settings, "db.user");
        password = Database.requiredSetting(settings, "db.password");
        assertTrue(testUrl.matches("jdbc:mysql://[^/]+/pharmacy_test(?:\\?.*)?"),
                "db.test.url must explicitly select pharmacy_test; no connection was opened.");
        try (Connection connection = openVerifiedTestConnection()) { Database.verifyServerVersion(connection); }
        Database.initializeForTests(testUrl, username, password);
        ConnectionProvider provider = SaleServiceTest::openVerifiedTestConnection;
        sales = new SaleService(new JdbcSaleDao(provider));
        dashboard = new JdbcDashboardDao(provider);
    }

    @BeforeEach void makeMedicine() throws Exception {
        marker = "__sale_test_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection connection = openVerifiedTestConnection(); PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO medicine(name,manufacturer,category,unit,reorder_level) VALUES (?,'test','test','tablet',10)", Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, marker + " medicine"); statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) { assertTrue(keys.next()); medicineId = keys.getLong(1); }
        }
    }

    @AfterEach void cleanFixture() throws Exception {
        try (Connection connection = openVerifiedTestConnection()) {
            for (long saleId : saleIds) {
                try (PreparedStatement statement = connection.prepareStatement("DELETE FROM sale_item WHERE sale_id=?")) { statement.setLong(1, saleId); statement.executeUpdate(); }
                try (PreparedStatement statement = connection.prepareStatement("DELETE FROM sale WHERE id=?")) { statement.setLong(1, saleId); statement.executeUpdate(); }
            }
            for (long batchId : batchIds) {
                try (PreparedStatement statement = connection.prepareStatement("DELETE FROM batch WHERE id=?")) { statement.setLong(1, batchId); statement.executeUpdate(); }
            }
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM medicine WHERE id=?")) { statement.setLong(1, medicineId); statement.executeUpdate(); }
        }
    }

    @Test void sellsAcrossTwoBatchesInFefoAndSkipsExpiredStock() throws Exception {
        LocalDate today = LocalDate.now();
        addBatch("expired", today.minusDays(1), 7, 500);
        long first = addBatch("first", today.plusDays(1), 2, 1000);
        long second = addBatch("second", today.plusDays(60), 3, 2000);
        addBatch("outside-window", today.plusDays(61), 4, 3000);

        SaleReceipt receipt = sales.sell(medicineId, "4");
        saleIds.add(receipt.saleId());
        assertEquals(2, receipt.lines().size());
        assertEquals(marker + "_first", receipt.lines().get(0).batchNumber());
        assertEquals(2, receipt.lines().get(0).quantity());
        assertEquals(marker + "_second", receipt.lines().get(1).batchNumber());
        assertEquals(2, receipt.lines().get(1).quantity());
        assertEquals(6000, receipt.totalPaise());
        assertEquals(0, quantity(first)); assertEquals(1, quantity(second));
        DashboardData alerts = dashboard.load(today);
        assertTrue(alerts.lowStock().stream().anyMatch(row -> row.name().equals(marker + " medicine") && row.sellableQuantity() == 5));
        assertEquals(List.of("expired"), alerts.expired().stream().filter(row -> row.medicineName().equals(marker + " medicine")).map(row -> row.batchNumber().substring(marker.length() + 1)).toList());
        assertEquals(List.of("second"), alerts.expiringSoon().stream().filter(row -> row.medicineName().equals(marker + " medicine")).map(row -> row.batchNumber().substring(marker.length() + 1)).toList());
    }

    @Test void insufficientSellableStockRejectsSaleAndLeavesBatchesUnchanged() throws Exception {
        LocalDate today = LocalDate.now();
        addBatch("expired", today.minusDays(1), 100, 100);
        long sellable = addBatch("sellable", today, 2, 250);
        long salesBefore = saleCount();
        assertThrows(IllegalArgumentException.class, () -> sales.sell(medicineId, "3"));
        assertEquals(2, quantity(sellable));
        try (Connection connection = openVerifiedTestConnection(); PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM sale_item si JOIN batch b ON b.id=si.batch_id WHERE b.medicine_id=?")) {
            statement.setLong(1, medicineId);
            try (ResultSet rows = statement.executeQuery()) { assertTrue(rows.next()); assertEquals(0, rows.getInt(1)); }
        }
        assertEquals(salesBefore, saleCount());
    }

    private long addBatch(String suffix, LocalDate expiry, int quantity, long price) throws Exception {
        try (Connection connection = openVerifiedTestConnection(); PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO batch(medicine_id,batch_number,mfg_date,expiry_date,quantity,purchase_price,selling_price) VALUES (?,?,?, ?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, medicineId); statement.setString(2, marker + "_" + suffix);
            statement.setDate(3, Date.valueOf(expiry.minusDays(30))); statement.setDate(4, Date.valueOf(expiry));
            statement.setInt(5, quantity); statement.setLong(6, price); statement.setLong(7, price); statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) { assertTrue(keys.next()); long id = keys.getLong(1); batchIds.add(id); return id; }
        }
    }

    private int quantity(long batchId) throws Exception {
        try (Connection connection = openVerifiedTestConnection(); PreparedStatement statement = connection.prepareStatement("SELECT quantity FROM batch WHERE id=?")) {
            statement.setLong(1, batchId); try (ResultSet rows = statement.executeQuery()) { assertTrue(rows.next()); return rows.getInt(1); }
        }
    }

    private long saleCount() throws Exception {
        try (Connection connection = openVerifiedTestConnection(); PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM sale")) {
            try (ResultSet rows = statement.executeQuery()) { assertTrue(rows.next()); return rows.getLong(1); }
        }
    }

    private static Connection openVerifiedTestConnection() throws SQLException {
        Connection connection = Database.connect(testUrl, username, password);
        try { Database.verifyDatabase(connection, "pharmacy_test"); return connection; }
        catch (SQLException e) { connection.close(); throw e; }
    }
}
