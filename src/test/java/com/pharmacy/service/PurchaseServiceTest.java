package com.pharmacy.service;

import com.pharmacy.dao.InventoryDao;
import com.pharmacy.dao.JdbcInventoryDao;
import com.pharmacy.dao.JdbcPurchaseDao;
import com.pharmacy.dao.PurchaseDao;
import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.db.Database;
import com.pharmacy.model.InventoryBatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PurchaseServiceTest {
    private static PurchaseService purchases;
    private static InventoryService inventory;
    private static String testUrl;
    private static String username;
    private static String password;

    private String testLabel;
    private long supplierId;
    private long medicineId;

    @BeforeAll
    static void setUpTestDatabase() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(Database.isTestDatabaseAvailable(),
                "Skipping MySQL purchase test: db.properties missing or database server unreachable.");
        Properties settings = Database.loadSettings();
        testUrl = Database.requiredSetting(settings, "db.test.url");
        username = Database.requiredSetting(settings, "db.user");
        password = Database.requiredSetting(settings, "db.password");
        assertTrue(testUrl.matches("jdbc:mysql://[^/]+/pharmacy_test(?:\\?.*)?"),
                "db.test.url must explicitly select pharmacy_test; no connection was opened.");

        // Verify the selected database before schema initialization or any test writes.
        try (Connection connection = openVerifiedTestConnection()) {
            Database.verifyServerVersion(connection);
        }
        Database.initializeForTests(testUrl, username, password);
        ConnectionProvider verifiedTestConnections = PurchaseServiceTest::openVerifiedTestConnection;
        purchases = new PurchaseService(new JdbcPurchaseDao(verifiedTestConnections));
        inventory = new InventoryService(new JdbcInventoryDao(verifiedTestConnections));
    }

    @BeforeEach
    void createTestSupplierAndMedicine() throws Exception {
        testLabel = "__purchase_test_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection connection = openVerifiedTestConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO supplier(name,phone,address) VALUES (?, '1234567890', 'test')", Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, testLabel + " supplier");
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) { assertTrue(keys.next()); supplierId = keys.getLong(1); }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO medicine(name,manufacturer,category,unit,reorder_level) VALUES (?, 'test', 'test', 'unit', 0)", Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, testLabel + " medicine");
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) { assertTrue(keys.next()); medicineId = keys.getLong(1); }
            }
        }
    }

    @AfterEach
    void cleanTestRows() throws Exception {
        try (Connection connection = openVerifiedTestConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM purchase_item WHERE purchase_id IN (SELECT id FROM purchase WHERE supplier_id=?)")) {
                statement.setLong(1, supplierId); statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM purchase WHERE supplier_id=?")) {
                statement.setLong(1, supplierId); statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM batch WHERE medicine_id=?")) {
                statement.setLong(1, medicineId); statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM medicine WHERE id=?")) {
                statement.setLong(1, medicineId); statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM supplier WHERE id=?")) {
                statement.setLong(1, supplierId); statement.executeUpdate();
            }
        }
    }

    @Test
    void recordsPurchaseCreatesBatchAndInventoryShowsIt() throws Exception {
        LocalDate manufacturingDate = LocalDate.now().minusDays(30);
        LocalDate expiryDate = LocalDate.now();
        String batchNumber = batchName("new");
        long purchaseId = create(batchNumber, manufacturingDate, expiryDate, "3", "1.25", "2.50");

        try (Connection connection = openVerifiedTestConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT p.total,pi.quantity,pi.unit_price,b.quantity AS batch_quantity,b.purchase_price,b.selling_price " +
                            "FROM purchase p JOIN purchase_item pi ON pi.purchase_id=p.id " +
                            "JOIN batch b ON b.id=pi.batch_id WHERE p.id=?")) {
                statement.setLong(1, purchaseId);
                try (ResultSet result = statement.executeQuery()) {
                    assertTrue(result.next());
                    assertEquals(375, result.getLong("total"));
                    assertEquals(3, result.getInt("quantity"));
                    assertEquals(125, result.getLong("unit_price"));
                    assertEquals(3, result.getInt("batch_quantity"));
                    assertEquals(125, result.getLong("purchase_price"));
                    assertEquals(250, result.getLong("selling_price"));
                }
            }
        }
        List<InventoryBatch> rows = inventory.findAll().stream().filter(row -> row.batchNumber().equals(batchNumber)).toList();
        assertEquals(1, rows.size());
        assertEquals(expiryDate, rows.getFirst().expiryDate());
        assertEquals(3, rows.getFirst().quantity());
    }

    @Test
    void restocksOnlyMatchingBatchDatesAndPrices() throws Exception {
        LocalDate manufacturingDate = LocalDate.now().minusDays(30);
        LocalDate expiryDate = LocalDate.now().plusDays(365);
        String batchNumber = batchName("restock");
        create(batchNumber, manufacturingDate, expiryDate, "3", "1.25", "2.50");
        create(batchNumber, manufacturingDate, expiryDate, "2", "1.25", "2.50");
        assertEquals(5, quantityFor(batchNumber));

        assertThrows(IllegalArgumentException.class,
                () -> create(batchNumber, manufacturingDate.plusDays(1), expiryDate, "1", "1.25", "2.50"));
        assertThrows(IllegalArgumentException.class,
                () -> create(batchNumber, manufacturingDate, expiryDate, "1", "1.26", "2.50"));
        assertThrows(IllegalArgumentException.class,
                () -> create(batchNumber, manufacturingDate, expiryDate, "1", "1.25", "2.51"));
        assertEquals(5, quantityFor(batchNumber));
        assertEquals(2, purchaseCount());
    }

    @Test
    void rejectsExpiredAndInvalidDateBatches() throws Exception {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDate manufacturingDate = LocalDate.now().minusDays(10);
        assertThrows(IllegalArgumentException.class,
                () -> create(batchName("expired"), manufacturingDate, yesterday, "1", "1.00", "2.00"));
        assertThrows(IllegalArgumentException.class,
                () -> create(batchName("dates"), LocalDate.now(), LocalDate.now(), "1", "1.00", "2.00"));
        assertEquals(0, purchaseCount());
    }

    @Test
    void rejectsFuturePurchaseDate() throws Exception {
        LocalDate today = LocalDate.now();
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> purchases.create(supplierId, testLabel + " future invoice", today.plusDays(1), medicineId,
                        batchName("future-purchase"), today.minusDays(10), today.plusDays(30), "1", "1.00", "2.00"));
        assertEquals("Purchase date cannot be in the future.", error.getMessage());
        assertEquals(0, purchaseCount());
    }

    @Test
    void rejectsFutureManufacturingDate() throws Exception {
        LocalDate today = LocalDate.now();
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> create(batchName("future-manufacturing"), today.plusDays(1), today.plusDays(30), "1", "1.00", "2.00"));
        assertEquals("Manufacturing date cannot be in the future.", error.getMessage());
        assertEquals(0, purchaseCount());
    }

    @Test
    void quantityAndPriceInputsAreValidated() throws Exception {
        LocalDate manufacturingDate = LocalDate.now().minusDays(10);
        LocalDate expiryDate = LocalDate.now().plusDays(10);
        assertThrows(IllegalArgumentException.class,
                () -> create(batchName("validation"), manufacturingDate, expiryDate, "0", "1.00", "2.00"));
        assertThrows(IllegalArgumentException.class,
                () -> create(batchName("validation"), manufacturingDate, expiryDate, "1.5", "1.00", "2.00"));
        assertThrows(IllegalArgumentException.class,
                () -> create(batchName("validation"), manufacturingDate, expiryDate, "1", "1.001", "2.00"));
        assertThrows(IllegalArgumentException.class,
                () -> create(batchName("validation"), manufacturingDate, expiryDate, "1", "-1.00", "2.00"));
        assertThrows(IllegalArgumentException.class, () -> purchases.create(supplierId, " ", LocalDate.now(), medicineId,
                batchName("validation"), manufacturingDate, expiryDate, "1", "1.00", "2.00"));
        assertThrows(IllegalArgumentException.class, () -> create("x".repeat(101), manufacturingDate, expiryDate, "1", "1.00", "2.00"));
    }

    @Test
    void failedRestockRollsBackThePurchaseHeader() throws Exception {
        LocalDate manufacturingDate = LocalDate.now().minusDays(30);
        LocalDate expiryDate = LocalDate.now().plusDays(365);
        String batchNumber = batchName("full");
        create(batchNumber, manufacturingDate, expiryDate, Integer.toString(Integer.MAX_VALUE), "0.01", "0.02");

        assertThrows(ArithmeticException.class,
                () -> create(batchNumber, manufacturingDate, expiryDate, "1", "0.01", "0.02"));
        assertEquals(Integer.MAX_VALUE, quantityFor(batchNumber));
        assertEquals(1, purchaseCount());
    }

    private long create(String batchNumber, LocalDate mfgDate, LocalDate expiryDate,
                        String quantity, String purchasePrice, String sellingPrice) throws Exception {
        return purchases.create(supplierId, testLabel + " invoice " + UUID.randomUUID(), LocalDate.now(),
                medicineId, batchNumber, mfgDate, expiryDate, quantity, purchasePrice, sellingPrice);
    }

    private String batchName(String suffix) { return testLabel + "_" + suffix; }

    private int quantityFor(String batchNumber) throws Exception {
        return inventory.findAll().stream().filter(row -> row.batchNumber().equals(batchNumber))
                .findFirst().orElseThrow().quantity();
    }

    private long purchaseCount() throws Exception {
        try (Connection connection = openVerifiedTestConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM purchase WHERE supplier_id=?")) {
            statement.setLong(1, supplierId);
            try (ResultSet result = statement.executeQuery()) { assertTrue(result.next()); return result.getLong(1); }
        }
    }

    private static Connection openVerifiedTestConnection() throws SQLException {
        Connection connection = Database.connect(testUrl, username, password);
        try {
            Database.verifyDatabase(connection, "pharmacy_test");
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }
}
